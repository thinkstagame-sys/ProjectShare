package com.projecthub.ui

import android.content.Intent
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.projecthub.data.GateDecision
import com.projecthub.data.LeanTag
import com.projecthub.data.Phase
import com.projecthub.data.Priority
import com.projecthub.data.Project
import com.projecthub.data.Risk
import com.projecthub.data.Task
import com.projecthub.data.TaskStatus
import com.projecthub.data.Template
import com.projecthub.data.normalized
import com.projecthub.data.score
import com.projecthub.data.today
import com.projecthub.data.withStatus
import kotlin.math.roundToInt

@Composable
fun ProjectDialog(initial: Project?, onDismiss: () -> Unit, onSave: (Project) -> Unit) {
    val s = LocalStrings.current
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var owner by remember { mutableStateOf(initial?.owner ?: "") }
    var desc by remember { mutableStateOf(initial?.description ?: "") }
    var template by remember { mutableStateOf(initial?.template ?: Template.HYBRID) }
    var start by remember { mutableStateOf(initial?.startDate ?: today()) }
    var end by remember { mutableStateOf(initial?.endDate ?: (today() + 180)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) s.newProjectTitle else s.editProjectTitle) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name, onValueChange = { name = it },
                    label = { Text(s.projectName) }, singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = owner, onValueChange = { owner = it },
                    label = { Text(s.projectManager) }, singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = desc, onValueChange = { desc = it },
                    label = { Text(s.descriptionScope) }, minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                if (initial == null) {
                    DropdownField(
                        label = s.template,
                        value = s.template(template),
                        options = Template.entries.map { s.template(it) }
                    ) { template = Template.entries[it] }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DateField(s.start, start, { start = it; if (end < start) end = start }, Modifier.weight(1f))
                    DateField(s.end, end, { end = it; if (end < start) start = end }, Modifier.weight(1f))
                }
            }
        },
        confirmButton = {
            Button(enabled = name.isNotBlank(), onClick = {
                val base = initial ?: Project(name = "", startDate = start, endDate = end)
                onSave(
                    base.copy(
                        name = name.trim(), owner = owner.trim(), description = desc.trim(),
                        template = template, startDate = start, endDate = end
                    )
                )
            }) { Text(s.save) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(s.cancel) } }
    )
}

@Composable
fun TaskDialog(
    initial: Task,
    phases: List<Phase>,
    people: List<String>,
    isNew: Boolean,
    onDismiss: () -> Unit,
    onSave: (Task) -> Unit,
    onDelete: () -> Unit
) {
    val s = LocalStrings.current
    var t by remember { mutableStateOf(initial) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isNew) s.newTask else s.editTask) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = t.title, onValueChange = { t = t.copy(title = it) },
                    label = { Text(s.taskTitle) }, modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = t.assignee, onValueChange = { t = t.copy(assignee = it) },
                    label = { Text(s.responsible) }, singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (people.isNotEmpty()) {
                    Row(
                        Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        people.forEach { p ->
                            AssistChip(onClick = { t = t.copy(assignee = p) }, label = { Text(p) })
                        }
                    }
                }
                DropdownField(
                    label = s.phase,
                    value = phases.firstOrNull { it.id == t.phaseId }?.name ?: "-",
                    options = phases.map { it.name }
                ) { t = t.copy(phaseId = phases[it].id) }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DateField(s.start, t.startDate, {
                        t = t.copy(startDate = it, dueDate = maxOf(t.dueDate, it))
                    }, Modifier.weight(1f))
                    DateField(s.due, t.dueDate, {
                        t = t.copy(dueDate = it, startDate = minOf(t.startDate, it))
                    }, Modifier.weight(1f))
                }
                Text(s.priorityLabel, style = MaterialTheme.typography.labelMedium)
                ChipRow(Priority.entries, t.priority, { s.priority(it) }) { t = t.copy(priority = it) }
                Text(s.statusLabel, style = MaterialTheme.typography.labelMedium)
                ChipRow(TaskStatus.entries, t.status, { s.status(it) }) { t = t.withStatus(it) }
                Text(s.completion(t.progress), style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = t.progress.toFloat(),
                    onValueChange = { t = t.copy(progress = (it / 5f).roundToInt() * 5).normalized() },
                    valueRange = 0f..100f,
                    steps = 19
                )
                DropdownField(
                    label = s.leanTagLabel,
                    value = s.lean(t.leanTag),
                    options = LeanTag.entries.map { s.lean(it) }
                ) { t = t.copy(leanTag = LeanTag.entries[it]) }
                OutlinedTextField(
                    value = t.notes, onValueChange = { t = t.copy(notes = it) },
                    label = { Text(s.notes) }, minLines = 2, modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(enabled = t.title.isNotBlank(), onClick = {
                onSave(t.copy(title = t.title.trim(), assignee = t.assignee.trim()).normalized())
            }) { Text(s.save) }
        },
        dismissButton = {
            Row {
                if (!isNew) TextButton(onClick = onDelete) { Text(s.delete) }
                TextButton(onClick = onDismiss) { Text(s.cancel) }
            }
        }
    )
}

