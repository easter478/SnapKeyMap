package com.heykay.snapkeymap.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.ScreenLockPortrait
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.heykay.snapkeymap.Gesture
import com.heykay.snapkeymap.MAX_PROFILES
import com.heykay.snapkeymap.MAX_PROFILE_NAME
import com.heykay.snapkeymap.SnapAction
import com.heykay.snapkeymap.SnapEngine
import com.heykay.snapkeymap.deleteProfile
import com.heykay.snapkeymap.saveProfile
import com.heykay.snapkeymap.shownGestures
import com.heykay.snapkeymap.switchProfile
import java.text.DateFormat
import java.util.Date
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun ExperimentalScreen(
    onDone: () -> Unit,
    onPickApp: (Gesture, String, String) -> Unit,
    onPickScreenOff: (Gesture) -> Unit,
    onPickNormal: (Gesture) -> Unit,
) {
    val context = LocalContext.current
    val config by SnapEngine.store.config.collectAsStateWithLifecycle()
    val activity by SnapEngine.activity.collectAsStateWithLifecycle()
    val apps by produceState<List<AppEntry>?>(null) {
        value = withContext(Dispatchers.IO) { loadLauncherApps(context.packageManager, context.packageName) }
    }
    val labels = apps.orEmpty().associate { it.packageName to it.label }
    var addApp by rememberSaveable { mutableStateOf(false) }
    var gestureFor by rememberSaveable { mutableStateOf<String?>(null) } // package waiting for a gesture choice
    var newProfile by rememberSaveable { mutableStateOf(false) }
    var pickScheduleProfile by rememberSaveable { mutableStateOf(false) }
    var editTime by rememberSaveable { mutableStateOf<String?>(null) } // "start" or "end"

    SnapScaffold(title = "Experimental", onBack = onDone) { padding ->
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(padding)
                .padding(horizontal = 16.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            NoteCard(
                icon = Icons.Rounded.Science,
                title = "Try these with care",
                body = "These features are new and haven't been tested on every phone. " +
                    "Turn off Experimental features on the home screen and they all stop.",
            )

            SectionHeader("Triple press")
            SettingsCard {
                ExpRow(
                    title = Gesture.TRIPLE.title,
                    subtitle = config.action(Gesture.TRIPLE).label +
                        " · a double press waits a moment longer for a third press",
                    icon = gestureIcon(Gesture.TRIPLE),
                ) { onPickNormal(Gesture.TRIPLE) }
            }

            SectionHeader("Feel")
            SettingsCard {
                ListItem(
                    modifier = Modifier.toggleable(
                        value = config.exp.gestureHaptics,
                        role = Role.Switch,
                        onValueChange = { on -> SnapEngine.store.update { it.copy(exp = it.exp.copy(gestureHaptics = on)) } },
                    ),
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    leadingContent = { Icon(Icons.Rounded.Vibration, contentDescription = null) },
                    headlineContent = { Text("Vibration for each gesture") },
                    supportingContent = { Text("One tap per press, a long buzz for a hold, so you can feel which one fired.") },
                    trailingContent = { Switch(checked = config.exp.gestureHaptics, onCheckedChange = null) },
                )
            }

            SectionHeader("When the screen is off")
            SettingsCard {
                config.shownGestures.forEachIndexed { index, gesture ->
                    if (index > 0) HorizontalDivider()
                    ExpRow(
                        title = gesture.title,
                        subtitle = config.exp.screenOffActions[gesture]?.label ?: "Normal action",
                        icon = Icons.Rounded.ScreenLockPortrait,
                    ) { onPickScreenOff(gesture) }
                }
            }
            Text(
                "Some phones don't report the key while the screen is off.",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(horizontal = 4.dp),
            )

            SectionHeader("Actions for one app")
            SettingsCard {
                config.exp.appActions.entries.sortedBy { labels[it.key] ?: it.key }.forEach { (pkg, actions) ->
                    val label = labels[pkg] ?: pkg
                    ListItem(
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        leadingContent = {
                            apps?.firstOrNull { it.packageName == pkg }?.let { AppIcon(it.component) }
                        },
                        headlineContent = { Text(label) },
                        supportingContent = { Text("${actions.size} gesture${if (actions.size == 1) "" else "s"} changed") },
                        trailingContent = {
                            Row {
                                IconButton(onClick = { gestureFor = pkg }) {
                                    Icon(Icons.Rounded.Add, contentDescription = "Change another gesture in $label")
                                }
                                IconButton(onClick = {
                                    SnapEngine.store.update { it.copy(exp = it.exp.copy(appActions = it.exp.appActions - pkg)) }
                                }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Remove $label's actions")
                                }
                            }
                        },
                    )
                    actions.entries.sortedBy { it.key.ordinal }.forEach { (gesture, action) ->
                        ExpRow(title = gesture.title, subtitle = action.label, indent = true) { onPickApp(gesture, pkg, label) }
                    }
                    HorizontalDivider()
                }
                ExpRow(
                    title = "Add an app…",
                    subtitle = "Give the key a different job in one app, like play/pause in your music app",
                    icon = Icons.Rounded.Add,
                ) { addApp = true }
            }

            SectionHeader("Profiles")
            SettingsCard {
                config.exp.profiles.forEachIndexed { index, profile ->
                    if (index > 0) HorizontalDivider()
                    val active = profile.name == config.exp.activeProfile
                    ListItem(
                        modifier = Modifier.selectable(selected = active, role = Role.RadioButton) {
                            SnapEngine.store.update { it.switchProfile(profile.name) }
                        },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        leadingContent = { RadioButton(selected = active, onClick = null) },
                        headlineContent = { Text(profile.name) },
                        supportingContent = {
                            Text(
                                profile.actions.filterValues { it != SnapAction.NoAction }.entries
                                    .joinToString(" · ") { "${it.key.title}: ${it.value.label}" }.ifEmpty { "Nothing assigned" },
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        trailingContent = {
                            IconButton(onClick = { SnapEngine.store.update { it.deleteProfile(profile.name) } }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete ${profile.name}")
                            }
                        },
                    )
                }
                if (config.exp.profiles.isNotEmpty()) HorizontalDivider()
                ExpRow(
                    title = "Save current actions as a profile…",
                    subtitle = if (config.exp.profiles.size >= MAX_PROFILES) "You have the most profiles ($MAX_PROFILES)"
                        else "For example Work, Driving or Night",
                    icon = Icons.Rounded.Add,
                ) { newProfile = true }
            }
            NoteCard(
                icon = Icons.Rounded.Widgets,
                title = "Profile widget",
                body = "Long-press your home screen, choose Widgets and add SnapKey Map profile. Tap it to switch to the next profile.",
            )

            SectionHeader("Schedule")
            SettingsCard {
                val schedule = config.exp.schedule
                val profileOk = config.exp.profiles.any { it.name == schedule.profile }
                ListItem(
                    modifier = Modifier.toggleable(
                        value = schedule.enabled,
                        enabled = profileOk,
                        role = Role.Switch,
                        onValueChange = { on ->
                            SnapEngine.store.update { it.copy(exp = it.exp.copy(schedule = it.exp.schedule.copy(enabled = on))) }
                        },
                    ),
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    leadingContent = { Icon(Icons.Rounded.Bedtime, contentDescription = null) },
                    headlineContent = { Text("Use a profile at set times") },
                    supportingContent = {
                        Text(if (profileOk) "Between the times below, the key uses ${schedule.profile}."
                            else "Save a profile first, then pick it below.")
                    },
                    trailingContent = { Switch(checked = schedule.enabled && profileOk, onCheckedChange = null, enabled = profileOk) },
                )
                HorizontalDivider()
                ExpRow(
                    title = "Profile",
                    subtitle = schedule.profile.ifEmpty { "None picked" },
                    enabled = config.exp.profiles.isNotEmpty(),
                ) { pickScheduleProfile = true }
                HorizontalDivider()
                ExpRow(title = "From", subtitle = formatMinute(schedule.startMinute)) { editTime = "start" }
                HorizontalDivider()
                ExpRow(title = "Until", subtitle = formatMinute(schedule.endMinute)) { editTime = "end" }
            }

            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                SectionHeader("History", Modifier.weight(1f))
                if (activity.isNotEmpty()) TextButton(onClick = SnapEngine::clearActivity) { Text("Clear") }
            }
            SettingsCard {
                if (activity.isEmpty()) {
                    ListItem(
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        leadingContent = { Icon(Icons.Rounded.History, contentDescription = null) },
                        headlineContent = { Text("No presses yet") },
                        supportingContent = { Text("The last 50 presses show here until the app closes.") },
                    )
                } else {
                    val counts = activity.groupingBy { it.gesture }.eachCount()
                    Text(
                        counts.entries.sortedBy { it.key.ordinal }.joinToString(" · ") { "${it.key.title} ${it.value}" },
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(16.dp),
                    )
                    val time = DateFormat.getTimeInstance(DateFormat.MEDIUM)
                    activity.asReversed().forEach { entry ->
                        HorizontalDivider()
                        ListItem(
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            leadingContent = { Icon(gestureIcon(entry.gesture), contentDescription = null) },
                            headlineContent = { Text("${entry.gesture.title} · ${time.format(Date(entry.wallTimeMs))}") },
                            supportingContent = {
                                Text(
                                    listOfNotNull(
                                        entry.actionLabel.ifEmpty { null },
                                        entry.source?.label,
                                        entry.app?.let { labels[it] ?: it },
                                    ).joinToString(" · "),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                        )
                    }
                }
            }
        }
    }

    if (addApp) {
        AppChooserDialog(apps = apps, onDismiss = { addApp = false }) { entry ->
            addApp = false
            gestureFor = entry.packageName
        }
    }
    gestureFor?.let { pkg ->
        val label = labels[pkg] ?: pkg
        GestureChooserDialog(
            title = "Which gesture in $label?",
            gestures = config.shownGestures,
            onDismiss = { gestureFor = null },
        ) { gesture ->
            gestureFor = null
            onPickApp(gesture, pkg, label)
        }
    }
    if (newProfile) {
        var name by rememberSaveable { mutableStateOf(config.exp.activeProfile.orEmpty()) }
        val clean = name.trim()
        val replacing = config.exp.profiles.any { it.name == clean }
        SnapDialog(
            onDismissRequest = { newProfile = false },
            title = "Save as a profile",
            confirm = DialogAction(if (replacing) "Replace" else "Save") {
                SnapEngine.store.update { it.saveProfile(clean) }
                newProfile = false
            },
            confirmEnabled = clean.isNotEmpty() && clean.length <= MAX_PROFILE_NAME &&
                (replacing || config.exp.profiles.size < MAX_PROFILES),
            dismiss = DialogAction("Cancel") { newProfile = false },
            body = "Saves what each gesture does now. Switching profiles later swaps them in.",
        ) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(MAX_PROFILE_NAME) },
                label = { Text("Profile name") },
                singleLine = true,
            )
        }
    }
    if (pickScheduleProfile) {
        SnapDialog(
            onDismissRequest = { pickScheduleProfile = false },
            title = "Profile for the schedule",
            confirm = DialogAction("Done") { pickScheduleProfile = false },
        ) {
            config.exp.profiles.forEach { profile ->
                val selected = profile.name == config.exp.schedule.profile
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 48.dp).selectable(selected = selected, role = Role.RadioButton) {
                        SnapEngine.store.update { it.copy(exp = it.exp.copy(schedule = it.exp.schedule.copy(profile = profile.name))) }
                    },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    RadioButton(selected = selected, onClick = null)
                    Text(profile.name)
                }
            }
        }
    }
    editTime?.let { which ->
        val minute = if (which == "start") config.exp.schedule.startMinute else config.exp.schedule.endMinute
        TimeDialog(
            title = if (which == "start") "From" else "Until",
            minute = minute,
            onDismiss = { editTime = null },
        ) { chosen ->
            SnapEngine.store.update {
                val s = it.exp.schedule
                it.copy(exp = it.exp.copy(schedule = if (which == "start") s.copy(startMinute = chosen) else s.copy(endMinute = chosen)))
            }
            editTime = null
        }
    }
}

