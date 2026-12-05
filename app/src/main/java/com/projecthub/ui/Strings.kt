package com.projecthub.ui

import androidx.compose.runtime.staticCompositionLocalOf
import com.projecthub.data.GateDecision
import com.projecthub.data.LeanTag
import com.projecthub.data.Priority
import com.projecthub.data.TaskStatus
import com.projecthub.data.Template
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** All user-visible text, in English or French. */
class Strings(val french: Boolean) {
    private fun t(en: String, fr: String) = if (french) fr else en
    private fun pl(n: Int, en: String, fr: String) =
        if (french) "$n $fr${if (n > 1) "s" else ""}" else "$n $en${if (n != 1) "s" else ""}"

    val locale: Locale = if (french) Locale.FRENCH else Locale.ENGLISH
    private val dateFmt = DateTimeFormatter.ofPattern("dd MMM yyyy", locale)
    fun date(epochDay: Long): String = LocalDate.ofEpochDay(epochDay).format(dateFmt)

    // Common
    val tagline = t("Hybrid project management", "Gestion de projet hybride")
    val save = t("Save", "Enregistrer")
    val cancel = t("Cancel", "Annuler")
    val delete = t("Delete", "Supprimer")
    val ok = "OK"
    val back = t("Back", "Retour")
    val add = t("Add", "Ajouter")
    val editLabel = t("Edit", "Modifier")
    val unassigned = t("Unassigned", "Non assigné")
    val noOwner = t("No owner", "Sans responsable")
    val start = t("Start", "Début")
    val end = t("End", "Fin")
    val due = t("Due", "Échéance")
    val language = t("Language", "Langue")

    // Home
    val portfolio = t("Portfolio", "Portefeuille")
    fun projectsCount(n: Int) = pl(n, "project", "projet")
    fun tasksCount(n: Int) = pl(n, "task", "tâche")
    fun lateCount(n: Int) = t("$n late", "$n en retard")
    fun tasksDone(d: Int, n: Int) = t("$d/$n tasks done", "$d/$n tâches terminées")
    val newProject = t("New project", "Nouveau projet")
    val emptyTitle = t("No projects yet", "Aucun projet pour le moment")
    val emptyBody = t(
        "Tap \"New project\". The Hybrid template pre-fills APQP phases, Stage-Gate reviews, PMBOK items and Lean tools.",
        "Appuyez sur « Nouveau projet ». Le modèle Hybride pré-remplit les phases APQP, les revues Stage-Gate, les éléments PMBOK et les outils Lean."
    )
    fun currentGate(name: String?) =
        t("Current gate: ${name ?: "all gates passed"}", "Gate actuel : ${name ?: "tous les gates franchis"}")

    // Project dialog
    val newProjectTitle = t("New project", "Nouveau projet")
    val editProjectTitle = t("Edit project", "Modifier le projet")
    val projectName = t("Project name", "Nom du projet")
    val projectManager = t("Project manager", "Chef de projet")
    val descriptionScope = t("Description / scope", "Description / périmètre")
    val template = t("Template", "Modèle")
    fun pm(name: String) = t("PM: $name", "CP : $name")
    val deleteProjectTitle = t("Delete project?", "Supprimer le projet ?")
    fun deleteProjectBody(name: String) = t(
        "\"$name\" with all its phases, tasks and risks will be deleted.",
        "« $name » sera supprimé avec toutes ses phases, tâches et risques."
    )

    // Tabs
    val tabPlan = t("Plan", "Plan")
    val tabKanban = t("Kanban", "Kanban")
    val tabRisks = t("Risks", "Risques")
    val tabTeam = t("Team", "Équipe")

    // Plan
    fun tapForGate(n: Int) = t("${tasksCount(n)} · tap for gate review", "${tasksCount(n)} · appuyer pour la revue de gate")
    val addPhase = t("Add phase / gate", "Ajouter une phase / un gate")

