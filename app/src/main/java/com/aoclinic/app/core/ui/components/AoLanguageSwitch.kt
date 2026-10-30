package com.aoclinic.app.core.ui.components

import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.aoclinic.app.core.i18n.LocaleManager
import com.aoclinic.app.core.ui.theme.AoLabelStyle
import com.aoclinic.app.core.ui.theme.AoTheme

@Composable
fun AoLanguageSwitch(
    modifier: Modifier = Modifier
) {
    val currentLocales = AppCompatDelegate.getApplicationLocales()
    val isArabic = currentLocales.get(0)?.language == "ar"

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(AoTheme.colors.surface2)
            .padding(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Arabic Option
        val arBg = if (isArabic) AoTheme.colors.surface else Color.Transparent
        val arText = if (isArabic) AoTheme.colors.primary else AoTheme.colors.muted
        Text(
            text = "عربي",
            style = AoLabelStyle,
            color = arText,
            modifier = Modifier
                .clip(RoundedCornerShape(16.dp))
                .background(arBg)
                .clickable { LocaleManager.setLanguage("ar") }
                .padding(horizontal = 12.dp, vertical = 6.dp)
        )

        // English Option
        val enBg = if (!isArabic) AoTheme.colors.surface else Color.Transparent
        val enText = if (!isArabic) AoTheme.colors.primary else AoTheme.colors.muted
        Text(
            text = "EN",
            style = AoLabelStyle,
            color = enText,
            modifier = Modifier
                .clip(RoundedCornerShape(16.dp))
                .background(enBg)
                .clickable { LocaleManager.setLanguage("en") }
                .padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}
