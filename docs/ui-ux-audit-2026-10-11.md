# STREAM patient app: UI/UX audit (Phase 1)

**Date:** 2026-10-11 · **Branch:** `V1` · **Scope:** every patient-facing screen, theme, navigation, shared components (therapist screens only noted).
**Method:** static read of the code, plus measured contrast (WCAG relative-luminance formula, alpha blended over the real background). fontScale, insets and keyboard behaviour are *predicted from code* and need on-device or preview confirmation. Skills applied: design-critique, accessibility-review (WCAG 2.1 AA), design-system, ux-copy.

Paths below are relative to `app/src/main/java/com/tech/stream/ui/` unless they start with `app/` or `docs/`.

## 0. Decisions recorded after review (2026-10-11)

| # | Decision |
|---|---|
| Git | Earlier work committed separately first (4 commits). Batch commits contain only that batch's files. The two local `.idea` modifications stay uncommitted. |
| DM Sans | Approved. Bundle the OFL files in `res/font`; no runtime font provider. |
| Grid | Keep the locked spec scale (4/8/12/16/20/24). Remove only the 59 off-scale values. `Spacing` and `Shapes` tokens arrive in B5. |
| Previews | `@Preview` at fontScale 1.0 / 1.3 / 2.0 approved. Paparazzi was attempted and is incompatible with this toolchain; **Roborazzi 1.60.0 works** and renders the same previews to PNG (see section 5). |
| F-26 | A minimal Messages/Help entry on Home. No tab-bar redesign yet. |
| F-23 / F-24 | Confirm dialogs on Session Back, Session Finish and Home Sign Out, reusing the Profile dialog pattern. |
| F-04 | An "Open Settings" button for denied camera permission. |
| Emergency | Tap-to-dial 911 using `ACTION_DIAL` (dialer only, never auto-call). Wording marked **PENDING CLINICIAN REVIEW**. No therapist phone number anywhere. |
| F-18 | Do **not** wire the toggles. Hide High Contrast, Large Text, Haptic and Voice from Settings until they work; state reads stay untouched. |
| F-38 | Onboarding stays untouched for now. |
| Filipino | I write the translations and list every new FIL string in each batch report. Emergency wording needs clinician and native-speaker sign-off before release; it ships behind a visible `TODO` comment. |
| B1 colour | Use `#0A79AD` directly for the notice; B3 replaces it with the token. |

## 1. Source-of-truth reconciliation

| Claim | Result |
|---|---|
| `android-app-audit-update-2026-10-07.md` and `android-app-audit.md` exist | **Neither exists** under `C:\Users\Ethan\stream`. Used `AUDIT_REPORT.md` (2026-08-13), `PRODUCT.md`, the handoff doc and `design/stream-patient-app.html`. |
| Handoff doc: white on `#0EA5E9` is 4.8:1 | **False. Measured 2.77:1.** Same doc: `#94A3B8` on white 3.5:1, actually 2.56:1. |
| Web portal has a fixed primary token | **Confirmed.** `--color-primary-solid: #0A79AD` (`stream-frontend/src/styles/stream-locked.css:30`): white on it 4.83:1; hover `#096F9F`, active `#08628D`. Reused. |
| `AUDIT_REPORT` §10: six screens unreachable | Mostly fixed. Only `OnboardingScreen` is still unreachable. |
| `PRODUCT.md`: "largely on locked tokens" | True for the palette, with 18 stray hex values. DM Sans is **not** wired in. |
| Design spec is fully accessible | No. It uses 44px/40px buttons and 11-12px text, and shows `#0EA5E9` as the white-text button fill. Where it conflicts with WCAG, follow WCAG. |
| Real toolchain | **AGP 8.7.3, Kotlin 2.1.0, Gradle 9.3.1** (root `build.gradle.kts` + wrapper). The values in `gradle/libs.versions.toml` (AGP 9.1.0, Kotlin 2.1.10) are unused. |

Correction made during the audit: Material 3 enforces a 48dp minimum touch target on Button/IconButton/TextButton/Checkbox/Switch, so there are no touch-target failures. The issue is 40dp *visible* buttons and hierarchy.

## 2. Design critique (summary)

- **First impression:** coherent, friendly card UI with a clear 4-tab home. Every screen opens with a heavy gradient header whose white text fails contrast (2.07-2.76:1). Primary actions are mid-page or at the end of long scrolls.
- **What works:** errors go through a sanitising mapper with a test guard; most screens have loading/empty/error states; Session controls are bottom-anchored with icon plus text and a 12dp gap; Profile sign-out has a confirmation; no `maxLines`/ellipsis anywhere (text wraps, never truncates); a bilingual emergency notice exists; notification unread state is bold plus a dot, not colour alone.
- **Structural gaps:** `components/` holds only the pose overlay and a refresh helper, so every screen rebuilds its own header/stat card/chip/button; zero `semantics` modifiers across 22 files; `strings.xml` contains only `app_name`.

## 3. Key contrast measurements

| Pair | Ratio | Needed |
|---|---|---|
| White on `#0EA5E9` (buttons, headers, my message bubbles) | **2.77** | 4.5 |
| White on `#0284C7` (header gradient end) | 4.10 | 4.5 |
| White on Teal `#14B8A6` (Home gradient end) | **2.49** | 4.5 |
| White on SuccessGreen `#10B981` (Finish buttons, Summary header) | **2.54** | 4.5 |
| White @80% on blue header / on Teal header | **2.26 / 2.07** | 4.5 |
| Slate400 text on white / on Slate50 | **2.56 / 2.45** | 4.5 |
| Slate300 text on Slate50 | **1.42** | 4.5 |
| Chip text: green on light green / orange on light orange / red on light red / blue on Blue50 | **2.24 / 1.93 / 3.08 / 2.55** | 4.5 |
| Disabled Help cards (0.45 alpha) | **1.46** | n/a |
| Disabled Caregiver Start button | **2.08** | n/a |
| Switch off-track `#CBD5E1` on white | **1.48** | 3.0 |
| Text-field border `#E2E8F0` on white | **1.23** | 3.0 |
| Green vs red pose skeleton, against each other | **1.48** | 3.0 |
| Camera card text over a bright wall: white 100 / 85 / 78 / 55% | 4.74 / 3.94 / 3.59 / 2.61 | 4.5 |
| Candidates: white on `#0A79AD` / `#08628D` / `#047857` | 4.83 / 6.68 / 5.48 | 4.5 |
| Candidates: `#08628D` on Blue50 / Slate600 on Slate50 / `#1E40AF` on `#DBEAFE` | 6.14 / 7.24 / 7.15 | 4.5 |
| Existing `*Text` status tokens | 6.4-7.6 | 4.5 |

`#0A79AD` on Blue50 is only 4.43, so blue chips use `#08628D`.

## 4. Findings

### P0: safety / blocking

| ID | Screen | File:line | Issue | Evidence | Proposed fix |
|---|---|---|---|---|---|
| F-01 | Exercise Session | `screens/ExerciseSessionScreen.kt:447-535` | No "stop if you feel pain or dizzy" guidance or emergency info during a session. Help is only reachable by leaving the session and going Home, Profile, Help. | `EmergencyNoticeCard` rendered in only 2 places (`patient/HelpScreen.kt:198`, `patient/ConversationScreen.kt:119`). | Always-visible strip in the control panel: "Stop if you feel pain or dizzy. Emergency? Call 911" (EN/FIL) plus a tap-to-dial (`ACTION_DIAL`) button. |
| F-02 | Help / emergency card | `patient/HelpScreen.kt:198`, `patient/EmergencyNoticeCard.kt:54-66` | Disclaimer is last under 8 FAQs; 14sp; `lineHeight = Unspecified` discards the 21sp line height (about 1.2x); EN and FIL are two long paragraphs; no number to call. | 14sp, below the 16sp minimum. | Move to top; bold headline "Emergency? Call 911" / FIL; body 16/24; keep both languages; `strings.xml` + `values-fil`. **PENDING CLINICIAN REVIEW.** |
| F-03 | Caregiver, Messages, Home | `patient/CaregiverModeScreen.kt:42`, `patient/MessagesScreen.kt:79`, `patient/PatientHomeScreen.kt:152` | Checklist asks about "acute pain or dizziness" but never says what to do if yes. Chat is where an urgent symptom would be typed. Home has no Help/emergency entry. | Notice absent on 3 of 5 relevant paths. | Compact notice variant in Caregiver and above the chat input; minimal Home Help/Messages entry (approved). |
| F-04 | Session / Detail dead ends | `screens/ExerciseSessionScreen.kt:244-257`, `:129-161`, `session/ExerciseDetailScreen.kt:88-120` | "No active session", "assignment unavailable" and Detail loading have no button. After "Don't ask again" on camera permission, "Allow Camera" silently does nothing. | 0 actionable controls. | Back/Retry using existing callbacks; plain steps; "Open Settings" button (approved). |

### P1: accessibility and usability

