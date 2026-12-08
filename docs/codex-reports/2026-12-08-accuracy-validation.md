# Accuracy validation and paced tests — implementation

2026-12-08 · Android `V1` at `e27a521` · Option B of `2026-12-08-audit-accuracy-speed.md`. No commit, push, stash, SQL, portal, model, counting, guard, hysteresis, threshold, calibration or numeric-score change.

## Changes file by file

| File | Change |
| --- | --- |
| `app/src/main/java/com/tech/stream/ml/RepCounter.kt` | Carries the existing peak-rule observation to a **counted** rep as `completedRepRuleForm` (true/false/null). A guarded duplicate has no verdict. Elbow Flexion checks the flexed-side wrist rule; Shoulder Flexion uses its existing hand/finger/straight-elbow gates; Wrist Bend reports unobserved because its gates establish tracking, not bend form. Count logic and the 250 ms guard are unchanged. |
| `app/src/main/java/com/tech/stream/viewmodel/ExerciseSessionViewModel.kt` | Aggregates failed/unobserved completed reps; at Finish derives status/reason in priority `not_tracked` → `no_reps` → `no_rom_target` → `uncalibrated` → `form_failed` → `form_not_observed` → `ok`. `supported` means app rules support reading the ROM score, not clinical accuracy. CPU fallback does not downgrade it. |
| `app/src/main/java/com/tech/stream/data/supabase/SessionRepository.kt` | Adds typed `validation_status` and `validation_reason` to the existing `session_logs` INSERT; a failed insert remains failure, with no production old-schema fallback. |
| `app/src/main/java/com/tech/stream/data/model/SessionLog.kt` | Adds nullable default-null read fields for old rows. |
| `app/src/test/java/com/tech/stream/ml/RepCounterTest.kt` | Shares its existing synthetic elbow builder with the cadence test and checks passed, failed and unobserved form, including the reset-frame trap and guarded duplicate. |
| `app/src/test/java/com/tech/stream/ml/AccuracyScorerTest.kt` | Covers every validation priority branch. |
| `app/src/test/java/com/tech/stream/data/supabase/SessionRepositoryTest.kt` | Checks both fields in typed JSON and tests failed log INSERT, including a simulated old-schema rejection. |
| `app/src/test/java/com/tech/stream/ml/ElbowCadenceTest.kt` | New 10-cycle tests at 4/2/1 s per rep with 33, 100 and 150 ms samples; checks exact counts, one completion/cycle, sampled peaks, per-rep and aggregate scores, and 249/250/251 ms guard boundaries. |
| `docs/device-test-checklist.md` | Adds the paced protocol inside Nathan's single paired Lite/Heavy phone run. Archived Lite is expected to leave validation fields null. |
| `docs/codex-reports/2026-12-08-accuracy-validation.md` | Replaces the earlier preflight STOP record after Nathan revised the dirty-set allowance. |

## Deviations, categorized

- **Contract:** none. The new typed INSERT requires Claude's additive migration before live session completion; no production fallback was added. Portal and database remain out of scope. Numeric accuracy score and raw ROM are unchanged.
- **Evidence limit:** Wrist Bend, and Elbow Extension on the non-flexed side, have no credible peak form verdict from their current rules and therefore use `form_not_observed`. Synthetic tests are not Heavy inference or clinical validation.
- **Verification correction:** An initial scratch build found an unresolved variable in the new observation code; fixed within `RepCounter.kt`. The first unit run exposed a new cadence-test assumption that completion had to occur on the exact cycle boundary; fixed the test to capture any reset-zone completion. The final gates below use the corrected tree.
- **Environment:** After `gradlew --stop`, scratch `local.properties` was deleted. Windows denied ordinary removal of one generated Gradle report; approved elevated removal of the path-checked scratch folder succeeded. No scratch folder remains.

## STOP conditions and verification

