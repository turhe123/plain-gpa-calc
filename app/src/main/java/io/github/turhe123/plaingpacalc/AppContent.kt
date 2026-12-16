package io.github.turhe123.plaingpacalc

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.io.File

private const val NO_DIALOG = 0
private const val COURSE_DIALOG = 1
private const val SEMESTER_DIALOG = 2
private const val DELETE_DIALOG = 3

@Composable
fun AppContent(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val file = remember { File(context.filesDir, "gpa_state.txt") }
    var state by remember { mutableStateOf(Gpa.decode(runCatching { file.readText() }.getOrNull())) }
    LaunchedEffect(state) { runCatching { file.writeText(Gpa.encode(state)) } }

    var onSemesters by rememberSaveable { mutableStateOf(false) }
    var dialog by rememberSaveable { mutableStateOf(NO_DIALOG) }
    var editId by rememberSaveable { mutableLongStateOf(-1L) }
    BackHandler(enabled = onSemesters) { onSemesters = false }

    val semester = Gpa.current(state)
    Column(modifier.imePadding().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (onSemesters) {
            SemestersScreen(
                state = state,
                onBack = { onSemesters = false },
                onSelect = { state = Gpa.select(state, it) },
                onNew = { dialog = SEMESTER_DIALOG },
                onDelete = { dialog = DELETE_DIALOG },
            )
        } else {
            MainScreen(
                semester = semester,
                onAdd = { editId = -1L; dialog = COURSE_DIALOG },
                onEdit = { editId = it; dialog = COURSE_DIALOG },
                onSemesters = { onSemesters = true },
            )
        }
    }

    val close = { dialog = NO_DIALOG }
    when (dialog) {
        COURSE_DIALOG -> CourseDialog(
            existing = semester.courses.firstOrNull { it.id == editId },
            onSave = { name, grade, credits ->
                state = Gpa.saveCourse(state, editId.takeIf { it >= 0 }, name, grade, credits)
                close()
            },
            onDelete = { state = Gpa.deleteCourse(state, editId); close() },
            onCancel = close,
        )
        SEMESTER_DIALOG -> NameDialog(
            onCreate = { state = Gpa.addSemester(state, it); close() },
            onCancel = close,
        )
        DELETE_DIALOG -> AlertDialog(
            onDismissRequest = close,
            title = { Text("Delete ${semester.name}?") },
            text = { Text("This removes the semester and all its courses. It cannot be undone.") },
            confirmButton = {
                TextButton(onClick = { state = Gpa.deleteSemester(state, semester.id); close() }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = close) { Text("Cancel") } },
        )
    }
}

@Composable
private fun MainScreen(
    semester: Semester,
    onAdd: () -> Unit,
    onEdit: (Long) -> Unit,
    onSemesters: () -> Unit,
) {
    Text(
        "GPA ${Gpa.format(Gpa.gpa(semester.courses))}",
        style = MaterialTheme.typography.displayMedium,
        maxLines = 1,
    )
    Text(
        semester.name,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Button(onClick = onAdd, modifier = Modifier.heightIn(min = 48.dp)) { Text("Add Course") }
        OutlinedButton(onClick = onSemesters, modifier = Modifier.heightIn(min = 48.dp)) { Text("Semesters") }
    }
    if (semester.courses.isEmpty()) {
        Text("No courses yet. Tap Add Course.", style = MaterialTheme.typography.bodyLarge)
        Text(
            "Add each course with its grade and credits to see your GPA on a 4.0 scale.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    } else {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(semester.courses, key = { it.id }) { c ->
                Card(Modifier.fillMaxWidth().clickable { onEdit(c.id) }) {
                    Row(
                        Modifier.padding(16.dp).heightIn(min = 32.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            c.name,
                            Modifier.weight(1f),
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text("${c.grade} · ${creditsText(c.credits)} cr", maxLines = 1)
                    }
                }
            }
        }
    }
}

private fun creditsText(v: Double): String = if (v == Math.floor(v)) v.toInt().toString() else v.toString()

