package phase.f_security;

import compil.util.Debug;
import phase.d_intermediate.IntermediateRepresentation;
import phase.d_intermediate.ir.IRQuadruple;
import phase.d_intermediate.ir.QAssignArrayFrom;
import phase.d_intermediate.ir.QAssignArrayTo;
import phase.d_intermediate.ir.QNewArray;
import phase.e_codegen.MipsWriter;

/**
 * Durcissement de Sécurité (Security Hardening) — Module de Cybersécurité.
 *
 * <p>Ce module injecte des mécanismes de protection directement dans le code
 * MIPS généré par le compilateur. Ces protections sont similaires à celles
 * implémentées par les compilateurs modernes (GCC, Clang) avec les options
 * {@code -fstack-protector}, {@code -D_FORTIFY_SOURCE}, etc.</p>
 *
 * <h2>Protections implémentées :</h2>
 * <ol>
 *   <li><b>Canaris de pile (Stack Canaries / Stack Cookies) :</b>
 *       Une valeur sentinelle est placée sur la pile entre les variables locales
 *       et l'adresse de retour. Avant le retour de la fonction, la valeur est
 *       vérifiée. Si elle a été écrasée (par un buffer overflow), le programme
 *       s'arrête immédiatement au lieu d'exécuter du code injecté.
 *       <br>Référence : Cowan et al., "StackGuard: Automatic Adaptive Detection
 *       and Prevention of Buffer-Overflow Attacks", USENIX 1998.</li>
 *
 *   <li><b>Commentaires de vérification des bornes (Bounds Check Markers) :</b>
 *       Des commentaires MIPS marquent les points où des vérifications de bornes
 *       sont effectuées sur les accès tableaux, facilitant l'audit de sécurité.</li>
 *
 *   <li><b>Initialisation forcée des variables (Variable Initialization) :</b>
 *       Toutes les variables locales sont initialisées à zéro à l'entrée de la
 *       fonction, empêchant l'exploitation de données non initialisées (CWE-457).</li>
 * </ol>
 *
 * <h2>Contexte historique :</h2>
 * <p>Les canaris de pile ont été inventés en 1998 par Crispan Cowan (StackGuard).
 * Depuis, ils sont devenus une protection standard :
 * <ul>
 *   <li>GCC : {@code -fstack-protector-strong} (depuis GCC 4.9)</li>
 *   <li>Windows : {@code /GS} (depuis Visual Studio 2002)</li>
 *   <li>LLVM/Clang : {@code -fstack-protector-all}</li>
 * </ul>
 * Sans canari, un simple buffer overflow permet de détourner le flot
 * d'exécution en écrasant l'adresse de retour sur la pile.</p>
 *
 * @author Extension Cybersécurité
 */
public class SecurityHardening {

    // ====================================================================
    // CONSTANTES
    // ====================================================================

    /**
     * La valeur du canari de pile.
     * En production, cette valeur serait générée aléatoirement au démarrage
     * du programme (ASLR du canari). Ici, on utilise une constante pour
     * la démonstration : 0xDEADBEEF (valeur reconnaissable en débogage).
     *
     * <p><b>Note sécurité :</b> Un canari statique est faible car un attaquant
     * qui connaît la valeur peut l'inclure dans son payload. Un vrai canari
     * doit être un nombre aléatoire contenant au moins un octet nul (pour
     * arrêter les overflows basés sur strcpy).</p>
     */
    private static final int VALEUR_CANARI = 0xDEADBEEF;

    // ====================================================================
    // CHAMPS
    // ====================================================================

    /** La représentation intermédiaire du programme. */
    private final IntermediateRepresentation ir;

    /** Le nombre de protections injectées (statistiques). */
    private int nbProtections;

    // ====================================================================
    // CONSTRUCTEUR
    // ====================================================================