| ID | Screen | File:line | Issue | Evidence | Proposed fix |
|---|---|---|---|---|---|
| F-05 | Global | `theme/Color.kt:6`, `theme/Theme.kt:8-9` | White text on `#0EA5E9` filled buttons/headers/bubbles; green Finish/Summary also fail. | 2.77:1, 2.54:1. | `PrimaryBlueSolid #0A79AD` (web token) for filled controls; keep `#0EA5E9` for icons/focus/borders; darker success fill (`#047857`). |
| F-06 | Global | `patient/PatientHomeScreen.kt:385,489`, `patient/ProgressScreen.kt:226` | Slate400/Slate300 used for real text. | 2.56:1; Slate300 1.42:1. 37 Slate400 text uses + 7 Slate300. | `TextSecondary = Slate600` (7.24); Slate400 for decorative icons only. |
| F-07 | Chips (Exercises, Progress, Home) | `patient/ExercisesScreen.kt:232-238`, `patient/ProgressScreen.kt:330-390`, `patient/PatientHomeScreen.kt:884-896` | Chip text uses the bright colour on its tint; Home uses `*Text` tokens, Progress does not. | 1.93-3.08:1. | One `StatusChip` with icon + label + `*Text` colours (6.4-7.6); info uses `#1E40AF` (7.15). |
| F-08 | 16 screens | `patient/HelpScreen.kt:84-92`, `patient/PatientHomeScreen.kt:191-199` +14 | Gradient headers with translucent white text, rebuilt by hand per file. | 2.07-2.26:1 subtitles. | Shared `ScreenHeader`: solid `#0A79AD`/Navy, opaque white, `statusBarsPadding`. |
| F-09 | Session camera overlay | `screens/ExerciseSessionScreen.kt:370-415`, `:356-368` | Coaching/status text at 55-85% white on a 45-55% black card. | 2.61-3.94:1 over a bright background; timer 3.36:1. | Scrim of at least 75% and opaque white text. |
| F-10 | Session pose feedback | `components/PoseOverlayCanvas.kt:49`, `screens/ExerciseSessionScreen.kt:396` | Good vs bad form differs only by green vs red; text feedback is not paired with a state icon. | Green vs red 1.48:1. | Form-status pill (check/! + "Good form" / "Adjust: ..."); colour-blind-safe pair with different line weight. |
| F-11 | Login, Register | `auth/LoginScreen.kt:126-133`, `auth/RegisterScreen.kt:278-283`, `:320-327` | Show/hide password buttons have `contentDescription = null`. | 3 unlabeled interactive icons; the other 71 nulls sampled are decorative. | "Show password" / "Hide password" strings. |
| F-12 | All screens | `patient/SettingsScreen.kt:266`, `patient/CaregiverModeScreen.kt:294`, `auth/RoleSelectorScreen.kt:261`, `patient/HelpScreen.kt:212`, `patient/ProgressScreen.kt:176` | No semantics anywhere: switches unlabelled for TalkBack; checklist label tap does nothing; role cards lack radio/selected state; FAQ rows do not announce expanded/collapsed; chat bubbles do not say who sent them; the bar chart is unreadable by TalkBack; rep count and coaching are not live regions; no headings marked. | 0 uses of `semantics`, `heading()`, `liveRegion`, `Role`, `toggleable`. | Build into shared components: `toggleable(Role.Switch/Checkbox/RadioButton)`, `heading()`, `liveRegion`, `stateDescription`, merged stat cards, chart summary. |
| F-13 | Global typography | `theme/Typography.kt:69-88`; 10sp at `patient/HelpScreen.kt:299`, `patient/ProgressScreen.kt:202,218` | Essential info set in 14sp (`bodySmall`) and 12sp (`labelSmall`); seven 10sp labels. | 12-14sp vs a 16sp minimum. | Essential text to 16sp+; `labelSmall` for timestamps only; remove 10sp. |
| F-14 | Global line height | `patient/MessagesScreen.kt:343`; `Unspecified` at `EmergencyNoticeCard.kt:56,66`, `HelpScreen.kt:244`, `CaregiverModeScreen.kt:130` | Line height below 1.5. | Messages 20/16 = 1.25; `labelSmall` 1.42; Unspecified about 1.2. | Remove overrides; 1.5 in the scale. |
| F-15 | All | `res/values/strings.xml` | No localisation: about 426 user-facing literals, no `stringResource`, no `values-fil`. Only Filipino is hard-coded in the emergency card. Hard `\n` in labels (`HelpScreen.kt:135,143,152`) breaks Filipino wrapping. | 1 resource string vs about 426 literals. | Extract per screen group with FIL translations, flagged for review. |
| F-16 | Many | ROM: `ExerciseSessionScreen.kt:399`, `SessionSummaryScreen.kt:140`, `PatientHomeScreen.kt:926`, `ExercisesScreen.kt:311`, `ExerciseDetailScreen.kt:227,380`, `HelpScreen.kt:57`. Adherence: `PatientHomeScreen.kt:318`, `ProfileScreen.kt:213`. Also `ExerciseSessionScreen.kt:611,622,635` | Jargon and developer copy: "ROM", "Adherence", "standard thresholds", "Uncalibrated", "hand landmarks", "MediaPipe AI", "Supabase Auth", "live patient record", "real Supabase session data", "has not synced". | See file:line. | Grade-6 rewrite, e.g. "How far you can move", "Days you exercised". |
| F-17 | Messages, Notifications, Exercises, Detail, Home | `patient/MessagesScreen.kt:348`, `patient/NotificationsScreen.kt:210`, `patient/ExercisesScreen.kt:277`, `session/ExerciseDetailScreen.kt:267`, `patient/PatientHomeScreen.kt:880` | Raw data shown: ISO timestamps, `yyyy-MM-dd` dates, video URL as text (not tappable). | 5 sites. | Display-only locale-aware date formatter; show a "Watch demo" row instead of the URL. Play behaviour is an open question. |
| F-18 | Settings | `patient/SettingsScreen.kt:128-167` | High Contrast, Large Text, Haptic, Voice toggles save to the profile but nothing reads them. Voice cues always play, in English only (`ml/FeedbackEngine.kt:17`). | A grep found no UI or session reads of the four fields. | **Decision: hide the four toggles until they work; do not wire; state reads untouched.** |
| F-19 | Many screens, Messages | 14 headers using `padding(24.dp)` with no inset handling; `patient/MessagesScreen.kt:182-189` | With `enableEdgeToEdge` and targetSdk 35, headers lack `statusBarsPadding` and the Messages input lacks `imePadding`, so the keyboard likely covers it. | Likely, not confirmed. | Handle insets in `ScreenHeader` and the chat input. **Verify on a device.** |
| F-20 | Summary, Notifications | `session/SessionSummaryScreen.kt:107`, `patient/NotificationsScreen.kt:111-133` | Summary says "Session complete" and never shows a save error. Notifications shows "No notifications" even when loading failed. | `NotificationsViewModel.kt:16,43` has an error the screen ignores. | Render the existing error state with a retry (UI only). |
| F-21 | Profile, Settings | `patient/ProfileScreen.kt:164,170,237`, `:266`, `patient/SettingsScreen.kt:178` | Fabricated fallbacks ("patient@stream.app"); app version hard-coded "1.0.0" while `versionName` is "1.0". Breaks the no-static-data rule. | See file:line. | Show nothing or "—"; use `BuildConfig.VERSION_NAME`. |
| F-22 | Settings, Help | `patient/SettingsScreen.kt:188-193`, `patient/HelpScreen.kt:140-157` | "Data & Privacy: View Policy" is not tappable. Email Support and Tutorial Videos are disabled "Coming soon" dead ends. | Disabled cards 1.46:1 with 10sp text. | Hide from the patient UI until they work. |
| F-23 | Home | `patient/PatientHomeScreen.kt:256-262` | One-tap Sign Out next to the bell, no confirmation. | 8dp from Notifications. | **Approved:** confirm dialog reusing the Profile pattern. |
| F-24 | Session | `screens/ExerciseSessionScreen.kt:345`, `:520` | Back and Finish leave/end the session with no confirmation. | 1 tap. | **Approved:** confirm dialogs. |
| F-25 | Home, Detail | `patient/PatientHomeScreen.kt:152-161`, `session/ExerciseDetailScreen.kt:285` | Two competing "Start" CTAs on Home; Detail's "Start Session" is after about 9 stacked cards. | Primary action off-screen. | Continue to the top of Home; pin Start Session to the bottom of Detail. |
| F-26 | Navigation | `screens/AppNavigation.kt:329` | Messages is 3 taps deep (Home, Profile, Help, Message Therapist). Tab bar exists only on Home. | 3 taps. | **Approved (minimal):** Messages/Help entry on Home; no tab-bar redesign yet. |
| F-27 | Predicted at fontScale 1.3 / 2.0 | Fixed `height(52/56.dp)`: `ExerciseSessionScreen.kt:508,523`, `LoginScreen.kt:172`, `RegisterScreen.kt:530`, `CaregiverModeScreen.kt:227`, `ProfileScreen.kt:312`, `OnboardingScreen.kt:111,140`; 3-up stat rows; Home header row `PatientHomeScreen.kt:220-263` | Fixed-height buttons clip wrapped/Filipino labels; 3-up stat rows with 12sp labels break words; the Home header row overflows; the 120dp bar chart loses its bars. | Predicted from code, not rendered. | `heightIn(min=...)`; stack stat rows at large font scale; verify with previews at 1.0/1.3/2.0. |
| F-28 | Visible button size | `patient/PatientHomeScreen.kt:613`, `patient/ExercisesScreen.kt:284`, `session/ExerciseDetailScreen.kt:285`, `session/SessionSummaryScreen.kt:150-178`, `screens/ExerciseSessionScreen.kt:150` | Primary buttons are the 40dp default (touch target 48dp). Summary has two filled primaries competing. | 24 `Button(` uses, most without a height. | Shared `StreamButton` at 56dp with primary/secondary/destructive variants. Summary: Next (primary), "Back to Home" (secondary), "Try again" (tertiary). |
| F-29 | Disabled states | `patient/CaregiverModeScreen.kt:229-248`, `patient/HelpScreen.kt:262` | Disabled Start button carries its own explanation (2.08:1); disabled cards at 0.45 alpha. | 1.46-2.08:1. | Visible instruction line above the button; legible disabled style. |
| F-30 | Caregiver, Settings, Role cards | `patient/CaregiverModeScreen.kt:294-301`, `patient/SettingsScreen.kt:266-275` | Only the small checkbox/switch is tappable, not the row. | Control only. | Whole row `toggleable` (with F-12). |

### P2: consistency

| ID | Screen | File:line | Issue | Evidence | Proposed fix |
|---|---|---|---|---|---|
| F-31 | Global | `theme/Typography.kt:8-89` | DM Sans is not wired in (no `FontFamily`, no `res/font`); the app renders in Roboto. | 0 font files. | Bundle DM Sans (OFL) in `res/font` (approved). |
| F-32 | Theme | `theme/Theme.kt:7-18`, `theme/Typography.kt` | Only 8 of about 30 Material colour roles mapped, so defaults leak. Typography omits `labelMedium`, `titleSmall`, `displayMedium`, used at `HelpScreen.kt:170`, `ExerciseDetailScreen.kt:343`, `NotificationsScreen.kt:92,203`, `CaregiverModeScreen.kt:145,246`, `ExerciseSessionScreen.kt:571`. | See file:line. | Complete the colour scheme and type scale. |
| F-33 | Components | `components/` has 2 files | Copies instead of shared components: gradient header x16 files, scrim back button x17, stat card x8 variants, score-colour mapper x2 (different colours), hand-built error cards x14 vs `InlineMessageCard` used 5x, section label x6, icon-circle row x about 12. | See counts. | Extract `ScreenHeader`, `StreamButton`, `StatCard`, `StatusChip`, `InlineMessage`, `SectionLabel`, `ToggleRow`. |
| F-34 | Hard-coded colours | `components/PoseOverlayCanvas.kt:49,52`, `auth/ForgotPasswordScreen.kt:49`, `auth/RegisterScreen.kt:98,115`, `auth/RoleSelectorScreen.kt:56,165`, `onboarding/OnboardingScreen.kt:41,48,55`, `EmailVerification:113`, therapist screens | 18 `Color(0x...)`/`Color.Gray` outside `Color.kt`. Purple accents (`#8B5CF6`) differ from the spec (`#9333EA`). | 18 instances. | Map each to a token (Onboarding is out of scope for now). |
| F-35 | Spacing and shape | whole `ui/` | No spacing or shape tokens. | Of 684 dp literals: 336 multiples of 8, 247 multiples of 4 only (12/20/28/36/44), 59 off-grid (6x19, 18x14, 14x13, 10x6, 22x4, 3x2, 5x1). Radii: 20 (33), 16 (22), 12 (19), **14 (8, off-spec)**, **24 (2, off-spec)**. Card padding mixed 12/16/20/24. | `Spacing`/`Shapes` tokens (B5); remove only the 59 off-scale values. |
| F-36 | Copy consistency | `Session.kt:70`, `ProgressScreen.kt:254`, `HelpScreen.kt:61` | Lowest score is "Needs Work", "Try Again" and "Keep Trying" in three places. "Start" / "Open Details" / "Start Session"; "Finish" means stop in Session and go Home in Summary; "Score" means reps / target. | See file:line. | One vocabulary in the copy pass. |
| F-37 | Exercises, inputs | `patient/ExercisesScreen.kt:87`, `auth/LoginScreen.kt:101-144` | Exercises uses a Material TopAppBar while others use gradient headers. Text fields use Material outlined defaults while the spec uses filled 48px fields. No IME actions. | 1 screen; 4 forms. | Shared field and header. |
| F-38 | Onboarding | `screens/AppNavigation.kt:47,81` | Fully built but never navigated to; off-token gradients, jargon, 38/32 title line height. | Unreachable. | **Left untouched for now (decision).** |
| F-39 | Therapist screens | `therapist/*` | Out of the patient scope; 8 stray hex values, four 10sp labels, small sizes. | | Revisit after the shared components land. |

### P3: polish

| ID | Screen | File:line | Issue | Evidence | Proposed fix |
|---|---|---|---|---|---|
| F-40 | Home | `patient/PatientHomeScreen.kt:209` | "Good morning," shown at all hours. | Static string. | Time-aware or neutral greeting (FIL too). |
| F-41 | Splash, loading | `screens/AppNavigation.kt:76`, `res/values/colors.xml`, `res/values/themes.xml` | Splash is a bare spinner with no brand or label; template purple/teal colours remain; spinners elsewhere have no text. | | Branded splash and "Loading..." text. |
| F-42 | Empty states | `patient/ExercisesScreen.kt:155`, `patient/NotificationsScreen.kt:126`, `patient/ProgressScreen.kt:295` | No "why" and no next step. | | Friendly copy plus a CTA. |
| F-43 | Home, Exercises, Progress | | Pull-to-refresh is the only manual refresh (auto-refresh on resume mitigates). | | A visible Retry in error cards. |
| F-44 | Tooling | `app/build.gradle.kts` | Zero `@Preview`, no screenshot-test library. | 0 previews. | **B0:** `@Preview` fixtures at three font scales added (debug source set). Paparazzi incompatible, see section 5. |

