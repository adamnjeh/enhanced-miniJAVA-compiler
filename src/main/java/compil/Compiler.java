package compil;

import compil.util.CompilerException;
import compil.util.Debug;
import phase.b_syntax.ast.Axiom;
import phase.c_semantic.Semantic;
import phase.c_semantic.SemanticTree;
import phase.d_intermediate.Intermediate;
import phase.d_intermediate.IntermediateRepresentation;
// === IMPORT CYBERSÉCURITÉ ===
// Phase F : Extensions de sécurité ajoutées au pipeline de compilation.
// L'orchestrateur SecurityAnalysis regroupe tous les modules de sécurité
// (analyse de teinte, détection de vulnérabilités, obfuscation, durcissement,
// fuzzer grammatical, et moteur de règles) en une seule phase cohérente.
import phase.f_security.SecurityAnalysis;

/**
 * Point d'entrée du compilateur Minijava.
 * 
 * @author Pascal Hennequin
 * @author Denis Conan
 */
public class Compiler {
	/**
	 * L'argument par défaut du main (le fichier à compiler).
	 */
	public static final String FILE = "input.txt";
	/**
	 * Si {@code true}, arrête silencieusement (sans erreurs) après la phase de
	 * l'analyse syntaxique. Utile lors de la construction par phase du compilateur
	 * et pour les stress tests de l'analyse syntaxique.
	 */
	private static boolean stopAfterStepSyntax = false;
	/**
	 * Si {@code true}, arrête silencieusement (sans erreurs) après la phase de
	 * l'analyse sémantique. Utile lors de la construction par phase du compilateur
	 * et pour les tests de l'analyse sémantique.
	 */
	private static boolean stopAfterStepSemantic = false;
	/**
	 * Si {@code true}, arrête silencieusement (sans erreurs) après l'étape de
	 * génération la forme intermédiaire. Utile lors de la construction par phase du
	 * compilateur et pour les tests de la génération de la forme intermédiaire.
	 */
	private static boolean stopAfterStepIntermediateFormGeneration = false;
	/**
	 * Si {@code true}, arrête silencieusement (sans erreurs) après l'étape de
	 * génération du code MIPS. Utile lors de la construction par phase du
	 * compilateur et pour les tests de l'analyse sémantique.
	 */
	private static boolean stopAfterStepAssemblyCodeGeneration = false;
	/**
	 * Le fichier source en entrée.
	 */
	private final String infile;
	/**
	 * Le fichier MIPS en sortie.
	 */
	private final String outfile;

	/**
	 * Construit une compilation. {@code outfile=basename(infile).mips}.
	 * 
	 * @param infile le fichier source en entrée.
	 */
	public Compiler(final String infile) {
		this.infile = infile;
		final int dot = infile.lastIndexOf('.');
		this.outfile = ((dot == -1) ? infile : infile.substring(0, dot)) + ".mips";
	}

	/**
	 * Construit une compilation. (Alt.)
	 * 
	 * @param infile  le fichier Minijava en entrée.
	 * @param outfile le fichier MIPS en sortie
	 */
	public Compiler(final String infile, final String outfile) {
		this.infile = infile;
		this.outfile = outfile;
	}

	/**
	 * Demande l'arrêt après l'analyse lexicale.
	 */
	public static void stopAfterSyntax() {
		Compiler.stopAfterStepSyntax = true;
	}

	/**
	 * Demande la continuation après l'analyse lexicale.
	 */
	public static void doNotStopAfterSyntax() {
		Compiler.stopAfterStepSyntax = false;
	}

	/**
	 * Demande l'arrêt après l'analyse sémantique.
	 */
	public static void stopAfterSemantic() {
		Compiler.stopAfterStepSemantic = true;
	}

	/**
	 * Demande la continuation après l'analyse sémantique.
	 */
	public static void doNotStopAfterSemantic() {
		Compiler.stopAfterStepSemantic = false;
	}

	/**
	 * Demande l'arrêt après la génération de la forme intermédiaire.
	 */
	public static void stopAfterIntermediateFormGeneration() {
		Compiler.stopAfterStepIntermediateFormGeneration = true;
	}

	/**
	 * Demande la continuation après la génération de la forme intermédiaire.
	 */
	public static void doNotStopAfterIntermediateFormGeneration() {
		Compiler.stopAfterStepIntermediateFormGeneration = false;
	}

	/**
	 * Demande l'arrêt après la génération du code MIPS.
	 */
	public static void stopAfterAssemblyCodeGeneration() {
		Compiler.stopAfterStepAssemblyCodeGeneration = true;
	}