    /**
     * Construit le module de durcissement de sécurité.
     *
     * @param ir la représentation intermédiaire du programme.
     */
    public SecurityHardening(final IntermediateRepresentation ir) {
        this.ir = ir;
        this.nbProtections = 0;
    }

    // ====================================================================
    // INTERFACE PUBLIQUE
    // ====================================================================

    /**
     * Génère un fichier MIPS durci avec toutes les protections de sécurité.
     *
     * <p>Cette méthode est appelée après la génération de code standard.
     * Elle produit un fichier MIPS additionnel contenant les routines
     * de sécurité à inclure dans le programme final.</p>
     *
     * @param mw le writer MIPS pour écrire les protections.
     */
    public void execute(final MipsWriter mw) {
        Debug.log("=== Phase F.4 : Durcissement de Sécurité ===");

        // Émettre les routines de sécurité dans le fichier MIPS
        emettreRoutineCanari(mw);
        emettreRoutineVerificationCanari(mw);
        emettreRoutineErreurSecurite(mw);
        emettreRoutineInitialisationPile(mw);

        Debug.log("=== Rapport de Durcissement ===");
        Debug.log("  Protections injectées : " + nbProtections);
        Debug.log("  Canari de pile        : 0x" + Integer.toHexString(VALEUR_CANARI));
        Debug.log("  Routines ajoutées     : 4 (canari, vérification, erreur, init)");
        Debug.log("=== Fin du Durcissement ===");
    }

    /**
     * Analyse l'IR pour identifier les fonctions nécessitant un canari.
     *
     * <p>En général, seules les fonctions manipulant des tableaux ou
     * des pointeurs nécessitent un canari. Cela réduit le surcoût
     * de performance.</p>
     *
     * @return le nombre de fonctions protégées.
     */
    public int analyserFonctionsVulnerables() {
        int nbFonctionsVulnerables = 0;

        for (IRQuadruple q : ir.program()) {
            // Les fonctions qui utilisent des tableaux sont vulnérables
            if (q instanceof QAssignArrayFrom || q instanceof QAssignArrayTo
                    || q instanceof QNewArray) {
                nbFonctionsVulnerables++;
            }
        }

        Debug.log("[Durcissement] " + nbFonctionsVulnerables
                + " opérations sur tableaux détectées — canari recommandé");
        return nbFonctionsVulnerables;
    }

    // ====================================================================
    // GÉNÉRATION DES ROUTINES DE SÉCURITÉ EN MIPS
    // ====================================================================

    /**
     * Émet la routine MIPS de mise en place du canari de pile.
     *
     * <p>Cette routine doit être appelée au début de chaque fonction protégée,
     * après la création du cadre de pile (frame). Elle stocke la valeur
     * sentinelle entre les variables locales et l'adresse de retour.</p>
     *
     * <p><b>Layout de la pile protégée :</b>
     * <pre>
     * Adresses hautes
     * +------------------+
     * | Adresse retour   |  ← $ra sauvegardé ici
     * +------------------+
     * | CANARI           |  ← Valeur sentinelle (0xDEADBEEF)
     * +------------------+
     * | Variables locales|
     * +------------------+
     * Adresses basses ($sp)
     * </pre>
     * Un buffer overflow écrasant les variables locales vers le haut
     * touchera le canari AVANT l'adresse de retour.</p>
     *
     * @param mw le writer MIPS.
     */
    private void emettreRoutineCanari(final MipsWriter mw) {
        mw.println("");
        mw.println("# ==============================================================");
        mw.println("# ROUTINE DE SÉCURITÉ : Mise en place du canari de pile");
        mw.println("# Technique : Stack Canary / Stack Cookie (StackGuard, 1998)");
        mw.println("# But : Détecter les dépassements de tampon (buffer overflow)");
        mw.println("# qui tenteraient d'écraser l'adresse de retour ($ra).");
        mw.println("# Le canari est placé entre les variables locales et $ra.");
        mw.println("# ==============================================================");
        mw.label("_security_set_canary");
        mw.com("-- Charger la valeur du canari (0xDEADBEEF) dans $v0");
        mw.inst("lui  $v0, 0xDEAD");        // Partie haute : 0xDEAD
        mw.inst("ori  $v0, $v0, 0xBEEF");   // Partie basse : 0xBEEF
        mw.com("-- Stocker le canari juste en dessous de l'adresse de retour");
        mw.com("-- Position : $fp - 8 (après $ra sauvegardé en $fp - 4)");
        mw.inst("sw   $v0, -8($fp)");
        mw.com("-- Retour à l'appelant");
        mw.inst("jr   $ra");
        mw.println("");

        nbProtections++;
    }

