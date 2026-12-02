package com.example

import android.app.Application
import com.aistudio.ludoroyale.backend.api.LudoBackendApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class LudoRoyaleApplication : Application() {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        appScope.launch {
            LudoBackendApi.getInstance(this@LudoRoyaleApplication).ensureSeeded()
        }
    }
}
