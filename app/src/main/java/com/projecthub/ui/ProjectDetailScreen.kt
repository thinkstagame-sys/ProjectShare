package com.projecthub.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.projecthub.MainViewModel
import com.projecthub.data.GateDecision
import com.projecthub.data.Phase
import com.projecthub.data.Project
import com.projecthub.data.Risk
import com.projecthub.data.Task
import com.projecthub.data.TaskStatus
import com.projecthub.data.avgProgress
import com.projecthub.data.currentGate
import com.projecthub.data.isOverdue
import com.projecthub.data.score
import com.projecthub.data.today

private const val WIP_LIMIT = 5

@Composable
fun ProjectDetailScreen(
    project: Project,
    phases: List<Phase>,
    tasks: List<Task>,
    risks: List<Risk>,
    syncing: Boolean,
    vm: MainViewModel,
    onBack: () -> Unit
) {
    val s = LocalStrings.current
    var shareDialog by remember { mutableStateOf(false) }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var editProject by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var taskDialog by remember { mutableStateOf<Task?>(null) }
    var gateDialog by remember { mutableStateOf<Phase?>(null) }
    var riskDialog by remember { mutableStateOf<Risk?>(null) }

    val sortedPhases = phases.sortedBy { it.orderIndex }
    val people = tasks.map { it.assignee.trim() }.filter { it.isNotBlank() }.distinct().sorted()
    val late = tasks.count { it.isOverdue() }

    fun newTask(): Task {
        val ph = sortedPhases.firstOrNull { it.decision != GateDecision.GO } ?: sortedPhases.firstOrNull()
        return Task(
            projectId = project.id, phaseId = ph?.id ?: "", title = "",
            startDate = today(), dueDate = today() + 7
        )
    }

    AppBackground {
    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            if (tab <= 2) {
                FloatingActionButton(
                    onClick = {
                        when (tab) {
                            2 -> riskDialog = Risk(projectId = project.id, description = "")
                            else -> if (sortedPhases.isNotEmpty()) taskDialog = newTask()
                        }
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) { Icon(Icons.Default.Add, contentDescription = s.add) }
            }
        }
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize()) {
            GradientHeader {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = s.back, tint = Color.White)
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            project.name,
                            color = Color.White,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "${s.date(project.startDate)} → ${s.date(project.endDate)}" +
                                if (project.owner.isBlank()) "" else " · ${s.pm(project.owner)}",
                            color = Color.White.copy(alpha = 0.85f),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    IconButton(onClick = {
                        vm.share(project, phases, tasks, risks)
                        shareDialog = true
                    }) {
                        Icon(Icons.Default.Share, contentDescription = s.shareAction, tint = Color.White)
                    }
                    IconButton(onClick = { editProject = true }) {
                        Icon(Icons.Default.Edit, contentDescription = s.editLabel, tint = Color.White)
                    }
                    IconButton(onClick = { confirmDelete = true }) {
                        Icon(Icons.Default.Delete, contentDescription = s.delete, tint = Color.White)
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    ProgressRing(tasks.avgProgress(), 80.dp, 8.dp, onDark = true)
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            s.tasksDone(tasks.count { it.status == TaskStatus.DONE }, tasks.size),
                            color = Color.White,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            s.currentGate(currentGate(sortedPhases)?.name),
                            color = Color.White.copy(alpha = 0.85f),
                            style = MaterialTheme.typography.bodySmall
                        )
                        if (late > 0) Tag(s.lateCount(late), Color(0xFFFFC9C2), pulse = true)
                        if (project.shared) {
                            Tag(if (syncing) s.syncing else s.synced, Color(0xFFB9F3E8))
                        }
                    }
                }
            }

            TabRow(
                selectedTabIndex = tab,
                containerColor = MaterialTheme.colorScheme.background,
                contentColor = MaterialTheme.colorScheme.primary
            ) {
                listOf(s.tabPlan, s.tabKanban, s.tabRisks, s.tabTeam).forEachIndexed { i, title ->
                    Tab(selected = tab == i, onClick = { tab = i }, text = { Text(title) })
                }
            }

            AnimatedContent(
                targetState = tab,
                modifier = Modifier.fillMaxSize(),
                transitionSpec = { fadeIn(tween(250)) togetherWith fadeOut(tween(120)) },
                label = "tabs"
            ) { current ->
                when (current) {
                    0 -> PlanTab(
                        phases = sortedPhases, tasks = tasks,
                        onTask = { taskDialog = it },
                        onGate = { gateDialog = it },
                        onAddPhase = {
                            gateDialog = Phase(projectId = project.id, name = "", orderIndex = sortedPhases.size)
                        }
                    )
                    1 -> KanbanTab(tasks, sortedPhases, onTask = { taskDialog = it }, onMove = vm::moveTask)
                    2 -> RisksTab(risks, onRisk = { riskDialog = it })
                    else -> TeamTab(tasks)
                }
            }
        }
    }
    }

    if (shareDialog) {
        ShareDialog(project = project, available = vm.syncAvailable, onDismiss = { shareDialog = false })
    }
    if (editProject) {
        ProjectDialog(
            initial = project,
            onDismiss = { editProject = false },
            onSave = { vm.updateProject(it); editProject = false }
        )
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(s.deleteProjectTitle) },
            text = {
                Text(if (project.shared) s.deleteSharedBody(project.name) else s.deleteProjectBody(project.name))
            },
            confirmButton = {
                Button(onClick = { confirmDelete = false; vm.deleteProject(project); onBack() }) {
                    Text(if (project.shared) s.deleteForAll else s.delete)
                }
            },
            dismissButton = {
                Row {
                    if (project.shared) {
                        TextButton(onClick = { confirmDelete = false; vm.leaveProject(project); onBack() }) {
                            Text(s.leaveProject)
                        }
                    }
                    TextButton(onClick = { confirmDelete = false }) { Text(s.cancel) }
                }
            }
        )
    }
    taskDialog?.let { t ->
        TaskDialog(
            initial = t, phases = sortedPhases, people = people, isNew = tasks.none { it.id == t.id },
            onDismiss = { taskDialog = null },
            onSave = { vm.saveTask(it); taskDialog = null },
            onDelete = { vm.deleteTask(t); taskDialog = null }
        )
    }
    gateDialog?.let { ph ->
        GateDialog(
            phase = ph,
            isNew = sortedPhases.none { it.id == ph.id },
            progress = tasks.filter { it.phaseId == ph.id }.avgProgress(),
            canDelete = sortedPhases.size > 1,
            onDismiss = { gateDialog = null },
            onSave = { vm.savePhase(it); gateDialog = null },
            onDelete = { vm.deletePhase(ph); gateDialog = null }
        )
    }
    riskDialog?.let { r ->
        RiskDialog(
            initial = r, isNew = risks.none { it.id == r.id },
            onDismiss = { riskDialog = null },
            onSave = { vm.saveRisk(it); riskDialog = null },
            onDelete = { vm.deleteRisk(r); riskDialog = null }
        )
    }
}