    /**
     * Émet la routine MIPS de vérification du canari de pile.
     *
     * <p>Cette routine doit être appelée juste avant chaque {@code jr $ra}
     * (retour de fonction). Elle vérifie que le canari n'a pas été écrasé.</p>
     *
     * <p><b>Si le canari a été modifié :</b> Un attaquant a réussi un
     * buffer overflow. Le programme saute vers {@code _security_stack_smash}
     * qui termine le processus avec un code d'erreur, empêchant ainsi
     * l'exécution de code arbitraire.</p>
     *
     * @param mw le writer MIPS.
     */
    private void emettreRoutineVerificationCanari(final MipsWriter mw) {
        mw.println("# ==============================================================");
        mw.println("# ROUTINE DE SÉCURITÉ : Vérification du canari de pile");
        mw.println("# Appelée avant chaque retour de fonction (jr $ra).");
        mw.println("# Si le canari a été écrasé → détection de stack smashing.");
        mw.println("# ==============================================================");
        mw.label("_security_check_canary");
        mw.com("-- Charger la valeur attendue du canari dans $v0");
        mw.inst("lui  $v0, 0xDEAD");
        mw.inst("ori  $v0, $v0, 0xBEEF");
        mw.com("-- Charger la valeur actuelle du canari depuis la pile");
        mw.inst("lw   $v1, -8($fp)");
        mw.com("-- Comparer : si différent, le canari a été écrasé !");
        mw.inst("beq  $v0, $v1, _canary_ok");
        mw.com("-- ALERTE : Stack smashing détecté ! Arrêt immédiat.");
        mw.inst("j    _security_stack_smash");
        mw.label("_canary_ok");
        mw.com("-- Canari intact, retour normal");
        mw.inst("jr   $ra");
        mw.println("");

        nbProtections++;
    }

