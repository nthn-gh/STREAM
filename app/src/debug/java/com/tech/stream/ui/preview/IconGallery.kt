package com.tech.stream.ui.preview

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tech.stream.ui.icons.IconSize
import com.tech.stream.ui.icons.StreamIcons
import com.tech.stream.ui.theme.Slate900
import com.tech.stream.ui.theme.TextSecondary

/** Every [StreamIcons] entry with its name, at the 24dp icon-only size. Debug source set only. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IconGallery() {
    val entries = remember {
        StreamIcons::class.java.declaredMethods
            .filter { it.name.startsWith("get") && it.returnType == ImageVector::class.java && it.parameterCount == 0 }
            .sortedBy { it.name }
            .map { it.name.removePrefix("get") to it.invoke(StreamIcons) as ImageVector }
    }
    FlowRow(
        modifier = Modifier.padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        entries.forEach { (name, icon) ->
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(76.dp)) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(IconSize.Large), tint = Slate900)
                Text(name, fontSize = 10.sp, color = TextSecondary, textAlign = TextAlign.Center, maxLines = 1)
            }
        }
    }
}
