package com.mayank.eyesinteractive

import com.highcapable.yukihookapi.annotation.xposed.InjectYukiHookWithXposed
import com.highcapable.yukihookapi.hook.xposed.proxy.YukiHookXposedModule

@InjectYukiHookWithXposed
class HookEntry : YukiHookXposedModule() {

    override fun onInit() = configs {
        isDebug = BuildConfig.DEBUG
    }

    override fun onHook() = encase {
        // Yahan aapka main hook logic aayega
        // Example:
        // loadApp(name = "com.android.systemui") {
        //     ...
        // }
    }
}
