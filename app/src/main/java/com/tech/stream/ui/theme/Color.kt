package com.tech.stream.ui.theme

import androidx.compose.ui.graphics.Color

// ════════════════════════════════════════════════════════════════════════════════════════════════
// Locked brand palette (design/stream-patient-app.html). These are the raw values.
//
// Several brand colours are too light to carry text: white on #0EA5E9 is 2.77:1, on #10B981 2.54:1,
// on #14B8A6 2.49:1 (WCAG AA needs 4.5:1). So in the UI use the *role* tokens in the "Roles" section
// below, not the raw brand colour, for anything that carries text or must be seen as a shape:
//
//   text on a light background      TextPrimary / TextSecondary   (never Slate300 / Slate400)
//   blue text, links, selected nav  PrimaryBlueText
//   fill under white text           PrimaryBlueSolid / SuccessGreenSolid / ErrorRedSolid
//   status chip text                SuccessGreenText / WarningOrangeText / ErrorRedText / InfoText
//   bars, borders, focus rings      the *Solid tokens, Slate500 (non-text needs 3:1)
//
// Every approved pairing is listed in ColorPairs.kt and checked by ColorContrastTest;
// NoLowContrastColorsInSourceTest keeps the raw brand colours out of text and button fills.
// ════════════════════════════════════════════════════════════════════════════════════════════════

// ── Primary ───────────────────────────────────────────────────────────
val PrimaryBlue = Color(0xFF0EA5E9)
val PrimaryBlueDark = Color(0xFF0284C7)
val PrimaryBlueLight = Color(0xFF38BDF8)

// ── Blue Scale ────────────────────────────────────────────────────────
val Blue50 = Color(0xFFEFF6FF)
val Blue100 = Color(0xFFDBEAFE)
val Blue200 = Color(0xFFBFDBFE)
val Blue500 = Color(0xFF3B82F6)
val Blue600 = Color(0xFF2563EB)

// ── Slate Scale ───────────────────────────────────────────────────────
val Slate50  = Color(0xFFF8FAFC)
val Slate100 = Color(0xFFF1F5F9)
val Slate200 = Color(0xFFE2E8F0)
val Slate300 = Color(0xFFCBD5E1)
val Slate400 = Color(0xFF94A3B8)
val Slate500 = Color(0xFF64748B)
val Slate600 = Color(0xFF475569)
val Slate700 = Color(0xFF334155)
val Slate800 = Color(0xFF1E293B)
val Slate900 = Color(0xFF0F172A)

// ── White & Black ─────────────────────────────────────────────────────
val White = Color(0xFFFFFFFF)
val Black = Color(0xFF000000)

// ── Success (Green) ───────────────────────────────────────────────────
val SuccessGreen      = Color(0xFF10B981)
val SuccessGreenDark  = Color(0xFF059669)
val SuccessGreenLight = Color(0xFFD1FAE5)
val SuccessGreenText  = Color(0xFF065F46)

// ── Warning (Orange) ──────────────────────────────────────────────────
val WarningOrange      = Color(0xFFF59E0B)
val WarningOrangeLight = Color(0xFFFEF3C7)
val WarningOrangeText  = Color(0xFF92400E)

// ── Error (Red) ───────────────────────────────────────────────────────
val ErrorRed      = Color(0xFFEF4444)
val ErrorRedDark  = Color(0xFF7F1D1D)
val ErrorRedLight = Color(0xFFFEE2E2)
val ErrorRedText  = Color(0xFF991B1B)

// ── Teal ──────────────────────────────────────────────────────────────
val Teal500 = Color(0xFF14B8A6)
val Teal100 = Color(0xFFCCFBF1)
val TealText = Color(0xFF0F766E)

// ── Purple ────────────────────────────────────────────────────────────
val Purple500 = Color(0xFF8B5CF6)
val Purple100 = Color(0xFFEDE9FE)
val PurpleText = Color(0xFF5B21B6)

// ════════════════════════════════════════════════════════════════════════════════════════════════
// Roles (B3): what to use where. Contrast figures are against the background named.
// ════════════════════════════════════════════════════════════════════════════════════════════════

// ── Text on light surfaces ────────────────────────────────────────────
val TextPrimary = Slate900     // 17.85:1 on White
val TextSecondary = Slate600   //  7.58:1 on White, 7.24:1 on Slate50 (replaces Slate400 / Slate300 text)

// ── Blue ──────────────────────────────────────────────────────────────
// Fill for buttons and bubbles that carry white text: the web portal's --color-primary-solid.
val PrimaryBlueSolid = Color(0xFF0A79AD)   // white on it 4.83:1; also 4.83:1 on White as a focus ring / border
// Blue text, links, selected navigation, small icons that carry meaning.
val PrimaryBlueText = Color(0xFF08628D)    // 6.68:1 on White, 6.14:1 on Blue50

// ── Solid fills under white text, and bars / graphics (3:1 on White) ──
val SuccessGreenSolid = Color(0xFF047857)  // white on it 5.48:1
val WarningOrangeSolid = Color(0xFFB45309) // white on it 5.02:1
val ErrorRedSolid = Color(0xFFB91C1C)      // white on it 6.47:1

// ── Info (status chips) ───────────────────────────────────────────────
val InfoBackground = Blue100
val InfoText = Color(0xFF1E40AF)           // 7.15:1 on InfoBackground

// ── On a PrimaryBlueSolid header ──────────────────────────────────────
// A chip on the coloured header darkens it (white on it 6.5:1). Lightening it with white, as the old
// headers did, gave white text 3.4:1.
val OnHeaderScrim = Black.copy(alpha = 0.2f)

// ── Disabled controls on light surfaces (StreamButton) ────────────────
// Flat grey under a readable label: it reads as disabled without hiding what the button says.
val DisabledContainer = Slate200
val DisabledContent = TextSecondary       // 6.2:1 on Slate200, 7.58:1 on White

// ── Material container-on colour for the teal secondary role ──────────
val TealOnContainer = Color(0xFF115E59)    // 6.73:1 on Teal100

// ── Dark control panel (exercise session) ─────────────────────────────
val PanelDark = Slate900
// A disabled button on the panel: a flat mid-grey fill (3.75:1 against the panel, so its outline is
// visible) with a white label (4.76:1 on the fill). Grey beside the saturated enabled blue and green
// is what makes it read as disabled; Material's own disabled colours were nearly invisible here.
val PanelDisabledContainer = Slate500
val PanelDisabledContent = White

// ── Over the camera (exercise session) ────────────────────────────────
// Everything written over the live picture sits on this dark box (at least 75% black, here 80%) with
// opaque white text: 12.6:1 even when the wall behind the phone is white.
val CameraScrim = Black.copy(alpha = 0.8f)
// The skeleton: a colour-blind-safe pair (teal and orange differ on the blue-yellow axis, not red-green).
// They are nearly the same grey in a greyscale render, so form is also told apart by shape: good form is
// a solid line with filled joints, "adjust" a dashed line with hollow ring joints.
val FormGood = Teal500
val FormAdjust = WarningOrange
