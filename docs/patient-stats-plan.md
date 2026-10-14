# Patient stats: investigation and plan

Status: **investigation only, nothing changed** (the live check in section 0 was read-only). Written 2026-10-14, section 0 updated with live results the same day. Goal: the Android app and the Vue portal show the **same, real** numbers for each patient before the defense.

## 0. Live database check (2026-10-14, read-only)

Run through `supabase db query --linked`, every query inside `BEGIN; SET TRANSACTION READ ONLY; ...; ROLLBACK;` (the first call confirmed `transaction_read_only = on`; no DDL, DML, `db push` or `db reset` was run). Project: PostgreSQL 17.6, `TimeZone = UTC`. **No patient data is in this document: only counts and code.** My earlier version of this section said the live database could not be seen; that is now answered, and **it overturns the B9 statement that "nothing ever writes these columns"**.

### 0.1 What maintains the columns: something does (in the live database only)

Not one of these objects is in `supabase/migrations/`:

| Object | What it does |
|---|---|
| trigger `trg_after_session_status_update` (AFTER UPDATE OF `status` ON `sessions`, enabled) | when a row becomes `completed`, calls `recalculate_patient_stats(patient_id)` |
| trigger `trg_after_session_log_insert` (AFTER INSERT ON `session_logs`, enabled) | calls `recalculate_patient_stats(patient_id)` and `create_low_accuracy_alert(patient_id)` |
| `recalculate_patient_stats(uuid)` (SECURITY DEFINER) | writes `total_sessions`, `avg_accuracy`, `last_session`, `current_streak`, `adherence_rate`, `updated_at` on the patient's row |
| `create_low_accuracy_alert(uuid, numeric)` | inserts a `low_performance` alert if the last 3 logs average below a threshold |
| `create_missed_session_alerts()` | inserts `missed_session` alerts for patients with an active plan and no completed session yesterday. **Nothing calls it: `pg_cron` is not installed (`cron.job` does not exist), no trigger, no client code.** |
| triggers on other tables | only `before_users_role_change` on `users` |

So the four columns **and** `last_session` are maintained, but **only at the moment a session is completed** and with definitions that are not the ones we agreed:

| Column | What the live function computes | Problem |
|---|---|---|
| `total_sessions` | `count(distinct id)` of completed sessions | correct |
| `avg_accuracy` | mean of **all** `session_logs.accuracy_score` of completed sessions, `COALESCE(...,0)` | includes the 0s of uncounted exercises; 0 instead of "unknown" when nothing is scored |
| `last_session` | `max(completed_at::date)` | date cast in the server's zone (UTC), not Manila |
| `current_streak` | walks back from `CURRENT_DATE` (UTC) while each day has a completed session | **no yesterday grace** (0 until the first session of the day), UTC days, and it **never decays**: no scheduled job, so after a week away the stored value stays |
| `adherence_rate` | `total_sessions / days since enrolled_date * 100`, capped at 100 | **a made-up denominator**: one session per calendar day, although one session is one exercise (three exercises a day gives 300% -> capped 100) and plans store no frequency. It is also 0 on the enrolment day and keeps changing with the calendar without anything being recomputed |

### 0.2 What the data actually contains (aggregates)

| Question | Result |
|---|---|
| `sessions` by status | 19 rows: **17 `in_progress`, 2 `paused`, 0 `completed`** (the 2 paused have no `started_at`) |
| `completed_at` set | 0 rows |
| `session_logs` | **0 rows** (so 0 scored, 0 unscored) |
| completed without a log / duplicate logs / completed without a time | 0 / 0 / 0 (nothing completed) |
| `sessions` started between | 2026-04-14 and 2026-10-08; 3 patients have any session |
| `progress_metrics`, `alerts` | 0 rows, 1 row |
| patients | 10: 5 without a therapist, 2 not yet claimed by an app account |
| stored `total_sessions` > 0 | **3 patients** (and 3 with stored streak > 0, 3 with adherence > 0, 3 with avg accuracy > 0) |
| stored `total_sessions` different from the real count of completed sessions | **3 of 10 patients**: they hold values although **no completed session exists** |
| stored `last_session` not null | 0 (the function would have written it: those values were **not** produced by the function) |
| exercise plans | 5, all `active`; **2 patients have more than one active plan** |

