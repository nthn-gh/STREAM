# Angle calculation and the frame aspect ratio: investigation

Date: 2026-10-13. Status: **investigation only. No code, schema or threshold was changed.**
Not part of the UI/UX audit. Requested after the pose-overlay finding in B3 (overlay confirmation).

## Summary

- Every joint angle in the app is computed from MediaPipe's **normalized** landmark coordinates (x divided by the frame width, y divided by the frame height) as if the frame were square. The frame is not square: it is 3:4 (portrait), so horizontal distances are weighted 0.75 times as much as vertical ones in the real image. The angles are therefore distorted.
- For the joints our exercises measure, with the patient facing the camera and the limbs in the image plane, **the typical error is about 5-6 degrees and the largest is 11-15 degrees**. Over all possible orientations the worst case is 16 degrees (at a 90 degree joint). If a device used a 9:16 frame instead, the errors roughly double.
- The error is **zero when both limbs are vertical or horizontal in the image, and when the joint is straight (180 degrees)**. It is largest on diagonals. Because the baseline is captured at the start of every session, the effect on reps and ROM is a **scale error of the movement, not a fixed offset**: a true 90 degree movement can read 76 to 104 degrees.
- Nothing needs to stop. It is an accuracy problem of a few degrees, not a safety problem. It does matter for a clinical product that reports ROM in degrees to a therapist, so the proposed fix is versioned (section 5).

## 1. Frame resolution and rotation actually used

Source: `ExerciseSessionScreen.kt:328-366`, `LiveStreamFrameProcessor.kt`, `AndroidManifest.xml:28`.

| Item | Value | Where |
|---|---|---|
| Use cases bound | `Preview` + `ImageAnalysis`, `DEFAULT_FRONT_CAMERA` | `ExerciseSessionScreen.kt:359-366` |
| `ImageAnalysis` resolution | **Not set.** `ImageAnalysis.Builder()` has no `ResolutionSelector` or target size, so CameraX 1.4.1 uses its default for analysis: **640 x 480 (4:3)** | `ExerciseSessionScreen.kt:331-333`, `camera-*:1.4.1` in `app/build.gradle.kts` |
| Rotation | `imageInfo.rotationDegrees` is applied to the bitmap with `Matrix.postRotate`. The activity is locked to portrait, so on a typical front sensor this is **270 degrees** | `LiveStreamFrameProcessor.kt:20-36`, manifest `screenOrientation="portrait"` |
| Image given to MediaPipe | The rotated bitmap: **480 wide x 640 tall (3:4)**. The same image goes to the pose and the hand model, so both use the same aspect | `LiveStreamFrameProcessor.kt:39-41` |
| Mirroring | **None** in the analysed image (only the preview and overlay are mirrored for display). Mirroring does not change an angle | |
| Pixel shape | Square, lens distortion on a front camera is small; assumed zero here | |

**What is not proven:** no measured resolution is stored in the repo. The 640 x 480 is CameraX's documented default, and it matches the example line in `CalTelemetryCoreTest` (`res=640x480 rot=270`). The camera stack can pick a different size on a device that lacks 640 x 480. **Check once on a device:** run a debug build and read the `session ... res=WxH rot=...` line of the calibration telemetry (see `CALIBRATION_PHONE_TEST_PROTOCOL.md`). If any device reports a width:height other than 3:4 after rotation, add it to the table in section 2.

Where the frame size is available: the pose listener already receives `input.height` and `input.width` of the image the landmarks belong to (`PoseLandmarkerHelper.kt:39-41`), so the fix needs no new camera plumbing.

## 2. The error

### The maths

MediaPipe returns `x_n = x / W` and `y_n = y / H`. `JointAngleCalculator.calculateAngle` (`JointAngleCalculator.kt:12-25`) takes the angle between the vectors `(dx_n, dy_n)`. The true vectors in pixels are `(W dx_n, H dy_n)`, which is proportional to `(dx_n x W/H, dy_n)`. The code therefore sees the picture with the horizontal axis **stretched by H / W = 1.333** (for 480 x 640). Angles between two limbs are preserved only if the limbs lie along the axes (or are parallel to each other).

