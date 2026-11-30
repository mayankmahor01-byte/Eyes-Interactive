# Keep YukiHook & Xposed entry points intact under R8
-keep class com.mayank.eyesinteractive.hook.** { *; }
-keep @com.highcapable.yukihookapi.annotation.xposed.** class * { *; }
-keepclassmembers class * {
    @com.highcapable.yukihookapi.annotation.xposed.** *;
}
-dontwarn de.robv.android.xposed.**
