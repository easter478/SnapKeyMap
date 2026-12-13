package com.heykay.snapkeymap

import org.json.JSONArray
import org.json.JSONObject

enum class Gesture(val title: String) {
    SINGLE("Press"),
    DOUBLE("Double press"),
    LONG("Press & hold"),
    TAP_HOLD("Tap, then hold"),
    /** Experimental. Shown and used only while experimental features are on. */
    TRIPLE("Triple press"),
}

enum class Section(val title: String) {
    PHONE("Phone"),
    SCREEN("Screen & navigation"),
    MEDIA("Music & video"),
    OPEN("Open"),
}

/** Built-in things the key can do. [needsService] actions go through the accessibility service. */
enum class DeviceAction(
    val label: String,
    val section: Section,
    val needsService: Boolean = false,
    /** Shown in the picker only while experimental features are on. */
    val experimental: Boolean = false,
) {
    FLASHLIGHT("Flashlight on / off", Section.PHONE),
    DO_NOT_DISTURB("Do Not Disturb on / off", Section.PHONE),
    SCREENSHOT("Take a screenshot", Section.SCREEN, needsService = true),
    CIRCLE_TO_SEARCH("Circle to Search", Section.SCREEN),
    LOCK_SCREEN("Lock the screen", Section.SCREEN, needsService = true),
    NOTIFICATIONS("Show notifications", Section.SCREEN, needsService = true),
    QUICK_SETTINGS("Show quick settings", Section.SCREEN, needsService = true),
    RECENT_APPS("Recent apps", Section.SCREEN, needsService = true),
    HOME("Go to home screen", Section.SCREEN, needsService = true),
    BACK("Go back", Section.SCREEN, needsService = true),
    POWER_MENU("Power menu", Section.SCREEN, needsService = true),
    STOPWATCH("Stopwatch start / stop", Section.PHONE, experimental = true),
    PLAY_PAUSE("Play / pause", Section.MEDIA),
    NEXT_TRACK("Next track", Section.MEDIA),
    PREVIOUS_TRACK("Previous track", Section.MEDIA),
    MEDIA_VOLUME_UP("Media volume up", Section.MEDIA),
    MEDIA_VOLUME_DOWN("Media volume down", Section.MEDIA),
    MEDIA_MUTE("Mute / unmute media", Section.MEDIA),
    VOLUME_PANEL("Show volume slider", Section.MEDIA),
    CAMERA("Camera", Section.OPEN),
    VIDEO_CAMERA("Video camera", Section.OPEN),
    ASSISTANT("Voice assistant", Section.OPEN),
    WIFI_PANEL("Wi-Fi panel", Section.OPEN),
    BLUETOOTH_SETTINGS("Bluetooth settings", Section.OPEN),
    NFC_PANEL("NFC panel", Section.OPEN),
    INTERNET_PANEL("Internet / mobile data panel", Section.OPEN),
}

enum class RingerMode(val label: String) { RING("Ring"), VIBRATE("Vibrate"), SILENT("Silent") }

private val LINK_SCHEME = Regex("""^([a-zA-Z][a-zA-Z0-9+.-]*):.*""", RegexOption.DOT_MATCHES_ALL)

/** Schemes that run code or reach files or other apps' hidden screens instead of opening a link. */
private val BLOCKED_LINK_SCHEMES = setOf("javascript", "vbscript", "file", "data", "intent", "android-app", "jar")

/** The scheme of [url] in lower case, or null if it has none. */
internal fun linkScheme(url: String): String? = LINK_SCHEME.matchEntire(url.trim())?.groupValues?.get(1)?.lowercase()

/** True if [url] has a scheme and opening it can't run code, read files or start a hidden screen. */
internal fun isSafeLink(url: String): Boolean {
    val trimmed = url.trim()
    if (trimmed.length > MAX_LINK_LENGTH || trimmed.any { it.isISOControl() }) return false
    val scheme = linkScheme(trimmed) ?: return false
    return scheme !in BLOCKED_LINK_SCHEMES
}

internal const val MAX_LINK_LENGTH = 2048
internal const val MAX_TASK_NAME = 100
internal const val MAX_TIMER_MINUTES = 24 * 60

/** Actions that place a call without the dialer. The app has no call permission, and a backup must not add one. */
internal val DIRECT_CALL_ACTIONS = setOf(
    "android.intent.action.CALL",
    "android.intent.action.CALL_PRIVILEGED",
    "android.intent.action.CALL_EMERGENCY",
)

/**
 * A quick check on a stored shortcut URI before the Android parser sees it. It rejects shortcuts that
 * point back into SnapKey Map, set a selector, or place a call directly. [ActionRunner] checks the parsed intent again.
 */
internal fun isSafeShortcutUri(uri: String, ownPackage: String = APP_PACKAGE): Boolean {
    if (uri.length > MAX_SHORTCUT_URI_LENGTH) return false
    val fields = uri.substringAfter("#Intent;", "").split(';')
    if (fields.any { it.startsWith("SEL") }) return false
    val action = fields.firstOrNull { it.startsWith("action=") }?.removePrefix("action=")
    if (action != null && decodeUriField(action) in DIRECT_CALL_ACTIONS) return false
    val pkg = fields.firstOrNull { it.startsWith("package=") }?.removePrefix("package=")?.let(::decodeUriField)
    val component = fields.firstOrNull { it.startsWith("component=") }?.removePrefix("component=")?.let(::decodeUriField)
    if (pkg == ownPackage || component?.substringBefore('/') == ownPackage) return false
    return true
}

