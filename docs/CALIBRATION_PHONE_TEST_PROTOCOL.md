# Baseline-calibration real-phone test protocol

Goal: one phone session that answers the three open questions (do visibility/presence arrive? does the frame rate clear the 12-in-2 s floor? do the overlays read correctly?) and gives real numbers to tune thresholds from. Nothing here changes behavior; the debug build only logs.

## 1. Setup

```bash
# from STREAM/ with the phone connected (USB debugging on)
./gradlew :app:installDebug          # or: adb install -r app/build/outputs/apk/debug/app-debug.apk
adb logcat -c
adb logcat -v time -s STREAM_CAL:D | tee run1.txt
```

- `-v time` prefixes each line with `MM-DD HH:MM:SS.mmm`, so log lines can be matched to your notes. Note the wall-clock time when you start each scenario.
- On Windows PowerShell, use `adb logcat -v time -s STREAM_CAL:D | Out-File -Encoding utf8 run1.txt` (plain `>` writes UTF-16).
- A debug build cannot be installed over a release-signed install of the same app id; uninstall the old one first.
- Phone propped at chest height, front camera, both arms and torso (hips if possible) in frame, ~arm's length. Same spot for every scenario unless the scenario says otherwise. Unplug the charger if you can (charging adds heat); note the `thermal=` value in each `perf` line.
- Start every scenario with a **fresh session** (leave the exercise screen and start it again) so attempt numbers restart.
- The on-screen debug readout is **off by default**. Long-press the bottom status card to toggle it. Keep it off for the overlay-readability checks.

**Numbers from a debug build are a lower bound on performance.** A debug build is unoptimised and debuggable (no R8, extra Compose runtime checks), and the logging itself costs a little. A release build should be at least as fast: treat the FPS and latency you see as the floor, never as an overstatement.

## 2. Reading the log

| Line | Meaning |
|---|---|
| `session` | device, API, lens, real analysis resolution, model files, delegate, thermal |
| `probe` | one-off visibility/presence of landmarks 11-16, 23, 24. **`EMPTY` = the Optional was empty** |
| `perf` (every 2 s) | `sub`/`pose_cb`/`hand_cb`, drops, `fps_*`, latency p50/p95/max, pose-hand skew, `prep_ms` (toBitmap + rotate), thermal. `lat_anomalies` present = latency numbers are not trustworthy |
| `cal_begin`, `sec` (every 1 s), `win` | per attempt: frames received, valid/invalid with reasons, per-landmark `vis_low_by` / `vis_empty_by`, hand-gate impact, and what is **blocking** success |
| `outlier_reset`, `timeout` | window cleared by a >10 deg jump; the 15 s timeout path |
| `cal_attempt` | one summary per attempt: outcome, reason, baseline, valid/total, vis min/mean per landmark, `hand_would_block`, `peak_delta`/`reset_delta` |
| `cal_fallback` | the patient chose standard thresholds |

Quick extraction: `grep -E "cal_attempt|cal_fallback|probe|session" run1.txt`.

## 3. Scenarios

For each: run it, then copy the `cal_attempt` line(s) and the last two `perf` lines into the results table, and note what the screen showed.