The error is `angle_in_code_space - true_angle`, for each pair of limb directions.

### Results (3:4 frame, 480 x 640)

Error in degrees, `|code angle - true angle|`. The range is over limb orientations, both sides.

| Joint (exercise) | Landmarks | Orientation range used | Max | Typical (median) | Mean |
|---|---|---|---|---|---|
| Elbow (elbow flexion) | shoulder-elbow-wrist (11-13-15) | upper arm vertical +-20 deg, elbow 170 to 40 deg | **14.1** | **5.6** | 6.1 |
| Shoulder (shoulder flexion) | hip-shoulder-elbow (23-11-13) | torso vertical +-10 deg, arm 10 to 150 deg from torso, in the image plane | **11.1** | **5.6** | 5.6 |
| Wrist (wrist rotation) | elbow-wrist-index tip (13-15-hand 8) | forearm vertical +-30 deg, angle 165 to 60 deg | **15.2** | **5.7** | 6.7 |
| Knee (hip-knee-ankle) | not measured by the app | thigh +-15 deg of horizontal, knee 170 to 90 deg | 11.7 | 4.6 | 5.0 |

The app has only three exercise types (`ELBOW_FLEXION`, `SHOULDER_FLEXION`, `WRIST_ROTATION`; `RepCounter.kt:26-30`, name matching in `ExerciseSessionViewModel.kt:549-570`). **There is no knee exercise**; the knee row is for reference should one be added.

Worst case over *all* orientations (not only realistic ones), by included angle:

| True angle | 20 | 45 | 60 | 90 | 120 | 135 | 150 | 160 | 170 |
|---|---|---|---|---|---|---|---|---|---|
| Max error (3:4) | 6.5 | 12.8 | 15.2 | **16.3** | 15.2 | 12.8 | 9.3 | 6.5 | 3.3 |
| Mean error (3:4) | 3.6 | 7.4 | 9.1 | 10.5 | 9.1 | 7.4 | 5.2 | 3.6 | 1.8 |
| Max error (9:16 frame) | 14.8 | 27.7 | 31.5 | 31.3 | 31.5 | 27.7 | 20.9 | 14.8 | 7.7 |

### What that does to ROM (the measured movement)

Elbow, upper arm hanging with a tilt, forearm moving from straight (180) to a true 90 degrees (true excursion 90):

| Upper-arm tilt | Reads as (forearm moving one way / the other way) |
|---|---|
| 0 degrees | 90 / 90 |
| 10 degrees | 95.7 / 84.3 |
| 20 degrees | 100.6 / 79.4 |
| 30 degrees | 104.2 / 75.8 |

So ROM is off by up to roughly +-14 degrees (+-16%) at 30 degrees of tilt, in either direction depending on which way the arm is tilted. There is no consistent over- or under-reading across a population, which is why it has not been noticed.

### Not an angle, but the same cause

Several rules compare *distances* in normalized units, which mixes the horizontal (units of W) and vertical (units of H) scale:

- **Elbow-to-hip gate** (`RepCounter.kt:286-288`): allowed horizontal offset = baseline offset + 0.4 x `torsoLength`. `torsoLength` is almost vertical (units of H) but is compared against a horizontal offset (units of W). In pixels the gate is `0.4 x torso x W / H = 0.3 x torso`, **25% tighter than written**.
- **Hand-to-wrist matching** (`RepCounter.kt:459`, distance < 0.25) and **arm choice** (`armScore`, `RepCounter.kt:512-514`): distances that are 25% too short horizontally.
- **Finger extended** (`countExtendedFingers`, `RepCounter.kt:480-490`, thresholds 145 / 160 / 155 degrees): a straight-finger threshold of 160 has an uncertainty of about +-6.5 degrees today (+-3.3 at 170). Fingers that are truly at 155 can be read as 160 and counted, or the reverse.

## 3. Everything that consumes these angles

All angles come from one function, `JointAngleCalculator.calculateAngle`, via the private `calculateAngle` in `RepCounter.kt:516-522`.

