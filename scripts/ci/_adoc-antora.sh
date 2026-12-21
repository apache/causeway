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

PLAYBOOK_FILE=$1

if [ -z "$PROJECT_ROOT_PATH" ]; then
  echo "\$PROJECT_ROOT_PATH must be set" >&2
  exit 1
fi

if [ -z "$PLAYBOOK_FILE" ]; then
  PLAYBOOK_FILE=antora/playbooks/site.yml
fi

if [ ! -f "$PLAYBOOK_FILE" ]; then
  echo "Playbook file '$PLAYBOOK_FILE' does not exist" >&2
  exit 1
fi

echo "\$PLAYBOOK_FILE = $PLAYBOOK_FILE"

# Antora reads a submodule as its own repository. Only include the pinned checkout.
PLAYBOOK=$(basename "$PLAYBOOK_FILE")
OUTPUT="$PROJECT_ROOT_PATH/$PLAYBOOK"
VIEWER=viewers/webcomponents
if grep -q 'BEGIN optional webcomponents' "$PLAYBOOK_FILE"; then
  pin=$(git -C "$PROJECT_ROOT_PATH" ls-tree HEAD -- "$VIEWER" | awk '$1 == "160000" {print $3}')
  if [ -n "$pin" ] && [ -e "$PROJECT_ROOT_PATH/$VIEWER/.git" ]; then
    actual=$(git -C "$PROJECT_ROOT_PATH/$VIEWER" rev-parse HEAD) || exit 1
    if [ "$actual" != "$pin" ]; then
      echo "$VIEWER HEAD $actual differs from the recorded pin $pin" >&2
      exit 1
    fi
    cp "$PLAYBOOK_FILE" "$OUTPUT" || exit 1
  elif [ -z "$pin" ] && [ -f "$PROJECT_ROOT_PATH/$VIEWER/adoc/antora.yml" ]; then
    # The pre-extraction source layout still belongs to the parent repository.
    sed -e 's|url: ./viewers/webcomponents$|url: .|' -e 's|start_path: adoc$|start_path: viewers/webcomponents/adoc|' "$PLAYBOOK_FILE" > "$OUTPUT" || exit 1
  else
    sed -e '/BEGIN optional webcomponents/,/END optional webcomponents/d' -e '/with-webcomponents: true/d' "$PLAYBOOK_FILE" > "$OUTPUT" || exit 1
  fi
else
  cp "$PLAYBOOK_FILE" "$OUTPUT" || exit 1
fi

if [ -z "$REVISION" ]; then
  if [ ! -z "$SHARED_VARS_FILE" ] && [ -f "$SHARED_VARS_FILE" ]; then
    . $SHARED_VARS_FILE
    export $(cut -d= -f1 $SHARED_VARS_FILE)
  fi
fi
if [ -z "$REVISION" ]; then
  export REVISION="SNAPSHOT"
fi

#if [ -z "$ANTORA_CMD" ]; then
#  ANTORA_CMD=$(command -v antora 2>/dev/null)
#  if [ -z "$ANTORA_CMD" ]; then
##    ANTORA_CMD=$(npm bin)/antora #fails with unknown command 'bin' on ubuntu ... our CI build env
#    ANTORA_CMD="npx antora"
#  fi
#fi
ANTORA_CMD="npx antora"

echo "running antora ..."
echo "$ANTORA_CMD --redirect-facility static --stacktrace $PLAYBOOK"
export NODE_OPTIONS="--max-old-space-size=4096"
$ANTORA_CMD --redirect-facility static --stacktrace "$PLAYBOOK"
