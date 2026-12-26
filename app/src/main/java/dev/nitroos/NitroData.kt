package dev.nitroos

import android.app.Activity
import android.app.role.RoleManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.provider.Settings
import java.util.concurrent.CopyOnWriteArraySet
import java.util.concurrent.ExecutorService

data class NitroApp(
    val packageName: String,
    val activityName: String?,
    val label: String,
    val category: AppCategory,
    val androidCategory: Int,
    val icon: Drawable?
) {
    fun toIndexEntry(): AppIndexEntry = AppIndexEntry(packageName, label, category)
}

data class WeatherCity(
    val name: String,
    val region: String,
    val country: String,
    val latitude: Double,
    val longitude: Double
) {
    fun displayName(): String = when {
        country.isBlank() -> name
        region.isBlank() || region.equals(name, ignoreCase = true) -> "$name, $country"
        else -> "$name, $region"
    }
}

data class WeatherSnapshot(
    val cityName: String,
    val temperatureC: Double,
    val feelsLikeC: Double,
    val highC: Double,
    val lowC: Double,
    val windKmh: Double,
    val humidity: Int,
    val weatherCode: Int,
    val isDay: Boolean,
    val updatedAt: Long
)

object NitroApps {
    /** Reads launcher activities visible through the manifest <queries> declaration. */
    fun load(context: Context): List<NitroApp> {
        val pm = context.packageManager
        val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = pm.queryIntentActivities(launcher, 0)
        val byPackage = LinkedHashMap<String, NitroApp>()
        for (info in resolved) {
            val activity = info.activityInfo ?: continue
            val appInfo = activity.applicationInfo ?: continue
            val pkg = appInfo.packageName ?: continue
            if (pkg == context.packageName) continue
            val label = runCatching { info.loadLabel(pm).toString().trim() }
                .getOrNull()?.takeIf { it.isNotEmpty() } ?: pkg
            val category = AppClassifier.categorize(pkg, label, appInfo.category)
            val candidate = NitroApp(
                packageName = pkg,
                activityName = activity.name,
                label = label,
                category = category,
                androidCategory = appInfo.category,
                icon = runCatching { info.loadIcon(pm) }.getOrNull()
            )
            val existing = byPackage[pkg]
            if (existing == null || label.compareTo(existing.label, ignoreCase = true) < 0) {
                byPackage[pkg] = candidate
            }
        }
        return byPackage.values.sortedWith { a, b -> a.label.compareTo(b.label, ignoreCase = true) }
    }

    fun loadAsync(
        appContext: Context,
        executor: ExecutorService,
        handler: Handler,
        onResult: (Result<List<NitroApp>>) -> Unit
    ) {
        executor.execute {
            val result = runCatching { load(appContext) }
            handler.post { onResult(result) }
        }
    }

    fun launch(context: Context, app: NitroApp): Result<Unit> = runCatching {
        val pm = context.packageManager
        val intent = pm.getLaunchIntentForPackage(app.packageName)?.let { base ->
            base.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        } ?: run {
            val name = app.activityName ?: error("No launchable activity for ${app.label}")
            Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_LAUNCHER)
                .setClassName(app.packageName, name)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        }
        if (intent.resolveActivity(pm) == null) error("${app.label} is not available")
        context.startActivity(intent)
    }

    fun openAppInfo(context: Context, packageName: String): Result<Unit> = runCatching {
        context.startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    fun launchIntent(context: Context, intent: Intent): Result<Unit> = runCatching {
        if (intent.resolveActivity(context.packageManager) == null) error("No app is available for this action")
        context.startActivity(intent)
    }

    fun smsIntent(): Intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:"))

    fun browserIntent(): Intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com"))

    fun cameraIntent(): Intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
}

/** Launcher-owned preferences. Every load path validates and normalises stored values. */
object NitroHomeStore {
    private const val PREFS = "nitro_home_v2"
    private const val KEY_PINNED = "pinned_apps"
    private const val KEY_HIDDEN_PREFIX = "hidden:"
    private const val KEY_LAUNCH_COUNTS = "launch_counts"
    private const val KEY_WIDGET_ORDER = "widget_order"
    private const val KEY_WIDGET_DISABLED = "widget_disabled"
    private const val KEY_CITY_NAME = "weather_city_name"
    private const val KEY_CITY_REGION = "weather_city_region"
    private const val KEY_CITY_COUNTRY = "weather_city_country"
    private const val KEY_CITY_LAT = "weather_city_lat"
    private const val KEY_CITY_LON = "weather_city_lon"
    private const val KEY_WEATHER = "weather_cache"

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun pinned(context: Context): Set<String> =
        prefs(context).getStringSet(KEY_PINNED, emptySet())?.filter { it.isNotBlank() }?.toSet() ?: emptySet()

