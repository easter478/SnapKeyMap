package com.heykay.snapkeymap

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SecurityHardeningTest {
    @Test
    fun ordinaryLinksAndAppLinksAreAllowed() {
        listOf(
            "https://example.com/path?q=1",
            "http://192.168.1.2:8080/",
            "spotify:",
            "sms:+15551234567?body=On my way",
            "geo:0,0?q=coffee",
            "  https://padded.example  ",
        ).forEach { assertTrue(it, isSafeLink(it)) }
    }

    @Test
    fun linksThatRunCodeOrReachFilesAreBlocked() {
        listOf(
            "javascript:alert(1)",
            "JavaScript:alert(1)",
            "file:///sdcard/secret.txt",
            "data:text/html,<script>alert(1)</script>",
            "intent:#Intent;component=com.heykay.snapkeymap/.ui.AccessActivity;end",
            "android-app://com.example/https/host",
            "no scheme here",
            "",
            "https://example.com/\nX-Injected: 1",
            "https://" + "a".repeat(MAX_LINK_LENGTH),
        ).forEach { assertFalse(it, isSafeLink(it)) }
    }

    @Test
    fun shortcutsIntoSnapKeyMapOrWithSelectorsOrDirectCallsAreBlocked() {
        listOf(
            "intent:#Intent;component=com.heykay.snapkeymap/.ui.AccessActivity;end",
            "intent:#Intent;component=com.heykay.snapkeymap/com.heykay.snapkeymap.ui.ConsentActivity;end",
            "intent:#Intent;package=com.heykay.snapkeymap;end",
            "intent:#Intent;package=com%2Eheykay%2Esnapkeymap;end",
            "intent:#Intent;action=android.intent.action.CALL;end",
            "tel:123#Intent;action=android.intent.action.CALL_PRIVILEGED;end",
            "intent:#Intent;action=android.intent.action.VIEW;SEL;component=com.heykay.snapkeymap/.ui.AccessActivity;end",
            "intent:#Intent;action=x;S.pad=" + "a".repeat(MAX_SHORTCUT_URI_LENGTH) + ";end",
        ).forEach { assertFalse(it, isSafeShortcutUri(it)) }
    }

    @Test
    fun ordinaryShortcutsAreAllowed() {
        listOf(
            "intent:#Intent;action=example;end",
            "intent:#Intent;action=net.dinglisch.android.tasker.ACTION_TASK;S.task_name=Lights;end",
            "tel:123#Intent;action=android.intent.action.DIAL;end",
            "intent:#Intent;component=com.example.app/.Main;end",
        ).forEach { assertTrue(it, isSafeShortcutUri(it)) }
    }

    @Test
    fun storedUnsafeActionsLoadAsNothing() {
        assertNull(SnapAction.fromJson(SnapAction.OpenLink("javascript:alert(1)").toJson()))
        assertNull(SnapAction.fromJson(
            SnapAction.OpenShortcut("intent:#Intent;package=com.heykay.snapkeymap;end", "Sneaky").toJson(),
        ))
        assertEquals(
            SnapAction.OpenLink("https://example.com"),
            SnapAction.fromJson(SnapAction.OpenLink("https://example.com").toJson()),
        )
    }

    @Test
    fun backupWithUnsafeShortcutOrLinkIsRejected() {
        val base = JSONObject(backupToJson(Config()))
        listOf(
            JSONObject().put("type", "shortcut")
                .put("uri", "intent:#Intent;component=com.heykay.snapkeymap/.ui.AccessActivity;S.need=SERVICE;end")
                .put("name", "Looks harmless"),
            JSONObject().put("type", "link").put("url", "javascript:alert(1)"),
        ).forEach { action ->
            val json = JSONObject(base.toString()).put("actions", JSONObject().put("SINGLE", action))
            assertTrue(parseBackup(json.toString()) is BackupResult.Error)
        }
    }

    @Test
    fun backupReleaseGapAndPausedAppsAreBounded() {
        fun withKey(gap: Long): String {
            val json = JSONObject(backupToJson(Config()))
            json.getJSONObject("key").put("releaseGapMs", gap)
            return json.toString()
        }
        assertTrue(parseBackup(withKey(Long.MAX_VALUE)) is BackupResult.Error)
        assertTrue(parseBackup(withKey(-5)) is BackupResult.Error)
        assertTrue(parseBackup(withKey(300)) is BackupResult.Ok)

        val tooMany = JSONObject(backupToJson(Config()))
            .put("pausedApps", JSONArray((0..MAX_PAUSED_APPS).map { "com.example.app$it" }))
        assertTrue(parseBackup(tooMany.toString()) is BackupResult.Error)
        val notAPackage = JSONObject(backupToJson(Config())).put("pausedApps", JSONArray(listOf("../../etc")))
        assertTrue(parseBackup(notAPackage.toString()) is BackupResult.Error)
    }

    @Test
    fun storedReleaseGapIsClampedOnLoadAndUpdate() {
        val prefs = FakePreferences(mapOf("setup_complete" to true, "release_gap" to Long.MAX_VALUE))
        val store = ConfigStore(prefs) { false }
        assertEquals(RELEASE_GAP_RANGE.last, store.config.value.releaseGapMs)
        store.update { it.copy(releaseGapMs = -1) }
        assertEquals(RELEASE_GAP_RANGE.first, store.config.value.releaseGapMs)
    }

    @Test
    fun newThemeChoicesSurviveAReloadAndUnknownNamesFallBack() {
        val prefs = FakePreferences(mapOf("setup_complete" to true))
        ConfigStore(prefs) { false }.update {
            it.copy(themeColors = ThemeColors.TEAL, shapeStyle = ShapeStyle.SQUARE, cardStyle = CardStyle.ELEVATED, themeFont = ThemeFont.MONO)
        }
        val reloaded = ConfigStore(prefs) { false }.config.value
        assertEquals(ThemeColors.TEAL, reloaded.themeColors)
        assertEquals(ShapeStyle.SQUARE, reloaded.shapeStyle)
        assertEquals(CardStyle.ELEVATED, reloaded.cardStyle)
        assertEquals(ThemeFont.MONO, reloaded.themeFont)

        val odd = FakePreferences(mapOf("setup_complete" to true, "shape_style" to "BLOB", "card_style" to "x", "theme_font" to "Comic"))
        val fallback = ConfigStore(odd) { false }.config.value
        assertEquals(ShapeStyle.ROUNDED, fallback.shapeStyle)
        assertEquals(CardStyle.FILLED, fallback.cardStyle)
        assertEquals(ThemeFont.SYSTEM, fallback.themeFont)
    }

    @Test
    fun olderBackupsWithoutNewThemeFieldsRestoreDefaults() {
        val json = JSONObject(backupToJson(Config(shapeStyle = ShapeStyle.CUT)))
        json.remove("shapeStyle"); json.remove("cardStyle"); json.remove("themeFont")
        val restored = (parseBackup(json.toString()) as BackupResult.Ok).backup
        assertEquals(ShapeStyle.ROUNDED, restored.shapeStyle)
        assertEquals(CardStyle.FILLED, restored.cardStyle)
        assertEquals(ThemeFont.SYSTEM, restored.themeFont)

        val unknown = JSONObject(backupToJson(Config())).put("shapeStyle", "HEXAGON")
        assertEquals(ShapeStyle.ROUNDED, (parseBackup(unknown.toString()) as BackupResult.Ok).backup.shapeStyle)
        assertTrue(parseBackup(JSONObject(backupToJson(Config())).put("cardStyle", 3).toString()) is BackupResult.Error)
    }
}
