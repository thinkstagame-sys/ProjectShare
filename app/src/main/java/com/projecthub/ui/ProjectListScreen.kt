package com.projecthub.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.projecthub.AppState
import com.projecthub.data.Project
import com.projecthub.data.Task
import com.projecthub.data.TaskStatus
import com.projecthub.data.avgProgress
import com.projecthub.data.currentGate
import com.projecthub.data.isOverdue
import kotlin.math.roundToInt

@Composable
fun ProjectListScreen(
    state: AppState,
    french: Boolean,
    onLanguage: (Boolean) -> Unit,
    onJoin: () -> Unit,
    onOpen: (String) -> Unit,
    onNew: () -> Unit
) {
    val s = LocalStrings.current
    val late = state.tasks.count { it.isOverdue() }

    AppBackground {
    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onNew,
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text(s.newProject) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        }
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize()) {
            GradientHeader {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "ProjectHub",
                            color = Color.White,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            s.tagline,
                            color = Color.White.copy(alpha = 0.85f),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    LanguageToggle(french, onLanguage)
                }
                Spacer(Modifier.height(10.dp))
                HeaderPill("👥 ${s.join}", onJoin)
                if (state.projects.isNotEmpty()) {
                    Spacer(Modifier.height(14.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        ProgressRing(state.tasks.avgProgress(), 88.dp, 9.dp, onDark = true)
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                s.portfolio,
                                color = Color.White,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "${s.projectsCount(state.projects.size)} · ${s.tasksCount(state.tasks.size)}",
                                color = Color.White.copy(alpha = 0.9f),
                                style = MaterialTheme.typography.bodyMedium
                            )
                            if (late > 0) Tag(s.lateCount(late), Color(0xFFFFC9C2), pulse = true)
                        }
                    }
                }
            }

            if (state.projects.isEmpty()) {
                EmptyState(s.emptyTitle, s.emptyBody)
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(12.dp, 14.dp, 12.dp, 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    itemsIndexed(state.projects, key = { _, p -> "proj${p.id}" }) { index, p ->
                        Appear(index, Modifier.animateItem()) { ProjectCard(p, state, onOpen) }
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun EmptyState(title: String, body: String) {
    val transition = rememberInfiniteTransition(label = "bob")
    val dy by transition.animateFloat(
        initialValue = -8f,
        targetValue = 8f,
        animationSpec = infiniteRepeatable(tween(1400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "dy"
    )
    Box(Modifier.fillMaxSize().padding(28.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("📋", fontSize = 64.sp, modifier = Modifier.offset { IntOffset(0, dy.roundToInt()) })
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(body, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun ProjectCard(p: Project, state: AppState, onOpen: (String) -> Unit) {
    val s = LocalStrings.current
    val tasks: List<Task> = state.tasks.filter { it.projectId == p.id }
    val gate = currentGate(state.phases.filter { it.projectId == p.id })
    val done = tasks.count { it.status == TaskStatus.DONE }
    val late = tasks.count { it.isOverdue() }
    val progress = tasks.avgProgress()
    val accent = when {
        late > 0 -> RedColor
        progress == 100 -> GreenColor
        else -> BlueColor
    }

    AppCard(Modifier.fillMaxWidth(), accent = accent, onClick = { onOpen(p.id) }) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(p.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                val who = if (p.owner.isBlank()) "" else "${p.owner} · "
                Text("$who${s.date(p.startDate)} → ${s.date(p.endDate)}", style = MaterialTheme.typography.bodySmall)
                Text(s.currentGate(gate?.name), style = MaterialTheme.typography.bodyMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Tag(p.template.name, BlueColor)
                    Text(s.tasksDone(done, tasks.size), style = MaterialTheme.typography.labelMedium)
                }
                if (p.shared) {
                    val syncing = state.syncing.contains(p.id)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Tag(s.teamTag, BlueColor)
                        Tag(if (syncing) s.syncing else s.synced, if (syncing) OrangeColor else GreenColor)
                    }
                }
                if (late > 0) Tag(s.lateCount(late), RedColor, pulse = true)
            }
            ProgressRing(progress, 64.dp, 7.dp, textStyle = MaterialTheme.typography.labelLarge)
        }
    }
}
