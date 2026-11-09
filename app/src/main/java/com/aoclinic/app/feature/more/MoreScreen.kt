package com.aoclinic.app.feature.more

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aoclinic.app.BuildConfig
import com.aoclinic.app.R
import com.aoclinic.app.core.security.AppLockManager
import com.aoclinic.app.core.ui.components.AoAvatar
import com.aoclinic.app.core.ui.components.AoButton
import com.aoclinic.app.core.ui.components.AoButtonStyle
import com.aoclinic.app.core.ui.components.AoCard
import com.aoclinic.app.core.ui.components.AoLanguageSwitch
import com.aoclinic.app.core.ui.components.AoPill
import com.aoclinic.app.core.ui.components.AoPillTone
import com.aoclinic.app.core.ui.components.AoSegmentedControl
import com.aoclinic.app.core.ui.components.SegmentedOption
import com.aoclinic.app.core.ui.theme.AoTheme
import com.aoclinic.app.core.ui.theme.AppThemeMode
import com.aoclinic.app.core.ui.theme.ThemePreferences
import com.aoclinic.app.domain.model.ClinicMember
import com.aoclinic.app.domain.model.ClinicRole
import com.aoclinic.app.domain.security.SignOutReason
import com.aoclinic.app.feature.auth.SessionViewModel
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

@Composable
fun MoreScreen(
    member: ClinicMember,
    sessionViewModel: SessionViewModel,
    effectiveRole: ClinicRole,
    onRolePreviewChange: (ClinicRole) -> Unit,
    onNavigateToImportPatients: () -> Unit = {},
    onNavigateToPriceList: () -> Unit = {},
    onNavigateToLicenses: () -> Unit = {},
    modifier: Modifier = Modifier,
    appLockManager: AppLockManager = koinInject(),
    themePreferences: ThemePreferences = koinInject()
) {
    val email = member.email ?: sessionViewModel.currentSession?.email ?: ""
    val initials = email.take(2).uppercase()
    val scope = rememberCoroutineScope()

    var isSigningOut by remember { mutableStateOf(false) }
    var showUnsyncedDialog by remember { mutableStateOf(false) }

    val currentThemeMode by themePreferences.themeMode.collectAsState(initial = AppThemeMode.SYSTEM)

    val roleText = when (effectiveRole) {
        ClinicRole.OWNER -> stringResource(id = R.string.role_owner)
        ClinicRole.DOCTOR -> stringResource(id = R.string.role_doctor)
        ClinicRole.ASSISTANT -> stringResource(id = R.string.role_assistant)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Text(
            text = stringResource(id = R.string.more_title),
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            color = AoTheme.colors.ink
        )

        // Account card
        AoCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AoAvatar(initials = initials, size = 56.dp)
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = email,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = AoTheme.colors.ink
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row {
                        AoPill(text = roleText, tone = AoPillTone.Info)
                    }
                }
            }
        }

        // Section "Appearance"
        val currentNotation by themePreferences.toothNotation.collectAsState(initial = com.aoclinic.app.domain.model.ToothNotation.PALMER)

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(id = R.string.more_appearance),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = AoTheme.colors.ink
            )
            AoSegmentedControl(
                options = listOf(
                    SegmentedOption(AppThemeMode.SYSTEM, stringResource(R.string.theme_system)),
                    SegmentedOption(AppThemeMode.LIGHT, stringResource(R.string.theme_light)),
                    SegmentedOption(AppThemeMode.DARK, stringResource(R.string.theme_dark))
                ),
                selectedOption = currentThemeMode,
                onOptionSelected = { mode ->
                    scope.launch {
                        themePreferences.setThemeMode(mode)
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = stringResource(id = R.string.tooth_notation),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = AoTheme.colors.ink
            )
            AoSegmentedControl(
                options = listOf(
                    SegmentedOption(com.aoclinic.app.domain.model.ToothNotation.PALMER, stringResource(R.string.notation_palmer)),
                    SegmentedOption(com.aoclinic.app.domain.model.ToothNotation.FDI, stringResource(R.string.notation_fdi)),
                    SegmentedOption(com.aoclinic.app.domain.model.ToothNotation.UNIVERSAL, stringResource(R.string.notation_universal))
                ),
                selectedOption = currentNotation,
                onOptionSelected = { notation ->
                    scope.launch {
                        themePreferences.setToothNotation(notation)
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Section "Language"
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(id = R.string.language_label),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = AoTheme.colors.ink
            )
            AoLanguageSwitch()
        }

        // Section "Data" (OWNER only)
        if (effectiveRole == ClinicRole.OWNER) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(id = R.string.data_section_title),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = AoTheme.colors.ink
                )
                AoButton(
                    text = stringResource(id = R.string.price_list_title),
                    onClick = onNavigateToPriceList,
                    style = AoButtonStyle.Secondary,
                    modifier = Modifier.fillMaxWidth()
                )
                AoButton(
                    text = stringResource(id = R.string.import_patients_title),
                    onClick = onNavigateToImportPatients,
                    style = AoButtonStyle.Secondary,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Lock now & Sign out & Licenses buttons
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AoButton(
                text = stringResource(id = R.string.licenses_title),
                onClick = onNavigateToLicenses,
                style = AoButtonStyle.Secondary,
                modifier = Modifier.fillMaxWidth()
            )

            AoButton(
                text = stringResource(id = R.string.lock_now),
                onClick = { appLockManager.lockNow() },
                style = AoButtonStyle.Secondary,
                modifier = Modifier.fillMaxWidth()
            )

            AoButton(
                text = if (isSigningOut) stringResource(R.string.signing_out) else stringResource(R.string.sign_out),
                onClick = {
                    if (!isSigningOut) {
                        isSigningOut = true
                        sessionViewModel.signOutWithCleaner(
                            reason = SignOutReason.Explicit,
                            force = false,
                            onNeedsConfirmation = {
                                isSigningOut = false
                                showUnsyncedDialog = true
                            }
                        )
                    }
                },
                enabled = !isSigningOut,
                loading = isSigningOut,
                style = AoButtonStyle.Danger,
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (BuildConfig.DEBUG) {
            // DEBUG TOOL - role preview, changes the layout only, not permissions
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(id = R.string.debug_preview_role),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = AoTheme.colors.ink
                )
                AoSegmentedControl(
                    options = listOf(
                        SegmentedOption(ClinicRole.OWNER, stringResource(R.string.role_owner)),
                        SegmentedOption(ClinicRole.DOCTOR, stringResource(R.string.role_doctor)),
                        SegmentedOption(ClinicRole.ASSISTANT, stringResource(R.string.role_assistant))
                    ),
                    selectedOption = effectiveRole,
                    onOptionSelected = onRolePreviewChange,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    if (showUnsyncedDialog) {
        AlertDialog(
            onDismissRequest = { showUnsyncedDialog = false },
            title = { Text(stringResource(R.string.sign_out_unsynced_title)) },
            text = { Text(stringResource(R.string.sign_out_unsynced_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showUnsyncedDialog = false
                        isSigningOut = true
                        sessionViewModel.signOutWithCleaner(
                            reason = SignOutReason.Explicit,
                            force = true
                        )
                    }
                ) {
                    Text(
                        text = stringResource(R.string.sign_out_anyway),
                        color = AoTheme.colors.danger,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showUnsyncedDialog = false }
                ) {
                    Text(
                        text = stringResource(R.string.stay_signed_in),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        )
    }
}
