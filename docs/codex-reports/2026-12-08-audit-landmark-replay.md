# D-012 adjacent audit: movement replay for the therapist — 2026-12-08

Gate: AUDIT. Android `V1` at `e27a521`; portal read only at `cbb1f12`. No code, schema, build, device, or live database change. The panel's phrase **“video to the therapist”** cannot be claimed for the proposed fallback: this is a sampled landmark skeleton replay, with no camera image, sound, face, or room background. It still reveals identifiable health-linked movement when attached to a patient and session. Identity verification is outside this audit.

Evidence labels: [DB] committed schema/policies only, not live DB; [TEST] test source inspected, not run; [MOCK] mocked e2e source inspected, not run; [LIVE] prior dated verification cited, not repeated; [NOT RUN] this audit's checks.

## Findings by severity

| Severity | File, function, line range | One-line root cause / consequence |
| --- | --- | --- |
| High | `app/src/main/java/com/tech/stream/ui/screens/ExerciseSessionScreen.kt`, `onResults`, 230–247; `app/src/main/java/com/tech/stream/viewmodel/ExerciseSessionViewModel.kt`, `processLandmarks`/`completeSession`, 189–250, 427–475; `app/src/main/java/com/tech/stream/data/supabase/SessionRepository.kt`, `completeSession`, 105–151 | [DB] The live callback has landmarks and a monotonic frame timestamp, but the save path writes only aggregate session/log values, so a therapist cannot replay a past set. |
| High | `stream-frontend/supabase/supabase/migrations/20261111104449_baseline_security.sql`, `sessions_select`/`session_logs_select`, 201–229; `20261111104421_baseline_logic.sql`, `current_therapist_id`, 16–28 | [DB] Existing summary access follows the current patient assignment and verified-active therapist helper; a recording needs its own explicit, narrower RLS policy and must not be a public Storage object. |
| High | `app/src/main/res/values/strings.xml`, `camera_ask_message`/`faq_7_a`, 31, 176–177; `values-fil/strings.xml`, 34, 187–188; `app/src/test/java/com/tech/stream/ui/screens/B9SourceRulesTest.kt`, 91–98 | [TEST] “Your video is not saved or shared” is literally still true for a skeleton-only trace, but materially incomplete once movement coordinates are retained and made available to a therapist. The test pins that exact sentence. |
| Medium | `app/src/main/java/com/tech/stream/ml/LiveStreamFrameProcessor.kt`, `toProcessedLiveFrame`, 14–40; `PoseLandmarkerHelper.kt`, `createPoseLandmarker`, 54–78; `ExerciseSessionScreen.kt`, camera analyzer, 349–369 | [DB] CameraX drops queued frames and Heavy callbacks are asynchronous; a 5 Hz replay is sampled model output, not continuous video or a guaranteed cadence. |
| Medium | `app/src/main/java/com/tech/stream/data/supabase/SupabaseClient.kt`, client setup, 10–16; `app/build.gradle.kts`, dependencies, 93–96 | [DB] Android installs Auth, Postgrest, and Realtime only; there is no Storage client. A capped `jsonb` record can use existing Postgrest, while actual video requires a new upload path. |
| Medium | `stream-frontend/src/views/PatientProfileView.vue`, Sessions tab, 149–156; `src/components/history/SessionHistoryTable.vue`, table, 1–45; `src/stores/patientStore.ts`, `fetchPatientSessions`, 112–139 | [DB] Session history has no replay affordance, metadata, or payload read. A replay button belongs on a completed session row, with the payload fetched only when opened. |
| Medium | `app/src/main/java/com/tech/stream/viewmodel/ExerciseSessionViewModel.kt`, `completeSession`, 443–475; `SessionRepository.kt`, `completeSession`, 105–151 | [DB] Completing a session patches `sessions` then inserts `session_logs`; an optional recording insert is a third request and can fail separately. The UI must say “replay unavailable” unless that insert succeeds. |

## Trace and bounds