@Composable
private fun ColumnScope.SemestersScreen(
    state: GpaState,
    onBack: () -> Unit,
    onSelect: (Long) -> Unit,
    onNew: () -> Unit,
    onDelete: () -> Unit,
) {
    Text("Overall GPA ${Gpa.format(Gpa.overall(state.semesters))}", style = MaterialTheme.typography.headlineLarge, maxLines = 1)
    Text(
        "Tap a semester to work on it. Overall GPA counts every course in every semester.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = onNew, modifier = Modifier.heightIn(min = 48.dp)) { Text("New Semester") }
        OutlinedButton(onClick = onBack, modifier = Modifier.heightIn(min = 48.dp)) { Text("Back to courses") }
    }
    LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(state.semesters, key = { it.id }) { s ->
            val selected = s.id == state.selectedId
            Card(Modifier.fillMaxWidth().clickable { onSelect(s.id) }) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(s.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (selected) Text("Current semester", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    }
                    Text("GPA ${Gpa.format(Gpa.gpa(s.courses))}", maxLines = 1)
                }
            }
        }
    }
    HorizontalDivider()
    TextButton(onClick = onDelete, modifier = Modifier.heightIn(min = 48.dp)) { Text("Delete Semester") }
}

@Composable
private fun CourseDialog(
    existing: Course?,
    onSave: (String, String, Double) -> Unit,
    onDelete: () -> Unit,
    onCancel: () -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(existing?.name ?: "") }
    var credits by rememberSaveable { mutableStateOf(existing?.let { creditsText(it.credits) } ?: "") }
    var grade by rememberSaveable { mutableStateOf(existing?.grade ?: Gpa.GRADES.first()) }
    var menu by remember { mutableStateOf(false) }
    val parsed = Gpa.parseCredits(credits)
    FormDialog(
        onDismiss = onCancel,
        title = if (existing == null) "Add Course" else "Edit Course",
        content = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Course name") },
                    singleLine = true,
                    supportingText = { Text("Optional. Left empty, it is named Course and a number.") },
                )
                OutlinedTextField(
                    value = credits,
                    onValueChange = { credits = it.take(8) },
                    label = { Text("Credits") },
                    singleLine = true,
                    isError = parsed == null && credits.isNotEmpty(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    supportingText = {
                        val t = credits.toDoubleOrNull()
                        Text(
                            when {
                                parsed != null || credits.isEmpty() -> "Credit hours from 0.5 to 20, such as 3 or 1.5."
                                t != null && t > Gpa.MAX_CREDITS -> "Credits can be at most 20"
                                else -> "Enter credits above 0"
                            },
                        )
                    },
                )
                Box {
                    OutlinedButton(onClick = { menu = true }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Grade: $grade") }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        Gpa.GRADES.forEach { g ->
                            DropdownMenuItem(text = { Text(g) }, onClick = { grade = g; menu = false })
                        }
                    }
                }
        },
        buttons = {
            if (existing != null) TextButton(onClick = onDelete) { Text("Delete") }
            TextButton(onClick = onCancel) { Text("Cancel") }
            TextButton(onClick = { parsed?.let { onSave(name, grade, it) } }, enabled = parsed != null) { Text("Save") }
        },
    )
}

@Composable
private fun NameDialog(onCreate: (String) -> Unit, onCancel: () -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    FormDialog(
        onDismiss = onCancel,
        title = "New Semester",
        content = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Semester name") },
                singleLine = true,
                supportingText = { Text("For example Fall 2025. Left empty, it is numbered.") },
            )
        },
        buttons = {
            TextButton(onClick = onCancel) { Text("Cancel") }
            TextButton(onClick = { onCreate(name) }) { Text("Create") }
        },
    )
}

/**
 * A dialog pinned to the top of the screen and padded above the on-screen keyboard,
 * so its buttons are never hidden behind (or replaced by taps on) keyboard keys.
 */
@Composable
private fun FormDialog(
    onDismiss: () -> Unit,
    title: String,
    content: @Composable ColumnScope.() -> Unit,
    buttons: @Composable RowScope.() -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Box(
            Modifier.fillMaxSize().systemBarsPadding().imePadding().padding(16.dp),
            contentAlignment = Alignment.TopCenter,
        ) {
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.widthIn(max = 560.dp),
            ) {
                Column(
                    Modifier.verticalScroll(rememberScrollState()).padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(title, style = MaterialTheme.typography.headlineSmall)
                    content()
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically,
                        content = buttons,
                    )
                }
            }
        }
    }
}
