#!/bin/bash
# Runs Gradle with the given tasks, retrying only when a dependency repository rate-limited the
# build or dropped the connection. Any other failure (a compile error, a failing test) is final.
# Usage: tools/gradle-retry.sh <tasks...>
set -uo pipefail

LOG=$(mktemp)
trap 'rm -f "$LOG"' EXIT

attempt=1
while :; do
	if bash ./gradlew "$@" --no-daemon --stacktrace 2>&1 | tee "$LOG"; then
		exit 0
	fi
	if [ "$attempt" -ge 3 ] ||
		! grep -qE "status code 429|Too Many Requests|timed out|Connection reset|temporarily unavailable|Unexpected end of file" "$LOG"; then
		exit 1
	fi
	echo "::notice::A dependency repository was unreachable (attempt $attempt of 3); retrying in 60 s"
	attempt=$((attempt + 1))
	sleep 60
done