Reading: the stored numbers on three patients are **leftover seed or test values** that match nothing in `sessions`; the triggers have, as far as this data shows, **never fired for a real completion**. Either nobody has completed a session on this project yet, or completion has been failing; I cannot tell which from a read-only look (for that, finish one session on a device and watch the row, see the checklist item GEN-4 and the question at the end). Because both the log insert and the status update trigger the same function, a first successful completion would from then on overwrite the stored values with the table above.

### 0.3 Policies (what a view would run under)

| Table | Patient | Therapist |
|---|---|---|
| `patients` | SELECT own row (`user_id = auth.uid()`); UPDATE own row (`patients_self_update` and "Patient can update own profile", **no column restriction**) | SELECT where `therapist_id` is one of theirs, **and** any patient with `therapist_id IS NULL` (`patients_therapist_unassigned_r`); INSERT for their own patients |
| `sessions` | SELECT / INSERT / UPDATE own | SELECT and INSERT where the patient is theirs (`sessions_therapist_r`, `sessions_therapist_insert`); no policy for unassigned patients |
| `session_logs` | SELECT / INSERT own (through the session) | SELECT where the patient is theirs |
| `exercise_plans`, `plan_exercises` | SELECT own | ALL on plans they own |

What this means for option (a): every table the view would read already has a patient policy and an assigned-therapist policy with the same shape, so a `security_invoker` view needs **no new policy and no new door**. One visible effect: a therapist can list the 5 unassigned patients, but sees none of their sessions, so their stats would read as no data.

### 0.4 Found while checking (not changed)

- **The alert and stats functions are callable by anyone.** `recalculate_patient_stats`, `create_low_accuracy_alert` and `create_missed_session_alerts` are `SECURITY DEFINER` and their ACL includes PUBLIC, `anon` and `authenticated` (the two trigger functions have the same ACL but return `trigger`, so they cannot be called through the REST API) (`has_function_privilege('anon', ..., 'EXECUTE')` is true). Through the REST API, **anyone holding the anon key can call `create_low_accuracy_alert(<any patient id>, 100)` and create alert rows for that patient** (they need the patient's id, and the function only inserts when none is open, so the harm is bounded: unwanted alerts in a therapist's list; it cannot read data). The same applies to `create_missed_session_alerts()` (every active-plan patient gets an alert). The pattern of `get_my_therapist` (REVOKE from PUBLIC and anon, GRANT to the needed role) was not applied to these. This is fixed by `stream-frontend/supabase/migrations/20261014_revoke_execute_on_stats_and_alert_functions.sql` (written, verified in a rolled-back simulation, **not yet applied**: it is applied by hand in the SQL Editor).
- `patients` can be updated by the patient with no column restriction, so any stored statistic can be forged by the patient (or by the Android app, which has `updatePatientStats`). A view cannot be.
- The live functions are not in the repo, so a fresh database built from `supabase/migrations/` would **not** have them. The schema snapshot (step 2) could not be taken here: `supabase db dump` needs Docker, which is not installed on this machine.

### 0.5 Does option (a) still stand?

**Yes, and the evidence strengthens it.** What changed is the story, not the choice:

- The columns are not "never written", they are written by live triggers - but only when a completion happens, with the wrong definitions above, and nothing recomputes them as days pass. The current stored values are inconsistent with the data (3 of 10 patients).
- A read-time `patient_stats` view gives the agreed definitions (completed only, scored logs only, Manila days, today-or-yesterday streak, days active in the last 14) and decays by itself. No scheduled job is needed.
- In the full version the old function and both triggers should be **retired** (or reduced to the alert call), so there is one source of truth; keep them untouched until the view is verified, then drop in a separate step after the defense. Removing `adherence_rate`'s writer matters: it is the one number that cannot be made right.
- Nothing about the RLS picture blocks it (0.3).

The earlier sections 1 to 8 below were written before this check; where they say "never written" read "written only at completion, wrongly and currently stale".

### 0.6 What this means for the minimal version

The minimal version (hide the stale values, dashes while unknown, hide "Plan followed") is still correct and still needs no database change, but its premise changed: the columns are not dead, they are **wrong and stale**. As instructed, I did **not** build it, because something does maintain them. Say go and I will.

### 0.7 Completion-failure investigation (2026-10-14)

**Question:** why does the live database hold 0 completed sessions and 0 logs?

