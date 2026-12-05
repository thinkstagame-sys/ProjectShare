package com.projecthub.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Transaction
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow
import java.util.UUID

enum class Template(val label: String) {
    HYBRID("Hybrid: APQP + Stage-Gate + Lean + PMBOK"),
    APQP("APQP (5 phases)"),
    STAGE_GATE("Stage-Gate (5 stages)"),
    SIMPLE("Simple (one phase)")
}

enum class TaskStatus(val label: String) {
    TODO("To do"), DOING("Doing"), BLOCKED("Blocked"), DONE("Done")
}

enum class Priority(val label: String) { LOW("Low"), MEDIUM("Medium"), HIGH("High") }

enum class GateDecision(val label: String) {
    PENDING("Pending"), GO("Go"), HOLD("Hold"), RECYCLE("Recycle"), KILL("Kill")
}

/** Lean: value-added vs the 8 wastes (TIMWOODS). */
enum class LeanTag(val label: String) {
    NONE("None"),
    VALUE_ADDED("Value-added"),
    TRANSPORT("Waste: Transport"),
    INVENTORY("Waste: Inventory"),
    MOTION("Waste: Motion"),
    WAITING("Waste: Waiting"),
    OVERPRODUCTION("Waste: Overproduction"),
    OVERPROCESSING("Waste: Over-processing"),
    DEFECTS("Waste: Defects / rework"),
    SKILLS("Waste: Unused talent")
}

class Converters {
    @TypeConverter fun fromTemplate(v: Template): String = v.name
    @TypeConverter fun toTemplate(s: String): Template = Template.valueOf(s)
    @TypeConverter fun fromStatus(v: TaskStatus): String = v.name
    @TypeConverter fun toStatus(s: String): TaskStatus = TaskStatus.valueOf(s)
    @TypeConverter fun fromPriority(v: Priority): String = v.name
    @TypeConverter fun toPriority(s: String): Priority = Priority.valueOf(s)
    @TypeConverter fun fromDecision(v: GateDecision): String = v.name
    @TypeConverter fun toDecision(s: String): GateDecision = GateDecision.valueOf(s)
    @TypeConverter fun fromLean(v: LeanTag): String = v.name
    @TypeConverter fun toLean(s: String): LeanTag = LeanTag.valueOf(s)
}

/** Globally unique id, so projects can be shared between phones without id clashes. */
fun newId(): String = UUID.randomUUID().toString()

@Entity(tableName = "projects")
data class Project(
    @PrimaryKey val id: String = newId(),
    val name: String,
    val description: String = "",
    val owner: String = "",
    val template: Template = Template.HYBRID,
    val startDate: Long,
    val endDate: Long,
    /** true when the project is synced with the team through Firebase. */
    val shared: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "phases", indices = [Index("projectId")])
data class Phase(
    @PrimaryKey val id: String = newId(),
    val projectId: String,
    val name: String,
    val orderIndex: Int,
    val decision: GateDecision = GateDecision.PENDING,
    val gateNote: String = ""
)

@Entity(tableName = "tasks", indices = [Index("projectId"), Index("phaseId")])
data class Task(
    @PrimaryKey val id: String = newId(),
    val projectId: String,
    val phaseId: String,
    val title: String,
    val assignee: String = "",
    val startDate: Long,
    val dueDate: Long,
    val priority: Priority = Priority.MEDIUM,
    val status: TaskStatus = TaskStatus.TODO,
    val progress: Int = 0,
    val leanTag: LeanTag = LeanTag.NONE,
    val notes: String = ""
)

@Entity(tableName = "risks", indices = [Index("projectId")])
data class Risk(
    @PrimaryKey val id: String = newId(),
    val projectId: String,
    val description: String,
    val probability: Int = 3,
    val impact: Int = 3,
    val owner: String = "",
    val mitigation: String = ""
)

@Dao
abstract class ProjectDao {
    @Query("SELECT * FROM projects ORDER BY createdAt DESC")
    abstract fun projects(): Flow<List<Project>>