internal const val MAX_SHORTCUT_URI_LENGTH = 8192
internal const val APP_PACKAGE = "com.heykay.snapkeymap"

/** Intent.toUri percent-encodes values; decode the few characters a package or action can hold. */
private fun decodeUriField(value: String): String =
    runCatching { java.net.URLDecoder.decode(value.replace("+", "%2B"), "UTF-8") }.getOrDefault(value)

sealed interface SnapAction {
    data object NoAction : SnapAction
    data class OpenApp(val packageName: String, val appName: String) : SnapAction
    /** An app shortcut (direct dial, a Tasker task, a Maps route...) stored as an intent URI. */
    data class OpenShortcut(val intentUri: String, val name: String) : SnapAction
    data class OpenLink(val url: String) : SnapAction
    data class CallContact(val number: String, val name: String) : SnapAction
    data class Device(val action: DeviceAction) : SnapAction
    /** Experimental. Runs a Tasker task by name. Tasker must allow external access. */
    data class TaskerTask(val task: String) : SnapAction
    /** Experimental. Opens the app, or goes back to the previous app if it's already open. */
    data class ToggleApp(val packageName: String, val appName: String) : SnapAction
    /** Experimental. Starts a countdown in the phone's clock app. */
    data class Timer(val minutes: Int) : SnapAction {
        init {
            require(minutes in 1..MAX_TIMER_MINUTES)
        }
    }
    data class Ringer(val modes: List<RingerMode>) : SnapAction {
        init {
            require(modes.size in 2..3 && modes.distinct().size == modes.size)
        }

        fun nextMode(current: RingerMode?, allowSilent: Boolean = true): RingerMode {
            val index = (modes.indexOf(current) + 1) % modes.size
            val next = modes[index]
            return if (next == RingerMode.SILENT && !allowSilent) modes[(index + 1) % modes.size] else next
        }
    }

    val label: String
        get() = when (this) {
            NoAction -> "Do nothing"
            is OpenApp -> "Open $appName"
            is OpenShortcut -> name
            is OpenLink -> "Open $url"
            is CallContact -> "Call $name"
            is Device -> action.label
            is Ringer -> modes.joinToString(" → ") { it.label }
            is TaskerTask -> "Tasker: $task"
            is ToggleApp -> "Open / leave $appName"
            is Timer -> "Timer: $minutes min"
        }

    /** True for actions that only experimental features offer. */
    val isExperimental: Boolean
        get() = this is TaskerTask || this is ToggleApp || this is Timer || (this is Device && action.experimental)

    /** [label] for TalkBack, which reads "→" aloud as "right arrow". */
    val spokenLabel: String
        get() = if (this is Ringer) modes.joinToString(", then ") { it.label } else label

    fun toJson(): String {
        val json = JSONObject()
        when (this) {
            NoAction -> json.put("type", "none")
            is OpenApp -> json.put("type", "app").put("package", packageName).put("name", appName)
            is OpenShortcut -> json.put("type", "shortcut").put("uri", intentUri).put("name", name)
            is OpenLink -> json.put("type", "link").put("url", url)
            is CallContact -> json.put("type", "contact").put("number", number).put("name", name)
            is Device -> json.put("type", "device").put("action", action.name)
            is Ringer -> json.put("type", "ringer").put("modes", JSONArray(modes.map { it.name }))
            is TaskerTask -> json.put("type", "tasker").put("task", task)
            is ToggleApp -> json.put("type", "toggleApp").put("package", packageName).put("name", appName)
            is Timer -> json.put("type", "timer").put("minutes", minutes)
        }
        return json.toString()
    }

    companion object {
        fun fromJson(text: String?): SnapAction? {
            if (text == null) return null
            return runCatching {
                val json = JSONObject(text)
                when (json.getString("type")) {
                    "none" -> NoAction
                    "app" -> OpenApp(json.getString("package"), json.getString("name"))
                    "shortcut" -> json.getString("uri").takeIf { isSafeShortcutUri(it) }
                        ?.let { OpenShortcut(it, json.getString("name")) }
                    "link" -> json.getString("url").takeIf(::isSafeLink)?.let { OpenLink(it.trim()) }
                    "contact" -> CallContact(json.getString("number"), json.getString("name"))
                    "device" -> when (val name = json.getString("action")) {
                        "RINGER_CYCLE" -> Ringer(RingerMode.entries.toList())
                        // Android 13+ ignores the split screen global action, so the action was removed.
                        "SPLIT_SCREEN" -> NoAction
                        else -> Device(DeviceAction.valueOf(name))
                    }
                    "ringer" -> {
                        val modes = json.getJSONArray("modes")
                        Ringer(List(modes.length()) { RingerMode.valueOf(modes.getString(it)) })
                    }
                    "tasker" -> json.getString("task").trim().takeIf { it.isNotEmpty() && it.length <= MAX_TASK_NAME }
                        ?.let(::TaskerTask)
                    "toggleApp" -> json.getString("package").takeIf(::isPackageName)
                        ?.let { ToggleApp(it, json.getString("name")) }
                    "timer" -> Timer(json.getInt("minutes"))
                    else -> null
                }
            }.getOrNull()
        }
    }
}
