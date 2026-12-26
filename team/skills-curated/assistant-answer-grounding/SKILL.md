---
name: assistant-answer-grounding
description: Use when changing the rules-based assistant, its snapshot, or any answer it gives about the user's data: every answer must be traceable to a stored value, and a missing value must be named rather than filled.
---

# Assistant answers grounded in stored data

## When to use
- Editing `domain/Assistant.kt`, `ui/AssistantScreen.kt`, or `AppViewModel.buildAssistantSnapshot()`.
- Adding a question, a chip or an answer template.
- Deciding what the optional on-device LLM (#219) may say.
- A user reports an answer that does not match their data.

**Not for**: the nutrition maths (domain-single-source-of-truth), or the LLM runtime (team/skills/litert-lm).

## The state this skill exists to fix
`AssistantSnapshot` is built from real reads: meals, foods, weights, water, target, burn. The builder already refuses to invent some values (a comment says a missing workout accessor leaves `lastWorkout` null "instead of being invented"), and `AssistantTest.kt` covers the rules. The risks that remain:
- `runCatching { ... }.getOrNull()` around the target and the burn: a failure becomes a missing value with no reason.
- `totalIncomplete` is computed and, as far as the UI is concerned, unused: an answer can be built on a day whose macro totals are partial.
- #219 adds an LLM whose text must never become a number the app displays.

## The rule
An answer sentence is a template over stored values, and every value it prints is either present in the snapshot or named as missing. The assistant never estimates, never rounds up a partial day into a full one, and never lets generated text supply a number.

## Steps
1. Read the snapshot and the rules:
       sed -n '1,120p' app/src/main/java/com/mohammad/sport/domain/Assistant.kt
       sed -n '1,80p' app/src/test/java/com/mohammad/sport/AssistantTest.kt
2. For every number an answer can contain, write down its source field in the snapshot. If a field is null, the template must choose a missing-answer branch, not a default.
3. Make incompleteness loud: if `totalIncomplete` (or `entriesWithMissingValues`) is non-zero, the answer says the day's totals are partial, and does not print a total as if it were final.
4. Keep the assistant's numbers identical to the screen's: the same `CalorieEngine` results, the same rounding, the same formatter (arabic-numeral-format-contract).
5. For the LLM path (#219): the model may rephrase a sentence built from the snapshot, and may not introduce a number that is not in the snapshot. Enforce it mechanically: after generation, scan the output for digits that do not appear in the snapshot values; if any appear, fall back to the template answer.
6. Test the branches that matter: a day with no meals, a day with unknown grams, a missing weight, a missing target, and a day with a workout. One assertion per branch on the exact sentence.
7. Test the LLM guard with a deliberately wrong completion (a fake model that returns "you ate 3000 kcal") and assert the fallback.

## Failure modes this prevents
- An assistant that answers a confident number on a day where half the meals have unknown grams.
- A generated sentence inventing a calorie total.
- Two different numbers for the same day, one on the dashboard and one in the assistant.
- A failure in the target calculation reading as "no target set".

## Evidence required before done
- The template-to-field map, quoted or as a table.
- One test per branch, with the expected sentence.
- The LLM guard test and its fallback behaviour.
- A note on how the assistant's number is proved equal to the screen's.

## Relation to the existing library
- Extends team/skills/litert-lm (on-device LLM runtime): **this skill wins** on what the assistant may say. Use theirs for model loading and threading.
- Extends team/skills/compose-state-integrity for the snapshot state and .github/skills/other/android-rag-local for retrieval patterns, if retrieval is ever added.
