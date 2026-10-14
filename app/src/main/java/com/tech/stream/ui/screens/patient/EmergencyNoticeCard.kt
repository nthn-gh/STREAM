package com.tech.stream.ui.screens.patient

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tech.stream.R
import com.tech.stream.ui.theme.ErrorRedLight
import com.tech.stream.ui.theme.ErrorRedText
import com.tech.stream.ui.theme.White
import com.tech.stream.ui.theme.PrimaryBlueSolid
import java.util.Locale
import com.tech.stream.ui.theme.StreamShapes

// TODO(PENDING CLINICIAN REVIEW): the wording behind every R.string.emergency_* resource (English
// and Filipino) needs clinician and native-speaker sign-off before release. See values/strings.xml.

private const val EMERGENCY_NUMBER = "911"

/** From this font scale up, buttons and other fixed rows switch to their large-text layout. */
const val LARGE_FONT_SCALE = 1.3f

/**
 * From this font scale up, a compact card that opts in shows its sentence once (in the phone's
 * language) instead of in both languages: at 2.0x the bilingual strip no longer fits above the
 * pinned buttons without clipping the Call 911 button (measured in B3a follow-up).
 */
const val STRIP_COLLAPSE_FONT_SCALE = 2.0f

private val English: Locale = Locale.forLanguageTag("en")
private val Filipino: Locale = Locale.forLanguageTag("fil")

/**
 * Opens the phone's dialer with the emergency number typed in. It is ACTION_DIAL on purpose: the
 * dialer only pre-fills the number and the person must still press call. Never ACTION_CALL, and the
 * app must never request CALL_PHONE (EmergencyDialGuardTest enforces both).
 */
fun emergencyDialIntent(): Intent =
    Intent(Intent.ACTION_DIAL, Uri.parse("tel:$EMERGENCY_NUMBER"))

/** Which short sentence the compact card shows above the call button. */
enum class EmergencyCompactMessage(@StringRes val textRes: Int) {
    /** During an exercise or before one: stop if something hurts. */
    PAIN(R.string.emergency_compact_pain),

    /** In the therapist chat: do not wait for a reply if it is urgent. */
    URGENT(R.string.emergency_compact_urgent)
}

/**
 * The app's emergency / not-a-substitute-for-medical-care notice. Single source of truth for the
 * wording: shown on Help, the Caregiver screen, the Messages screen, the exercise session and
 * wherever the patient can't reach their therapist, so they can never drift apart.
 *
 * It always shows English and Filipino together, whatever language the phone is set to: a person in
 * an emergency must not need to find the right language first.
 *
 * [compact] drops the long paragraphs and keeps one short sentence plus the call button, for screens
 * where space is tight.
 *
 * [collapseAtLargeFonts] (compact only): at font scales below [STRIP_COLLAPSE_FONT_SCALE] the
 * sentence is shown in both languages; from there up it is shown once, in the phone's language
 * (Filipino on a Filipino phone, English otherwise). The Call 911 button stays bilingual and is
 * never hidden.
 *
 * [showCallButton] (compact only) false shows the sentence alone, for a screen that only needs the
 * standing reminder (the exercise Detail screen, before a session starts).
 */
@Composable
fun EmergencyNoticeCard(
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    compactMessage: EmergencyCompactMessage = EmergencyCompactMessage.PAIN,
    collapseAtLargeFonts: Boolean = false,
    showCallButton: Boolean = true
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = StreamShapes.Large,
        colors = CardDefaults.cardColors(containerColor = ErrorRedLight),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        if (compact) {
            CompactContent(
                message = compactMessage,
                collapsed = collapseAtLargeFonts && LocalDensity.current.fontScale >= STRIP_COLLAPSE_FONT_SCALE,
                showCallButton = showCallButton
            )
        } else {
            FullContent()
        }
    }
}