## 5. B0 tooling findings

**Baseline (before any UI change), on `V1` at `57b916e`:** `testDebugUnitTest` 124 tests, 0 failures, 0 skipped (forced rerun, no cache) · `assembleDebug` OK · `assembleRelease` OK (R8 on).

**Preview infrastructure added** (debug source set only, nothing ships in release): `app/src/debug/java/com/tech/stream/ui/preview/`
- `FontScalePreviews.kt`: multi-preview annotation (1.0x, 1.3x, 2.0x, 360dp wide).
- `BaselineSamples.kt`: 14 fixture groups rendering the existing stateless composables with the app theme (emergency notice, Home header/stats/empty/error, bottom nav, session-history score chips, legend, Help quick cards and FAQ row, Caregiver checklist rows, Settings toggle rows, chat bubbles, notification cards). The fixture data is preview-only and unreachable from shipped screens.
- `BaselinePreviews.kt`: one `@FontScalePreviews` per group, which gives 42 previews in Android Studio.

**Paparazzi: not usable here without changing AGP, Gradle or Kotlin.** The project's real versions are AGP 8.7.3, Kotlin 2.1.0, Gradle 9.3.1. Wiring the plugin from the root `build.gradle.kts` and running `recordPaparazziDebug` gave:

| Paparazzi | Result |
|---|---|
| 1.3.5 | Renders, but `testDebugUnitTest` fails in its report step: `TestResultsProvider.hasOutput(long, Destination)` no longer exists in Gradle 9 internals. |
| 2.0.0-alpha01 | Same Gradle 9 failure after rendering and recording PNGs. Any `testDebugUnitTest` run would also go red, so it cannot be left applied. |
| 2.0.0-alpha02 | Fails at AGP/sdklib: `AndroidVersion.compareTo(int, String)` missing (needs about AGP 8.10). |
| 2.0.0-alpha04, alpha05 | Break application of the Android Gradle plugin itself: `GradleVersion.parse` missing (needs AGP 8.13+/9). |

Paparazzi was removed again (all wiring, tests and recorded images).

**Roborazzi: works, with no AGP/Gradle/Kotlin/compileSdk change.** Roborazzi 1.60.0 + Robolectric 4.14.1 + Compose UI test (`ui-test-junit4`), plus `testOptions.unitTests.isIncludeAndroidResources = true`.
- Roborazzi 1.76.0 (latest) did **not** compile: its metadata needs a newer Kotlin than 2.1.0. 1.60.0 is compatible.
- Test: `app/src/testDebug/java/com/tech/stream/ui/preview/BaselineRoborazziTest.kt`, parameterized over the 14 `BaselineSamples` x 3 font scales (1.0 / 1.3 / 2.0) = 42 renders. Font scale is injected via `LocalDensity`, so it does not depend on Robolectric config. Render width is 360dp at xxhdpi; height wraps the content.
- `./gradlew recordRoborazziDebug` writes PNGs to `app/src/test/snapshots/roborazzi/` (42 files, about 2.9 MB, committed as the visual baseline). `./gradlew verifyRoborazziDebug` fails if a screen no longer matches them. A plain `testDebugUnitTest` does not write or compare images: it still passes, now 166 tests (124 existing + 42 render tests).
- Each UI batch re-records the PNGs, so the PNG diff is the visual before/after.
- Caveats: Robolectric downloads the Android 34 jars (about 335 MB) into `~/.m2` on first run; the PNGs were recorded on Windows and native rendering may differ slightly on other OSes, so re-record there before relying on `verify` in CI.
- It renders **composables in isolation** (the fixtures). Full screens that need a ViewModel or the camera (Session, Home with live data) are not covered; those still need a device.

**What the baseline renders already show** (`app/src/test/snapshots/roborazzi/`):

| Render | Observation |
|---|---|
| `home_header@2.0x` | "3 day streak" chip breaks mid-word ("strea / k") and its flame icon floats; "Today's Progress" collides with "1/3 exercises", which wraps. |
| `home_stats_row@2.0x` | Labels break mid-word: "Adhere / nce", "Sessio / ns". |
| `bottom_nav@2.0x` | "Exerci / ses" and "Progre / ss" break mid-word and the Exercises icon overlaps its label; the bar has a bluish tint from Material tonal elevation. |
| `session_history_score_chips@2.0x` | Wraps without clipping, but the chip text colours are visibly low contrast. |
| `settings_toggle_rows@2.0x` | Wraps fine; the off-switch shows Material's default grey-purple outline (unmapped colour role, F-32). |
| `help_quick_cards@2.0x` | Fits, but the two cards have unequal heights and the disabled card is very faint. |
| `emergency_notice@1.0x` | Legible, but dense: two long paragraphs and no call-to-action. |

These confirm F-27 (font scale) and F-32 from the renders themselves, no longer only from the code.

**Still needs a device** (no emulator image here): the live camera/pose Session screen, keyboard/IME behaviour in Messages, status-bar and gesture-bar insets, and TalkBack.

## 6. Batch plan (revised with approvals)

Each batch ends with `assembleDebug`, unit tests (incl. the render tests), re-recorded PNGs at fontScale 1.0/1.3/2.0 with a list of what to look at, one path-limited commit, then a stop for approval.

| Batch | Scope | Findings |
|---|---|---|
| **B0** | Baseline, `@Preview` fixtures, this audit | F-44 |
| **B1** | Emergency and help (P0): notice component (`#0A79AD`, headline, tap-to-dial 911 via `ACTION_DIAL`, **PENDING CLINICIAN REVIEW** TODO), Help reordered, Caregiver and Messages banners, Session strip, minimal Home Help/Messages entry. First `strings.xml` + `values-fil` entries. | F-01, 02, 03, 26 |
| **B2** | Dead ends: Session, Detail, camera-denied (with "Open Settings"). | F-04 |
| **B3** | Colour tokens: `PrimaryBlueSolid`, `TextSecondary`, success fill, status pairs, full Material colour mapping, replaces B1's direct `#0A79AD`. New JVM test asserts every text/background pair is at least 4.5:1. | F-05, 06, 07, 32 |
| **B4** | Type scale (16sp floor, 1.5 line height, no 10sp, missing styles) + DM Sans in `res/font`. | F-13, 14, 31 |
| **B5** | Shared components + `Spacing`/`Shapes` tokens (spec scale, remove 59 off-scale values). | F-08, 12, 28, 30, 33, 35 |
| **B6** | Session screen: overlay contrast, form-status pill, large live-region rep counter, jargon, Back/Finish confirm dialogs. Also (added after B3a): a scroll hint (fade edge) on the camera banner when its text overflows; the exercise-info card covering the camera at 2.0x; and the pose overlay mapping (approved as a display-only fix; see the B3 follow-up note below). | F-09, 10, 16, 24 |
| **B7** | Home, Exercises, Detail, Summary: components, primary-action order, copy, strings + FIL, Home Sign Out confirm. | F-16, 17, 20, 23, 25 |
| **B8** | Progress, Notifications, Messages, Conversation (insets, bubbles, chart description). | F-17, 19, 20 |
| **B9** | Profile, Settings (hide the 4 toggles), Help, Caregiver (fallback data, dead rows, toggle rows). | F-18, 21, 22, 29, 30 |
| **B10** | Auth styling, splash. Onboarding untouched. | F-11, 34, 37, 41 |
| **B11** | P3 polish. | F-40, 42, 43 |

Standing rules: style only (no ViewModel, Supabase, state or navigation changes beyond the approved items above); no therapist phone number anywhere; every new string in `strings.xml` plus a Filipino translation, listed in the batch report for review.

## 7. Follow-ups (no code change now)

- **Product (not for this audit): an in-app language setting (EN/FIL), independent of the phone's language.** Today the app follows the phone's language (and the emergency card shows both). A patient who uses an English phone but reads Filipino best, or the reverse, cannot choose. Needs a setting, persistence and a decision about where it lives (profile vs device).
- **Build tooling:** `libs.versions.toml` declares AGP 9.1.0 / Kotlin 2.1.10, but the build resolves AGP 8.7.3 / Kotlin 2.1.0 / Gradle 9.3.1. Reconcile in a dedicated build-tooling batch. (This mismatch is also what blocks Paparazzi, see section 5.)
- **App size (not for now):** the release APK is **58.8 MiB** (debug 80.7 MiB), almost all of it MediaPipe: native libraries for three ABIs (x86 21 MB, arm64 14 MB, armeabi-v7a 8 MB) and the two model files (`hand_landmarker.task` 7.8 MB, `pose_landmarker_lite.task` 5.8 MB). Investigate publishing an App Bundle (so each phone gets one ABI) or ABI splits, and whether the model files can be smaller or downloaded after install. Check the effect on cold start and on the first session.
- **Angle calculation (separate workstream after this audit):** see `docs/angle-aspect-investigation.md`, section 7 (preconditions, cross-repo plan with the stream-frontend migration, therapist communication).

- **Angle aspect fix: defer until after the defense; present it as a known, quantified limitation.** The error (typical 5-6 degrees, at most 11-15 degrees at 3:4, see `docs/angle-aspect-investigation.md`) comes from computing joint angles in normalised coordinates of a non-square frame. B6 fixes only where the overlay is *drawn*; the numbers the app stores and scores are unchanged (guarded byte for byte by `MlOutputsGoldenTest`).
- **Pre-defense (small; do after the stats batch unless the device completion test says otherwise): `completeSession` must treat "0 rows updated" as a failure.** Today `UPDATE sessions ...` returns success when row-level security (or a wrong id) filters the row out, and the app then inserts the log and opens the summary as if the session were saved. Ask for the updated row back (`.select()` on the update) and, if it is empty, fail with the normal error banner. Needs a test (a fake repository returning no row). Logic change in `SessionRepository`, so it needs its own approval.
- **Post-defense: make completion one transaction.** An RPC that does the status update and the `session_logs` insert together (so a failure cannot leave a `completed` session without a log), and **disable Finish while a save is in flight** (`isPersisting` already disables it; check the retry path) so a retry cannot insert a second `session_logs` row.
- **Fixed US-English voice (found in B6; post-defense).** `FeedbackEngine` speaks the counter's English sentence with `Locale.US` text to speech, whatever the phone's language, so a Filipino-language patient hears English cues while reading Filipino ones. Audio, not layout, so outside this audit. Later: translate the spoken cues (the `coach_*` strings already exist) and pick the voice from the phone's language (check that Filipino voices are installed on the target phones first).

## 8. Batch log

### B1: emergency and help (F-01, F-02, F-03, F-26)
- `EmergencyNoticeCard` redesigned: bilingual (EN and FIL always shown together, whatever the phone language) headline "Emergency? Call 911", a **Call 911** button that opens the dialer with `tel:911` via `ACTION_DIAL` (never `ACTION_CALL`; the app requests no `CALL_PHONE`), then the existing EN/FIL paragraphs at 16/24. A `compact` variant (short sentence + button) is used where space is tight. The button uses `#0A79AD` directly; `TODO(B3)` swaps in the token.
- Placed on: Help (now the first thing under the header), Caregiver Mode (above the checklist), Messages (above the thread), the exercise-session control panel (top of the panel, away from Pause/Finish), and the existing "therapist unreachable" states.
- Home: two minimal entry cards, "Message your therapist" and "Help & emergency" (new `onHelpScreen` / `onMessagesScreen` callbacks, wired in `AppNavigation`). The Caregiver card now shares the same layout, with a darker subtitle colour.
- Strings: first entries in `values/strings.xml` and `values-fil/strings.xml`. **Every `emergency_*` string is marked `TODO(PENDING CLINICIAN REVIEW)`** in both languages and in the code.
- Guards added: `EmergencyDialGuardTest` (no `ACTION_CALL` / `CALL_PHONE` anywhere in `src/main`; the card must use `ACTION_DIAL`), `StringsParityTest` (every translatable English string needs a Filipino one, same placeholders), `EmergencyNoticeCardTest` (both languages shown even on a Filipino phone, compact variant, tapping Call 911 starts `ACTION_DIAL tel:911`).
- Still needs a device: the session screen panel height with the notice at large font sizes, the real dialer hand-off, TalkBack, and the Home entries on a real data load.

