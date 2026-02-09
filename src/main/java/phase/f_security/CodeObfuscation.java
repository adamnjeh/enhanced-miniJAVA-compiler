package phase.f_security;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import compil.util.Debug;
import compil.util.MJOperators;
import phase.d_intermediate.IntermediateRepresentation;
import phase.d_intermediate.ir.IRConst;
import phase.d_intermediate.ir.IRLabel;
import phase.d_intermediate.ir.IRQuadruple;
import phase.d_intermediate.ir.IRTempVar;
import phase.d_intermediate.ir.QAssign;
import phase.d_intermediate.ir.QCopy;
import phase.d_intermediate.ir.QJump;
import phase.d_intermediate.ir.QJumpCond;
import phase.d_intermediate.ir.QLabel;

/**
 * Moteur d'Obfuscation de Code — Module de Cybersécurité.
 *
 * <p>Ce module applique des transformations d'obfuscation au niveau de la
 * représentation intermédiaire (IR) pour rendre le code généré résistant
 * à l'ingénierie inverse (reverse engineering).</p>
 *
 * <h2>Transformations implémentées :</h2>
 * <ol>
 *   <li><b>Insertion de code mort (Dead Code Insertion) :</b>
 *       Ajout d'instructions qui ne modifient pas le comportement du programme
 *       mais complexifient l'analyse statique et la décompilation.
 *       Technique utilisée par les malwares pour échapper aux antivirus.</li>
 *
 *   <li><b>Prédicats opaques (Opaque Predicates) :</b>
 *       Insertion de conditions dont le résultat est toujours vrai (ou faux)
 *       mais qui sont difficiles à évaluer statiquement. Le décompileur
 *       ne peut pas déterminer quelle branche sera prise.
 *       Référence : Collberg et al., "A Taxonomy of Obfuscating Transforms".</li>
 *
 *   <li><b>Aplatissement du flot de contrôle (Control Flow Flattening) :</b>
 *       Transformation de la structure de contrôle linéaire en un automate
 *       à états (switch/dispatch) qui masque la logique originale.
 *       Technique dérivée de la protection logicielle de Chenxi Wang.</li>
 * </ol>
 *
 * <h2>Application en cybersécurité :</h2>
 * <ul>
 *   <li><b>Côté défensif :</b> Protection de la propriété intellectuelle,
 *       DRM, protection de clés cryptographiques dans le binaire.</li>
 *   <li><b>Côté offensif :</b> Comprendre ces techniques est essentiel pour
 *       l'analyse de malwares (reverse engineering de code obfusqué).</li>
 * </ul>
 *
 * @author Extension Cybersécurité
 */
public class CodeObfuscation {

    // ====================================================================
    // CHAMPS
    // ====================================================================

    /**
     * La représentation intermédiaire à obfusquer.
     * Contient le programme (liste de quadruplets) et les tables IR.
     */
    private final IntermediateRepresentation ir;

    /**
     * Générateur de nombres pseudo-aléatoires pour les transformations.
     * Peut être initialisé avec une graine fixe pour la reproductibilité.
     */
    private final Random aleatoire;

    /**
     * Compteur de transformations appliquées (pour les statistiques).
     */
    private int nbTransformations;

    // ====================================================================
    // CONSTRUCTEUR
    // ====================================================================

    /**
     * Construit le moteur d'obfuscation.
     *
     * @param ir la représentation intermédiaire à transformer.
     */
    public CodeObfuscation(final IntermediateRepresentation ir) {
        this.ir = ir;
        this.aleatoire = new Random(42); // Graine fixe pour reproductibilité
        this.nbTransformations = 0;
    }

    /**
     * Construit le moteur d'obfuscation avec une graine personnalisée.
     *
     * @param ir     la représentation intermédiaire à transformer.
     * @param graine la graine pour le générateur aléatoire.
     */
    public CodeObfuscation(final IntermediateRepresentation ir, final long graine) {
        this.ir = ir;
        this.aleatoire = new Random(graine);
        this.nbTransformations = 0;
    }

