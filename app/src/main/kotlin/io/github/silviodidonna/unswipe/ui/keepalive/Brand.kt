package io.github.silviodidonna.unswipe.ui.keepalive

/** Phone makers whose Android skin is known to stop background apps (DECISIONS #29). */
enum class Brand { Huawei, Xiaomi, Oppo, Samsung, Vivo, Other }

/** An activity of the system's own settings app, addressed explicitly. */
data class SettingsComponent(val packageName: String, val className: String)

/** Maps `Build.MANUFACTURER` (any case) to a [Brand]; unknown or null is [Brand.Other]. */
fun brandOf(manufacturer: String?): Brand = when (manufacturer?.trim()?.lowercase()) {
  "huawei", "honor" -> Brand.Huawei
  "xiaomi", "redmi", "poco" -> Brand.Xiaomi
  "oppo", "realme", "oneplus" -> Brand.Oppo
  "samsung" -> Brand.Samsung
  "vivo", "iqoo" -> Brand.Vivo
  else -> Brand.Other
}

/**
 * Autostart screens to try, in order.
 *
 * Best effort: these component names come from memory and are not a stable API; vendors move or rename
 * them between OS versions. They are unverified on real devices, so the caller must fall back to the app's
 * system details page when none opens. Samsung and unknown brands have none: the written steps are enough.
 */
fun Brand.settingsComponents(): List<SettingsComponent> = when (this) {
  Brand.Huawei -> listOf(SettingsComponent("com.huawei.systemmanager", "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity"))
  Brand.Xiaomi -> listOf(SettingsComponent("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity"))
  Brand.Oppo -> listOf(SettingsComponent("com.coloros.safecenter", "com.coloros.safecenter.startupapp.StartupAppListActivity"))
  Brand.Vivo -> listOf(SettingsComponent("com.vivo.permissionmanager", "com.vivo.permissionmanager.activity.BgStartUpManagerActivity"))
  Brand.Samsung, Brand.Other -> emptyList()
}
