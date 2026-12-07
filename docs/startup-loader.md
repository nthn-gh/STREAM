# Startup loader (STREAM logo)

While the app restores the saved sign-in, the STREAM logo itself is the loading indicator: neural nodes light up
in network order, signals travel along the real connections, energy crosses to the heartbeat (blue to cyan to
teal), the ECG draws left to right, the brain lights, and one strong final heartbeat plays at 100% before Home or
Login appears. There is no spinner and no progress bar.

It is the same animation as the therapist portal's loader, ported to Jetpack Compose. The motion is specified in
`stream-frontend/src/components/loader/MOTION_SPEC.md`; every constant in `LogoLoaderEngine.kt` is the one in the
web `logo-loader.ts`. **Rive is not used** (no Rive runtime, `.riv`, RML or Rive CLI), and neither are Lottie,
video or raster frames. The artwork is drawn from the approved logo's own vector geometry.

## Files (`app/src/main/java/com/tech/stream/ui/loader/`)

| File | What it is |
|---|---|
| `LogoPaths.kt` | **Generated.** The logo's geometry (outline, brain, heartbeat polyline, 12 nodes, 26 connections) from the approved SVG. Never edit by hand. |
| `LogoLoaderEngine.kt` | The motion, with no drawing and no Android types: progress model, stage ranges, node pops, signals, heartbeat, brain, completion, idle, error, reduced motion. Unit-tested with a fake clock. |
| `LogoLoader.kt` | The Compose drawing (`LogoLoader` runs the frame loop; `LogoLoaderCanvas` draws one state; `drawLogoLoader` is the `DrawScope` code). |
| `StartupLoaderScreen.kt` | The splash screen used by `AppNavigation`: sizing, accessibility, hand-over. |

`tools/stream-logo.svg` is a byte-for-byte copy of the portal's `stream-frontend/src/components/loader/assets/logo.svg`.
To regenerate the geometry after the logo changes: replace that file, then

```sh
node tools/gen-logo-paths.mjs
```

`LogoPathsTest` re-reads the SVG and fails if `LogoPaths.kt` ever disagrees with it.

## How it is driven

`AuthViewModel.restoreSession()` reports real progress in `AuthUiState.restoreProgress` and sets
`restoreFailed` if the restore itself fails (nobody being signed in is not a failure):

| Progress | Real step |
|---|---|
| 0 | Restore starts |
| 30 | Saved sign-in found (`AuthRepository.restoreSession`) |
| 85 | Profile request answered |
| 100 | Restore applied: `isRestoring` ends |

`StartupLoaderScreen(progress, restoring, failed, onDone)` sends `progress` to the engine (never 100 while the
restore is still running), and `onDone` runs exactly once: after the completion animation (about 0.9 s once the
visible progress reaches 100), or 1.6 s after the error state appears, or after 8 s as a safety net so a stuck
animation can never keep the app from opening. `AppNavigation` then navigates to Home, Login or email
verification as before.

The visible animation glides toward the real value (`speed = clamp(d * 2.2, 5, 42) * 1.8` progress units per
second; 1.8 is the startup speed, the same as the portal). It never moves backwards and never passes the real value.
When the restore is instant (signed out) the whole animation still plays through, about 2 to 3 seconds.

### API (the engine)

```kotlin
val engine = LogoLoaderEngine(speedScale = 1.8f, reducedMotion = motionReduced(context))
engine.setProgress(71f)                       // real progress, 0-100
engine.setStatus(LogoLoaderEngine.Status.Error)   // restrained error look; Status.Loading recovers
engine.resetLoader()                          // new cycle at 0
engine.onComplete = { /* once, when the completion animation has finished */ }
engine.advance(frameTimeMillis)               // once per frame (LogoLoader does this)
```

### Reduced motion

If system animations are off (`Settings.Global.ANIMATOR_DURATION_SCALE == 0`) the engine runs in reduced
motion: no travelling signals, no node pops, no scale-up; connections fade in and the completion is a brightness
and glow fade.

## Tests

| Test | Covers |
|---|---|
| `LogoLoaderEngineTest` (JVM) | glide never backwards or ahead, no completion before 100, completes once, completion timing (140 ms + 760 ms) and ~7% scale, error blocks completion and recovers, reset re-arms, immediate/backwards, idle never changes progress, reduced motion, node order follows the topology, heartbeat reveal left to right, colours, speed scale |
| `LogoPathsTest` (JVM) | the generated geometry equals `tools/stream-logo.svg` exactly |
| `LogoLoaderRenderTest` (Robolectric) | draws the real code at 0/10/25/50/70/80/90/99, completion and error to PNGs in `app/build/loader-frames/`, and checks from the pixels that stages differ, the corners stay transparent, and the logo is centred with its proportions |
| `StartupLoaderScreenTest` (Robolectric) | the screen: no hand-over while restoring (even at 99), exactly one hand-over after completion, the error hold, accessibility |
| `B10SourceRulesTest` | the splash is the logo loader, not a bare spinner |

`app/build/loader-frames/` is the quickest way to look at the animation without a phone.
On-device checks are `SPL-1` to `SPL-4` in `device-test-checklist.md`.