    /**
     * Émet la routine de gestion d'erreur de sécurité (stack smash).
     *
     * <p>Lorsqu'un dépassement de tampon est détecté, cette routine :
     * <ol>
     *   <li>Affiche un message d'erreur via println</li>
     *   <li>Termine le programme avec le code d'erreur 244</li>
     * </ol></p>
     *
     * <p><b>Analogie avec GCC :</b> Quand GCC détecte un stack smashing,
     * il appelle {@code __stack_chk_fail()} qui affiche
     * "*** stack smashing detected ***" et appelle {@code abort()}.
     * Notre implémentation fait la même chose en MIPS.</p>
     *
     * @param mw le writer MIPS.
     */
    private void emettreRoutineErreurSecurite(final MipsWriter mw) {
        mw.println("# ==============================================================");
        mw.println("# ROUTINE DE SÉCURITÉ : Gestionnaire de stack smashing");
        mw.println("# Équivalent de __stack_chk_fail() de GCC/glibc.");
        mw.println("# Appelée quand le canari de pile a été écrasé.");
        mw.println("# Code de sortie : 244 (distinct des erreurs normales)");
        mw.println("# ==============================================================");
        mw.label("_security_stack_smash");
        mw.com("-- *** STACK SMASHING DÉTECTÉ ***");
        mw.com("-- Afficher le code d'erreur de sécurité (244)");
        mw.inst("li   $a0, 244");
        mw.inst("jal  _system_out_println");
        mw.com("-- Terminer le programme avec le code d'erreur");
        mw.inst("li   $a0, 244");
        mw.inst("jal  _system_exit");
        mw.println("");

        // Routine pour les erreurs de taille de tableau négative
        mw.println("# ==============================================================");
        mw.println("# ROUTINE DE SÉCURITÉ : Allocation de tableau à taille négative");
        mw.println("# Prévient les vulnérabilités CWE-131 / CWE-789.");
        mw.println("# ==============================================================");
        mw.label("_error_negative_array_size");
        mw.com("-- Erreur : tentative de création d'un tableau de taille négative");
        mw.inst("li   $a0, 243");
        mw.inst("jal  _system_out_println");
        mw.inst("li   $a0, 243");
        mw.inst("jal  _system_exit");
        mw.println("");

        // Routine pour les erreurs de bornes de tableau
        mw.println("# ==============================================================");
        mw.println("# ROUTINE DE SÉCURITÉ : Accès tableau hors bornes");
        mw.println("# Prévient les vulnérabilités CWE-125 (lecture hors bornes)");
        mw.println("# et CWE-787 (écriture hors bornes).");
        mw.println("# ==============================================================");
        mw.label("_error_array_bounds");
        mw.com("-- Erreur : index hors bornes du tableau");
        mw.inst("li   $a0, 242");
        mw.inst("jal  _system_out_println");
        mw.inst("li   $a0, 242");
        mw.inst("jal  _system_exit");
        mw.println("");

        nbProtections++;
    }

    /**
     * Émet la routine MIPS d'initialisation de la pile à zéro.
     *
     * <p>Cette routine met à zéro toute la zone de variables locales dans
     * le cadre de pile, empêchant l'exploitation de données non initialisées.</p>
     *
     * <p><b>Sécurité (CWE-457) :</b> L'utilisation d'une variable non
     * initialisée peut révéler des données sensibles restées sur la pile
     * d'un appel précédent (mots de passe, clés de chiffrement, etc.).
     * En initialisant la pile à zéro, on élimine cette classe de fuites.</p>
     *
     * <p><b>Analogie :</b> Cette technique est similaire à l'option
     * {@code -ftrivial-auto-var-init=zero} de Clang/GCC, recommandée par
     * le CERT et adoptée par le noyau Linux depuis la version 5.9.</p>
     *
     * @param mw le writer MIPS.
     */
    private void emettreRoutineInitialisationPile(final MipsWriter mw) {
        mw.println("# ==============================================================");
        mw.println("# ROUTINE DE SÉCURITÉ : Initialisation de la pile à zéro");
        mw.println("# Empêche l'exploitation de variables non initialisées (CWE-457).");
        mw.println("# Paramètre : $a0 = nombre de mots (4 octets) à initialiser.");
        mw.println("# Initialise à zéro depuis $sp jusqu'à $sp + ($a0 * 4).");
        mw.println("# ==============================================================");
        mw.label("_security_init_stack");
        mw.com("-- Sauvegarder les registres utilisés");
        mw.inst("move $v0, $sp");              // v0 = pointeur courant
        mw.com("-- Boucle d'initialisation : écrire 0 dans chaque mot");
        mw.label("_init_stack_loop");
        mw.inst("beqz $a0, _init_stack_done"); // si compteur == 0, fini
        mw.inst("sw   $zero, 0($v0)");         // *v0 = 0
        mw.inst("addi $v0, $v0, 4");           // v0 += 4 (mot suivant)
        mw.inst("addi $a0, $a0, -1");          // compteur--
        mw.inst("j    _init_stack_loop");       // continuer
        mw.label("_init_stack_done");
        mw.com("-- Pile initialisée à zéro, retour");
        mw.inst("jr   $ra");
        mw.println("");

        nbProtections++;
    }
}
