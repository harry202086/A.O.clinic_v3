package com.aoclinic.app.core.ui.components

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.aoclinic.app.core.ui.theme.AoTheme

enum class AoButtonStyle {
    Primary,
    Secondary,
    Text,
    Danger
}

@Composable
fun AoButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: AoButtonStyle = AoButtonStyle.Primary,
    loading: Boolean = false,
    enabled: Boolean = true
) {
    val buttonModifier = modifier.height(52.dp)
    val isClickable = enabled && !loading

    when (style) {
        AoButtonStyle.Primary -> {
            Button(
                onClick = { if (isClickable) onClick() },
                enabled = enabled,
                shape = AoTheme.shapes.button,
                colors = ButtonDefaults.buttonColors(
                    containerColor = AoTheme.colors.primary,
                    contentColor = AoTheme.colors.onPrimary
                ),
                modifier = buttonModifier
            ) {
                if (loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = AoTheme.colors.onPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(text = text, style = Material3Typography().labelLarge)
                }
            }
        }

        AoButtonStyle.Secondary -> {
            OutlinedButton(
                onClick = { if (isClickable) onClick() },
                enabled = enabled,
                shape = AoTheme.shapes.button,
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = AoTheme.colors.primary
                ),
                modifier = buttonModifier
            ) {
                if (loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = AoTheme.colors.primary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(text = text, style = Material3Typography().labelLarge)
                }
            }
        }

        AoButtonStyle.Text -> {
            TextButton(
                onClick = { if (isClickable) onClick() },
                enabled = enabled,
                shape = AoTheme.shapes.button,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = AoTheme.colors.primary
                ),
                modifier = buttonModifier
            ) {
                if (loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = AoTheme.colors.primary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(text = text, style = Material3Typography().labelLarge)
                }
            }
        }

        AoButtonStyle.Danger -> {
            Button(
                onClick = { if (isClickable) onClick() },
                enabled = enabled,
                shape = AoTheme.shapes.button,
                colors = ButtonDefaults.buttonColors(
                    containerColor = AoTheme.colors.dangerButton,
                    contentColor = AoTheme.colors.onPrimary
                ),
                modifier = buttonModifier
            ) {
                if (loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = AoTheme.colors.onPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(text = text, style = Material3Typography().labelLarge)
                }
            }
        }
    }
}

@Composable
private fun Material3Typography() = androidx.compose.material3.MaterialTheme.typography
