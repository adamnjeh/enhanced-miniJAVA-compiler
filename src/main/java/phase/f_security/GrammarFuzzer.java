package phase.f_security;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import compil.util.Debug;

/**
 * Fuzzer basé sur la Grammaire MiniJava — Module de Cybersécurité.
 *
 * <p>Ce module génère automatiquement des programmes MiniJava syntaxiquement
 * valides mais sémantiquement imprévisibles, dans le but de tester la
 * robustesse du compilateur et de détecter des crashs ou des comportements
 * indéfinis.</p>
 *
 * <h2>Principe du fuzzing basé sur la grammaire :</h2>
 * <p>Contrairement au fuzzing aléatoire (qui génère des octets quelconques),
 * le fuzzing grammatical utilise la BNF du langage pour produire des entrées
 * valides. Cela permet d'atteindre des couches profondes du compilateur
 * (analyse sémantique, génération IR, codegen) que des entrées aléatoires
 * ne pourraient jamais traverser (elles seraient rejetées par le parser).</p>
 *
 * <h2>Application en cybersécurité :</h2>
 * <ul>
 *   <li><b>Recherche de bugs compilateur :</b> Un compilateur bugué peut
 *       générer du code incorrect qui introduit des vulnérabilités dans
 *       le binaire final (cf. "Trusting Trust" de Ken Thompson, 1984).</li>
 *   <li><b>Test de robustesse :</b> Vérifier que le compilateur ne crashe
 *       pas sur des programmes extrêmes (imbrication profonde, grands
 *       littéraux, chaînes de méthodes longues).</li>
 *   <li><b>Outils similaires :</b> CSmith (fuzzer de compilateurs C),
 *       AFL/libFuzzer (fuzzing général), Jazzer (fuzzing Java).</li>
 * </ul>
 *
 * <h2>Grammaire MiniJava utilisée :</h2>
 * <pre>
 * Axiom     ::= ClassMain ClassList
 * ClassMain ::= "class" Identifier "{" "public" "static" "void" "main"
 *               "(" "String" "[" "]" Identifier ")" "{" Statement "}" "}"
 * Class     ::= "class" Identifier ["extends" Identifier] "{" ClassBody "}"
 * ...
 * </pre>
 *
 * @author Extension Cybersécurité
 */
public class GrammarFuzzer {

    // ====================================================================
    // CONSTANTES DE CONFIGURATION
    // ====================================================================

    /**
     * Profondeur maximale de récursion pour la génération d'expressions.
     * Empêche la génération de programmes infiniment profonds.
     */
    private static final int PROFONDEUR_MAX = 8;

    /**
     * Nombre maximal de méthodes par classe générée.
     */
    private static final int MAX_METHODES = 5;

    /**
     * Nombre maximal de variables par méthode.
     */
    private static final int MAX_VARIABLES = 4;

    /**
     * Nombre maximal de statements par méthode.
     */
    private static final int MAX_STATEMENTS = 6;

    /**
     * Nombre maximal de classes (hors main) dans le programme.
     */
    private static final int MAX_CLASSES = 3;

    /**
     * Nombre maximal d'arguments par méthode.
     */
    private static final int MAX_ARGS = 3;

    // ====================================================================
    // CHAMPS
    // ====================================================================

    /**
     * Générateur pseudo-aléatoire pour les choix de production.
     * Une graine fixe permet de reproduire un crash trouvé.
     */
    private final Random aleatoire;

    /**
     * Compteur pour générer des identifiants uniques.
     */
    private int compteurId;

    /**
     * Profondeur de récursion actuelle (pour limiter la taille).
     */
    private int profondeurCourante;

    /**
     * Liste des noms de classes déclarées (pour les expressions 'new').
     */
    private final List<String> classesDeclarees;

    /**
     * Liste des variables déclarées dans la portée courante.
     */
    private final List<String> variablesDeclarees;

    /**
     * Liste des méthodes déclarées (pour les appels de méthodes).
     */
    private final List<String> methodesDeclarees;

    /**
     * Nombre de programmes générés (statistique).
     */
    private int nbProgrammesGeneres;

    // ====================================================================
    // CONSTRUCTEUR
    // ====================================================================

    /**
     * Construit un fuzzer avec une graine aléatoire par défaut.
     */
    public GrammarFuzzer() {
        this(System.currentTimeMillis());
    }

    /**
     * Construit un fuzzer avec une graine spécifique (pour reproduction).
     *
     * <p><b>Bonnes pratiques de fuzzing :</b> Toujours enregistrer la graine
     * utilisée pour pouvoir reproduire les crashs trouvés. Les rapports de
     * bugs de sécurité doivent inclure la graine et la version du fuzzer.</p>
     *
     * @param graine la graine pour le générateur aléatoire.
     */
    public GrammarFuzzer(final long graine) {
        this.aleatoire = new Random(graine);
        this.compteurId = 0;
        this.profondeurCourante = 0;
        this.classesDeclarees = new ArrayList<>();
        this.variablesDeclarees = new ArrayList<>();
        this.methodesDeclarees = new ArrayList<>();
        this.nbProgrammesGeneres = 0;
    }

