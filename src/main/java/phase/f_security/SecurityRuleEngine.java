package phase.f_security;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

import compil.util.Debug;
import phase.b_syntax.ast.AstMethod;
import phase.b_syntax.ast.AstNode;
import phase.b_syntax.ast.AstVisitorDefault;
import phase.b_syntax.ast.ExprArrayLookup;
import phase.b_syntax.ast.ExprArrayNew;
import phase.b_syntax.ast.ExprCall;
import phase.b_syntax.ast.ExprLiteralInt;
import phase.b_syntax.ast.ExprOpBin;
import phase.b_syntax.ast.StmtAssign;
import phase.b_syntax.ast.StmtPrint;
import phase.b_syntax.ast.StmtWhile;
import phase.c_semantic.SemanticTree;

/**
 * Moteur de Règles de Sécurité (Security Rule Engine) — Module de Cybersécurité.
 *
 * <p>Ce module fournit un mini-DSL (Domain-Specific Language) interne en Java
 * pour définir et appliquer des règles de sécurité personnalisées sur l'AST
 * du programme MiniJava. Il permet de créer des politiques de sécurité
 * déclaratives inspirées des systèmes comme YARA, Semgrep ou CodeQL.</p>
 *
 * <h2>Architecture :</h2>
 * <p>Le moteur fonctionne en trois étapes :
 * <ol>
 *   <li><b>Définition des règles :</b> L'utilisateur crée des objets
 *       {@link RegleSecurity} avec un identifiant, une description, une
 *       sévérité et un prédicat (condition de déclenchement).</li>
 *   <li><b>Parcours de l'AST :</b> Le moteur visite chaque nœud de l'AST
 *       et évalue toutes les règles enregistrées sur chaque nœud.</li>
 *   <li><b>Rapport :</b> Les violations sont collectées et affichées
 *       dans un rapport structuré.</li>
 * </ol></p>
 *
 * <h2>Exemples de règles prédéfinies :</h2>
 * <ul>
 *   <li>{@code SEC-001} : Interdiction des littéraux magiques (magic numbers)</li>
 *   <li>{@code SEC-002} : Limite de profondeur d'imbrication des boucles</li>
 *   <li>{@code SEC-003} : Détection des opérations à risque de dépassement</li>
 *   <li>{@code SEC-004} : Alertes sur les accès tableau non vérifiés</li>
 * </ul>
 *
 * <h2>Analogie avec les outils existants :</h2>
 * <table>
 *   <tr><th>Notre outil</th><th>Équivalent industrie</th></tr>
 *   <tr><td>RegleSecurity</td><td>YARA Rule / Semgrep Pattern</td></tr>
 *   <tr><td>SecurityRuleEngine</td><td>CodeQL / PMD / SpotBugs</td></tr>
 *   <tr><td>Violation</td><td>Finding / Alert / Issue</td></tr>
 * </table>
 *
 * @author Extension Cybersécurité
 */
public class SecurityRuleEngine extends AstVisitorDefault {

    // ====================================================================
    // CLASSES INTERNES — LE MINI-DSL DE SÉCURITÉ
    // ====================================================================

    /**
     * Représente une règle de sécurité vérifiable sur l'AST.
     *
     * <p>Chaque règle est composée de :
     * <ul>
     *   <li>Un identifiant unique (ex: "SEC-001")</li>
     *   <li>Une description humainement lisible</li>
     *   <li>Un niveau de sévérité</li>
     *   <li>Le type de nœud AST ciblé</li>
     *   <li>Un prédicat (lambda) définissant la condition de déclenchement</li>
     *   <li>Un message de conseil pour la remédiation</li>
     * </ul></p>
     *
     * <p><b>Design Pattern :</b> Strategy Pattern — chaque règle encapsule
     * une stratégie de détection différente via son prédicat.</p>
     *
     * @param id          l'identifiant unique de la règle (ex: "SEC-001").
     * @param description la description de la règle de sécurité.
     * @param severite    le niveau de sévérité ("CRITIQUE", "ÉLEVÉE", "MOYENNE", "FAIBLE").
     * @param typeNoeud   la classe du nœud AST ciblé par cette règle.
     * @param predicat    la condition de déclenchement (retourne true si violation).
     * @param conseil     le message de remédiation.
     */
    public record RegleSecurity(
            String id,
            String description,
            String severite,
            Class<? extends AstNode> typeNoeud,
            Predicate<AstNode> predicat,
            String conseil
    ) {
        @Override
        public String toString() {
            return "[" + id + "] " + description + " (Sévérité: " + severite + ")";
        }
    }

