package com.mayank.eyesinteractive.hook

import android.graphics.drawable.Drawable
import android.view.View
import android.widget.TextView
import com.highcapable.kavaref.KavaRef.Companion.resolve
import com.highcapable.yukihookapi.annotation.xposed.YukiHookXposed82Entry
import com.highcapable.yukihookapi.extension.kavaref.*
import com.highcapable.yukihookapi.hook.factory.configs
import com.highcapable.yukihookapi.hook.factory.encase
import com.highcapable.yukihookapi.hook.param.PackageParam
import com.highcapable.yukihookapi.hook.xposed.proxy.YukiHookXposedModule
import com.mayank.eyesinteractive.BuildConfig
import com.mayank.eyesinteractive.data.SettingsRepository
import com.mayank.eyesinteractive.ui.theme.LiveIconStyle
import java.util.WeakHashMap

/**
 * LSPosed / YukiHook 1.5.1 module entry point for Eyes Interactive.
 *
 * Hooks:
 * 1. Launcher3 / OnePlus Launcher (`BubbleTextView` & `FastBitmapDrawable` / `ClockDrawableWrapper`)
 *    to render our 60fps [LiveEyesIconDrawable] directly on the home screen & app drawer.
 * 2. SystemUI (`com.android.systemui`) heads-up interruption & alert managers to suppress
 *    redundant stock OxygenOS/Android heads-up banners when the Dynamic Island is active.
 */
@YukiHookXposed82Entry
object HookEntry : YukiHookXposedModule {

    private const val TARGET_PACKAGE = "com.mayank.eyesinteractive"
    private const val SYSTEM_UI_PACKAGE = "com.android.systemui"

    private val LAUNCHER_PACKAGES = setOf(
        "com.android.launcher3",
        "com.oneplus.launcher",
        "com.oppo.launcher",
        "com.oplus.launcher",
        "com.google.android.apps.nexuslauncher",
        "app.lawnchair"
    )

    private val activeIconDrawables = WeakHashMap<View, LiveEyesIconDrawable>()

    override fun onInit() = configs {
        isDebug = BuildConfig.DEBUG
        debugLog {
            tag = "EyesInteractiveHook"
        }
    }

    override fun onHook() = encase {
        loadApp(SYSTEM_UI_PACKAGE) {
            hookSystemUiHeadsUp()
        }

        LAUNCHER_PACKAGES.forEach { launcherPkg ->
            loadApp(launcherPkg) {
                hookLauncherLiveIcon()
            }
        }
    }

    /**
     * Suppresses redundant stock heads-up alerts in SystemUI when Eyes Interactive's
     * Dynamic Island overlay and heads-up replacement toggle are enabled.
     */
    private fun PackageParam.hookSystemUiHeadsUp() {
        val bridgePrefs = prefs(SettingsRepository.HOOK_PREFS_NAME)

        fun shouldSuppress(): Boolean {
            val islandOn = bridgePrefs.getBoolean(SettingsRepository.PREF_HOOK_ISLAND_ACTIVE, false)
            val suppressOn = bridgePrefs.getBoolean(SettingsRepository.PREF_HOOK_SUPPRESS_HEADS_UP, true)
            return islandOn && suppressOn
        }

        // AOSP / crDroid / OxygenOS 15-16 NotificationInterruptStateProviderImpl
        listOf(
            "com.android.systemui.statusbar.notification.interruption.NotificationInterruptStateProviderImpl",
            "com.android.systemui.statusbar.notification.interruption.VisualInterruptionDecisionProviderImpl"
        ).forEach { className ->
            className.toClassOrNull()?.resolve()?.apply {
                firstMethodOrNull { name = "shouldHeadsUp" }?.hook {
                    before {
                        if (shouldSuppress()) {
                            result = false
                        }
                    }
                }
            }
        }

        // Defensive fallback on HeadsUpManager / HeadsUpManagerPhone / BaseHeadsUpManager
        listOf(
            "com.android.systemui.statusbar.phone.HeadsUpManagerPhone",
            "com.android.systemui.statusbar.notification.headsup.HeadsUpManagerImpl",
            "com.android.systemui.statusbar.policy.HeadsUpManager"
        ).forEach { className ->
            className.toClassOrNull()?.resolve()?.apply {
                firstMethodOrNull { name = "showNotification" }?.hook {
                    before {
                        if (shouldSuppress()) {
                            resultNull()
                        }
                    }
                }
            }
        }
    }

    /**
     * Hooks Launcher3 / OnePlus Launcher BubbleTextView binding so our app icon
     * animates live at 60fps directly on the home screen & app drawer.
     */
    private fun PackageParam.hookLauncherLiveIcon() {
        val bridgePrefs = prefs(SettingsRepository.HOOK_PREFS_NAME)

        val bubbleTextViewClass = listOf(
            "com.android.launcher3.BubbleTextView",
            "com.oplus.launcher.BubbleTextView",
            "com.oneplus.launcher.BubbleTextView"
        ).firstNotNullOfOrNull { it.toClassOrNull() } ?: return

        bubbleTextViewClass.resolve().apply {
            listOf(
                "applyFromApplicationInfo",
                "applyFromWorkspaceItem",
                "applyFromShortcutInfo",
                "applyFromItemInfo"
            ).forEach { methodName ->
                firstMethodOrNull { name = methodName }?.hook {
                    after {
                        val view = instance as? TextView ?: return@after
                        val itemInfo = args.firstOrNull() ?: return@after
                        if (!belongsToEyesInteractive(itemInfo)) {
                            activeIconDrawables.remove(view)?.stopAnimation()
                            return@after
                        }

                        val styleName = bridgePrefs.getString(
                            SettingsRepository.PREF_HOOK_ICON_STYLE,
                            LiveIconStyle.TRACKING_EYES.name
                        )
                        val iconStyle = runCatching { LiveIconStyle.valueOf(styleName) }
                            .getOrDefault(LiveIconStyle.TRACKING_EYES)

                        injectLiveIconIntoBubbleTextView(view, iconStyle)
                    }
                }
            }
        }
    }

    private fun injectLiveIconIntoBubbleTextView(view: TextView, style: LiveIconStyle) {
        val currentBounds = view.compoundDrawables
            .firstOrNull { it != null }
            ?.bounds
            ?: return

        val liveDrawable = activeIconDrawables[view]?.apply {
            iconStyle = style
        } ?: LiveEyesIconDrawable(style).also { drawable ->
            activeIconDrawables[view] = drawable
            view.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
                override fun onViewAttachedToWindow(v: View) {
                    drawable.startAnimation()
                }

                override fun onViewDetachedFromWindow(v: View) {
                    drawable.stopAnimation()
                }
            })
        }

        liveDrawable.bounds = currentBounds
        liveDrawable.callback = view
        view.setCompoundDrawables(null, liveDrawable, null, null)
        if (view.isAttachedToWindow) {
            liveDrawable.startAnimation()
        }
    }

    private fun belongsToEyesInteractive(itemInfo: Any): Boolean {
        val dumped = runCatching { itemInfo.toString() }.getOrDefault("")
        if (dumped.contains(TARGET_PACKAGE)) return true

        val component = runCatching {
            itemInfo.javaClass.getMethod("getTargetComponent").invoke(itemInfo)
        }.getOrNull()
        return component?.toString()?.contains(TARGET_PACKAGE) == true
    }
}
