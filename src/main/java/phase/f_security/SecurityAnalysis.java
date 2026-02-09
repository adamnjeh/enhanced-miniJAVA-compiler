package phase.f_security;

import java.util.List;

import compil.util.Debug;
import phase.b_syntax.ast.Axiom;
import phase.c_semantic.SemanticTree;
import phase.d_intermediate.IntermediateRepresentation;

/**
 * Orchestrateur de la Phase F — Analyse de Cybersécurité.
 *
 * <p>Ce module est le point d'entrée principal des extensions de cybersécurité
 * du compilateur MiniJava. Il orchestre l'exécution de tous les modules de
 * sécurité dans l'ordre approprié et produit un rapport consolidé.</p>
 *
 * <h2>Pipeline de sécurité :</h2>
 * <pre>
 *  AST (Phase B)
 *   │
 *   ├──► F.1 Analyse de Teinte (TaintAnalysis)
 *   │         └─ Suit la propagation des données non fiables
 *   │
 *   ├──► F.2 Détection de Vulnérabilités (VulnerabilityDetector)
 *   │         └─ Identifie les motifs de code dangereux
 *   │
 *   ├──► F.6 Moteur de Règles (SecurityRuleEngine)
 *   │         └─ Applique des politiques de sécurité personnalisées
 *   │
 *   │
 *  IR (Phase D)
 *   │
 *   ├──► F.3 Obfuscation de Code (CodeObfuscation)
 *   │         └─ Rend le code résistant à l'ingénierie inverse
 *   │
 *   │
 *  MIPS (Phase E)
 *   │
 *   └──► F.4 Durcissement de Sécurité (SecurityHardening)
 *             └─ Injecte des protections bas niveau (canaris, etc.)
 *
 *  Standalone :
 *   └──► F.5 Fuzzer Grammatical (GrammarFuzzer)
 *             └─ Génère des programmes de test pour le compilateur
 * </pre>
 *
 * <h2>Utilisation dans le compilateur :</h2>
 * <p>Cet orchestrateur est appelé depuis {@code compil.Compiler.execute()}
 * après les phases sémantiques et avant/après la génération de code.</p>
 *
 * @author Extension Cybersécurité
 */
public class SecurityAnalysis {

    // ====================================================================
    // CHAMPS
    // ====================================================================

    /** L'arbre sémantique complet. */
    private final SemanticTree semanticTree;

    /** La représentation intermédiaire (peut être null si pas encore générée). */
    private IntermediateRepresentation ir;

    /** Active/désactive l'analyse de teinte. */
    private boolean activerTeinture = true;

    /** Active/désactive la détection de vulnérabilités. */
    private boolean activerDetection = true;

    /** Active/désactive le moteur de règles. */
    private boolean activerRegles = true;

    /** Active/désactive l'obfuscation (désactivé par défaut — modification destructive). */
    private boolean activerObfuscation = false;

    /** Active/désactive le durcissement (nécessite le MipsWriter). */
    private boolean activerDurcissement = true;

    /** Nombre total d'alertes de sécurité détectées. */
    private int totalAlertes;

    // ====================================================================
    // CONSTRUCTEUR
    // ====================================================================

    /**
     * Construit l'orchestrateur d'analyse de sécurité.
     *
     * @param axiom        l'axiome (racine de l'AST).
     * @param semanticTree l'arbre sémantique issu de la phase C.
     */
    public SecurityAnalysis(final Axiom axiom, final SemanticTree semanticTree) {
        this.semanticTree = semanticTree;
        this.ir = null;
        this.totalAlertes = 0;
    }

    // ====================================================================
    // CONFIGURATION
    // ====================================================================

    /**
     * Injecte la représentation intermédiaire pour les analyses post-IR.
     *
     * @param ir la représentation intermédiaire.
     * @return this (pour le chaînage fluide / fluent API).
     */
    public SecurityAnalysis avecIR(final IntermediateRepresentation ir) {
        this.ir = ir;
        return this;
    }

    /**
     * Active ou désactive l'obfuscation de code.
     * <b>Attention :</b> L'obfuscation modifie l'IR de manière irréversible.
     *
     * @param actif true pour activer l'obfuscation.
     * @return this.
     */
    public SecurityAnalysis avecObfuscation(final boolean actif) {
        this.activerObfuscation = actif;
        return this;
    }

    // ====================================================================
    // EXÉCUTION PRINCIPALE
    // ====================================================================