    // ====================================================================
    // INTERFACE PUBLIQUE
    // ====================================================================

    /**
     * Génère un lot de programmes MiniJava pour le fuzzing.
     *
     * @param nombre le nombre de programmes à générer.
     * @return la liste des codes source générés.
     */
    public List<String> genererLot(final int nombre) {
        Debug.log("=== Phase F.5 : Fuzzer Grammatical ===");
        Debug.log("[Fuzzer] Génération de " + nombre + " programmes MiniJava...");

        List<String> programmes = new ArrayList<>();
        for (int i = 0; i < nombre; i++) {
            reinitialiser();
            String programme = genererProgramme();
            programmes.add(programme);
            nbProgrammesGeneres++;
        }

        Debug.log("[Fuzzer] " + nbProgrammesGeneres + " programmes générés avec succès");
        Debug.log("=== Fin du Fuzzer ===");
        return programmes;
    }

    /**
     * Génère un seul programme MiniJava aléatoire.
     *
     * @return le code source MiniJava généré.
     */
    public String genererProgramme() {
        reinitialiser();
        return genererAxiome();
    }

    // ====================================================================
    // MÉTHODES UTILITAIRES
    // ====================================================================

    /**
     * Réinitialise l'état du fuzzer pour un nouveau programme.
     */
    private void reinitialiser() {
        compteurId = 0;
        profondeurCourante = 0;
        classesDeclarees.clear();
        variablesDeclarees.clear();
        methodesDeclarees.clear();
    }

    /**
     * Génère un identifiant unique de classe.
     *
     * @return un nom de classe (ex: "Fuzz_C0", "Fuzz_C1", ...).
     */
    private String genererNomClasse() {
        return "Fuzz_C" + compteurId++;
    }

    /**
     * Génère un identifiant unique de méthode.
     *
     * @return un nom de méthode (ex: "fuzz_m0", "fuzz_m1", ...).
     */
    private String genererNomMethode() {
        return "fuzz_m" + compteurId++;
    }

    /**
     * Génère un identifiant unique de variable.
     *
     * @return un nom de variable (ex: "fuzz_v0", "fuzz_v1", ...).
     */
    private String genererNomVariable() {
        return "fuzz_v" + compteurId++;
    }

    /**
     * Génère un littéral entier aléatoire.
     * Inclut volontairement des cas limites pour tester la robustesse :
     * - Valeurs proches de 0
     * - Valeurs proches des bornes de int32
     * - Valeurs négatives
     *
     * @return une chaîne représentant un entier.
     */
    private String genererEntier() {
        // Cas limites intéressants pour le fuzzing (25% de chance)
        int choix = aleatoire.nextInt(4);
        return switch (choix) {
            case 0 -> String.valueOf(aleatoire.nextInt(100));           // Petit entier normal
            case 1 -> "0";                                              // Zéro (cas limite)
            case 2 -> String.valueOf(aleatoire.nextInt(10000));         // Entier moyen
            case 3 -> String.valueOf(Integer.MAX_VALUE);                // Borne max (overflow ?)
            default -> "42";
        };
    }

    // ====================================================================
    // GÉNÉRATEURS DE PRODUCTIONS (suivent la BNF de MiniJava)
    // ====================================================================

    /**
     * Génère l'axiome : ClassMain suivi d'une liste de classes.
     *
     * <p>Production BNF : {@code Axiom ::= ClassMain ClassList}</p>
     */
    private String genererAxiome() {
        StringBuilder sb = new StringBuilder();

        // Générer la classe main
        sb.append(genererClasseMain());

        // Générer des classes auxiliaires (pour les appels de méthodes)
        int nbClasses = aleatoire.nextInt(MAX_CLASSES + 1);
        for (int i = 0; i < nbClasses; i++) {
            sb.append("\n");
            sb.append(genererClasse());
        }

        return sb.toString();
    }

    /**
     * Génère la classe principale avec la méthode main.
     *
     * <p>Production BNF :
     * {@code ClassMain ::= "class" Identifier "{" "public" "static" "void" "main"
     *                      "(" "String" "[" "]" Identifier ")" "{" Statement "}" "}"}</p>
     */
    private String genererClasseMain() {
        String nomClasse = genererNomClasse();
        String nomParam = genererNomVariable();
        variablesDeclarees.add(nomParam);

        StringBuilder sb = new StringBuilder();
        sb.append("class ").append(nomClasse).append(" {\n");
        sb.append("    public static void main(String[] ").append(nomParam).append(") {\n");
        sb.append("        ").append(genererStatement(2)).append("\n");
        sb.append("    }\n");
        sb.append("}\n");

        return sb.toString();
    }

