#!/usr/bin/env bash
# slice-gate (#272): الشريحة أكبر من 400 سطر أو 15 ملف = أحمر.
#   --self-test  بيختبر منطق العدّ والحكم نفسه، وممكن يفشل (وده المطلوب).
#   --check      بيقيس تغييرات الـPR الحقيقية مقابل الـbase.
set -euo pipefail

MAX_LINES=400
MAX_FILES=15

summary() {
  if [ -n "${GITHUB_STEP_SUMMARY:-}" ]; then printf '%s\n' "$1" >> "$GITHUB_STEP_SUMMARY"; fi
  return 0
}

# exemption_reason <body> → نص السبب المكتوب في «Slice-exemption: ...» (فاضي لو مفيش)
exemption_reason() {
  printf '%s\n' "${1:-}" \
    | grep -iE '^[[:space:]]*slice-exemption:' \
    | head -1 \
    | sed -E 's/^[[:space:]]*[Ss][Ll][Ii][Cc][Ee]-[Ee][Xx][Ee][Mm][Pp][Tt][Ii][Oo][Nn]:[[:space:]]*//' \
    | sed -E 's/[[:space:]]+$//' || true
}

# measure <numstat> <name-only> → "أسطر ملفات"
# الأسطر = مجموع الإضافات والحذف من numstat. الملف الثنائي بيطلع «-» فيطلع صفر سطر.
measure() {
  local numstat="${1:-}" names="${2:-}" lines files
  lines=$(printf '%s\n' "$numstat" | awk -F'\t' '
    NF >= 3 {
      if ($1 ~ /^[0-9]+$/) l += $1
      if ($2 ~ /^[0-9]+$/) l += $2
    }
    END { print l + 0 }')
  files=$(printf '%s\n' "$names" | grep -c . || true)
  printf '%s %s\n' "$lines" "$files"
}

# oversize <أسطر> <ملفات> → 0 جوه الحد، 1 أكبر من الحد
oversize() {
  local lines="$1" files="$2"
  [ "$lines" -gt "$MAX_LINES" ] && return 0
  [ "$files" -gt "$MAX_FILES" ] && return 0
  return 1
}

# verdict <أسطر> <ملفات> [سبب الإعفاء] → 0 مسموح، 1 مرفوض
# الشريحة الكبيرة بتعدّي بس بإعفاء مكتوب سببه؛ إعفاء من غير سبب = مرفوض.
verdict() {
  local lines="$1" files="$2" reason="${3:-}"
  if ! oversize "$lines" "$files"; then return 0; fi
  [ -n "$reason" ] && return 0
  return 1
}

self_test() {
  local fails=0 report=""
  ok() { echo "ok   $1"; report="${report}- ok: $1"$'\n'; }
  bad() { echo "FAIL $1"; report="${report}- **FAIL**: $1"$'\n'; fails=$((fails + 1)); }

  # expect <الاسم> <numstat> <names> <allow|deny> [نص الإعفاء] [used|unused]
  expect() {
    local got lines files reason state
    read -r lines files <<< "$(measure "$2" "$3")"
    reason=$(exemption_reason "${5:-}")
    got=deny
    if verdict "$lines" "$files" "$reason"; then got=allow; fi
    state=unused
    if oversize "$lines" "$files" && [ -n "$reason" ]; then state=used; fi
    if [ "$got" != "$4" ]; then
      bad "$1 (متوقع $4، طلع $got — $lines سطر، $files ملف)"
    elif [ -n "${6:-}" ] && [ "$state" != "$6" ]; then
      bad "$1 (متوقع الإعفاء $6، طلع $state)"
    else
      ok "$1 ($lines سطر، $files ملف، إعفاء $state)"
    fi
  }

  local i n400 n401 f15 f16
  n400=""
  for i in $(seq 1 400); do n400="${n400}1	0	f.txt"$'\n'; done
  n401="${n400}1	0	f.txt"$'\n'
  f15=""
  for i in $(seq 1 15); do f15="${f15}1	0	f${i}.txt"$'\n'; done
  f16="${f15}1	0	f16.txt"$'\n'

  expect "400 سطر بالظبط مسموح" "$n400" "f.txt" allow
  expect "401 سطر مرفوض" "$n401" "f.txt" deny
  expect "15 ملف بالظبط مسموح" "$f15" "$(printf 'f%s.txt\n' $(seq 1 15))" allow
  expect "16 ملف مرفوض" "$f16" "$(printf 'f%s.txt\n' $(seq 1 16))" deny
  expect "ملف ثنائي مش بيتحسب أسطر" $'-\t-\timage.png' "image.png" allow
  expect "مجموع ملفات بيعدّي 400" $'250\t0\ta.txt\n0\t200\tb.txt' $'a.txt\nb.txt' deny
  expect "حذف كتير بيعدّي 400" $'0\t401\ta.txt' "a.txt" deny
  expect "شريحة كبيرة بإعفاء مكتوب مسموحة" "$n401" "f.txt" allow "Slice-exemption: 50 ملف skill جديد، شريحة واحدة متفق عليها" used
  expect "شريحة كبيرة من غير إعفاء مرفوضة" "$n401" "f.txt" deny "" unused
  expect "Slice-exemption من غير سبب مرفوض" "$n401" "f.txt" deny "Slice-exemption:" unused
  expect "إعفاء من غير شريحة كبيرة = مش مستخدم" "$n400" "f.txt" allow "Slice-exemption: سبب" unused

  summary "### slice-gate · self-test"$'\n'"$report"
  if [ "$fails" -gt 0 ]; then
    echo "self-test: $fails فشل — المنطق مش سليم."
    summary "**النتيجة:** $fails فشل."
    exit 1
  fi
  echo "self-test: كله نجح."
  summary "**النتيجة:** كله نجح."
}

check() {
  : "${BASE_REF:?BASE_REF مطلوب}"
  git fetch --no-tags --quiet origin "$BASE_REF"
  local range="origin/$BASE_REF...HEAD" numstat names lines files
  numstat=$(git diff --numstat "$range")
  names=$(git diff --name-only "$range")

  if [ -z "$names" ]; then
    echo "مفيش ملفات متغيّرة."
    summary "### slice-gate"$'\n'"مفيش ملفات متغيّرة."
    exit 0
  fi

  read -r lines files <<< "$(measure "$numstat" "$names")"
  local reason exempted=0
  reason=$(exemption_reason "${PR_BODY:-}")
  echo "الشريحة: $lines سطر · $files ملف (الحد $MAX_LINES سطر · $MAX_FILES ملف)"
  summary "### slice-gate"$'\n'"- أسطر: $lines (الحد $MAX_LINES)"$'\n'"- ملفات: $files (الحد $MAX_FILES)"

  if oversize "$lines" "$files" && [ -n "$reason" ]; then
    exempted=1
    echo "إعفاء مكتوب: $reason"
    echo "::notice::الشريحة معفاة بسبب مكتوب: $reason"
    summary "- **إعفاء مستخدم**: نعم"$'\n'"- السبب: $reason"$'\n'"- الزيادة: $((lines > MAX_LINES ? lines - MAX_LINES : 0)) سطر، $((files > MAX_FILES ? files - MAX_FILES : 0)) ملف"
  elif oversize "$lines" "$files"; then
    echo "الشريحة كبيرة ومفيش «Slice-exemption:» بسبب مكتوب في وصف الـPR."
    summary "- إعفاء مستخدم: لا"
  else
    [ -n "$reason" ] && summary "- إعفاء مكتوب بس مش مستخدم (الشريحة جوه الحد)"
  fi
  echo "شرائح معفاة في الرن ده: $exempted"
  summary "- عدد الشرائح المعفاة في الرن: $exempted"

  if ! verdict "$lines" "$files" "$reason"; then
    if [ "$lines" -gt "$MAX_LINES" ]; then
      echo "::error::الشريحة $lines سطر — أكبر من $MAX_LINES بـ $((lines - MAX_LINES))."
    fi
    if [ "$files" -gt "$MAX_FILES" ]; then
      echo "::error::الشريحة $files ملف — أكبر من $MAX_FILES بـ $((files - MAX_FILES))."
    fi
    summary "**النتيجة:** مرفوضة — تتقسم لشرائح أصغر."
    exit 1
  fi
  echo "الشريحة جوه الحد."
  summary "**النتيجة:** مسموحة."
}

case "${1:---check}" in
  --self-test) self_test ;;
  --check) check ;;
  *) echo "usage: $0 --self-test|--check" >&2; exit 2 ;;
esac