### B2: dead ends (F-04)
- New `DeadEndScreen` component (`ui/components/DeadEndScreen.kt`): title, optional message, optional primary action, and **always a visible "Go back" button** (it becomes the filled main button when there is no other action). Scrolls, so large fonts never push a button off-screen. Uses `PrimaryBlueSolid` (`#0A79AD`), introduced early in `Color.kt`; B3 finishes the token set.
- Used for: Session "no active session" (was text only), Exercise Detail "loading" (was a bare spinner) and "unavailable" (was text only; now has **Try again**, which calls the existing `loadPatientData(forceRefresh = true)`), and the camera-permission screens.
- Camera permission: a presentation-only `askedOnce` flag (set by the permission result callback) tells a first visit from a refusal the phone will no longer ask about. That second state ("The camera is turned off for STREAM") shows four plain steps and an **Open settings** button (`ACTION_APPLICATION_DETAILS_SETTINGS` for this app; Toast with manual steps if it cannot open).
- `SessionControlPanel` extracted from the Session screen so it can be rendered and measured (composable extraction only; layout unchanged).
- Tests: `DeadEndScreensTest` (7: every state has a working Go back; Try again, Allow camera and Open settings fire; Filipino strings on a Filipino phone; the settings intent). Wiring in the Session and Detail screens needs a ViewModel and a camera, so it is **not** unit-tested; it needs a device.

**Camera area left by the Session control panel, 360 x 800 dp viewport** (`SessionPanelHeadroomTest`; excludes status bar and the system navigation bar, which add roughly 16-48 dp to the panel on a real phone):

| Panel state | Font 1.0x | Font 1.3x | Font 2.0x |
|---|---|---|---|
| Normal (emergency strip, "4 / 10 reps", Pause + Finish) | **483 dp** (60%), panel 317 | **398 dp** (50%), panel 402 | **231 dp** (29%), panel 569 |
| Worst case (saving + error banner showing) | **346 dp** (43%), panel 454 | not measured | **0 dp**, the panel wants 804.7 dp, taller than the viewport, so the buttons would be clipped |

No layout change was made; the decision is for B6. Render: `session_panel_in_360x800_viewport@*.png`.

### B2 follow-up: camera privacy claim verified (2026-10-12)
The camera screen says "Your video is not saved or shared." Checked against the code:
- **CameraX binds only `Preview` and `ImageAnalysis`** (`ExerciseSessionScreen.kt`). There is no `ImageCapture`, `VideoCapture` or `MediaRecorder` anywhere.
- **Frames stay in memory.** `LiveStreamFrameProcessor.kt` and `PoseDetectorHelper.kt` convert each frame to a `Bitmap` and hand it to MediaPipe in `LIVE_STREAM` mode; nothing keeps it. A search of `src/main` and `src/debug` finds no file write, `FileOutputStream`, `Bitmap.compress`, `MediaStore`, `cacheDir` or `filesDir` use. The manifest declares only `INTERNET` and `CAMERA` (no storage permission).
- **No frame can be uploaded.** The Supabase dependencies are Auth, Postgrest and Realtime; there is no Storage client. Every write is a structured row.
- **What is stored** (`SessionRepository.kt`, `ExerciseSessionViewModel.completeSession`): in `sessions` the patient id, plan and exercise ids, status, `started_at`, `completed_at` and `duration_seconds`; in `session_logs` `reps_completed`, `accuracy_score` (average), `range_of_motion` (largest angle), and `notes`, which is the last coaching sentence shown on screen (for example "Position yourself in frame"). Pose landmark coordinates are **not** stored.
- **Debug builds only:** `StreamCal` writes timing and landmark-derived numbers to logcat. The release twin is an empty stub, so release builds log nothing.
- **Conclusion:** the claim is true as written, so the sentence is unchanged. It does not say that results (reps, accuracy, range of motion, the note) are saved and visible to the therapist; adding that is a wording decision for the owner.

### B3a: exercise-session layout (before the colour tokens)
Rules requested: Pause and Finish pinned and always fully visible; status, saving and error banners moved off the panel onto the camera as an overlay with at least a 75% scrim; at font scale 1.3 and up the emergency strip collapses (never hidden); the camera keeps at least 40% of the screen and anything else above the buttons scrolls. Layout only: no ViewModel, state or logic change.

