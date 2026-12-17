package com.badgerific.jarvisainext.reliability
import java.util.concurrent.ConcurrentHashMap
object ReliabilityDiagnostics{private val m=ConcurrentHashMap<String,String>();fun set(subsystem:String,state:String){m[subsystem]=state};fun snapshot():Map<String,String> = m.toMap()}
