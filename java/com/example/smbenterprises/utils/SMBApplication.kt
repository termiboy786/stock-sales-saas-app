package com.example.smbenterprises.utils

import android.app.Application

class SMBApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        SessionManager.init(this)
    }
}