| # | Consumer | Where | How it uses the angle |
|---|---|---|---|
| 1 | Exercise angle | `RepCounter.calculateExerciseAngle`, `:412-421` | Elbow: 11-13-15. Shoulder: 23-11-13. Wrist: elbow-wrist-index tip. |
| 2 | Calibration baseline | `observeForCalibration` `:142-179`, `BaselineCalibrator` | Median of the angle over a 2.5 s window; rejects if stdev > 5 deg or a sample is > 10 deg from the median; also stores `elbowAngle` |
| 3 | **ROM (excursion)** | `RepCounter.processLandmarks` `:221` | `abs(angle - baseline angle)` per frame |
| 4 | **Rep counting** | `zoneOf` / `applyZone` `:242-268`, `:376-410` | Peak = max(0.85 x ROM target, 25 deg), reset = max(10 deg, 0.15 x target), measured as excursion; uncalibrated fallback uses fixed absolute angles (elbow 160 / 55, shoulder 30 / 80, wrist 150 / 60) |
| 5 | **Pass / fail form checks** | `setBaseline` `:108-128`, `countElbowFlexion` / `countShoulderFlexion` | Shoulder start must be <= 50 deg and elbow >= 130 deg; "arm straight" = baseline elbow angle minus 20 deg; baseline rejected when the ROM target is not reachable (`computeThresholds`, `:583-605`); finger counts >= 3 or >= 4 |
| 6 | **Accuracy** | `AccuracyScorer.score` + `ExerciseSessionViewModel.processLandmarks` `:202-230` | Per completed rep: peak excursion vs the therapist's `rom_min` / `rom_max` window; running mean = `averageAccuracy` |
| 7 | **Coaching text and speech** | `AccuracyScorer` cues ("Reach a little farther", "Excellent range", ...), `FeedbackEngine.buildCue` and `speak`, `RepCounter` strings ("Keep your arm straighter", "Control the return", ...) | Chosen from the zones, form checks and score above |
| 8 | **Live UI** | `ExerciseSessionScreen.kt:442`, `SessionSummaryScreen.kt:139` | "ROM N deg, Accuracy N%", `currentAngle` |
| 9 | **`session_logs` write** | `ExerciseSessionViewModel.completeSession` `:437-450` -> `SessionRepository.completeSession` `:105-143`, payload `:305-315` | `range_of_motion` = the **largest per-frame excursion** seen in the session (one glitchy frame inflates it; separate observation), `accuracy_score` = `averageAccuracy`, `reps_completed`, `notes` = the last coaching sentence |
| 10 | Reads of those rows | `SessionRepository.buildHistory`, `TherapistRepository:203-253`, `SessionHistoryItem`, `PatientDetailScreen:334-395` | Patient history, score chips, Progress; therapist ROM and accuracy cards and the progress charts. `avg_accuracy` and `adherence` also come from `patient` profile / metrics rows (`PatientProfile.kt`): **whether those are computed from `session_logs` on the server is not visible in the repo (no schema or SQL is committed).** Check the Supabase views before rollout |
| 11 | Debug telemetry | `StreamCal.onCalibrationFrame` | Logs the same values (debug builds only) |

Raw landmarks and angles are **not stored**, only the maximum excursion and the mean accuracy. So **old sessions cannot be recomputed** with a corrected formula.

## 4. Options for the fix

| | A. Pixel-space angles (recommended) | B. MediaPipe world landmarks |
|---|---|---|
| Idea | Multiply x by `W/H` of the frame the landmarks belong to before taking the angle. Same for the distance rules (convert to one unit, e.g. divide by H). | Use `result.worldLandmarks()` (metric 3D, hip-centred) for pose joints, and the hand model's world landmarks. |
| Fixes the aspect error | Yes, exactly (square pixels). | Yes. |
| Also helps with depth (arm moving toward the camera, e.g. forward shoulder flexion) | No. | Partly, but depends on the model's depth estimate, which is its weakest output. |
| Risk | Very low. A pure function, easy to unit-test. | Needs a validation study; world coordinates are model estimates, noisier; two code paths for pose and hand. |
| Cost | One parameter (`aspect`) through `calculateAngle`, `RepCounter` and the view-model call. | Larger change. |

