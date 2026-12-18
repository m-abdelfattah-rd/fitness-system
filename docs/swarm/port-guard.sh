#!/usr/bin/env bash
# swarm/port-guard.sh — يمنع اختراع شاشة أو جدول مش موجود في PORT-MAP.
# كل ملف جديد في ui/screens أو data/entity لازم سطر في swarm/PORT-MAP.tsv.
set -u
MAP="docs/swarm/PORT-MAP.tsv"
BASE="${BASE_REF:-origin/main}"
FILES=$(git diff --name-only --diff-filter=A "$BASE"...HEAD 2>/dev/null)
[ -z "$FILES" ] && { echo "PORT: مفيش ملفات جديدة"; exit 0; }

FAIL=0
while IFS= read -r f; do
  [ -z "$f" ] && continue
  case "$f" in
    *ui/screens/*.kt|*data/entity/*.kt)
      if ! cut -f3 "$MAP" | grep -qxF "$f"; then
        echo "PORT FAIL: $f — مفيش سطر ليه في $MAP (ممنوع اختراع شاشة/جدول)"
        FAIL=1
      else
        echo "OK   $f  (مسجل في PORT-MAP)"
      fi
      ;;
  esac
done <<< "$FILES"

if [ $FAIL -ne 0 ]; then
  echo "---"
  echo "القاعدة: المرجع SparkyFitness. أضف السطر (source → target) أو استخدم الموجود."
  exit 1
fi
echo "PORT OK"
