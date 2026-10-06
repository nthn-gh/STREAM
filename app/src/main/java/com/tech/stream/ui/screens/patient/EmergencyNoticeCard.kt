package com.tech.stream.ui.screens.patient

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.tech.stream.ui.theme.ErrorRedLight
import com.tech.stream.ui.theme.ErrorRedText

/**
 * The app's emergency / not-a-substitute-for-medical-care notice. Single source of
 * truth for the wording: shown on the Help screen and wherever the patient can't
 * reach their therapist, so the two can never drift apart.
 */
@Composable
fun EmergencyNoticeCard(modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = ErrorRedLight),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                Icons.Default.LocalHospital,
                contentDescription = null,
                tint = ErrorRedText,
                modifier = Modifier.size(20.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "STREAM is a rehabilitation support tool and is not a substitute for " +
                        "in-person medical care. If you are experiencing a medical emergency, call " +
                        "your local emergency number immediately. For urgent concerns about pain or " +
                        "your condition, contact your therapist or doctor directly.",
                    style = MaterialTheme.typography.bodySmall,
                    color = ErrorRedText,
                    lineHeight = androidx.compose.ui.unit.TextUnit.Unspecified
                )
                Text(
                    text = "Ang STREAM ay isang tool na sumusuporta sa rehabilitasyon at hindi " +
                        "kapalit ng personal na pangangalagang medikal. Kung ikaw ay nakakaranas ng " +
                        "medical emergency, tawagan agad ang iyong lokal na emergency number. Para sa " +
                        "mga agarang alalahanin tungkol sa sakit o kondisyon mo, direktang makipag-ugnayan " +
                        "sa iyong therapist o doktor.",
                    style = MaterialTheme.typography.bodySmall,
                    color = ErrorRedText,
                    lineHeight = androidx.compose.ui.unit.TextUnit.Unspecified
                )
            }
        }
    }
}
