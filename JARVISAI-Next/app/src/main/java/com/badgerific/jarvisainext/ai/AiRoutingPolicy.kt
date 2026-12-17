package com.badgerific.jarvisainext.ai
enum class AiMode{OFFLINE_ONLY,AUTOMATIC,ONLINE_PREFERRED};enum class AiRoute{RULES,LOCAL_MODEL,CLOUD}
data class Availability(val validatedNetwork:Boolean,val localModelReady:Boolean,val needsReasoning:Boolean)
class AiRoutingPolicy{fun route(m:AiMode,a:Availability):AiRoute=when(m){AiMode.OFFLINE_ONLY->if(a.localModelReady&&a.needsReasoning)AiRoute.LOCAL_MODEL else AiRoute.RULES;AiMode.AUTOMATIC->if(!a.needsReasoning)AiRoute.RULES else if(a.localModelReady)AiRoute.LOCAL_MODEL else if(a.validatedNetwork)AiRoute.CLOUD else AiRoute.RULES;AiMode.ONLINE_PREFERRED->if(a.validatedNetwork&&a.needsReasoning)AiRoute.CLOUD else if(a.localModelReady&&a.needsReasoning)AiRoute.LOCAL_MODEL else AiRoute.RULES}}
