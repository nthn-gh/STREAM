# Android sampled skeleton replay — final gates (2026-12-08)

## Status

**Replay gates complete under Nathan's revised large-text rule.** The camera disclosure scrolls at 1.3x and 2.0x while both permission buttons stay fully visible without scrolling. Exactly three `camera_permission_ask` snapshots were re-recorded. The final scratch `verifyRoborazziDebug` reported only the five known baseline comparisons; standalone `testDebugUnitTest` passed **700/0**. `SessionPanelHeadroomTest` now includes the actual replay opt-in row in every fixture state at all three font scales, with the camera at the required **40%** and Pause, Finish and Call 911 fully visible. The draft is uncommitted; device and live DB checks are **NOT RUN**.

Preflight: `git update-index --refresh` reported only the permitted dirty `.idea/deploymentTargetSelector.xml`, `.idea/misc.xml` and `gradle.properties` as needing update; it reported no `index.lock` error. `git log --oneline -3` showed `ad82d82 validation:` first. Initial `git status -sb` also showed only the two permitted untracked 2026-12-08 audit reports. Those existing files were not touched.

Continuation preflight matched the 12 candidate paths below plus `.idea/*`, `gradle.properties` and untracked audit reports. `ad82d82 validation:` remained HEAD. The only new source/test change in this continuation was `SessionNotesRuleTest.kt`.

## Draft changes by file

