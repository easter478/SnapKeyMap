package com.heykay.snapkeymap

import org.json.JSONArray
import org.json.JSONObject

/** A named set of gesture actions, such as Work or Driving. */
data class Profile(val name: String, val actions: Map<Gesture, SnapAction>)

/** Uses [profile]'s actions between [startMinute] and [endMinute] (minutes after midnight). It may cross midnight. */
data class ProfileSchedule(
    val enabled: Boolean = false,
    val profile: String = "",
    val startMinute: Int = 22 * 60,
    val endMinute: Int = 7 * 60,
) {
    fun covers(minuteOfDay: Int): Boolean = when {
        !enabled || startMinute == endMinute -> false
        startMinute < endMinute -> minuteOfDay in startMinute until endMinute
        else -> minuteOfDay >= startMinute || minuteOfDay < endMinute
    }
}

/** Settings used only while Experimental features are on. Off, the app behaves exactly as before. */
data class Experimental(
    /** Per-app actions: package name → gesture → action. They win over the normal actions in that app. */
    val appActions: Map<String, Map<Gesture, SnapAction>> = emptyMap(),
    /** Actions used while the screen is off, when the phone reports the key at all. */
    val screenOffActions: Map<Gesture, SnapAction> = emptyMap(),
    /** A different vibration for each gesture, so you can feel which one fired. */
    val gestureHaptics: Boolean = false,
    val profiles: List<Profile> = emptyList(),
    /** The profile whose actions are the normal actions now, or null if none was picked. */
    val activeProfile: String? = null,
    val schedule: ProfileSchedule = ProfileSchedule(),
)

/** Which action the picker sets: the normal one, one app's own, or the screen-off one. */
sealed interface PickTarget {
    data object Normal : PickTarget
    data class App(val packageName: String, val appName: String) : PickTarget
    data object ScreenOff : PickTarget
}

/** Sets [gesture]'s action for [target]. A null [action] removes an app or screen-off action. */
internal fun Config.withAction(target: PickTarget, gesture: Gesture, action: SnapAction?): Config = when (target) {
    PickTarget.Normal -> copy(actions = actions + (gesture to (action ?: SnapAction.NoAction)))
    is PickTarget.App -> {
        val forApp = (exp.appActions[target.packageName].orEmpty() - gesture).let {
            if (action == null) it else it + (gesture to action)
        }
        val all = if (forApp.isEmpty()) exp.appActions - target.packageName else exp.appActions + (target.packageName to forApp)
        copy(exp = exp.copy(appActions = all))
    }
    PickTarget.ScreenOff -> copy(exp = exp.copy(
        screenOffActions = (exp.screenOffActions - gesture).let { if (action == null) it else it + (gesture to action) },
    ))
}

internal const val MAX_PROFILES = 10
internal const val MAX_APP_OVERRIDES = 100
internal const val MAX_PROFILE_NAME = 30

/** Where a gesture's action came from, for the history page. */
enum class ActionSource(val label: String) { NORMAL("Normal"), APP("App action"), SCREEN_OFF("Screen off"), SCHEDULE("Schedule") }

data class ResolvedAction(val action: SnapAction, val source: ActionSource)

/**
 * The action to run for [gesture]. Without experimental features this is just the normal action, and triple
 * press does nothing. With them, the first match wins: screen-off action, then the app's own action, then a
 * scheduled profile, then the normal action.
 */
internal fun Config.resolveAction(gesture: Gesture, foreground: String?, screenOn: Boolean, minuteOfDay: Int): ResolvedAction {
    if (!experimental) {
        // Experimental actions and triple press stay saved but do nothing while the switch is off.
        val normal = action(gesture).takeUnless { gesture == Gesture.TRIPLE || it.isExperimental } ?: SnapAction.NoAction
        return ResolvedAction(normal, ActionSource.NORMAL)
    }
    if (!screenOn) exp.screenOffActions[gesture]?.let { return ResolvedAction(it, ActionSource.SCREEN_OFF) }
    foreground?.let { exp.appActions[it]?.get(gesture) }?.let { return ResolvedAction(it, ActionSource.APP) }
    if (exp.schedule.covers(minuteOfDay)) {
        exp.profiles.firstOrNull { it.name == exp.schedule.profile }?.let {
            return ResolvedAction(it.actions[gesture] ?: SnapAction.NoAction, ActionSource.SCHEDULE)
        }
    }
    return ResolvedAction(action(gesture), ActionSource.NORMAL)
}

/** True if [gesture] could run anything, so the detector should wait for it. */
internal fun Config.mayUse(gesture: Gesture): Boolean {
    if (!experimental) return resolveAction(gesture, null, true, 0).action != SnapAction.NoAction
    if (action(gesture) != SnapAction.NoAction) return true
    if (exp.screenOffActions[gesture].let { it != null && it != SnapAction.NoAction }) return true
    if (exp.appActions.values.any { it[gesture].let { a -> a != null && a != SnapAction.NoAction } }) return true
    if (exp.schedule.enabled) {
        exp.profiles.firstOrNull { it.name == exp.schedule.profile }?.let {
            if (it.actions[gesture].let { a -> a != null && a != SnapAction.NoAction }) return true
        }
    }
    return false
}

/** The gestures shown on the home screen: triple press only with experimental features on. */
val Config.shownGestures: List<Gesture>
    get() = if (experimental) Gesture.entries else Gesture.entries - Gesture.TRIPLE