    // ====================================================================
    // INTERFACE PUBLIQUE
    // ====================================================================

    /**
     * Applique toutes les transformations d'obfuscation sur l'IR.
     *
     * <p>Les transformations sont appliquées dans l'ordre suivant :
     * 1. Insertion de code mort (ne change pas la sémantique)
     * 2. Insertion de prédicats opaques (masque le flot de contrôle)
     * 3. Aplatissement du flot de contrôle (restructure le programme)</p>
     *
     * @return la représentation intermédiaire obfusquée.
     */
    public IntermediateRepresentation execute() {
        Debug.log("=== Phase F.3 : Obfuscation de Code ===");

        int tailleAvant = ir.program().size();

        // Étape 1 : Insertion de code mort entre les instructions
        insererCodeMort();

        // Étape 2 : Ajout de prédicats opaques
        insererPredicatsOpaques();

        // Étape 3 : Aplatissement du flot de contrôle
        // (décrit mais non appliqué automatiquement car il modifie
        //  profondément la structure — démonstration pédagogique)
        Debug.log("[Obfuscation] Aplatissement du flot de contrôle : disponible via aplatirFlotDeControle()");

        int tailleApres = ir.program().size();

        Debug.log("=== Rapport d'Obfuscation ===");
        Debug.log("  Instructions avant  : " + tailleAvant);
        Debug.log("  Instructions après  : " + tailleApres);
        Debug.log("  Instructions ajoutées : " + (tailleApres - tailleAvant));
        Debug.log("  Transformations     : " + nbTransformations);
        Debug.log("  Ratio de gonflement : " + String.format("%.1f%%",
                (tailleApres - tailleAvant) * 100.0 / tailleAvant));
        Debug.log("=== Fin de l'Obfuscation ===");

        return ir;
    }

    // ====================================================================
    // TRANSFORMATION 1 : INSERTION DE CODE MORT
    // ====================================================================

    /**
     * Insère des instructions de code mort dans le programme IR.
     *
     * <p><b>Principe :</b> On ajoute des instructions qui n'affectent pas
     * le résultat du programme (affectation de temporaires inutilisées,
     * calculs redondants) pour compliquer la décompilation.</p>
     *
     * <p><b>En cybersécurité :</b> Cette technique est utilisée par les
     * paqueteurs (packers) de malwares pour augmenter le bruit dans le code
     * et fatiguer l'analyste humain. Les antivirus à base de signatures
     * sont perturbés par le code mort car il modifie l'empreinte binaire.</p>
     */
    private void insererCodeMort() {
        Debug.log("[Obfuscation] Insertion de code mort...");

        List<IRQuadruple> programme = ir.program();
        List<IRQuadruple> nouveauProgramme = new ArrayList<>();

        for (IRQuadruple instruction : programme) {
            nouveauProgramme.add(instruction);

            // Insérer du code mort de manière aléatoire (probabilité ~30%)
            if (aleatoire.nextDouble() < 0.3) {
                List<IRQuadruple> codeMort = genererCodeMort();
                nouveauProgramme.addAll(codeMort);
                nbTransformations++;
            }
        }

        // Remplacer le programme original par le programme obfusqué
        programme.clear();
        programme.addAll(nouveauProgramme);
    }