    /**
     * Représente une violation de règle de sécurité détectée.
     *
     * @param regle   la règle violée.
     * @param noeud   le nœud AST en violation.
     * @param contexte le contexte additionnel (nom de méthode, etc.).
     */
    public record Violation(RegleSecurity regle, AstNode noeud, String contexte) {
        @Override
        public String toString() {
            return "[" + regle.severite() + "] " + regle.id()
                    + " : " + regle.description()
                    + " dans " + contexte
                    + " → " + regle.conseil()
                    + " (à " + noeud + ")";
        }
    }

    // ====================================================================
    // CHAMPS
    // ====================================================================

    /** L'arbre sémantique du programme à analyser. */
    private final SemanticTree semanticTree;

    /**
     * Base de règles de sécurité, indexée par le type de nœud ciblé.
     * L'indexation par type permet un dispatch efficace lors du parcours.
     */
    private final Map<Class<? extends AstNode>, List<RegleSecurity>> baseDeRegles;

    /** Liste des violations détectées. */
    private final List<Violation> violations;

    /** Nom de la méthode en cours d'analyse (pour le contexte). */
    private String methodeEnCours;

    /**
     * Profondeur d'imbrication des boucles.
     * Utilisée pour détecter les boucles imbriquées excessivement.
     */
    private int profondeurBoucles;

    // ====================================================================
    // CONSTRUCTEUR
    // ====================================================================

    /**
     * Construit le moteur de règles de sécurité avec les règles par défaut.
     *
     * @param semanticTree l'arbre sémantique du programme.
     */
    public SecurityRuleEngine(final SemanticTree semanticTree) {
        this.semanticTree = semanticTree;
        this.baseDeRegles = new HashMap<>();
        this.violations = new ArrayList<>();
        this.methodeEnCours = "global";
        this.profondeurBoucles = 0;

        // Charger les règles prédéfinies
        chargerReglesPredefinies();
    }

    // ====================================================================
    // INTERFACE PUBLIQUE — DSL D'AJOUT DE RÈGLES
    // ====================================================================

    /**
     * Ajoute une règle de sécurité personnalisée au moteur.
     *
     * <p><b>Utilisation DSL :</b>
     * <pre>
     * moteur.ajouterRegle(new RegleSecurity(
     *     "CUSTOM-001",
     *     "Détection de pattern personnalisé",
     *     "MOYENNE",
     *     ExprOpBin.class,
     *     noeud -&gt; ((ExprOpBin) noeud).op() == MJOperators.TIMES,
     *     "Vérifier l'opération de multiplication"
     * ));
     * </pre></p>
     *
     * @param regle la règle de sécurité à ajouter.
     */
    public void ajouterRegle(final RegleSecurity regle) {
        baseDeRegles
                .computeIfAbsent(regle.typeNoeud(), k -> new ArrayList<>())
                .add(regle);
        Debug.log("[RuleEngine] Règle ajoutée : " + regle.id() + " — " + regle.description());
    }

    /**
     * Exécute toutes les règles de sécurité sur le programme.
     *
     * @return la liste des violations détectées.
     */
    public List<Violation> execute() {
        Debug.log("=== Phase F.6 : Moteur de Règles de Sécurité ===");
        Debug.log("[RuleEngine] " + compterRegles() + " règles chargées");

        // Parcourir l'AST et évaluer les règles sur chaque nœud
        semanticTree.axiom().accept(this);

        afficherRapport();
        return violations;
    }

    /**
     * Retourne la liste des violations détectées.
     *
     * @return les violations.
     */
    public List<Violation> getViolations() {
        return violations;
    }

    // ====================================================================
    // RÈGLES PRÉDÉFINIES
    // ====================================================================