    fun setPinned(context: Context, packages: Set<String>): Boolean =
        prefs(context).edit().putStringSet(KEY_PINNED, packages.filter { it.isNotBlank() }.toSet().take(24).toSet()).commit()

    fun hidden(context: Context): Set<String> =
        prefs(context).all.entries
            .filter { it.key.startsWith(KEY_HIDDEN_PREFIX) && it.value == true }
            .map { it.key.removePrefix(KEY_HIDDEN_PREFIX) }
            .filter { it.isNotBlank() }
            .toSet()

    fun isHidden(context: Context, packageName: String): Boolean =
        prefs(context).getBoolean(KEY_HIDDEN_PREFIX + packageName, false)

    fun setHidden(context: Context, packageName: String, hidden: Boolean): Boolean =
        prefs(context).edit().putBoolean(KEY_HIDDEN_PREFIX + packageName, hidden).commit()

    fun clearHidden(context: Context): Boolean {
        val editor = prefs(context).edit()
        hidden(context).forEach { editor.remove(KEY_HIDDEN_PREFIX + it) }
        return editor.commit()
    }

    fun clearPinned(context: Context): Boolean =
        prefs(context).edit().remove(KEY_PINNED).commit()

    fun launchCounts(context: Context): Map<String, Int> =
        LaunchCounts.decode(prefs(context).getString(KEY_LAUNCH_COUNTS, ""))

    fun recordLaunch(context: Context, packageName: String): Boolean {
        val updated = LaunchCounts.record(launchCounts(context), packageName)
        return prefs(context).edit().putString(KEY_LAUNCH_COUNTS, LaunchCounts.encode(updated)).commit()
    }

    fun widgetOrder(context: Context): List<WidgetKind> =
        WidgetLayout.normalizeOrder(prefs(context).getString(KEY_WIDGET_ORDER, null))

    fun setWidgetOrder(context: Context, order: List<WidgetKind>): Boolean =
        prefs(context).edit().putString(KEY_WIDGET_ORDER, WidgetLayout.encodeOrder(order)).commit()

    fun disabledWidgets(context: Context): Set<WidgetKind> =
        WidgetLayout.normalizeDisabled(prefs(context).getString(KEY_WIDGET_DISABLED, null))

    fun setDisabledWidgets(context: Context, disabled: Set<WidgetKind>): Boolean =
        prefs(context).edit().putString(KEY_WIDGET_DISABLED, WidgetLayout.encodeDisabled(disabled)).commit()

    fun city(context: Context): WeatherCity? {
        val p = prefs(context)
        val name = p.getString(KEY_CITY_NAME, null)?.trim().orEmpty()
        val lat = p.getFloat(KEY_CITY_LAT, Float.NaN).toDouble()
        val lon = p.getFloat(KEY_CITY_LON, Float.NaN).toDouble()
        if (name.isEmpty() || !lat.isFinite() || !lon.isFinite()) return null
        if (lat !in -90.0..90.0 || lon !in -180.0..180.0) return null
        return WeatherCity(
            name = name,
            region = p.getString(KEY_CITY_REGION, "").orEmpty().trim(),
            country = p.getString(KEY_CITY_COUNTRY, "").orEmpty().trim(),
            latitude = lat,
            longitude = lon
        )
    }

    fun saveCity(context: Context, city: WeatherCity): Boolean =
        prefs(context).edit()
            .putString(KEY_CITY_NAME, city.name.trim())
            .putString(KEY_CITY_REGION, city.region.trim())
            .putString(KEY_CITY_COUNTRY, city.country.trim())
            .putFloat(KEY_CITY_LAT, city.latitude.toFloat())
            .putFloat(KEY_CITY_LON, city.longitude.toFloat())
            .remove(KEY_WEATHER)
            .commit()

