package com.projecthub.data

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

private val CODE_REGEX = Regex("^[0-9a-fA-F]{8}(-[0-9a-fA-F]{4}){3}-[0-9a-fA-F]{12}$")

/** Accepts "projecthub:<id>" (QR content) or the bare project id. */
fun parseCode(raw: String): String? {
    val text = raw.trim().removePrefix("projecthub:").trim()
    return if (CODE_REGEX.matches(text)) text.lowercase() else null
}

/**
 * Keeps shared projects in sync through Cloud Firestore.
 *
 * Layout: shared/{projectId}  (+ sub-collections phases, tasks, risks).
 * The project id is a random UUID: it is the secret that the QR code carries.
 * Room stays the single source for the UI; Firestore snapshots are copied into Room,
 * and every local edit of a shared project is also written to Firestore (works offline too).
 */
class SyncManager(
    context: Context,
    private val dao: ProjectDao,
    private val scope: CoroutineScope,
    private val onGone: (String) -> Unit
) {
    val available: Boolean = FirebaseApp.getApps(context).isNotEmpty()
    private val db: FirebaseFirestore? = if (available) FirebaseFirestore.getInstance() else null

    private val listeners = HashMap<String, List<ListenerRegistration>>()
    private val ignored = HashSet<String>()
    private val pendingKeys = HashSet<String>()
    private val _pending = MutableStateFlow<Set<String>>(emptySet())

    /** Ids of shared projects that still have changes waiting to reach the server. */
    val pending: StateFlow<Set<String>> = _pending.asStateFlow()

    fun isActive(projectId: String): Boolean = listeners.containsKey(projectId)

    fun allow(projectId: String) {
        ignored.remove(projectId)
    }

    /** Stops listening and ignores late callbacks for this project. */
    fun forget(projectId: String) {
        ignored.add(projectId)
        listeners.remove(projectId)?.forEach { it.remove() }
        pendingKeys.removeAll { it.startsWith("$projectId/") }
        publishPending()
    }

    private fun mark(projectId: String, name: String, pendingNow: Boolean) {
        val key = "$projectId/$name"
        if (pendingNow) pendingKeys.add(key) else pendingKeys.remove(key)
        publishPending()
    }

    private fun publishPending() {
        _pending.value = pendingKeys.map { it.substringBefore('/') }.toSet()
    }

    private fun sub(projectId: String, name: String) =
        db?.collection("shared")?.document(projectId)?.collection(name)

    fun listen(projectId: String) {
        val fs = db ?: return
        if (projectId in ignored || listeners.containsKey(projectId)) return
        val root = fs.collection("shared").document(projectId)
        val regs = ArrayList<ListenerRegistration>()

        regs.add(root.addSnapshotListener { snap, err ->
            if (err != null || snap == null || projectId in ignored) return@addSnapshotListener
            mark(projectId, "project", snap.metadata.hasPendingWrites())
            if (snap.exists()) {
                val p = snap.toProject()
                if (p != null) scope.launch { dao.upsertProject(p) }
            } else if (!snap.metadata.isFromCache) {
                // deleted by the owner (or wrong code)
                forget(projectId)
                scope.launch { dao.deleteProjectCascade(projectId) }
                onGone(projectId)
            }
        })

        regs.add(root.collection("phases").addSnapshotListener { snap, err ->
            if (err != null || snap == null || projectId in ignored) return@addSnapshotListener
            mark(projectId, "phases", snap.metadata.hasPendingWrites())
            if (snap.metadata.isFromCache && snap.isEmpty) return@addSnapshotListener
            val items = snap.documents.mapNotNull { it.toPhase(projectId) }
            scope.launch { dao.replacePhases(projectId, items) }
        })

        regs.add(root.collection("tasks").addSnapshotListener { snap, err ->
            if (err != null || snap == null || projectId in ignored) return@addSnapshotListener
            mark(projectId, "tasks", snap.metadata.hasPendingWrites())
            if (snap.metadata.isFromCache && snap.isEmpty) return@addSnapshotListener
            val items = snap.documents.mapNotNull { it.toTask(projectId) }
            scope.launch { dao.replaceTasks(projectId, items) }
        })

        regs.add(root.collection("risks").addSnapshotListener { snap, err ->
            if (err != null || snap == null || projectId in ignored) return@addSnapshotListener
            mark(projectId, "risks", snap.metadata.hasPendingWrites())
            if (snap.metadata.isFromCache && snap.isEmpty) return@addSnapshotListener
            val items = snap.documents.mapNotNull { it.toRisk(projectId) }
            scope.launch { dao.replaceRisks(projectId, items) }
        })

        listeners[projectId] = regs
    }

    /** First share: uploads the whole project, then starts listening. */
    fun publish(p: Project, phases: List<Phase>, tasks: List<Task>, risks: List<Risk>) {
        val fs = db ?: return
        allow(p.id)
        val root = fs.collection("shared").document(p.id)
        val ops = ArrayList<Pair<DocumentReference, Map<String, Any>>>()
        ops.add(root to p.toDoc())
        phases.forEach { ops.add(root.collection("phases").document(it.id) to it.toDoc()) }
        tasks.forEach { ops.add(root.collection("tasks").document(it.id) to it.toDoc()) }
        risks.forEach { ops.add(root.collection("risks").document(it.id) to it.toDoc()) }
        ops.chunked(400).forEach { chunk ->
            val batch = fs.batch()
            chunk.forEach { (ref, data) -> batch.set(ref, data) }
            batch.commit()
        }
        listen(p.id)
    }

    fun pushProject(p: Project) {
        db?.collection("shared")?.document(p.id)?.set(p.toDoc())
    }

    fun pushPhase(p: Phase) {
        sub(p.projectId, "phases")?.document(p.id)?.set(p.toDoc())
    }

    fun pushTask(t: Task) {
        sub(t.projectId, "tasks")?.document(t.id)?.set(t.toDoc())
    }

    fun pushRisk(r: Risk) {
        sub(r.projectId, "risks")?.document(r.id)?.set(r.toDoc())
    }

    fun deleteDoc(projectId: String, collection: String, id: String) {
        sub(projectId, collection)?.document(id)?.delete()
    }

    /** Deletes the project for the whole team. */
    fun removeProject(projectId: String, phaseIds: List<String>, taskIds: List<String>, riskIds: List<String>) {
        val fs = db ?: return
        val root = fs.collection("shared").document(projectId)
        val refs = ArrayList<DocumentReference>()
        phaseIds.forEach { refs.add(root.collection("phases").document(it)) }
        taskIds.forEach { refs.add(root.collection("tasks").document(it)) }
        riskIds.forEach { refs.add(root.collection("risks").document(it)) }
        refs.add(root)
        refs.chunked(400).forEach { chunk ->
            val batch = fs.batch()
            chunk.forEach { batch.delete(it) }
            batch.commit()
        }
    }
}

