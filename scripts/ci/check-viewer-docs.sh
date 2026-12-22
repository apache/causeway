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
# Exercise the playbook preparation without downloading the site UI.
set -euo pipefail
root=$(git rev-parse --show-toplevel)
temp=$(mktemp -d)
trap 'rm -rf "$temp"' EXIT
export PROJECT_ROOT_PATH="$temp"
export PATH="$temp:$PATH"
printf '#!/bin/sh\nexit 0\n' > "$temp/npx"
chmod +x "$temp/npx"
export GIT_AUTHOR_NAME=Test GIT_COMMITTER_NAME=Test
export GIT_AUTHOR_EMAIL=test@example.org GIT_COMMITTER_EMAIL=test@example.org
viewer=viewers/webcomponents
git init -q "$temp"
git -C "$temp" commit -qm empty --allow-empty
cd "$temp"

build_playbook() {
  bash "$root/scripts/ci/_adoc-antora.sh" "$root/antora/playbooks/$1"
}

for file in site.yml site-verify.yml; do
  build_playbook "$file"
  if grep -q webcomponents "$file"; then exit 1; fi
done

git init -q "$viewer"
git -C "$viewer" commit -qm first --allow-empty
pin=$(git -C "$viewer" rev-parse HEAD)
git update-index --add --cacheinfo "160000,$pin,$viewer"
git commit -qm pinned
for file in site.yml site-verify.yml; do
  build_playbook "$file"
  grep -q 'url: ./viewers/webcomponents$' "$file"
  grep -q 'with-webcomponents: true' "$file"
done
git -C "$viewer" commit -qm second --allow-empty
if build_playbook site-verify.yml 2> error.log; then exit 1; fi
grep -q "differs from the recorded pin $pin" error.log