    /**
     * Charge l'ensemble des règles de sécurité prédéfinies.
     *
     * <p>Ces règles couvrent les catégories de vulnérabilités les plus
     * courantes identifiées par l'OWASP et le CERT.</p>
     */
    private void chargerReglesPredefinies() {
        Debug.log("[RuleEngine] Chargement des règles prédéfinies...");

        // ---- SEC-001 : Nombres magiques (Magic Numbers) ----
        // Les nombres magiques rendent le code difficile à auditer et
        // peuvent masquer des failles (tailles de buffer codées en dur, etc.)
        ajouterRegle(new RegleSecurity(
                "SEC-001",
                "Nombre magique détecté (littéral entier > 100 codé en dur)",
                "FAIBLE",
                ExprLiteralInt.class,
                noeud -> {
                    int val = ((ExprLiteralInt) noeud).value();
                    // Les petites constantes (0, 1, 2, 10...) sont acceptables
                    return Math.abs(val) > 100;
                },
                "Extraire les constantes numériques dans des variables nommées pour améliorer la lisibilité et la maintenabilité"
        ));

        // ---- SEC-002 : Boucle while avec littéral true ----
        // Risque de boucle infinie → déni de service (CWE-835)
        ajouterRegle(new RegleSecurity(
                "SEC-002",
                "Boucle while avec condition littérale (risque de boucle infinie)",
                "ÉLEVÉE",
                StmtWhile.class,
                noeud -> {
                    StmtWhile w = (StmtWhile) noeud;
                    return w.test() instanceof phase.b_syntax.ast.ExprLiteralBool;
                },
                "Remplacer le littéral booléen par une condition calculée avec un mécanisme de sortie"
        ));

        // ---- SEC-003 : Multiplication (risque de débordement) ----
        // CWE-190 : Integer Overflow
        ajouterRegle(new RegleSecurity(
                "SEC-003",
                "Opération de multiplication détectée (risque de débordement d'entier)",
                "MOYENNE",
                ExprOpBin.class,
                noeud -> {
                    ExprOpBin op = (ExprOpBin) noeud;
                    return op.op() == compil.util.MJOperators.TIMES;
                },
                "Vérifier que les opérandes sont bornées ou utiliser une multiplication sûre avec vérification de dépassement"
        ));

        // ---- SEC-004 : Accès tableau (risque hors bornes) ----
        // CWE-125/CWE-787 : Out-of-bounds Read/Write
        ajouterRegle(new RegleSecurity(
                "SEC-004",
                "Accès tableau détecté — vérifier que l'index est dans les bornes",
                "MOYENNE",
                ExprArrayLookup.class,
                noeud -> true, // Tout accès tableau est signalé (pour audit)
                "S'assurer que l'index est vérifié (0 <= index < longueur) avant l'accès"
        ));

        // ---- SEC-005 : Allocation de tableau avec taille constante ----
        // CWE-131 : Incorrect Calculation of Buffer Size
        ajouterRegle(new RegleSecurity(
                "SEC-005",
                "Allocation de tableau avec une taille constante — vérifier la suffisance",
                "FAIBLE",
                ExprArrayNew.class,
                noeud -> {
                    ExprArrayNew arr = (ExprArrayNew) noeud;
                    return arr.expForSize() instanceof ExprLiteralInt;
                },
                "Envisager une allocation dynamique basée sur les besoins réels plutôt qu'une taille fixe"
        ));

        // ---- SEC-006 : Appel de méthode (surface d'attaque) ----
        // Chaque appel de méthode publique est un point d'entrée potentiel
        ajouterRegle(new RegleSecurity(
                "SEC-006",
                "Appel de méthode détecté — point d'entrée potentiel pour des données teintées",
                "FAIBLE",
                ExprCall.class,
                noeud -> true, // Signaler tous les appels (mode audit)
                "Valider les arguments avant de les passer à la méthode"
        ));

        // ---- SEC-007 : Affectation directe (pistage des flux de données) ----
        ajouterRegle(new RegleSecurity(
                "SEC-007",
                "Affectation détectée — point de propagation de données potentiellement teintées",
                "FAIBLE",
                StmtAssign.class,
                noeud -> true, // Mode audit : tracer toutes les affectations
                "Vérifier l'origine des données affectées (analyse de teinte)"
        ));

        // ---- SEC-008 : Println comme puits d'information ----
        // CWE-200 : Information Exposure
        ajouterRegle(new RegleSecurity(
                "SEC-008",
                "Sortie println détectée — puits potentiel de fuite d'information",
                "FAIBLE",
                StmtPrint.class,
                noeud -> true,
                "S'assurer qu'aucune donnée sensible n'est envoyée vers la sortie standard"
        ));

        Debug.log("[RuleEngine] " + compterRegles() + " règles prédéfinies chargées");
    }

    // ====================================================================
    // MÉTHODES UTILITAIRES
    // ====================================================================

    /**
     * Compte le nombre total de règles enregistrées.
     *
     * @return le nombre de règles.
     */
    private int compterRegles() {
        return baseDeRegles.values().stream()
                .mapToInt(List::size)
                .sum();
    }

