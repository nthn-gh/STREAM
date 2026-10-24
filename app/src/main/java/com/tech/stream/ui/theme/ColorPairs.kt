package com.tech.stream.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * One approved colour pairing: [foreground] drawn on [background], and the lowest contrast ratio it
 * must reach ([minRatio]): 4.5 for text, 3.0 for shapes, borders and large text (WCAG 2.1 AA).
 *
 * A pair whose colours are partly transparent is composited first: [foreground] over [background],
 * and [background] over [behind] (the worst case under a scrim: a bright wall behind the camera card).
 */
data class ContrastPair(
    val name: String,
    val foreground: Color,
    val background: Color,
    val minRatio: Double = TEXT,
    val behind: Color = White
) {
    companion object {
        const val TEXT = 4.5
        const val GRAPHIC = 3.0
    }
}

/**
 * The single list of text/background and shape/background pairings the app uses. ColorContrastTest
 * asserts every one of them, so a token change that breaks contrast fails the build. When you start
 * using a new pairing in the UI, add it here.
 */
object ColorPairs {
    private val text = ContrastPair.TEXT
    private val graphic = ContrastPair.GRAPHIC

    val all: List<ContrastPair> = listOf(
        // ── Text on light surfaces ──
        ContrastPair("TextPrimary on White", TextPrimary, White, text),
        ContrastPair("TextPrimary on Slate50 (screen background)", TextPrimary, Slate50, text),
        ContrastPair("TextSecondary on White", TextSecondary, White, text),
        ContrastPair("TextSecondary on Slate50", TextSecondary, Slate50, text),
        ContrastPair("TextSecondary on Slate100", TextSecondary, Slate100, text),
        ContrastPair("TextSecondary on Slate200 (disabled caregiver button)", TextSecondary, Slate200, text),
        ContrastPair("Slate700 body text on Slate50 (dead-end screens)", Slate700, Slate50, text),
        ContrastPair("DisabledContent on DisabledContainer (disabled StreamButton)", DisabledContent, DisabledContainer, text),
        ContrastPair("DisabledContent on White (disabled outlined and text buttons)", DisabledContent, White, text),
        ContrastPair("ErrorRedText on White (quiet destructive button label)", ErrorRedText, White, text),
        ContrastPair("Slate500 on White (switch track, checkbox edge)", Slate500, White, graphic),
        ContrastPair("DisabledContent on DisabledContainer as a switch edge", DisabledContent, White, graphic),

        // ── Blue ──
        ContrastPair("White on PrimaryBlueSolid (buttons, message bubbles)", White, PrimaryBlueSolid, text),
        ContrastPair("PrimaryBlueText on White (links, selected nav)", PrimaryBlueText, White, text),
        ContrastPair("PrimaryBlueText on Slate50", PrimaryBlueText, Slate50, text),
        ContrastPair("PrimaryBlueText on Blue50 (chips)", PrimaryBlueText, Blue50, text),
        ContrastPair("PrimaryBlueSolid on White (focus ring, progress)", PrimaryBlueSolid, White, graphic),
        ContrastPair("PrimaryBlueSolid on Slate50 (spinner on the loading screen and splash)", PrimaryBlueSolid, Slate50, graphic),
        ContrastPair("TextSecondary on White as an icon (password show / hide button)", TextSecondary, White, graphic),

        // ── Fills under white text ──
        ContrastPair("White on SuccessGreenSolid", White, SuccessGreenSolid, text),
        ContrastPair("White on ErrorRedSolid", White, ErrorRedSolid, text),
        ContrastPair("White on WarningOrangeSolid", White, WarningOrangeSolid, text),
        ContrastPair("White on PurpleText (caregiver header)", White, PurpleText, text),
        ContrastPair("White on the chip scrim over PrimaryBlueSolid (header streak chip)", White, OnHeaderScrim, text, behind = PrimaryBlueSolid),

        // ── Bars and graphics on White ──
        ContrastPair("SuccessGreenSolid bar on White", SuccessGreenSolid, White, graphic),
        ContrastPair("WarningOrangeSolid bar on White", WarningOrangeSolid, White, graphic),
        ContrastPair("ErrorRedSolid bar on White", ErrorRedSolid, White, graphic),
        ContrastPair("Slate500 border / outline on White", Slate500, White, graphic),
        ContrastPair("Slate500 border / outline on Slate50", Slate500, Slate50, graphic),

        // ── Status chips ──
        ContrastPair("SuccessGreenText on SuccessGreenLight", SuccessGreenText, SuccessGreenLight, text),
        ContrastPair("WarningOrangeText on WarningOrangeLight", WarningOrangeText, WarningOrangeLight, text),
        ContrastPair("ErrorRedText on ErrorRedLight (errors, emergency card)", ErrorRedText, ErrorRedLight, text),
        ContrastPair("InfoText on InfoBackground", InfoText, InfoBackground, text),
        ContrastPair("TealText on Teal100", TealText, Teal100, text),
        ContrastPair("PurpleText on Purple100", PurpleText, Purple100, text),

        // ── Material roles that the scheme maps (also asserted from the scheme itself) ──
        ContrastPair("TealOnContainer on Teal100", TealOnContainer, Teal100, text),

        // ── Dark panel (exercise session) ──
        ContrastPair("White on PanelDark", White, PanelDark, text),
        ContrastPair("Enabled Pause (PrimaryBlueSolid) against PanelDark", PrimaryBlueSolid, PanelDark, graphic),
        ContrastPair("Enabled Finish (SuccessGreenSolid) against PanelDark", SuccessGreenSolid, PanelDark, graphic),
        ContrastPair("Disabled button fill against PanelDark", PanelDisabledContainer, PanelDark, graphic),
        ContrastPair("Disabled button label on its fill", PanelDisabledContent, PanelDisabledContainer, text),
        ContrastPair("Emergency button: White on PrimaryBlueSolid", White, PrimaryBlueSolid, text),

        // ── Over the camera (worst case: a white wall behind the scrim) ──
        ContrastPair("White text on CameraScrim (timer, coaching, status, banners, form pill)", White, CameraScrim, text),
        ContrastPair("White icon on CameraScrim (Back button, pill chevron)", White, CameraScrim, graphic),
        ContrastPair("Banner warning icon on CameraScrim", ErrorRedLight, CameraScrim, graphic),
        ContrastPair("FormGood (teal) skeleton and pill icon on CameraScrim", FormGood, CameraScrim, graphic),
        ContrastPair("FormAdjust (orange) skeleton and pill icon on CameraScrim", FormAdjust, CameraScrim, graphic),
        ContrastPair("Camera error card: TextPrimary on White", TextPrimary, White, text)
    )
}