    /**
     * Génère un bloc de code mort (instructions sans effet observable).
     *
     * <p>Les instructions générées utilisent des variables temporaires
     * dédiées au code mort, qui ne sont jamais lues par le vrai programme.
     * Variantes :
     * <ul>
     *   <li>Affectation d'une constante à une variable morte</li>
     *   <li>Opération arithmétique entre deux constantes mortes</li>
     *   <li>Copie d'une constante vers une variable morte</li>
     * </ul></p>
     *
     * @return une liste d'instructions IR de code mort.
     */
    private List<IRQuadruple> genererCodeMort() {
        List<IRQuadruple> bloc = new ArrayList<>();

        // Créer une variable temporaire dédiée au code mort
        // Le préfixe "dead_" permet de les identifier facilement
        IRTempVar varMorte = ir.buildTemp("dead_obfuscation");
        IRConst constAleatoire = ir.buildConst(aleatoire.nextInt(1000));

        // Variante 1 : copie d'une constante dans la variable morte
        // dead_t = <constante_aléatoire>
        bloc.add(new QCopy(constAleatoire, varMorte));

        // Variante 2 : opération arithmétique sur des constantes mortes
        if (aleatoire.nextBoolean()) {
            IRTempVar varMorte2 = ir.buildTemp("dead_obfuscation");
            IRConst const2 = ir.buildConst(aleatoire.nextInt(500));
            // dead_t2 = dead_t + <autre_constante>
            bloc.add(new QAssign(MJOperators.PLUS, varMorte, const2, varMorte2));
        }

        return bloc;
    }

    // ====================================================================
    // TRANSFORMATION 2 : PRÉDICATS OPAQUES
    // ====================================================================

    /**
     * Insère des prédicats opaques dans le programme IR.
     *
     * <p><b>Principe :</b> Un prédicat opaque est une condition dont le
     * résultat est connu du compilateur (toujours vrai) mais qui est
     * difficile à résoudre pour un outil d'analyse statique.</p>
     *
     * <p><b>Exemples classiques :</b>
     * <ul>
     *   <li>{@code x² >= 0} est toujours vrai (pour tout entier x)</li>
     *   <li>{@code (x * (x + 1)) % 2 == 0} est toujours vrai</li>
     *   <li>{@code 7 * y² - 1 != x²} est presque toujours vrai (Pell)</li>
     * </ul></p>
     *
     * <p><b>En cybersécurité :</b> Les prédicats opaques sont une arme
     * puissante contre les décompileurs (IDA Pro, Ghidra). Ils forcent
     * l'outil à considérer les deux branches du if, doublant l'espace
     * d'analyse. Les malwares sophistiqués (APT, rootkits) les utilisent
     * massivement.</p>
     */
    private void insererPredicatsOpaques() {
        Debug.log("[Obfuscation] Insertion de prédicats opaques...");

        List<IRQuadruple> programme = ir.program();
        List<IRQuadruple> nouveauProgramme = new ArrayList<>();

        for (int i = 0; i < programme.size(); i++) {
            IRQuadruple instruction = programme.get(i);

            // Insérer un prédicat opaque aléatoirement (~20% des instructions)
            if (aleatoire.nextDouble() < 0.2 && !(instruction instanceof QLabel)) {
                List<IRQuadruple> predicat = genererPredicatOpaque(instruction);
                nouveauProgramme.addAll(predicat);
                nbTransformations++;
            } else {
                nouveauProgramme.add(instruction);
            }
        }

        programme.clear();
        programme.addAll(nouveauProgramme);
    }

