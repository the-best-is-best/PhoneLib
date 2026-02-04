//package com.tbib.phonelib
//import android.app.Activity
//import androidx.startup.Initializer
//import android.content.Context
//import java.lang.ref.WeakReference
//
//class PhoneLibInitializer : Initializer<Unit> {
//
//    override fun create(context: Context) {
//        PhoneLibNativeHolder.context = WeakReference(context.applicationContext)
//    }
//
//
//    override fun dependencies(): List<Class<out Initializer<*>>> = emptyList()
//}