**Recommendation:** A now. B only as a separate study if depth errors turn out to matter clinically. A separate point worth knowing: a forward shoulder raise facing the camera moves mostly along the camera axis, so it is under-read whatever the aspect; that is a camera-placement question, not covered here.

## 5. Fix plan

### 5.1 Code (a separate, approved batch; not UI work)

1. `JointAngleCalculator.calculateAngle(a, b, c, aspect: Float = 1f)` multiplies x by `aspect = frameWidth / frameHeight` (0.75 for 480 x 640). The default of 1 keeps every existing test valid.
2. `RepCounter` takes the aspect for each call (it is the same for the pose and hand landmarks of one frame). The view-model's `processLandmarks` and `observeForCalibration` get it from the listener, which already receives `input.width` and `input.height`.
3. The distance rules (elbow-hip gate, hand-wrist match, arm choice, torso length) use the same unit so that "0.4 x torso" means what it says.
4. Tests: synthetic skeletons rendered at 3:4, 9:16 and 4:3 must give **the same angle for the same body**; axis-aligned limbs unchanged; the numbers in section 2 as regression values; `RepCounterTest` replayed at aspect 1 stays green.
5. The overlay fix scheduled for B6 uses the same frame size, so both can share one helper.

### 5.2 Versioning

- Add `algorithm_version smallint not null default 1` to `session_logs` (Supabase migration; **needs your approval, it is a backend change, and the schema is not in the repo**).
  - `1` = normalized x,y (today). Every existing row, and every row written by an app build that predates the change, is `1` through the default.
  - `2` = pixel-space (this fix). The new build sends `2` explicitly from a single constant (`ANGLE_ALGORITHM_VERSION`).
- `SessionLog` gets `@SerialName("algorithm_version") val algorithmVersion: Int = 1`.
- Optionally also store `frame_width` and `frame_height` (smallints) so a future change can be audited per device. Not required.
- No backfill: raw landmarks are not stored, so old rows cannot be recomputed. They stay labelled `1`.

### 5.3 Do the thresholds need re-tuning?

- **The definitions do not change.** Peak = 0.85 x the therapist's ROM target, reset = 0.15 x target, are in true degrees, which is what a therapist means by "ROM 90 degrees". Version 1 only approximated that; version 2 makes it true. No new fractions.
- **Values that were probably tuned on a device against distorted angles, and must be re-checked** (replay or the 10-case protocol in `CALIBRATION_PHONE_TEST_PROTOCOL.md`):
  1. The elbow-hip gate (0.4 x torso, effectively 0.3 today): it will loosen by a third. Expect fewer "Keep your elbow close" warnings.
  2. Finger-extended thresholds (145 / 160 / 155 / 160 / 160 deg) and the "fingers >= 3 / 4" requirements.
  3. Shoulder start gates (<= 50 deg, elbow >= 130 deg) and the 20 degree elbow tolerance.
  4. Uncalibrated fallback thresholds (160 / 55, 30 / 80, 150 / 60), used only when calibration fails.
  5. Calibrator noise limits (stdev 5 deg, outlier 10 deg): the noise scales by 0.75 to 1.33 with orientation today; after the fix it scales by about 1, so no change is expected.
- **Acceptance:** on the existing protocol (5 reps by hand, +-1), v2 counts must match v1 or be closer to the manual count on every case, and the calibration success rate must not drop. There is **no recorded landmark data** to replay offline, so the plan needs a short debug-build recording (landmark stream and frame size) from 3 devices and the 3 exercise types.

### 5.4 What therapists will see in progress charts

- Version 1 and version 2 values are **not directly comparable** (individually up to about 15 degrees apart, typically 5; no consistent direction). They must not be drawn as one unbroken trend.
- In the therapist ROM and accuracy charts: a thin vertical marker at the first version 2 session of that patient, labelled **"Measurement improved"**, with the line **not connected across** the marker. A one-line note under the chart: "Sessions before this date used an earlier angle calculation, so small differences (usually under 6 degrees) are not a change in the patient."
- In session lists and detail: a small "earlier calculation" tag on version 1 rows for the first weeks, no tag later.
- A one-time in-app note for therapists on the first launch after the update.
- Any server-side average (`avg_accuracy`, ROM averages) must **group or filter by `algorithm_version`** or state that it mixes versions. This needs the Supabase views checked first.
- Patients see no change in wording; their own numbers may move by a few degrees once. The patient app shows no comparison between versions.
- Release note for clinicians (to be written and reviewed by a clinician, not by me).

