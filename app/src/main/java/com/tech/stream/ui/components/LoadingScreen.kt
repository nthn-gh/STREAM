package com.tech.stream.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import com.tech.stream.R
import com.tech.stream.ui.theme.PrimaryBlueSolid
import com.tech.stream.ui.theme.PrimaryBlueText
import com.tech.stream.ui.theme.Slate50
import com.tech.stream.ui.theme.Spacing
import com.tech.stream.ui.theme.TextSecondary

/**
 * A full-screen wait: a spinner with a "Loading…" line under it, so the screen says what it is doing
 * (a bare spinner tells a screen reader nothing). The line is a polite live region, so TalkBack reads
 * it when the screen appears. With [branded] the app name sits above the spinner: that is the splash
 * the patient sees while the saved sign-in is restored. Colours are on Slate50 (TextSecondary 7.24:1,
 * PrimaryBlueText 6.14:1 as listed in ColorPairs; the spinner is a 3:1 graphic).
 */
@Composable
fun LoadingScreen(modifier: Modifier = Modifier, branded: Boolean = false) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Slate50),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .padding(Spacing.xxl)
                .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.lg)
        ) {
            if (branded) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.displayLarge,
                    color = PrimaryBlueText,
                    fontWeight = FontWeight.Bold
                )
            }
            CircularProgressIndicator(color = PrimaryBlueSolid)
            Text(
                text = stringResource(R.string.loading_label),
                style = MaterialTheme.typography.bodyLarge,
                color = TextSecondary
            )
        }
    }
}
