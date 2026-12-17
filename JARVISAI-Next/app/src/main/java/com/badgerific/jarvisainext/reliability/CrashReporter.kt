package com.badgerific.jarvisainext.reliability
import android.content.Context
import java.io.File
import java.text.SimpleDateFormat
import java.util.* 
object CrashReporter{fun install(c:Context){val old=Thread.getDefaultUncaughtExceptionHandler();Thread.setDefaultUncaughtExceptionHandler{t,e->try{val n=SimpleDateFormat("yyyyMMdd-HHmmss",Locale.US).format(Date());File(c.filesDir,"crash-$n.log").writeText("thread=${t.name}\n${e.stackTraceToString()}")}catch(_:Exception){};old?.uncaughtException(t,e)}}}
