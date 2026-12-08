# D-011 Pose Landmarker Heavy implementation

**2026-12-07 · Android `V1` at `c177186` plus uncommitted candidate · IMPLEMENT · no commit or push**

## Scope and file-by-file changes

| File | Change |
| --- | --- |
| `app/src/main/assets/pose_landmarker_lite.task` | Removed the Lite app asset. The archived Lite APK preserves the comparison build. |
| `app/src/main/assets/pose_landmarker_heavy.task` | Added Google's pinned float16 version 1 Heavy bundle, 30,664,242 bytes, SHA-256 `64437af838a65d18e5ba7a0d39b465540069bc8aae8308de3e318aad31fcbc7b`. Download and copied asset both matched the full hash. |
| `app/src/main/java/com/tech/stream/ml/PoseLandmarkerHelper.kt` | Uses Heavy; attempts GPU, then Heavy on CPU once if GPU initialization throws. Reports effective delegate and GPU/CPU failure classes through the existing debug hook. Measures initialization separately from first result. Keeps one pose and all three 0.5 confidence settings. |
| `app/src/main/java/com/tech/stream/ui/screens/ExerciseSessionScreen.kt` | Lazily initializes and submits pose on the single camera analyzer executor; unbinds analysis, queues close on that executor, then shuts it down. Ignores callbacks and a late camera-provider listener after disposal. Hand model file and helper implementation are unchanged. |
| `app/src/main/java/com/tech/stream/viewmodel/ExerciseSessionViewModel.kt` | Moved the existing debug rep hook directly after `_uiState.update`, so `rep_complete` measures frame to published UI state. No counting or guard change. |
| `app/src/debug/java/com/tech/stream/debug/StreamCal.kt` | Records the delegate actually created and the GPU fallback reason; removes the hardcoded `CPU(default)` callback assignment and `none` session fallback. Emits first-result timing and logs rep timing after state publication. |
| `app/src/debug/java/com/tech/stream/debug/CalTelemetryCore.kt` | Renamed `rep_complete` fields to `ui_state_ms` and `frame_to_ui_state_ms`. |
| `app/src/testDebug/java/com/tech/stream/debug/CalTelemetryCoreTest.kt` | Updated the Heavy/GPU session fixture, added a CPU fallback reason fixture, and updated rep timing field assertions. |
| `docs/third-party.md` | Added pinned model URL, verified full hash and size, Apache 2.0 attribution and full licence text. The model bundle has no bundled notice file. |
| `docs/device-test-checklist.md` | Added the two-run Lite/Heavy phone protocol for Nathan's single end-of-work test. |
| `docs/codex-reports/2026-12-07-pose-heavy.md` | This implementation and verification record. |

`LiveStreamFrameProcessor.kt` was read and left unchanged: it already converts the analyzer frame and supplies one `uptimeMillis` timestamp to both model submissions on the camera executor. The hand model and all calibration, scoring, and 250 ms duplicate-guard logic remain unchanged.

## Deviations and constraints

- **Authorized timing deviation:** Nathan replaced the audit's phone-before-implementation sequence with one phone test after all revisions. The archived Lite APK was hash-verified before implementing. No device was used here.
- **File-list deviation from the audit:** No `LiveStreamFrameProcessor.kt` edit was needed; its existing frame conversion and timestamp path already met the audit requirement.
- **Verification limitation:** The GPU-to-CPU fallback is construction-verified and its log format has a unit fixture. No phone GPU-failure case or forced CPU run has been observed.
- **Build corrections during this run:** The first scratch build exposed the MediaPipe `Delegate` import location; the first unit run exposed the source rule against raw exception messages. Both were fixed within allowed files, then the full gates were rerun.

## STOP conditions

**Clean at the final candidate.** `git update-index --refresh` reported only the three expected dirty tracked files as needing update, with no `index.lock` error. Initial status had only `.idea/deploymentTargetSelector.xml`, `.idea/misc.xml`, and `gradle.properties` dirty. The Lite baseline APK hash matched `2BC07CF7183E847A0D783297B2C5D5839A33F76D9A38AB2D7BB3F27A4D0BC050`; the Heavy model hash matched the full audit hash. No outside-scope edit, untracked dependency reference, counting/threshold change, or staged-diff secret was found. The audit's classes and paths match the current source. The working Git index was not modified; an alternate index contained only the ten implementation paths for the scratch build.

## Verification gates