@Composable
private fun PlanTab(
    phases: List<Phase>,
    tasks: List<Task>,
    onTask: (Task) -> Unit,
    onGate: (Phase) -> Unit,
    onAddPhase: () -> Unit
) {
    val s = LocalStrings.current
    LazyColumn(
        contentPadding = PaddingValues(12.dp, 12.dp, 12.dp, 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        phases.forEachIndexed { phaseIndex, ph ->
            val pts = tasks.filter { it.phaseId == ph.id }.sortedBy { it.dueDate }
            item(key = "ph${ph.id}") {
                Appear(phaseIndex, Modifier.animateItem()) { PhaseHeader(ph, pts, onGate) }
            }
            items(pts, key = { "t${it.id}" }) { t ->
                Appear(1, Modifier.animateItem()) { TaskCard(t, onTask) }
            }
        }
        item(key = "addphase") {
            OutlinedButton(onClick = onAddPhase, modifier = Modifier.fillMaxWidth()) { Text(s.addPhase) }
        }
    }
}

@Composable
private fun PhaseHeader(ph: Phase, pts: List<Task>, onGate: (Phase) -> Unit) {
    val s = LocalStrings.current
    val cs = MaterialTheme.colorScheme
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Brush.horizontalGradient(listOf(cs.primaryContainer, cs.secondaryContainer)))
            .clickable { onGate(ph) }
            .padding(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    ph.name,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleSmall,
                    color = cs.onPrimaryContainer,
                    modifier = Modifier.weight(1f)
                )
                Tag(s.decision(ph.decision), decisionColor(ph.decision))
            }
            ProgressRow(pts.avgProgress())
            Text(s.tapForGate(pts.size), style = MaterialTheme.typography.labelSmall, color = cs.onPrimaryContainer)
        }
    }
}

@Composable
private fun TaskCard(t: Task, onTask: (Task) -> Unit) {
    val s = LocalStrings.current
    val late = t.isOverdue()
    AppCard(Modifier.fillMaxWidth(), accent = statusColor(t.status), onClick = { onTask(t) }) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(t.title, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
            Tag(s.status(t.status), statusColor(t.status))
        }
        Text(
            "${t.assignee.ifBlank { s.unassigned }} · ${s.date(t.startDate)} → ${s.date(t.dueDate)}",
            style = MaterialTheme.typography.bodySmall,
            color = if (late) RedColor else MaterialTheme.colorScheme.onSurfaceVariant
        )
        ProgressRow(t.progress)
        if (t.leanTag.ordinal != 0) {
            Text(s.lean(t.leanTag), style = MaterialTheme.typography.labelSmall, color = OrangeColor)
        }
    }
}

