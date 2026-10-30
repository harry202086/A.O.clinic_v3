package com.aoclinic.app

import android.app.Application
import com.aoclinic.app.core.security.AppLockManager
import com.aoclinic.app.core.security.PinStore
import com.aoclinic.app.data.repository.AuthRepositoryImpl
import com.aoclinic.app.data.repository.ClinicImportRepositoryImpl
import com.aoclinic.app.data.repository.MembershipRepositoryImpl
import com.aoclinic.app.domain.repository.AuthRepository
import com.aoclinic.app.domain.repository.ClinicImportRepository
import com.aoclinic.app.domain.repository.MembershipRepository
import com.aoclinic.app.feature.auth.ForgotPasswordViewModel
import com.aoclinic.app.feature.auth.LoginViewModel
import com.aoclinic.app.feature.auth.SessionViewModel
import com.aoclinic.app.feature.auth.SignUpViewModel
import com.aoclinic.app.feature.auth.VerifyEmailViewModel
import com.aoclinic.app.feature.clinic.ClinicImportViewModel
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.context.startKoin
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val appModule = module {
    single<FirebaseAuth> { FirebaseAuth.getInstance() }
    single<FirebaseFirestore> { FirebaseFirestore.getInstance() }

    single<AuthRepository> { AuthRepositoryImpl(get(), androidContext()) }
    single<MembershipRepository> { MembershipRepositoryImpl(get()) }
    single<ClinicImportRepository> { ClinicImportRepositoryImpl(get(), get()) }

    single { PinStore(androidContext()) }
    single { AppLockManager(get()) }
    single { com.aoclinic.app.core.util.NetworkMonitor(androidContext()) }
    single { com.aoclinic.app.core.ui.theme.ThemePreferences(androidContext()) }

    viewModel { SessionViewModel(get(), get()) }
    viewModel { LoginViewModel(get()) }
    viewModel { SignUpViewModel(get()) }
    viewModel { ForgotPasswordViewModel(get()) }
    viewModel { VerifyEmailViewModel(get()) }
    viewModel { ClinicImportViewModel(get()) }
}

class AoClinicApp : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidLogger()
            androidContext(this@AoClinicApp)
            modules(appModule)
        }
    }
}
