package com.tech.stream.ui.screens.session

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.tech.stream.R
import com.tech.stream.util.UserMessages

/**
 * The words on the session screen, in the phone's language.
 *
 * The counter, the scorer and the view model produce their coaching sentences in English
 * ("Rep 3! Great left arm control") and those exact sentences are what the view model keeps and what
 * is saved with the session (`session_logs.notes` = the last coaching sentence). They must stay as
 * they are, in English, whatever language the phone is in, so nothing is translated at the source.
 * Instead the screen looks each sentence up here **for display only**: a sentence that matches a known
 * pattern is shown from strings.xml (with the arm and the rep number filled in); anything else is shown
 * as it is. SessionTextCoverageTest fails if the engine gains a sentence that has no entry here.
 */
internal object SessionPhrases {

    sealed interface PhraseArg {
        /** "left" or "right" in the English sentence; shown as the phone's language says it. */
        data class Side(val left: Boolean) : PhraseArg
        data class Count(val n: Int) : PhraseArg
    }

    class Match(@StringRes val res: Int, val args: List<PhraseArg>)

    private class Rule(val regex: Regex, @StringRes val res: Int, val argKinds: String = "", @StringRes val pill: Int = 0)

    /** The calibration prompts the screen shows by phase; the same sentences the view model sets. */
    const val CALIBRATE_START = "Get into your starting position"
    const val HOLD_STILL_DOTS = "Hold still..."
    const val HOLD_STILL = "Hold still"

    private const val S = "(left|right)"

    // "s" = a side, "n" = a number, in the order the arguments appear in the sentence
    private val rules: List<Rule> = listOf(
        // view model
        Rule(Regex("Position yourself in frame"), R.string.coach_position_in_frame),
        Rule(Regex("Show your $S arm and hand in frame"), R.string.coach_show_arm_hand, "s"),
        Rule(Regex("Get into your starting position"), R.string.coach_calibrate_start),
        Rule(Regex("Hold still\\.\\.\\."), R.string.coach_hold_still_dots),
        Rule(Regex("Hold still"), R.string.coach_hold_still),
        Rule(Regex("Can't see your arm\\. Keep your whole arm in the picture\\."), R.string.coach_cant_see_arm),
        Rule(Regex("Can't see your hips\\. Step back so your head to your hips are in the picture\\."), R.string.coach_cant_see_hips),
        Rule(Regex("Hand not visible"), R.string.coach_hand_not_visible),
        Rule(Regex("Lower your arm to your side first"), R.string.coach_lower_arm_side),
        Rule(Regex("Keep your arm straight"), R.string.coach_keep_arm_straight),
        Rule(Regex("Straighten your arm first"), R.string.coach_straighten_arm_first),
        Rule(Regex("Lower your arm first"), R.string.coach_lower_arm_first),
        Rule(Regex("This exercise isn't tracked automatically yet.*"), R.string.coach_not_tracked),
        // rep counter
        Rule(Regex("Get ready\\.\\.\\."), R.string.coach_get_ready),
        Rule(Regex("Move your $S arm into frame"), R.string.coach_arm_into_frame, "s", pill = R.string.pill_arm_into_frame),
        Rule(Regex("Move your full arm into frame"), R.string.coach_full_arm_into_frame, pill = R.string.pill_full_arm),
        Rule(Regex("Align your $S arm with the camera"), R.string.coach_align_arm, "s", pill = R.string.pill_align_arm),
        Rule(Regex("Show your $S hand for full tracking"), R.string.coach_show_hand_full, "s", pill = R.string.pill_show_hand),
        Rule(Regex("Open at least 3 fingers on your $S hand"), R.string.coach_open_fingers, "s", pill = R.string.pill_open_fingers),
        Rule(Regex("Keep your $S elbow close to your side"), R.string.coach_elbow_close, "s", pill = R.string.pill_elbow_close),
        Rule(Regex("Rep (\\d+)! Great $S arm control"), R.string.coach_rep_arm, "ns"),
        Rule(Regex("Start moving your $S arm"), R.string.coach_start_arm, "s"),
        Rule(Regex("Nice\\. Return your $S arm slowly"), R.string.coach_return_arm, "s"),
        Rule(Regex("Lift your $S hand a little higher"), R.string.coach_lift_hand, "s", pill = R.string.pill_lift_hand),
        Rule(Regex("Control the return"), R.string.coach_control_return),
        Rule(Regex("Keep going"), R.string.coach_keep_going),
        Rule(Regex("Keep your $S hand visible while lifting"), R.string.coach_hand_visible, "s", pill = R.string.pill_hand_visible),
        Rule(Regex("Extend your fingers on the $S hand"), R.string.coach_extend_fingers, "s", pill = R.string.pill_straighten_fingers),
        Rule(Regex("Keep your $S arm straighter"), R.string.coach_arm_straighter, "s", pill = R.string.pill_straighten_arm),
        Rule(Regex("Rep (\\d+)! Nice $S shoulder raise"), R.string.coach_rep_shoulder, "ns"),
        Rule(Regex("Start raising your $S arm"), R.string.coach_start_raise, "s"),
        Rule(Regex("Good height\\. Lower your $S arm with control"), R.string.coach_good_height, "s"),
        Rule(Regex("Show your $S hand for wrist tracking"), R.string.coach_wrist_show, "s", pill = R.string.pill_show_hand),
        Rule(Regex("Spread your $S fingers during the wrist rotation"), R.string.coach_spread_fingers, "s", pill = R.string.pill_spread_fingers),
        Rule(Regex("Rep (\\d+)! Good $S wrist control"), R.string.coach_rep_wrist, "ns"),
        Rule(Regex("Rotate your $S wrist through the full range"), R.string.coach_rotate_wrist, "s"),
        Rule(Regex("Nice turn\\. Rotate your $S wrist back slowly"), R.string.coach_wrist_back, "s"),
        // scorer
        Rule(Regex("Move into position"), R.string.coach_move_position),
        Rule(Regex("Good control"), R.string.coach_good_control),
        Rule(Regex("Reach a little farther"), R.string.coach_reach_farther),
        Rule(Regex("Good range\\. Control the top of the movement"), R.string.coach_good_range),
        Rule(Regex("Excellent range"), R.string.coach_excellent_range)
    )