// ---------- Firestore <-> model mapping ----------

private fun Project.toDoc(): Map<String, Any> = hashMapOf<String, Any>(
    "id" to id,
    "name" to name,
    "description" to description,
    "owner" to owner,
    "template" to template.name,
    "startDate" to startDate,
    "endDate" to endDate,
    "createdAt" to createdAt
)

private fun Phase.toDoc(): Map<String, Any> = hashMapOf<String, Any>(
    "name" to name,
    "orderIndex" to orderIndex,
    "decision" to decision.name,
    "gateNote" to gateNote
)

private fun Task.toDoc(): Map<String, Any> = hashMapOf<String, Any>(
    "phaseId" to phaseId,
    "title" to title,
    "assignee" to assignee,
    "startDate" to startDate,
    "dueDate" to dueDate,
    "priority" to priority.name,
    "status" to status.name,
    "progress" to progress,
    "leanTag" to leanTag.name,
    "notes" to notes
)

private fun Risk.toDoc(): Map<String, Any> = hashMapOf<String, Any>(
    "description" to description,
    "probability" to probability,
    "impact" to impact,
    "owner" to owner,
    "mitigation" to mitigation
)

private inline fun <reified E : Enum<E>> DocumentSnapshot.enumOf(field: String, default: E): E {
    val v = getString(field)
    return enumValues<E>().firstOrNull { it.name == v } ?: default
}

private fun DocumentSnapshot.toProject(): Project? {
    val name = getString("name") ?: return null
    return Project(
        id = id,
        name = name,
        description = getString("description") ?: "",
        owner = getString("owner") ?: "",
        template = enumOf("template", Template.HYBRID),
        startDate = getLong("startDate") ?: today(),
        endDate = getLong("endDate") ?: today(),
        shared = true,
        createdAt = getLong("createdAt") ?: 0L
    )
}

private fun DocumentSnapshot.toPhase(projectId: String): Phase? {
    val name = getString("name") ?: return null
    return Phase(
        id = id,
        projectId = projectId,
        name = name,
        orderIndex = (getLong("orderIndex") ?: 0L).toInt(),
        decision = enumOf("decision", GateDecision.PENDING),
        gateNote = getString("gateNote") ?: ""
    )
}

private fun DocumentSnapshot.toTask(projectId: String): Task? {
    val title = getString("title") ?: return null
    return Task(
        id = id,
        projectId = projectId,
        phaseId = getString("phaseId") ?: return null,
        title = title,
        assignee = getString("assignee") ?: "",
        startDate = getLong("startDate") ?: today(),
        dueDate = getLong("dueDate") ?: today(),
        priority = enumOf("priority", Priority.MEDIUM),
        status = enumOf("status", TaskStatus.TODO),
        progress = (getLong("progress") ?: 0L).toInt(),
        leanTag = enumOf("leanTag", LeanTag.NONE),
        notes = getString("notes") ?: ""
    )
}

private fun DocumentSnapshot.toRisk(projectId: String): Risk? {
    val description = getString("description") ?: return null
    return Risk(
        id = id,
        projectId = projectId,
        description = description,
        probability = (getLong("probability") ?: 3L).toInt(),
        impact = (getLong("impact") ?: 3L).toInt(),
        owner = getString("owner") ?: "",
        mitigation = getString("mitigation") ?: ""
    )
}
