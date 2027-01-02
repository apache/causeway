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


"""Compare the optional viewer with the BOM and optionally test a staged Maven repository."""

import argparse
from pathlib import Path
import subprocess
from tempfile import TemporaryDirectory
from xml.etree import ElementTree

ROOT = Path(__file__).resolve().parents[2]
VIEWER = ROOT / "viewers/webcomponents"
GROUP = "org.apache.causeway.viewer"
PREFIX = "causeway-viewer-webcomponents"
BRIDGE = "org.apache.causeway.extensions:causeway-extensions-secman-authentication-spring"


def pom(directory):
    tree = ElementTree.parse(directory / "pom.xml")
    for node in tree.iter():
        node.tag = node.tag.split("}")[-1]
    return tree


def inventory():
    aggregator = pom(VIEWER)
    expected = {aggregator.findtext("artifactId"): "pom"}
    for module in aggregator.findall("modules/module"):
        child = pom(VIEWER / module.text)
        if child.findtext("properties/maven.deploy.skip") == "true":
            continue
        group = child.findtext("groupId") or child.findtext("parent/groupId")
        if group != GROUP:
            raise ValueError(f"Unexpected group for {module.text}: {group}")
        expected[child.findtext("artifactId")] = child.findtext("packaging", "jar")
    managed = {}
    for dep in pom(ROOT / "bom").findall("dependencyManagement/dependencies/dependency"):
        name = dep.findtext("artifactId")
        if dep.findtext("groupId") == GROUP and name.startswith(PREFIX):
            if name in managed or dep.findtext("version") != "${project.version}":
                raise ValueError(f"Duplicate or unaligned dependency: {name}")
            managed[name] = dep.findtext("type", "jar")
    if managed != expected:
        raise ValueError(f"Viewer publishes {expected}, BOM manages {managed}")
    return [name for name, kind in managed.items() if kind == "jar"]


def consume(repo, version, name):
    for artifact in (PREFIX, name):
        base = repo / GROUP.replace(".", "/") / artifact / version
        if not (base / f"{artifact}-{version}.pom").is_file():
            raise ValueError(f"Missing staged POM for {artifact} {version}")
    with TemporaryDirectory() as directory:
        path = Path(directory)
        (path / "pom.xml").write_text(f"""<project>
  <modelVersion>4.0.0</modelVersion>
  <groupId>example</groupId><artifactId>consumer</artifactId><version>1</version>
  <dependencyManagement><dependencies><dependency>
    <groupId>org.apache.causeway</groupId><artifactId>causeway-bom</artifactId>
    <version>{version}</version><type>pom</type><scope>import</scope>
  </dependency></dependencies></dependencyManagement>
  <dependencies><dependency>
    <groupId>{GROUP}</groupId><artifactId>{name}</artifactId>
  </dependency></dependencies>
</project>
""")
        subprocess.run(["mvn", "-B", "-ntp", "-o", f"-Dmaven.repo.local={repo}",
                        "org.apache.maven.plugins:maven-dependency-plugin:3.11.0:list",
                        "-DoutputFile=resolved.txt"], cwd=path, check=True)
        deps = (path / "resolved.txt").read_text().split()
        if not version.endswith("-SNAPSHOT") and any(
                dep.startswith("org.apache.causeway") and "-SNAPSHOT:" in dep for dep in deps):
            raise ValueError(f"{name}: snapshot dependency in release")
        required = [f"{GROUP}:{name}"]
        if name.endswith("-security-secman"):
            required.append(BRIDGE)
        for coordinate in required:
            if f"{coordinate}:jar:{version}:compile" not in deps:
                raise ValueError(f"{name}: missing or mismatched {coordinate}")
        if any(dep.startswith(f"{GROUP}:{PREFIX}-security-secman:") for dep in deps):
            raise ValueError(f"{name}: retired authentication bridge resolved")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--repo", type=Path, help="offline Maven repository including plugins")
    parser.add_argument("--version", default=pom(ROOT / "bom").findtext("version"))
    args = parser.parse_args()
    libraries = inventory()
    print("Managed viewer libraries:", *libraries)
    if args.repo:
        for library in libraries:
            consume(args.repo.resolve(), args.version, library)
