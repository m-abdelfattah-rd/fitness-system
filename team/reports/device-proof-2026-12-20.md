# Device proof — the three fixes on a fresh install

**Claim.** On Android 14 (CI emulator), from a clean uninstall, the app built from `fix/silent-inputs-and-migration` reads Arabic-Indic minutes (`٤٥`) and opens the save button; refuses an empty onboarding form with a visible reason and saves no profile; and refuses a second active fasting session on a fresh version-4 database.

**Runs and commits**

| run | commit | workflow | result |
| --- | --- | --- | --- |
| [50548479368](https://github.com/m-abdelfattah-rd/fitness-system/actions/runs/50548479368) | `dd9aace` | android | success |
| [50549243927](https://github.com/m-abdelfattah-rd/fitness-system/actions/runs/50549243927) | `0c5580d` | android | success |

`0c5580d` is `dd9aace` plus one test-only commit (hide the IME before the onboarding screenshot). No production code differs between them.

**Test.** `com.mohammad.sport.FixDeviceProofTest` (`app/src/androidTest`): one ordered test, seven named checkpoints, each recorded PASS/FAIL in the device report and in logcat under the tag `SPORT_DEVICE_PROOF`. Run `0c5580d`: tests=1, failures=0, errors=0, skipped=0, 9.79 s. Device emulator-5554, Android 14 (API 34). The existing `ExercisePlaybackTest` still passes on a clean install (tests=1, failures=0).

**Fresh install is measured.** Before the app's first start the test checks for `sport.db` and its `-wal`/`-shm` files and finds none; the workflow uninstalls both packages before the run.

**APK**

| run | sha256 | bytes |
| --- | --- | --- |
| 50548479368 | `30ee5171d446c1becf25fd415426a52dbb913f787b1a16b7d1896cbaa04335c0` | 25,762,758 |
| 50549243927 | `fd81238d5006f0773bbe1232dbf50983bec2bc7c3df8b51a817d73b9d8466e34` | 25,762,758 |

Each hash is the installed APK read back on the device and is byte-identical to the `app-debug-apk` artifact of the same run.

**Checkpoints — PASS on the device in both runs**

- `a_fresh_install_no_app_data` — no database file before the first start; versionName 0.1.0, versionCode 1, debuggable.
- `d1_onboarding_opens_on_a_fresh_install` — the onboarding form is what a fresh install lands on.
- `d2_empty_onboarding_form_does_not_advance` — both fields cleared, `يلا نبدأ` pressed: still on the form (no tab bar), `onboarding-error` displayed, `SELECT COUNT(*) FROM profile` = 0.
- `d3_typed_values_are_what_gets_saved` — 1999 / 180 typed, the app opens, and the stored row reads exactly 1999 / 180.0.
- `b_arabic_minutes_45_enable_the_save_button` — disabled (nothing selected) → disabled (exercise selected, empty minutes) → `٤٥` typed → enabled, and no unreadable-duration note.
- `c_unreadable_minutes_say_why_and_keep_the_button_closed` — `نص ساعة` shows the note `اكتب المدة بأرقام، مثال: 45 أو ٤٥` and the button stays disabled.
- `e_second_active_fasting_session_is_refused_by_the_database` — schema version 4, both `fast_session_single_active` triggers in `sqlite_master`, first active insert lands, second raises `SQLiteException: Only one fasting session may be active`, active count stays 1.

Checkpoint order: `d` runs before `b` and `c` because onboarding gates the app; the workout screen is unreachable on a fresh install until a profile exists.

**Screenshots** (in the `offline-exercise-device-proof` artifact of each run, named by what they show)

- `18-log-workout-arabic-minutes-save-enabled.png` — workout screen, `٤٥` in the minutes field, `احفظ التمرين` filled (enabled).
- `19-log-workout-unreadable-minutes-refused.png` — `نص ساعة`, red note under the field, button greyed out.
- `17-onboarding-empty-form-refused.png` — on `dd9aace` the soft keyboard covers the message; on `0c5580d` the message `اكتب سنة الميلاد بأرقام، مثال: 2003` is readable with the keyboard mid-dismissal.

**Logcat.** `SPORT_DEVICE_PROOF`, one PASS line per checkpoint, pulled from the device into the same artifact.

**What only the unit tests prove**

- The 3→4 migration (`AppDbMigrationTest` with `MigrationTestHelper`). The device test proves a fresh version-4 install gets the triggers, not that an existing version-3 install migrates.
- Parsing edges: Persian `۴۵`, the Arabic decimal separator in `١٢٫٥`, and the 600-minute ceiling (`LogWorkoutArabicDigitsTest`).
- Text entry on the device goes through the Compose test input connection, so the field's parsing and button state are proven on a real runtime, but not a real Arabic keyboard's digit mapping.

Nothing in the three fixes was left unproven on the device, and no production code changed in this work.