    fun weather(context: Context): WeatherSnapshot? {
        val p = prefs(context)
        val city = city(context) ?: return null
        val updated = p.getLong(KEY_WEATHER + "_at", 0L)
        if (updated <= 0L) return null
        fun finite(key: String): Double = p.getFloat(KEY_WEATHER + "_" + key, Float.NaN).toDouble()
        val temp = finite("temp")
        val feels = finite("feels")
        val high = finite("high")
        val low = finite("low")
        val wind = finite("wind")
        if (!temp.isFinite() || !feels.isFinite() || !high.isFinite() || !low.isFinite() || !wind.isFinite()) return null
        if (temp !in -120.0..70.0 || wind !in 0.0..500.0) return null
        return WeatherSnapshot(
            cityName = city.displayName(),
            temperatureC = temp,
            feelsLikeC = feels,
            highC = high,
            lowC = low,
            windKmh = wind,
            humidity = p.getInt(KEY_WEATHER + "_humidity", 0).coerceIn(0, 100),
            weatherCode = p.getInt(KEY_WEATHER + "_code", -1),
            isDay = p.getBoolean(KEY_WEATHER + "_day", true),
            updatedAt = updated
        )
    }

    fun saveWeather(context: Context, snapshot: WeatherSnapshot): Boolean {
        val editor = prefs(context).edit()
        editor.putLong(KEY_WEATHER + "_at", snapshot.updatedAt)
        editor.putFloat(KEY_WEATHER + "_temp", snapshot.temperatureC.toFloat())
        editor.putFloat(KEY_WEATHER + "_feels", snapshot.feelsLikeC.toFloat())
        editor.putFloat(KEY_WEATHER + "_high", snapshot.highC.toFloat())
        editor.putFloat(KEY_WEATHER + "_low", snapshot.lowC.toFloat())
        editor.putFloat(KEY_WEATHER + "_wind", snapshot.windKmh.toFloat())
        editor.putInt(KEY_WEATHER + "_humidity", snapshot.humidity)
        editor.putInt(KEY_WEATHER + "_code", snapshot.weatherCode)
        editor.putBoolean(KEY_WEATHER + "_day", snapshot.isDay)
        return editor.commit()
    }

    /** Removes the chosen city and any cached forecast; returns true when persisted. */
    fun clearCity(context: Context): Boolean = prefs(context).edit()
        .remove(KEY_CITY_NAME).remove(KEY_CITY_REGION).remove(KEY_CITY_COUNTRY)
        .remove(KEY_CITY_LAT).remove(KEY_CITY_LON)
        .remove(KEY_WEATHER + "_at").remove(KEY_WEATHER + "_temp").remove(KEY_WEATHER + "_feels")
        .remove(KEY_WEATHER + "_high").remove(KEY_WEATHER + "_low").remove(KEY_WEATHER + "_wind")
        .remove(KEY_WEATHER + "_humidity").remove(KEY_WEATHER + "_code").remove(KEY_WEATHER + "_day")
        .commit()
}

/** Real host integrations used by the control panel and home widgets. No privileged action is faked. */
object NitroHostControls {
    private lateinit var appContext: Context
    private var initialized = false
    private var cameraId: String? = null
    var torchAvailable: Boolean = false
        private set
    var torchOn: Boolean = false
        private set
    private val listeners = CopyOnWriteArraySet<() -> Unit>()

