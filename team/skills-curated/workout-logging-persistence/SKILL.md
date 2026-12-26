---
name: workout-logging-persistence
description: Use when a workout, set or gym session has to be saved from the screen and read back, or when the log-workout flow has no proof that it persists. Covers WorkoutDao, the AppDb accessor, WorkoutRepository and the screen-level test.
---

# Workout logging that actually persists

## When to use
- Working on `ui/screens/LogWorkoutScreen.kt`, `ui/screens/ActiveWorkoutScreen.kt`, `data/repo/GymRepository.kt` or `data/entity/GymSessions.kt`.
- A logged set disappears after leaving the screen.
- Adding the entry point that lets a user log a workout at all.

**Not for**: the burn number on screen (burned-calories-surface), or the exercise catalog (dataset-seed-and-upgrade).

## The state this skill exists to fix
The persistence pieces exist: `data/entity/WorkoutEntity.kt` (`exercise_entries`), `WorkoutSetEntity.kt` (`exercise_entry_sets`), `GymSessions.kt` (`gym_sessions`, `gym_session_sets`), `entity/SwarmDaos.kt` (`WorkoutDao`, `GymSessionDao`, `GymSessionSetDao`), `data/repo/GymRepository.kt`, and `AppDb.workoutDao()`. Tests exist for the repository (`WorkoutRepositoryTest.kt`, `GymSessionTest.kt`, `LogWorkoutTest.kt`, `LogWorkoutArabicDigitsTest.kt`).

What is missing is the chain from the screen: `exercise_entry_sets` is one of the 11 tables with no DAO reading or writing it, and no test proves that tapping through the log screen produces a row. Two generations of workout tables (`exercise_entries`/`exercise_entry_sets` and `gym_sessions`/`gym_session_sets`) also both exist, which means "where does a set go" has two answers.

## The rule
One table pair owns a logged workout, and one screen-level test proves that a user action creates the row. A repository test alone does not close this: the failure mode is the wiring, not the SQL.

## Steps
1. Decide the owner table pair, and write the decision down. Read both:
       sed -n '1,60p' app/src/main/java/com/mohammad/sport/data/entity/WorkoutEntity.kt
       sed -n '1,60p' app/src/main/java/com/mohammad/sport/data/entity/GymSessions.kt
       grep -n "workoutDao\|gymSessionDao\|gymSessionSetDao" app/src/main/java/com/mohammad/sport/data/AppDb.kt
   If both stay, say which screen writes which, and why.
2. Make the DAO cover the table: an insert, a read for a day, and a delete. `exercise_entry_sets` currently has none.
3. Put the write behind the repository (`WorkoutRepository` / `GymRepository`), never in the composable.
4. Wire the screen: the "save" action calls the ViewModel, which calls the repository, inside `viewModelScope`, and the screen reflects the saved state (a saved row id, not a snackbar fired before the write).
5. Test at three levels, and keep all three:
   - DAO: insert then read, asserting the row (`Robolectric` + in-memory Room, as `WorkoutRepositoryTest.kt` does),
   - repository: the day's sets, in order,
   - screen: a Compose test that performs the tap and then asserts the repository has the row (the pattern `LogWorkoutTest.kt` uses for its field behaviour).
6. Handle Arabic digits in the input on the way in (`LogWorkoutArabicDigitsTest.kt` is the precedent) and format on the way out (arabic-numeral-format-contract).
7. Check the table is in the backup: `BackupAllTablesTest.kt` asserts all tables round-trip; a workout that is not backed up is a workout the user loses on a phone change.

## Failure modes this prevents
- A save button that shows a snackbar and writes nothing.
- Two workout tables, one of them written by a screen and read by nothing.
- Sets that vanish on rotation because state lived in the composable.
- A workout that cannot be restored from backup.

## Evidence required before done
- The owning table pair and the DAO methods added, quoted.
- The screen-level test name and the assertion that reads the row back.
- Test counts before and after.
- The backup round-trip assertion for the workout tables.

## Relation to the existing library
- Extends team/skills/room-schema-change-gate (if the schema changes) and .github/skills/data/android-room-database: **this skill wins** on the screen-to-row chain for workouts. Use theirs for DAO and migration mechanics.
- Extends .github/skills/testing/android-compose-ui-testing for the Compose test mechanics.