    /**
     * Évalue toutes les règles applicables sur un nœud donné.
     *
     * @param noeud le nœud AST à vérifier.
     */
    private void evaluerRegles(final AstNode noeud) {
        // Chercher les règles correspondant au type exact du nœud
        List<RegleSecurity> reglesApplicables = baseDeRegles.get(noeud.getClass());

        if (reglesApplicables == null) {
            return; // Aucune règle pour ce type de nœud
        }

        // Évaluer chaque règle applicable
        for (RegleSecurity regle : reglesApplicables) {
            try {
                if (regle.predicat().test(noeud)) {
                    Violation v = new Violation(regle, noeud, methodeEnCours);
                    violations.add(v);
                }
            } catch (ClassCastException e) {
                // Protection contre les erreurs de typage dans les prédicats
                Debug.logErr("[RuleEngine] Erreur dans la règle "
                        + regle.id() + " : " + e.getMessage());
            }
        }
    }

    /**
     * Affiche le rapport final des violations.
     */
    private void afficherRapport() {
        Debug.log("=== Rapport du Moteur de Règles de Sécurité ===");
        Debug.log("Règles évaluées     : " + compterRegles());
        Debug.log("Violations détectées : " + violations.size());

        // Regrouper les violations par sévérité
        Map<String, Long> parSeverite = new HashMap<>();
        for (Violation v : violations) {
            parSeverite.merge(v.regle().severite(), 1L, Long::sum);
        }

        for (Map.Entry<String, Long> entry : parSeverite.entrySet()) {
            Debug.log("  " + entry.getKey() + " : " + entry.getValue());
        }

        // Regrouper par identifiant de règle
        Map<String, Long> parRegle = new HashMap<>();
        for (Violation v : violations) {
            parRegle.merge(v.regle().id(), 1L, Long::sum);
        }

        Debug.log("--- Détail par règle ---");
        for (Map.Entry<String, Long> entry : parRegle.entrySet()) {
            Debug.log("  " + entry.getKey() + " : " + entry.getValue() + " violation(s)");
        }

        Debug.log("=== Fin du Rapport de Règles ===");
    }

    // ====================================================================
    // VISITEURS — PARCOURS ET ÉVALUATION
    // ====================================================================

    /**
     * Visite une méthode : met à jour le contexte et évalue les règles.
     */
    @Override
    public void visit(final AstMethod n) {
        String sauvegarde = methodeEnCours;
        methodeEnCours = n.methodId().name();
        evaluerRegles(n);
        defaultVisit(n);
        methodeEnCours = sauvegarde;
    }

    /**
     * Visite une boucle while : gère la profondeur et évalue les règles.
     */
    @Override
    public void visit(final StmtWhile n) {
        profondeurBoucles++;
        if (profondeurBoucles > 3) {
            Debug.log("[SEC-RÈGLES] ⚠ Boucles imbriquées à profondeur "
                    + profondeurBoucles + " — risque de complexité excessive");
        }
        evaluerRegles(n);
        defaultVisit(n);
        profondeurBoucles--;
    }

    /**
     * Visite une expression binaire et évalue les règles.
     */
    @Override
    public void visit(final ExprOpBin n) {
        evaluerRegles(n);
        defaultVisit(n);
    }

    /**
     * Visite un littéral entier et évalue les règles.
     */
    @Override
    public void visit(final ExprLiteralInt n) {
        evaluerRegles(n);
    }

    /**
     * Visite un accès tableau et évalue les règles.
     */
    @Override
    public void visit(final ExprArrayLookup n) {
        evaluerRegles(n);
        defaultVisit(n);
    }

    /**
     * Visite une instanciation de tableau et évalue les règles.
     */
    @Override
    public void visit(final ExprArrayNew n) {
        evaluerRegles(n);
        defaultVisit(n);
    }

    /**
     * Visite un appel de méthode et évalue les règles.
     */
    @Override
    public void visit(final ExprCall n) {
        evaluerRegles(n);
        defaultVisit(n);
    }

    /**
     * Visite une affectation et évalue les règles.
     */
    @Override
    public void visit(final StmtAssign n) {
        evaluerRegles(n);
        defaultVisit(n);
    }

    /**
     * Visite un println et évalue les règles.
     */
    @Override
    public void visit(final StmtPrint n) {
        evaluerRegles(n);
        defaultVisit(n);
    }
}
