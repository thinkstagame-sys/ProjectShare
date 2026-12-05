package com.projecthub

import android.app.Application
import android.content.Context
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.projecthub.data.AppDb
import com.projecthub.data.Phase
import com.projecthub.data.Project
import com.projecthub.data.Risk
import com.projecthub.data.SyncManager
import com.projecthub.data.Task
import com.projecthub.data.TaskStatus
import com.projecthub.data.Templates
import com.projecthub.data.parseCode
import com.projecthub.data.today
import com.projecthub.data.withStatus
import com.projecthub.ui.Strings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Locale

data class AppState(
    val projects: List<Project> = emptyList(),
    val phases: List<Phase> = emptyList(),
    val tasks: List<Task> = emptyList(),
    val risks: List<Risk> = emptyList(),
    /** Shared projects with changes not yet uploaded. */
    val syncing: Set<String> = emptySet()
)

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val context: Context = app.applicationContext
    private val dao = AppDb.get(app).dao()
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    private val _french = MutableStateFlow(
        prefs.getString("lang", null)?.let { it == "fr" } ?: (Locale.getDefault().language == "fr")
    )
    val french: StateFlow<Boolean> = _french.asStateFlow()

    private val sync = SyncManager(context, dao, viewModelScope) {
        toast(Strings(_french.value).joinNotFound)
    }

    /** False until a google-services.json is added to the app (see README). */
    val syncAvailable: Boolean get() = sync.available

    val state: StateFlow<AppState> = combine(
        dao.projects(), dao.phases(), dao.tasks(), dao.risks(), sync.pending
    ) { p, ph, t, r, sp -> AppState(p, ph, t, r, sp) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppState())

    init {
        // (re)attach the sync listeners of every shared project
        viewModelScope.launch {
            dao.projects().collect { list ->
                list.filter { it.shared }.forEach { sync.listen(it.id) }
            }
        }
    }

    private fun toast(text: String) {
        Toast.makeText(context, text, Toast.LENGTH_LONG).show()
    }

    fun setFrench(value: Boolean) {
        _french.value = value
        prefs.edit().putString("lang", if (value) "fr" else "en").apply()
    }

    // ---------- projects ----------

    fun createProject(p: Project, french: Boolean) {
        viewModelScope.launch {
            dao.upsertProject(p)
            val defs = Templates.phases(p.template, french)
            val span = maxOf(1L, p.endDate - p.startDate)
            defs.forEachIndexed { i, d ->
                val phaseStart = p.startDate + span * i / defs.size
                val phaseEnd = p.startDate + span * (i + 1) / defs.size
                val phase = Phase(projectId = p.id, name = d.name, orderIndex = i)
                dao.upsertPhase(phase)
                dao.upsertTasks(d.deliverables.map {
                    Task(
                        projectId = p.id, phaseId = phase.id, title = it,
                        startDate = phaseStart, dueDate = phaseEnd
                    )
                })
            }
        }
    }

    fun updateProject(p: Project) {
        viewModelScope.launch {
            dao.upsertProject(p)
            if (sync.isActive(p.id)) sync.pushProject(p)
        }
    }

    /** Deletes a project; a shared project is deleted for the whole team. */
    fun deleteProject(p: Project) {
        val s = state.value
        val phaseIds = s.phases.filter { it.projectId == p.id }.map { it.id }
        val taskIds = s.tasks.filter { it.projectId == p.id }.map { it.id }
        val riskIds = s.risks.filter { it.projectId == p.id }.map { it.id }
        viewModelScope.launch {
            if (p.shared || sync.isActive(p.id)) sync.removeProject(p.id, phaseIds, taskIds, riskIds)
            sync.forget(p.id)
            dao.deleteProjectCascade(p.id)
        }
    }

    /** A team member removes the project from this phone only. */
    fun leaveProject(p: Project) {
        viewModelScope.launch {
            sync.forget(p.id)
            dao.deleteProjectCascade(p.id)
        }
    }

    // ---------- sharing ----------

    fun share(p: Project, phases: List<Phase>, tasks: List<Task>, risks: List<Risk>) {
        if (!sync.available || sync.isActive(p.id)) return
        viewModelScope.launch {
            val shared = p.copy(shared = true)
            dao.upsertProject(shared)
            sync.publish(shared, phases, tasks, risks)
        }
    }

    /** Joins a team project from a scanned or pasted code. Returns false if the code is not valid. */
    fun join(raw: String): Boolean {
        val id = parseCode(raw)
        if (id == null) {
            toast(Strings(_french.value).joinInvalid)
            return false
        }
        if (!sync.available) return false
        sync.allow(id)
        viewModelScope.launch {
            if (dao.projectCount(id) == 0) {
                dao.upsertProject(
                    Project(id = id, name = "…", startDate = today(), endDate = today(), shared = true)
                )
            }
            sync.listen(id)
        }
        return true
    }

    // ---------- phases / tasks / risks ----------

    fun savePhase(p: Phase) {
        viewModelScope.launch {
            dao.upsertPhase(p)
            if (sync.isActive(p.projectId)) sync.pushPhase(p)
        }
    }

    fun deletePhase(p: Phase) {
        val taskIds = state.value.tasks.filter { it.phaseId == p.id }.map { it.id }
        viewModelScope.launch {
            dao.deletePhaseCascade(p.id)
            if (sync.isActive(p.projectId)) {
                taskIds.forEach { sync.deleteDoc(p.projectId, "tasks", it) }
                sync.deleteDoc(p.projectId, "phases", p.id)
            }
        }
    }

    fun saveTask(t: Task) {
        viewModelScope.launch {
            dao.upsertTask(t)
            if (sync.isActive(t.projectId)) sync.pushTask(t)
        }
    }

    fun deleteTask(t: Task) {
        viewModelScope.launch {
            dao.deleteTaskRow(t.id)
            if (sync.isActive(t.projectId)) sync.deleteDoc(t.projectId, "tasks", t.id)
        }
    }

    fun moveTask(t: Task, s: TaskStatus) = saveTask(t.withStatus(s))

    fun saveRisk(r: Risk) {
        viewModelScope.launch {
            dao.upsertRisk(r)
            if (sync.isActive(r.projectId)) sync.pushRisk(r)
        }
    }

    fun deleteRisk(r: Risk) {
        viewModelScope.launch {
            dao.deleteRiskRow(r.id)
            if (sync.isActive(r.projectId)) sync.deleteDoc(r.projectId, "risks", r.id)
        }
    }
}