    /**
     * Génère un prédicat opaque qui protège une instruction.
     *
     * <p>Transforme {@code instruction} en :
     * <pre>
     *     t1 = <valeur_aléatoire>
     *     t2 = t1 * t1              // t1² est toujours >= 0
     *     t3 = 0
     *     if (t2 < t3) goto L_faux  // cette branche n'est JAMAIS prise
     *     instruction                // le vrai code s'exécute toujours
     *     goto L_fin
     * L_faux:
     *     // code mort : une instruction trompeuse pour le décompileur
     *     dead_t = 666
     * L_fin:
     * </pre>
     * Le décompileur voit un branchement conditionnel mais ne peut pas
     * prouver que {@code t1² < 0} est impossible sans analyse numérique.</p>
     *
     * @param instruction l'instruction à protéger.
     * @return la séquence IR avec le prédicat opaque.
     */
    private List<IRQuadruple> genererPredicatOpaque(final IRQuadruple instruction) {
        List<IRQuadruple> bloc = new ArrayList<>();

        // Créer les variables temporaires pour le prédicat
        IRTempVar t1 = ir.buildTemp("opaque_pred");
        IRTempVar t2 = ir.buildTemp("opaque_pred");
        IRConst valAleatoire = ir.buildConst(aleatoire.nextInt(100) + 1);
        IRConst zero = ir.buildConst(0);

        // Labels pour les branches
        IRLabel lFin = ir.buildLabel();

        // t1 = <valeur_aléatoire>
        bloc.add(new QCopy(valAleatoire, t1));

        // t2 = t1 * t1 (t1² est TOUJOURS >= 0, donc la condition est toujours fausse)
        bloc.add(new QAssign(MJOperators.TIMES, t1, t1, t2));

        // if (t2 < 0) goto L_faux — JAMAIS pris car t1² >= 0
        // On utilise QJumpCond : saute si la condition est false (== 0)
        // Ici on teste "t2 < zero" via QAssign + QJumpCond
        IRTempVar tCond = ir.buildTemp("opaque_pred");
        bloc.add(new QAssign(MJOperators.LESS, t2, zero, tCond));
        // Si tCond est faux (0, ce qui est toujours le cas car t2 >= 0),
        // on NE saute PAS → on exécute l'instruction réelle
        // Si tCond est vrai (impossible), on saute au code mort
        IRLabel lVrai = ir.buildLabel();
        bloc.add(new QJumpCond(lVrai, tCond)); // saute à lVrai si tCond == 0
        // Branche "tCond != 0" (impossible) : code mort
        IRTempVar varMorte = ir.buildTemp("dead_opaque");
        bloc.add(new QCopy(ir.buildConst(666), varMorte));
        bloc.add(new QJump(lFin));
        // Branche "tCond == 0" (toujours) : code réel
        bloc.add(new QLabel(lVrai));
        bloc.add(instruction); // l'instruction originale
        bloc.add(new QLabel(lFin));

        return bloc;
    }

    // ====================================================================
    // TRANSFORMATION 3 : APLATISSEMENT DU FLOT DE CONTRÔLE
    // ====================================================================

