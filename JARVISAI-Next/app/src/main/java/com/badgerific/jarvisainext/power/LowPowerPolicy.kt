package com.badgerific.jarvisainext.power
data class RuntimePolicy(val mic:Boolean,val localModelLoaded:Boolean,val cloudPolling:Boolean)
class LowPowerPolicy{fun idle():RuntimePolicy=RuntimePolicy(mic=false,localModelLoaded=false,cloudPolling=false);fun active(pushToTalk:Boolean,charging:Boolean)=RuntimePolicy(mic=pushToTalk,localModelLoaded=charging,cloudPolling=false)}