| # | Scenario | What to do | Record | Pass if |
|---|---|---|---|---|
| 0 | **Probe / session** | Open any tracked exercise, stand in frame for 5 s. | `session`, `probe` | No `EMPTY` on any of the 8 landmarks; `lens=front`; `lat_anomalies` absent. **Any `EMPTY` means calibration can never succeed. Stop and send the log.** |
| 1 | Normal, arm's length, good light | Elbow-flexion exercise, arm straight down, hold still. | `cal_attempt`, `perf` | Attempt 1 `DONE`; `t_capture_ms` <= 4000; `valid` >= 12; `fps_pose` >= 8; note hip vis min and `hand_would_block` |
| 2 | Dim light | Lights off, one lamp across the room. Repeat #1. | same | `DONE` within 2 attempts, **or** a clean failure with `vis` numbers recorded (this is tuning data, not necessarily a fail) |
| 3 | Too close | Move to ~40 cm so the arm/hip leave the frame. | `cal_attempt` | Fails with `TIMEOUT_ARM_NOT_VISIBLE`, UI says "Can't see your arm", **no false `DONE`** |
| 4 | Too far | ~3 m away. | same | Same as #3, or `DONE` with plausible baseline (record which landmark `vis_low_by` fires) |
| 5 | Elbow-hip gate | Calibrate elbow tucked. Do 3 reps with the elbow flared away from the body, then 3 reps tucked. | reps counted, UI text | Flared reps not counted and "Keep your elbow close to your side" shows; tucked reps counted |
| 6 | Shoulder start rejection | Shoulder-flexion exercise. (a) Hold the arm raised to shoulder height. (b) Hold it low but with the elbow bent. | `cal_attempt` for each | (a) `FAILED reason=REJECTED:Lower your arm to your side first`; (b) `REJECTED:Keep your arm straight`; baseline angle is logged in both |
| 7 | Moving during the hold | Swing/wave the arm ~20 deg for 10 s, then hold still. | `outlier_reset` lines, `win blocking=`, outcome | No `DONE` while moving; `blocking` includes `STDEV` or resets occur; `DONE` within ~4 s of holding still |
| 8 | Leaving the frame | Step out of frame for the whole capture; separately, leave for 3 s mid-hold and return. | `timeout path=`, `nop`, outcome | Full absence: `TIMEOUT_ARM_NOT_VISIBLE`, `path=NO_FRAMES`. Brief absence: recovers (`DONE`) without a restart |
| 9 | Two failures, then fallback | Fail twice (cover the camera for 15 s each time). Tap "Continue with standard thresholds". Do 5 reps. | `cal_attempt` x2, `cal_fallback`, reps | Fallback button appears only after the 2nd failure; "Uncalibrated" badge shows; `cal_fallback attempts_failed=2`; 5 reps counted |
| 10 | **Elbow extension from ~90 deg (clamp case)** | Elbow exercise; start with the elbow bent ~90 deg and hold. Then extend fully (~170) and return, 5 times. | `cal_attempt`, reps | `DONE`, `baseline` ~90; with no therapist ROM target expect `peak_delta=80.0 reset_delta=16.5` (clamped); **5 reps counted (+/-1)**. With a therapist ROM target that does not fit: `REJECTED:Straighten your arm first` |
| 11 | Flexion-style session | Elbow exercise; start arm straight (~170 deg) and curl to ~55 deg, 5 times. | `cal_attempt`, reps | `DONE`, `baseline` ~170, `peak_delta=93.5 reset_delta=16.5` (default target); 5 reps counted (+/-1) |
| 12 | Closed fist during the hold (hand-gate gap) | Repeat #1 but hold a fist, then open your hand and do 3 reps. | `hand_would_block`, `open_ok`, UI text | Report only. Expect calibration `DONE` yet `hand_would_block` high and "Open at least 3 fingers" until the hand opens. This quantifies the calibration-vs-rep-gate mismatch |

## 4. Results (copy, fill in, paste back with the raw `run1.txt`)

Device: ______  Android: ___  Build: debug  Room/lighting notes: ______

| # | Wall time | Outcome | Reason | Attempts | t_capture_ms | valid/total | vis min sh/el/wr/hip | vis_empty? | hand_would_block | fps pose/hand | lat p50 pose/hand (ms) | skew abs_p50 (ms) | prep convert/rotate (ms) | thermal | Reps counted/expected | Overlay read OK? | Pass? | Notes |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| 0 | | n/a | | | | | | | | | | | | | n/a | n/a | | |
| 1 | | | | | | | | | | | | | | | | | | |
| 2 | | | | | | | | | | | | | | | | | | |
| 3 | | | | | | | | | | | | | | | | | | |
| 4 | | | | | | | | | | | | | | | | | | |
| 5 | | | | | | | | | | | | | | | | | | |
| 6a | | | | | | | | | | | | | | | | | | |
| 6b | | | | | | | | | | | | | | | | | | |
| 7 | | | | | | | | | | | | | | | | | | |
| 8a | | | | | | | | | | | | | | | | | | |
| 8b | | | | | | | | | | | | | | | | | | |
| 9 | | | | | | | | | | | | | | | | | | |
| 10 | | | | | | | | | | | | | | | | | | |
| 11 | | | | | | | | | | | | | | | | | | |
| 12 | | | | | | | | | | | | | | | | | | |

"Overlay read OK?": were the countdown, hold progress, failure and fallback overlays readable and unobstructed (debug readout off)? Note anything clipped, overlapping or confusing.

Thresholds to revisit from this data: visibility gate (0.5), hip requirement, min samples (12), stdev (5 deg), outlier (10 deg), 15 s timeout.
