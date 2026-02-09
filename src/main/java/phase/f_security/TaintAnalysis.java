package phase.f_security;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import compil.util.Debug;
import phase.b_syntax.ast.AstMethod;
import phase.b_syntax.ast.AstNode;
import phase.b_syntax.ast.AstVisitorDefault;
import phase.b_syntax.ast.ExprArrayLookup;
import phase.b_syntax.ast.ExprArrayNew;
import phase.b_syntax.ast.ExprCall;
import phase.b_syntax.ast.ExprIdent;
import phase.b_syntax.ast.ExprLiteralBool;
import phase.b_syntax.ast.ExprLiteralInt;
import phase.b_syntax.ast.ExprNew;
import phase.b_syntax.ast.ExprOpBin;
import phase.b_syntax.ast.ExprOpUn;
import phase.b_syntax.ast.KlassMain;
import phase.b_syntax.ast.StmtArrayAssign;
import phase.b_syntax.ast.StmtAssign;
import phase.b_syntax.ast.StmtPrint;
import phase.c_semantic.SemanticTree;

/**
 * Analyse de Teinte (Taint Analysis) — Module de Cybersécurité.
 *
 * <p>Ce module implémente une analyse statique de propagation de teinte
 * ("taint tracking") sur l'AST du programme MiniJava. L'objectif est
 * de suivre le flux des données potentiellement non fiables (teintées)
 * depuis leur source jusqu'à des puits sensibles ("sinks").</p>
 *
 * <h2>Principe de fonctionnement :</h2>
 * <ol>
 *   <li><b>Sources de teinte :</b> Les paramètres de la méthode {@code main}
 *       (entrées utilisateur), les résultats d'appels de méthodes externes,
 *       et les accès tableaux (index potentiellement contrôlé par l'utilisateur).</li>
 *   <li><b>Propagation :</b> La teinte se propage à travers les affectations,
 *       les opérations arithmétiques/logiques, et les appels de méthodes.</li>
 *   <li><b>Puits (Sinks) :</b> Les instructions {@code println}, les index
 *       d'accès tableau, et les arguments d'instanciation de tableaux.</li>
 * </ol>
 *
 * <h2>Application en cybersécurité :</h2>
 * <p>Cette technique est la base des outils d'analyse de sécurité comme
 * Fortify, Checkmarx, ou CodeQL. Elle permet de détecter les vulnérabilités
 * de type injection (SQL, commande, XSS) en identifiant quand des données
 * non sanitisées atteignent des fonctions sensibles.</p>
 *
 * @author Extension Cybersécurité
 */
public class TaintAnalysis extends AstVisitorDefault {

    // ====================================================================
    // CONSTANTES ET ÉNUMÉRATIONS
    // ====================================================================

    /**
     * Niveaux de teinte pour classifier la confiance dans les données.
     * Inspiré des modèles de sécurité multiniveau (Bell-LaPadula).
     */
    public enum TaintLevel {
        /** Donnée sûre, provenant d'une source de confiance (littéral, constante). */
        CLEAN,
        /** Donnée potentiellement contaminée (entrée utilisateur, résultat externe). */
        TAINTED,
        /** Donnée explicitement sanitisée (après vérification de bornes, etc.). */
        SANITIZED
    }

    /**
     * Représente une alerte de sécurité détectée par l'analyse de teinte.
     *
     * @param noeud       le nœud AST où l'alerte est localisée.
     * @param message     la description de la vulnérabilité détectée.
     * @param severite    le niveau de sévérité ("CRITIQUE", "AVERTISSEMENT", "INFO").
     * @param categorie   la catégorie CWE approximative de la vulnérabilité.
     */
    public record AlerteSecurite(AstNode noeud, String message, String severite, String categorie) {
        @Override
        public String toString() {
            return "[" + severite + "] " + categorie + " : " + message
                    + " à " + noeud;
        }
    }

    // ====================================================================
    // CHAMPS DE L'ANALYSE
    // ====================================================================

