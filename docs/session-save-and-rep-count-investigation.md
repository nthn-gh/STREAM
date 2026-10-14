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
