package com.badgerific.jarvisainext.commands
enum class ActionRisk{TRUSTED,RESTRICTED,CRITICAL}
data class JarvisAction(val id:String,val description:String,val risk:ActionRisk)
class OfflineCommandRouter{fun parse(input:String):JarvisAction?=when(input.trim().lowercase()){
 "home","go home"->JarvisAction("navigation.home","Go to Home",ActionRisk.TRUSTED)
 "back","go back"->JarvisAction("navigation.back","Go Back",ActionRisk.TRUSTED)
 "settings","open settings"->JarvisAction("settings.open","Open Settings",ActionRisk.TRUSTED)
 "delete files"->JarvisAction("files.delete","Delete files",ActionRisk.CRITICAL)
 else->null
}}
