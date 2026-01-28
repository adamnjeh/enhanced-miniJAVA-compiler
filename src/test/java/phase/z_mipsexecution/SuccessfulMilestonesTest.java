// CHECKSTYLE:OFF
package phase.z_mipsexecution;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

import compil.Compiler;

/**
 * Test des phases syntaxiques et sémantiques, de la génération de la forme
 * intermédiaire et de la génération du code assembleur ainsi que l'exécution du
 * code assembleur généré par le compilateur sur chaîne de caractères en entrée
 * et sur fichiers du répertoire {@code src/test/resources/Jalons}.
 * 
 * @author Denis Conan
 */
class SuccessfulMilestonesTest extends common.SuccessfulMilestonesTest {
	@BeforeEach
	void setUp() {
		// retirer des commentaires la ligne suivante pour moins d'affichages
		// Debug.noLogging();
		// ne pas s'arrêter après l'analyse syntaxique
		Compiler.doNotStopAfterSyntax();
		// ne pas s'arrêter après l'analyse sémantique
		Compiler.doNotStopAfterSemantic();
		// ne pas s'arrêter après la génération de la forme intermédiaire
		Compiler.doNotStopAfterIntermediateFormGeneration();
		// ne pas s'arrêter après la génération du code assembleur
		Compiler.doNotStopAfterAssemblyCodeGeneration();
	}

	@Test
	@Override
	protected void jalonString1() {
		super.jalonString1();
	}

	@Test
	@Override
	protected void jalonString2() {
		super.jalonString2();
	}

	@Test
	@Override
	protected void jalonString3() {
		super.jalonString3();
	}

	@Test
	@Override
	protected void jalonString4() {
		super.jalonString4();
	}

	@Test
	@Override
	protected void jalonString5() {
		super.jalonString5();
	}

	@Test
	@Override
	protected void jalonString6() {
		super.jalonString6();
	}

	@Test
	@Override
	protected void jalonString7() {
		super.jalonString7();
	}

	// pas de jalon 8

	@Test
	@Override
	protected void jalonString9() {
		super.jalonString9();
	}

	@Test
	@Override
	protected void jalonFile1() {
		super.jalonFile1();
	}

	@Test
	@Override
	protected void jalonFile2() {
		super.jalonFile2();
	}

	@Test
	@Override
	protected void jalonFile3() {
		super.jalonFile3();
	}

	@Test
	@Override
	protected void jalonFile4() {
		super.jalonFile4();
	}

	@Test
	@Override
	protected void jalonFile5() {
		super.jalonFile5();
	}

	@Test
	@Override
	protected void jalonFile6() {
		super.jalonFile6();
	}

	@Test
	@Override
	protected void jalonFile7() {
		super.jalonFile7();
	}

	// pas de jalon 8

	@Test
	@Override
	protected void jalonFile9() {
		super.jalonFile9();
	}

	@Test
	@Override
	protected void boolArray() {
		super.boolArray();
	}
}
