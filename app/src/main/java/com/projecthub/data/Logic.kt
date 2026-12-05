package com.projecthub.data

import java.time.LocalDate

fun today(): Long = LocalDate.now().toEpochDay()

fun List<Task>.avgProgress(): Int = if (isEmpty()) 0 else sumOf { it.progress } / size

fun Task.isOverdue(): Boolean = status != TaskStatus.DONE && dueDate < today()

val Risk.score: Int get() = probability * impact

/** Keeps status and progress consistent (100% = Done, >0% leaves To do). */
fun Task.normalized(): Task {
    var s = status
    val p = progress.coerceIn(0, 100)
    var newP = p
    when {
        s == TaskStatus.DONE -> newP = 100
        p == 100 -> s = TaskStatus.DONE
        p > 0 && s == TaskStatus.TODO -> s = TaskStatus.DOING
    }
    return copy(status = s, progress = newP)
}

fun Task.withStatus(s: TaskStatus): Task {
    val p = when (s) {
        TaskStatus.DONE -> 100
        TaskStatus.TODO -> 0
        else -> if (progress == 100) 90 else progress
    }
    return copy(status = s, progress = p)
}

/** First phase whose gate has not been passed. */
fun currentGate(phases: List<Phase>): Phase? =
    phases.sortedBy { it.orderIndex }.firstOrNull { it.decision != GateDecision.GO }