    /**
     * L'arbre sémantique (AST + table des symboles + attributs de type).
     * Fournit le contexte nécessaire pour résoudre les portées et les types.
     */
    private final SemanticTree semanticTree;

    /**
     * Table de teinte : associe chaque nom de variable à son niveau de teinte.
     * La clé est le nom de la variable dans la portée courante.
     */
    private final Map<String, TaintLevel> tableTeinture;

    /**
     * Attribut synthétisé de teinte pour les expressions de l'AST.
     * Permet de propager la teinte à travers les sous-expressions.
     */
    private final Map<AstNode, TaintLevel> teintureExpression;

    /**
     * Liste des alertes de sécurité détectées pendant l'analyse.
     */
    private final List<AlerteSecurite> alertes;

    /**
     * Ensemble des variables considérées comme sources de teinte.
     * Par défaut, les paramètres de la méthode main (entrées utilisateur).
     */
    private final Set<String> sourcesDeTeinture;

    /**
     * Nom de la méthode en cours d'analyse (pour le contexte des alertes).
     */
    private String methodeEnCours;

    // ====================================================================
    // CONSTRUCTEUR
    // ====================================================================

    /**
     * Construit une analyse de teinte pour le programme MiniJava.
     *
     * @param semanticTree l'arbre sémantique issu de la phase C.
     */
    public TaintAnalysis(final SemanticTree semanticTree) {
        this.semanticTree = semanticTree;
        this.tableTeinture = new HashMap<>();
        this.teintureExpression = new HashMap<>();
        this.alertes = new ArrayList<>();
        this.sourcesDeTeinture = new HashSet<>();
        this.methodeEnCours = null;
    }

    // ====================================================================
    // INTERFACE PUBLIQUE
    // ====================================================================

    /**
     * Exécute l'analyse de teinte complète sur le programme.
     *
     * @return la liste des alertes de sécurité détectées.
     */
    public List<AlerteSecurite> execute() {
        Debug.log("=== Phase F.1 : Analyse de Teinte (Taint Analysis) ===");
        // Lancement du parcours en profondeur de l'AST
        semanticTree.axiom().accept(this);
        // Affichage du rapport
        afficherRapport();
        return alertes;
    }

    /**
     * Ajoute manuellement une variable comme source de teinte.
     * Utile pour marquer les entrées utilisateur ou les données réseau.
     *
     * @param nomVariable le nom de la variable à teinter.
     */
    public void ajouterSourceTeinture(final String nomVariable) {
        sourcesDeTeinture.add(nomVariable);
        tableTeinture.put(nomVariable, TaintLevel.TAINTED);
    }

    /**
     * Retourne la liste des alertes détectées.
     *
     * @return les alertes de sécurité.
     */
    public List<AlerteSecurite> getAlertes() {
        return alertes;
    }

    // ====================================================================
    // MÉTHODES UTILITAIRES (HELPERS)
    // ====================================================================

    /**
     * Récupère le niveau de teinte d'une expression déjà analysée.
     *
     * @param n le nœud AST de l'expression.
     * @return le niveau de teinte, ou CLEAN par défaut si non enregistré.
     */
    private TaintLevel getTeinture(final AstNode n) {
        return teintureExpression.getOrDefault(n, TaintLevel.CLEAN);
    }

    /**
     * Enregistre le niveau de teinte d'une expression.
     *
     * @param n       le nœud AST.
     * @param niveau  le niveau de teinte calculé.
     */
    private void setTeinture(final AstNode n, final TaintLevel niveau) {
        teintureExpression.put(n, niveau);
    }