What changed (`ExerciseSessionScreen.kt`, `EmergencyNoticeCard.kt`):
- New `SessionScreenLayout`: the panel is capped at **60%** of the screen height (`SESSION_PANEL_MAX_FRACTION`), so the camera always has at least 40%. The panel is a scrolling middle (emergency strip, rep counter) plus a pinned button row.
- Pause and Finish: `heightIn(min = 52.dp)` instead of a fixed height. At font scale 1.3 and up they stack full width (Pause above Finish); this fixed a bug found in the renders, where "Saving..." was split into "Savin / g..." and the second line cut off.
- Banners ("Preparing / Saving session..." and the error): moved from the panel to the camera area, below the Back button and timer, in a box with an **80% black scrim**, white text, a warning icon on errors (not colour alone) and a polite live region for screen readers. The box is capped to the room left in the camera area and scrolls if the text needs more.
- Emergency strip: new `collapseAtLargeFonts`. At font scale 1.3 and up it shows **one sentence** (in the phone's language, Filipino on a Filipino phone, otherwise English) plus the Call 911 button, whose label stays bilingual. At 1.0 it shows both languages as before. I read "one line" as one sentence; it can wrap to two or three visual lines at 2.0.

Measured on a 360 x 800 dp viewport (`SessionPanelHeadroomTest`, 12 cases; status bar and system navigation bar not counted): **all 12 pass**, meaning Pause and Finish fully visible, labels on one line, camera at least 40%, banners on the camera, and the Call 911 button visible.

| State | Font 1.0x | Font 1.3x | Font 2.0x |
|---|---|---|---|
| Normal | camera **483 dp** (60%) | **422 dp** (53%) | **320 dp** (40%) |
| Not tracked (longest panel text) | **431 dp** (54%) | **348 dp** (43%) | **320 dp** (40%) |
| Saving + error | **483 dp** (60%) | **422 dp** (53%) | **320 dp** (40%) |
| Worst case (not tracked + both banners + longest real message) | **431 dp** (54%) | **348 dp** (43%) | **320 dp** (40%), banners need a scroll |

Before B3a the same states gave 483 / 398 / 231 dp (normal) and 346 / n.a. / **0 dp** (worst case; the panel was 804.7 dp tall and the buttons were clipped).

Known limits, not fixed here:
- At font 2.0 the panel always sits at its 60% cap, so the camera is exactly 40%; the rep counter or the not-tracked text may need a scroll to read.
- At font 2.0, with both banners and the longest real error message ("Tracking couldn't start. Close other camera apps and try again."), the error box is taller than the 240 dp left under the Back button and timer, so it scrolls and its last line starts cut off, with no scroll hint. In practice a save error and the "Saving..." banner do not show together (the ViewModel clears saving when it sets an error).
- The existing exercise-info card inside the camera area is unchanged; at font 2.0 it can cover most of the 320 dp. Left for B6.
- Disabled Pause/Finish (while saving) use Material's disabled colours and are nearly invisible on the dark panel (F-29, later batch).
- The collapse threshold (1.3) and the 60% cap are constants (`LARGE_FONT_SCALE`, `SESSION_PANEL_MAX_FRACTION`) in case you want different values.

### B3a follow-up (2026-10-13)
- **`camera_ask_message`** now also says what is stored: "...Your video is not saved or shared. Your exercise results, like reps and how well you moved, are saved for your therapist." (EN + FIL; the FIL is a draft for review.)
- **Tried and rejected: a bilingual strip at font 1.3 and up.** Replaced the one-sentence collapsed strip with both languages ("Stop if you feel pain or dizziness." / "Huminto kung masakit o nahihilo.") plus the Call 911 button. The existing pass conditions still held, but a stricter check I added (the Call 911 button must be *fully* on screen) failed at font 2.0 in all four states: the button was clipped by 8 dp at the bottom of the scroll area, and the rep counter ("4 / 10 reps") was pushed below the fold. Numbers with the bilingual strip (camera dp): normal 483 / 364 / 320, not tracked 431 / 320 / 320, worst case 431 / 320 / 320 at 1.0 / 1.3 / 2.0. Kept the one-sentence version, which passes the stricter check in all 12 cases and keeps the rep counter visible at every size. Options if you still want both languages: bilingual only from 1.3 up to (not including) 2.0, or move the rep counter above the strip. The short FIL wording ("Huminto kung masakit o nahihilo.") was removed again, so it is not in the app.
- **New B6 items:** (1) scroll hint on the camera banner when it overflows; (2) the exercise-info card can cover the camera area at 2.0x; (3) **pose overlay mapping**: `PoseOverlayCanvas` maps each normalized landmark to the full canvas (`x * width`, `y * height`) while the preview uses `FILL_CENTER`, which crops to fill. The two only agree when the camera area has the camera's own 3:4 shape. On a 360 dp wide screen the camera frame is 360 x 480 dp: at 1.0x the camera area is 483 dp tall (no visible error); at 2.0x it is 320 dp, so 160 dp is cropped and a joint near the top or bottom edge can be drawn up to about 48 dp from where it really is. Fix: map landmarks with the same scale and offset the preview uses. This was visible only by reading the code; SES-2d in the device checklist checks it on a phone.

### B3: colour tokens (F-05, F-06, F-07, F-32, part of F-29)
The raw brand colours fail contrast with white (`#0EA5E9` 2.77:1, `#10B981` 2.54:1, `#14B8A6` 2.49:1) and as text on white (`#94A3B8` 2.56:1). B3 adds **role tokens** in `ui/theme/Color.kt` and moves the patient-facing screens onto them. The brand colours stay for decoration (icons inside tinted circles).

| Role | Token | Colour | Contrast |
|---|---|---|---|
| Body text | `TextPrimary` (Slate900) | `#0F172A` | 17.85:1 on white |
| Secondary text (replaces Slate400 / Slate300 text) | `TextSecondary` (Slate600) | `#475569` | 7.58:1 on white, 7.24:1 on Slate50 |
| Fill under white text | `PrimaryBlueSolid` | `#0A79AD` (the web portal's `--color-primary-solid`) | 4.83:1 |
| Blue text, links, selected nav | `PrimaryBlueText` | `#08628D` | 6.68:1 on white, 6.14:1 on Blue50 |
| Green / red / orange fills under white text | `SuccessGreenSolid`, `ErrorRedSolid`, `WarningOrangeSolid` | `#047857`, `#B91C1C`, `#B45309` | 5.48, 6.47, 5.02:1 |
| Status chip text | existing `*Text` tokens plus `InfoText` | | 4.86 to 7.57:1 |
| Disabled button on the dark panel | `PanelDisabledContainer` (Slate500) + white label | `#64748B` | fill 3.75:1 against the panel, label 4.76:1 |

What changed:
- **Material colour scheme**: every role is now mapped (about 30), so no Material baseline colour shows through. `primary` is the solid blue, which fixes default buttons, text buttons, focus rings and progress indicators in one place. `outline` is Slate500 (field and outlined-button borders, 4.76:1; was Material's `#79747E`). `surfaceTint` is white: with the default the bottom bar turned light blue, and my first try (`Color.Transparent`) turned it grey, because a transparent colour is black with zero alpha and Material blends it in.
- **Screens** (patient, session, auth and shared components; mechanical, in the scope of the source scan): 57 secondary-text colours, 18 button and bubble fills, 8 blue text colours, 8 navigation colours, 7 + 7 field border and focus colours, 5 spinners, chart bars and legend, score chips, and the Emergency card's `#0A79AD` literal now use the tokens.
- **Disabled Pause / Finish** (F-29, session panel only): while saving, Material's disabled colours were nearly invisible on the dark panel. They are now a flat blue-grey fill with a white label (3.75:1 against the panel, label 4.76:1), clearly unlike the enabled blue and green. Enabled Pause and Finish use the Solid fills (3.70 and 3.26:1 against the panel, up from white-on-2.77 and 2.54).
- **Tests**: `ColorContrastTest` asserts all **36** pairs in the catalog (`ColorPairs.kt`: text 4.5:1, shapes and borders 3:1, including worst-case scrims over the camera) and **20** Material role pairs (17 text, 3 shape), and checks the helper against known values. `NoLowContrastColorsInSourceTest` fails the build if a patient-facing screen uses Slate300/Slate400 for text, borders or nav, or a brand colour as a button fill, text colour or score branch. The tightest margins are the panel pairs (3.26, 3.70, 3.75 against a 3.0 minimum).
- **Render**: `color_pairs@1.0x.png` shows every approved pairing as the app draws it.

Left for later batches:
- **Gradient headers with white text** (2.07 to 2.76:1, F-08): replaced by the shared `ScreenHeader` in B5.
- The therapist screens and Onboarding are not in the scan scope (Onboarding is untouched by decision).
- Decorative icon tints keep the brand colours (they sit beside text in a tinted circle). Chip and card borders (Slate200) are decorative and unchanged.
- Camera overlay text opacity (55 to 85% white on the 55% scrim) is B6.
- The Caregiver, Register and Role-selector disabled buttons keep their light-grey disabled fill but their labels are now `TextSecondary` on Slate200 (6.0:1); a shared disabled style comes with `StreamButton` in B5.

### B3 follow-up (2026-10-13)
- **Session emergency strip** is now bilingual from font scale 1.3 up to (not including) 2.0, and one sentence (the phone's language) from 2.0, as before. It uses the already-approved Filipino sentence, so there is no new clinical wording. The stricter check (Call 911 fully on screen) passes in all 12 cases. Camera area, normal state: 483 / **334** / 320 dp at 1.0 / 1.3 / 2.0 (60 / 42 / 40%); not tracked and worst case: 431 / 320 / 320 dp. The rep counter is visible without scrolling in all 12 cases.
- **`camera_ask_message` (FIL), two endings for the reviewer** (also noted as a `TODO(REVIEWER)` in `values-fil/strings.xml`). Both are drafts:
  - **A (in the app now):** "...Ang mga resulta ng iyong exercise, tulad ng reps at kung gaano kahusay ang iyong galaw, ay sine-save para sa iyong therapist."
  - **B (alternative):** "...Ang mga resulta ng iyong exercise, tulad ng reps at kung gaano kahusay ang iyong galaw, ay sine-save at makikita ng iyong therapist." B says outright that the therapist can see the results.
- **Pose overlay: check before any change (read-only, 2026-10-13).** Confirmed that **no accuracy, range-of-motion or angle calculation uses canvas or screen coordinates**:
  - `JointAngleCalculator.calculateAngle` takes `NormalizedLandmark` and uses only `x()` and `y()` (0 to 1, relative to the analysed camera frame).
  - `RepCounter` measures distances and thresholds in the same normalized space.
  - `AccuracyScorer` takes degrees of excursion, not positions.
  - `ExerciseSessionViewModel.processLandmarks` passes `List<NormalizedLandmark>` straight to those.
  - `imageWidth` and `imageHeight` reach only `PoseOverlayCanvas`, which draws. A search of `ml/` and the ViewModel for canvas, screen, density, dp, px and size terms finds nothing.
  - **Separate observation, not a screen-coordinate issue and not changed:** angles are computed on the normalized x and y without correcting for the frame's aspect ratio (3:4), so they are slightly off from true angles. The error is the same on every screen, font size and camera-area size, because it depends only on the camera frame. Worth a look when rep thresholds are next tuned.
- **Pose overlay mapping (scheduled for B6, display-only):** draw landmarks with the same `FILL_CENTER` scale and crop offset the preview uses, including the front-camera mirror, and unit-test the transform for 3:4, taller and wider camera areas. **This affects non-3:4 camera areas at any font scale**, not only at large fonts: the camera area is 3:4 only on some screens at font 1.0 (a 360 x 800 dp phone gives 360 x 483 dp, almost 3:4; taller phones, split screen and tablets do not), and large fonts make it wider and shorter.

### B4: type scale and DM Sans (F-13, F-14, F-31, F-32 typography)
- **DM Sans bundled**, no runtime provider: `app/src/main/res/font/dm_sans.ttf` (the official variable font, weight 100-1000 and optical size 9-40, unmodified, 240 KB) and its licence `app/src/main/assets/licenses/DMSans-OFL.txt` (ships inside the app). Source, upstream commit, version and SHA-256 are in `docs/third-party.md`. Each text style asks for the optical size it is set in (the file's default is the loose 9pt cut). Every special character the screens show (x, em dash, bullet, ellipsis, arrow) is in the font.
- **Type scale** (`ui/theme/Typography.kt`), all 15 Material slots defined by us:

| Style | Size / line height | Use |
|---|---|---|
| displayLarge / Medium / Small | 48/58, 40/48, 32/40 | brand, large numbers |
| headlineLarge / Medium / Small | 36/47, 30/42, 24/34 | headings (locked spec ratios) |
| titleLarge / Medium / Small | 22/31, 20/30, 18/27 | titles |
| bodyLarge / Medium / Small | 18/27, 16/24, 16/24 | reading text (bodySmall was 14sp) |
| labelLarge / Medium | 16/24, 16/24 | buttons, chips, nav labels (labelMedium was a 12sp Material default) |
| labelSmall (caption) | 12/18 | timestamps and chart axes only |

- **Rules, enforced**: reading text is never below 16sp; body, label and the smaller title styles have a 1.5 line height; the 12sp caption is the only style below 16sp. `TypographyTest` asserts the scale, the font family on every slot, and that the font file and licence are present. `NoSmallTextInSourceTest` fails the build if a patient-facing screen sets its own `fontSize` or `lineHeight`, or uses `labelSmall` without a `// caption` comment.
- **Call sites**: 31 `labelSmall` uses became `labelMedium` (16sp), because they were essential text (stat labels, chips, navigation labels, exercise summaries, subtitles). Kept as 12sp captions, each marked: message and notification timestamps, the login footer, the three chart labels, the "Coming soon" tag. The seven 10sp labels (three patient, four therapist), four `lineHeight = Unspecified` overrides and three literal line heights are gone. Settings toggle subtitles and the field helper text use `bodySmall`.
- **One layout tweak, to avoid a regression at the default font size**: the three identical 3-up stat cards (Home, Progress, Profile) had 12dp side padding, which left "Adherence" too wide at 16sp (it broke as "Adherenc / e" at 1.0x). They now have 4dp side padding.
- **Bug found by the new test and fixed before it shipped**: building the font with the weight axis set twice throws at start-up ("'wght' must be unique"). `TypographyTest` instantiates the scale, so it would have failed the build, not the first launch.

**Pass conditions** (carried over from B3a, 12 cases, all pass; camera area on the 360 x 800 dp viewport):

| State | 1.0x before to after | 1.3x before to after | 2.0x before to after |
|---|---|---|---|
| Normal | 483 to **446** dp (56%) | 334 to **320** dp (40%) | 320 to **345** dp (43%) |
| Not tracked | 431 to **385** dp (48%) | 320 to **320** dp (40%) | 320 to **320** dp (40%) |
| Saving + error | 483 to **446** dp (56%) | 334 to **320** dp (40%) | 320 to **345** dp (43%) |
| Worst case | 431 to **385** dp (48%) | 320 to **320** dp (40%) | 320 to **320** dp (40%) |

Pause and Finish fully visible, Call 911 fully visible, camera at least 40%, rep counter visible without scrolling: all hold. At 1.3x the panel now sits exactly at its 60% cap in every state (the camera is exactly 40%); that is the margin.

**Wrapping sweep** (`MidWordBreakSweepTest`, new): renders every sample at 1.0, 1.3 and 2.0 and finds words broken in the middle. Known breaks are kept in `app/src/testDebug/midword-breaks-baseline.txt`; a new break fails the build and a fixed one makes its line stale, so the list only shrinks. Before B4: 7 breaks (all at 2.0x). After B4: **20 breaks: 0 at 1.0x, 3 at 1.3x, 17 at 2.0x.** Caused by the 16sp floor in fixed-width layouts, fixed in B5 (shared components) and B8:

| Where | Breaks (font scale) |
|---|---|
| Bottom navigation | "Exercis / es", "Progres / s" (1.3x, 2.0x); "Home", "Profile", "Exercises", "Progress" (2.0x) |
| Home stat cards | "Adherenc / e" (1.3x), "Adher / ence", "Sessio / ns" (2.0x) |
| Home header | "da / y", "str / eak", "exerci / ses" (2.0x) |
| Progress legend | "Try Again" in single letters (2.0x) |
| Notifications | "exerc / ises", "update / d" (2.0x) |
| Score chips row | "relea / se" (2.0x) |
| Message timestamp | the raw date text "2026-10-10T08:17:05..." (2.0x; formatted in B8) |
| Camera "blocked" steps | "(someti / mes" (2.0x, unchanged from before) |

Unchanged elsewhere: the dead-end screens, the session panel, and every other sample have no mid-word breaks at any size.

### B5: shared components, spacing and shape tokens (F-08, F-12, F-28, F-33, F-35; part of F-07)
**Tokens.** `ui/theme/Spacing.kt`: `Spacing` (4 / 8 / 12 / 16 / 20 / 24 dp) and `StreamShapes` (4, 8, 12, 16, 20 and pill), wired into the Material theme (`shapes = ...`) so Card, Dialog and field defaults follow them. The **59 off-scale dp values are gone** (icon sizes 14/18/22/10 to 16/20/24/12; gaps 6/10/14 to 8/12/16; chip padding 3/5/6/10/14 to the grid; radii 14 and 24 to 16 and 20). About 90 corner radii written as `RoundedCornerShape(N.dp)` now use the tokens. `NoOffGridDpInSourceTest` fails the build on any dp literal that is not a multiple of 4 (1dp and 2dp hairlines excepted; Onboarding excluded as agreed).

**Components** (`ui/components/`, colour roles and type scale only; `ComponentsContractTest` fails on any colour literal, `fontSize`, `.sp`, or raw brand colour in them):

| Component | Replaces | Notes |
|---|---|---|
| `HeaderSurface`, `ScreenHeader`, `HeaderBackButton` | 10 hand-built gradient headers (Home, Help, Caregiver, Messages, Notifications, Profile, Progress, Settings, Detail, Summary) | One flat colour, opaque white text (white on `#0A79AD` 4.83:1; the old 80% white subtitles were about 2.1:1). Title is a heading for screen readers. Stacks back button / action / title at 1.15x text and above, and whenever there is an action. New token `OnHeaderScrim` for chips on the header (white on it 6.5:1; the old lightened chip gave 3.4:1). Not changed here: status-bar insets (B8), auth and therapist headers. |
| `StatCardRow`, `StatItem` | 5 copies (Home, Progress, Profile, Detail, Summary) | Side by side while the longest word of every label and value fits (it measures, so it works for any language); otherwise full-width cards with the label over the value. Each card is one item for TalkBack ("Adherence: 80%"). |
| `ScoreLegend`, `LegendItem` | the inline legend row | Wraps whole entries (dot and words) onto new lines. |
| `StreamBottomBar` | `NavigationBar` | Same look. Items share the width by what their labels need; selectable `Role.Tab` cells at least 48dp. See "Bottom bar decision" below. |
| `StreamButton` (Primary / Secondary / Tertiary / Destructive) | 7 Material buttons in patient screens, the dead-end screens | At least 56dp tall (was 40dp), label wraps on words and the button grows, disabled state is grey with a readable label (new tokens `DisabledContainer`, `DisabledContent`, in `ColorPairs`). |
| `StatusChip`, `ChipColors`, `scoreChipColors` | 4 hand-built chips and 2 score-colour mappers (Home and Progress) | One mapping from score band to chip colours; every pair is a 4.5:1 pair in `ColorPairs`. "Done" now has a check icon. |
| `InlineMessage` (Error / Warning / Info / Success) | `InlineMessageCard` and its 4 call sites | A polite live region, so TalkBack reads it when it appears. |

**Wrapping sweep** (`MidWordBreakSweepTest`): **20 known breaks before B5, 4 after.**

| Group | Before | After |
|---|---|---|
| Bottom navigation | 6 (2 at 1.3x, 4 at 2.0x) | **0** (one row up to about 1.4x, two rows beyond) |
| Home stat cards | 3 | **0** |
| Home header | 3 | **0** |
| Progress legend | 3 | **0** |
| Score chips row ("relea / se") | 1 | **0** (bonus: the chip now sits under the name at large text) |
| Notifications cards | 2 | 2 (B8) |
| Message timestamp | 1 | 1 (B8) |
| Camera "blocked" steps | 1 | 1 (unchanged) |
| **Total** | **20** | **4** |

Two new problems the new header samples found at once, both fixed in B5: "Notifications" was cut at 1.0x when "Mark all read" shared its row, and the Home name wrapped mid-word at 1.0x once the streak chip was widened. New samples added so they cannot come back: `screen_header_*`, `stat_cards_*`, `buttons_all_variants`, `status_chips`, `inline_message_kinds`.

**Bottom bar decision (decided: option A).** Up to about 1.4x text the four labels fit whole in one row. Beyond that they cannot at any 16sp-or-larger size (at 2.0x they need about 468dp of 360), so the bar becomes **two rows of two**, decided by measuring the labels against the phone width (like the stat cards), not by a font scale; if even half the width is too narrow for the longest label it becomes one item per row. Options considered, bar height at 2.0x: today 130dp with words cut; **A two rows 177dp (22% of an 800dp screen; the normal bar is 80dp)**; B cap the text at 1.3x 80dp (labels stop following the system size); C shorter words (Home, Plan, Stats, Me) 88dp (changes the vocabulary, needs FIL labels). Word-boundary wrapping cannot help single-word labels; hiding labels is ruled out. The mocks were deleted when A was applied. Result: **bottom nav breaks 3 to 0; the sweep baseline is now 4 entries** (Notifications 2, message timestamp 1, camera "blocked" 1).

**Not migrated yet, on purpose** (each needs a design decision that belongs to its screen batch): Summary's three buttons (two filled primaries compete; B7), Profile's Sign Out button and Caregiver's Start button (their own colours and disabled logic; B9), Messages and Conversation "Retry" / "Open Help" buttons (B8), `SectionLabel` and `ToggleRow` (the toggles are hidden in B9). Auth, Onboarding and the therapist screens are untouched except for the dp/radius cleanup.

**Also found, not changed:** the nav labels, "Today's Progress" and most Home/Progress strings are literals, not in `strings.xml`; translating the app's chrome is a separate task and Filipino labels will change the bar's widths. The score chip can say "Needs Work" while the legend says "Try Again" (copy fix, B8). The theme shapes now apply to Material defaults, so dialogs use 20dp corners instead of 28dp.

### B7: Home, Exercises, Detail, Summary (F-15 for these screens, F-16, F-17, F-20 in part, F-23, F-25, F-28 for Summary)
**Order and the main action (F-25).** Home is now: header, **next exercise with one large Start button**, Today's plan, the three stat cards, Messages and Help, Recent activity, Caregiver mode (before: stats, the plan with a Start on every line, then the "Continue" card). Detail's **Start session is pinned** to the bottom (above the navigation bar) while the cards scroll. Summary has **one main action**: "Next exercise" when there is one, otherwise "Back to home"; the others are outlined and plain ("Back to home", "Try again").

**Sign out asks first (F-23).** New shared `ConfirmDialog` (safe choice outlined, action solid red, both 56dp buttons). Home's sign-out icon opens it; Profile now uses the same dialog.

**Words (F-15, F-16, F-17).** Every user-facing literal in these four screens is in `strings.xml` with a Filipino line (79 strings and 3 plurals; list in the B7 report). `StringsParityTest` now also checks plurals. `B7SourceRulesTest` fails the build if one of these screens writes English in code, uses a developer word, or prints a video address. Rewrites: "ROM" is "How far to move" / "How far you moved"; "Accuracy" is "Movement score"; "Adherence" is "Plan followed"; the Summary stat "Score" (which was reps against the goal) is "Goal reached"; "Session Insights" is "How it went"; "Continue Session" is "Your next exercise"; "from the live patient record" and "real Supabase session data" are gone ("Your results are saved for your therapist."). Dates are formatted in the phone's language (Today / Yesterday / a medium date); the video address is replaced by "Demo video available"; "1 sets" style plurals are real plurals. The greeting follows the time of day (it always said "Good morning,").

**No invented content (the no-static-data rule).** Detail used to show made-up text when the data was missing ("Follow the guided motion...", "Move slowly and stop if you feel pain.", "No demo video provided", "No extra therapist instructions were provided", "Not specified"). Those cards are now **not shown** when there is nothing to show. The duplicate "Assignment Details" card (sets, reps and time again) is gone; difficulty is a chip under the stat cards.

**Shared pieces.** `ExerciseText.kt` replaces three copies of the load, duration and ROM text. `PatientHomeContent`, `ExerciseDetailContent` and `SessionSummaryContent` are the screens with the data passed in (no logic moved), so they can be rendered and tested.

**F-20 (Summary save error): not applicable, verified.** The summary opens only after the save succeeded (`ExerciseSessionScreen` navigates on `isCompleted`); a failed save keeps the patient on the session screen with the B3a error banner. The Notifications half of F-20 is B8.

**Large text.** Start and Done sit under the exercise text, and the score chip under the date, from 1.15x text; the Home header and stat cards use the B5 rules. Wrapping sweep: **no new breaks (baseline stays at 4 entries)**. B3a / B4 pass conditions: the session panel is not touched; the 12 headroom cases still pass.

**Not done here:** Exercises keeps its Material top bar (no `ScreenHeader`); status-bar insets (B8); the bottom bar labels are now in `strings.xml` (Filipino "Mga Exercise" is two words, so it wraps instead of cutting).

**B7 follow-up (approved with two changes).**
- **Safety line on Exercise Detail.** Always shown, above the pinned Start button: the `emergency_compact_pain` sentence ("Stop if you feel pain or dizziness." / "Huminto kung may nararamdamang pananakit o pagkahilo.") in the app's notice card (`EmergencyNoticeCard`, new `showCallButton = false`), not in a therapist-instructions card. Same rule as the session strip: both languages below 2.0x, one sentence from 2.0x. Wording keeps its `TODO(PENDING CLINICIAN REVIEW)` (it is the emergency_* strings). Measured: the page keeps at least 556 dp of an 800 dp screen at 1.0, 1.3 and 2.0; the button stays fully visible. `B7ScreensTest` checks the line on a full and a sparse exercise at all three sizes, above the button, no Call 911 button.
- **Why Exercises still uses the Material top bar.** It sits in a `Scaffold`, and the only functional thing the Material `CenterAlignedTopAppBar` does for it is apply the status-bar inset itself (the app is edge to edge). `ScreenHeader` does not apply insets yet (B8). Nothing else depends on it; the difference is visual (a white bar, not the blue band the other screens have). So there is no reason to keep it: it moves to `ScreenHeader` in B9, with an option to apply the status-bar padding there.
- **FIL reviewer note** added in `values-fil/strings.xml` next to the ROM strings: "Gaano kalayo ang igagalaw" (distance, current) or "Gaano kalawak ang galaw" (range).

### B9: Profile, Settings, Help, Caregiver (F-18, F-21, F-22, F-29, F-30; F-12 for these screens; Exercises header)
**Hidden until they work (F-18, F-22).** Settings no longer shows High Contrast, Large Text, Haptic Feedback or Voice Guidance (they saved a value nothing reads), "Platform: STREAM AI Telerehab" (marketing text) or "Data & Privacy: View Policy" (went nowhere). With them gone the "Exercise Preferences" and "Accessibility" sections are empty, so they are not shown either. **UI only:** the stored profile fields, the ViewModel setters and every read are untouched (`B9SourceRulesTest` asserts the setters still exist and that Settings neither shows nor calls them). Bringing one back is a single `ToggleRow`. Help no longer shows "Email Support" and "Tutorial Videos" ("Coming soon", 1.46:1 disabled cards).

**No made-up fallbacks (F-21).** Profile: no "patient@stream.app", no "Patient" name, no "Active" status; what is not known is not shown, and the three stats show a dash (before: 0). The Account card disappears if nothing is known. Settings switches show unavailable (not a guessed on/off) until the profile has loaded. The app version is `BuildConfig.VERSION_NAME` on Settings and Profile (before: "1.0.0" typed in, while the build says "1.0").

**Shared components (F-30, F-33).** New in `components/Rows.kt`: `SectionLabel`, `SectionCard`, `IconBadge`, `ToggleRow`, `CheckRow`, `InfoRow`, `NavRow` (all rows at least 56dp, one touch target, read as one item by TalkBack; switches and checkboxes are `toggleable` with `Role.Switch` / `Role.Checkbox`, so **the whole row is the control**). They replace `SettingsSection`, `ProfileSection`, `SettingsToggleRow`, `SettingsInfoRow`, `ProfileInfoRow`, `ProfileNavRow`, `SafetyCheckRow`, `QuickHelpCard` (8 hand-built copies). `ChipColors` gains `Neutral`, `Violet`, `Teal`; `StreamButton` gains `DestructiveQuiet` (red outline, red label; Profile's Sign out). `InfoRow` goes side by side only while label and value fit on one line each (measured), so an email address is never cut.

**Legible disabled states (F-29).** Caregiver's Start button is "Start supervised session" in a readable grey when off (before: its label changed to "Complete checklist to continue" at 2.08:1) and a line above it says what to do ("Tick every item above to continue.", a polite live region), turning to "Everything is checked. You can start." when ready. A disabled switch is a pale track with a grey thumb and edge, not a faded copy of the on switch.

**Help (F-12, F-16).** The questions are string resources (8 pairs, FIL drafts). Rewritten without "MediaPipe AI", "Supabase Auth", "ROM scores" and "database"; the privacy answer now says what the camera consent says (video not saved or shared; results saved for the therapist); the score answer now matches the real bands (Excellent / Good / Fair / **Needs Work**; it said "Keep Trying"). `B9SourceRulesTest` fails if the numbers or band names drift from `SessionHistoryItem.score`, or if the consent sentence differs between Help and the camera screen. Each question is a button that says Collapsed / Expanded. Order: emergency card, "Message your therapist", answers.

**Caregiver.** Words in `strings.xml`; the header stacks the icon above the title at large text ("Caregiver" does not fit a row beside the icon at 2.0x); progress bar and info card use token colours; Start is the standard blue primary (before: green).

**Exercises top bar (approved to migrate).** Now `ScreenHeader(applyStatusBarInsets = true)` (new option, off by default): it keeps the status-bar padding the Material bar supplied. Other screens' status-bar handling is still B8.

**Wrapping sweep:** no new breaks (baseline 4). B3a / B4 pass conditions: session panel untouched, the 12 headroom cases pass.

**B9 follow-up (approved with three checks).**

*1. Do the notification switches have a reader? Trace, 2026-10-14.* "Reader" means code that uses the value to decide whether to send or show something. Checked: the Android app (`app/src/main`), stream-frontend (`src`, `supabase/migrations`, no `supabase/functions` directory exists), and the database objects in the migrations.

| Field (table `patients`) | Written by | Read to decide anything |
|---|---|---|
| `reminders_enabled` | `PatientViewModel.setRemindersEnabled` (`PatientViewModel.kt:175`) via `updateSetting` (`:198`) and `PatientRepository.updatePatientSetting` (`PatientRepository.kt:212`); column added in `20260923_add_patient_settings_columns.sql:56` | **none**. Only copied into `PatientProfile.kt:25` / `PatientRepository.kt:330,360` and shown in the (now removed) switch. Portal: only the generated type `database.types.ts:252`. |
| `session_summaries_enabled` | `PatientViewModel.kt:178` (same path); migration `:57` | **none** (`PatientProfile.kt:26`; portal type `database.types.ts:253`) |
| `therapist_messages_enabled` | `PatientViewModel.kt:181`; migration `:58` | **none** (`PatientProfile.kt:27`; portal type `:257`) |
| `weekly_reports_enabled` | `PatientViewModel.kt:184`; migration `:59` | **none** (`PatientProfile.kt:28`; portal type `:262`) |
| `therapist_profiles.session_reminders_enabled` (portal, therapist side, for completeness) | `SettingsView.vue:374` | **none**: `SettingsView.vue:269` only fills the form back in; `authStore.ts:17` is a type |

Why there is nothing that could read them: the Android app has no sender (no WorkManager, AlarmManager, NotificationManager, Firebase Messaging or notification permission); the only notification the portal creates (`exerciseStore.ts:248`, "New exercise plan assigned") does not look at any setting; the app's Notifications list loads every row for the user (`NotificationRepository.kt:11`); the migrations contain no trigger, function, view or cron job that touches these columns. **Limit:** a function created in the Supabase SQL editor would not show up in the repo; the live-database query in `angle-aspect-investigation.md` section 7.3 (`pg_trigger`, `pg_proc`, views, `cron.job`) answers that, and should be run once.

**Result: none of the four has a reader, so all four are hidden by the F-18 rule** (columns, model fields, setters untouched; `B9SourceRulesTest` fails if Settings shows or calls any of the eight hidden fields or setters, or if a setter or stored field disappears). **Settings now shows only the app version.** The switch component (`ToggleRow`) stays, tested and rendered, for when something starts to read a setting.

*2. Profile stats.* A dash is shown only when the value is not known (not loaded, or failed); a loaded 0 shows "0" / "0%". `aLoadedZeroIsShownAsZeroNotADash` and `profileInventsNothing...` test both.

*3. Load failure.* Settings has nothing that depends on the profile any more, so there is nothing to fail there. The same pattern is applied where it matters: **Profile** shows an `InlineMessage` with **Try again** (the existing `loadPatientData(forceRefresh = true)`) when the profile could not be loaded, and no message while it is merely loading (`aFailedLoadShowsTheMessageWithTryAgain...`, `noMessageWhileTheProfileIsJustLoading`).

**Found while tracing (not changed; for a decision).** `patients.adherence_rate`, `total_sessions`, `avg_accuracy` and `current_streak`, which Home and Profile show as "Plan followed", "Sessions", "Movement score" and "Days in a row", **(Corrected 2026-10-14 after a read-only check of the live database, see `docs/patient-stats-plan.md` section 0: the app and the portal never write them, but live triggers that are not in the repo do, at each completion, with wrong definitions, and the stored values are currently stale: 3 of 10 patients hold numbers although no session has ever been completed.)** Original text: were thought to be never written by anything: `PatientRepository.updatePatientStats` (`:198`) has no caller, the portal only sets them to 0 when it creates a patient (`patientStore.ts:298-300`), and no trigger in the migrations updates them. Home also shows "0%" / "0" while the profile is loading (`PatientViewModel.kt:160-162` uses `?: 0`, logic not UI). Fix options (a separate decision, it touches data): compute the figures from `sessions` / `session_logs` in the app, or a database trigger or view, or hide the cards until something maintains them.

### B8: Progress, Notifications, Messages, Conversation (F-15, F-16, F-17, F-20 rest, F-12, F-27)
**One source for the score bands.** New `data/model/ScoreBand` (Excellent 90, Good 70, Fair 50, Needs Work 0, with their names) is the only place the thresholds live. `SessionHistoryItem.score` now comes from it; the chips (`chipColors`), the colour key (`ScoreLegend`), the chart bars (`solidColor`) and the Help answer all read it, and the names the patient reads are `score_*` in `strings.xml` (Filipino: Napakahusay, Mahusay, Katamtaman, Kailangan pang pagbutihin). The Help answer `faq_5_a` is now a format string whose seven arguments are the band names and thresholds taken from `ScoreBand`, so it cannot drift. "Try Again" (legend) and "Keep Trying" (old Help text) are gone. **Tying the three to one source:** `B8SourceRulesTest` (thresholds and names come from the model; strings.xml names equal the model's; faq_5_a types no name or number; no screen writes a 90/70/50 threshold; no old band name anywhere in code or strings) and `theLegendTheChipsAndTheHelpAnswerUseTheSameFourNames` (renders all three and finds the same four names and the three thresholds).

**Notifications (rest of F-20).** A failed load is now a message with **Try again** (it showed "No notifications"); with notifications already shown, the message sits above them. **One ViewModel line was needed for the retry to work:** `NotificationsViewModel.loadNotifications` now starts with `error = null` (before, an error from an earlier failure survived a successful retry). Chips: the unread state is bold, a dot and "Unread" for screen readers; icons use token colours.

**Dates and times (F-17).** `ExerciseText.kt` gains `dayText` and `timestampText` (the B7 formatter): "Today" / "Yesterday" / the phone's medium date, and with the time in the phone's 12/24-hour format ("Today, 8:15 AM"). Message timestamps and notification dates no longer print ISO text; a message with no usable date shows no time. History rows show their day. **This clears the "2026-10-10T08:17:05.456+00:00" break.**

**Messages and Conversation.** The root column is lifted by `imePadding()` and the input bar clears the gesture bar (`navigationBarsPadding()`); the app draws edge to edge, so the window does not resize by itself (`B8SourceRulesTest` checks both; the real keyboard needs a device, MSG-3). Each bubble is one item for TalkBack that says who wrote it and when ("Your therapist wrote: ... Sent Today, 8:15 AM" / "You wrote: ..."). Load errors, the live-updates-paused line and send errors are `InlineMessage` + a **Try again** button (before: bare red text and a small "Retry"). Conversation's "Open Help" and "Try again" are `StreamButton`s. All words are in `strings.xml` with Filipino drafts (36 new strings).

**Chart (F-12).** The bars are exposed as one sentence ("Scores for your last 7 sessions, oldest to newest: ... Highest..., lowest..., latest..."), not as seven unlabelled boxes. **A bug the new render showed:** the position label under the tallest bar was pushed out and clipped (the old layout sized the bar as a share of the whole column); the bar is now a share of the space the labels leave. At large text the numbers over the bars are left out (they do not fit over a seventh of the width, and they are in the history list).

**Wrapping sweep: 4 known breaks before B8, 1 after** (message timestamp, "exerc/ises" and "update/d" in the notification cards are fixed; only the camera "blocked" step at 2.0x remains).

**Not done here (needs a decision or a device):** status-bar insets for the headers (F-19, only the chat gets keyboard handling); the emergency notice on the chat stays fully visible while the keyboard is open, so the message list can get short (MSG-3 asks you to count lines; the option is to collapse it while typing).

### B6: exercise session screen (F-09, F-10, F-16, F-24 and the camera-area leftovers)
**Guard first.** Before any change, `MlOutputsGoldenTest` recorded the angle, excursion, rep count, form flag, coaching sentence, peak and accuracy score for a fixed landmark fixture (448 lines, elbow, shoulder, wrist, uncalibrated; commit `03d4b7c`). After B6 the outputs are **byte-identical**, and also identical when the same fixture runs under Filipino, German and Arabic locales.

**1. Overlay mapping.** `OverlayTransform` maps a normalised landmark with the same FILL_CENTER scale (`max(viewW/frameW, viewH/frameH)`), centre crop and front-camera mirror as `PreviewView`. The frame size is the size of the frame the models analysed (the MPImage reported with each result), never an assumed 640 x 480. Tests: 3:4, taller, wider, square, mirrored, off-screen points (`OverlayTransformTest`). Needs a device: SES-2d. No angle or score code was touched; the angle aspect error is unchanged (deferred, see section 7).

**2. Text over the camera.** New token `CameraScrim` (black at 80%) behind every piece of camera text (Back button, timer, banners, exercise card, form pill, calibration prompt), opaque white text, 12.6:1 even over a white wall. Six pairs added to `ColorPairs` (so `ColorContrastTest` covers them) and `CameraTokensTest` fails if the scrim drops below 75%.

**3. Form feedback not colour only.** A form pill with a tick + "Good form" / a warning triangle + "Adjust: <sentence>". Skeleton: `FormGood` (teal) solid line with filled joints versus `FormAdjust` (orange) dashed line with hollow joints, each with a dark halo. Colour-blind check (`CameraTokensTest`, Machado simulation): teal and orange stay at least 40 CIE76 units apart for protan, deutan and tritan vision (74, 80, 107). In greyscale they are almost the same grey (L* 67 vs 72), which is why the shape carries the message; `SkeletonShapeTest` draws both and counts lit pixels: dashed/hollow lights clearly fewer than solid/filled, in the same grey. Renders: `session_skeleton_pair_colour` and `session_skeleton_pair_greyscale`.

**4. TalkBack.** The rep counter ("4 / 10 reps", headlineLarge) is a polite live region that reads "4 of 10 reps done". The coaching sentence is announced through the pill (and through the card when there is no pill), never twice, only when the sentence changes, at most once per 4 seconds, the newest sentence winning (`rememberThrottled`, tested with a controlled clock).

**5. Plain words and the data rule.** "ROM", "Uncalibrated", "hand landmarks", "thresholds", "Retry" and the rest are gone from the screen (`SessionTextTest` bans them in code and in both string files). About 80 strings, English and Filipino drafts. The counter, scorer and view model keep producing the same English sentences; the screen looks each up for display only (`SessionPhrases`, a regex table; the test fails if the engine gains a sentence with no entry). **`session_logs.notes` is unchanged**: the view model still writes `state.feedbackText`, in English (`SessionNotesRuleTest`: one write, the view model and engines cannot reach a translated string, the lookup exists only in the session UI; plus the golden fixture under a Filipino locale). Where the engine's own English wording was jargon ("for full tracking", "wrist rotation"), the English *display* is plainer too; those eight sentences are listed in the test.

**6. Ask before leaving.** `SessionConfirmDialogs` (shared `ConfirmDialog`): Back (button and system gesture) during a started session, and Finish before the rep goal. **Checked real behaviour:** leaving writes nothing (the session row stays `in_progress`, no `session_logs` row, the timer lives on until the next `clearSession()`), so the text is "Your reps and scores from this session will not be saved." Finish asks only when reps are counted automatically and the goal is not reached; at the goal, or for an exercise that is not counted, it ends at once. No Back question while saving. **No ViewModel change was needed.**

**7. Camera-area leftovers.** The banner list fades at its bottom edge when it scrolls (`session_banners_fade`, checked against whether the text really overflows at every state and size). The exercise card, from 1.3x, is one row, "About this exercise", until tapped; pill and card together never cover more than half the camera area (checked in all 18 cases). **Form pill (changed after review): no truncation.** The pill shows a short version of each correction (about three words: "Adjust: elbow to your side", "Adjust: lift hand higher"; `pill_*` strings, English and Filipino drafts, one for each of the 11 sentences that come with "form is not right"). The whole sentence stays in the exercise card and in what TalkBack reads. Pass condition `PillFitTest`: for every correction the counter can give (found by scanning its source, so a new one without a short version fails), at 1.0x, 1.3x and 2.0x, in English and Filipino, no line ends in an ellipsis and the text fits in two lines; the headroom test checks the same on the real layout. The stored note is still the full English sentence (`SessionNotesRuleTest` unchanged).

**Layout pass conditions** (`SessionPanelHeadroomTest`, 6 states x 3 sizes, now including the overlays; the rep counter being visible without scrolling is now a pass condition, not just a measurement): Pause, Finish and Call 911 fully visible, the main figure fully visible, camera at least 40% (lowest case exactly 40.0%).

| State | 1.0x | 1.3x | 2.0x |
|---|---|---|---|
| Counting (normal, form adjust, calibrating, banners) | 455 dp (57%) | 327 dp (41%) | 354 dp (44%) |
| Not counted, and worst case (both banners) | 404 dp (51%) | 320 dp (40%) | 320 dp (40%) |

To make the figure fit at 1.3x and 2.0x the panel padding and gaps moved onto the Spacing tokens (20 and 16 dp became 16 and 12 dp), and the "Target" line of a not-counted exercise uses one step smaller type at large text sizes.

**Wrapping sweep:** no new breaks (baseline 1). Snapshots: 143 PNGs, 12 MB (was 132, 11 MB).

### B10: sign-in screens and splash (F-11, F-34 for auth, F-37 minimal, F-41)
**Baseline before the batch:** `testDebugUnitTest` 528 tests, 0 failures; `lintDebug` 1 error (debug-only `StreamCal.kt:184`, `UnsafeOptInUsageError`, not touched) and 109 warnings; wrapping sweep 1 known break.

**Password buttons (F-11).** One component, `PasswordVisibilityToggle` (`auth/`), replaces the three hand-built `IconButton`s with `contentDescription = null` (Login, Register x2). It says "Show password" while the text is hidden and "Hide password" while it is shown (`auth_show_password`, `auth_hide_password`, English and Filipino), is a `Role.Button`, and its icon is `TextSecondary` (a 3:1 graphic) instead of the decorative `Slate400`. The toggle behaviour (a local `remember` flag per field) is unchanged. `B10SourceRulesTest` fails if an auth screen builds its own `IconButton`.

**Keyboard (F-37, minimal).** No shared text field exists (B5 built none), so the Material outlined fields stay and only the keyboard behaviour is added. Email fields use the email keyboard (they already did), passwords the password keyboard, Age the number pad, Full name capitalises words. Every field has an `imeAction`: Next moves focus; the last field of each form is Done. Login: password. Register: Invite code (patient) / License number (therapist), so the optional profile fields can still be filled with Next. Forgot password: Email. Done runs **the same rule as the button**: Login and Register share one `canSubmit` and one `submit`, Forgot password has one `submit()` holding the checks (blank, valid, send). Done never submits while a request is running. **Not done:** autofill content types (`Modifier.semantics { contentType = ... }` needs Compose UI 1.8; the BOM is 2024.09). `B10ScreensTest` presses the Done key on all three forms (empty, half-filled, valid, loading).

**Hard-coded colours in `auth/` (F-34): 6 before, 0 after** (5 `Color(0x...)` and one `Color.Gray`; the audit's 18 counted the whole app). Mapping:

| Was | Now | Note |
|---|---|---|
| `Color(0xFF0284C7)` (end of a blue gradient, Forgot, Register, RoleSelector) | the gradient is gone; `PrimaryBlueSolid` flat | the exact token would be `PrimaryBlueDark`, but white text on the gradient's top, `PrimaryBlue`, was 2.77:1; the flat fill is what `HeaderSurface` uses (4.83:1) |
| `Color(0xFFE0F7FA)` (therapist badge background, Register and RoleSelector) | `Teal100` | nearest token (`#CCFBF1`); the icon on it is now `TealText` (was `Teal500`, 2.5:1) |
| `Color.Gray` (logout icon, EmailVerification) | `TextSecondary` | |

Also moved to tokens in the same lines: the 80%-white subtitles and step connectors are opaque white, the role chip and step "2" use `OnHeaderScrim` (pairs already in `ColorPairs`), the "Min. 8 characters" hint is `TextSecondary` (was `Slate400` text, 2.56:1), the `PrimaryBlue` icon on Email verification is `PrimaryBlueText`. Forgot password now uses the shared `ScreenHeader`; Register and RoleSelector use `HeaderBackButton` (its label is now translated; they said "Back" in code). Two new entries in `ColorPairs`: the spinner (`PrimaryBlueSolid` on `Slate50`) and the toggle icon (`TextSecondary` on `White`, 3:1). `PoseOverlayCanvas`, Onboarding and the therapist screens are untouched.

**Splash (F-41).** `LoadingScreen` (`components/`): spinner and a "Loading…" line (`loading_label`, Filipino "Naglo-load…") that is a polite live region, so TalkBack reads it when the screen appears; `branded = true` adds "STREAM" (the app name, in the display style Login uses; an adaptive launcher icon cannot be drawn with `painterResource`, so there is no image). It replaces the bare spinner at `AUTH_GATE` and the full-screen waits on Exercises and Notifications. **Not changed:** the Conversation and Messages spinners (inline under their own header, not full-screen), the Therapist home spinner, the session camera overlay. `res/values/colors.xml` lost the template `purple_*` / `teal_*` (grep: no reference anywhere) and gained `window_background` (`#F8FAFC`, equal to `Slate50`; `B10SourceRulesTest` keeps them equal); both themes set `android:windowBackground` to it, so the first frame on a cold start is the same pale colour as the splash, not white. The day and night theme files are identical because the app has no dark colour scheme.

**Wrapping sweep: no new breaks (baseline stays at 1 entry).** The new auth samples found three problems and they were fixed first: "Register" broke letter by letter beside "Don't have an account?" at 2.0x (the button goes under the sentence from 1.15x text), "Account" broke in the Register header beside the role chip (the chip goes under the title from 1.15x), and the digit in the step circles was clipped (the circles grow with the text size, Register and RoleSelector).

**Tests added:** `B10SourceRulesTest` (14 rules: no raw colours in auth, no hand-built `IconButton`, toggle labels from resources, one toggle per password field, every field has an `imeAction` and each form one Done, Done uses the button's rule, window background equals `Slate50`, themes set it, template colours gone and unreferenced, splash is the branded `LoadingScreen`, full-screen waits use it, new components hold no English or colour literals, new strings in both languages) and `B10ScreensTest` (12: toggle labels and states, role Button, one and two toggles, Next/Done on every field, Done with empty / partial / valid / loading forms on Login, Register and Forgot password, `LoadingScreen` text and live region at 1.0 / 1.3 / 2.0, brand above the label). `LoginContent` and `RegisterContent` are the screens with their state passed in (no logic moved), so they can be rendered and tested. Snapshots: 21 new PNGs (`auth_login_screen`, `auth_login_error`, `auth_register_patient`, `auth_register_therapist`, `auth_forgot_password`, `splash_screen`, `loading_screen`, each at 1.0 / 1.3 / 2.0) and `color_pairs` re-recorded. After: 575 tests (528 + 14 + 12 + 21 new render tests), 0 failures.

**Not migrated (not asked):** the English literals already in Login, Register, Forgot password, Role selector and Email verification (about 60 strings; F-15 never reached auth). Only the new strings are resources. **Needs a device:** AUTH-1, AUTH-2, SPL-1 in `device-test-checklist.md` (TalkBack wording, the real keyboard action keys and the cold-start frames cannot be proved by a unit test).

### B11: cheap polish (F-40 greeting, F-42 empty states, F-43 Try again)
**Greeting (F-40).** B7 had already made it follow the hour, but with `< 12` as morning, so 00:00 to 04:59 said "Good morning,". It now follows the spec: morning 05:00 to 11:59, afternoon 12:00 to 17:59, evening everything else (midnight and the small hours are evening). The rule is `greetingForHour` and the clock is `currentHour(clock)` (`Greeting.kt`); Home and the header read the hour only through them, and `PatientHomeContent` still takes `greetingHour` so a test can fix it. `B11SourceRulesTest` runs a fixed `Clock` at 04:59:59, 05:00, 11:59:59, 12:00, 17:59:59, 18:00, 23:59:59, 00:00 and 03:00 and checks all 24 hours; `B11ScreensTest` renders Home at eight hours and finds exactly one greeting. The Filipino greetings were already there.

**Empty states (F-42).** New shared `EmptyState` (`components/`: icon, a sentence that says why, an optional message, an optional button; the title is a heading). Used for:
| Screen | Says | Button | Notes |
|---|---|---|---|
| Exercises | "Your therapist hasn't assigned any exercises yet." (`exercises_empty`) | "Message your therapist" (the existing `home_messages_title`), opens the chat (`onMessages`, the existing `CONVERSATION` route) | the chat is reachable from there; it shows its own "no therapist" page with Help if the patient has none |
| Progress | "Complete your first session to see your progress." (`progress_empty`) | "Go to your exercises" (`progress_empty_action`), opens Exercises (`onOpenExercises`, the existing route) | replaces the old "No sessions yet" + "Finish your first exercise..." pair |
| Notifications | "You're all caught up." (`notifications_empty`) | none | was "No notifications" |
`exercises_none`, `progress_empty_title` and `progress_empty_message` are removed (nothing used them). **Empty stays distinct from failed:** Exercises has the failed branch before the empty branch; Progress returns before the empty state when there is an error; Notifications already separated them and still does (`B11ScreensTest` renders every pair and asserts the empty sentence is absent when there is an error and the error absent when it is empty). **Also fixed while there:** Progress used to show the empty sentence and zero stats during the first load; it now shows "Loading…" (`LoadingScreen`) until the load answers, and a failed load with no data shows only the message and Try again (not "0 sessions, 0%").

**Try again (F-43).**
| Screen | Error state in the ViewModel | Now |
|---|---|---|
| Home | `PatientViewModel.error` (already shown) | "Try again" (tertiary button) under the message, calls the existing `loadPatientData(forceRefresh = true)`; greyed while it loads |
| Exercises | the same `PatientViewModel.error` | failed with no data: message + "Try again" (secondary, full width); refresh failed with a list: message + "Try again" above the list; same existing call |
| Progress | `SessionViewModel.error` existed but the screen never showed it | message + "Try again" (same two forms) |
No screen was left without an error state, so nothing is listed as "no error state". `ExercisesContent` is the Exercises body with its data passed in (no logic moved), like `PatientHomeContent`.

**The one ViewModel addition.** `SessionViewModel.retryLoadRecentSessions()`: clears `error`, then calls the existing `loadRecentSessions()`. It is needed because `loadRecentSessions` never clears an old error, so a successful retry would have kept showing it. `B11SourceRulesTest` asserts the function body is exactly those two statements. Home and Exercises needed no ViewModel change (`loadPatientData` already starts with `error = null`). No ML, session-save, repository, DTO or schema file was touched; `MlOutputsGoldenTest` is unchanged and green.

**Tests added:** `B11SourceRulesTest` (12: the greeting boundaries and every hour, strings in both languages, removed strings gone, actions only where a place exists and none on Notifications, failed before empty, Try again present with the shared button and the existing loads, the one ViewModel function, no `.message` on the changed screens) and `B11ScreensTest` (13: Home greeting at eight hours, Home Try again with its error and while loading, Exercises empty / failed / refresh-failed / loading, Progress empty / failed / refresh-failed / loading, Notifications empty versus failed, empty-state button on screen at 2.0x). Each state is rendered at 1.0 / 1.3 / 2.0: 33 new PNGs (`home_header_evening`, `home_screen_error`, `exercises_empty`, `exercises_error_empty`, `exercises_error_with_list`, `exercises_loading`, `progress_empty`, `progress_error_empty`, `progress_error_with_list`, `progress_loading`, `notifications_empty`). B8's two Notifications assertions use the new sentence. **Wrapping sweep: no new breaks (baseline stays at 1 entry).**

**Whole-run numbers (after B10 and B11).** Unit tests 528 before, **633 after** (0 failures, 0 skipped; +14 +12 B10, +12 +13 B11, +54 render tests). `assembleDebug` and `assembleRelease` (R8) both build. `lintDebug`: before 1 error + 109 warnings, after 1 error + 105 warnings; the one error is the same debug-only `StreamCal.kt:184` (`UnsafeOptInUsageError`), untouched; no new warning of any kind (4 fewer `UnusedResources`: the template purple/teal). Hard-coded colours in `auth/`: **6 before, 0 after**.

**Needs a device:** HOM-1 (greeting at the boundaries and on a Filipino phone), EMP-1 (the three empty states on a brand-new patient), ERR-1 (Try again in airplane mode, including that Progress drops the old message after a successful retry) in `device-test-checklist.md`. **Not verified here:** anything on a real phone or TalkBack; the Filipino strings (drafts for native-speaker review: `exercises_empty`, `progress_empty`, `progress_empty_action`, `notifications_empty`); the Supabase behaviour behind the loads (the tests use passed-in state and a fixed clock, they do not call the network).

