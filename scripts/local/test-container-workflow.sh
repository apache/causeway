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

# Offline regression check for the workflow's Bash steps. Requires Mike Farah yq v4.
set -euo pipefail
cd "$(dirname "$0")/../.."
workflow=.github/workflows/ci-container-verify.yml
yq -e '(.on | keys | sort | join(",")) == "schedule,workflow_dispatch" and
       .jobs.verify.strategy.fail-fast == false and
       (.jobs.verify.strategy.matrix.scope | join(",")) == "core,viewer" and
       (.permissions | keys | join(",")) == "contents" and .permissions.contents == "read"' "$workflow" >/dev/null

trial=$(mktemp -d)
trap 'rm -rf "$trial"' EXIT
yq -r '.jobs.verify.steps[] | select(.id == "verify") | .run' "$workflow" > "$trial/run"
yq -r '.jobs.verify.steps[] | select(.name == "Summarise verification") | .run' "$workflow" > "$trial/report"
cd "$trial"
export PATH="$trial:$PATH" GITHUB_SHA=trial CAUSEWAY_LOCAL_IMAGE=ignored
cat > git <<'GIT'
#!/usr/bin/env bash
[[ $* == "submodule update --init -- viewers/webcomponents" ]] || exit 1
touch "$RUNNER_TEMP/initialised"
exit "${CHECKOUT_STATUS:-0}"
GIT
cat > build.sh <<'BUILD'
#!/usr/bin/env bash
[[ -z ${CAUSEWAY_LOCAL_IMAGE:-} ]] || exit 1
if [[ $* == 'verify --viewer' && -f $RUNNER_TEMP/initialised ]]; then
    echo "Viewer trial failed" >&2
    exit 42
fi
[[ $* == verify && ! -f $RUNNER_TEMP/initialised ]] || exit 1
echo "Core trial passed"
BUILD
chmod +x git build.sh

exercise() (
    export SCOPE=$1 RUNNER_TEMP="$trial/$2" OUTCOME=$3
    export GITHUB_OUTPUT="$RUNNER_TEMP/outputs" GITHUB_STEP_SUMMARY="$RUNNER_TEMP/report"
    mkdir "$RUNNER_TEMP"
    status=0
    bash -eo pipefail run || status=$?
    [[ $status == "$4" ]] || exit 1
    STARTED=$(cut -d= -f2 "$GITHUB_OUTPUT")
    export STARTED
    bash -eo pipefail report
    grep -Fq "$SCOPE verification — $OUTCOME" "$GITHUB_STEP_SUMMARY"
)

exercise viewer viewer failure 42
exercise core core success 0
CHECKOUT_STATUS=17 exercise viewer missing failure 17
grep -Fq 'Viewer trial failed' viewer/verification.log
grep -Fq 'Core trial passed' core/verification.log
echo "Core, viewer failure and checkout failure checks passed."