    /** The pattern an English coaching sentence matches, or null if it is not one we know. */
    fun match(english: String): Match? {
        val text = english.trim()
        for (rule in rules) {
            val m = rule.regex.matchEntire(text) ?: continue
            var group = 1
            val args = rule.argKinds.map { kind ->
                val value = m.groupValues[group++]
                if (kind == 'n') PhraseArg.Count(value.toInt()) else PhraseArg.Side(value == "left")
            }
            return Match(rule.res, args)
        }
        return null
    }

    /**
     * The short version (about three words, no arguments) of a form correction, for the form pill, which
     * must show all of its text at the largest text size. Null for a sentence that has none (the good-form
     * ones); the pill then falls back to the full sentence. Display only: the full sentence is kept for
     * the card, for screen readers and for what is stored.
     */
    @StringRes
    fun pillFor(english: String): Int? {
        val text = english.trim()
        return rules.firstOrNull { it.regex.matches(text) }?.pill?.takeIf { it != 0 }
    }

    private val errorRes: Map<String, Int> = mapOf(
        UserMessages.NETWORK to R.string.err_network,
        UserMessages.TRACKING to R.string.err_tracking,
        UserMessages.GENERIC to R.string.err_generic,
        UserMessages.UNEXPECTED_RESPONSE to R.string.err_unexpected,
        UserMessages.SIGN_IN_AGAIN to R.string.err_sign_in_again,
        UserMessages.NO_ACCESS to R.string.err_no_access
    )

    /** The string for one of the app's own error messages, or null (shown as it is). */
    @StringRes
    fun errorFor(message: String): Int? = errorRes[message]
}

/** A coaching sentence from the engine, in the phone's language when it is a known one, else as it is. */
@Composable
internal fun coachingText(english: String): String {
    val match = SessionPhrases.match(english) ?: return english
    val args: List<Any> = match.args.map { arg ->
        when (arg) {
            is SessionPhrases.PhraseArg.Count -> arg.n
            is SessionPhrases.PhraseArg.Side ->
                stringResource(if (arg.left) R.string.side_left_adj else R.string.side_right_adj)
        }
    }
    return stringResource(match.res, *args.toTypedArray())
}

/** One of the app's error messages in the phone's language (others are shown as they are). */
@Composable
internal fun sessionErrorText(message: String): String =
    SessionPhrases.errorFor(message)?.let { stringResource(it) } ?: message

/** The correction as the form pill shows it: the short version when there is one, else the whole sentence. */
@Composable
internal fun pillText(english: String): String =
    SessionPhrases.pillFor(english)?.let { stringResource(it) } ?: coachingText(english)