- `app/src/main/java/com/tech/stream/ml/SessionReplayRecorder.kt` (new) — opt-in-only, in-memory 5 Hz sampler of MediaPipe joints 11–16 and 23–24; x/y/visibility quantization, relative timestamps, 300-frame/60-second/64 KiB bounds, pause/decline/dispose clearing. Keeps no image, sound, face, hand or z data.
- `app/src/main/java/com/tech/stream/ui/screens/ExerciseSessionScreen.kt` — passes successful pose landmarks to the recorder, shows the default-off consent switch and “sampled movement, not video” disclosure, disposes capture, and offers Continue when replay was not saved. In the snapshot gate, the camera-permission layout was changed within this allowed file to put the disclosure in a scroll area and keep both action buttons visible at 2x. The disclosure still extends below the initial viewport at 1.3x and 2x.
- `app/src/main/java/com/tech/stream/viewmodel/ExerciseSessionViewModel.kt` — owns consent and recorder lifecycle; captures only during active, unpaused, post-calibration tracking; after successful session completion, optionally inserts the replay. A failed or empty replay holds an honest failure state without undoing the saved session. Counting, scoring and thresholds were not edited.
- `app/src/main/java/com/tech/stream/data/supabase/SessionRepository.kt` — typed Postgrest INSERT into `session_replays`, with no row selection/return representation. `schema_version=1` relies on the proposed server default because the audit's patient INSERT grant omits that column.
- `app/src/main/res/values/strings.xml` and `values-fil/strings.xml` — camera notice and FAQ now disclose the optional sampled skeleton, assigned therapist access, 30-day deletion and exercise without replay; added consent and failure text. **Filipino strings need Nathan's native-speaker review before release.**
- `app/src/test/java/com/tech/stream/ui/screens/B9SourceRulesTest.kt` — updates the former video-only disclosure assertions.
- `app/src/test/java/com/tech/stream/ui/screens/session/SessionNotesRuleTest.kt` — adds exactly `continueAfterReplayFailure`, `disposeReplayCapture`, `recordPoseSample` and `setReplayConsent` to the screen-to-ViewModel call allowlist. These are the four new calls in `ExerciseSessionScreen.kt`; no pattern or other assertion was loosened. The `setFeedback`/`feedbackText =` guard remains. A synthetic `sessionViewModel.setFeedback` call was checked against the unchanged predicate and still trips it.
- `app/src/test/java/com/tech/stream/data/supabase/SessionRepositoryTest.kt` — checks JSON fields, insert without a selected row, and separate replay-insert failure.
- `app/src/test/java/com/tech/stream/ml/SessionReplayRecorderTest.kt` (new) — quantization/JSON round trip, limits, timestamp order, low visibility, pause, decline and disposal.
- `app/src/test/java/com/tech/stream/viewmodel/SessionReplayStateTest.kt` (new) — checks that replay failure does not mark the session as navigating-complete and that a successful session remains saved.
- `app/src/testDebug/java/com/tech/stream/ui/preview/SessionPanelHeadroomTest.kt` — now renders the real opt-in row in all six measured states at 1.0x, 1.3x and 2.0x; checks the switch can be reached by scrolling and keeps the camera and pinned-control bounds checks.
- `app/src/test/snapshots/roborazzi/camera_permission_ask@1.0x.png`, `@1.3x.png`, `@2.0x.png` — the only re-recorded snapshots; copies for Nathan are in `C:\Users\Ethan\stream\test-builds\replay-snapshots\`.
- `docs/device-test-checklist.md` — adds one consented replay, one declined, low visibility/pause, failure and assigned therapist playback to Nathan's final Heavy phone run.
- `docs/codex-reports/2026-12-08-replay-android.md` — this final gate report, retaining the earlier STOP history below.

## Deviations and limits

- **Contract:** replay capture starts on explicit opt-in after tracked calibration, or during an untracked active session; it records the first 60 seconds of successful callbacks after opt-in. It does not identify multiple sets within one session. `schema_version` is supplied by the table default, not the patient INSERT body, matching the audit grant.
- **Rollout:** the table does not yet exist; Claude must apply and live-verify the audit migration before a consented upload can succeed. No SQL, portal, Storage client or permission was added.
- **Test rule:** the direct source-rule test was updated narrowly on continuation. The four names above are the complete delta; a session-notes write is still rejected.
- **Snapshot gate:** Nathan accepted scrollable consent at 1.3x and 2.0x with both permission buttons pinned and approved only the three `camera_permission_ask` re-recordings. No other snapshot was changed.
- **Layout:** `CameraPermissionContent` in `ExerciseSessionScreen.kt` puts the disclosure in a scroll area above fixed Allow camera and Go back buttons. At 1.0x all text is visible; at 1.3x and 2.0x patients scroll to read the rest. The real replay opt-in row is in the session panel; the camera-permission fixture does not show it. The headroom test now renders it explicitly. `ReplayOptInControl` became `internal` solely so that direct test can render the actual component.
- **Privacy:** the 30-day deletion claim depends on Claude verifying the expiry policy and actual purge job before release. The sample is health-linked movement data, not video.

## Initial gates (prior run)

| Gate | Observed result |
| --- | --- |
| JDK 21 scratch `--offline clean assembleDebug` | **Built:** passed, 37 actionable tasks. |
| Scratch `testDebugUnitTest` | **Failed:** 700 tests, 1 failure in `SessionNotesRuleTest` line 74; 699 passed. New recorder/repository/state tests compiled and did not fail. |
| `verifyRoborazziDebug` | **NOT RUN:** stopped at the non-baseline unit failure. No snapshot was re-recorded. |
| Construction verification | Partial trace only: callback → ViewModel consent gate → bounded recorder → session/log completion → replay INSERT → save/failure UI. Full construction gate withheld by the STOP. |
| Device, live DB and portal playback | **NOT RUN.** |
| Diff hygiene | `git diff --check` returned no whitespace error. Added tracked lines had no candidate secrets; no secret values were printed. |

Gradle was stopped. Scratch `local.properties` was deleted before the scratch folder, and the folder was removed. Nothing was staged, committed, pushed or stashed.

## Prior continuation gates

| Gate | Result |
| --- | --- |
| JDK 21 fresh scratch `--offline clean assembleDebug` | **Built:** passed, 37 actionable tasks. |
| Scratch `testDebugUnitTest` | **Passed:** task succeeded; the previous `SessionNotesRuleTest` failure is gone. The subsequent Roborazzi run reported 700 total tests. |
| Scratch `verifyRoborazziDebug` | **Failed:** 700 tests, 8 snapshot failures. Expected five: `status_chips` at 1x/1.3x/2x and `session_skeleton_pair_colour`/`_greyscale` at 1x. New three: `camera_permission_ask` at 1x/1.3x/2x. No re-recording. |
| Notes-write negative check | The one-line test diff kept the existing `setFeedback` and `feedbackText =` guard; a synthetic notes-write call trips it and is absent from the exact allowlist. |
| Construction, device, live DB | Construction trace remains partial because of STOP; device and live DB **NOT RUN**. |

Gradle was stopped after the continuation gates. Scratch `local.properties` was deleted without printing it, then the scratch folder was removed. No source or test edit followed the non-baseline snapshot failure.

## Prior snapshot attempt (before Nathan clarified the scrolling rule)

Preflight again matched the 13 candidate paths below, permitted `.idea/*` and `gradle.properties`, and untracked audit reports; `ad82d82 validation:` remained HEAD. A new scratch tree was exported from the index, overlaid with only the draft, and given `local.properties` for Gradle without displaying its contents. JDK 21 was used.

| Gate | Result |
| --- | --- |
| Scratch `verifyRoborazziDebug` before layout adjustment | **Failed:** 700 tests, 8 failures: the three changed `camera_permission_ask` snapshots plus exactly the five named baseline failures. Actual and compare images were retained in scratch for inspection. |
| Visual inspection at 1x | Complete consent text and both buttons visible; no clipping. The replay opt-in control is not part of this camera-permission fixture. |
| Visual inspection at 1.3x | Before adjustment, the copy and buttons were visible. After the permitted layout adjustment, the final sentence is below the initial viewport while both buttons remain visible. The full consent text is therefore not visible in the final actual image. |
| Visual inspection at 2x | Before adjustment, disclosure text was cut after “It is” and both buttons were off-screen. After adjustment, both buttons are visible, but the text is cut mid-disclosure in the initial viewport and requires scrolling. The approved no-clipping condition is unmet. |
| Scratch `verifyRoborazziDebug` after layout adjustment | **Failed:** 700 tests, the same 8 failures only; no other snapshot changed. The adjusted screen compiled. |
| `recordRoborazziDebug`, copy of three PNGs, final verification | **NOT RUN:** visual gate failed. No snapshot was re-recorded or copied, and no images were placed in `test-builds/replay-snapshots`. |
| Device and live DB | **NOT RUN.** |

**STOP condition triggered:** consent text is not fully visible at 1.3x and 2x in the actual camera-permission images. The replay opt-in control cannot be assessed in this fixture. The layout adjustment is limited to `ExerciseSessionScreen.kt`; no counting, scoring, threshold, SQL, portal or other test file changed. The three PNG paths remain proposed only: `app/src/test/snapshots/roborazzi/camera_permission_ask@1.0x.png`, `camera_permission_ask@1.3x.png`, and `camera_permission_ask@2.0x.png`. They are **not** in the stage list because they were not re-recorded.

Gradle was stopped, scratch `local.properties` was deleted without displaying it, and the verified scratch folder was removed (its generated problem report required an elevated cleanup retry). Final `git status -sb` showed the same candidate draft, permitted `.idea/*` and `gradle.properties`, and the three pre-existing untracked reports; no snapshot PNG changed. `git diff --check` reported no whitespace error. No file was staged, committed, pushed or stashed.

## Final replay gate run

Preflight matched the previous 13 draft paths, the permitted `.idea/*` and `gradle.properties`, and untracked audit reports. `git update-index --refresh` printed only those permitted dirty paths as needing update, with no `index.lock` error. HEAD remained `ad82d82 validation:`. A fresh JDK 21 scratch tree was exported from the index and overlaid with the draft; `local.properties` was copied in without displaying it.

| Gate | Final observation |
| --- | --- |
| Initial scratch `verifyRoborazziDebug` | 700 tests, 8 comparisons: exactly the three camera-permission PNGs plus the five known baseline PNGs. |
| Targeted `recordRoborazziDebug --tests '*BaselineRoborazziTest.render*camera_permission_ask*'` | Passed. Scratch snapshot diff listed exactly `camera_permission_ask@1.0x.png`, `@1.3x.png`, and `@2.0x.png`; no other PNG changed. Only those three were copied to the working tree and Nathan's `test-builds/replay-snapshots` folder, with matching SHA-256 checks. |
| Headroom test with real opt-in row | Passed all 18 combinations (six states × three font scales), including reachability of the switch after scrolling. Pause, Finish and Call 911 remained fully visible. |
| Final scratch `verifyRoborazziDebug` | 700 tests, exactly 5 failures: `status_chips` 1x/1.3x/2x, `session_skeleton_pair_colour` 1x and `_greyscale` 1x. No camera-permission failure and no other snapshot change. The five baseline PNGs were not re-recorded. |
| Standalone scratch `testDebugUnitTest` | **Passed: 700 tests, 0 failures.** |
| Build | Prior fresh scratch `--offline clean assembleDebug` passed after the replay code and scroll layout change. The final test change and `internal` visibility adjustment compiled in this run; `clean assembleDebug` was not repeated. |
| Construction, device and live DB | Consent/callback → bounded recorder → completed session → replay INSERT → save/failure UI was traced in the earlier implementation. Device and live DB **NOT RUN**. |

`SessionPanelHeadroomTest` previously used `SessionPanelViewport` without `replayControl`, so its old percentages did **not** include the opt-in row. The extended test renders `ReplayOptInControl` through `SessionScreenLayout` for every measured state and checks that the switch exists and is reachable. The panel's existing max-height cap now sets the camera at 320/800 dp in every state:

| Font scale | Counting state camera, before → with opt-in | Worst state camera, before → with opt-in |
| --- | --- | --- |
| 1.0x | 57% → **40%** | 51% → **40%** |
| 1.3x | 41% → **40%** | 40% → **40%** |
| 2.0x | 44% → **40%** | 40% → **40%** |

The new row uses the panel's scroll area at large text sizes. The test's hard camera floor and fixed Pause, Finish and Call 911 checks all passed; no threshold changed. The camera-permission snapshot at 1.0x shows the full disclosure and both buttons. At 1.3x and 2.0x, the disclosure scrolls while both buttons stay fully visible without scrolling, per Nathan's decision. The camera-permission fixture does not render the replay opt-in row; the headroom test does.

**STOP conditions:** clean in the final run. No unexpected dirty path before work, extra snapshot, extra Roborazzi failure, counting/threshold edit or secret detected. No SQL, portal, commit, push or stash. The final tree was checked by the gates above; device and live DB remain pending.

Gradle was stopped. Scratch `local.properties` was removed without displaying it, then the verified scratch folder was deleted. Final `git diff --check` returned no whitespace error and the candidate secret scan found no match. Final status contains only the 17 proposed paths, the untouched `.idea/*` and `gradle.properties`, and the two pre-existing untracked audit reports. Branch `V1` is ahead of `origin/V1` by 22 commits; this run added none.

## Exact proposed stage list — do not stage

1. `app/src/main/java/com/tech/stream/ml/SessionReplayRecorder.kt`
2. `app/src/main/java/com/tech/stream/ui/screens/ExerciseSessionScreen.kt`
3. `app/src/main/java/com/tech/stream/viewmodel/ExerciseSessionViewModel.kt`
4. `app/src/main/java/com/tech/stream/data/supabase/SessionRepository.kt`
5. `app/src/main/res/values/strings.xml`
6. `app/src/main/res/values-fil/strings.xml`
7. `app/src/test/java/com/tech/stream/ui/screens/B9SourceRulesTest.kt`
8. `app/src/test/java/com/tech/stream/ui/screens/session/SessionNotesRuleTest.kt`
9. `app/src/test/java/com/tech/stream/data/supabase/SessionRepositoryTest.kt`
10. `app/src/test/java/com/tech/stream/ml/SessionReplayRecorderTest.kt`
11. `app/src/test/java/com/tech/stream/viewmodel/SessionReplayStateTest.kt`
12. `app/src/testDebug/java/com/tech/stream/ui/preview/SessionPanelHeadroomTest.kt`
13. `app/src/test/snapshots/roborazzi/camera_permission_ask@1.0x.png`
14. `app/src/test/snapshots/roborazzi/camera_permission_ask@1.3x.png`
15. `app/src/test/snapshots/roborazzi/camera_permission_ask@2.0x.png`
16. `docs/device-test-checklist.md`
17. `docs/codex-reports/2026-12-08-replay-android.md`

The pre-existing `.idea/*`, `gradle.properties` and two audit reports are excluded. Nothing was staged.

## Nathan's manual checks

After Claude has applied and live-verified `session_replays` with RLS and purge, use the checklist during the single final phone run: consented and declined sessions, a hidden wrist, pause/resume, upload failure, and portal playback under the assigned verified therapist. Review the Filipino consent/FAQ/control/failure wording with a native speaker. Keep the paper's claim “consented sampled skeleton replay,” never “video.”

## Vault notes

- Status: Android replay gates are complete under the clarified scroll rule: built (prior scratch), standalone unit tests 700/0, Roborazzi five baseline failures only, and headroom at 40% with the real opt-in row. Device/live verification remain pending.
- Lesson: `SessionNotesRuleTest` hard-codes the screen-to-ViewModel call set. Four replay calls needed exact allowlist additions while the notes-write guard stayed intact.
- Decision: Nathan accepts scrollable permission disclosure at 1.3x/2.0x with fixed, fully visible buttons; exactly three camera-permission PNGs were updated. The opt-in row is measured separately in `SessionPanelHeadroomTest`.
- Decision proposal: the client leaves `schema_version` to the server default because patient INSERT grants cover only the other replay columns.
- Follow-up: Claude must live-verify table/RLS/30-day purge; Nathan must review Filipino privacy wording and run the paired phone test after all revisions.
