# Device test 2026-10-14: the save error and the rep counting

Investigation only. Nothing was changed in the app or the database (database queries ran inside `BEGIN; SET TRANSACTION READ ONLY; ...; ROLLBACK;`; the encoding and decoding checks ran in throwaway unit tests that were deleted). No patient data is in this document.

**Device facts supplied:** reps never counted; Finish showed "Unexpected response from the server" (the app's wording; the request said "Unknown"). **Not filled in the request and still needed:** build (debug or release), the exact message the pill and card showed, whether the skeleton sat on the body.

## A. The save error

### A1. Where "Unexpected response from the server." comes from

`UserMessages.UNEXPECTED_RESPONSE` (`util/UserMessage.kt:24`). `Throwable.toUserMessage()` produces it when any exception in the cause chain is a `kotlinx.serialization.SerializationException` (this includes `JsonDecodingException`, `MissingFieldException`, `UnknownKeyException`) or an `io.github.jan.supabase.exceptions.SupabaseEncodingException` (`UserMessage.kt:75`). It is **not** produced by an HTTP error: a `RestException` becomes "Please sign in again" (401), "You don't have access to that" (403), or "Something went wrong" (anything else); network failures become "Can't reach the server". So this message means **the app failed to turn a request into JSON, or a response into an object**, not that the server refused anything.

### A2. Did Finish save? No.

Read-only check of the newest `sessions` rows (counts and timestamps only): two rows started today at 10:32:34 UTC and 10:36:39 UTC, both for the Elbow Extension exercise, both `status = in_progress`, `completed_at` null, `duration_seconds` 0, `reps_completed` 0, **no `session_logs` row**. The database still holds 21 sessions, **0 completed, 0 logs**. So neither attempt reached the database: the two rows are the "start" inserts, and nothing was written after them.

### A3. Most likely cause (reproduced): the completion body cannot be encoded

`SessionRepository.completeSession` (`SessionRepository.kt:116-124`) sends

```kotlin
supabase.from("sessions").update(
    mapOf("status" to STATUS_COMPLETED, "duration_seconds" to durationSeconds, "completed_at" to completedAt)
)
```

A map whose values are a `String`, an `Int` and a `String` has the type `Map<String, Comparable<*> & Serializable>` (the compiler even warns about the intersection type). kotlinx.serialization cannot serialize that: **`SerializationException: Serializer for class 'Any' is not found.`** I reproduced this with the real client's own serializer (`createSupabaseClient(...).defaultSerializer`, supabase-kt 3.1.4), in a throwaway unit test:

| Body | Result |
|---|---|
| `mapOf(status, duration_seconds (Int), completed_at)` (the completion body) | **fails: Serializer for class 'Any' is not found** |
| `mapOf(status, started_at)` (all strings, the resume-on-start body) | encodes fine |
| `mapOf("read" to true)` | encodes fine |

The exception is thrown **while the request body is built, before any HTTP call**: nothing is sent, which matches the database exactly (no PATCH, no log) and the on-screen message. It would happen identically in a debug and a release build (it is a pure type problem, not R8; section A4). It also explains why the table has **never** held a completed session: `completeSession` could never have succeeded with this code.

The same mistake is in three more places, so these are broken too:

| Site | Body | Effect |
|---|---|---|
| `SessionRepository.updateSessionStatus` (`:205-209`) | status + `duration_seconds` (Int) | **Pause and Resume never write to the database** (the result is ignored by the view model, so it fails silently) |
| `TherapistRepository` plan-exercise update (`:331-338`) | sets, reps (Int), difficulty, special_instructions (String) | the Android therapist "assign / edit exercise" update fails |
| `TherapistRepository.resolveAlert` (`:372-376`) | `resolved` (Boolean) + `resolved_at` (String) | the Android therapist "resolve alert" fails |

(Maps with a single value type, such as `mapOf("read" to true)` or the all-string ones, are fine.)

**Evidence that it is not the response side:** for the completion call the failure happens before the request. Separately I checked the decoding of the live rows (next section); those are latent risks, not what you hit.

### A3b. App models against the live columns

Live `sessions` (from the schema snapshot): `id, patient_id, exercise_id, reps_completed, notes, created_at, plan_id, started_at, completed_at, status (nullable), duration_seconds`. Live `session_logs`: `id, session_id, exercise_id (not null), reps_completed, accuracy_score (nullable, default 0), range_of_motion (nullable, default 0), notes, created_at`.

| Android class | Used for | Against the live columns |
|---|---|---|
| `SessionInsertPayload` (`SessionRepository.kt`, private) | start insert | every field exists; works (the two new rows prove it) |
| `SessionLogInsertPayload` (private) | completion log insert | every field exists (`id, session_id, exercise_id, reps_completed, accuracy_score, range_of_motion, notes, created_at`); `range_of_motion` null is allowed. **Never reached today.** |
| completion update body | `mapOf(...)` | columns exist; **the body cannot be encoded** (A3) |
| `Session` (decoded by `getRecentSessions`) | history | declares 9 columns, all exist; the live table also has `reps_completed` and `notes`, which the model does not declare |
| `SessionLog` (decoded in history) | history | all fields exist |

- **Columns dropped on 2026-09-15** (`accuracy_percent`, `date`, `sets_completed`, `form_quality`, `duration_minutes`): no Android model or payload references them (only `progress_metrics.date`, a different table that has that column).
- **Unknown keys:** the real client's serializer **ignores** unknown keys (verified: a `Session` with `reps_completed` and `notes` in the JSON decodes). So live columns the model does not declare are harmless.
- **Nullability mismatches (latent, verified in the same test):** `Session.status` is a non-null `String` but the column is nullable; `SessionLog.accuracyScore` is a non-null `Double` but the column is nullable. A row with `status = null` or `accuracy_score = null` makes the **whole list decode fail with a `JsonDecodingException`, shown as the same "Unexpected response from the server"** on Home, Progress and Summary. Today no such rows exist (`sessions.status` is always set by the app; no logs exist), but a portal-created row or a manual edit would trigger it. The app always writes a non-null score, so the first real completions are fine.

### A4. Release build

`proguard-rules.pro` keeps `kotlinx.serialization.**`, every `@Serializable` class (`-keep @kotlinx.serialization.Serializable class * { *; }`, which also covers the private payload classes in the repositories), every `$$serializer`, and `com.tech.stream.data.model.**`. So the release build is **not** missing keep rules for this path, and **a debug build would behave identically**: the encoding failure is independent of R8. (The unrelated question "does release differ" stays open for other code, GEN-4 in the checklist.)

### A5. If it is still unclear, capture this

- **Logcat:** `adb logcat -v time -s ExerciseSession:W SessionRepository:W ExerciseSessionViewModel:D STREAM_CAL:D`. **Be aware that `completeSession` logs nothing when it fails** (its `catch` returns `Result.failure(e)` without `SafeLog`), so for the save error Logcat will show nothing useful; the only visible trace is the on-screen message.
- **Supabase dashboard > Logs > API (Edge) logs**, filter `path contains /rest/v1/sessions`, method `PATCH`, time after 10:30 UTC. **Expected for this cause: no PATCH at all** after the start `POST`. A PATCH with a 4xx/5xx would mean something else (and the message would then be "Something went wrong" or "Please sign in again", not "Unexpected response").
- The database check above, repeated after a new attempt: `status` still `in_progress`, no log.

### Smallest fix (not applied, needs your approval)

Build these four bodies from a type kotlinx can serialize: one `@Serializable` data class each (for example `SessionCompletionBody(status, durationSeconds, completedAt)` and `SessionStatusBody(status, durationSeconds)`), or a `buildJsonObject { put(...) }`. About 30 lines in `SessionRepository.kt` and `TherapistRepository.kt`, plus a regression test that encodes every body through the client's serializer and a source-scan test that fails on a mixed-type `mapOf` passed to `update(` / `insert(`. The already approved follow-up (treat "0 rows updated" as a failure, `.select()` on the update) belongs in the same change. Until it is applied **no session can be saved and the portal and the Android therapist view will never show a completed session**; the stats work is blocked on it.

## A-fix. What was changed (2026-10-14, approved)

- **Typed bodies** (`data/supabase/RequestBodies.kt`): `SessionCompletionBody`, `SessionStatusBody`, `SessionResumeBody` (the resume-on-start update too), `PlanExerciseUpdateBody`, `AlertResolveBody` replace every `mapOf` with two or more entries in `update(`. Fields have no default value, so a null (clearing `difficulty`) is really sent.
- **0 rows updated is a failure:** the completion and the pause/resume updates ask for the row back (`select()`); an empty answer (row-level security hid the row, or a wrong id) becomes the normal error banner ("Something went wrong. Please try again."), and **no `session_logs` row is written after a failed update**.
- **Nullable:** `Session.status` and `SessionLog.accuracyScore` are nullable; a row with a null no longer fails the whole list (history item: status "", score unknown = null, the therapist screen shows a dash).
- **Logging:** `completeSession` and pause/resume log their failure through `SafeLog` (tag `SessionRepository`, level W: exception class and a sanitized first line), so Logcat shows the cause next time.
- **Tests:** `RequestBodiesTest` (every body through the client's real serializer, plus the old mixed map failing as proof), `RequestBodiesSourceRulesTest` (a map with 2+ entries in `update(` / `insert(` / `upsert(` is banned, the checker is tested on both kinds), `SessionRepositoryTest` (a fake HTTP server records the exact requests: PATCH then POST with the right bodies and `Prefer: return=representation`; 0 rows, a 500 and a failed log insert are failures; pause and resume; a list with a null status and a null score still loads). `SessionRepository` now takes its client as a parameter (default: the app's client), which is what makes this testable; nothing else changed in how it is called. New test dependency: `ktor-client-mock` (tests only).
- **`TmpEncodingReproTest.kt` and the other throwaway tests used for the investigation are not in the tree and were never committed** (checked with `git log --all` and a search of the tree).

### Phone test for the save (and what the server should show)

1. Debug build installed (`./gradlew :app:installDebug`), signed in as the test patient. Start **Elbow Extension**. Wait for the calibration to finish (or choose "Count with standard settings" after two failures).
2. Without bothering about reps, press **Finish**. You are asked "End now? You did 0 of 10 reps." Choose **End session**. **Expected:** "Saving session..." for a moment, then the session summary screen. (Before the fix: the red banner "Unexpected response from the server.")
3. Back on Home, the activity list shows the session as completed. Open Progress too.
4. **Pause test:** start another session, press Pause, then Resume; no banner should appear (and see the API log below).

**Supabase dashboard > Logs > API Edge logs** (filter by path `/rest/v1/`). For step 2 you should see, in this order, within a second:

| # | Request | Status |
|---|---|---|
| 1 | `PATCH /rest/v1/sessions?id=eq.<uuid>&select=*` (header `Prefer: return=representation`) | **200** (body: one row, `status: completed`) |
| 2 | `POST /rest/v1/session_logs` | **201** |
| 3 | `GET /rest/v1/sessions...`, `GET /rest/v1/session_logs...` (Home reloading) | 200 |

For the pause/resume test: `PATCH /rest/v1/sessions?id=eq.<uuid>&select=*` **200** each time. What a failure looks like: PATCH **200 with `[]`** (no row matched: the app shows "Something went wrong" and writes no log); 401/403 (policy or sign-in); 400 (a column or value the table refuses; the response body names it); 5xx (database error: check the Postgres logs for the trigger). If the PATCH is missing from the log the request was not sent: look at Logcat with `adb logcat -v time -s SessionRepository:W`.

**Read-only confirmation** (SQL editor, as the database owner; `<sub>` is the test patient's auth user id, already written in the migration comments):

```sql
BEGIN;
SET TRANSACTION READ ONLY;

-- 1. the newest sessions: completed, with a time, and a log
SELECT s.started_at, s.status, s.completed_at, s.duration_seconds,
       (SELECT count(*) FROM session_logs l WHERE l.session_id = s.id) AS logs,
       (SELECT l.reps_completed FROM session_logs l WHERE l.session_id = s.id LIMIT 1) AS log_reps,
       (SELECT l.accuracy_score FROM session_logs l WHERE l.session_id = s.id LIMIT 1) AS log_score
FROM sessions s
WHERE s.patient_id IN (SELECT id FROM patients WHERE user_id = '<sub>')
ORDER BY s.started_at DESC LIMIT 3;

-- 2. the triggers updated the stored stats (expect total_sessions >= 1, last_session = today (UTC),
--    updated_at a moment ago; with 0 reps the average score is 0)
SELECT total_sessions, avg_accuracy, current_streak, last_session, adherence_rate, updated_at
FROM patients WHERE user_id = '<sub>';

-- 3. the alert the log trigger may have created (a 0 score is below the 60 threshold)
SELECT type, priority, resolved, created_at FROM alerts
WHERE patient_id IN (SELECT id FROM patients WHERE user_id = '<sub>') ORDER BY created_at DESC LIMIT 3;

ROLLBACK;
```

**Expected after one successful Finish:** row 1 `status = completed`, `completed_at` set, `logs = 1`, `log_reps = 0`, `log_score = 0`; stats row `total_sessions = 1` (or one more than before), `current_streak = 1`, `last_session` today; a `low_performance` alert is normal for a 0-rep test session (test data, ignore it or resolve it in the portal).

## B. Rep counting (Elbow Extension)

The exercise was **Elbow Extension**: `target_joints = {elbow}`, category upper body, 3 sets of 10, **no ROM target** (`rom_min_degrees` null), no assigned side (`special_instructions` null). In the app that is `ExerciseType.ELBOW_FLEXION` with no preferred arm and the default target `D = 110`.

### B1. Every condition for a rep to count (`RepCounter.kt`, `BaselineCalibrator.kt`, `ExerciseSessionViewModel.kt`)

**Before any rep (calibration, must finish first).** The session starts in a 3 s countdown (frames ignored), then up to 15 s of capture. Capture succeeds only when, in a 2.5 s sliding window: at least 12 valid frames, spanning at least 2.0 s, at least 80% of frames valid, standard deviation of the elbow angle at most 5 degrees; a frame more than 10 degrees from the window median clears the window. A frame is **valid** only if one arm is found and shoulder, elbow, wrist **and hip** all have visibility at least 0.5, and the angle is above 0. (The hand is **not** needed to calibrate an elbow exercise.) Failure shows "Can't see your arm" or "Hold still"; after two failures "Count with standard settings" appears. Until calibration succeeds (or the fallback is chosen) **nothing is counted** and the timer does not run.

**Thresholds (computed once from the baseline B, the median start angle).** Target `D = 110`. Reset zone: excursion at most `max(10, 0.15 D)` = **16.5 degrees**. Peak zone: excursion at least `max(0.85 D, 25)` = **93.5 degrees**, **clamped** to what is physically reachable `max(B - 15, 180 - B) - 10` (for example B = 90 gives a peak of 80; B = 170 keeps 93.5). If the peak minus the reset is under 10 degrees the baseline is rejected ("Straighten your arm first"). Excursion = |current angle - B|, where the angle is shoulder-elbow-wrist in the image.

**Per frame, in this order; the first one that fails blocks the frame (the counter does not move, form is marked wrong and the sentence names the gate):**
1. **An arm is found** (shoulder, elbow, wrist, hip landmarks exist; the side is fixed to the calibrated side). No visibility check after calibration. Otherwise "Move your full arm into frame".
2. **A hand is detected** by the hand model (min detection / presence / tracking confidence 0.5, up to 2 hands, the one nearest the wrist is used, at any distance). Otherwise **"Show your <side> hand for full tracking"**. The hand model runs on every frame in parallel and the last result is used; a hand turned edge-on, a fist or a hand out of frame all fail.
3. **At least 3 fingers extended**, by the 2D angle at each finger (thumb above 145, index/middle/ring above 160, pinky above 155 degrees). Otherwise **"Open at least 3 fingers on your <side> hand"**.
4. **Elbow close to the body:** |elbow x - hip x| must be less than `baseline offset + 0.4 x torso length` (legacy 0.18 when not calibrated), both in normalised units. Otherwise **"Keep your <side> elbow close to your side"**.
5. **The up/down state machine** (hysteresis, no hold time): at the **peak zone** (excursion at least the peak distance) the counter marks "up" ("Nice. Return your arm slowly"); at the **reset zone** (excursion at most 16.5) **after being up** it counts the rep ("Rep N!"). In between: "Keep going" / "Control the return". Only on the curl side (angle below the baseline) does the peak also check "wrist above elbow", and failing that only changes the sentence to "Lift your hand a little higher" and the form flag; **it does not stop the count**.

There is **no minimum hold time, no minimum frame count, and no confidence check beyond calibration**. A frame that fails gate 2, 3 or 4 is simply ignored: a rep in progress waits, and a return that happens while a gate fails is not seen until the gate passes again.

For a patient who starts with the arm bent (baseline about 90) and extends, the peak is about 80 degrees from the baseline (clamp), so the arm must reach roughly full extension (about 170) and return to within 16.5 degrees of the start.

### B2. What the aspect distortion affects, and by how much (`docs/angle-aspect-investigation.md`)

| Gate | Affected? | By how much |
|---|---|---|
| Calibration visibility, window, stdev | No (visibility is not geometry; the stdev scales slightly) | negligible |
| Elbow angle, excursion, peak and reset zones | **Yes, as a scale error of the movement** | typical 5.6 degrees, up to 14.1 degrees at 3:4 for the elbow; a true 90-degree movement can read 76 to 104. With the peak at 80 to 93.5 degrees this is the difference between needing about 94 and about 107 true degrees on a bad diagonal. Zero when the arm is vertical or the joint is straight |
| **Elbow-to-hip gate** (gate 4) | **Yes, 25% tighter** | the written margin `0.4 x torso` acts as `0.3 x torso`. For a typical torso length of 0.35 (normalised) the extra room beyond the starting offset is 0.105 instead of 0.14: **0.035 less, about 17 px of a 480 px frame width (about 3.5% of the width)** |
| Hand-to-wrist matching, arm choice | Yes, distances 25% short horizontally | only matters with two hands or two arms in view |
| Fingers extended (gate 3) | Slightly | a "straight" 160-degree threshold is uncertain by about 6.5 degrees; a clearly open hand passes either way |
| Hand detected (gate 2) | No | model confidence only |

**Which gate most likely blocks a real patient:** gate 2 (the hand model must see an open hand at all times, including at full extension and with the hand turned toward the camera) and gate 3; the aspect distortion adds to gate 4 and to the size of the movement needed, but it cannot make reps impossible by itself. This is a hypothesis: the sentence on the screen during your test names the real blocker (section B3), which is why the request's blanks matter.

### B3. Phone procedure with the debug telemetry (no code change)

1. Install a **debug** build (`./gradlew :app:installDebug`; uninstall a release-signed one first). Start Logcat on the computer:

   ```bash
   adb logcat -c
   adb logcat -v time -s STREAM_CAL:D ExerciseSessionViewModel:D
   ```
2. Phone propped at chest height, front camera, upper body and **both hands** in frame at arm's length. Open the Elbow Extension exercise. **Long-press the bottom card** to switch the on-screen debug readout on (`vis ... / hand yes f=N`).
3. Stand still for the countdown and the hold. In the log read:
   - `session` (resolution, lens front) and `probe`: **any `EMPTY` landmark means calibration can never succeed** (stop and send the log);
   - `cal_attempt`: `outcome=DONE`? `baseline=` (your start angle), `peak_delta=` and `reset_delta=` (the exact distances your movement must cover and return within), `hand_would_block=` (share of valid frames where the hand gate would have blocked), `vis{...}` per landmark.
   - If it says `TIMEOUT`, `reason=` and `vis_low_by{...}` name the landmark (usually the hip).
4. Do a rep slowly and read **the sentence on the screen** (this is the only live "which gate" signal; the log has no per-frame rep line):

   | On screen | Gate that is blocking | What to check |
   |---|---|---|
   | "Show your ... hand for full tracking" | hand not detected | overlay `hand no`; open the palm toward the camera, keep it in frame, better light |
   | "Open at least 3 fingers ..." | too few fingers read as extended | overlay `hand yes f=` below 3: spread the fingers, palm to the camera |
   | "Keep your ... elbow close to your side" | elbow-hip gate (aspect-tightened 25%) | tuck the elbow; if only this appears, the aspect issue is the cause |
   | "Keep going" | all gates pass, movement is between the zones | move further: the arm must reach the `peak_delta` from `baseline` |
   | "Nice. Return your ... arm slowly" | peak reached ("up") | now return to within `reset_delta` of the `baseline` |
   | "Rep N!" | counted | none |
   | "Move your full arm into frame" / "Align your ... arm" | arm lost / angle not computable | step back, show shoulder to hand |
5. Report: the build, the `cal_attempt` line, the **sequence of sentences** you saw during three slow reps (which appeared, which never did), the overlay `hand` line while you extended, and whether "Nice. Return" ever appeared. "Never reached 'Nice. Return'" = the movement did not reach the peak distance from the calibrated start (check `baseline`: calibrated mid-movement or mirrored start); "reached it but no Rep" = the return never came back within 16.5 degrees, or a gate failed on the way back.

**Limit:** the telemetry does not log the live angle, excursion, zone or gate per frame after calibration. If the sentences are not enough, a small **debug-only** `rep` line in `STREAM_CAL` (angle, excursion, zone, blocking gate, once per second) would show exactly which gate blocks each frame; it changes no threshold or calculation. It needs your approval.


### B-fix. The `rep` telemetry line (debug only, approved)

`STREAM_CAL` now also writes **one `rep` line per second** of rep frames (debug build only; the release `StreamCal` keeps its empty stub, which a test pins). Nothing the counter decides changed: it only reports what it already computed (`RepResult.zone` and `RepResult.gate`), and `MlOutputsGoldenTest` still matches the recording byte for byte. Example:

```
rep ex=ELBOW_FLEXION arm=LEFT reps=0 frames=14 angle=126.0 [120.0..171.0] excursion=44.0 max=51.0 base=170.2 peak_delta=93.5 reset_delta=16.5 zone=MID gate=HAND_MISSING gates{PASS=4 HAND_MISSING=8 ELBOW_FAR=2}
```

How to read it (`adb logcat -v time -s STREAM_CAL:D`): `angle` is the last angle and `[min..max]` the range over the second; `excursion` the last distance from the calibrated start and `max` the largest in the second, **to be compared with `peak_delta` and `reset_delta`** (a rep needs `max` to reach `peak_delta`, then to come back under `reset_delta`); `zone` the last zone seen by a frame that passed the gates (RESET / MID / PEAK, `n/a` if every frame was blocked); `gate` the gate that stopped the most frames in that second and `gates{...}` the count per gate. Gate names: `PASS`, `NO_ARM`, `NO_ANGLE`, `HAND_MISSING`, `FINGERS` (too few fingers read as extended), `ELBOW_FAR` (the elbow-to-hip gate), `ARM_BENT` (shoulder exercise only). So `gate=HAND_MISSING` with a high count is the hand model not seeing a hand; `gate=FINGERS` is the three-finger rule; `ELBOW_FAR` is the aspect-tightened elbow gate; all `PASS` with `max` below `peak_delta` means the movement is too small for the calibrated start.

### Clinical question for the adviser (no change made)

> **The "at least 3 fingers extended" gate blocks elbow-exercise reps for patients with a flexed or spastic hand. Should it be non-blocking for elbow exercises?**

Today (`RepCounter.countElbowFlexion`, gate 3) a frame in which fewer than three fingers read as extended is ignored and shows "Open at least 3 fingers on your hand", so a patient who cannot open the hand (common after a stroke) can move the arm correctly and never have a rep counted. The elbow angle itself does not use the hand at all. The gate exists to make sure the hand is visible and tracked; the hand-visible check (gate 2) is a separate gate. Options for the adviser: keep it blocking; make the finger count advisory (logged, not blocking) for elbow exercises; or keep gate 2 (hand visible) but drop gate 3 for elbow. The gate is **unchanged**.


## C. Calibration never finishes (phone test, 2026-10-14 20:12, debug build, Elbow Extension)

Investigation only; no code changed. The Logcat lines are quoted by field name; no patient data.

### C1. What calibration needs before it can accept the arm (current code)

| # | Condition | Where |
|---|---|---|
| 1 | The session must be active and not paused; the camera analyzer only runs frames while `isActive && !isPaused` | `ExerciseSessionScreen.kt:221` (`currentActive`), `:345` |
| 2 | A pose with landmarks must come back (otherwise the frame never reaches the view model) | `ExerciseSessionScreen.kt:246-247` |
| 3 | Pose model confidences: detection, presence and tracking each 0.5 (one pose) | `PoseLandmarkerHelper.kt:35-38` |
| 4 | **3 s countdown** (frames ignored), then **up to 15 s of capture** | `ExerciseSessionViewModel.kt:252-289`, `COUNTDOWN_SECONDS` `:563`, `BaselineCalibrator.Config.timeoutMs` `BaselineCalibrator.kt:23` |
| 5 | An arm must be selected: preferred side, else the calibrated side, else the arm with the larger shoulder-elbow-wrist length | `RepCounter.kt:170-173`, `selectTrackedArm` `:461-483`, `armScore` `:550` |
| 6 | **Shoulder, elbow, wrist and HIP of that arm must all have `visibility >= 0.5`** (the hip is the same-side hip: landmarks 23 or 24). For a wrist exercise only elbow and wrist are needed | `RepCounter.kt:175-181`, `MIN_LANDMARK_VISIBILITY = 0.5f` `:584` |
| 7 | Hand: **not** needed to calibrate an elbow or shoulder exercise (only for wrist rotation) | `RepCounter.kt:183-186` |
| 8 | The elbow angle must be computable and above 0 | `RepCounter.kt:188-191` |
| 9 | Then in a 2.5 s sliding window: at least 12 valid frames, spanning at least 2.0 s, at least 80% of the frames valid, standard deviation of the angle at most 5 degrees; a jump of more than 10 degrees from the median clears the window | `BaselineCalibrator.kt:17-23`, `evaluate` `:194-202`, outlier check `:105-110` |
| 10 | The baseline must then be accepted by the thresholds (reachable peak, at least 10 degrees between peak and reset) | `RepCounter.computeThresholds`, `ExerciseSessionViewModel.kt:323-339` |
| 11 | Failure after 15 s: "Can't see your arm" if more than 20% of the frames were invalid because of a missing arm or landmark (**the same reason is used for any of the four landmarks**), "Hold still" otherwise; after two failures "Count with standard settings" | `BaselineCalibrator.kt:185-192`, `ExerciseSessionViewModel.kt:369-372`, `MAX_CALIBRATION_ATTEMPTS` `:562` |

### C2. Which condition fails in your log

**Condition 6, and only the hip.** Evidence (every frame of attempt 1, 450 of 450):

- `vis_low_by{sh=0 el=0 wr=0 hip=450}` and `only_hip=450`: the hip is the **only** landmark below 0.5, in every frame.
- `vis{sh=1.00/1.00 el=0.96/0.97 wr=0.99/1.00 hip=0.00/0.00}` (min/mean): shoulder, elbow, wrist are seen with near-full confidence; the hip is at **0.00**. The one-off `probe` shows the same: `lm23{vis=0.00} lm24{vis=0.00}`, both hips.
- Everything upstream works: `pose_cb` about 30 per second, `lm_missing=0` (a pose is found every frame), `hand present=30/30`, `open_ok=30/30`, no `vis_empty`, thermal NONE, latencies normal.
- So the timeout `ARM_NOT_VISIBLE path=INVALID_RATIO inv_ratio=1.00` is the **hips not being in the picture**, not the arm. The on-screen text "Can't see your arm" is misleading: the arm is seen perfectly; the hip is not.
- Other numbers (not blockers here): the right arm (`lm14`, `lm16`) is not visible, which is fine (one arm is enough); the elbow's `pres` is low (0.18/0.35), but calibration uses visibility, not presence.

MediaPipe reports a visibility near 0 for a landmark outside the frame. At 640 x 480 the vertical field is small, so a patient standing or sitting close enough to fill the frame with the arm easily cuts off the hips.

**One thing in the log to confirm:** the session line says `res=640x480 rot=0`. The first frame the camera delivered was 640 wide and 480 high with **no rotation**, i.e. landscape. For a phone held upright (portrait, which the activity is locked to in the manifest, `AndroidManifest.xml:28`) this would normally be 480 x 640 after a 90/270 degree rotation. Either the phone was held sideways, or this device (a model number `25097RP43G`, Android 16 / API 36) reports its front camera in a way that CameraX does not rotate. In a landscape 4:3 frame the vertical coverage is a quarter smaller, which makes cutting off the hips even more likely. **Please say how the phone was held and how far away you stood.** (This is also the first real resolution/rotation reading from a phone: it is the precondition the angle workstream was waiting for, and it differs from the portrait 480 x 640 assumed in `angle-aspect-investigation.md`.)

### C3. Did a change since B6 affect the camera or calibration input? No.

Checked by diffing the code before B6 (`abb4eca`) against now:

- **The whole camera setup is identical:** the `AndroidView` block (PreviewView with FILL_CENTER, `Preview`, `ImageAnalysis.Builder` with `STRATEGY_KEEP_ONLY_LATEST` and no target rotation or resolution, `DEFAULT_FRONT_CAMERA`, the bind) is byte-identical (`diff` of the block: no difference).
- **The pipeline is untouched:** `LiveStreamFrameProcessor.kt` (rotation, bitmap), `PoseLandmarkerHelper.kt`, `HandLandmarkerHelper.kt`, `BaselineCalibrator.kt` have no commit since the telemetry commit of 2 October (`703061f`).
- **`RepCounter.kt` and the view model changed only in `a8fe177`** (the debug telemetry line: read-only fields and one call), and the golden test (fixed landmarks) plus `RepCounterGateReportTest` pin that the decisions are unchanged. Calibration's logic (`observeForCalibration`, thresholds) was not touched.
- The manifest, Gradle files and library versions are unchanged (the only build file change is the test-only `ktor-client-mock` dependency).
- What B6 did change is the **overlay drawing and the layout around the camera** (the preview area is a different size); that does not alter what the analyzer receives. As you said, the golden test cannot see a camera change; for that reason the diff above is the check, not the test.

**One telemetry defect I found while reading your log (mine, debug only):** the first lines show a stale `rep ... reps=1 frames=14 ... gate=HAND_MISSING` printed at the start of the new session: the rep window of the previous session was not cleared when this session started. Harmless (debug log only, nothing reads it); the fix is one line (clear the aggregator in `onSessionStart`). Not applied (you asked for no changes).

### C4. Did this also fail before B6? Almost certainly yes, for the same framing.

The hip requirement is in the calibration code since it was added (`4e1dcb6`, 2 October) and is character-for-character the same at `703061f`, `abb4eca` (before B6) and now (`RepCounter.kt`, the `listOf(arm.shoulder, arm.elbow, arm.wrist, arm.hip)` line, 154 then, 177 now). The phone test protocol written with it already says "both arms and torso (hips if possible) in frame" (`CALIBRATION_PHONE_TEST_PROTOCOL.md:17`) and lists "too close, arm or hip leaves the frame" as an expected failure (scenario 3). So with the hips out of the picture it would have failed the same way before B6. What the history cannot tell is whether your earlier sessions had the hips in view (there is no earlier log).

### C5. Smallest fix, and what kind of change it is

**Guidance and setup only, no clinical logic:**

1. **Say what is actually wrong.** The calibration failure message "Can't see your arm" should also say where to stand: "Can't see your arm. Step back so your whole upper body, down to your hips, is in the picture." A text change (a string and its Filipino draft; the failure prompt is `ExerciseSessionViewModel.timeoutMessage`, which is also what is stored as nothing, display only). No threshold, no landmark rule changes.
2. **Say it before calibration, too:** under the countdown prompt "Get into your starting position", one more line: "Hold the phone upright and stand back so your head to your hips are in the picture." (A string in the calibration overlay; and the same sentence on the exercise detail screen before Start.)
3. **For the phone test now:** hold the phone upright, prop it at chest height, step back to about 1.5 to 2 m, and watch the debug overlay (long-press the exercise card) line `vis sh el wr hip`: **step back until `hip` shows 0.50 or more** with the arm still in view, then stand still. If it still reads 0.00 with the whole body visible, send the new log.

**What would be clinical logic, not proposed:** dropping or lowering the hip requirement (for example calibrating from shoulder, elbow and wrist only). The hip is used for the elbow-to-hip gate and the torso length in the baseline (`RepCounter.kt:174` ff.), so it cannot simply be skipped; if a patient cannot be framed from head to hips (a seated patient close to the phone), that is a question for your adviser (for example a different gate for seated patients). No change made.


### C-fix. Applied (2026-10-14, approved): the failure message names what failed

Display text and one label only; **no threshold, landmark or calibration-logic change**.

- **The label.** `BaselineCalibrator.FailureReason` has a new value `HIP_NOT_VISIBLE`. `RepCounter.observeForCalibration` returns it when the hip is the **only** required landmark below the 0.5 visibility minimum, and `ARM_NOT_VISIBLE` when any arm landmark is (alone or together with the hip). The frame is invalid in exactly the same cases as before: the same `if` (a required landmark below the minimum) decides, the calibrator counts both labels alike (same window, same ratio, same 15 s timeout), and only the sentence differs. `CalibrationFailureLabelTest` pins this: valid exactly when all four are visible, a timeout at the same moment for both labels, a wrist exercise still not needing the hip.
- **The sentences** (`viewmodel/CalibrationMessages.kt`, English like every sentence the counter produces; the screen shows them in the phone's language): hip only: "Can't see your hips. Step back so your head to your hips are in the picture."; arm: "Can't see your arm. Keep your whole arm in the picture."; hand and "Hold still" unchanged. Strings in English and Filipino (drafts for review): `coach_cant_see_hips`, `coach_cant_see_arm` (new wording), `frame_hint`.
- **Before calibration.** The countdown now shows "Hold the phone upright and stand back so your head to your hips are in the picture." under "Get into your starting position", and the same sentence is a row in the Exercise Detail "Before you start" card (so it is read before Start, and scrolls with the page).
- **Telemetry cleanup.** A new session clears the previous session's rep window, so a stale `rep` line is no longer printed at the start.
- **Note on what is stored.** If a patient finishes while the failure message is still showing, the stored note is that English sentence (it was "Can't see your arm" before). This only concerns the wording of a note in that rare case.

## D. `res=640x480 rot=0` with a portrait-locked activity

Investigation only. Setup of the test (how the phone was held, how far, standing or sitting) was left blank in the request; the conclusions below say what they depend on.

### D1. Where the rotation is read, logged and applied

- **Read and logged:** `LiveStreamFrameProcessor.kt:18`, `StreamCal.onFrameInfo(width, height, imageInfo.rotationDegrees)`. Yes, it is `imageProxy.imageInfo.rotationDegrees`, and `width`/`height` are those of the ImageProxy, i.e. the **camera buffer before any rotation**. It is logged once per session, from the first frame (`StreamCal.kt:187-195`), so the `session` line is a real reading, not a default.
- **Applied before MediaPipe:** `LiveStreamFrameProcessor.kt:20-41`. `imageProxy.toBitmap()` gives the buffer unrotated; `Matrix.postRotate(rotationDegrees)` and `Bitmap.createBitmap(..., matrix, true)` rotate it; the **rotated bitmap** is wrapped (`BitmapImageBuilder`) and handed to both landmarkers. The helpers call `detectAsync(mpImage, timestamp)` with **no `ImageProcessingOptions`**, so MediaPipe applies no rotation of its own (`PoseLandmarkerHelper.kt:55-57`). The size the overlay uses (B6) is the size of that rotated image, reported with each result.
- The camera is set up without a target rotation or resolution (`ExerciseSessionScreen.kt:340-342`), so CameraX uses its default analysis size and the display's rotation when the use case is created.

### D2. What a front camera should report with the phone upright

An upright phone, activity locked to portrait (display rotation 0), the front camera: the buffer is the sensor's native landscape **640 x 480**, and CameraX reports the rotation from sensor to display, which for a typical front sensor (mounted at 270 degrees) is **`rot=270`** (some devices `90`). Rotating by that gives **480 x 640 (3:4 portrait)**, the shape `angle-aspect-investigation.md` section 1 assumed (and the example line in `CalTelemetryCoreTest` reads `res=640x480 rot=270`).

Your reading is **`res=640x480 rot=0`**: the buffer reaches MediaPipe **landscape and unrotated**. For a portrait phone that cannot be the upright case. Three possibilities:

1. **The phone (or the app's window) was in landscape.** The display rotation then matches the sensor and CameraX reports 0. With a `screenOrientation="portrait"` activity this should not happen on a phone, but Android 16 (API 36) and some manufacturers' per-app "orientation / aspect ratio" overrides can show a locked app rotated, and on a tablet-like or large-screen device the lock is ignored.
2. **A device whose front sensor is mounted differently** (a tablet-style device whose natural orientation is landscape) with a display rotation that gives 0.
3. **Sideways frames** (upright phone, but CameraX reporting the wrong rotation). I think this is **unlikely** from your own log: the pose model returned shoulder visibility 1.00, elbow 0.96, wrist 0.99, the hand model found a hand in 30 of 30 frames with plausible finger counts, and both models are strongly orientation-dependent (a person lying sideways in the image typically gives poor or no landmarks). So **the frames reaching MediaPipe look upright**, just landscape-shaped.

So my answer to "do frames reach MediaPipe sideways?": **probably not**; they arrive upright but as a 640 x 480 landscape image. What I cannot tell from the log is **why the buffer is landscape**: which of 1 or 2 applies depends on how the phone was held and on the device. That is the one thing to settle before anyone touches the pipeline.

**To settle it (read-only, nothing applied):** (a) tell me how the phone was held; (b) from the computer, `adb shell wm size` and `adb shell dumpsys window displays | findstr /i "rotation"` while the exercise screen is open, which show the display's rotation and size; (c) **proposal, needs approval:** a debug-only addition to the `session` line (display rotation, the camera's sensor orientation, the analysis use case's target rotation) and a debug option to save the first analysed bitmap (after rotation) to the app's cache, which can be pulled and looked at: it shows in one picture whether the person is upright and how much of the body is in the frame.

**If frames really were sideways** (unlikely, see 3): the fix would be to give `ImageAnalysis` the display's rotation explicitly (`setTargetRotation`, updated on rotation changes) so that `rotationDegrees` is right for portrait, or to pass the rotation to MediaPipe through `ImageProcessingOptions` instead of rotating the bitmap. Either changes what the models see and therefore **detection, the angles and the thresholds' effective values**, so it is **not applied** and would need its own approval and the phone protocol rerun.

### D3. What this reading means for the angle workstream

`angle-aspect-investigation.md` section 7.1 has been updated with it (below the precondition: the frame the models saw on this device is 4:3 landscape, not 3:4 portrait). Numbers, same method as the appendix of that document (sweep of limb orientations; upper arm vertical +-20 degrees, elbow 170 to 40 degrees):

| Frame | Elbow angle error, max | Typical (average over the sweep) | Elbow-hip gate (written `0.4 x torso`) |
|---|---|---|---|
| 480 x 640 (portrait, the assumption) | 14.1 degrees | 6.1 degrees | acts as 0.30 x torso, **25% tighter** |
| **640 x 480 (landscape, measured)** | **12.9 degrees** | 6.1 degrees | acts as 0.53 x torso, **33% looser** |

The angle error is of the same size in both shapes (only the direction differs), but **the elbow-hip gate moves the other way**: in a landscape frame it is more permissive than written, not stricter. So in this setup the aspect issue did **not** make the elbow gate harder to pass (relevant to the earlier rep-counting question: it is not the reason reps were not counted on this phone).

### Clinical questions for the adviser (added)

> 1. The "at least 3 fingers extended" gate blocks elbow-exercise reps for patients with a flexed or spastic hand. Should it be non-blocking for elbow exercises? (above)
> 2. **Calibration requires the same-side hip to be visible. Seated patients at a table may not be able to meet this. Is a seated variant needed?**

For question 2: the hip is used twice (`RepCounter.kt`, `observeForCalibration`): as a visibility requirement of calibration, and for the elbow-to-hip gate and the torso length stored in the baseline. A seated patient with the phone propped on the table, close to them, usually has the hips below the frame or hidden by the table. Options to discuss: a seated variant that calibrates from shoulder, elbow and wrist only and replaces the elbow-hip gate with a shoulder-based one; or a framing instruction only (phone further away, on a stand). Nothing is changed.