    // Task dialog
    val newTask = t("New task", "Nouvelle tâche")
    val editTask = t("Edit task", "Modifier la tâche")
    val taskTitle = t("Action / task", "Action / tâche")
    val responsible = t("Responsible person", "Personne responsable")
    val phase = t("Phase", "Phase")
    val priorityLabel = t("Priority", "Priorité")
    val statusLabel = t("Status", "Statut")
    fun completion(p: Int) = t("Completion: $p%", "Avancement : $p %")
    val leanTagLabel = t("Lean tag", "Étiquette Lean")
    val notes = t("Notes", "Notes")

    // Gate dialog
    val newPhase = t("New phase / gate", "Nouvelle phase / gate")
    val gateReview = t("Gate review", "Revue de gate")
    val phaseName = t("Phase / gate name", "Nom de la phase / du gate")
    fun phaseCompletion(p: Int) = t("Phase completion: $p%", "Avancement de la phase : $p %")
    val notComplete = t("Not all deliverables are complete yet.", "Tous les livrables ne sont pas encore terminés.")
    val gateDecision = t("Gate decision", "Décision du gate")
    val reviewNotes = t("Review notes / conditions", "Notes de revue / conditions")
    val deletePhase = t("Delete phase + tasks", "Supprimer la phase + tâches")

    // Kanban
    fun wip(limit: Int, exceeded: Boolean) =
        t("WIP limit $limit${if (exceeded) " exceeded" else ""}", "Limite WIP $limit${if (exceeded) " dépassée" else ""}")

    // Risks
    val newRisk = t("New risk", "Nouveau risque")
    val editRisk = t("Edit risk", "Modifier le risque")
    val riskDescription = t("Risk description", "Description du risque")
    fun probability(p: Int) = t("Probability: $p / 5", "Probabilité : $p / 5")
    fun impact(i: Int) = t("Impact: $i / 5", "Impact : $i / 5")
    fun riskScore(s: Int) = t("Risk score: $s / 25", "Score de risque : $s / 25")
    fun scoreTag(s: Int) = t("Score $s", "Score $s")
    val riskOwner = t("Risk owner", "Responsable du risque")
    val mitigation = t("Mitigation / response", "Réponse / atténuation")
    fun mitigationLine(m: String) = t("Mitigation: $m", "Atténuation : $m")
    val noRisks = t(
        "No risks registered. Tap + to add one (probability × impact, owner, mitigation).",
        "Aucun risque enregistré. Appuyez sur + pour en ajouter un (probabilité × impact, responsable, atténuation)."
    )
    val riskMatrix = t("Risk matrix", "Matrice des risques")
    val axisLegend = t("↑ probability   → impact", "↑ probabilité   → impact")

    // Team
    val noTasks = t("No tasks yet.", "Aucune tâche pour le moment.")
    fun teamLine(n: Int, done: Int, late: Int) =
        t("${tasksCount(n)} · $done done", "${tasksCount(n)} · $done terminée${if (done > 1) "s" else ""}") +
            if (late > 0) " · ${lateCount(late)}" else ""

    // Splash
    val madeBy = "Made by Rahmonovic"

