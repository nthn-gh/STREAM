package com.tech.stream.ui.screens.patient

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tech.stream.R
import com.tech.stream.ui.components.ScreenHeader
import com.tech.stream.ui.components.SectionLabel
import com.tech.stream.ui.components.StreamButton
import com.tech.stream.ui.theme.Slate100
import com.tech.stream.ui.theme.Slate50
import com.tech.stream.ui.theme.Spacing
import com.tech.stream.ui.theme.StreamShapes
import com.tech.stream.ui.theme.TextPrimary
import com.tech.stream.ui.theme.TextSecondary
import com.tech.stream.ui.theme.White
import com.tech.stream.data.model.ScoreBand
import com.tech.stream.ui.components.labelRes

/** A question and its answer, both from strings.xml. */
data class FaqItem(
    @StringRes val question: Int,
    @StringRes val answer: Int,
    /** Format arguments for the answer, for an answer that quotes numbers or names owned elsewhere. */
    val answerArgs: @Composable () -> Array<Any> = { emptyArray() }
)

/** The score answer's arguments: every band name and threshold comes from [ScoreBand] (single source). */
@Composable
private fun scoreAnswerArgs(): Array<Any> {
    val (excellent, good, fair, needsWork) = ScoreBand.entries
    return arrayOf(
        stringResource(excellent.labelRes), excellent.minPercent,
        stringResource(good.labelRes), good.minPercent,
        stringResource(fair.labelRes), fair.minPercent,
        stringResource(needsWork.labelRes)
    )
}

/**
 * The questions, in the order shown. The score thresholds in faq_5_a and the privacy sentence in
 * faq_7_a repeat facts that live elsewhere (the scoring in SessionHistoryItem and the camera consent
 * text); FaqContentTest fails if they drift. faq_8_a is safety wording: TODO(PENDING CLINICIAN REVIEW).
 */
val HelpFaqs = listOf(
    FaqItem(R.string.faq_1_q, R.string.faq_1_a),
    FaqItem(R.string.faq_2_q, R.string.faq_2_a),
    FaqItem(R.string.faq_3_q, R.string.faq_3_a),
    FaqItem(R.string.faq_4_q, R.string.faq_4_a),
    FaqItem(R.string.faq_5_q, R.string.faq_5_a, answerArgs = { scoreAnswerArgs() }),
    FaqItem(R.string.faq_6_q, R.string.faq_6_a),
    FaqItem(R.string.faq_7_q, R.string.faq_7_a),
    FaqItem(R.string.faq_8_q, R.string.faq_8_a)
)

/**
 * Help. The emergency notice comes first; then one way to reach the therapist; then the answers.
 * "Email Support" and "Tutorial Videos" were "Coming soon" dead ends and are not shown until they
 * work (audit F-22).
 */
@Composable
fun HelpScreen(
    onNavigateBack: () -> Unit,
    onMessageTherapist: () -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Slate50)
            .verticalScroll(rememberScrollState())
    ) {
        ScreenHeader(
            title = stringResource(R.string.help_title),
            subtitle = stringResource(R.string.help_subtitle),
            onBack = onNavigateBack
        )

        Spacer(Modifier.height(Spacing.lg))

        EmergencyNoticeCard(modifier = Modifier.padding(horizontal = Spacing.lg))

        Spacer(Modifier.height(Spacing.lg))

        StreamButton(
            text = stringResource(R.string.help_message_therapist),
            onClick = onMessageTherapist,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.lg),
            icon = Icons.AutoMirrored.Filled.Message
        )

        Spacer(Modifier.height(Spacing.lg))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.lg)
        ) {
            SectionLabel(stringResource(R.string.help_faq_title))
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = StreamShapes.Large,
                colors = CardDefaults.cardColors(containerColor = White),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(modifier = Modifier.padding(Spacing.sm)) {
                    HelpFaqs.forEachIndexed { index, faq ->
                        FaqRow(faq = faq)
                        if (index < HelpFaqs.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = Spacing.md),
                                color = Slate100
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(Spacing.xxl))
    }
}

/** One question. The whole row opens and closes the answer; screen readers hear "Expanded" or "Collapsed". */
@Composable
fun FaqRow(faq: FaqItem, startExpanded: Boolean = false) {
    var expanded by remember { mutableStateOf(startExpanded) }
    val state = stringResource(if (expanded) R.string.help_faq_expanded else R.string.help_faq_collapsed)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .clickable(role = Role.Button) { expanded = !expanded }
            .semantics { stateDescription = state }
            .padding(Spacing.lg)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.md),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(faq.question),
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
            Icon(
                if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = null,
                tint = TextSecondary,
                modifier = Modifier.size(Spacing.xl)
            )
        }
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(animationSpec = tween(200)),
            exit = shrinkVertically(animationSpec = tween(200))
        ) {
            Text(
                text = stringResource(faq.answer, *faq.answerArgs()),
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                modifier = Modifier.padding(top = Spacing.sm)
            )
        }
    }
}
