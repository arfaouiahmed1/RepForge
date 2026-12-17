#!/usr/bin/env bash
# Checks commit messages against the rules in CONTRIBUTING.md.
# Usage: check-commit-msg.sh FILE                  (git commit-msg hook)
#        check-commit-msg.sh --range A..B          (CI: every commit in the range)
#        check-commit-msg.sh --subject "type: ..." (CI: pull request title)
set -euo pipefail

types='feat|fix|perf|refactor|docs|test|build|ci|chore|revert'
pattern="^(${types})(\([a-z0-9-]+\))?!?: [a-z0-9].*[^.]$"
banned_words='enhance|leverage|robust|seamless|comprehensive|streamline'
status=0

check_subject() {
    local subject=$1 where=$2
    if [[ ! $subject =~ $pattern ]]; then
        echo "$where: '$subject' must look like 'type(scope): lower-case summary', type one of ${types//|/, }, no full stop" >&2
        status=1
    elif ((${#subject} > 72)); then
        echo "$where: summary is ${#subject} characters, keep it to 72" >&2
        status=1
    elif grep -qiwE "$banned_words" <<<"$subject"; then
        echo "$where: say what changed instead of '$(grep -oiwE "$banned_words" <<<"$subject" | head -1)'" >&2
        status=1
    fi
}

check_body() {
    local body=$1 where=$2
    if grep -qiE 'noreply@anthropic\.com' <<<"$body"; then
        echo "$where: remove AI attribution trailers" >&2
        status=1
    fi
}

case "${1:-}" in
    --range)
        while read -r sha; do
            check_subject "$(git log -1 --format=%s "$sha")" "${sha:0:7}"
            check_body "$(git log -1 --format=%b "$sha")" "${sha:0:7}"
        done < <(git rev-list --no-merges "$2")
        ;;
    --subject)
        check_subject "$2" "title"
        ;;
    *)
        file=${1:?usage: check-commit-msg.sh FILE | --range A..B | --subject TEXT}
        message=$(grep -v '^#' "$file")
        check_subject "$(head -n1 <<<"$message")" "commit"
        check_body "$(tail -n +2 <<<"$message")" "commit"
        ;;
esac

exit "$status"
