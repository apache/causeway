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

set -euo pipefail
cd -P -- "$(dirname "$0")"
unset GIT_DIR GIT_WORK_TREE GIT_INDEX_FILE GIT_COMMON_DIR
export GIT_NO_LAZY_FETCH=1 GIT_TERMINAL_PROMPT=0 GIT_OPTIONAL_LOCKS=0

usage() {
    local bold='' reset=''
    if [[ -t 1 && ${TERM:-dumb} != dumb && -z ${NO_COLOR:-} ]]; then
        bold=$'\033[1m'
        reset=$'\033[0m'
    fi
    cat <<EOF
${bold}Apache Causeway submodules${reset}

${bold}Usage${reset}
  ./submodules.sh <command> [option]

${bold}Commands${reset}
  status           Compare committed pins with cached upstream tips.
  status --fetch   Refresh upstream tips before comparing.

  update           Fetch and preview fast-forward updates.
  update --apply   Fast-forward clean, detached checkouts and stage the pins.

  -h, --help       Show this help.

${bold}Reading the table${reset}
  Expected         Submodule commit recorded in Core HEAD.
  Actual           Commit checked out in the submodule.
  Core baseline    Core revision each of those viewer commits tests against.

${bold}Review an update${reset}
  ./submodules.sh update           # Review the proposed revisions
  ./submodules.sh update --apply   # Apply only if the tips still match
  git diff --cached --submodule=log  # Inspect staged changes

Only changed submodule pins are staged. Review and test before committing.
EOF
}
die() { echo "Submodules: $*" >&2; exit 1; }
case "$#:$*" in
    1:--help|1:-h) usage; exit 0 ;;
    1:status|2:'status --fetch'|1:update|2:'update --apply') ;;
    *) usage >&2; exit 2 ;;
esac

head=$(git rev-parse HEAD)
plan=$(git rev-parse --git-path causeway-submodules.plan)
mode=$1
option=${2:-}
if [[ $mode == update ]]; then
    git diff --quiet HEAD -- .gitmodules || die 'Review .gitmodules changes first.'
    if [[ $option == --apply && ! -f $plan ]]; then die 'Preview with ./submodules.sh update first.'; fi
fi

row() {
    printf '%-21s  %-12s  %-12s  %-10s  %-7s  %-14s  %-12s  %8s  %s\n' "$@"
}

baseline() {
    local sha
    if [[ $2 =~ ^[0-9a-f]{40}$ ]] && sha=$(git -C "$1" show "$2:.github/framework-revision" 2>/dev/null); then
        [[ $sha =~ ^[0-9a-f]{40}$ ]] || die "Invalid viewer framework revision at $2"
        echo "$sha"
    else
        echo -
    fi
}

# Return behind and age to the caller. Baseline comparisons use local copies
# so they cannot affect the fast-forward check for the viewer.
comparison() {
    local path=$1 pin=$2 tip=$3 stamp seconds counts ahead
    age=- behind=-
    if [[ $pin != - ]] && stamp=$(git -C "$path" log -1 --no-show-signature --format=%ct "$pin" 2>/dev/null); then
        seconds=$(( $(date +%s) - stamp ))
        if (( seconds < 0 )); then age=future
        elif (( seconds < 3600 )); then age='<1h'
        elif (( seconds < 86400 )); then age=$((seconds / 3600))h
        else age=$((seconds / 86400))d
        fi
        if [[ $pin == "$tip" ]]; then
            behind=0
        elif [[ $tip != - && $(git -C "$path" rev-parse --is-shallow-repository) == false ]]; then
            counts=$(git -C "$path" rev-list --left-right --count "$pin...$tip")
            read -r ahead behind <<< "$counts"
            if (( ahead > 0 )); then
                if (( behind > 0 )); then behind=diverged; else behind=ahead; fi
            fi
        fi
    fi
}

fetch_tip() {
    git -C "$1" fetch --quiet --no-tags --no-prune --no-recurse-submodules \
        --no-write-fetch-head --refmap= origin "+refs/heads/$2:refs/remotes/origin/$2" ||
        die "$1: fetch failed for origin/$2"
}

report_baseline() {
    local expected checked_out proposed core_tip behind age
    expected=$(baseline "$1" "$2")
    checked_out=$(baseline "$1" "$3")
    proposed=$(baseline "$1" "$4")
    if [[ $option == --fetch ]] && git remote get-url origin >/dev/null 2>&1; then
        fetch_tip . main
    fi
    core_tip=$(git rev-parse --verify --quiet 'refs/remotes/origin/main^{commit}' || echo -)
    comparison . "$expected" "$core_tip"
    row '  Core baseline' "${expected:0:12}" "${checked_out:0:12}" - - \
        origin/main "${core_tip:0:12}" "$behind" "$age"
    if [[ $4 != - && $proposed != "$expected" ]]; then
        echo "  Viewer upstream uses Core baseline ${proposed:0:12}"
    fi
}