@Composable
private fun KanbanTab(
    tasks: List<Task>,
    phases: List<Phase>,
    onTask: (Task) -> Unit,
    onMove: (Task, TaskStatus) -> Unit
) {
    val s = LocalStrings.current
    LazyColumn(
        contentPadding = PaddingValues(12.dp, 12.dp, 12.dp, 96.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        TaskStatus.entries.forEachIndexed { idx, st ->
            val list = tasks.filter { it.status == st }.sortedByDescending { it.priority.ordinal }
            item(key = "h${st.name}") {
                Row(
                    Modifier.padding(top = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Tag(s.status(st), statusColor(st))
                    Text("${list.size}", style = MaterialTheme.typography.labelMedium)
                    if (st == TaskStatus.DOING) {
                        val over = list.size > WIP_LIMIT
                        Text(
                            s.wip(WIP_LIMIT, over),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (over) RedColor else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            items(list, key = { "k${it.id}" }) { t ->
                Appear(1, Modifier.animateItem()) {
                    AppCard(Modifier.fillMaxWidth(), accent = statusColor(st), onClick = { onTask(t) }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(t.title, fontWeight = FontWeight.Medium)
                                Text(
                                    "${t.assignee.ifBlank { s.unassigned }} · ${t.progress}% · " +
                                        (phases.firstOrNull { it.id == t.phaseId }?.name ?: ""),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (t.isOverdue()) RedColor else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(enabled = idx > 0, onClick = { onMove(t, TaskStatus.entries[idx - 1]) }) {
                                Text("‹", style = MaterialTheme.typography.titleLarge)
                            }
                            TextButton(
                                enabled = idx < TaskStatus.entries.size - 1,
                                onClick = { onMove(t, TaskStatus.entries[idx + 1]) }
                            ) { Text("›", style = MaterialTheme.typography.titleLarge) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RisksTab(risks: List<Risk>, onRisk: (Risk) -> Unit) {
    val s = LocalStrings.current
    if (risks.isEmpty()) {
        Text(
            s.noRisks,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(24.dp)
        )
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(12.dp, 12.dp, 12.dp, 96.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item(key = "matrix") { Appear(0, Modifier.animateItem()) { RiskMatrix(risks) } }
        items(risks.sortedByDescending { it.score }, key = { "r${it.id}" }) { r ->
            val color = riskColor(r.score)
            Appear(1, Modifier.animateItem()) {
                AppCard(Modifier.fillMaxWidth(), accent = color, onClick = { onRisk(r) }) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(r.description, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                        Tag(s.scoreTag(r.score), color)
                    }
                    Text(
                        "P${r.probability} × I${r.impact} · ${r.owner.ifBlank { s.noOwner }}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    if (r.mitigation.isNotBlank()) {
                        Text(s.mitigationLine(r.mitigation), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

private fun riskColor(score: Int): Color = when {
    score >= 15 -> RedColor
    score >= 8 -> OrangeColor
    else -> GreenColor
}

/** 5 x 5 probability / impact heat map with a bubble showing how many risks sit in each cell. */
@Composable
private fun RiskMatrix(risks: List<Risk>) {
    val s = LocalStrings.current
    AppCard(Modifier.fillMaxWidth()) {
        Text(s.riskMatrix, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            for (p in 5 downTo 1) {
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    for (i in 1..5) {
                        val count = risks.count { it.probability == p && it.impact == i }
                        val color = riskColor(p * i)
                        Box(
                            Modifier
                                .weight(1f)
                                .height(34.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(color.copy(alpha = 0.28f)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (count > 0) {
                                Box(
                                    Modifier.size(24.dp).clip(CircleShape).background(color),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        "$count",
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        Text(s.axisLegend, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun TeamTab(tasks: List<Task>) {
    val s = LocalStrings.current
    val groups = tasks.groupBy { it.assignee.trim().ifBlank { s.unassigned } }.toList().sortedBy { it.first }
    if (groups.isEmpty()) {
        Text(s.noTasks, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(24.dp))
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(12.dp, 12.dp, 12.dp, 96.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(groups, key = { "g${it.first}" }) { (name, list) ->
            val late = list.count { it.isOverdue() }
            Appear(1, Modifier.animateItem()) {
                AppCard(Modifier.fillMaxWidth(), accent = if (late > 0) RedColor else null) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Avatar(name)
                        Column(Modifier.weight(1f)) {
                            Text(name, fontWeight = FontWeight.Bold)
                            Text(
                                s.teamLine(list.size, list.count { it.status == TaskStatus.DONE }, late),
                                style = MaterialTheme.typography.bodySmall,
                                color = if (late > 0) RedColor else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        ProgressRing(list.avgProgress(), 56.dp, 6.dp, textStyle = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}