### 5.5 Order of work

1. Confirm the real resolution and rotation on one device (section 1), and check whether server aggregates read `session_logs`.
2. Approve the migration (`algorithm_version`) and the code batch.
3. Implement 5.1 with the tests; ship behind the version constant.
4. Run the protocol and the 3-device recording; adjust only if a case regresses.
5. Add the chart markers (a UI batch, after B9).

## 6. Observations outside the question (not changed, not fixed)

- `range_of_motion` is the maximum of a **per-frame** excursion, so a single landmark glitch raises it; accuracy uses the per-rep peak. They can disagree.
- `PoseDetectorHelper.kt` is unused (its listener passes width then height; the live listener `PoseLandmarkerHelper` passes height then width, named `imageHeight, imageWidth`). Any code that adopts the frame size should take the pair from `PoseLandmarkerHelper` and name them explicitly.
- The pose overlay mapping (B6) is the display counterpart of this problem.

## Appendix: how the numbers were produced

The code-space angle for two limbs at directions `t1` and `t1 + alpha` (math axes, equal-length limbs) is the angle between `(cos t1 x S, sin t1)` and `(cos(t1 + alpha) x S, sin(t1 + alpha))`, where `S = H / W = 1.333`. The error is that angle minus `alpha`. Orientation sweeps used 0.5 degree steps; the exercise rows sweep the stated orientation range in 1 degree steps, both sides of the body, and the listed angle values. Limb lengths do not matter for the angle (equal lengths used). Rerun by changing `S` for other frame shapes: `S = 1.778` for 9:16.

## 7. Workstream, preconditions and cross-repo plan (approved in principle 2026-10-13, not started)

This is a **separate workstream after the UI audit**. No code, schema or threshold changes until it is scheduled.

### 7.1 Precondition: the real frame resolution
Section 1 rests on CameraX's default (640 x 480, rotated to 480 x 640 in portrait). Before any fix is designed in detail, confirm it **on your device with a debug build**: read the `session ... res=WxH rot=...` line from the calibration telemetry (see `CALIBRATION_PHONE_TEST_PROTOCOL.md`). If it is not 3:4 after rotation, section 2's numbers must be redone for that shape. Record the device, Android version and the line here:

**First real device reading (2026-10-14, debug build, front camera):** device `25097RP43G`, Android 16 (API 36), `lens=front res=640x480 rot=0` (from `STREAM_CAL session`, read from `imageProxy.imageInfo.rotationDegrees`, see `docs/session-save-and-rep-count-investigation.md` section D). **The frame the models saw on this device was 640 x 480 (4:3 landscape), not 480 x 640 (3:4 portrait)**, and it was not rotated. The people in it looked upright to the models (high landmark confidence), so the phone was most likely held landscape or the window was rotated; why is **not yet established** (how the phone was held was not recorded, see D2 for the checks). Consequences for section 2 of this document: the elbow angle error is of the same size in a 4:3 landscape frame (max 12.9 degrees against 14.1, typical 6.1 against 6.1), but the **elbow-to-hip gate is 33% looser than written instead of 25% tighter** (`0.4 x torso x W / H` is 0.53 x torso at 640 x 480). The fix design (section 5) must take the frame shape from the image the landmarks belong to (as B6 already does for the overlay), not assume 3:4, and the 3-device recording should include how each phone was held.