@Composable
private fun ExpRow(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    indent: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    ListItem(
        modifier = Modifier.clickable(enabled = enabled, onClick = onClick).padding(start = if (indent) 40.dp else 0.dp),
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        leadingContent = icon?.let { { Icon(it, contentDescription = null) } },
        headlineContent = { Text(title) },
        supportingContent = { Text(subtitle, maxLines = 2, overflow = TextOverflow.Ellipsis) },
        trailingContent = { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null) },
    )
}

@Composable
private fun AppChooserDialog(apps: List<AppEntry>?, onDismiss: () -> Unit, onPick: (AppEntry) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    SnapDialog(
        onDismissRequest = onDismiss,
        title = "Pick an app",
        confirm = DialogAction("Cancel", onDismiss),
    ) {
        OutlinedTextField(value = query, onValueChange = { query = it }, label = { Text("Search") }, singleLine = true)
        val shown = apps.orEmpty().filter { query.isBlank() || it.label.contains(query.trim(), ignoreCase = true) }
        if (apps == null) Text("Loading apps…")
        shown.take(60).forEach { entry ->
            Row(
                Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { onPick(entry) },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AppIcon(entry.component)
                Text(entry.label)
            }
        }
    }
}

@Composable
private fun GestureChooserDialog(title: String, gestures: List<Gesture>, onDismiss: () -> Unit, onPick: (Gesture) -> Unit) {
    SnapDialog(onDismissRequest = onDismiss, title = title, confirm = DialogAction("Cancel", onDismiss)) {
        gestures.forEach { gesture ->
            Row(
                Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { onPick(gesture) },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(gestureIcon(gesture), contentDescription = null)
                Text(gesture.title)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimeDialog(title: String, minute: Int, onDismiss: () -> Unit, onPick: (Int) -> Unit) {
    val state = rememberTimePickerState(initialHour = minute / 60, initialMinute = minute % 60)
    SnapDialog(
        onDismissRequest = onDismiss,
        title = title,
        confirm = DialogAction("Save") { onPick(state.hour * 60 + state.minute) },
        dismiss = DialogAction("Cancel", onDismiss),
    ) {
        TimePicker(state = state)
    }
}

internal fun formatMinute(minute: Int): String = "%02d:%02d".format(minute / 60, minute % 60)