    @Query("SELECT * FROM phases ORDER BY projectId, orderIndex")
    abstract fun phases(): Flow<List<Phase>>

    @Query("SELECT * FROM tasks")
    abstract fun tasks(): Flow<List<Task>>

    @Query("SELECT * FROM risks")
    abstract fun risks(): Flow<List<Risk>>

    @Query("SELECT COUNT(*) FROM projects WHERE id = :id")
    abstract suspend fun projectCount(id: String): Int

    @Upsert abstract suspend fun upsertProject(p: Project)
    @Upsert abstract suspend fun upsertPhase(p: Phase)
    @Upsert abstract suspend fun upsertPhases(items: List<Phase>)
    @Upsert abstract suspend fun upsertTask(t: Task)
    @Upsert abstract suspend fun upsertTasks(items: List<Task>)
    @Upsert abstract suspend fun upsertRisk(r: Risk)
    @Upsert abstract suspend fun upsertRisks(items: List<Risk>)

    @Query("DELETE FROM projects WHERE id = :id") abstract suspend fun deleteProjectRow(id: String)
    @Query("DELETE FROM phases WHERE projectId = :id") abstract suspend fun deletePhasesOf(id: String)
    @Query("DELETE FROM tasks WHERE projectId = :id") abstract suspend fun deleteTasksOf(id: String)
    @Query("DELETE FROM risks WHERE projectId = :id") abstract suspend fun deleteRisksOf(id: String)
    @Query("DELETE FROM tasks WHERE phaseId = :phaseId") abstract suspend fun deleteTasksOfPhase(phaseId: String)
    @Query("DELETE FROM phases WHERE id = :id") abstract suspend fun deletePhaseRow(id: String)
    @Query("DELETE FROM tasks WHERE id = :id") abstract suspend fun deleteTaskRow(id: String)
    @Query("DELETE FROM risks WHERE id = :id") abstract suspend fun deleteRiskRow(id: String)

    @Query("DELETE FROM phases WHERE projectId = :projectId AND id NOT IN (:keep)")
    abstract suspend fun deletePhasesNotIn(projectId: String, keep: List<String>)

    @Query("DELETE FROM tasks WHERE projectId = :projectId AND id NOT IN (:keep)")
    abstract suspend fun deleteTasksNotIn(projectId: String, keep: List<String>)

    @Query("DELETE FROM risks WHERE projectId = :projectId AND id NOT IN (:keep)")
    abstract suspend fun deleteRisksNotIn(projectId: String, keep: List<String>)

    @Transaction
    open suspend fun deleteProjectCascade(id: String) {
        deleteTasksOf(id)
        deletePhasesOf(id)
        deleteRisksOf(id)
        deleteProjectRow(id)
    }

    @Transaction
    open suspend fun deletePhaseCascade(id: String) {
        deleteTasksOfPhase(id)
        deletePhaseRow(id)
    }

    /** Makes the local copy of a project's phases identical to the remote list. */
    @Transaction
    open suspend fun replacePhases(projectId: String, items: List<Phase>) {
        upsertPhases(items)
        deletePhasesNotIn(projectId, items.map { it.id })
    }

    @Transaction
    open suspend fun replaceTasks(projectId: String, items: List<Task>) {
        upsertTasks(items)
        deleteTasksNotIn(projectId, items.map { it.id })
    }

    @Transaction
    open suspend fun replaceRisks(projectId: String, items: List<Risk>) {
        upsertRisks(items)
        deleteRisksNotIn(projectId, items.map { it.id })
    }
}

@Database(
    entities = [Project::class, Phase::class, Task::class, Risk::class],
    version = 2,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDb : RoomDatabase() {
    abstract fun dao(): ProjectDao

    companion object {
        @Volatile private var instance: AppDb? = null

        fun get(context: Context): AppDb = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext, AppDb::class.java, "projecthub.db"
            ).fallbackToDestructiveMigration().build().also { instance = it }
        }
    }
}