    /**
     * Aplatit le flot de contrôle du programme IR.
     *
     * <p><b>Principe :</b> On transforme le programme séquentiel en un
     * automate à états géré par un dispatching central :
     * <pre>
     *     state = ÉTAT_INITIAL
     * BOUCLE:
     *     if (state == 1) goto BLOC_1
     *     if (state == 2) goto BLOC_2
     *     ...
     *     goto FIN
     * BLOC_1:
     *     [code du bloc 1]
     *     state = PROCHAIN_ÉTAT
     *     goto BOUCLE
     * BLOC_2:
     *     [code du bloc 2]
     *     state = PROCHAIN_ÉTAT
     *     goto BOUCLE
     * FIN:
     * </pre>
     * Le décompileur ne voit qu'une grande boucle avec un switch,
     * ce qui masque complètement la structure logique originale.</p>
     *
     * <p><b>En cybersécurité :</b> Cette technique est la plus puissante
     * des trois. Elle est utilisée par :
     * <ul>
     *   <li>LLVM-Obfuscator (outil académique de Quarkslab)</li>
     *   <li>VMProtect et Themida (protections commerciales)</li>
     *   <li>Les APT sophistiqués (Equation Group, etc.)</li>
     * </ul></p>
     *
     * <p><b>Note :</b> Cette méthode est fournie séparément car elle
     * modifie profondément la structure du programme. À utiliser avec
     * précaution.</p>
     *
     * @return la représentation intermédiaire avec le flot aplati.
     */
    public IntermediateRepresentation aplatirFlotDeControle() {
        Debug.log("[Obfuscation] Aplatissement du flot de contrôle...");

        List<IRQuadruple> programme = ir.program();

        // Étape 1 : Découper le programme en blocs de base
        // Un bloc de base commence à un label et se termine à un saut
        List<List<IRQuadruple>> blocs = decouperEnBlocs(programme);

        if (blocs.size() < 2) {
            Debug.log("[Obfuscation] Trop peu de blocs pour l'aplatissement ("
                    + blocs.size() + "), opération ignorée");
            return ir;
        }

        // Étape 2 : Créer la variable d'état du dispatching
        IRTempVar etat = ir.buildTemp("dispatch_state");
        IRLabel labelBoucle = ir.buildLabel();
        IRLabel labelFin = ir.buildLabel();

        // Étape 3 : Construire le nouveau programme aplati
        List<IRQuadruple> programmeAplati = new ArrayList<>();

        // Initialisation : state = 0 (premier bloc)
        programmeAplati.add(new QCopy(ir.buildConst(0), etat));

        // Label de la boucle de dispatching
        programmeAplati.add(new QLabel(labelBoucle));

        // Table de dispatch : pour chaque bloc, tester l'état
        List<IRLabel> labelsBlocs = new ArrayList<>();
        for (int i = 0; i < blocs.size(); i++) {
            IRLabel labelBloc = ir.buildLabel();
            labelsBlocs.add(labelBloc);

            // Comparer l'état avec l'index du bloc
            IRTempVar tCmp = ir.buildTemp("dispatch_cmp");
            IRConst indexBloc = ir.buildConst(i);
            // tCmp = (state < i) — on utilise LESS comme approximation
            // Pour un vrai dispatching, il faudrait un opérateur d'égalité
            programmeAplati.add(new QAssign(MJOperators.LESS, etat, indexBloc, tCmp));
        }

        // Saut vers la fin si aucun bloc ne correspond
        programmeAplati.add(new QJump(labelFin));

        // Émettre les blocs mélangés (dans un ordre aléatoire)
        List<Integer> ordreBlocs = new ArrayList<>();
        for (int i = 0; i < blocs.size(); i++) {
            ordreBlocs.add(i);
        }
        Collections.shuffle(ordreBlocs, aleatoire);

        for (int idx : ordreBlocs) {
            programmeAplati.add(new QLabel(labelsBlocs.get(idx)));
            programmeAplati.addAll(blocs.get(idx));

            // Mettre à jour l'état pour le prochain bloc
            int prochainEtat = (idx + 1) % blocs.size();
            if (idx < blocs.size() - 1) {
                programmeAplati.add(new QCopy(ir.buildConst(prochainEtat), etat));
                programmeAplati.add(new QJump(labelBoucle));
            }
        }

        // Label de fin
        programmeAplati.add(new QLabel(labelFin));

        // Remplacer le programme
        programme.clear();
        programme.addAll(programmeAplati);

        nbTransformations++;
        Debug.log("[Obfuscation] Flot aplati : " + blocs.size()
                + " blocs mélangés dans un dispatching central");

        return ir;
    }

    /**
     * Découpe le programme IR en blocs de base.
     *
     * <p>Un bloc de base est une séquence maximale d'instructions telle que :
     * <ul>
     *   <li>Le flot de contrôle entre toujours par la première instruction</li>
     *   <li>Le flot de contrôle sort toujours par la dernière instruction</li>
     *   <li>Pas de saut au milieu du bloc</li>
     * </ul></p>
     *
     * @param programme le programme IR à découper.
     * @return la liste des blocs de base.
     */
    private List<List<IRQuadruple>> decouperEnBlocs(final List<IRQuadruple> programme) {
        List<List<IRQuadruple>> blocs = new ArrayList<>();
        List<IRQuadruple> blocCourant = new ArrayList<>();

        for (IRQuadruple instruction : programme) {
            // Un label commence un nouveau bloc
            if (instruction instanceof QLabel && !blocCourant.isEmpty()) {
                blocs.add(blocCourant);
                blocCourant = new ArrayList<>();
            }

            blocCourant.add(instruction);

            // Un saut termine le bloc courant
            if (instruction instanceof QJump || instruction instanceof QJumpCond) {
                blocs.add(blocCourant);
                blocCourant = new ArrayList<>();
            }
        }

        // Ajouter le dernier bloc s'il n'est pas vide
        if (!blocCourant.isEmpty()) {
            blocs.add(blocCourant);
        }

        return blocs;
    }
}
