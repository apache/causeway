#  Licensed to the Apache Software Foundation (ASF) under one
#  or more contributor license agreements.  See the NOTICE file
#  distributed with this work for additional information
#  regarding copyright ownership.  The ASF licenses this file
#  to you under the Apache License, Version 2.0 (the
#  "License"); you may not use this file except in compliance
#  with the License.  You may obtain a copy of the License at
#
#    http://www.apache.org/licenses/LICENSE-2.0
#
#  Unless required by applicable law or agreed to in writing,
#  software distributed under the License is distributed on an
#  "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
#  KIND, either express or implied.  See the License for the
#  specific language governing permissions and limitations
#  under the License.

"""Exercise build.sh with real Git snapshots and offline Docker and Maven doubles."""

import os
from pathlib import Path
import shutil
import subprocess
import tarfile
import tempfile
import unittest

ROOT = Path(__file__).resolve().parents[2]
PIN = "example.invalid/apache/image@sha256:" + "a" * 64


class Verification(unittest.TestCase):
    def setUp(self):
        tmp = tempfile.TemporaryDirectory()
        self.addCleanup(tmp.cleanup)
        self.base = Path(tmp.name)
        self.core = self.base / "core"
        self.core.mkdir()
        self.env = dict(os.environ, TMPDIR=tmp.name, PATH=tmp.name + ":" + os.environ["PATH"],
                        GIT_AUTHOR_NAME="Test", GIT_AUTHOR_EMAIL="test@example.invalid",
                        GIT_COMMITTER_NAME="Test", GIT_COMMITTER_EMAIL="test@example.invalid")
        self.env.pop("CAUSEWAY_LOCAL_IMAGE", None)
        self.git("init", "-q")
        shutil.copy(ROOT / "build.sh", self.core)
        self.lock = self.core / "scripts/ci/build-image.lock"
        self.lock.parent.mkdir(parents=True)
        self.lock.write_text(PIN)
        (self.core / "scripts/local").mkdir()
        shutil.copy(ROOT / "scripts/local/stage-install.py", self.core / "scripts/local")
        self.viewer = self.core / "viewers/webcomponents"
        self.viewer.mkdir(parents=True)
        self.git("init", "-q", cwd=self.viewer)
        (self.viewer / "fixture").write_text("committed")
        self.git("add", "fixture", cwd=self.viewer)
        self.git("commit", "-qm", "viewer", cwd=self.viewer)
        sha = self.git("rev-parse", "HEAD", cwd=self.viewer)
        self.git("add", "build.sh", "scripts")
        self.git("update-index", "--add", "--cacheinfo", "160000", sha, "viewers/webcomponents")
        self.git("commit", "-qm", "core")
        self.script("docker", """
if [[ $1 == info ]]; then echo linux/arm64; exit; fi
echo "$@" > "$TMPDIR/args"
cat > "$TMPDIR/inputs"
if [[ ${EDIT_LAUNCHER:-} == yes ]]; then echo return >> build.sh; fi
exit "${DOCKER_STATUS:-0}"
""")

    def script(self, name, body):
        path = self.base / name
        path.write_text("#!/usr/bin/env bash\nset -eu\n" + body)
        path.chmod(0o755)

    def git(self, *args, cwd=None):
        return subprocess.check_output(["git", *args], text=True, cwd=cwd or self.core,
                                       env=self.env).strip()

    def launch(self, *args, action="verify", code=0, **env):
        result = subprocess.run(["./build.sh", action, *args], cwd=self.core,
                                env={**self.env, **env}, text=True,
                                stdout=subprocess.PIPE, stderr=subprocess.STDOUT)
        self.assertEqual(result.returncode, code, result.stdout)
        return result.stdout

    def test_scope(self):
        (self.core / ".build").mkdir()
        (self.core / ".build/viewer-webcomponents").touch()
        (self.viewer / "fixture").write_text("dirty")
        self.lock.write_text("floating:latest")
        self.launch()
        self.assertIn(PIN, (self.base / "args").read_text())
        data = (self.base / "inputs").read_bytes()
        self.assertNotIn(b".build/viewer-webcomponents", data)
        self.assertNotIn(b"viewers/webcomponents/fixture", data)
        self.launch("--viewer")
        data = (self.base / "inputs").read_bytes()
        self.assertIn(b"viewers/webcomponents/fixture", data)
        self.assertIn(b"committed", data)
        self.assertNotIn(b"dirty", data)
        self.assertEqual((self.viewer / "fixture").read_text(), "dirty")

    def test_missing_and_wrong_checkout(self):
        self.git("commit", "-qm", "different", "--allow-empty", cwd=self.viewer)
        head = self.git("rev-parse", "HEAD", cwd=self.viewer)
        self.assertIn(head, self.launch("--viewer", code=1))
        self.assertEqual(head, self.git("rev-parse", "HEAD", cwd=self.viewer))
        self.viewer.rename(self.base / "away")
        self.viewer.mkdir()
        self.assertIn("found missing", self.launch("--viewer", code=1))
        self.assertFalse((self.base / "args").exists())
        self.launch()

    def test_install_inputs_and_cache(self):
        cache = self.core / ".build/maven-repository"
        cache.mkdir(parents=True)
        (cache / "snapshot").touch()
        (cache.parent / "viewer-webcomponents").touch()
        (self.core / "untracked").touch()
        (self.core / "added file").write_text("index")
        self.git("add", "added file")
        (self.core / "added file").write_text("edited")
        self.lock.unlink()
        self.launch(action="install")
        with tarfile.open(self.base / "inputs") as archive:
            self.assertEqual(archive.extractfile("added file").read(), b"edited")
            for name in ("untracked", ".build/viewer-webcomponents", ".build/maven-repository/snapshot",
                         "viewers/webcomponents/fixture", "scripts/ci/build-image.lock"):
                self.assertNotIn(name, archive.getnames())
        args = (self.base / "args").read_text()
        self.assertIn(f"src={cache.resolve()},dst=/repository", args)
        self.assertIn(PIN, args)
        self.launch()
        self.assertNotIn("--mount", (self.base / "args").read_text())
        self.assertNotIn(b"added file", (self.base / "inputs").read_bytes())

    def test_install_viewer(self):
        self.git("commit", "-qm", "development", "--allow-empty", cwd=self.viewer)
        (self.viewer / "fixture").write_text("working copy")
        head = self.git("rev-parse", "HEAD", cwd=self.viewer)
        self.assertIn(head, self.launch("--viewer", action="install"))
        with tarfile.open(self.base / "inputs") as archive:
            self.assertEqual(archive.extractfile("viewers/webcomponents/fixture").read(), b"working copy")
        self.viewer.rename(self.base / "away")
        self.assertIn("found missing", self.launch("--viewer", action="install", code=1))

    def test_install_rejects_unsafe_cache_and_inputs(self):
        cache = self.core / ".build"
        cache.symlink_to(self.base)
        self.assertIn("symlinked cache", self.launch(action="install", code=1))
        cache.unlink()
        self.lock.parent.rename(self.base / "outside")
        self.lock.parent.symlink_to(self.base / "outside")
        self.assertIn("directory symlink", self.launch(action="install", code=1))
        with tarfile.open(self.base / "inputs") as archive:
            self.assertNotIn(".build/install-ready", archive.getnames())

    def test_launcher_changes_while_docker_runs(self):
        self.launch("--viewer", EDIT_LAUNCHER="yes")
        self.assertTrue((self.core / "build.sh").read_text().endswith("return\n"))

    def test_missing_image(self):
        result = self.launch(code=125, DOCKER_STATUS="125")
        self.assertIn(PIN, result)
        self.assertIn("--rm", (self.base / "args").read_text())
        self.assertIn(PIN, next(self.base.glob("causeway-verify.*")).read_text())
        self.assertIn("local image ID", self.launch(code=1, CAUSEWAY_LOCAL_IMAGE="latest"))

    def test_publication_required(self):
        self.git("rm", "-q", "scripts/ci/build-image.lock")
        self.git("commit", "-qm", "no pin")
        self.assertIn("No published build image", self.launch(code=1))
        self.assertFalse((self.base / "args").exists())
        image_id = "sha256:" + "1" * 64
        self.launch(CAUSEWAY_LOCAL_IMAGE=image_id)
        self.assertIn("--pull=never", (self.base / "args").read_text())
        self.assertIn(image_id, (self.base / "args").read_text())

    def test_viewer_test_evidence(self):
        shutil.copy(ROOT / "scripts/ci/check-viewer-tests.py", self.lock.parent)
        self.script("mvn", """
case "$*" in
    *help:evaluate*) echo 5.24.0 ;;
    *validate*) echo '[INFO] --- < org.apache.causeway:causeway-viewer-webcomponents > ---' ;;
    *"clean verify"*) cat results.log ;;
esac
""")
        def verify(status):
            result = subprocess.run(["bash", ROOT / "scripts/ci/verify-container.sh", "pin"],
                                    cwd=self.core, env=self.env, text=True,
                                    stdout=subprocess.PIPE, stderr=subprocess.STDOUT)
            self.assertEqual(result.returncode, status, result.stdout)
            return result.stdout

        log = self.core / "results.log"
        foundation = "[INFO] --- antrun:3:run (test-web-components) @ foundation ---\n"
        htmx = "[INFO] --- antrun:3:run (test-htmx-browser-bridge) @ htmx ---\n"
        passed = "[INFO]      [exec] ℹ pass 2\n"
        log.write_text(foundation + passed + htmx + passed)
        self.assertIn("sample-html", verify(1))
        for module in ("htmx", "security-secman", "htmx-security-secman", "vue-security-secman",
                       "sample-petclinic-domain", "sample-htmx-petclinic", "sample-vue-petclinic",
                       "sample-html"):
            reports = self.viewer / module / "target/surefire-reports"
            reports.mkdir(parents=True)
            report = reports / "TEST-example.xml"
            report.write_text('<testsuite tests="3" skipped="1"/>')
        self.assertIn("Viewer tests confirmed", verify(0))
        report = self.viewer / "sample-html/target/surefire-reports/TEST-example.xml"
        report.write_text('<testsuite tests="3" skipped="3"/>')
        self.assertIn("sample-html", verify(1))
        report.write_text('<testsuite tests="1" skipped="0"/>')
        for summary in (foundation + passed * 2, htmx + passed, foundation + passed + htmx +
                        "[INFO]      [exec] ℹ pass 0\n[INFO] --- unrelated ---\n" + passed):
            with self.subTest(summary=summary):
                log.write_text(summary)
                self.assertIn("failed during viewer-tests", verify(1))

    def test_failure_phases(self):
        self.script("mvn", """
case "$*" in
    *help:evaluate*) echo 5.24.0 ;;
    *"$FAIL_GOAL"*) exit 42 ;;
esac
""")
        for tool in ["node", "npm"]:
            self.script(tool, "exit 0")
        for goal, phase in [("install", "bootstrap"), ("validate", "validation"),
                            ("clean verify", "verification")]:
            with self.subTest(goal=goal):
                result = subprocess.run(["bash", ROOT / "scripts/ci/verify-container.sh", "none"],
                                        cwd=self.core, env={**self.env, "FAIL_GOAL": goal},
                                        text=True, stdout=subprocess.PIPE, stderr=subprocess.STDOUT)
                self.assertEqual(result.returncode, 42, result.stdout)
                self.assertIn("failed during " + phase, result.stdout)


if __name__ == "__main__":
    unittest.main()
