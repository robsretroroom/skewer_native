#!/usr/bin/env bash
# Waits for the GitHub run of the newest commit, keeps its log, and puts its pictures into <log>.pics. Usage: wait.sh <log>   (needs gh; again after a timeout)
set -u
here="$(cd "$(dirname "$0")" && pwd)"; cd "$here" || exit 1
actions=repos/robsretroroom/skewer_native/actions; sha=$(git rev-parse HEAD); id=; state=
for i in $(seq 1 240); do
  read -r id state <<< "$(gh api "$actions/runs?head_sha=$sha" --jq '.workflow_runs[]|select(.name=="skewer-trial")|"\(.id) \(.status)"' 2> /dev/null | head -1)"
  [ "$state" = completed ] && break; sleep 15
done
[ "$state" = completed ] || { echo "still running, or no run for $sha"; exit 1; }
gh api "$actions/runs/$id/jobs" --jq '.jobs[]|[.name,.conclusion]|@tsv'
gh run view "$id" -R robsretroroom/skewer_native --log > "$1" 2>&1
grep -aE "e: file|error:|FAILED|AssertionError|STATE BAD|tests completed" "$1" | cut -f3 | cut -c30-400 | sort -u | head -60
grep -aoE "PICTURES?:? (changed|new|gone|[0-9]+ ).*" "$1" | grep -vE "gone (emu|dev)-" | sort -u
rm -rf "$1.pics"; python3 -I pictures.py log "$1" "$1.pics"
[ -z "$(gh api "$actions/runs/$id" --jq 'select(.conclusion!="success").conclusion')" ]