/** Saves the current actions as profile [name], replacing one with that name. */
internal fun Config.saveProfile(name: String): Config {
    val clean = name.trim().take(MAX_PROFILE_NAME)
    require(clean.isNotEmpty())
    val others = exp.profiles.filter { it.name != clean }
    require(others.size < MAX_PROFILES)
    return copy(exp = exp.copy(profiles = others + Profile(clean, actions), activeProfile = clean))
}

/** Makes [name]'s actions the normal actions, first keeping any edits in the profile that was active. */
internal fun Config.switchProfile(name: String): Config {
    val target = exp.profiles.firstOrNull { it.name == name } ?: return this
    val kept = exp.profiles.map { if (it.name == exp.activeProfile) it.copy(actions = actions) else it }
    return copy(
        actions = target.actions,
        exp = exp.copy(profiles = kept, activeProfile = name),
    )
}

/** The profile after the active one, wrapping around, or null with no profiles. */
internal fun Config.nextProfileName(): String? {
    val names = exp.profiles.map { it.name }
    if (names.isEmpty()) return null
    val index = names.indexOf(exp.activeProfile)
    return names[(index + 1) % names.size]
}

internal fun Config.deleteProfile(name: String): Config = copy(
    exp = exp.copy(
        profiles = exp.profiles.filter { it.name != name },
        activeProfile = exp.activeProfile.takeIf { it != name },
        schedule = if (exp.schedule.profile == name) exp.schedule.copy(enabled = false) else exp.schedule,
    ),
)

private fun actionsToJson(actions: Map<Gesture, SnapAction>): JSONObject = JSONObject().apply {
    actions.forEach { (gesture, action) -> put(gesture.name, JSONObject(action.toJson())) }
}

private fun actionsFromJson(json: JSONObject?, strict: Boolean): Map<Gesture, SnapAction> {
    if (json == null) return emptyMap()
    return json.keys().asSequence().mapNotNull { key ->
        val gesture = Gesture.entries.firstOrNull { it.name == key }
        val action = json.optJSONObject(key)?.let { SnapAction.fromJson(it.toString()) }
        if (strict) {
            requireNotNull(gesture) { "Unknown gesture: $key." }
            requireNotNull(action) { "Invalid experimental action for $key." }
        }
        if (gesture == null || action == null) null else gesture to action
    }.toMap()
}

internal fun experimentalToJson(exp: Experimental): JSONObject = JSONObject().apply {
    put("appActions", JSONObject().apply { exp.appActions.forEach { (pkg, actions) -> put(pkg, actionsToJson(actions)) } })
    put("screenOffActions", actionsToJson(exp.screenOffActions))
    put("gestureHaptics", exp.gestureHaptics)
    put("profiles", JSONArray(exp.profiles.map { JSONObject().put("name", it.name).put("actions", actionsToJson(it.actions)) }))
    put("activeProfile", exp.activeProfile ?: JSONObject.NULL)
    put("schedule", JSONObject()
        .put("enabled", exp.schedule.enabled)
        .put("profile", exp.schedule.profile)
        .put("startMinute", exp.schedule.startMinute)
        .put("endMinute", exp.schedule.endMinute))
}

/**
 * Reads experimental settings. [strict] (backups) rejects anything odd with an IllegalArgumentException;
 * otherwise (saved settings) it keeps what it can.
 */
internal fun experimentalFromJson(json: JSONObject?, strict: Boolean): Experimental {
    if (json == null) return Experimental()
    val apps = json.optJSONObject("appActions")
    val appActions = apps?.keys()?.asSequence()?.mapNotNull { pkg ->
        if (!isPackageName(pkg)) {
            require(!strict) { "An app action has an invalid package name." }
            null
        } else pkg to actionsFromJson(apps.optJSONObject(pkg), strict)
    }?.filter { it.second.isNotEmpty() }?.toMap().orEmpty()
    require(!strict || appActions.size <= MAX_APP_OVERRIDES) { "The backup has too many app actions." }
    val profilesJson = json.optJSONArray("profiles") ?: JSONArray()
    val profiles = (0 until profilesJson.length()).mapNotNull { i ->
        val p = profilesJson.optJSONObject(i)
        val name = p?.optString("name").orEmpty().trim()
        if (p == null || name.isEmpty() || name.length > MAX_PROFILE_NAME) {
            require(!strict) { "A profile has no name or a name that is too long." }
            null
        } else Profile(name, actionsFromJson(p.optJSONObject("actions"), strict))
    }.distinctBy { it.name }
    require(!strict || profiles.size <= MAX_PROFILES) { "The backup has too many profiles." }
    val s = json.optJSONObject("schedule")
    fun minute(key: String, default: Int): Int {
        val value = s?.opt(key)
        if (value !is Int) {
            require(!strict || value == null) { "The schedule time $key must be a whole number." }
            return default
        }
        require(!strict || value in 0 until 24 * 60) { "The schedule time $key is out of range." }
        return value.coerceIn(0, 24 * 60 - 1)
    }
    val schedule = ProfileSchedule(
        enabled = s?.optBoolean("enabled", false) ?: false,
        profile = s?.optString("profile").orEmpty(),
        startMinute = minute("startMinute", 22 * 60),
        endMinute = minute("endMinute", 7 * 60),
    )
    val active = json.opt("activeProfile").let { if (it is String && profiles.any { p -> p.name == it }) it else null }
    return Experimental(
        appActions = appActions.entries.take(MAX_APP_OVERRIDES).associate { it.key to it.value },
        screenOffActions = actionsFromJson(json.optJSONObject("screenOffActions"), strict),
        gestureHaptics = json.optBoolean("gestureHaptics", false),
        profiles = profiles.take(MAX_PROFILES),
        activeProfile = active,
        schedule = schedule,
    )
}
