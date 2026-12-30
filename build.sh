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

set -euo pipefail
cd "$(dirname "$0")"
die() { echo "$*" >&2; exit 1; }
[[ $# -ge 1 && ( $1 == verify || $1 == install ) && ( $# == 1 || ( $# == 2 && $2 == --viewer ) ) ]] ||
    die "Usage: ./build.sh {verify|install} [--viewer]"
action=$1

core=$(git rev-parse --verify HEAD)
path=viewers/webcomponents
viewer=none
if [[ ${2:-} == --viewer ]]; then
    viewer=$(git rev-parse "$core:$path")
    actual=missing
    if [[ -e "$path/.git" ]] && [[ -z $(git -C "$path" rev-parse --show-prefix) ]]; then
        actual=$(git -C "$path" rev-parse --verify HEAD 2>/dev/null || echo missing)
    fi
    if [[ $action == install && $actual != missing ]]; then
        viewer=$actual
    fi
    [[ "$actual" == "$viewer" ]] ||
        die "Expected viewer $viewer, found $actual. Save local changes, then run git submodule update --init -- $path"
fi

# An image author can test an immutable local image ID before publication.
if [[ -n ${CAUSEWAY_LOCAL_IMAGE:-} ]]; then
    image=$CAUSEWAY_LOCAL_IMAGE
    [[ $image =~ ^sha256:[a-f0-9]{64}$ ]] || die "Expected a local image ID (sha256: followed by 64 hex digits)"
    pull=never
else
    image=$(git show "$core:scripts/ci/build-image.lock" 2>/dev/null) ||
        die "No published build image pinned yet. See the contributor guide for local image testing."
    [[ $image =~ ^[a-z0-9./:_-]+@sha256:[a-f0-9]{64}$ ]] || die "Invalid image digest: $image"
    pull=missing
fi
platform=$(docker info --format '{{.OSType}}/{{.Architecture}}') || die "Start a Linux Docker engine to verify $image"
case "$platform" in
    linux/arm64|linux/aarch64|linux/amd64|linux/x86_64) ;;
    *) die "Unsupported Docker platform: $platform" ;;
esac

docker_args=(--rm -i --pull="$pull" --shm-size=1g --cpus=4)
if [[ $action == install ]]; then
    command -v python3 >/dev/null || die "Install Python 3 to stage working-tree files."
    cache="$(pwd -P)/.build/maven-repository"
    [[ ! -L .build && ! -L $cache ]] || die "Refusing a symlinked cache directory: $cache"
    mkdir -p "$cache"
    docker_args+=(--user "$(id -u):$(id -g)" --mount "type=bind,src=$cache,dst=/repository")
fi

log=$(mktemp "${TMPDIR:-/tmp}/causeway-$action.XXXXXXXX")
echo "Build log: $log"
sources() {
    if [[ $action == install ]]; then
        python3 scripts/local/stage-install.py "$viewer"
        return
    fi
    git archive --format=tar "$core" || return 1
    if [[ $viewer != none ]]; then
        git -C "$path" archive --format=tar --prefix="$path/" "$viewer"
    fi
}
# Parse exit with the pipeline so a mid-build edit cannot extend this script.
{
    if [[ $pull == never ]]; then echo "Local image trial (no registry pull)"; fi
    if [[ $action == install ]]; then
        echo "Working-tree contents of indexed files. Maven repository: $cache"
    else
        echo "Committed inputs only. Local edits and markers excluded."
    fi
    echo "Core $core viewer $viewer image $image platform $platform"
    sources | docker run "${docker_args[@]}" "$image" bash -ec '
        test "$(id -u)" != 0
        cd "$(mktemp -d)"
        tar --ignore-zeros -xf -
        if [[ $2 == install ]]; then
            test -f .build/install-ready || { echo "Incomplete install inputs" >&2; exit 1; }
        fi
        exec bash scripts/ci/verify-container.sh "$1" "$2"
    ' "$action" "$viewer" "$action"
} 2>&1 | tee "$log"; exit $?