**Database side: nothing in the trigger chain can fail for a patient.** All five functions (`trg_fn_after_session_status_update`, `trg_fn_after_session_log_insert`, `recalculate_patient_stats`, `create_low_accuracy_alert`, `create_missed_session_alerts`) are `SECURITY DEFINER`, owned by `postgres` (which has `BYPASSRLS`), with `search_path = public`. The call chain is: status update -> `recalculate_patient_stats`; log insert -> `recalculate_patient_stats` and `create_low_accuracy_alert`. Because they run as the owner, the patient's own row-level policies and privileges are not involved in what they read or write (`patients`, `alerts`); the values they write satisfy the constraints (`alerts_type_check`, `alerts_priority_check`, the numeric columns). No statement in them raises for a patient caller.

**Simulation (rolled back, as approved):** in one transaction, `SET LOCAL ROLE authenticated` with the claims of a test patient who has in-progress sessions, then exactly the two writes the app makes (the statuses, duration and `completed_at` update on `sessions`, then the `session_logs` insert with the app's columns). Result:

| Step | Result |
|---|---|
| write 1: `UPDATE sessions SET status='completed', duration_seconds, completed_at` | 1 row updated |
| write 2: `INSERT INTO session_logs (...)` | 1 row inserted |
| triggers | fired: the patient's stored `total_sessions` went 0 -> 1 and `current_streak` to 1; no alert (score above the threshold) |
| `ROLLBACK`, then a check from outside | nothing persisted: 19 sessions (17 in progress, 2 paused, 0 completed), 0 logs, 1 alert, the same 3 patients with stored values; identical to before |

An earlier attempt failed before any write (my script looked up the wrong test patient); the first run changed nothing, as the check afterwards confirmed. The timestamp format the app sends (`OffsetDateTime.toString()`, up to nine fractional digits and an offset) parses as `timestamptz`.

**Conclusion: on the database side a completion by a patient succeeds.** The empty result is not caused by the triggers, the policies or the column types. The Android build points at the same Supabase project as the linked one (project refs compared, not printed here).

**Android completion path (`ExerciseSessionViewModel.completeSession` -> `SessionRepository.completeSession`):**
1. the view model sets `isPersisting = true, isActive = false`, stops the timer and the camera frames;
2. `UPDATE sessions SET status='completed', duration_seconds, completed_at WHERE id = ...` (PostgREST; **if row-level security filtered the row out, this returns success with 0 rows and the app cannot tell**);
3. `INSERT INTO session_logs (id, session_id, exercise_id, reps_completed, accuracy_score, range_of_motion, notes, created_at)`;
4. on success `isCompleted = true` -> `onSessionEnd` opens the summary. On **any** exception: `isPersisting = false`, `isActive = true`, `isPaused = true`, `error = <plain sentence>` (network, "Something went wrong", ...), shown as a banner over the camera; Finish stays enabled, so pressing it again repeats steps 2 and 3.
Two writes, not one transaction: a failure after step 2 leaves a `completed` row with no log (and a retry then inserts the log, or a second one if the first reached the server but its answer was lost).

**What this leaves (hypotheses, none provable read-only):**
- completion has simply never been run against this data since the last clean-up (the newest session started 2026-10-08, and the 16 in-progress rows of one test account look like repeated starts and Back presses; B6 shows that leaving does not save);
- completion fails on the phone, **before** reaching the database: e.g. Finish never enabled (`sessionId` null), the app killed during "Saving", a network error shown only briefly, or a different build of the app;
- the user's real session on a phone, with the Supabase logs open, will settle it: look at the API logs for a `PATCH /rest/v1/sessions` and a `POST /rest/v1/session_logs` and their status codes.

### 0.8 Status: minimal version built (2026-10-14)

No database change. **Android** (`7c1595d`): the four stat fields are nullable (not known is never 0, `PatientViewModel`'s `?: 0` removed); Home's stat row and streak pill, Profile's stat cards, the therapist patient screen's chips and "Performance Overview", the "% adherence" in the therapist list and the adherence progress chart are hidden behind `PatientStatsGate.shown = false`; "Plan followed" and "adherence" are gone from every screen and from `strings.xml`. When the gate is switched on a real 0 shows "0" and an unknown value a dash (tests). **Portal** (stream-frontend `a8b10fb`): same gate in `composables/patientStats.ts`; the dashboard and patients adherence column, the adherence overview card, the profile's Adherence card and the reports' stored-column cards are removed; `reportStore` now counts completed sessions only and averages scored logs only (null shows a dash); "Adherence report" is now "Sessions report". The portal's type-check had been failing (25 errors) since the types were regenerated; it passes now, which also fixed a real bug (saving a note passed the note text as the therapist id). The full version (the `patient_stats` view) is not started and needs explicit approval and the simulated-role verification.

## 1. Where each column is read

All four columns are on `public.patients`: `adherence_rate` (int), `total_sessions` (int), `avg_accuracy` (numeric), `current_streak` (int). A **fifth column, `last_session`, has the same problem** (read by the portal, never written by app code; `PatientRepository.updatePatientStats` is the only writer in either repo, it takes all five, and nothing calls it).

### Android (`STREAM/app/src/main`)

| Column | Read at | Shown as | Missing-value behaviour |
|---|---|---|---|
| all four | `PatientRepository.kt:326-329` (`PatientRow`, defaults 0) -> `toDomain` `:356-359` -> `PatientProfile.kt:21-24` (defaults 0) | | a missing column becomes **0** at the model |
| `adherence_rate` | `PatientViewModel.kt:160` `getAdherenceDisplay()` -> `PatientHomeScreen.kt:172,274` | Home stat "Plan followed" | `?: 0` -> **"0%" while loading** |
| `total_sessions` | `PatientViewModel.kt:161` -> `PatientHomeScreen.kt:173,275` | Home stat "Sessions" | `?: 0` -> "0" while loading |
| `current_streak` | `PatientViewModel.kt:162` -> `PatientHomeScreen.kt:171,245,312,325,413` | Home streak pill "N days in a row" | `?: 0` -> "0" while loading |
| three of them | `ProfileScreen.kt:97-99` (`profile?.x`, nullable, dash when unknown; B9) and `:239-241` | Profile stat cards | correct (dash), but a loaded model already holds the seeded 0 |
| `adherence_rate`, `total_sessions`, `avg_accuracy` | `therapist/PatientDetailScreen.kt:110-111,334-336` | therapist chips "Adherence", "Sessions", "Avg Accuracy" | `?: 0`, and `avgAccuracy` printed with `%` and no rounding |
| `adherence_rate` | `therapist/TherapistHomeScreen.kt:483` | "N% adherence" per patient | none (non-null 0) |
| `last_session` | `PatientProfile.kt:19`, `PatientRepository.kt:~320` | not shown on any Android screen today | |

The Android app also contains a **therapist side** (`TherapistRepository.getPatients` `:40`, `getPatientById` `:161`), so there are three Android consumers, not one.

### stream-frontend (Vue portal)

| Column | Read at | Shown as | Missing-value behaviour |
|---|---|---|---|
| `adherence_rate` | `DashboardView.vue:176` (`AdherenceBar`), `:399-403` (counts patients >=75, 50-74, <50) | patient table bar; the high/medium/low distribution | `AdherenceBar` default 0 |
| `adherence_rate` | `PatientsView.vue:92` | patients table bar | same |
| `adherence_rate` | `PatientProfileView.vue:43` | "Adherence" card | `?? 0` -> 0% |
| `adherence_rate` | `reportStore.ts:81` (`patient.adherence_rate \|\| 0`) -> `ReportsView.vue` report "Adherence" | report metric | `\|\| 0` |
| `adherence_rate` | `ReportsView.vue:180` | "Average adherence" across patients (mean of the column) | `?? 0` |
| `total_sessions` | `PatientProfileView.vue:47` (`total_sessions ?? patientSessions.length`; the column is never null so the fallback never runs) | "Sessions" card | 0 |
| `total_sessions` | `ReportsView.vue:177` | "Sessions this month" = **sum of the all-time column** (wrong label as well as wrong value) | `\|\| 0` |
| `avg_accuracy` | `PatientProfileView.vue:51` | "Average Accuracy" | `formatPercent` |
| `current_streak` | **nowhere** (only written as 0 in `patientStore.ts:301` and `AddPatientModal.vue:433`) | | |
| `last_session` | `DashboardView.vue:175,387` ("sessions today"), `PatientsView.vue:91`, `PatientProfileView.vue:81` | last session date; the dashboard's "today" count | null -> blank |
| writers | `patientStore.ts:298-301` and `AddPatientModal.vue:430-433` insert **0** for all four when a patient is created | | |

Two **separate** calculations also exist in `reportStore.ts` and disagree with the column and with each other: `total_sessions = sessions.length` over the date range counts **every** row (also `in_progress` and `paused`), and `avg_accuracy` averages every non-null `session_logs.accuracy_score` including the 0s that untracked exercises store (see 2.2). So today the portal can show three different "total sessions" for one patient.

## 2. What the data supports

### 2.1 Sessions

- One `sessions` row = **one run of one exercise** (`exercise_id`, `plan_id`), not one workout. A patient with three assigned exercises produces up to three rows a day. (`SessionRepository.startSession`.)
- Statuses written by the app: `in_progress`, `paused`, `completed` (`SessionRepository.kt:~320`). `completed` is set only in `completeSession`, together with `completed_at`. A row that is left `in_progress` or `paused` is an **abandoned attempt** (the 13 rows described in `20260915_drop_sessions_legacy_columns.sql` are exactly that: reps 0, no log). B6 confirmed that leaving the screen writes nothing, so abandoned rows keep being created.
- `startSession` **reuses** a `paused` row for the same (patient, plan, exercise) instead of inserting, so a resumed run is still one row.
- The portal's `createExercisePlan` tries to insert a `paused` "compatibility" row per exercise with the legacy columns `date`, `sets_completed`, `accuracy_percent`, which **no longer exist** (dropped on 2026-09-15). That insert now fails (it only logs a warning), so no placeholders are created today; old ones, if any, are `paused` with no `started_at` and are excluded by "completed only".
- `completeSession` is **not atomic**: it updates `sessions` and then inserts `session_logs` in two calls. A failure between them leaves a `completed` session with no log (and a retry could write two logs). Query C counts both.

### 2.2 `session_logs`

`accuracy_score`, `range_of_motion`, `reps_completed`, `notes`, one row per completed session (normally). `range_of_motion` is stored as null when no movement was measured, and **an exercise that is not counted automatically stores `accuracy_score = 0`** (`averageAccuracy` is 0 in the view model). Averaging those 0s in would drag a patient's "movement score" down for doing exercises the app cannot score. Rule proposed below: ignore a log whose score is null, or 0 with a null range of motion.

### 2.3 Plans and "plan followed"

`exercise_plans`: `name`, `start_date`, `end_date`, `status`. `plan_exercises`: `sets`, `reps`, `duration`, `rom_min/max`, `order`. **There is no frequency, no days-per-week, no schedule anywhere**, in the schema, the portal's assignment form (`exerciseStore.createExercisePlan`) or the app. The only hint is Android Home's "N of M exercises today", which silently assumes every assigned exercise is done **every day**. The portal text "Session completion vs. assigned schedule" (`ReportsView.vue:154`) refers to a schedule that does not exist.

### 2.4 Several active plans

Nothing prevents it: `createExercisePlan` inserts a new `active` plan and **does not close the old one**. Android takes only the newest (`getActiveExercisePlan`, `ORDER BY created_at DESC LIMIT 1`) so the patient sees one plan while the portal lists all of them. Query C shows how many patients have this today. (It is one more reason not to define anything on "the active plan".)

### 2.5 Who may see what (RLS)

From the repo's migrations: `patients` has a patient policy (own row, `patients_self_select`), a therapist policy (`patients_therapist_r`: `therapist_id` = the caller's `therapist_profiles.id`) and `patients_therapist_unassigned_r` (any therapist sees patients with `therapist_id IS NULL`; the portal's list uses that, `patientStore.ts:~45`). Patients can **update their own row** (`patients_self_update`), so a stored stats column on `patients` is also **writable by the patient** (and by the Android app) and can be forged. The policies on `sessions` and `session_logs` are not in the repo (query D). The portal reads both as a therapist and the app reads both as a patient, so SELECT policies exist for both roles; I cannot tell how exactly they are scoped (own rows only? through `patients.therapist_id`?).

## 3. Proposed definitions (completed sessions only)

All **all-time**, computed from rows with `sessions.status = 'completed' AND completed_at IS NOT NULL`. Dates are calendar days in **Asia/Manila** (one clinic, one zone; the same answer for the patient's phone and for a therapist's laptop anywhere).

| Number | Definition | When there is nothing to show |
|---|---|---|
| **Total sessions** | count of completed session rows (= exercises completed). Label stays "Sessions". | a real **0** shows "0" |
| **Average movement score** | mean of `session_logs.accuracy_score` over completed sessions, one score per session (the newest log if there are two), ignoring a log whose score is null or is 0 with a null `range_of_motion`. Shown as a whole percent, the same banding as Progress (`ScoreBand`). | no scored session yet -> **unknown (dash)**, not 0% |
| **Current streak** | number of consecutive Manila calendar days, ending **today or yesterday**, that each have at least one completed session. A session today counts today; if there is none today the streak is still alive through yesterday (so it does not show 0 every morning). No session today **and** none yesterday -> 0. | 0 shows "0" |
| **Last session** | `max(completed_at)` of completed sessions | none -> dash |
| **Plan followed** | **not defined, see below** | hidden |

**Plan followed: recommend hiding it.** A percentage needs a denominator (how many sessions were expected), and nothing in the data says how many. Computing it from the daily assumption would show a therapist that a patient who was told to exercise three times a week "followed 43% of the plan" - a number the app made up, on a screen a clinician may act on. So: remove the "Plan followed" / "Adherence" figure from both apps until a plan can say how often (adding a `sessions_per_week` or `days` field to `exercise_plans`, the portal's assignment form and the plan screens is a separate, post-defense change; it is the right fix).

What can be shown honestly in its place (my suggestion, your call): **"Days active in the last 14 days: 5 of 14"** - a plain count of Manila days with a completed session, no target involved. It gives the portal's dashboard a real column to rank by (the "high/medium/low adherence" split would be relabelled "active days" with new bands) without pretending to know the prescription.

## 4. Options

### (a) One read-time view used by both apps (recommended)

A `public.patient_stats` view (`WITH (security_invoker = true)`) with one row per patient: `patient_id, total_sessions, avg_score, current_streak, last_session_at, active_days_14`. Both apps read it (`patient_id = ...` for one patient, `in (...)` for a list).

- **Correct by construction:** computed from the sessions on every read, so the streak decays by itself overnight and nothing can drift or be forged. One definition, in SQL, for both clients.
- **RLS comes for free:** `security_invoker` makes the view run with the caller's rights, so a patient gets their row, an assigned therapist gets their patients' rows, and nobody gets anything new. No new `SECURITY DEFINER` door (unlike `get_my_therapist`, which needed one because it crosses a table the caller cannot read). The cost: if the `sessions` SELECT policy is narrower than the `patients` one for some role (query D), those stats read as 0. Fix by adjusting the policy, which is the same problem the portal already has.
- **Lists are one query**, not one RPC call per patient (the portal's table, Android's therapist list).
- Cost: aggregation on every read. Data volume is tiny (tens of patients, hundreds of sessions) and one index `sessions (patient_id, status, completed_at)` is enough.
- The old columns stay in place, unread (drop them after the defense). Writers (`AddPatientModal`, `patientStore`) stop sending 0.

### (b) Triggers that keep the `patients` columns up to date

Familiar, and the apps would not change their queries. But: **streak and any "recent" number decay with the calendar, not with a new row**, so a trigger on `sessions` alone leaves a patient on "5 days" after a week away; it needs a scheduled job (`pg_cron`) as well, which is more moving parts to verify. The columns stay writable by the patient (`patients_self_update`) and by the app. Two triggers (insert and update of status), the same definitions as SQL functions, and a backfill. This is probably what `recalculate_patient_stats` was meant to be; query A says what it is.

### (c) Each app computes it itself

Fetch the sessions and logs and count them in Kotlin and in TypeScript. No database change, but **two implementations of the same rule** (the exact situation that made the numbers disagree), every therapist list needs every patient's sessions (N+1 or a very large read), and the two clients' time zones would differ (the phone's, the therapist's laptop's). Not recommended.

### Recommendation

**(a)**, unless query A reveals a good existing function and trigger, in which case I will tell you before choosing. It is the only option that gives both apps the same number by construction, cannot go stale, cannot be forged and keeps access rules where they already are. It also fits the pattern already used (`get_my_therapist`: one SQL object, a migration under stream-frontend, a post-flight script of role simulations).

## 5. Verification plan (simulated roles, as for `get_my_therapist`)

The migration file will carry its own pre-flight and post-flight like `20261006_add_get_my_therapist_rpc.sql`. Post-flight, each in `BEGIN; SET LOCAL ROLE authenticated; set_config('request.jwt.claims', ...); ...; ROLLBACK;`:

1. **Numbers equal hand counts** for the existing test patients (Bob Johnson, "test", Full Patient): total = `count(*)` of completed rows, score = hand-averaged, streak = by eye from `completed_at`.
2. **Patient sees only their own row**: `select count(*) from patient_stats` = 1 as Bob; the other patient's `patient_id` returns 0 rows.
3. **Assigned therapist** sees exactly their patients (and the unassigned ones only if the `patients` policy lets them, as today); **a different therapist** sees none of Bob's.
4. **A therapist with no patients** and **a patient with no sessions**: 0 rows / total 0, score null, streak 0.
5. **anon** is refused (no `GRANT` to anon).
6. **Time zone edge**: insert (in a transaction that is rolled back) a session completed at 23:50 Manila time (= 15:50 UTC the same day) and another at 00:10 Manila the next day: two days, streak 2, not 1 or 3.
7. **Streak rules**: session today only -> 1; yesterday only -> 1; two days ago only -> 0; gap breaks the run; two sessions one day count once.
8. **Abandoned and unscored**: `paused` and `in_progress` rows are not counted; a log with score 0 and null range of motion does not lower the average; a completed session without a log counts toward the total but not the average.
9. **Policies unchanged**: `select count(*) from sessions` as the patient still returns only their rows (no widened access).

Client tests: Android unit tests for the mapping (null -> dash, 0 -> "0"), a Roborazzi/compose test for the loading state, a golden comparison of the Kotlin and TypeScript display code against the same fixture; the portal has no test runner today (see the estimate).

## 6. Loading state (no "0%" while loading)

Today `PatientViewModel.kt:160-162` returns `"${profile?.x ?: 0}"`, so Home shows 0%, 0, 0 until the profile arrives, and a patient model built from a missing column is 0 (`PatientRow` and `PatientProfile` default to 0). Fix, display and mapping only:

- stats become **nullable** (`PatientStats?`), `null` = not loaded or failed;
- Home and the therapist screens show the dash used on Profile (B9) while `null`, a real 0 shows "0", an unscored patient shows a dash for the movement score;
- the stats load is separate from the profile, so a failed stats load shows dashes and a retry (the existing reload), not zeros;
- portal: the cards and the dashboard distribution treat `null` as "no data" (not 0%), and `AdherenceBar` gets a "no data" state.

## 7. Size of the change (my estimate, option (a), "plan followed" hidden)

| Part | What | Size |
|---|---|---|
| **stream-frontend `supabase/migrations`** | one migration: view, one index, grants, comments, pre-flight, 9-step post-flight, rollback | ~120 lines SQL (+ ~80 lines of comment and post-flight) |
| **stream-frontend `src`** | `patientStore` (load stats, merge by `patient_id`), `types`, `PatientsView`, `DashboardView` (distribution and "sessions today" from `last_session_at`), `PatientProfileView`, `ReportsView`, `reportStore` (use completed-only and the same rules), `AdherenceBar` ("no data" state, relabel), drop the 0-inserts in `patientStore` / `AddPatientModal`, regenerate `database.types.ts` | ~8 files, ~200 changed lines. No test runner exists (`package.json` has no test script), so verification is the SQL post-flight plus a manual pass of the five screens. |
| **Android `STREAM`** | `PatientRepository.getPatientStats` + `PatientStats` model, `PatientViewModel` (nullable state, loading), `PatientHomeScreen` / `StatsRow` / `ProfileScreen` (drop the "Plan followed" card, dashes), `TherapistRepository` + `PatientDetailScreen` + `TherapistHomeScreen` (same view), strings (EN/FIL), tests, device checklist items | ~9 files, ~250 changed lines incl. ~100 of tests |
| Order | 1. you run step 0 queries; 2. migration + role simulation (you apply it, as before); 3. Android and portal in parallel, same definitions; 4. device/portal check of one real patient on both | about 2.5 working days in total, most of it the portal screens and the role simulation |

## 8. Decisions I need from you

1. Run the step 0 queries (above) and send the output.
2. **Plan followed:** hide it in both apps (recommended), with or without the "days active in the last 14 days" replacement?
3. **Streak:** today-or-yesterday, Asia/Manila - agreed?
4. **Average movement score:** ignore unscored logs (0 with no range of motion) - agreed? (Alternative: count them as 0; I advise against it.)
5. **Option (a)** unless step 0 changes the picture.
6. Before the defense, or only the minimum (hide the numbers that are wrong, show dashes) if time is short? A minimal version, hiding "Plan followed" and the loading-state fix on Android, is about half a day and needs no database change.