| Gate | Result |
| --- | --- |
| **built** | JDK 21 `./gradlew.bat --offline clean assembleDebug` on the alternate-index scratch tree: passed, 37 actionable tasks (21 executed, 16 cached). |
| Unit tests | Separate `testDebugUnitTest`: **687 tests, 0 failures**. |
| Roborazzi | Separate `verifyRoborazziDebug`: **687 tests, 5 failures**, exactly the existing baseline: `status_chips` at 1x, 1.3x, 2x; `session_skeleton_pair_colour` and `_greyscale` at 1x. No re-recording or other snapshot change. |
| **construction-verified** | CameraX calls the analyzer on `cameraExecutor`; the first active frame constructs the pose helper there before conversion and `detectAsync`. GPU creation succeeds or catches an exception and tries CPU once. `StreamCal` receives the created delegate and failure class, and the callback no longer overwrites them. On disposal, `unbindAll` precedes an executor-queued pose close; queued analyzer work is guarded by `disposed`. Late callbacks and provider completion are ignored. |
| Device | **NOT RUN.** No APK installed. Nathan will run the paired test once after all revisions. |

The debug APK ZIP contains only `assets/pose_landmarker_heavy.task` and `assets/hand_landmarker.task` as model bundles. The Heavy APK is saved at `C:\Users\Ethan\stream\test-builds\stream-heavy-d011-candidate.apk`, SHA-256 `D777B209CA13B10BEBFE6EA1A810EE68801B5210D8F9A4872299617A9C8A6420`.

| Variant | Size |
| --- | ---: |
| Archived Lite debug APK (`stream-lite-baseline-c177186.apk`) | 77,458,074 bytes |
| Heavy candidate debug APK | 102,344,571 bytes |
| Difference | +24,886,497 bytes |

## Threshold and calibration proposal

No threshold change now. Heavy may change visibility, landmark positions, callback cadence, and hand-result skew. Nathan should compare elapsed-time pose FPS, empty callbacks, calibration valid samples and duration, logged gate rejections, and manual versus displayed reps before deciding whether any calibration or form threshold warrants a separate change. If Heavy is too slow, record the numbers before considering `full`; that model decision remains Nathan's.

## Nathan's one phone test

With platform-tools on `PATH`, use the same phone (`adb -s 30af3187`) and matched framing/lighting/exercise settings. Install the archived Lite APK, capture `STREAM_CAL` logcat, do 10 manual Elbow Flexion reps and one fast set. Install the Heavy candidate and repeat. Compare elapsed-time pose callback and landmark FPS, submit-to-result pose latency, `frame_to_ui_state_ms`, GPU versus CPU fallback and `fallback_reason`, model-load crashes, and displayed versus manual counts. Check leave/re-enter and pause/resume. Record numbers if Heavy is slow; do not change thresholds or move to `full` without a separate decision.

## Proposed Git stage list (not staged in the working index)

1. `app/src/main/assets/pose_landmarker_lite.task` (deletion)
2. `app/src/main/assets/pose_landmarker_heavy.task`
3. `app/src/main/java/com/tech/stream/ml/PoseLandmarkerHelper.kt`
4. `app/src/main/java/com/tech/stream/ui/screens/ExerciseSessionScreen.kt`
5. `app/src/main/java/com/tech/stream/viewmodel/ExerciseSessionViewModel.kt`
6. `app/src/debug/java/com/tech/stream/debug/StreamCal.kt`
7. `app/src/debug/java/com/tech/stream/debug/CalTelemetryCore.kt`
8. `app/src/testDebug/java/com/tech/stream/debug/CalTelemetryCoreTest.kt`
9. `docs/third-party.md`
10. `docs/device-test-checklist.md`
11. `docs/codex-reports/2026-12-07-pose-heavy.md`

## Vault notes

- Propose D-011 status wording: **Android Heavy candidate implemented and built; paired device validation and paper/IntelliRehabDS alignment pending**. Do not mark device-verified.
- Record that the Lite baseline was archived and hash-verified, and the Heavy candidate APK is available for Nathan's one paired phone test.
- Lesson: the tasks-vision 0.10.14 delegate enum is `com.google.mediapipe.tasks.core.Delegate`; the first scratch compile caught an incorrect nested-type assumption.
- Lesson: fallback diagnostics must avoid raw exception messages in production source; record exception/cause classes in `fallback_reason` and preserve detailed exceptions in `SafeLog`.
- Follow-up: compare real phone throughput, calibration, count accuracy, and frame-to-UI-state delay before proposing threshold changes or a `full` switch.
