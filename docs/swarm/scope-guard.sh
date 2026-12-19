#!/usr/bin/env bash
# swarm/scope-guard.sh — يمنع أي مقعد من تعديل ملف بره نطاقه.
# يُستخدم محليًا (bash swarm/scope-guard.sh <branch>) وفي CI.
set -u
BRANCH="${1:-${GITHUB_HEAD_REF:-}}"
OWNERS="docs/swarm/owners.tsv"
BASE="${BASE_REF:-origin/main}"

# الخريطة بتتقرأ من الفرع الأساسي مش من نسخة الفرع، عشان فرع بخريطة قديمة ما يعدّيش.
if git show "$BASE:docs/swarm/owners.tsv" > /tmp/owners-base.tsv 2>/dev/null; then
  OWNERS=/tmp/owners-base.tsv
  echo "SCOPE: خريطة الملكية من $BASE (مش من نسخة الفرع)"
fi

case "$BRANCH" in
  m1/*) SEAT="muse-1" ;;
  m2/*) SEAT="muse-2" ;;
  m3/*) SEAT="muse-3" ;;
  sw/*) SEAT="instinct" ;;
  *)
    LEGACY=$(awk -F'\t' -v b="$BRANCH" '$1=="legacy-prefix" && index(b,$2)==1 {print $2}' "$OWNERS" 2>/dev/null | head -1)
    if [ -n "$LEGACY" ]; then
      echo "SCOPE: فرع قديم ($BRANCH) — فحص الملكية متخطّى (legacy-prefix '$LEGACY' في owners.tsv). الفرع ده اتفتح قبل الحراس."
      exit 0
    fi
    echo "SCOPE FAIL: الفرع '$BRANCH' لازم يبدأ بـ m1/ أو m2/ أو m3/ أو sw/"; exit 1 ;;
esac

FILES=$(git diff --name-only "$BASE"...HEAD 2>/dev/null)
[ -z "$FILES" ] && FILES=$(git diff --name-only HEAD~1 2>/dev/null)
[ -z "$FILES" ] && { echo "SCOPE: مفيش ملفات متغيرة"; exit 0; }

owner_of() {
  local f="$1" best="" bestlen=-1 o path
  while IFS=$'\t' read -r path o; do
    case "$path" in \#*|"") continue ;; esac
    case "$f" in
      "$path"*) if [ ${#path} -gt $bestlen ]; then best="$o"; bestlen=${#path}; fi ;;
    esac
  done < "$OWNERS"
  [ -z "$best" ] && best="instinct"
  printf '%s' "$best"
}

FAIL=0
while IFS= read -r f; do
  [ -z "$f" ] && continue
  o=$(owner_of "$f")
  if [ "$o" = "all" ]; then
    case "$f" in
      team/log.md) echo "OK      $f  ($SEAT, append-only)" ; continue ;;
      team/reports/*) case "$f" in *"$SEAT"*) echo "OK      $f  ($SEAT)"; continue ;; *) echo "SCOPE FAIL: $f — تقاريرك بس باسمك ($SEAT)"; FAIL=1; continue ;; esac ;;
    esac
  fi
  if [ "$o" != "$SEAT" ]; then
    echo "SCOPE FAIL: $f — مالكه $o وأنت $SEAT"
    FAIL=1
  else
    echo "OK      $f  ($SEAT)"
  fi
done <<< "$FILES"

if [ $FAIL -ne 0 ]; then
  echo "---"
  echo "اقرأ SWARM.md القسم 3. الطريق الصحيح: issue بعنوان 'handoff: <owner> — <المطلوب>'."
  exit 1
fi
echo "SCOPE OK — كل الملفات داخل نطاق $SEAT"