    /**
     * Génère une classe avec des méthodes et des variables.
     *
     * <p>Production BNF :
     * {@code Class ::= "class" Identifier ["extends" Identifier] "{" ClassBody "}"}</p>
     */
    private String genererClasse() {
        String nomClasse = genererNomClasse();
        classesDeclarees.add(nomClasse);
        List<String> sauvegardeVars = new ArrayList<>(variablesDeclarees);

        StringBuilder sb = new StringBuilder();
        sb.append("class ").append(nomClasse).append(" {\n");

        // Générer des variables de classe
        int nbVars = aleatoire.nextInt(MAX_VARIABLES + 1);
        for (int i = 0; i < nbVars; i++) {
            String type = genererTypeSimple();
            String nom = genererNomVariable();
            variablesDeclarees.add(nom);
            sb.append("    ").append(type).append(" ").append(nom).append(";\n");
        }

        // Générer des méthodes
        int nbMethods = aleatoire.nextInt(MAX_METHODES) + 1;
        for (int i = 0; i < nbMethods; i++) {
            sb.append(genererMethode());
        }

        sb.append("}\n");

        variablesDeclarees.clear();
        variablesDeclarees.addAll(sauvegardeVars);
        return sb.toString();
    }

    /**
     * Génère un type simple (sans tableau) pour les retours de méthodes.
     */
    private String genererTypeSimple() {
        return aleatoire.nextBoolean() ? "int" : "boolean";
    }

    /**
     * Génère une méthode avec ses paramètres, corps et expression de retour.
     *
     * <p>Production BNF :
     * {@code Method ::= "public" Type Identifier "(" FormalArgs ")"
     *                   "{" MethodBody "return" Expression ";" "}"}</p>
     */
    private String genererMethode() {
        String typeRetour = genererTypeSimple();
        String nomMethode = genererNomMethode();
        methodesDeclarees.add(nomMethode);
        List<String> sauvegardeVars = new ArrayList<>(variablesDeclarees);

        StringBuilder sb = new StringBuilder();
        sb.append("    public ").append(typeRetour).append(" ")
                .append(nomMethode).append("(");

        // Paramètres formels
        int nbArgs = aleatoire.nextInt(MAX_ARGS + 1);
        for (int i = 0; i < nbArgs; i++) {
            if (i > 0) sb.append(", ");
            String typeParam = genererTypeSimple();
            String nomParam = genererNomVariable();
            variablesDeclarees.add(nomParam);
            sb.append(typeParam).append(" ").append(nomParam);
        }
        sb.append(") {\n");

        // Variables locales
        int nbLocales = aleatoire.nextInt(MAX_VARIABLES + 1);
        for (int i = 0; i < nbLocales; i++) {
            String type = genererTypeSimple();
            String nom = genererNomVariable();
            variablesDeclarees.add(nom);
            sb.append("        ").append(type).append(" ").append(nom).append(";\n");
        }

        // Statements du corps
        int nbStmts = aleatoire.nextInt(MAX_STATEMENTS + 1);
        for (int i = 0; i < nbStmts; i++) {
            sb.append("        ").append(genererStatement(3)).append("\n");
        }

        // Expression de retour (du bon type)
        sb.append("        return ").append(genererExpressionDeType(typeRetour, 0))
                .append(";\n");

        sb.append("    }\n");

        variablesDeclarees.clear();
        variablesDeclarees.addAll(sauvegardeVars);
        return sb.toString();
    }

    /**
     * Génère une expression du type demandé.
     *
     * @param type         le type MiniJava attendu.
     * @param profondeur   la profondeur courante de récursion.
     * @return une expression valide du type demandé.
     */
    private String genererExpressionDeType(final String type, int profondeur) {
        if ("int".equals(type)) {
            return genererEntier();
        } else if ("boolean".equals(type)) {
            return aleatoire.nextBoolean() ? "true" : "false";
        }
        return genererEntier(); // fallback
    }

    // ====================================================================
    // GÉNÉRATION DES STATEMENTS
    // ====================================================================

