package com.aoclinic.app

import android.app.Application
import com.aoclinic.app.data.repository.AuthRepositoryImpl
import com.aoclinic.app.domain.repository.AuthRepository
import com.aoclinic.app.feature.auth.AuthViewModel
import com.google.firebase.auth.FirebaseAuth
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.context.startKoin
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val appModule = module {
    single<FirebaseAuth> { FirebaseAuth.getInstance() }
    single<AuthRepository> { AuthRepositoryImpl(get(), androidContext()) }
    viewModel { AuthViewModel(get()) }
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