### 7.2 One release, three parts
The Android calculation, the `algorithm_version` migration and the portal's chart marker **land together**:
1. **stream-frontend `supabase/migrations/`**: add `algorithm_version smallint not null default 1` to `session_logs` (a dated file, like `20261006_add_get_my_therapist_rpc.sql`). Existing rows, and rows written by older Android builds that do not send the column, stay `1`.
2. **Android** (this repo): send `2` from one constant; read it in `SessionLog`.
3. **Portal** (stream-frontend): `patientStore.fetchPatientSessions` selects `algorithm_version`; `PatientProfileView` marks the change on the accuracy chart and the session log list (section 5.4); `reportStore` handles mixed versions (7.3).
Order of rollout: migration first (harmless on its own), then the portal (reads the column, no marker until a `2` row exists), then the Android build.

### 7.3 What in stream-frontend reads or aggregates `session_logs`
Checked in `supabase/migrations/` and the portal source on 2026-10-13.

**Database triggers, functions and views.** None in the repo's migrations touches `session_logs`. The only functions and triggers are `handle_new_user`, `mark_role_claimed` / `before_users_role_change`, `role_unclaimed`, `is_admin`, `stored_role`, `claim_patient_record`, `get_my_therapist`. `patients.avg_accuracy`, `adherence_rate`, `total_sessions` and `current_streak` are plain columns (created in `DATABASE_SETUP.md`), and **nothing in the repo updates them from `session_logs`**; the portal and the Android app only read them (the portal sets them to 0 when it creates a patient, `patientStore.ts:298-300`).
**Limit of this check:** the repo's migrations do not contain the base schema, so a trigger, view or `pg_cron` job created in the Supabase SQL editor would not show up here. Run this once on the live database and list the result in this file before release:
```sql
select tgname, tgrelid::regclass from pg_trigger where not tgisinternal;
select proname from pg_proc p join pg_namespace n on n.oid = p.pronamespace where n.nspname = 'public';
select table_name from information_schema.views where table_schema = 'public';
select matviewname from pg_matviews;
select jobname, command from cron.job;  -- if pg_cron is enabled
```

**Client-side aggregation (these are the places mixed versions matter):**

| Where | What it does | Effect of mixed versions |
|---|---|---|
| `reportStore.ts:53-105` (`generateReport`) | Average of every `session_logs.accuracy_score` in the date range becomes `avg_accuracy` | A range that spans the change averages two calculations. Accuracy is scored from excursion against the therapist's ROM window, so individual sessions move by up to about 15 percent of the target, with no consistent direction; the average of a long range changes little, a short range around the date can change visibly. |
| `reportStore.ts:210-235` | Per-exercise average accuracy | Same. |
| `PatientProfileView.vue:411-425` | Accuracy bar chart, one bar per session | Bars before and after the change are not like for like: needs the marker. |
| `PatientProfileView.vue:571-580` | Per-session summary line (average of that session's logs) | Single session: unaffected. |
| `PatientProfileView.vue:171` | Log row shows reps, accuracy and **ROM** (degrees) | ROM is the most visible number: up to about 15 degrees different; tag the row. |
| `DashboardView` / `PatientsView` / `ReportsView` | Use `patients.adherence_rate` (a column, not derived from logs) | Unaffected. |
| Android `ProfileScreen` / Progress (`patients.avg_accuracy`, `SessionHistoryItem`) | Shows the patient column and per-session values | Per-session values affected as above; the column is not computed from logs. |

Handling: `reportStore` groups its averages by `algorithm_version` and, when a range holds both, shows the report with a one-line note ("this range includes sessions measured with the earlier angle calculation") instead of a single silent average. No stored value needs rewriting.

### 7.4 Therapist communication before release
- A short note to every therapist account before the release reaches patients: what changes (angles are now measured on the true shape of the image), what they will see (ROM and accuracy for the same movement can differ by a few degrees, up to about 15 in the worst case, once), and that sessions before the date are kept as they were and marked.
- The same text appears in the portal the first time a therapist opens a patient with a version-2 session (dismissible, shown once).
- A clinician reviews and signs off the wording (the same rule as the emergency text); patients get no message.
- Therapists who set ROM targets from the app's earlier readings should be told the targets are meant as true degrees, and that nothing needs changing.

### 7.5 Done when
The device resolution is recorded (7.1); the live-database query result is listed (7.3); migration, Android and portal are merged together; the protocol cases and a 3-device recording pass (section 5.3); the therapist note is approved and sent.
