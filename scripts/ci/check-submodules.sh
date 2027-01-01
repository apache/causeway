#!/bin/bash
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

# Exercise the real launcher with two file-only remotes.
set -euo pipefail
root=$(git rev-parse --show-toplevel)
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
export HOME=$tmp GIT_CONFIG_NOSYSTEM=1 GIT_ALLOW_PROTOCOL=file
unset GIT_CONFIG_GLOBAL GIT_DIR GIT_WORK_TREE GIT_INDEX_FILE
git config --global user.name Fixture
git config --global user.email fixture@example.invalid
git config --global commit.gpgsign false
git init -q -b main "$tmp/core"
cd "$tmp/core"
cp "$root/submodules.sh" .
v=viewers/webcomponents
for name in viewer extra; do
    git init -q -b main "$tmp/$name"
    git -C "$tmp/$name" commit -qm initial --allow-empty
done
git -C "$tmp/extra" branch -m stable
mkdir "$tmp/viewer/.github"
git commit -qm initial --allow-empty
first=$(git rev-parse HEAD)
echo "$first" > "$tmp/viewer/.github/framework-revision"
git -C "$tmp/viewer" add .
git -C "$tmp/viewer" commit -qm baseline
git submodule add -q "$tmp/viewer" "$v"
git submodule add -q -b stable "$tmp/extra" extra
git add .
git commit -qm pinned
git -C "$v" checkout -q --detach
git -C extra checkout -q --detach
pin=$(git -C "$v" rev-parse HEAD)
reject() {
    if ./submodules.sh update --apply > "$tmp/error" 2>&1; then
        echo "Unexpected success for $1" >&2; exit 1
    fi
    grep -Fq "$1" "$tmp/error" || { cat "$tmp/error"; exit 1; }
}
reject 'Preview'
second=$(git rev-parse HEAD)
git clone -q --bare . "$tmp/upstream"
git remote add origin "$tmp/upstream"
echo "$second" > "$tmp/viewer/.github/framework-revision"
git -C "$tmp/viewer" commit -qam changed
git -C "$tmp/extra" commit -qm advance --allow-empty
./submodules.sh status > "$tmp/out"
grep -Eq "^$v .+origin/main +[a-f0-9]{12} +0 " "$tmp/out"
./submodules.sh status --fetch > "$tmp/out"
grep -Eq "^ +Core baseline +${first:0:12} +${first:0:12} +- +- +origin/main +${second:0:12} +1 " "$tmp/out"
grep -Fq "Viewer upstream uses Core baseline ${second:0:12}" "$tmp/out"
grep -Eq "^$v .+origin/main +[a-f0-9]{12} +1 " "$tmp/out"
grep -Eq '^extra .+origin/stable +[a-f0-9]{12} +1 ' "$tmp/out"
./submodules.sh update
[[ $(git -C "$v" rev-parse HEAD) == "$pin" ]]
git -C "$tmp/viewer" commit -qm race --allow-empty
reject 'Selection changed'
./submodules.sh update
touch extra/draft
reject 'preserve local changes'
[[ $(git -C "$v" rev-parse HEAD) == "$pin" ]]
unlink extra/draft
git -C "$v" switch -qc work
reject 'detached'
git -C "$v" checkout -q --detach
echo staged > unrelated
git add unrelated
echo unstaged > unrelated
echo ignored-by-update > draft
./submodules.sh update --apply > "$tmp/applied"
grep -Fq 'git diff --cached --submodule=log' "$tmp/applied"
grep -Fq 'mvn -Pviewer-webcomponents clean verify' "$tmp/applied"
grep -Fxq "  git commit --only -- $v extra" "$tmp/applied"
[[ $(git -C "$v" rev-parse HEAD) == "$(git -C "$tmp/viewer" rev-parse HEAD)" ]]
[[ $(git -C extra rev-parse HEAD) == "$(git -C "$tmp/extra" rev-parse HEAD)" ]]
[[ $(git rev-parse ":$v") == "$(git -C "$v" rev-parse HEAD)" ]]
[[ $(git rev-parse :extra) == "$(git -C extra rev-parse HEAD)" ]]
[[ $(git show :unrelated) == staged && $(cat unrelated) == unstaged ]]
[[ $(git diff --cached --name-only) == "$(printf '%s\n' extra unrelated "$v")" ]]
./submodules.sh status > "$tmp/out"
grep -Eq "^ +Core baseline +${first:0:12} +${second:0:12} " "$tmp/out"
grep -Eq "^$v .+detached +staged " "$tmp/out"
reject 'staged pin'
git restore --staged "$v" extra
./submodules.sh status > "$tmp/out"
grep -Eq "^$v .+detached +unstaged " "$tmp/out"
grep -Fq "Staged pin: ${pin:0:12} differs from checkout" "$tmp/out"
git -C "$tmp/extra" checkout -q --orphan replacement
git -C "$tmp/extra" commit --allow-empty -qm unrelated
git -C "$tmp/extra" branch -f stable HEAD
./submodules.sh status --fetch > "$tmp/out"
grep -q diverged "$tmp/out"
git restore --staged "$v"
reject 'cannot fast-forward'
git clone -q . "$tmp/missing"
cd "$tmp/missing"
./submodules.sh status > "$tmp/out"
grep -Eq "^$v .+missing" "$tmp/out"
echo 'Submodule checks passed'