@Composable
private fun FullContent() {
    Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                Icons.Default.LocalHospital,
                contentDescription = null,
                tint = ErrorRedText,
                modifier = Modifier.size(28.dp)
            )
            Column(modifier = Modifier.semantics { heading() }) {
                BilingualText(R.string.emergency_title, MaterialTheme.typography.titleMedium, FontWeight.Bold)
            }
        }
        EmergencyCallButton(modifier = Modifier.fillMaxWidth(), minHeight = 56.dp)
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            BilingualText(R.string.emergency_body, MaterialTheme.typography.bodyMedium, FontWeight.Normal)
        }
    }
}

@Composable
private fun CompactContent(message: EmergencyCompactMessage, collapsed: Boolean, showCallButton: Boolean) {
    // Always stacked (text, then a full-width button). A side-by-side row gave the text only a
    // sliver of width next to the button and broke words mid-line, even at normal font size.
    Column(
        modifier = Modifier.padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (collapsed) CollapsedText(message) else CompactText(message)
        if (showCallButton) EmergencyCallButton(modifier = Modifier.fillMaxWidth(), minHeight = 48.dp)
    }
}

/** One sentence, in the phone's language: used instead of [CompactText] at large font sizes. */
@Composable
private fun CollapsedText(message: EmergencyCompactMessage) {
    val context = LocalContext.current
    val language = LocalConfiguration.current.locales[0].language
    val locale = if (language == "fil" || language == "tl") Filipino else English
    val sentence = remember(message, locale, context) { context.stringIn(locale, message.textRes) }
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            Icons.Default.LocalHospital,
            contentDescription = null,
            tint = ErrorRedText,
            modifier = Modifier.size(24.dp)
        )
        Text(
            text = sentence,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = ErrorRedText
        )
    }
}

@Composable
private fun CompactText(message: EmergencyCompactMessage) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            Icons.Default.LocalHospital,
            contentDescription = null,
            tint = ErrorRedText,
            modifier = Modifier.size(24.dp)
        )
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            BilingualText(message.textRes, MaterialTheme.typography.bodyMedium, FontWeight.SemiBold)
        }
    }
}

/** Shows [res] in English, then in Filipino, regardless of the phone's language. */
@Composable
private fun BilingualText(
    @StringRes res: Int,
    style: androidx.compose.ui.text.TextStyle,
    weight: FontWeight
) {
    val context = LocalContext.current
    val english = remember(res, context) { context.stringIn(English, res) }
    val filipino = remember(res, context) { context.stringIn(Filipino, res) }
    Text(text = english, style = style, fontWeight = weight, color = ErrorRedText)
    Text(text = filipino, style = style, fontWeight = weight, color = ErrorRedText)
}

@Composable
private fun EmergencyCallButton(
    modifier: Modifier = Modifier,
    minHeight: androidx.compose.ui.unit.Dp
) {
    val context = LocalContext.current
    Button(
        onClick = { openDialer(context) },
        modifier = modifier.heightIn(min = minHeight),
        shape = StreamShapes.Small,
        colors = ButtonDefaults.buttonColors(
            containerColor = PrimaryBlueSolid,
            contentColor = White
        )
    ) {
        Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(12.dp))
        Column {
            Text(
                text = remember(context) { context.stringIn(English, R.string.emergency_call_911) },
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold,
                color = White
            )
            Text(
                text = remember(context) { context.stringIn(Filipino, R.string.emergency_call_911) },
                style = MaterialTheme.typography.bodyMedium,
                color = White
            )
        }
    }
}

private fun openDialer(context: Context) {
    val intent = emergencyDialIntent().apply {
        if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(intent)
    } catch (notFound: ActivityNotFoundException) {
        // No dialer (some tablets): say so, in both languages, and leave the number on screen.
        val message = context.stringIn(English, R.string.emergency_dialer_unavailable) + "\n" +
            context.stringIn(Filipino, R.string.emergency_dialer_unavailable)
        Toast.makeText(context, message, Toast.LENGTH_LONG).show()
    }
}

private fun Context.stringIn(locale: Locale, @StringRes res: Int): String {
    val configuration = Configuration(resources.configuration).apply { setLocale(locale) }
    return createConfigurationContext(configuration).getString(res)
}