    // Team sharing
    val join = t("Join", "Rejoindre")
    val joinTitle = t("Join a team project", "Rejoindre un projet d'équipe")
    val scanQr = t("Scan QR code", "Scanner le code QR")
    val pasteCode = t("Or paste the project code", "Ou collez le code du projet")
    val joinInvalid = t("Invalid code.", "Code invalide.")
    val joinNotFound = t(
        "Project not found, or deleted by its owner.",
        "Projet introuvable, ou supprimé par son propriétaire."
    )
    val shareAction = t("Share", "Partager")
    val shareTitle = t("Share with your team", "Partager avec votre équipe")
    val shareBody = t(
        "Team members open ProjectHub, tap Join and scan this QR code. Everyone then works on the same project and changes sync automatically.",
        "Les membres de l'équipe ouvrent ProjectHub, appuient sur Rejoindre et scannent ce code QR. Tout le monde travaille alors sur le même projet et les changements se synchronisent automatiquement."
    )
    val copyCode = t("Copy code", "Copier le code")
    val shareCode = t("Send code", "Envoyer le code")
    val close = t("Close", "Fermer")
    val syncNotConfigured = t(
        "Team sync is not set up yet. Create a free Firebase project, add the file google-services.json to the app folder of your GitHub repository (see the README), then rebuild the app.",
        "La synchronisation d'équipe n'est pas encore configurée. Créez un projet Firebase gratuit, ajoutez le fichier google-services.json dans le dossier app de votre dépôt GitHub (voir le README), puis recompilez l'application."
    )
    val teamTag = t("Team", "Équipe")
    val synced = t("Synced", "Synchronisé")
    val syncing = t("Syncing…", "Synchronisation…")
    val leaveProject = t("Leave (keep for others)", "Quitter (garder pour les autres)")
    val deleteForAll = t("Delete for everyone", "Supprimer pour tous")
    fun deleteSharedBody(name: String) = t(
        "\"$name\" is shared with your team. You can leave it (it stays for the others) or delete it for everyone.",
        "« $name » est partagé avec votre équipe. Vous pouvez le quitter (il reste pour les autres) ou le supprimer pour tous."
    )

    // Enum labels
    fun status(s: TaskStatus) = when (s) {
        TaskStatus.TODO -> t("To do", "À faire")
        TaskStatus.DOING -> t("Doing", "En cours")
        TaskStatus.BLOCKED -> t("Blocked", "Bloqué")
        TaskStatus.DONE -> t("Done", "Terminé")
    }

    fun priority(p: Priority) = when (p) {
        Priority.LOW -> t("Low", "Basse")
        Priority.MEDIUM -> t("Medium", "Moyenne")
        Priority.HIGH -> t("High", "Haute")
    }

    fun decision(d: GateDecision) = when (d) {
        GateDecision.PENDING -> t("Pending", "En attente")
        GateDecision.GO -> "Go"
        GateDecision.HOLD -> t("Hold", "En pause")
        GateDecision.RECYCLE -> t("Recycle", "À refaire")
        GateDecision.KILL -> t("Kill", "Arrêt")
    }

    fun lean(l: LeanTag) = when (l) {
        LeanTag.NONE -> t("None", "Aucune")
        LeanTag.VALUE_ADDED -> t("Value-added", "Valeur ajoutée")
        LeanTag.TRANSPORT -> t("Waste: Transport", "Gaspillage : transport")
        LeanTag.INVENTORY -> t("Waste: Inventory", "Gaspillage : stocks")
        LeanTag.MOTION -> t("Waste: Motion", "Gaspillage : mouvements")
        LeanTag.WAITING -> t("Waste: Waiting", "Gaspillage : attente")
        LeanTag.OVERPRODUCTION -> t("Waste: Overproduction", "Gaspillage : surproduction")
        LeanTag.OVERPROCESSING -> t("Waste: Over-processing", "Gaspillage : traitement excessif")
        LeanTag.DEFECTS -> t("Waste: Defects / rework", "Gaspillage : défauts / retouches")
        LeanTag.SKILLS -> t("Waste: Unused talent", "Gaspillage : talents inexploités")
    }

    fun template(x: Template) = when (x) {
        Template.HYBRID -> t("Hybrid: APQP + Stage-Gate + Lean + PMBOK", "Hybride : APQP + Stage-Gate + Lean + PMBOK")
        Template.APQP -> t("APQP (5 phases)", "APQP (5 phases)")
        Template.STAGE_GATE -> t("Stage-Gate (5 stages)", "Stage-Gate (5 étapes)")
        Template.SIMPLE -> t("Simple (one phase)", "Simple (une phase)")
    }
}

val LocalStrings = staticCompositionLocalOf { Strings(false) }
