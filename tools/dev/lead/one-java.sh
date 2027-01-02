#!/bin/bash
# One small Java job at a time over all agents: tools/dev/lead/one-java.sh <java|javac|python ...>. Refuses heaps above 900 MB. First come, first served: each
# caller leaves a ticket and only the oldest living one asks for the lock. A dead holder is cleared, and so is a lock without a pid that is older than 4 minutes
# while no Java runs (somebody made it by hand and was stopped).
L=${TMPDIR:-/tmp}/lc-javac.lock; Q=${TMPDIR:-/tmp}/lc-javac.queue
if echo "$*" | grep -qiE 'gradlew|Xmx([1-9][0-9]{3,}m|[1-9][0-9]*g)'; then echo "lc-javac: no Gradle and no heap above 900m here"; exit 2; fi
mkdir -p "$Q"; T=$Q/$(date +%s%N)-$$; : > "$T"; trap 'rm -f "$T"' EXIT
first() {
  local t; for t in "$Q"/*; do
    [ "$t" = "$T" ] && return 0
    [ -e "$t" ] || continue
    kill -0 "${t##*-}" 2>/dev/null && return 1
    rm -f "$t"
  done
  return 0
}
until first && mkdir $L 2>/dev/null; do
  o=$(cat $L/pid 2>/dev/null)
  if [ -n "$o" ]; then kill -0 "$o" 2>/dev/null || { rm -f $L/pid; rmdir $L 2>/dev/null; }
  elif [ -n "$(find $L -maxdepth 0 -mmin +4 2>/dev/null)" ] && ! tasklist 2>/dev/null | grep -qiE '^javac?\.exe'; then rmdir $L 2>/dev/null; fi
  sleep 2
done
echo $$ > $L/pid; trap 'rm -f "$T" $L/pid; rmdir $L' EXIT; rm -f "$T"
"$@"
