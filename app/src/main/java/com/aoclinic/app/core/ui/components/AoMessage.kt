package com.aoclinic.app.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.aoclinic.app.core.ui.theme.AoTheme

enum class AoMessageTone {
    Error,
    Info,
    Success
}

@Composable
fun AoMessage(
    text: String,
    modifier: Modifier = Modifier,
    tone: AoMessageTone = AoMessageTone.Error
) {
    if (text.isEmpty()) return

    val (bgColor, contentColor, icon) = when (tone) {
        AoMessageTone.Error -> Triple(
            AoTheme.colors.dangerContainer,
            AoTheme.colors.danger,
            Icons.Filled.Error
        )
        AoMessageTone.Info -> Triple(
            AoTheme.colors.warningContainer,
            AoTheme.colors.warning,
            Icons.Filled.Info
        )
        AoMessageTone.Success -> Triple(
            AoTheme.colors.successContainer,
            AoTheme.colors.success,
            Icons.Filled.CheckCircle
        )
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(AoTheme.shapes.button)
            .background(bgColor)
            .border(1.dp, contentColor.copy(alpha = 0.3f), AoTheme.shapes.button)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = contentColor
        )
    }
}