    /**
     * Combine deux niveaux de teinte selon la règle de propagation :
     * TAINTED domine toujours (si une opérande est teintée, le résultat l'est).
     *
     * <p>Règle : {@code combiner(TAINTED, x) = TAINTED} pour tout x.</p>
     * <p>Règle : {@code combiner(CLEAN, SANITIZED) = SANITIZED}.</p>
     *
     * @param t1 le premier niveau.
     * @param t2 le deuxième niveau.
     * @return le niveau résultant (le plus restrictif).
     */
    private TaintLevel combinerTeinture(final TaintLevel t1, final TaintLevel t2) {
        // TAINTED est le niveau le plus dangereux, il domine tout
        if (t1 == TaintLevel.TAINTED || t2 == TaintLevel.TAINTED) {
            return TaintLevel.TAINTED;
        }
        // SANITIZED est intermédiaire
        if (t1 == TaintLevel.SANITIZED || t2 == TaintLevel.SANITIZED) {
            return TaintLevel.SANITIZED;
        }
        // Les deux sont CLEAN
        return TaintLevel.CLEAN;
    }

    /**
     * Enregistre une alerte de sécurité.
     *
     * @param noeud     le nœud AST en cause.
     * @param message   la description de la vulnérabilité.
     * @param severite  le niveau de sévérité.
     * @param categorie la catégorie de vulnérabilité (ex: CWE-120).
     */
    private void signalerAlerte(final AstNode noeud, final String message,
            final String severite, final String categorie) {
        AlerteSecurite alerte = new AlerteSecurite(noeud, message, severite, categorie);
        alertes.add(alerte);
        Debug.logErr("[SÉCURITÉ] " + alerte);
    }

    /**
     * Affiche le rapport final de l'analyse de teinte.
     */
    private void afficherRapport() {
        Debug.log("=== Rapport d'Analyse de Teinte ===");
        Debug.log("Variables teintées : " + sourcesDeTeinture);
        Debug.log("Nombre d'alertes   : " + alertes.size());
        for (AlerteSecurite a : alertes) {
            Debug.log("  " + a);
        }
        if (alertes.isEmpty()) {
            Debug.log("  Aucune vulnérabilité de teinte détectée.");
        }
        Debug.log("=== Fin du Rapport de Teinte ===");
    }

    // ====================================================================
    // VISITEURS — PARCOURS DE L'AST
    // ====================================================================

    /**
     * Visite la classe principale (main).
     * Le paramètre de main (String[] args) est considéré comme une source
     * de teinte car il représente une entrée utilisateur non fiable.
     *
     * <p><b>Sécurité :</b> En cybersécurité, tout input externe (arguments
     * de ligne de commande, entrées réseau, fichiers) est considéré comme
     * potentiellement malveillant jusqu'à validation explicite.</p>
     */
    @Override
    public void visit(final KlassMain n) {
        methodeEnCours = "main";
        // Le paramètre de main est une entrée utilisateur → teinté
        // En MiniJava, c'est le 2ème Ident du KlassMain
        String nomParam = n.enfants().get(1).label();
        ajouterSourceTeinture(nomParam);
        Debug.log("[Teinte] Source de teinte ajoutée : paramètre main '" + nomParam + "'");
        defaultVisit(n);
    }

    /**
     * Visite une déclaration de méthode.
     * Les paramètres de méthodes publiques sont potentiellement teintés
     * car ils peuvent recevoir des données non fiables de l'appelant.
     */
    @Override
    public void visit(final AstMethod n) {
        String sauvegarde = methodeEnCours;
        methodeEnCours = n.methodId().name();

        // Les paramètres formels des méthodes publiques sont teintés
        // car l'appelant peut fournir des données non validées
        for (AstNode param : n.fargs()) {
            String nomParam = param.enfants().get(1).label();
            ajouterSourceTeinture(nomParam);
            Debug.log("[Teinte] Paramètre teinté dans " + methodeEnCours + " : " + nomParam);
        }

        defaultVisit(n);
        methodeEnCours = sauvegarde;
    }

    // ====================================================================
    // VISITEURS — EXPRESSIONS (calcul de la teinte)
    // ====================================================================

    /**
     * Les littéraux entiers sont toujours CLEAN (valeurs codées en dur).
     * Ils ne peuvent pas être contrôlés par un attaquant.
     */
    @Override
    public void visit(final ExprLiteralInt n) {
        setTeinture(n, TaintLevel.CLEAN);
    }