- Revised preflight passed: `git update-index --refresh` had no `index.lock` error; only the three named IDE/Gradle paths and three allowed untracked reports were present before editing. No out-of-scope source file, secret marker in either diff, or new non-baseline test failure remains. `git diff --check` exited 0. No golden fixture or Roborazzi snapshot was re-recorded.
- **Built:** PASS — JDK 21 scratch tree, `./gradlew.bat --offline clean assembleDebug`. All nine candidate source/test/checklist files matched the verified scratch tree by SHA-256 before cleanup. The final test-only cadence correction did not change APK sources.
- **Unit tests:** PASS — separate `testDebugUnitTest`, **692 tests, 0 failures** (five more than the prior 687).
- **Roborazzi:** baseline only — separate `verifyRoborazziDebug`, 692 tests, exactly five known failures: `status_chips` 1x/1.3x/2x and `session_skeleton_pair_colour` / `session_skeleton_pair_greyscale` 1x. Task exits nonzero for those baseline failures.
- **Construction-verified:** `RepCounter.processLandmarks` clears the frame verdict; `applyZone(PEAK)` latches existing rule evidence; only a successful `tryCompleteRep` transfers it at reset. The ViewModel aggregates only completed reps, chooses the Finish-time reason, and passes both strings to the repository's typed log INSERT. `SessionLog` defaults legacy fields to null. The sessions PATCH and log INSERT remain separate; failed INSERT is surfaced as failure.
- **Database / portal / device:** NOT RUN. Claude must apply and live-verify the nullable-column migration before this build finishes a live session. The portal does not yet read these fields. Nathan's one paired phone test is pending.

## Nathan's manual test

After Claude live-verifies the migration, use `adb -s 30af3187` and the appended checklist. On the archived Lite APK, then Heavy, do separate manually counted 10-rep Elbow Flexion sessions at 4 s, 2 s, and a safe roughly 1 s per cycle. Keep target, arm, framing, calibration and lighting the same; capture separate `STREAM_CAL` logs. Compare displayed/manual counts, score/ROM, elapsed-time callback FPS, pose and `frame_to_ui_state_ms` latency, GPU/CPU delegate and fallback reason. Lite validation fields should be null; Heavy should save the matching reason. Include a zero-rep or missing-target case and any observed weak form. Report measured numbers before proposing model, guard or threshold changes.

## Exact proposed Git stage list

1. `app/src/main/java/com/tech/stream/ml/RepCounter.kt`
2. `app/src/main/java/com/tech/stream/viewmodel/ExerciseSessionViewModel.kt`
3. `app/src/main/java/com/tech/stream/data/supabase/SessionRepository.kt`
4. `app/src/main/java/com/tech/stream/data/model/SessionLog.kt`
5. `app/src/test/java/com/tech/stream/ml/RepCounterTest.kt`
6. `app/src/test/java/com/tech/stream/ml/AccuracyScorerTest.kt`
7. `app/src/test/java/com/tech/stream/data/supabase/SessionRepositoryTest.kt`
8. `app/src/test/java/com/tech/stream/ml/ElbowCadenceTest.kt`
9. `docs/device-test-checklist.md`
10. `docs/codex-reports/2026-12-08-accuracy-validation.md`

Do not stage the three pre-existing `.idea`/`gradle.properties` edits or either untracked audit report. **Nothing was staged or committed.**

## Vault notes

- Proposed D-011 status: Heavy is committed at `e27a521`; paired real-phone evidence remains pending. No model or threshold decision changed.
- Proposed lesson: reset-frame `isCorrectForm` is not peak evidence; carry the observed rule result to a counted completion and aggregate it at Finish.
- Proposed lesson: the typed new-column INSERT fails against the old live schema; migrate and verify before Nathan's phone session.
- Session summary: Option B Android implementation and paced synthetic tests complete; built, unit 692/0, Roborazzi baseline five only, construction-verified; DB, portal and device not run.
- Follow-ups: Claude applies/live-verifies the migration; portal handles status/reason with legacy-null fallback in its own gate; Nathan runs the single paired phone test. No vault file was written.
