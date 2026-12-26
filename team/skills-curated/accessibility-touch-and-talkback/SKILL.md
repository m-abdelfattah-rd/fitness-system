---
name: accessibility-touch-and-talkback
description: Use when a screen has small targets, unlabeled icons, or reads badly with TalkBack in Arabic. Covers semantics, content descriptions, touch targets, focus order and the tests that keep them.
---

# Accessibility: TalkBack, targets, focus order

## When to use
- A new screen or a new icon-only button.
- A control that is hard to hit (small chip, thin row, dense numeric pad).
- TalkBack reads a label as "button" or reads a number without its unit.
- Before a release: the accessibility sweep.

**Not for**: contrast and typography (theme-tokens-and-contrast), or Arabic wording (arabic-ui-copy-review).

## The rule
Every interactive element has a spoken name, a target of at least 48dp, and a focus order that matches the reading order. A screen is not done until it can be operated with TalkBack in Arabic without seeing it.

## Steps
1. Find the unlabeled and the small:
       grep -rn "IconButton\|Icon(" app/src/main/java/com/mohammad/sport/ui --include=*.kt | grep -v contentDescription | head -30
       grep -rn "clickable\|combinedClickable\|pointerInput" app/src/main/java/com/mohammad/sport/ui --include=*.kt | head -30
2. Add `contentDescription` for icon-only controls and remove it (`null`) for decorative icons. The description is the action in Arabic ("امسح الصنف"), not the icon name.
3. Merge semantics where a row is one control: `Modifier.semantics(mergeDescendants = true)` so TalkBack reads "٨٠ كجم، تعديل" instead of three fragments.
4. Touch targets: at least 48dp in both dimensions. A visually small chip gets `Modifier.minimumInteractiveComponentSize()` or padding that keeps the visual size but enlarges the target.
5. Focus order follows reading order. In RTL, the first focusable element is the rightmost of the top row: check with `Modifier.focusProperties { next = ... }` only if the default order is wrong, and prefer fixing the layout order instead.
6. Numbers and units are one utterance: `"٨٠ كيلوجرام"` not "٨٠" then "كيلوجرام". Compose merges by default inside a `Row` only if you let it; check with TalkBack.
7. Test what can be tested:
       compose.onNodeWithContentDescription("امسح الصنف").assertExists()
       compose.onNodeWithTag("meal-row").assertHeightIsAtLeast(48.dp)
   plus one manual pass with TalkBack in Arabic on the phone or emulator.
8. Add the guard: a test that fails when an `IconButton` in `ui/` has no `contentDescription` and no merged parent. A source scan is enough.

## Failure modes this prevents
- An icon-only save button that TalkBack calls "button".
- A 32dp chip that takes three taps.
- A macro tile read as two unrelated numbers, in the wrong order.
- A screen that traps focus in a sub-region.

## Evidence required before done
- The list of controls changed, with the description added.
- The target sizes, measured, for the controls that were too small.
- The test names, and the manual TalkBack pass (screen, what it read).
- The guard test, if added.

## Relation to the existing library
- Extends .github/skills/accessibility/android-compose-accessibility, .github/skills/accessibility/android-accessibility and team/skills/android-compose-accessibility: they cover semantics and accessibility APIs; **this skill wins** on the Arabic TalkBack pass and the target sizes in this app. Use theirs for API detail (note: the guillemroca variant references files that are not in this repo; see broken-reference-audit).
- Extends .github/skills/testing/android-compose-ui-testing for the assertions.