	/**
	 * Demande la continuation après la génération du code MIPS.
	 */
	public static void doNotStopAfterAssemblyCodeGeneration() {
		Compiler.stopAfterStepAssemblyCodeGeneration = false;
	}

	/**
	 * Exécute la compilation.
	 */
	public void execute() {
		try {
			Debug.log("=== Phase A Analyse Lexicale et Phase B Syntaxique ===");
			Debug.log("=== new Axiom                                      ===");
			Axiom axiom = new phase.b_syntax.Syntax(this.infile).execute();
			// Compiler.stopAfterSyntax();
			if (stopAfterStepSyntax) {
				Debug.toBeContinued();
				return;
			}
			Debug.log("=== Phase C Analyse Sémantique ===");
			Debug.log("=== new SemanticTree           ===");
			SemanticTree semanticTree = new Semantic(axiom).execute();
			// Compiler.stopAfterSemantic();
			if (stopAfterStepSemantic) {
				Debug.toBeContinued();
				return;
			}

			// === PHASE F – ANALYSE DE SÉCURITÉ (pré-IR) ===
			// Exécution des modules de sécurité travaillant sur l'AST :
			//   F.1 Analyse de teinte (propagation de données non fiables)
			//   F.2 Détection de vulnérabilités (patterns CWE connus)
			//   F.6 Moteur de règles de sécurité (DSL configurable)
			// Ces analyses sont effectuées AVANT la génération de la RI
			// car elles n'ont besoin que de l'arbre syntaxique décoré.
			Debug.log("=== Phase F Analyse de Sécurité (AST) ===");
			SecurityAnalysis securiteAST = new SecurityAnalysis(axiom, semanticTree);
			securiteAST.execute();

			Debug.log("=== Phase D Génération de la Représentation Intermédiaire ===");
			Debug.log("=== new IntermediateRepresentation                        ===");
			IntermediateRepresentation ir = new Intermediate(axiom, semanticTree).execute();
			// Compiler.stopAfterIntermediateFormGeneration();
			if (stopAfterStepIntermediateFormGeneration) {
				Debug.toBeContinued();
				return;
			}

			// === PHASE F – ANALYSE DE SÉCURITÉ (post-IR) ===
			// Exécution des modules de sécurité travaillant sur la RI :
			//   F.3 Obfuscation du code (insertion de code mort, prédicats opaques,
			//       aplatissement du flot de contrôle)
			//   F.4 Durcissement sécuritaire (canaris de pile, vérification des bornes,
			//       initialisation mémoire)
			// Ces transformations modifient la représentation intermédiaire
			// et/ou injectent du code MIPS supplémentaire.
			// Note : l'obfuscation est désactivée par défaut pour ne pas
			// perturber les tests unitaires. Activer avec avecObfuscation().
			Debug.log("=== Phase F Analyse de Sécurité (IR) ===");
			SecurityAnalysis securiteIR = new SecurityAnalysis(axiom, semanticTree);
			securiteIR.avecIR(ir);
			// securiteIR.avecObfuscation(); // Décommenter pour activer l'obfuscation
			securiteIR.execute();

			Debug.log("=== Phase E Génération de Code ===");
			new phase.e_codegen.CodeGen(ir, outfile).execute();
			// Compiler.stopAfterAssemblyCodeGeneration();
			if (stopAfterStepAssemblyCodeGeneration) {
				Debug.toBeContinued();
				return;
			}
			Debug.log("=== Exécution Mars de " + outfile + " ===");
			final int returnedValue = new ProcessBuilder("java", "-jar", "lib/mars.jar", "nc", outfile).inheritIO()
					.start().waitFor();
			System.out.println(returnedValue);
			if (returnedValue != 0) {
				throw new CompilerException(
						"Error when executing MIPS program: exit status of MARS is " + returnedValue);
			}
		} catch (CompilerException | java.io.IOException e) {
			Debug.logErr("Compilation aborted : " + e.getMessage());
			throw new CompilerException("Compilation aborted : " + e.getMessage());
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
		}
	}

	/**
	 * Exécution en ligne de commande de la compilation.
	 * 
	 * @param args une liste de fichiers Minijava, si vide {@code Debug.FILE}.
	 */
	public static void main(final String[] args) {
		if (args.length == 0) {
			new Compiler(FILE).execute();
		}
		for (String infile : args) {
			new Compiler(infile).execute();
		}
	}
}
