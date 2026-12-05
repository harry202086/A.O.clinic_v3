package com.aoclinic.app

import android.app.Application
import com.aoclinic.app.core.security.AppLockManager
import com.aoclinic.app.core.security.PinStore
import com.aoclinic.app.core.util.AppRestarter
import com.aoclinic.app.data.repository.AuthRepositoryImpl
import com.aoclinic.app.data.repository.ClinicImportRepositoryImpl
import com.aoclinic.app.data.repository.CodeAssigner
import com.aoclinic.app.data.repository.MembershipRepositoryImpl
import com.aoclinic.app.data.repository.PatientRepositoryImpl
import com.aoclinic.app.data.security.SessionCleanerImpl
import com.aoclinic.app.domain.repository.AuthRepository
import com.aoclinic.app.domain.repository.ClinicImportRepository
import com.aoclinic.app.domain.repository.MembershipRepository
import com.aoclinic.app.domain.repository.PatientRepository
import com.aoclinic.app.domain.security.SessionCleaner
import com.aoclinic.app.feature.auth.ForgotPasswordViewModel
import com.aoclinic.app.feature.auth.LoginViewModel
import com.aoclinic.app.feature.auth.SessionViewModel
import com.aoclinic.app.feature.auth.SignUpViewModel
import com.aoclinic.app.feature.auth.VerifyEmailViewModel
import com.aoclinic.app.feature.clinic.ClinicImportViewModel
import com.aoclinic.app.feature.patients.AddPatientViewModel
import com.aoclinic.app.feature.patients.PatientListViewModel
import com.google.android.gms.tasks.Tasks
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.context.startKoin
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module
import java.util.concurrent.TimeUnit

val appModule = module {
    single<FirebaseAuth> { FirebaseAuth.getInstance() }
    single<FirebaseFirestore> { FirebaseFirestore.getInstance() }

    single<AuthRepository> { AuthRepositoryImpl(get(), androidContext()) }
    single<MembershipRepository> { MembershipRepositoryImpl(get()) }
    single<ClinicImportRepository> { ClinicImportRepositoryImpl(get(), get()) }
    single<PatientRepository> { PatientRepositoryImpl(get(), get()) }
    single<com.aoclinic.app.domain.repository.PatientImportRepository> {
        com.aoclinic.app.data.repository.PatientImportRepositoryImpl(get(), get(), get(), get())
    }
    single<com.aoclinic.app.domain.repository.PriceRepository> {
        com.aoclinic.app.data.repository.PriceRepositoryImpl(get())
    }
    single<com.aoclinic.app.domain.repository.FindingRepository> {
        com.aoclinic.app.data.repository.FindingRepositoryImpl(get())
    }
    single<com.aoclinic.app.domain.repository.PlanRepository> {
        com.aoclinic.app.data.repository.PlanRepositoryImpl(get())
    }
    single<com.aoclinic.app.domain.repository.ExecutionRepository> {
        com.aoclinic.app.data.repository.ExecutionRepositoryImpl(get())
    }
    single<com.aoclinic.app.domain.repository.LedgerRepository> {
        com.aoclinic.app.data.repository.LedgerRepositoryImpl(get())
    }
    single<com.aoclinic.app.domain.repository.TransactionRepository> {
        com.aoclinic.app.data.repository.TransactionRepositoryImpl(get())
    }

    single<com.aoclinic.app.domain.repository.TreatmentRepository> {
        com.aoclinic.app.data.repository.TreatmentRepositoryImpl(get())
    }
    single<com.aoclinic.app.domain.repository.SessionRepository> {
        com.aoclinic.app.data.repository.SessionRepositoryImpl(get())
    }
    single<com.aoclinic.app.domain.repository.CanalRepository> {
        com.aoclinic.app.data.repository.CanalRepositoryImpl(get())
    }

    single { PinStore(androidContext()) }
    single { AppLockManager(get(), get()) }
    single { com.aoclinic.app.core.util.NetworkMonitor(androidContext()) }
    single { com.aoclinic.app.core.ui.theme.ThemePreferences(androidContext()) }
    single { AppRestarter(androidContext()) }
    single<SessionCleaner> { SessionCleanerImpl(androidContext(), get(), get()) }
    single { CodeAssigner(get(), get(), get(), get(), get()) }

    viewModel { SessionViewModel(get(), get(), get()) }
    viewModel { LoginViewModel(get()) }
    viewModel { SignUpViewModel(get()) }
    viewModel { ForgotPasswordViewModel(get()) }
    viewModel { VerifyEmailViewModel(get()) }
    viewModel { ClinicImportViewModel(get()) }
    viewModel { AddPatientViewModel(get()) }
    viewModel { PatientListViewModel(get()) }
    viewModel { com.aoclinic.app.feature.patients.PatientCenterViewModel(get(), get(), get()) }
    viewModel { com.aoclinic.app.feature.patients.PatientImportViewModel(get()) }
    viewModel { com.aoclinic.app.feature.prices.PriceListViewModel(get()) }
    viewModel { com.aoclinic.app.feature.prices.PriceFamilyViewModel(get()) }
    viewModel { com.aoclinic.app.feature.chart.ToothChartViewModel(get(), get()) }
    viewModel { com.aoclinic.app.feature.patients.ExecutionViewModel(get()) }
}

class AoClinicApp : Application() {
    override fun onCreate() {
        super.onCreate()
        checkAndWipeFirestoreCache()

        val koinApp = startKoin {
            androidLogger()
            androidContext(this@AoClinicApp)
            modules(appModule)
        }

        koinApp.koin.get<CodeAssigner>().start()
    }

    private fun checkAndWipeFirestoreCache() {
        val prefs = getSharedPreferences("aoclinic_wipe", MODE_PRIVATE)
        if (prefs.getBoolean("pending", false)) {
            try {
                val task = FirebaseFirestore.getInstance().clearPersistence()
                Tasks.await(task, 5, TimeUnit.SECONDS)
                prefs.edit().putBoolean("pending", false).commit()
            } catch (e: Exception) {
                // Keep flag pending=true for next start, proceed normally
            }
        }
    }
}
