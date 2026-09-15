# Product

<!-- impeccable:product-schema 1 -->

## Platform

android

## Stack

Kotlin + Jetpack Compose (Material 3), CameraX, MediaPipe Tasks Vision (pose + hand tracking), MVVM (repositories → viewmodels → screens), kotlinx.serialization. Backend: Supabase (Postgres, Auth, Storage, Realtime, RLS) shared with the companion web portal (see `stream-frontend/PRODUCT.md`). Correction: this is not greenfield — the full patient-facing screen set already exists and is substantial (~4,700 lines across Home/Exercises/Exercise Detail/Session/Summary/Progress/Profile/Caregiver Mode/Messages/Notifications/Settings/Help, plus auth/onboarding), already largely on the locked color tokens. There are also therapist-side Android screens (`TherapistHomeScreen`, `PatientDetailScreen`) beyond the two-surface (Android patient / Vue therapist) split originally assumed — scope and purpose not yet reconciled with the Vue portal's overlapping therapist functionality.

## Users

Stroke patients undergoing telerehabilitation at home in the Philippines, and their caregivers. Many patients have motor, cognitive, or vision impairment as a direct result of stroke — this is a confirmed, not hypothetical, accessibility constraint on every screen. Caregivers may operate the app on the patient's behalf ("Caregiver Mode" is a named planned screen).

## Product Purpose

Guides a stroke patient through prescribed rehabilitation exercises at home, using the phone camera and on-device AI (MediaPipe) to track body motion and give real-time form/accuracy feedback, then reports session results back to the patient's rehabilitation therapist through a shared Supabase backend. Exists to make consistent, correctly-performed home exercise possible without a clinician physically present for every session.

## Positioning

Real-time, camera-based AI motion tracking (MediaPipe) that scores exercise form and accuracy on-device, purpose-built for a stroke-rehab exercise population and priced/deployed for the Filipino healthcare MSME market — not a generic fitness-tracking app repurposed for rehab.

## Operating Context

- Used at home by the patient, typically unsupervised or with a caregiver present, camera-based sessions likely in a living room or bedroom, not a clinical setting.
- Writes session results to `exercise_sessions` and reads assigned exercise plans; data must reconcile with the therapist-facing web portal's `sessions`/`exercise_plans` tables (see Known Constraint below).
- Business context: part of a two-surface product being built simultaneously for investor pitching (₱3M seed round) and real deployment with healthcare MSME clinic partners — design work should read as credible to both a clinical partner and an investor, not just usable.

## Capabilities and Constraints

- **No hardcoded/static data** is an architectural rule for this system: all exercise, plan, and session data must come from the live Supabase database, never mocked/placeholder data left in shipped screens.
- **Schema mismatch history:** the original split between Android's `exercise_sessions` table and the web portal's `sessions` table (documented in the Aug 2026 handoff doc as an unresolved bug class) has since been resolved on the Android side — a later commit dropped the unused `exercise_sessions` table entirely. The schema is mid-migration toward `sessions` + a new `session_logs` table (per-set/rep accuracy detail), plus `started_at` timestamps and `therapist_id` on patients; the Vue portal side of this migration is still in progress (uncommitted as of this session — see `stream-frontend/PRODUCT.md`). Treat the old two-table description as historical, not current.
- Full patient-facing screen inventory (already built, not a plan): Splash/Onboarding, Login + Role Selector, Patient Home Dashboard, Exercises, Exercise Detail, Exercise Session (full-screen camera + pose overlay), Session Summary, Progress Analytics, Profile, Caregiver Mode, Messages, Notifications, Settings, Help. Reconciliation against a new locked-token design reference (`design/stream-patient-app.html`) is in progress rather than net-new screen construction.
- Terminology: "patient" (not "user") for the primary app persona in product language; "session" = one completed exercise/tracking instance.

## Brand Commitments

- Color palette is locked: Primary Blue `#0EA5E9`, Teal Accent `#14B8A6`, Deep Navy `#030213` (full token set including neutrals, status colors, and component mappings recorded in the prior design spec — see `stream-frontend`'s handoff doc for full values, to be formalized into DESIGN.md later).
- Typography: DM Sans is the intended production typeface (a prior React-reference spec assumed system-UI fonts; DM Sans supersedes that for this build).
- Logo is explicitly unresolved — concepts explore ECG / neural-network visual language, nothing finalized. Do not treat any existing logo concept as final.
- Icon system: Lucide, per the shared cross-platform design spec.

## Evidence on Hand

- A full prior design system spec exists (colors, type scale, spacing, component specs, screen-by-screen layout specs) written against a React/Tailwind reference build, not yet ported to Compose/Material 3 — useful as design intent, not as implemented truth for this codebase.
- No real patient data, testimonials, or case studies exist yet; do not fabricate them for any patient-facing or investor-facing surface.
- No logo/brand image assets exist in the repo yet.

## Product Principles

1. Design must remain trustworthy to two audiences at once — real stroke patients/caregivers using it unsupervised, and investors/clinical partners evaluating it — without compromising either.
2. Accessibility for motor, cognitive, and vision impairment is load-bearing, not a nice-to-have: large touch targets, high contrast, low fine-motor-precision demands, and low cognitive load on every patient-facing screen.
3. Never let a screen imply data (sessions, plans, progress) that isn't actually coming from Supabase.
4. Follow Material 3 as the native rulebook (Compose, Material components, Android motion/back-gesture conventions); this is a Material app, not an iOS app in Android's skin.
5. Session-writing screens must stay aware that the schema is mid-migration (`session_logs`, `started_at`, `therapist_id`) — verify current column/table names against the live Vue-side migration rather than the original handoff doc's schema dump.

## Accessibility & Inclusion

Confirmed product-specific requirement, not yet tied to a named standard (e.g. WCAG level unconfirmed): the patient population includes people with post-stroke motor impairment (reduced fine motor control, one-handed use, tremor), vision impairment, and possible cognitive load sensitivity. Every patient-facing screen must favor large touch targets, strong contrast, minimal reliance on precise gestures, and simple/low-load interaction patterns. Caregiver Mode exists partly to cover patients who cannot operate the app independently.
