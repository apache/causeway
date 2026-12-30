#!/usr/bin/env bash
#
# Licensed to the Apache Software Foundation (ASF) under one
# or more contributor license agreements.  See the NOTICE file
# distributed with this work for additional information
# regarding copyright ownership.  The ASF licenses this file
# to you under the Apache License, Version 2.0 (the
# "License"); you may not use this file except in compliance
# with the License.  You may obtain a copy of the License at
#
#       https://www.apache.org/licenses/LICENSE-2.0
#
# Unless required by applicable law or agreed to in writing,
# software distributed under the License is distributed on an
# "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
# KIND, either express or implied.  See the License for the
# specific language governing permissions and limitations
# under the License.

# Run inside the disposable build image, with the staged sources as cwd.
set -euo pipefail
phase=environment
trap 'rc=$?; if ((rc)); then echo "Verification failed during $phase (exit $rc)" >&2; fi' EXIT
HOME=$(mktemp -d)
export HOME
export MAVEN_OPTS="-Duser.home=$HOME"
action=${2:-verify}
if [[ $action == install ]]; then
    repo=/repository
    [[ -w $repo ]] || { echo "Cannot write the mounted Maven repository" >&2; exit 1; }
else
    repo="$HOME/repository"
    mkdir "$repo"
fi
mvn --version
node --version
npm --version
python3 --version
git --version
options=(-B -ntp "-Dmaven.repo.local=$repo")
scope=()
if [[ $1 != none ]]; then
    scope=(-Pviewer-webcomponents)
fi
phase=bootstrap
mvn "${options[@]}" -f supplemental-model/pom.xml install
# Surefire loads the agent even in modules without a Mockito dependency.
phase=mockito
mockito=$(mvn "${options[@]}" -q -f core/internaltestsupport/pom.xml help:evaluate -Dexpression=mockito.version -DforceStdout)
[[ $mockito =~ ^[0-9]+[.][0-9]+[.][0-9]+$ ]]
mvn "${options[@]}" -N dependency:get "-Dartifact=org.mockito:mockito-core:$mockito" -Dtransitive=false
phase=validation
mvn "${options[@]}" "${scope[@]}" validate | tee "$HOME/validation.log"
phase=selection
count=$(grep -c ':causeway-viewer-webcomponents >' "$HOME/validation.log" || true)
[[ "$count" == "${#scope[@]}" ]] || { echo "Unexpected viewer aggregator count: $count"; exit 1; }
if [[ $action == install ]]; then
    phase=installation
    mvn "${options[@]}" "${scope[@]}" -DskipTests install
    exit 0
fi
phase=verification
if [[ $1 == none ]]; then
    mvn "${options[@]}" clean verify
else
    mvn "${options[@]}" "${scope[@]}" clean verify | tee "$HOME/verify.log"
    phase=viewer-tests
    python3 scripts/ci/check-viewer-tests.py "$HOME/verify.log"
fi
