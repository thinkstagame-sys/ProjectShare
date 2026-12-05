package com.projecthub.data

private typealias L = Pair<String, String> // English to French

private class Def(val name: L, val items: List<L>)

private fun d(name: L, vararg items: L) = Def(name, items.toList())

private fun pick(l: L, french: Boolean) = if (french) l.second else l.first

/** Phase + deliverable presets. Hybrid = APQP phases, Stage-Gate decisions, PMBOK management items, Lean tools. */
object Templates {
    data class PhaseDef(val name: String, val deliverables: List<String>)

    fun phases(t: Template, french: Boolean): List<PhaseDef> =
        defs(t).map { def -> PhaseDef(pick(def.name, french), def.items.map { pick(it, french) }) }

    private fun defs(t: Template): List<Def> = when (t) {
        Template.HYBRID -> listOf(
            d(
                "Gate 1 · Define & Plan" to "Gate 1 · Définir et planifier",
                "Project charter & scope statement (PMBOK)" to "Charte du projet et énoncé du périmètre (PMBOK)",
                "WBS and master schedule (PMBOK)" to "WBS et planning directeur (PMBOK)",
                "Voice of the customer / requirements (APQP)" to "Voix du client / exigences (APQP)",
                "Stakeholder register & communication plan (PMBOK)" to "Registre des parties prenantes et plan de communication (PMBOK)",
                "Preliminary risk assessment (PMBOK)" to "Évaluation préliminaire des risques (PMBOK)",
                "Value stream map: current state (Lean)" to "Cartographie de la chaîne de valeur : état actuel (Lean)"
            ),
            d(
                "Gate 2 · Product Design & Development" to "Gate 2 · Conception et développement produit",
                "Design FMEA (APQP)" to "AMDEC conception (APQP)",
                "Design for manufacturing & assembly (APQP)" to "Conception pour la fabrication et l'assemblage (APQP)",
                "Prototype build & design verification (APQP)" to "Réalisation du prototype et vérification de la conception (APQP)",
                "Special characteristics list (APQP)" to "Liste des caractéristiques spéciales (APQP)",
                "Business case update (Stage-Gate)" to "Mise à jour du dossier d'affaires (Stage-Gate)"
            ),
            d(
                "Gate 3 · Process Design & Development" to "Gate 3 · Conception et développement du processus",
                "Process flow diagram (APQP)" to "Diagramme de flux du processus (APQP)",
                "Process FMEA (APQP)" to "AMDEC processus (APQP)",
                "Pre-launch control plan (APQP)" to "Plan de surveillance pré-lancement (APQP)",
                "MSA plan (APQP)" to "Plan MSA (APQP)",
                "Standard work, 5S & poka-yoke (Lean)" to "Travail standard, 5S et poka-yoke (Lean)"
            ),
            d(
                "Gate 4 · Validation" to "Gate 4 · Validation",
                "Production trial run (APQP)" to "Essai de production (APQP)",
                "Process capability study, Cpk (APQP)" to "Étude de capabilité du processus, Cpk (APQP)",
                "PPAP submission (APQP)" to "Soumission PPAP (APQP)",
                "Gate 4 review package (Stage-Gate)" to "Dossier de revue du Gate 4 (Stage-Gate)"
            ),
            d(
                "Gate 5 · Launch, Feedback & Closure" to "Gate 5 · Lancement, retour d'expérience et clôture",
                "Launch plan & handover to operations" to "Plan de lancement et transfert aux opérations",
                "Customer feedback & corrective actions (APQP)" to "Retour client et actions correctives (APQP)",
                "Lessons learned / A3 report (Lean)" to "Leçons apprises / rapport A3 (Lean)",
                "Project closure & benefits review (PMBOK)" to "Clôture du projet et revue des bénéfices (PMBOK)"
            )
        )

        Template.APQP -> listOf(
            d(
                "Phase 1 · Plan & Define Program" to "Phase 1 · Planification et définition du programme",
                "Design goals" to "Objectifs de conception",
                "Reliability & quality goals" to "Objectifs de fiabilité et de qualité",
                "Preliminary BOM" to "Nomenclature préliminaire",
                "Preliminary process flow" to "Flux de processus préliminaire",
                "Special characteristics list" to "Liste des caractéristiques spéciales",
                "Product assurance plan" to "Plan d'assurance produit"
            ),
            d(
                "Phase 2 · Product Design & Development" to "Phase 2 · Conception et développement produit",
                "Design FMEA" to "AMDEC conception",
                "Design for manufacturability" to "Conception pour la fabricabilité",
                "Design verification" to "Vérification de la conception",
                "Prototype control plan" to "Plan de surveillance prototype",
                "Engineering drawings" to "Plans d'ingénierie"
            ),
            d(
                "Phase 3 · Process Design & Development" to "Phase 3 · Conception et développement du processus",
                "Packaging standards" to "Normes d'emballage",
                "Process flow chart" to "Diagramme de flux du processus",
                "Process FMEA" to "AMDEC processus",
                "Pre-launch control plan" to "Plan de surveillance pré-lancement",
                "Work instructions" to "Instructions de travail",
                "MSA plan" to "Plan MSA"
            ),
            d(
                "Phase 4 · Product & Process Validation" to "Phase 4 · Validation produit et processus",
                "Production trial run" to "Essai de production",
                "MSA studies" to "Études MSA",
                "Capability studies" to "Études de capabilité",
                "PPAP" to "PPAP",
                "Production validation testing" to "Essais de validation de production"
            ),
            d(
                "Phase 5 · Launch, Feedback & Corrective Action" to "Phase 5 · Lancement, retour d'expérience et actions correctives",
                "Reduced variation" to "Réduction de la variation",
                "Customer satisfaction" to "Satisfaction client",
                "Delivery & service" to "Livraison et service",
                "Lessons learned" to "Leçons apprises"
            )
        )

        Template.STAGE_GATE -> listOf(
            d(
                "Stage 1 · Scoping" to "Étape 1 · Cadrage",
                "Preliminary market & technical assessment" to "Évaluation préliminaire du marché et technique",
                "Idea screen" to "Filtrage de l'idée"
            ),
            d(
                "Stage 2 · Build Business Case" to "Étape 2 · Dossier d'affaires",
                "Product definition" to "Définition du produit",
                "Business case" to "Dossier d'affaires",
                "Project plan" to "Plan de projet"
            ),
            d(
                "Stage 3 · Development" to "Étape 3 · Développement",
                "Detailed design" to "Conception détaillée",
                "Prototype" to "Prototype",
                "Development plan" to "Plan de développement"
            ),
            d(
                "Stage 4 · Testing & Validation" to "Étape 4 · Tests et validation",
                "In-house tests" to "Tests internes",
                "Customer field trials" to "Essais terrain chez le client",
                "Pilot production" to "Production pilote"
            ),
            d(
                "Stage 5 · Launch" to "Étape 5 · Lancement",
                "Market launch" to "Lancement sur le marché",
                "Post-launch review" to "Revue post-lancement"
            )
        )

        Template.SIMPLE -> listOf(d("General" to "Général"))
    }
}
