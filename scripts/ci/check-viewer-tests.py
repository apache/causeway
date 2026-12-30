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

"""Require evidence of executed tests from the pinned viewer's default reactor."""

from pathlib import Path
import re
import sys
import xml.etree.ElementTree as ET


VIEWER = Path("viewers/webcomponents")
JAVA_MODULES = (
    "htmx", "security-secman", "htmx-security-secman", "vue-security-secman",
    "sample-petclinic-domain", "sample-html", "sample-htmx-petclinic", "sample-vue-petclinic",
)
NODE_EXECUTIONS = ("test-web-components", "test-htmx-browser-bridge")


def node_results(log):
    # Maven runs serially. Associate each Node summary with its Ant execution.
    current = None
    passed = set()
    for line in log:
        if line.startswith("[INFO] --- "):
            current = next((name for name in NODE_EXECUTIONS if f"({name})" in line), None)
        elif current and re.search(r"\[exec\]\s+ℹ pass [1-9][0-9]*\s*$", line):
            passed.add(current)
    return passed


def java_tests_ran(module):
    for report in (VIEWER / module / "target/surefire-reports").glob("TEST-*.xml"):
        suite = ET.parse(report).getroot()
        if int(suite.attrib["tests"]) > int(suite.get("skipped", "0")):
            return True
    return False


if __name__ == "__main__":
    with open(sys.argv[1], encoding="utf-8", errors="replace") as log:
        passed = node_results(log)
    missing = [name for name in NODE_EXECUTIONS if name not in passed]
    missing.extend(module for module in JAVA_MODULES if not java_tests_ran(module))
    if missing:
        sys.exit("No executed viewer tests found for: " + ", ".join(missing))
    print("Viewer tests confirmed for " + ", ".join((*NODE_EXECUTIONS, *JAVA_MODULES)))
