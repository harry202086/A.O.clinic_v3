package com.aoclinic.app

import android.app.Application
import com.aoclinic.app.core.security.AppLockManager
import com.aoclinic.app.core.security.PinStore
import com.aoclinic.app.data.repository.AuthRepositoryImpl
import com.aoclinic.app.data.repository.ClinicImportRepositoryImpl
import com.aoclinic.app.data.repository.CodeAssigner
import com.aoclinic.app.data.repository.MembershipRepositoryImpl
import com.aoclinic.app.data.repository.PatientRepositoryImpl
import com.aoclinic.app.domain.repository.AuthRepository
import com.aoclinic.app.domain.repository.ClinicImportRepository
import com.aoclinic.app.domain.repository.MembershipRepository
import com.aoclinic.app.domain.repository.PatientRepository
import com.aoclinic.app.feature.auth.ForgotPasswordViewModel
import com.aoclinic.app.feature.auth.LoginViewModel
import com.aoclinic.app.feature.auth.SessionViewModel
import com.aoclinic.app.feature.auth.SignUpViewModel
import com.aoclinic.app.feature.auth.VerifyEmailViewModel
import com.aoclinic.app.feature.clinic.ClinicImportViewModel
import com.aoclinic.app.feature.patients.AddPatientViewModel
import com.aoclinic.app.feature.patients.PatientListViewModel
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
    single<PatientRepository> { PatientRepositoryImpl(get(), get()) }

    single { PinStore(androidContext()) }
    single { AppLockManager(get()) }
    single { com.aoclinic.app.core.util.NetworkMonitor(androidContext()) }
    single { com.aoclinic.app.core.ui.theme.ThemePreferences(androidContext()) }
    single { CodeAssigner(get(), get(), get(), get(), get()) }

    viewModel { SessionViewModel(get(), get()) }
    viewModel { LoginViewModel(get()) }
    viewModel { SignUpViewModel(get()) }
    viewModel { ForgotPasswordViewModel(get()) }
    viewModel { VerifyEmailViewModel(get()) }
    viewModel { ClinicImportViewModel(get()) }
    viewModel { AddPatientViewModel(get()) }
    viewModel { PatientListViewModel(get()) }
    viewModel { com.aoclinic.app.feature.patients.PatientCenterViewModel(get()) }
}

class AoClinicApp : Application() {
    override fun onCreate() {
        super.onCreate()
        val koinApp = startKoin {
            androidLogger()
            androidContext(this@AoClinicApp)
            modules(appModule)
        }

        koinApp.koin.get<CodeAssigner>().start()
    }
}
