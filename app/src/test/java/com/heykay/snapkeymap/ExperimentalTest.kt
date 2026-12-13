package com.heykay.snapkeymap

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExperimentalTest {
    private class Harness(triple: Boolean, tapHold: Boolean = false) {
        var now = 0L
        val gestures = mutableListOf<Gesture>()
        private val tasks = mutableMapOf<Runnable, Long>()
        val detector = GestureDetector(
            schedule = { task, delay -> tasks[task] = now + delay },
            cancel = { tasks.remove(it); Unit },
            holdMs = { 650L },
            doublePressWindowMs = { 350L },
            onGesture = gestures::add,
        ).apply {
            wantsDouble = true
            wantsTriple = triple
            wantsTapHold = tapHold
        }

        fun advanceTo(time: Long) {
            while (true) {
                val next = tasks.entries.minByOrNull { it.value } ?: break
                if (next.value > time) break
                now = next.value
                tasks.remove(next.key)
                next.key.run()
            }
            now = time
        }

        fun tap(time: Long) {
            advanceTo(time)
            detector.down()
            advanceTo(time + 50)
            detector.up()
        }
    }

    private val torch = SnapAction.Device(DeviceAction.FLASHLIGHT)
    private val camera = SnapAction.Device(DeviceAction.CAMERA)
    private val play = SnapAction.Device(DeviceAction.PLAY_PAUSE)
    private val lock = SnapAction.Device(DeviceAction.LOCK_SCREEN)

    @Test
    fun threeQuickPressesFireOnlyTriple() {
        val h = Harness(triple = true)
        h.tap(0); h.tap(200); h.tap(400)
        h.advanceTo(3000)
        assertEquals(listOf(Gesture.TRIPLE), h.gestures)
    }

    @Test
    fun twoPressesWaitOneWindowThenFireDouble() {
        val h = Harness(triple = true)
        h.tap(0); h.tap(200)
        h.advanceTo(250 + 349)
        assertTrue(h.gestures.isEmpty())
        h.advanceTo(250 + 350)
        assertEquals(listOf(Gesture.DOUBLE), h.gestures)
    }

    @Test
    fun withoutTripleDoubleStillFiresOnSecondPress() {
        val h = Harness(triple = false)
        h.tap(0)
        h.advanceTo(200)
        h.detector.down()
        assertEquals(listOf(Gesture.DOUBLE), h.gestures)
    }

    @Test
    fun tripleWorksAlongsideTapThenHold() {
        val h = Harness(triple = true, tapHold = true)
        h.tap(0); h.tap(200); h.tap(400)
        h.advanceTo(3000)
        assertEquals(listOf(Gesture.TRIPLE), h.gestures)

        val hold = Harness(triple = true, tapHold = true)
        hold.tap(0)
        hold.advanceTo(200)
        hold.detector.down()
        hold.advanceTo(900)
        assertEquals(listOf(Gesture.TAP_HOLD), hold.gestures)
    }

    @Test
    fun withExperimentalOffTripleAndExperimentalActionsDoNothing() {
        val config = Config(
            experimental = false,
            actions = mapOf(
                Gesture.SINGLE to SnapAction.Timer(5),
                Gesture.DOUBLE to torch,
                Gesture.TRIPLE to camera,
            ),
            exp = Experimental(appActions = mapOf("com.example.music" to mapOf(Gesture.DOUBLE to play))),
        )
        assertEquals(SnapAction.NoAction, config.resolveAction(Gesture.SINGLE, null, true, 0).action)
        assertEquals(torch, config.resolveAction(Gesture.DOUBLE, "com.example.music", false, 0).action)
        assertEquals(SnapAction.NoAction, config.resolveAction(Gesture.TRIPLE, null, true, 0).action)
        assertFalse(config.mayUse(Gesture.TRIPLE))
        assertFalse(config.mayUse(Gesture.SINGLE))
        assertEquals(Gesture.entries - Gesture.TRIPLE, config.shownGestures)
    }

    @Test
    fun screenOffThenAppThenScheduleThenNormal() {
        val night = Profile("Night", mapOf(Gesture.SINGLE to lock))
        val config = Config(
            experimental = true,
            actions = mapOf(Gesture.SINGLE to torch),
            exp = Experimental(
                appActions = mapOf("com.example.music" to mapOf(Gesture.SINGLE to play)),
                screenOffActions = mapOf(Gesture.SINGLE to camera),
                profiles = listOf(night),
                schedule = ProfileSchedule(enabled = true, profile = "Night", startMinute = 22 * 60, endMinute = 7 * 60),
            ),
        )
        val noon = 12 * 60
        val midnight = 0
        assertEquals(ResolvedAction(camera, ActionSource.SCREEN_OFF), config.resolveAction(Gesture.SINGLE, "com.example.music", false, noon))
        assertEquals(ResolvedAction(play, ActionSource.APP), config.resolveAction(Gesture.SINGLE, "com.example.music", true, midnight))
        assertEquals(ResolvedAction(lock, ActionSource.SCHEDULE), config.resolveAction(Gesture.SINGLE, "com.other", true, midnight))
        assertEquals(ResolvedAction(torch, ActionSource.NORMAL), config.resolveAction(Gesture.SINGLE, "com.other", true, noon))
        // The scheduled profile leaves DOUBLE unset, so at night it does nothing.
        assertEquals(SnapAction.NoAction, config.resolveAction(Gesture.DOUBLE, null, true, midnight).action)
    }

    @Test
    fun mayUseSeesAppAndScreenOffActions() {
        val config = Config(
            experimental = true,
            actions = mapOf(Gesture.SINGLE to torch),
            exp = Experimental(
                appActions = mapOf("com.example.music" to mapOf(Gesture.DOUBLE to play)),
                screenOffActions = mapOf(Gesture.LONG to camera),
            ),
        )
        assertTrue(config.mayUse(Gesture.DOUBLE))
        assertTrue(config.mayUse(Gesture.LONG))
        assertFalse(config.mayUse(Gesture.TRIPLE))
        assertTrue(config.copy(actions = config.actions + (Gesture.TRIPLE to camera)).mayUse(Gesture.TRIPLE))
    }

    @Test
    fun scheduleCoversDaytimeAndOvernightWindows() {
        val day = ProfileSchedule(enabled = true, startMinute = 9 * 60, endMinute = 17 * 60)
        assertTrue(day.covers(9 * 60))
        assertFalse(day.covers(17 * 60))
        assertFalse(day.covers(8 * 60 + 59))
        val night = ProfileSchedule(enabled = true, startMinute = 22 * 60, endMinute = 7 * 60)
        assertTrue(night.covers(23 * 60))
        assertTrue(night.covers(0))
        assertTrue(night.covers(6 * 60 + 59))
        assertFalse(night.covers(7 * 60))
        assertFalse(night.copy(enabled = false).covers(23 * 60))
        assertFalse(ProfileSchedule(enabled = true, startMinute = 60, endMinute = 60).covers(60))
    }

    @Test
    fun profilesSaveSwitchKeepEditsCycleAndDelete() {
        var config = Config(experimental = true, actions = mapOf(Gesture.SINGLE to torch))
        config = config.saveProfile("  Work  ")
        assertEquals("Work", config.exp.activeProfile)
        config = config.copy(actions = mapOf(Gesture.SINGLE to camera)).saveProfile("Driving")
        config = config.switchProfile("Work")
        assertEquals(torch, config.action(Gesture.SINGLE))
        // An edit while Work is active is kept in Work when switching away.
        config = config.copy(actions = mapOf(Gesture.SINGLE to lock)).switchProfile("Driving")
        assertEquals(camera, config.action(Gesture.SINGLE))
        assertEquals(lock, config.exp.profiles.first { it.name == "Work" }.actions[Gesture.SINGLE])
        assertEquals("Work", config.nextProfileName())
        config = config.copy(exp = config.exp.copy(schedule = ProfileSchedule(enabled = true, profile = "Driving")))
        config = config.deleteProfile("Driving")
        assertNull(config.exp.activeProfile)
        assertFalse(config.exp.schedule.enabled)
        assertEquals(listOf("Work"), config.exp.profiles.map { it.name })
        assertEquals(config, config.switchProfile("Missing"))
        assertNull(Config().nextProfileName())
    }

    @Test
    fun withActionSetsAndRemovesOverrides() {
        val app = PickTarget.App("com.example.music", "Music")
        var config = Config(experimental = true).withAction(app, Gesture.SINGLE, play)
        assertEquals(mapOf(Gesture.SINGLE to play), config.exp.appActions["com.example.music"])
        config = config.withAction(app, Gesture.SINGLE, null)
        assertTrue(config.exp.appActions.isEmpty())
        config = config.withAction(PickTarget.ScreenOff, Gesture.LONG, camera)
        assertEquals(camera, config.exp.screenOffActions[Gesture.LONG])
        config = config.withAction(PickTarget.Normal, Gesture.TRIPLE, torch)
        assertEquals(torch, config.action(Gesture.TRIPLE))
    }

    @Test
    fun newActionsRoundTripAndBadOnesLoadAsNothing() {
        listOf(SnapAction.TaskerTask("Lights on"), SnapAction.ToggleApp("com.example.app", "Example"), SnapAction.Timer(25),
            SnapAction.Device(DeviceAction.STOPWATCH)).forEach {
            assertEquals(it, SnapAction.fromJson(it.toJson()))
            assertTrue(it.isExperimental)
        }
        assertFalse(torch.isExperimental)
        assertNull(SnapAction.fromJson("""{"type":"timer","minutes":0}"""))
        assertNull(SnapAction.fromJson("""{"type":"timer","minutes":100000}"""))
        assertNull(SnapAction.fromJson("""{"type":"tasker","task":"   "}"""))
        assertNull(SnapAction.fromJson("""{"type":"toggleApp","package":"../evil","name":"x"}"""))
    }

    @Test
    fun experimentalSettingsSurviveReloadAndBackup() {
        val exp = Experimental(
            appActions = mapOf("com.example.music" to mapOf(Gesture.DOUBLE to play)),
            screenOffActions = mapOf(Gesture.SINGLE to camera),
            gestureHaptics = true,
            profiles = listOf(Profile("Work", mapOf(Gesture.SINGLE to SnapAction.TaskerTask("Focus")))),
            activeProfile = "Work",
            schedule = ProfileSchedule(true, "Work", 9 * 60, 17 * 60),
        )
        val prefs = FakePreferences(mapOf("setup_complete" to true))
        ConfigStore(prefs) { false }.update { it.copy(experimental = true, exp = exp, actions = it.actions + (Gesture.TRIPLE to camera)) }
        val reloaded = ConfigStore(prefs) { false }.config.value
        assertTrue(reloaded.experimental)
        assertEquals(exp, reloaded.exp)
        assertEquals(camera, reloaded.action(Gesture.TRIPLE))

        val restored = (parseBackup(backupToJson(reloaded)) as BackupResult.Ok).backup.applyTo(Config())
        assertTrue(restored.experimental)
        assertEquals(exp, restored.exp)
        assertEquals(camera, restored.action(Gesture.TRIPLE))
    }

    @Test
    fun backupWithoutExperimentalRestoresItOff() {
        val json = JSONObject(backupToJson(Config(experimental = true)))
        json.remove("experimentalOn"); json.remove("experimental")
        val backup = (parseBackup(json.toString()) as BackupResult.Ok).backup
        assertFalse(backup.experimental)
        assertEquals(Experimental(), backup.exp)
    }

    @Test
    fun strictBackupRejectsBadExperimentalData() {
        fun withExp(change: (JSONObject) -> Unit): String {
            val json = JSONObject(backupToJson(Config()))
            change(json.getJSONObject("experimental"))
            return json.toString()
        }
        listOf(
            withExp { it.put("appActions", JSONObject().put("not a package", JSONObject())) },
            withExp { it.put("screenOffActions", JSONObject().put("SINGLE", JSONObject().put("type", "link").put("url", "javascript:x"))) },
            withExp { it.put("profiles", JSONArray(listOf(JSONObject().put("name", "x".repeat(MAX_PROFILE_NAME + 1))))) },
            withExp { it.put("profiles", JSONArray((0..MAX_PROFILES).map { i -> JSONObject().put("name", "P$i") })) },
            withExp { it.getJSONObject("schedule").put("startMinute", 24 * 60) },
            withExp { it.getJSONObject("schedule").put("endMinute", "seven") },
        ).forEach { assertTrue(it, parseBackup(it) is BackupResult.Error) }
    }

    @Test
    fun savedExperimentalDataKeepsWhatItCan() {
        val json = experimentalToJson(Experimental(profiles = listOf(Profile("Ok", emptyMap()))))
            .put("appActions", JSONObject().put("bad name", JSONObject()))
            .put("activeProfile", "Gone")
        val loaded = experimentalFromJson(json, strict = false)
        assertTrue(loaded.appActions.isEmpty())
        assertNull(loaded.activeProfile)
        assertEquals(listOf("Ok"), loaded.profiles.map { it.name })
        assertEquals(Experimental(), experimentalFromJson(null, strict = false))
    }

    @Test
    fun stopwatchAndHapticsFormats() {
        assertEquals("0:00.0", formatStopwatch(0))
        assertEquals("1:05.3", formatStopwatch(65_340))
        assertEquals("1:00:00.0", formatStopwatch(3_600_000))
        assertEquals(3, gestureVibrationTimings(Gesture.TRIPLE).count { it == 30L })
        assertEquals(1, gestureVibrationTimings(Gesture.SINGLE).count { it == 30L })
        Gesture.entries.forEach { assertTrue(gestureVibrationTimings(it).size % 2 == 0) }
    }
}