    /**
     * Les littéraux booléens sont toujours CLEAN.
     */
    @Override
    public void visit(final ExprLiteralBool n) {
        setTeinture(n, TaintLevel.CLEAN);
    }

    /**
     * L'utilisation d'une variable propage sa teinte.
     * Si la variable est dans la table de teinte, on prend son niveau ;
     * sinon, elle est considérée comme CLEAN (variable locale initialisée
     * avec une valeur sûre).
     */
    @Override
    public void visit(final ExprIdent n) {
        String nom = n.varId().name();
        TaintLevel niveau = tableTeinture.getOrDefault(nom, TaintLevel.CLEAN);
        setTeinture(n, niveau);

        // Signaler l'utilisation d'une variable teintée (niveau INFO)
        if (niveau == TaintLevel.TAINTED) {
            Debug.log("[Teinte] Variable teintée utilisée : " + nom + " dans " + methodeEnCours);
        }
    }

    /**
     * Les opérations binaires propagent la teinte :
     * si l'une des opérandes est teintée, le résultat l'est aussi.
     *
     * <p><b>Sécurité :</b> Cette règle est conservatrice mais sûre.
     * Par exemple, {@code tainted_input + 1} reste teinté car l'attaquant
     * contrôle toujours partiellement le résultat.</p>
     */
    @Override
    public void visit(final ExprOpBin n) {
        defaultVisit(n);
        TaintLevel t1 = getTeinture(n.expr1());
        TaintLevel t2 = getTeinture(n.expr2());
        setTeinture(n, combinerTeinture(t1, t2));
    }

    /**
     * Les opérations unaires propagent la teinte de leur opérande.
     * Par exemple, {@code !tainted_bool} reste teinté.
     */
    @Override
    public void visit(final ExprOpUn n) {
        defaultVisit(n);
        setTeinture(n, getTeinture(n.expr()));
    }

    /**
     * Les instanciations d'objets (new) sont considérées comme CLEAN.
     * L'objet est fraîchement créé et n'a pas encore reçu de données teintées.
     */
    @Override
    public void visit(final ExprNew n) {
        setTeinture(n, TaintLevel.CLEAN);
    }

    /**
     * Les appels de méthode : le résultat est teinté si l'un des arguments
     * est teinté (propagation inter-procédurale conservatrice).
     *
     * <p><b>Sécurité :</b> Sans analyse inter-procédurale complète, on suppose
     * que toute méthode qui reçoit des données teintées peut retourner un
     * résultat teinté. C'est une sur-approximation sûre.</p>
     */
    @Override
    public void visit(final ExprCall n) {
        defaultVisit(n);

        // Le receveur peut être teinté
        TaintLevel teinteFusion = getTeinture(n.expForReceiver());

        // Vérifier chaque argument
        for (AstNode arg : n.args()) {
            teinteFusion = combinerTeinture(teinteFusion, getTeinture(arg));
        }

        setTeinture(n, teinteFusion);

        // Alerte si des données teintées sont passées à une méthode
        if (teinteFusion == TaintLevel.TAINTED) {
            signalerAlerte(n,
                    "Données teintées passées à la méthode '" + n.methodId().name()
                            + "' — risque d'injection si la méthode effectue des opérations sensibles",
                    "AVERTISSEMENT", "CWE-20:Validation-Entrées");
        }
    }

    /**
     * L'instanciation de tableau : si la taille est teintée, c'est une
     * vulnérabilité potentielle (allocation contrôlée par l'attaquant).
     *
     * <p><b>Sécurité :</b> Correspond à CWE-789 (Uncontrolled Memory Allocation).
     * Un attaquant pourrait provoquer un déni de service en forçant l'allocation
     * d'un tableau de taille gigantesque.</p>
     */
    @Override
    public void visit(final ExprArrayNew n) {
        defaultVisit(n);
        TaintLevel taille = getTeinture(n.expForSize());
        setTeinture(n, taille);

        if (taille == TaintLevel.TAINTED) {
            signalerAlerte(n,
                    "Taille de tableau contrôlée par des données teintées"
                            + " — risque d'allocation mémoire non contrôlée (déni de service)",
                    "CRITIQUE", "CWE-789:Allocation-Non-Contrôlée");
        }
    }

