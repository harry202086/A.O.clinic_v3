package com.aoclinic.app.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.aoclinic.app.R
import com.aoclinic.app.core.i18n.LocaleManager
import com.aoclinic.app.core.ui.components.AoAvatar
import com.aoclinic.app.core.ui.components.AoButton
import com.aoclinic.app.core.ui.components.AoButtonStyle
import com.aoclinic.app.core.ui.theme.AoBodyStyle
import com.aoclinic.app.core.ui.theme.AoTheme
import com.aoclinic.app.core.ui.theme.AoTitleStyle
import com.aoclinic.app.domain.model.ClinicMember
import com.aoclinic.app.domain.model.ClinicRole
import com.aoclinic.app.feature.auth.SessionViewModel

@Composable
fun HomeScreen(
    member: ClinicMember,
    sessionViewModel: SessionViewModel,
    modifier: Modifier = Modifier
) {
    val email = member.email ?: sessionViewModel.currentSession?.email ?: ""
    val roleText = when (member.role) {
        ClinicRole.OWNER -> stringResource(id = R.string.role_owner)
        ClinicRole.DOCTOR -> stringResource(id = R.string.role_doctor)
        ClinicRole.ASSISTANT -> stringResource(id = R.string.role_assistant)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AoTheme.colors.background)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        val initials = member.name?.split(" ")?.mapNotNull { it.firstOrNull()?.toString() }?.joinToString("") ?: email.take(2)
        AoAvatar(initials = initials, size = 64.dp)

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = stringResource(id = R.string.home_title),
            style = AoTitleStyle,
            color = AoTheme.colors.ink
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = stringResource(id = R.string.signed_in_as, email),
            style = AoBodyStyle,
            color = AoTheme.colors.ink
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = stringResource(id = R.string.role_label, roleText),
            style = AoBodyStyle,
            color = AoTheme.colors.muted
        )

        Spacer(modifier = Modifier.height(32.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            AoButton(
                text = stringResource(id = R.string.language_english),
                onClick = { LocaleManager.setLanguage("en") },
                style = AoButtonStyle.Secondary,
                modifier = Modifier.weight(1f)
            )

            AoButton(
                text = stringResource(id = R.string.language_arabic),
                onClick = { LocaleManager.setLanguage("ar") },
                style = AoButtonStyle.Secondary,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        AoButton(
            text = stringResource(id = R.string.sign_out),
            onClick = { sessionViewModel.signOut() },
            style = AoButtonStyle.Danger,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
