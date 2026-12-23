---
name: empty-and-error-states
description: Use when adding a screen or a data source to a screen: defines the empty, loading, missing, offline and error states, gives each a render, and stops a blank screen from being the error message.
---

# Empty, loading and error states

## When to use
- A new screen, list, card or dialog.
- A screen can show data from Room, from the network, or from a computation that may fail.
- A user reports "the screen is blank".
- Before a release: the state sweep.

**Not for**: the state type itself (viewmodel-state-contract), or the copy wording (arabic-ui-copy-review).

## The state this skill exists to fix
The project has already lost states once: after the theme shell landed, the add-food empty states disappeared and three Roborazzi tests failed (F-17), and the fix was made in the surface rather than in the tests. `docs/ui/captures/README.md` shows how many states are unrendered: several dialogs are "not rendered because driving the AlertDialog from Robolectric throws and takes the test task down". So the states exist in code only sometimes, and are rarely visible in the capture set.

## The rule
Every screen that can be empty, loading, missing or offline has a named composable branch for each state it can reach, one render per branch, and no state that renders as a bare `Box()`.

## Steps
1. List the states the screen can actually reach, from its data sources:
       grep -n "State\|Loading\|empty\|isEmpty\|Error" app/src/main/java/com/mohammad/sport/ui/UiState.kt | head -40
2. For each state write the composable branch, in `Content.kt` style (pure content takes state):
   - **loading**: a skeleton or a spinner with a label, never a blank screen
   - **empty with a next action**: "مفيش وجبات النهارده" plus the button that adds one
   - **missing input**: names what is missing and links to the screen that supplies it (weight, goal)
   - **offline**: says the local data is shown, and that search needs a connection
   - **error**: says what failed in user terms, with a retry
3. Keep the branch decisions in one place per screen; a screen that checks `isEmpty()` in three places will disagree with itself.
4. Render each branch: one `@Test` per state in the render class with its own state object (rtl-render-matrix), named `<screen>-<state>-ar.png`.
5. Test the transition, not just the still: a Compose test that starts empty and ends filled after the action.
6. Fix the dialogs that cannot be rendered: give them a state-only entry point (a content composable that takes `visible: Boolean`), so the render harness can capture them without driving the real `AlertDialog`. This is the structural fix for the "not rendered" rows in the captures README.
7. Sweep before a release: for every row in `docs/ui/captures/README.md` that says "not captured", either capture it or write the reason it cannot exist.

## Failure modes this prevents
- A blank screen where the error should be (F-17).
- An empty list with no way to fill it.
- A search screen that looks broken when offline, instead of saying it needs a connection.
- Dialogs that no test can render, so their states are never reviewed.

## Evidence required before done
- The list of states per screen, with the composable branch for each.
- One render per state, with file names.
- The dialog entry point added, if any.
- The captures README rows updated.

## Relation to the existing library
- Extends .github/skills/testing/android-ui-states-validation (a review checklist for states): **this skill wins** on the concrete branches, renders and the dialog entry point in this app. Use theirs as the checklist to walk.
- Extends team/skills/compose-ui-testing-patterns for the test mechanics.
