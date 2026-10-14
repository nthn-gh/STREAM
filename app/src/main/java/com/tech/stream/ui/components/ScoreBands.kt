package com.tech.stream.ui.components

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import com.tech.stream.R
import com.tech.stream.data.model.ScoreBand
import com.tech.stream.ui.theme.ErrorRedSolid
import com.tech.stream.ui.theme.PrimaryBlueSolid
import com.tech.stream.ui.theme.SuccessGreenSolid
import com.tech.stream.ui.theme.WarningOrangeSolid

// How each ScoreBand looks and reads. The words are in strings.xml (score_*), the colours are
// tokens that are approved pairs in ColorPairs. Everything that shows a score band uses these.

/** The band's name as the patient reads it. */
@get:StringRes
val ScoreBand.labelRes: Int
    get() = when (this) {
        ScoreBand.EXCELLENT -> R.string.score_excellent
        ScoreBand.GOOD -> R.string.score_good
        ScoreBand.FAIR -> R.string.score_fair
        ScoreBand.NEEDS_WORK -> R.string.score_needs_work
    }

/** Chip colours: a tinted container with a 4.5:1 label. */
val ScoreBand.chipColors: ChipColors
    get() = when (this) {
        ScoreBand.EXCELLENT -> ChipColors.Success
        ScoreBand.GOOD -> ChipColors.Info
        ScoreBand.FAIR -> ChipColors.Warning
        ScoreBand.NEEDS_WORK -> ChipColors.Error
    }

/** Solid colour for a bar or a legend dot (3:1 on white). */
val ScoreBand.solidColor: Color
    get() = when (this) {
        ScoreBand.EXCELLENT -> SuccessGreenSolid
        ScoreBand.GOOD -> PrimaryBlueSolid
        ScoreBand.FAIR -> WarningOrangeSolid
        ScoreBand.NEEDS_WORK -> ErrorRedSolid
    }
