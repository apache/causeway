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

# Offline transport checks with real Git repositories and a Docker double.
set -euo pipefail
cd "$(dirname "$0")/../.."
trial=$(mktemp -d)
trap 'rm -rf "$trial"' EXIT
export TMPDIR="$trial" PATH="$trial:$PATH"
export GIT_AUTHOR_NAME=Test GIT_AUTHOR_EMAIL=test@example.invalid
export GIT_COMMITTER_NAME=Test GIT_COMMITTER_EMAIL=test@example.invalid
unset CAUSEWAY_LOCAL_IMAGE
cat > "$trial/docker" <<'DOCKER'
#!/usr/bin/env bash
set -eu
if [[ $1 == info ]]; then echo linux/arm64; exit; fi
echo "$*" >> "$TMPDIR/calls"
case "$*" in
    *--interface) echo "${VERSION:-1}"; exit "${PROBE:-0}" ;;
    *"v1 stage"*) cat > "$TMPDIR/index"; echo partial; exit "${STAGE:-0}" ;;
esac
cat > "$TMPDIR/archive"
if [[ ${EDIT:-} == yes ]]; then echo 'exit 99' >> build.sh; fi
exit "${STATUS:-0}"
DOCKER
chmod +x "$trial/docker"
mkdir "$trial/core tree"
cp build.sh "$trial/core tree/"
cd "$trial/core tree"
git init -q
mkdir -p scripts/ci viewers/webcomponents
pin=example.invalid/image@sha256:$(printf '%064d' 1)
echo "$pin" > scripts/ci/build-image.lock
viewer=viewers/webcomponents
git -C "$viewer" init -q
echo committed > "$viewer/file"
git -C "$viewer" add file
git -C "$viewer" commit -qm viewer
git add build.sh scripts
git update-index --add --cacheinfo 160000 "$(git -C "$viewer" rev-parse HEAD)" "$viewer"
git commit -qm core
echo dirty > "$viewer/file"
echo floating > scripts/ci/build-image.lock

check() {
    local expected=$1 status=0
    shift
    : > "$trial/calls"
    ./build.sh "$@" > "$trial/output" 2>&1 || status=$?
    [[ $status == "$expected" ]] || { cat "$trial/output"; exit 1; }
}
reject_build() {
    if grep -Eq 'v1 (verify|install)' "$trial/calls"; then exit 1; fi
}
check 0 verify --viewer
grep -Fq "$pin causeway-build v1 verify viewer" "$trial/calls"
grep -aq committed "$trial/archive"
if grep -aq dirty "$trial/archive" || grep -q -- --mount "$trial/calls"; then exit 1; fi
PROBE=125 check 125 verify
grep -Fq "$pin" "$trial/output"
reject_build
VERSION=2 check 1 install
grep -q 'causeway-build v1' "$trial/output"
reject_build
CAUSEWAY_LOCAL_IMAGE=latest check 1 verify
CAUSEWAY_LOCAL_IMAGE="sha256:$(printf '%064d' 2)" check 0 verify
if grep -qv -- '--pull=never' "$trial/calls"; then exit 1; fi
git -C "$viewer" commit --allow-empty -qm development
check 1 verify --viewer
test ! -s "$trial/calls"
check 0 install --viewer
grep -q -- '--network none .*dst=/source,readonly .*v1 stage viewer' "$trial/calls"
grep -q 'dst=/repository .*v1 install viewer' "$trial/calls"
grep -aq file "$trial/index"
STAGE=42 check 42 install
reject_build
mv .build cache
ln -s cache .build
check 1 install
grep -q 'symlinked cache' "$trial/output"
unlink .build
mv cache .build
reject_build
mv "$viewer" "$trial/away"
check 1 install --viewer
check 1 verify --viewer
test ! -s "$trial/calls"
STATUS=42 EDIT=yes check 42 verify
grep -q 'exit 99' build.sh
EDIT=yes check 0 verify
echo "Launcher checks passed"