    /**
     * Génère un statement MiniJava aléatoire.
     *
     * <p>Production BNF :
     * {@code Statement ::= println | assign | if | while | block}</p>
     *
     * <p><b>Stratégie de fuzzing :</b> On pondère les choix pour favoriser
     * les constructions plus susceptibles de déclencher des bugs :
     * <ul>
     *   <li>Les boucles while imbriquées testent la gestion de la pile</li>
     *   <li>Les blocs profonds testent la gestion des portées</li>
     *   <li>Les println avec des expressions complexes testent l'évaluation</li>
     * </ul></p>
     *
     * @param profondeurMax la profondeur maximale autorisée.
     * @return un statement MiniJava valide.
     */
    private String genererStatement(int profondeurMax) {
        profondeurCourante++;

        // Si profondeur max atteinte, générer un statement simple
        if (profondeurCourante > profondeurMax) {
            profondeurCourante--;
            return genererPrintln();
        }

        String resultat;
        int choix = aleatoire.nextInt(5);
        resultat = switch (choix) {
            case 0 -> genererPrintln();
            case 1 -> genererAssign();
            case 2 -> genererIf(profondeurMax);
            case 3 -> genererWhile(profondeurMax);
            case 4 -> genererBloc(profondeurMax);
            default -> genererPrintln();
        };

        profondeurCourante--;
        return resultat;
    }

    /**
     * Génère un statement println.
     * {@code System.out.println(<expression_int>);}
     */
    private String genererPrintln() {
        return "System.out.println(" + genererExpression(0) + ");";
    }

    /**
     * Génère un statement d'affectation.
     * {@code variable = expression;}
     */
    private String genererAssign() {
        if (variablesDeclarees.isEmpty()) {
            return genererPrintln(); // fallback si pas de variable
        }
        String var = variablesDeclarees.get(aleatoire.nextInt(variablesDeclarees.size()));
        return var + " = " + genererExpression(0) + ";";
    }

    /**
     * Génère un statement if-else.
     * {@code if (condition) stmt1 else stmt2}
     */
    private String genererIf(int profondeurMax) {
        return "if (" + genererExpressionBool(0) + ") "
                + genererStatement(profondeurMax)
                + " else "
                + genererStatement(profondeurMax);
    }

    /**
     * Génère un statement while.
     * {@code while (condition) stmt}
     *
     * <p><b>Fuzzing intéressant :</b> Parfois, la condition générée peut
     * être toujours vraie (while(true)), ce qui teste la détection de
     * boucles infinies par le VulnerabilityDetector.</p>
     */
    private String genererWhile(int profondeurMax) {
        return "while (" + genererExpressionBool(0) + ") "
                + genererStatement(profondeurMax);
    }

    /**
     * Génère un bloc de statements.
     * {@code { stmt1 stmt2 ... }}
     */
    private String genererBloc(int profondeurMax) {
        int nbStmts = aleatoire.nextInt(3) + 1;
        StringBuilder sb = new StringBuilder("{ ");
        for (int i = 0; i < nbStmts; i++) {
            sb.append(genererStatement(profondeurMax)).append(" ");
        }
        sb.append("}");
        return sb.toString();
    }

    // ====================================================================
    // GÉNÉRATION DES EXPRESSIONS
    // ====================================================================

    /**
     * Génère une expression MiniJava aléatoire (de type int).
     *
     * <p>Les expressions générées testent diverses constructions :
     * <ul>
     *   <li>Littéraux (entiers, cas limites)</li>
     *   <li>Opérations binaires (risque de débordement)</li>
     *   <li>Expressions parenthésées (profondeur d'imbrication)</li>
     * </ul></p>
     *
     * @param profondeur la profondeur courante de récursion.
     * @return une expression MiniJava de type int.
     */
    private String genererExpression(int profondeur) {
        // Limiter la profondeur pour éviter les expressions gigantesques
        if (profondeur >= PROFONDEUR_MAX) {
            return genererEntier();
        }

        int choix = aleatoire.nextInt(4);
        return switch (choix) {
            case 0 -> genererEntier();
            case 1 -> "(" + genererExpression(profondeur + 1) + " + "
                    + genererExpression(profondeur + 1) + ")";
            case 2 -> "(" + genererExpression(profondeur + 1) + " * "
                    + genererExpression(profondeur + 1) + ")";
            case 3 -> "(" + genererExpression(profondeur + 1) + " - "
                    + genererExpression(profondeur + 1) + ")";
            default -> genererEntier();
        };
    }

    /**
     * Génère une expression booléenne aléatoire.
     *
     * @param profondeur la profondeur courante.
     * @return une expression MiniJava de type boolean.
     */
    private String genererExpressionBool(int profondeur) {
        if (profondeur >= PROFONDEUR_MAX) {
            return aleatoire.nextBoolean() ? "true" : "false";
        }

        int choix = aleatoire.nextInt(4);
        return switch (choix) {
            case 0 -> aleatoire.nextBoolean() ? "true" : "false";
            case 1 -> "(" + genererExpression(profondeur + 1) + " < "
                    + genererExpression(profondeur + 1) + ")";
            case 2 -> "!(" + genererExpressionBool(profondeur + 1) + ")";
            case 3 -> "(" + genererExpressionBool(profondeur + 1) + " && "
                    + genererExpressionBool(profondeur + 1) + ")";
            default -> "true";
        };
    }
}