    /**
     * L'accès tableau : si l'index est teinté, c'est une vulnérabilité
     * potentielle de type dépassement de bornes.
     *
     * <p><b>Sécurité :</b> Correspond à CWE-125/CWE-787 (Out-of-bounds Read/Write).
     * Un attaquant pourrait lire ou écrire en dehors des bornes du tableau.</p>
     */
    @Override
    public void visit(final ExprArrayLookup n) {
        defaultVisit(n);
        TaintLevel tArray = getTeinture(n.expForArray());
        TaintLevel tIndex = getTeinture(n.expForIndex());
        // Le résultat hérite de la teinte du tableau ET de l'index
        setTeinture(n, combinerTeinture(tArray, tIndex));

        if (tIndex == TaintLevel.TAINTED) {
            signalerAlerte(n,
                    "Index de tableau contrôlé par des données teintées"
                            + " — risque de lecture hors bornes",
                    "CRITIQUE", "CWE-125:Lecture-Hors-Bornes");
        }
    }

    // ====================================================================
    // VISITEURS — INSTRUCTIONS (vérification des puits / sinks)
    // ====================================================================

    /**
     * L'affectation propage la teinte de la valeur vers la variable cible.
     *
     * <p><b>Sécurité :</b> C'est le cœur de la propagation de teinte.
     * Si on écrit {@code x = tainted_input}, alors {@code x} devient teinté.</p>
     */
    @Override
    public void visit(final StmtAssign n) {
        defaultVisit(n);
        TaintLevel teinte = getTeinture(n.value());
        String nomVar = n.varId().name();
        tableTeinture.put(nomVar, teinte);
        Debug.log("[Teinte] Affectation : " + nomVar + " ← " + teinte);
    }

    /**
     * L'affectation dans un tableau avec un index teinté est dangereuse.
     *
     * <p><b>Sécurité :</b> Correspond à CWE-787 (Out-of-bounds Write).
     * Un attaquant pourrait écrire à une position mémoire arbitraire.</p>
     */
    @Override
    public void visit(final StmtArrayAssign n) {
        defaultVisit(n);
        TaintLevel tIndex = getTeinture(n.index());
        TaintLevel tValue = getTeinture(n.value());

        if (tIndex == TaintLevel.TAINTED) {
            signalerAlerte(n,
                    "Écriture dans un tableau avec un index contrôlé par des données teintées"
                            + " — risque d'écriture hors bornes",
                    "CRITIQUE", "CWE-787:Écriture-Hors-Bornes");
        }

        // La variable tableau hérite de la teinte de la valeur écrite
        String nomTableau = n.arrayId().name();
        TaintLevel actuelle = tableTeinture.getOrDefault(nomTableau, TaintLevel.CLEAN);
        tableTeinture.put(nomTableau, combinerTeinture(actuelle, tValue));
    }

    /**
     * L'instruction println est un puits (sink) : si la valeur imprimée
     * est teintée, cela peut représenter une fuite d'information.
     *
     * <p><b>Sécurité :</b> Correspond à CWE-200 (Information Exposure).
     * Des données sensibles pourraient être affichées à un utilisateur
     * non autorisé. Dans un contexte web, ce serait du XSS (CWE-79).</p>
     */
    @Override
    public void visit(final StmtPrint n) {
        defaultVisit(n);
        TaintLevel teinte = getTeinture(n.expr());

        if (teinte == TaintLevel.TAINTED) {
            signalerAlerte(n,
                    "Données teintées envoyées vers la sortie (println)"
                            + " — risque de fuite d'information ou d'injection dans la sortie",
                    "AVERTISSEMENT", "CWE-200:Exposition-Information");
        }
    }
}