@Composable
fun GateDialog(
    phase: Phase,
    isNew: Boolean,
    progress: Int,
    canDelete: Boolean,
    onDismiss: () -> Unit,
    onSave: (Phase) -> Unit,
    onDelete: () -> Unit
) {
    val s = LocalStrings.current
    var p by remember { mutableStateOf(phase) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isNew) s.newPhase else s.gateReview) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = p.name, onValueChange = { p = p.copy(name = it) },
                    label = { Text(s.phaseName) }, modifier = Modifier.fillMaxWidth()
                )
                if (!isNew) {
                    Text(s.phaseCompletion(progress), style = MaterialTheme.typography.bodyMedium)
                    if (progress < 100) {
                        Text(
                            s.notComplete,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Text(s.gateDecision, style = MaterialTheme.typography.labelMedium)
                    ChipRow(GateDecision.entries, p.decision, { s.decision(it) }) { p = p.copy(decision = it) }
                    OutlinedTextField(
                        value = p.gateNote, onValueChange = { p = p.copy(gateNote = it) },
                        label = { Text(s.reviewNotes) }, minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(enabled = p.name.isNotBlank(), onClick = { onSave(p.copy(name = p.name.trim())) }) {
                Text(s.save)
            }
        },
        dismissButton = {
            Row {
                if (canDelete && !isNew) TextButton(onClick = onDelete) { Text(s.deletePhase) }
                TextButton(onClick = onDismiss) { Text(s.cancel) }
            }
        }
    )
}

@Composable
fun RiskDialog(
    initial: Risk,
    isNew: Boolean,
    onDismiss: () -> Unit,
    onSave: (Risk) -> Unit,
    onDelete: () -> Unit
) {
    val s = LocalStrings.current
    var r by remember { mutableStateOf(initial) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isNew) s.newRisk else s.editRisk) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = r.description, onValueChange = { r = r.copy(description = it) },
                    label = { Text(s.riskDescription) }, minLines = 2, modifier = Modifier.fillMaxWidth()
                )
                Text(s.probability(r.probability), style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = r.probability.toFloat(),
                    onValueChange = { r = r.copy(probability = it.roundToInt()) },
                    valueRange = 1f..5f, steps = 3
                )
                Text(s.impact(r.impact), style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = r.impact.toFloat(),
                    onValueChange = { r = r.copy(impact = it.roundToInt()) },
                    valueRange = 1f..5f, steps = 3
                )
                Text(s.riskScore(r.score), style = MaterialTheme.typography.bodyMedium)
                OutlinedTextField(
                    value = r.owner, onValueChange = { r = r.copy(owner = it) },
                    label = { Text(s.riskOwner) }, singleLine = true, modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = r.mitigation, onValueChange = { r = r.copy(mitigation = it) },
                    label = { Text(s.mitigation) }, minLines = 2, modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(enabled = r.description.isNotBlank(), onClick = {
                onSave(r.copy(description = r.description.trim(), owner = r.owner.trim()))
            }) { Text(s.save) }
        },
        dismissButton = {
            Row {
                if (!isNew) TextButton(onClick = onDelete) { Text(s.delete) }
                TextButton(onClick = onDismiss) { Text(s.cancel) }
            }
        }
    )
}

@Composable
fun JoinDialog(available: Boolean, onDismiss: () -> Unit, onJoin: (String) -> Boolean) {
    val s = LocalStrings.current
    val context = LocalContext.current
    var code by remember { mutableStateOf("") }

    fun scan() {
        val options = GmsBarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
            .build()
        GmsBarcodeScanning.getClient(context, options).startScan()
            .addOnSuccessListener { barcode ->
                val raw = barcode.rawValue
                if (raw != null && onJoin(raw)) onDismiss()
            }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(s.joinTitle) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (!available) {
                    Text(s.syncNotConfigured, style = MaterialTheme.typography.bodyMedium)
                } else {
                    Button(onClick = { scan() }, modifier = Modifier.fillMaxWidth()) { Text(s.scanQr) }
                    OutlinedTextField(
                        value = code, onValueChange = { code = it },
                        label = { Text(s.pasteCode) }, singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            if (available) {
                Button(enabled = code.isNotBlank(), onClick = { if (onJoin(code)) onDismiss() }) { Text(s.join) }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(s.cancel) } }
    )
}

@Composable
fun ShareDialog(project: Project, available: Boolean, onDismiss: () -> Unit) {
    val s = LocalStrings.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val code = "projecthub:${project.id}"

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(s.shareTitle) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!available) {
                    Text(s.syncNotConfigured, style = MaterialTheme.typography.bodyMedium)
                } else {
                    val bitmap = remember(code) { qrBitmap(code) }
                    Surface(shape = RoundedCornerShape(16.dp), color = Color.White, shadowElevation = 4.dp) {
                        Image(
                            bitmap = bitmap.asImageBitmap(),
                            contentDescription = "QR",
                            filterQuality = FilterQuality.None,
                            modifier = Modifier.padding(10.dp).size(240.dp)
                        )
                    }
                    Text(s.shareBody, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { clipboard.setText(AnnotatedString(code)) }) { Text(s.copyCode) }
                        Button(onClick = {
                            val send = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, code)
                            }
                            context.startActivity(Intent.createChooser(send, null))
                        }) { Text(s.shareCode) }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(s.close) } }
    )
}