    @Synchronized
    fun init(context: Context) {
        if (initialized) return
        appContext = context.applicationContext
        initialized = true
        val manager = appContext.getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return
        try {
            val id = manager.cameraIdList.firstOrNull { candidate ->
                manager.getCameraCharacteristics(candidate).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
            cameraId = id
            torchAvailable = id != null
            if (id != null) {
                manager.registerTorchCallback(object : CameraManager.TorchCallback() {
                    override fun onTorchModeChanged(callbackCameraId: String, enabled: Boolean) {
                        if (callbackCameraId == cameraId) {
                            torchOn = enabled
                            notifyTorch()
                        }
                    }

                    override fun onTorchModeUnavailable(callbackCameraId: String) {
                        if (callbackCameraId == cameraId) {
                            torchOn = false
                            notifyTorch()
                        }
                    }
                }, Handler(Looper.getMainLooper()))
            }
        } catch (_: Throwable) {
            torchAvailable = false
            torchOn = false
        }
    }

    private fun notifyTorch() {
        listeners.forEach { runCatching { it() } }
    }

    fun addTorchListener(listener: () -> Unit) {
        listeners.add(listener)
    }

    fun removeTorchListener(listener: () -> Unit) {
        listeners.remove(listener)
    }

    fun setTorch(on: Boolean): Result<Unit> {
        if (!initialized) return Result.failure(IllegalStateException("Host controls are not ready"))
        val id = cameraId ?: return Result.failure(IllegalStateException("This device has no flashlight"))
        if (!torchAvailable) return Result.failure(IllegalStateException("This device has no flashlight"))
        return runCatching {
            val manager = appContext.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            manager.setTorchMode(id, on)
        }
    }

    fun dndAccessGranted(context: Context): Boolean {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? android.app.NotificationManager
        return manager?.isNotificationPolicyAccessGranted == true
    }

    fun dndActive(context: Context): Boolean {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? android.app.NotificationManager
        return manager != null && manager.currentInterruptionFilter != android.app.NotificationManager.INTERRUPTION_FILTER_ALL
    }

    fun setDnd(context: Context, enable: Boolean): Result<Unit> {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? android.app.NotificationManager
            ?: return Result.failure(IllegalStateException("Notification controls are unavailable"))
        if (!manager.isNotificationPolicyAccessGranted) {
            return Result.failure(IllegalStateException("Notification access is needed"))
        }
        return runCatching {
            manager.setInterruptionFilter(
                if (enable) android.app.NotificationManager.INTERRUPTION_FILTER_PRIORITY
                else android.app.NotificationManager.INTERRUPTION_FILTER_ALL
            )
        }
    }

    fun openDndAccessSettings(context: Context): Result<Unit> = runCatching {
        context.startActivity(
            Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    fun openWifi(context: Context): Result<Unit> {
        val primary = if (Build.VERSION.SDK_INT >= 29) Intent(Settings.Panel.ACTION_WIFI)
        else Intent(Settings.ACTION_WIFI_SETTINGS)
        primary.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return launchWithFallback(context, primary, Settings.ACTION_WIFI_SETTINGS)
    }

    fun openBluetooth(context: Context): Result<Unit> =
        launchWithFallback(
            context,
            Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            Settings.ACTION_SETTINGS
        )

    fun openBatterySettings(context: Context): Result<Unit> =
        launchWithFallback(
            context,
            Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            Settings.ACTION_SETTINGS
        )

    fun openNetworkSettings(context: Context): Result<Unit> =
        launchWithFallback(
            context,
            Intent(Settings.ACTION_WIRELESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            Settings.ACTION_SETTINGS
        )

    fun openWriteSettings(context: Context): Result<Unit> = runCatching {
        val intent = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:${context.packageName}"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (intent.resolveActivity(context.packageManager) == null) {
            context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } else {
            context.startActivity(intent)
        }
    }

    fun canWriteSettings(context: Context): Boolean = runCatching { Settings.System.canWrite(context) }.getOrDefault(false)

    fun brightness(context: Context): Int = runCatching {
        Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 128)
    }.getOrDefault(128).coerceIn(0, 255)

    fun setBrightness(context: Context, value: Int): Result<Unit> {
        if (!canWriteSettings(context)) return Result.failure(IllegalStateException("System settings access is needed"))
        return runCatching {
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
            )
            Settings.System.putInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, value.coerceIn(0, 255))
        }
    }

    private fun launchWithFallback(context: Context, primary: Intent, fallbackAction: String): Result<Unit> = runCatching {
        if (primary.resolveActivity(context.packageManager) != null) {
            context.startActivity(primary)
        } else {
            context.startActivity(Intent(fallbackAction).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    fun isDefaultHome(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= 29) {
            val rm = context.getSystemService(Context.ROLE_SERVICE) as? RoleManager
            if (rm != null) return rm.isRoleHeld(RoleManager.ROLE_HOME)
        }
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val resolved = context.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        return resolved?.activityInfo?.packageName == context.packageName
    }

    fun isDefaultDialer(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= 29) {
            val rm = context.getSystemService(Context.ROLE_SERVICE) as? RoleManager
            if (rm != null) return rm.isRoleHeld(RoleManager.ROLE_DIALER)
        }
        val resolved = context.packageManager.resolveActivity(Intent(Intent.ACTION_DIAL), PackageManager.MATCH_DEFAULT_ONLY)
        return resolved?.activityInfo?.packageName == context.packageName
    }

    fun requestRole(activity: Activity, role: String): Result<Unit> = runCatching {
        if (Build.VERSION.SDK_INT >= 29) {
            val rm = activity.getSystemService(Context.ROLE_SERVICE) as? RoleManager
                ?: error("Role manager unavailable")
            if (!rm.isRoleAvailable(role)) error("This role is not available on this device")
            activity.startActivityForResult(rm.createRequestRoleIntent(role), 7001)
        } else {
            val action = if (role == RoleManager.ROLE_HOME) Settings.ACTION_HOME_SETTINGS else Settings.ACTION_SETTINGS
            activity.startActivity(Intent(action))
        }
    }
}