check_position() {
    local path=$1 pin=$2 target=$3 actual
    [[ $(git rev-parse HEAD) == "$head" && $(git rev-parse ":$path") == "$pin" ]] ||
        die "$path: Core HEAD or staged pin changed."
    if git -C "$path" symbolic-ref -q HEAD >/dev/null; then
        die "$path: expected a detached checkout. Preserve branch work first."
    fi
    actual=$(git -C "$path" rev-parse HEAD)
    [[ $actual == "$pin" || $actual == "$target" ]] || die "$path: unexpected checkout $actual"
    local changes
    changes=$(git -C "$path" status --porcelain --untracked-files=normal --ignore-submodules=none)
    [[ -z $changes ]] || die "$path: preserve local changes first."
}

# Read committed declarations. Never source configuration or a saved plan as shell code.
field() { git config --blob "$head:.gitmodules" --get "$1.$2"; }
keys=$(git config --blob "$head:.gitmodules" --name-only --get-regexp '^submodule\..*\.path$')
selection=$head
count=0
if [[ $mode == status && -z $option ]]; then echo 'Cached upstream tips (refresh with --fetch)'; fi
row Submodule Expected Actual Branch State Upstream Tip Behind Age
while IFS= read -r key; do
    name=${key%.path}
    path=$(field "$name" path)
    target=$(field "$name" branch || echo main)
    git check-ref-format "refs/heads/$target" || die "$path: invalid branch"
    [[ $(git ls-tree "$head" -- "$path") == "160000 commit "* ]] || die "$path: missing gitlink"
    pin=$(git rev-parse "$head:$path")
    staged=$(git rev-parse --verify --quiet ":$path" || echo unknown)
    if [[ ! -e $path/.git ]]; then
        row "$path" "${pin:0:12}" - - missing "origin/$target" - - -
        [[ $staged == "$pin" ]] || echo "  Staged pin: ${staged:0:12} (checkout missing)"
        [[ $mode == status ]] || die "Initialise with git submodule update --init -- $path"
        continue
    fi
    [[ ! -L $path/.git && $(git -C "$path" rev-parse --show-toplevel) == "$PWD/$path" ]] ||
        die "$path: unexpected repository"
    ref=refs/remotes/origin/$target
    if [[ $mode == update || $option == --fetch ]]; then
        url=$(field "$name" url)
        [[ $(git -C "$path" config --get-all remote.origin.url) == "$url" ]] || die "$path: unexpected origin"
        fetch_tip "$path" "$target"
    fi
    tip=$(git -C "$path" rev-parse --verify --quiet "$ref^{commit}" || echo -)
    actual=$(git -C "$path" rev-parse HEAD)
    branch=$(git -C "$path" symbolic-ref --short -q HEAD || echo detached)
    changes=$(git -C "$path" status --porcelain --untracked-files=normal --ignore-submodules=none)
    state=clean
    if [[ $actual != "$staged" ]]; then
        state=unstaged
    elif [[ $staged != "$pin" ]]; then
        state=staged
    fi
    [[ -z $changes ]] || state=dirty
    comparison "$path" "$pin" "$tip"
    row "$path" "${pin:0:12}" "${actual:0:12}" "$branch" "$state" \
        "origin/$target" "${tip:0:12}" "$behind" "$age"
    if [[ $actual != "$staged" ]]; then
        echo "  Staged pin: ${staged:0:12} differs from checkout"
    fi
    if [[ $path == viewers/webcomponents ]]; then
        report_baseline "$path" "$pin" "$actual" "$tip"
    fi
    if [[ $mode == update ]]; then
        [[ $behind =~ ^[0-9]+$ ]] || die "$path: cannot fast-forward ($behind)"
        check_position "$path" "$pin" "$tip"
        selection="$selection $pin $tip"
        if [[ $pin != "$tip" ]]; then
            paths[count]=$path pins[count]=$pin tips[count]=$tip
            count=$((count + 1))
        fi
    fi
done <<< "$keys"

[[ $mode == update ]] || exit 0
if (( count == 0 )); then
    echo 'All pins are current.'
    exit 0
fi
if [[ $option != --apply ]]; then
    printf '%s\n' "$selection" > "$plan"
    echo 'Review the tips above, then run ./submodules.sh update --apply.'
    exit 0
fi
[[ $(cat "$plan") == "$selection" ]] || die 'Selection changed. Preview again with ./submodules.sh update.'
for ((i=0; i<count; i++)); do
    check_position "${paths[i]}" "${pins[i]}" "${tips[i]}"
    git -C "${paths[i]}" checkout --quiet --detach --no-overwrite-ignore --no-recurse-submodules "${tips[i]}"
done
# Stage only after every checkout succeeds, in a single index update.
for ((i=0; i<count; i++)); do
    check_position "${paths[i]}" "${pins[i]}" "${tips[i]}"
    [[ $(git -C "${paths[i]}" rev-parse HEAD) == "${tips[i]}" ]] || die "Checkout changed. Review status."
done
git --literal-pathspecs add -- "${paths[@]}"
echo
echo 'Submodule pins staged. Review the changes and run the tests:'
echo '  git diff --cached --submodule=log'
echo '  mvn -Pviewer-webcomponents clean verify'
echo
echo 'If the tests pass, commit the updated pins:'
printf '  git commit --only --'
printf ' %q' "${paths[@]}"
printf '\n'
