package com.tech.stream.ui.theme

import androidx.compose.ui.graphics.Color

// ── Primary ───────────────────────────────────────────────────────────
val PrimaryBlue = Color(0xFF0EA5E9)
val PrimaryBlueDark = Color(0xFF0284C7)
val PrimaryBlueLight = Color(0xFF38BDF8)

// Fill for buttons that carry white text. #0EA5E9 gives only 2.77:1 with white (fails WCAG AA);
// this is the web portal's --color-primary-solid (white on it = 4.83:1). Introduced in B2 for the
// new dead-end screens; TODO(B3): finish the token set and move EmergencyNoticeCard's literal here.
val PrimaryBlueSolid = Color(0xFF0A79AD)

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