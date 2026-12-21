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

"""Check the real root aggregator with tiny stand-in modules in a temporary tree."""

from pathlib import Path
import re
import shutil
import subprocess
from tempfile import TemporaryDirectory


ROOT = Path(__file__).resolve().parents[2]
CORE = """
    supplemental-model bom parent commons api/schema api/applib core
    security/bypass security/keycloak security/simple security/spring
    viewers/commons viewers/restfulobjects viewers/wicket viewers/graphql
    persistence/commons persistence/jdbc persistence/jpa persistence/querydsl
    extensions mavendeps starters testing valuetypes
""".split()
EXTRA = ["antora", "regressiontests"]
APPS = ["helloworld", "simpleapp", "petclinic", "referenceapp"]
VIEWER = "viewers/webcomponents"


def module(root, path, children=()):
    directory = root / path
    directory.mkdir(parents=True)
    modules = "".join(f"<module>{child}</module>" for child in children)
    (directory / "pom.xml").write_text(f"""<project>
    <modelVersion>4.0.0</modelVersion>
    <groupId>test</groupId>
    <artifactId>{path.replace('/', '-')}</artifactId>
    <version>1</version>
    <packaging>pom</packaging>
    <name>fixture:{path}</name>
    <modules>{modules}</modules>
</project>
""")


def check(root, expected, *options):
    result = subprocess.run(
        ["mvn", "-B", "-ntp", "-Dstyle.color=never", *options, "validate"],
        cwd=root, stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True,
    )
    # Count actual executions, including duplicates, rather than profile declarations.
    built = re.findall(r"Building fixture:(\S+)", result.stdout)
    if result.returncode or sorted(built) != sorted(expected):
        raise AssertionError(f"{result.stdout}\nExpected {expected}, got {built}")
    print("OK", *options, f"({len(built)} modules)")


def main(root):
    shutil.copyfile(ROOT / "pom.xml", root / "pom.xml")
    for path in CORE + EXTRA:
        module(root, path)
    check(root, CORE)
    check(root, CORE + EXTRA, "-Dmodule-all")
    check(root, [], "-Dskip.essential")
    check(root, EXTRA, "-Dskip.essential", "-Dmodule-all")

    module(root, VIEWER, ["foundation"])
    module(root, VIEWER + "/foundation")
    markers = root / ".build"
    markers.mkdir()
    for app in APPS:
        module(root, "apps/" + app)
        (markers / ("app-" + app)).touch()
    check(root, CORE)
    check(root, CORE + EXTRA, "-Dmodule-all")


if __name__ == "__main__":
    with TemporaryDirectory() as workspace:
        main(Path(workspace))
