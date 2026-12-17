package com.badgerific.jarvisainext.security
import android.content.Context
import com.badgerific.jarvisainext.commands.*
enum class PermissionDecision{ALLOW_AUTOMATIC,REQUIRE_CONFIRMATION,REQUIRE_FRESH_CONFIRMATION,DENY}
class PermissionManager(c:Context){private val p=c.getSharedPreferences("jarvis_permissions",Context.MODE_PRIVATE)
 fun evaluate(a:JarvisAction)=when(a.risk){ActionRisk.TRUSTED->PermissionDecision.ALLOW_AUTOMATIC;ActionRisk.RESTRICTED->if(p.getBoolean(a.id,false))PermissionDecision.ALLOW_AUTOMATIC else PermissionDecision.REQUIRE_CONFIRMATION;ActionRisk.CRITICAL->PermissionDecision.REQUIRE_FRESH_CONFIRMATION}
 fun remember(id:String){p.edit().putBoolean(id,true).apply()};fun revoke(id:String){p.edit().remove(id).apply()};fun revokeAll(){p.edit().clear().apply()}
}