    /**
     * Exécute l'ensemble des analyses de sécurité sur le programme.
     *
     * <p>Les analyses sont exécutées dans l'ordre de dépendance :
     * d'abord les analyses sur l'AST, puis sur l'IR, puis sur le MIPS.</p>
     *
     * @return le nombre total d'alertes de sécurité détectées.
     */
    public int execute() {
        Debug.log("╔══════════════════════════════════════════════════════════╗");
        Debug.log("║     PHASE F — ANALYSE DE CYBERSÉCURITÉ                  ║");
        Debug.log("║     Extensions de sécurité du compilateur MiniJava      ║");
        Debug.log("╚══════════════════════════════════════════════════════════╝");

        // ---- F.1 : Analyse de Teinte ----
        if (activerTeinture) {
            Debug.log("");
            TaintAnalysis taint = new TaintAnalysis(semanticTree);
            List<TaintAnalysis.AlerteSecurite> alertesTeinture = taint.execute();
            totalAlertes += alertesTeinture.size();
        }

        // ---- F.2 : Détection de Vulnérabilités ----
        if (activerDetection) {
            Debug.log("");
            VulnerabilityDetector detector = new VulnerabilityDetector(semanticTree);
            List<VulnerabilityDetector.Vulnerabilite> vulns = detector.execute();
            totalAlertes += vulns.size();
        }

        // ---- F.6 : Moteur de Règles de Sécurité ----
        if (activerRegles) {
            Debug.log("");
            SecurityRuleEngine ruleEngine = new SecurityRuleEngine(semanticTree);
            List<SecurityRuleEngine.Violation> violations = ruleEngine.execute();
            totalAlertes += violations.size();
        }

        // ---- F.3 : Obfuscation de Code (sur l'IR) ----
        if (activerObfuscation && ir != null) {
            Debug.log("");
            new CodeObfuscation(ir).execute();
        }

        // ---- F.4 : Durcissement — Analyse des fonctions vulnérables ----
        if (activerDurcissement && ir != null) {
            Debug.log("");
            SecurityHardening hardening = new SecurityHardening(ir);
            int nbVulnerables = hardening.analyserFonctionsVulnerables();
            Debug.log("[Durcissement] " + nbVulnerables
                    + " fonctions nécessitent un canari de pile");
            Debug.log("[Durcissement] Les routines MIPS de sécurité seront injectées"
                    + " lors de la phase de génération de code");
        }

        // ---- Rapport final consolidé ----
        afficherRapportConsolide();

        return totalAlertes;
    }

    /**
     * Exécute uniquement le fuzzer (indépendant du programme compilé).
     *
     * @param nombre le nombre de programmes à générer.
     * @return la liste des programmes MiniJava générés.
     */
    public List<String> executerFuzzer(final int nombre) {
        Debug.log("");
        Debug.log("╔══════════════════════════════════════════════════════════╗");
        Debug.log("║     F.5 — FUZZER GRAMMATICAL MINIJAVA                   ║");
        Debug.log("╚══════════════════════════════════════════════════════════╝");

        GrammarFuzzer fuzzer = new GrammarFuzzer();
        return fuzzer.genererLot(nombre);
    }

    // ====================================================================
    // RAPPORT CONSOLIDÉ
    // ====================================================================

    /**
     * Affiche le rapport consolidé de toutes les analyses de sécurité.
     */
    private void afficherRapportConsolide() {
        Debug.log("");
        Debug.log("╔══════════════════════════════════════════════════════════╗");
        Debug.log("║     RAPPORT CONSOLIDÉ DE CYBERSÉCURITÉ                  ║");
        Debug.log("╠══════════════════════════════════════════════════════════╣");
        Debug.log("║  Total des alertes de sécurité : " + padRight(String.valueOf(totalAlertes), 22) + "║");
        Debug.log("║                                                          ║");
        Debug.log("║  Modules exécutés :                                      ║");
        Debug.log("║    F.1 Analyse de teinte    : " + padRight(etat(activerTeinture), 26) + "║");
        Debug.log("║    F.2 Détection de vulns   : " + padRight(etat(activerDetection), 26) + "║");
        Debug.log("║    F.3 Obfuscation          : " + padRight(etat(activerObfuscation), 26) + "║");
        Debug.log("║    F.4 Durcissement         : " + padRight(etat(activerDurcissement && ir != null), 26) + "║");
        Debug.log("║    F.5 Fuzzer               : " + padRight("disponible", 26) + "║");
        Debug.log("║    F.6 Moteur de règles     : " + padRight(etat(activerRegles), 26) + "║");
        Debug.log("╚══════════════════════════════════════════════════════════╝");

        if (totalAlertes == 0) {
            Debug.log("✓ Aucune alerte de sécurité détectée.");
        } else {
            Debug.log("⚠ " + totalAlertes + " alerte(s) de sécurité nécessitent une attention.");
        }
    }

    /**
     * Retourne une chaîne indiquant si un module est activé.
     */
    private String etat(boolean actif) {
        return actif ? "✓ activé" : "✗ désactivé";
    }

    /**
     * Complète une chaîne avec des espaces à droite.
     */
    private String padRight(String s, int n) {
        return String.format("%-" + n + "s", s);
    }
}