- **Write path today.** `ImageProxy.toProcessedLiveFrame()` creates an in-memory rotated `MPImage` and an `uptimeMillis` timestamp. Pose Heavy (`pose_landmarker_heavy.task`) returns one pose's 33 normalized landmarks per callback; each landmark has x/y/z and visibility/presence, plus `result.timestampMs()`. The screen also receives the result image width/height, passes landmarks and timestamp to `RepCounter` through the ViewModel, and draws the current pose. Hand landmarks arrive separately and need not be captured. `SessionRepository.completeSession()` patches status, duration, completed time, then inserts a log with exercise, reps, mean score, maximum observed excursion, notes and created time. No per-frame coordinates, angle series, image, or audio is written. [DB]
- **Read path today.** The portal queries sessions with `session_logs`, maps them to D-012 history rows, and renders the Sessions table. Android history likewise reads log aggregates. Neither app has a replay read path. `sessions.reps_completed` is not updated by Android; `session_logs.reps_completed` is the count source. [DB]
- **Proposed compact trace.** One explicitly consented **up-to-60-second set** per completed session, sampled from successful pose callbacks at no more than 5 Hz, maximum 300 frames. Store eight upper-body joints in MediaPipe order `[11,12,13,14,15,16,23,24]` (both shoulders, elbows, wrists, hips). Each frame is `[relative_ms, x11,y11,v11, ..., x24,y24,v24]`, 25 integers. Clamp normalized x/y to 0–1 and quantize to 0–1000; quantize visibility to 0–255. The player labels low-visibility joints as missing rather than joining them across gaps. Keep original relative callback times for variable-rate playback. No raw frames, face joints, hand joints, or z. This is a display trace, **not** a faithful clinical measurement archive or enough data to recompute every score. [NOT RUN]
- **Size estimate.** About 80–150 JSON bytes/frame, thus 24–45 KB for 300 frames, plus metadata; the server enforces a 64 KiB serialized payload cap. A 10-minute 5 Hz trace would be roughly 240–450 KB and is outside this slice. Real fixture serialization and Postgrest round-trip must confirm these estimates. Heavy may deliver fewer than 5 pose callbacks/s on Nathan's phone; the replay must show its actual sampled cadence. [NOT RUN]
- **Postgrest versus Storage.** One bounded `jsonb` row per session avoids a new Android SDK, bucket, signed-URL lifecycle, and orphaned object cleanup. It is suitable only for a short sampled set and must be fetched on demand, never with the history list. Full-session traces or raw video justify private Storage plus object policies, resumable upload, and deletion coordination. Supabase documents [JSONB](https://supabase.com/docs/guides/database/json) and [private Storage access control](https://supabase.com/docs/guides/storage/security/access-control). [DB]

## Proposed migration for Claude to apply and live-verify — **not applied**

This is a separate table, not a new `session_logs` column: summary rows stay small and old sessions have no replay. It assumes one selected set per session. Consent version and time are recorded, but a client-provided flag alone does not prove informed consent; the app must present the disclosure before capture and permit exercise without capture. Claude should verify actual extension availability, grants, and RLS under simulated roles before applying live.

```sql
create function public.valid_session_replay_frames(p jsonb, n integer, d integer)
returns boolean language plpgsql immutable set search_path = '' as $$
declare
  f jsonb;
  value_text text;
  frame_time integer;
  last_time integer := -1;
  i integer;
begin
  if jsonb_typeof(p) <> 'object' or jsonb_typeof(p->'frames') <> 'array'
     or n not between 1 and 300 or d not between 1 and 60000
     or jsonb_array_length(p->'frames') <> n
     or octet_length(p::text) > 65536 then
    return false;
  end if;
  for f in select e.value from jsonb_array_elements(p->'frames') as e(value) loop
    if jsonb_typeof(f) <> 'array' or jsonb_array_length(f) <> 25 then
      return false;
    end if;
    for i in 0..24 loop
      if jsonb_typeof(f->i) <> 'number' then return false; end if;
      value_text := (f->i)::text;
      if value_text !~ '^[0-9]{1,5}$' then return false; end if;
      if i = 0 then
        frame_time := value_text::integer;
        if last_time = -1 and frame_time <> 0 then return false; end if;
        if frame_time <= last_time or frame_time > d then return false; end if;
        last_time := frame_time;
      elsif i % 3 = 0 then
        if value_text::integer > 255 then return false; end if;
      elsif value_text::integer > 1000 then
        return false;
      end if;
    end loop;
  end loop;
  return true;
exception when others then
  return false;
end;
$$;
revoke all on function public.valid_session_replay_frames(jsonb, integer, integer)
  from public, anon, authenticated;
grant execute on function public.valid_session_replay_frames(jsonb, integer, integer)
  to authenticated;

create table public.session_replays (
  session_id uuid primary key references public.sessions(id) on delete cascade,
  schema_version smallint not null default 1 check (schema_version = 1),
  consent_version text not null check (consent_version = 'skeleton-replay-v1'),
  consented_at timestamptz not null,
  model_name text not null check (model_name = 'pose_landmarker_heavy.task'),
  frame_count integer not null check (frame_count between 1 and 300),
  duration_ms integer not null check (duration_ms between 1 and 60000),
  payload jsonb not null,
  created_at timestamptz not null default now(),
  expires_at timestamptz not null default (now() + interval '30 days'),
  constraint replay_lifetime check (expires_at > created_at and expires_at <= created_at + interval '30 days'),
  constraint replay_payload_shape check (
    case when jsonb_typeof(payload) = 'object'
           and jsonb_typeof(payload->'frames') = 'array'
      then jsonb_array_length(payload->'frames') = frame_count
           and octet_length(payload::text) <= 65536
      else false end
  ),
  constraint replay_frames_valid check (
    public.valid_session_replay_frames(payload, frame_count, duration_ms)
  )
);

revoke all on public.session_replays from anon, authenticated;
grant select on public.session_replays to authenticated;
grant insert (session_id, consent_version, consented_at, model_name,
              frame_count, duration_ms, payload)
  on public.session_replays to authenticated;
alter table public.session_replays enable row level security;

create policy session_replays_insert_patient
on public.session_replays for insert to authenticated
with check (
  exists (
    select 1 from public.sessions s
    join public.patients p on p.id = s.patient_id
    where s.id = session_id
      and p.user_id = (select auth.uid())
      and s.status = 'completed'
      and s.completed_at is not null
  )
  and consented_at <= created_at
  and consented_at >= created_at - interval '1 day'
);

create policy session_replays_select_therapist
on public.session_replays for select to authenticated
using (
  expires_at > now()
  and exists (
    select 1 from public.sessions s
    join public.patients p on p.id = s.patient_id
    where s.id = session_id
      and p.therapist_id = (select public.current_therapist_id())
  )
);

create index session_replays_expires_at_idx on public.session_replays(expires_at);
-- Claude: enable/verify pg_cron in the live project before scheduling.
create extension if not exists pg_cron with schema pg_catalog;
select cron.schedule(
  'purge-expired-session-replays', '17 2 * * *',
  $$delete from public.session_replays where expires_at <= now()$$
);
```

The proposed validator checks every frame's 25-integer shape, strictly increasing time, coordinate range 0–1000, and visibility 0–255 on the server. Claude must test the SQL, including malformed values and empty arrays; it has not been executed here. Proposed 30-day retention needs Nathan's decision. `expires_at` prevents reads; the scheduled delete actually erases rows. `ON DELETE CASCADE` erases a replay when its session/patient is deleted. No authenticated UPDATE or DELETE is granted; handle an earlier data-subject erasure request via a verified admin/service workflow rather than the therapist browser. [NOT RUN] Supabase documents [Cron scheduling](https://supabase.com/docs/guides/cron/quickstart).

RLS tests must cover the owning patient's completed-session INSERT, another patient's INSERT, in-progress session, payload >64 KiB/malformed frame, assigned verified-active therapist SELECT, pending/inactive therapist, unrelated therapist, patient reassignment, patient direct SELECT, anonymous access, expired row, and actual purge. The live schema may have evolved beyond committed migrations: Claude must compare it first. [DB/NOT RUN]

## Portal and accessibility

Add a replay-available indicator to the Sessions row only when a saved, unexpired replay exists; keep the payload out of `fetchPatientSessions()`. A button opens an existing `AppModal` in `PatientProfileView.vue`; a new `SessionReplayPlayer.vue` renders the eight joints/connecting lines in SVG, lazily loads one trace, and offers Play/Pause, 0.5×/1×/2×, a seek control and elapsed time. The dialog already traps and restores focus. Do not autoplay; with `prefers-reduced-motion`, show a still until explicit Play. Provide a textual alternative (sample time, visible joints, and an explicit “sampled movement, not video” label), keyboard operability, visible focus, 44 px targets, and non-colour cues for low visibility. Show loading, expired/unavailable, and save-failed states; never display a sample or “saved” badge without a Supabase row. Use existing design tokens. Likely portal files: `src/views/PatientProfileView.vue`, `src/components/history/SessionHistoryTable.vue`, new player component, `src/stores/patientStore.ts`, `src/services/database.types.ts`, `src/types/index.ts` or the actual session type file, and `e2e/patient-history.spec.ts`/mock backend. Read the concrete type file before implementation. [DB/MOCK]

## Privacy and claim inventory

- **Literal versus understood promise.** Skeleton capture preserves the literal claim that *video* is not saved, but the current English/Filipino consent and FAQ omit the newly shared movement trace. Replace `camera_ask_message` and `faq_7_q/a` in `values/strings.xml:31,176–177` and `values-fil/strings.xml:34,187–188`; update `B9SourceRulesTest.kt:91–98`, which pins the old sentence. Proposed plain wording: “STREAM does not save camera video or sound. If you agree, it saves a short, simplified movement skeleton from this session for your assigned therapist to review. It is deleted after 30 days. You can exercise without saving a replay.” Filipino text needs human review. Put an explicit opt-in control before recording, default off, and show a separate failure state if upload fails. If raw video is chosen instead, “video is not saved” becomes directly false. [TEST/NOT RUN]
- `docs/ui-ux-audit-2026-10-11.md:238–245,273–275,432` recorded a true October implementation fact (“no landmarks stored”). Preserve its historical finding and append a dated supersession note after release. `docs/angle-aspect-investigation.md:98,129,140` says raw landmarks are not stored and offline replay is unavailable; qualify that old sessions still cannot be replayed and the new sampled subset cannot recompute all old scores. `STREAM/PRODUCT.md:11` and `stream-frontend/PRODUCT.md:11` broadly describe shared Storage; clarify that Android's replay path is Postgrest/JSONB if this option ships. The Week 1 vault log's privacy to-do must be resolved in a proposed vault update only. [DB]
- No thesis/paper `.docx` or `.pdf` was present in the accessible STREAM/portal trees. Nathan must find and amend any Chapter 3/4 sentence promising “video to the therapist,” “no movement data saved,” or full-session recording. Use “consented, sampled skeleton replay” in the paper, with duration, joint subset, cadence, and limits. Do not label the demo GIF as patient video. [NOT RUN]
- The trace is linked to a named patient's therapy session. Although it omits pixels and face coordinates, it exposes limb movement, pace, posture, tracking gaps and potentially impairment. Restrict purpose to assigned therapist review, collect only the chosen set, avoid logs/analytics with coordinates, disclose recipients and 30-day deletion, encrypt in transit and rely on Supabase at-rest controls, provide withdrawal/deletion contact, and document who can export or screenshot. Philippine RA 10173 requires transparent, proportionate processing and a lawful basis for sensitive health-linked data; the [National Privacy Commission Act text](https://privacy.gov.ph/data-privacy-act/) and [IRR](https://privacy.gov.ph/implementing-rules-regulations-data-privacy-act-2012/) are the primary references. Nathan/ethics adviser should approve the final notice and retention. [NOT RUN]

## Options, effort, and recommendation

| Option | Rough Codex work | What it cuts / breaks | Risk |
| --- | --- | --- | --- |
| A — portal-only illustrative skeleton | 1–2 h | Cuts Android capture, persistence, consent and RLS. It is a mock demonstration and **does not meet** “to the therapist” for a real patient; cannot be presented as actual session evidence. | Low technical risk, high claim risk. |
| **B — one consented 60-second set, JSONB, therapist replay** | **4–6 h** implementation and mocked tests, plus Claude migration/live RLS verification and Nathan's one phone run | Cuts raw video, full-session capture, hand/face/leg joints, download/export, and old-session backfill. Calling it “video” would be false; fast motion may be under-sampled at Heavy callback cadence. | Moderate; upload, consent, and RLS are hard gates. Half-day target is plausible only if scope remains this narrow and SQL approval is prompt. |
| C — actual video or full-session trace in private Storage | 10–16+ h, likely more with phone/debugging | Satisfies a literal video request if raw video, but needs CameraX recording, Storage client/resumable upload, private bucket policies, object deletion, much more consent and retention work. Delays other panel revisions and the single phone test. | High privacy, bandwidth, failure-recovery and schedule risk. |

**Recommend B only if the panel accepts a skeleton replay in place of literal video.** It is the smallest end-to-end slice that can be built and mock-tested in roughly half a day, and it gives a therapist a real patient-linked motion trace without raw footage. If literal video is mandatory, state that B does not satisfy it and choose C or negotiate the requirement. Do not begin capture before the privacy notice, server validation, RLS, and deletion mechanism are accepted. D-011 Heavy remains unchanged; the real callback cadence and low-visibility behavior must be measured in Nathan's final paired phone test. [NOT RUN]

## Questions Nathan must answer

1. Will the panel accept **sampled landmark skeleton replay** as the “video to the therapist” fallback, with that exact label in the demo and paper?
2. Is one chosen, maximum 60-second set per completed session sufficient; should recording begin after calibration or only on an explicit “Record this set” action?
3. Approve 30-day retention and explicit per-session opt-in, with exercise still available when declined? Who receives and handles early deletion requests?
4. Can the final paired Lite/Heavy phone run include one consented replay, one declined replay, a low-visibility segment, and portal playback under the assigned therapist login?

## Verification required after a decision

- **Built [NOT RUN]:** Android JDK 21 offline `clean assembleDebug`; portal production build/type check. Check APK size and that no Storage client or video permission was added under B.
- **Unit [NOT RUN]:** deterministic encoding/decoding round trip; 300-frame/64 KiB boundaries; quantization and low visibility; no capture after decline/pause/dispose; successful session with failed replay upload shows honest state. Keep aggregate scoring/counting unchanged.
- **Mocked e2e [NOT RUN]:** session history displays button only for a returned replay; modal playback, pause/speed/seek, reduced motion still, keyboard/focus, empty/expired/error. Mocked Playwright proves UI wiring, **not RLS**.
- **DB [NOT RUN]:** Claude tests, then applies the proposed per-frame validator and migration, tests the role matrix and purge on live or a faithful test DB, confirms no client-readable payload for unassigned/pending/inactive therapists and that reassignment revokes access.
- **Device [NOT RUN]:** fold into Nathan's one final phone test. On Heavy, opt in for one set, compare sampled callback rate and landmark gaps with `STREAM_CAL`, finish and confirm replay on the portal; decline another and confirm no row; interrupt upload and confirm no “saved” claim. Compare displayed movement timing, do not infer clinical accuracy from the replay.

## Deviations and STOP conditions

- No named report filename appeared after “report named below”; this report uses `2026-12-08-audit-landmark-replay.md` as the task-date default. No source/portal/vault file was edited, staged, committed, or stashed. Existing Android dirty IDE/Gradle files and the prior Task A audit report were left untouched.
- No build, test, live database query, or phone test was run. No STOP condition was triggered in this read-only audit. The recommended implementation is blocked on Nathan's scope/consent choices and Claude's migration review; this audit makes no claim of approval.

## Vault notes

- Proposed decision: accept or reject “sampled upper-body skeleton replay” as the panel fallback; do not call it video. D-011 Heavy remains locked.
- New lesson: summary-only session writes and callback frame drops mean a real replay needs explicit bounded capture, retained timestamps, and an honest sample label.
- Security follow-up: new therapist-only RLS must use `current_therapist_id()`, current assignment, a real purge job, and simulated-role verification; Claude owns application/live verification of SQL.
- Privacy follow-up: replace English/Filipino camera/FAQ disclosure, record opt-in and retention, annotate the October audit historically, and align Chapter 3/4 claims.
- Session status: audit complete [DB/source inspection]; build, unit, mocked e2e, live DB and device verification [NOT RUN]. Await Nathan's decision before implementation.

Waiting for your decision.
