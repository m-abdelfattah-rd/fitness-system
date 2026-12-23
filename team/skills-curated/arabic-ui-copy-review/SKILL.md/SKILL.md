---
name: arabic-ui-copy-review
description: Use before merging any user-visible Arabic text, label, dialog or error message: a review pass that catches mixed dialects, untranslated Latin, wrong grammatical gender for numbers, and messages that describe the implementation instead of what happened.
---

# Arabic UI copy review

## When to use
- A PR adds or changes a string in `res/values/strings*.xml` or a hardcoded Arabic literal.
- A dialog, empty state, error message or snackbar is new.
- A screen shows English or transliterated words that were never decided.
- Before a release: the copy sweep.

**Not for**: numerals and separators (arabic-numeral-format-contract), reading order (rtl-reading-order-test), or translation of documentation.

## The rule
The app speaks Egyptian Arabic, addresses the user directly, and names what happened and what to do next. A message never exposes a code path ("failed to parse"), never blames the user, and never leaves a Latin word where an Arabic one exists unless the Latin word is what the user calls the thing.

## Steps
1. Collect the strings the change touches:
       git diff --unified=0 -- 'app/src/main/res/values*/strings*.xml' | grep -E '^\+\s*<string'
       grep -rnE '"[^"]*[A-Za-z]{3,}[^"]*"' app/src/main/java/com/mohammad/sport/ui --include=*.kt | head -40
   The second command finds hardcoded Latin text in Compose, which should be a resource.
2. Check the five failure shapes, one pass each:
   - **Untranslated or transliterated**: a Latin word that has a normal Arabic equivalent (e.g. "Save" instead of "حفظ").
   - **Register**: Modern Standard Arabic in a place where the app elsewhere speaks Egyptian ("لم يتم العثور" vs "مش لاقيين"): match the surrounding screen, and record which register won.
   - **Number agreement**: ١ يوم / ٣ أيام / ١١ يومًا: check the plural form actually used by the string, and that `plurals` is used where the count varies.
   - **Gender**: the app addresses Medo (male); "سجّلت" not "سجّلتِ", and verbs agree.
   - **Implementation leakage**: "Unsupported backup format", "Column mismatch", "null" reaching a user.
3. Rewrite each finding to say what happened and what to do: "النسخة الاحتياطية دي من إصدار أقدم ومش متوافقة. حدّث التطبيق الأول أو استخدم نسخة أحدث." beats "Unsupported backup format".
4. Keep one term per concept across the app (يوميات، لوحة، أهداف، نسخ). Add the term to the table below when you introduce it, so the next screen does not invent a synonym.
5. Put every user-visible string in a resource, even the ones that look temporary. Hardcoded Arabic in a composable cannot be reviewed or translated, and `Screens.kt`/`Content.kt` already mix both styles.
6. Render the screen and read it as a user would, in `ar-rEG` qualifiers, at 411dp width: truncation and ellipsis are copy defects too.
7. Note the review outcome in the PR: the list of strings changed, and the reason for each change.

## Failure modes this prevents
- A dialog that tells the user "Unsupported backup format" and nothing else.
- Three words for the same screen across tabs, so search and muscle memory fail.
- A plural that reads wrong at 11 (Arabic has dual and 11+ forms).
- Latin text that is really an untranslated leftover from a ported screen.

## Evidence required before done
- The diff of strings changed, with the old text quoted next to the new.
- The register decision for the screen (Egyptian or MSA) and where it is recorded.
- A render of each affected screen in `ar-rEG`.
- Any term added to the glossary, with its one-line definition.

## Relation to the existing library
- Extends team/skills/arabic-rtl-best-practices and .github/skills/ui/android-localization-per-app-language: they cover localization mechanics and direction; **this skill wins** on the words themselves for this app. Use theirs for resource structure and locale switching.
- Extends .github/skills/ui/android-mobile-frontend-design for tone and hierarchy, not for Arabic wording.
