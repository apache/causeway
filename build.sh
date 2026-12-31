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
die() { echo "$1" >&2; exit "${2:-1}"; }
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
platform=$(docker info --format '{{.OSType}}/{{.Architecture}}') || die "Start a Linux Docker engine to verify $image" "$?"
case "$platform" in
    linux/arm64|linux/aarch64|linux/amd64|linux/x86_64) ;;
    *) die "Unsupported Docker platform: $platform" ;;
esac

scope=core
[[ $viewer == none ]] || scope=viewer
log=$(mktemp "${TMPDIR:-/tmp}/causeway-$action.XXXXXXXX")
echo "Build log: $log"

indexes() {
    git ls-files --stage -z || return "$?"
    printf '\0'
    if [[ $scope == viewer ]]; then
        git -C "$path" ls-files --stage -z || return "$?"
        printf '\0'
    fi
}

# Finish the transfer before allowing Maven to see any sources.
run_build() {
    local version cache owner
    local args=(--rm -i --pull=never --shm-size=1g --cpus=4)
    if [[ $pull == never ]]; then echo "Local image trial (no registry pull)"; fi
    echo "Core $core viewer $viewer image $image platform $platform"
    version=$(docker run --rm --network none --pull="$pull" "$image" causeway-build --interface) &&
        [[ $version == 1 ]] ||
        die "Cannot use $image. Require causeway-build v1. Check Docker access and select a compatible digest or local image ID." "$?"

    inputs=$(mktemp "${TMPDIR:-/tmp}/causeway-inputs.XXXXXXXX")
    trap 'rm -f "$inputs"' EXIT
    if [[ $action == install ]]; then
        cache="$(pwd -P)/.build/maven-repository"
        [[ ! -L .build && ! -L $cache ]] || die "Refusing a symlinked cache directory: $cache"
        mkdir -p "$cache"
        owner="$(id -u):$(id -g)"
        echo "Working-tree contents of indexed files. Maven repository: $cache"
        indexes | docker run --rm -i --pull=never --network none --user "$owner" \
            --mount "type=bind,src=$(pwd -P),dst=/source,readonly" \
            "$image" causeway-build v1 stage "$scope" > "$inputs" ||
            die "Source staging failed. Check Git, Docker file sharing and the read-only source mount." "$?"
        args+=(--user "$owner" --mount "type=bind,src=$cache,dst=/repository")
    else
        echo "Committed inputs only. Local edits and markers excluded."
        git archive --format=tar "$core" > "$inputs" || die "Core archive failed" "$?"
        if [[ $scope == viewer ]]; then
            git -C "$path" archive --format=tar --prefix="$path/" "$viewer" >> "$inputs" ||
                die "Viewer archive failed" "$?"
        fi
    fi
    docker run "${args[@]}" "$image" causeway-build v1 "$action" "$scope" < "$inputs"
}
run_build 2>&1 | tee "$log"; exit $?
