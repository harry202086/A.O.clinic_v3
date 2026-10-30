package com.aoclinic.app.feature.home

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.aoclinic.app.domain.model.ClinicMember
import com.aoclinic.app.feature.auth.SessionViewModel
import com.aoclinic.app.feature.shell.AppShell

@Composable
fun HomeScreen(
    member: ClinicMember,
    sessionViewModel: SessionViewModel,
    modifier: Modifier = Modifier
) {
    AppShell(
        member = member,
        sessionViewModel = sessionViewModel,
        modifier = modifier
    )
}
