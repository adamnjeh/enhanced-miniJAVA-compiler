# CSC4251_4252 — Compilation : du langage de haut

# niveau à l'assembleur

## Compilateur MiniJAVA vers MIPS

Pour MIPS, nous utilisons l'outil MARS, qui est un simulateur de code écrit en JAVA. L'outil est (maintenant) relocalisé ici.

La documentation commune aux différentes phases du projet est regroupée dans la page Mémento du projet MiniJAVA.

## Prologue : Prise en main

```
Récupérer le squelette de départ du code du projet :
$ cd $HOME/CSC4251_
$ git clone git@gitlabense.imtbs-tsp.eu:enseignants-csc4251_4252/csc4251_4252-
minijava.git
$ cp -r csc4251_4252-minijava csc4251_4252-minijava-original # on garde une copie pour
comparer en cas de difficulté
$ cd csc4251_4252-minijava
$ ls -a
```
. .. binome_note_travail_sur_le_projet.md **Docs** .git .gitignore .gitlab-ci.yml lib
livraison.sh pom.xml readme.md src
$ emacs pom.xml
_# IMPORTANT : adapter le nom de l'artefact Maven minijava-NOM1_PRENOM1-NOM2_PRENOM_

```
Si besoin, revoir le prologue des exercices JFlex+CUP pour le développement JAVA avec Maven avec l'IDE Eclipse.
Intégrer les deux arborescences comme projets Maven dans votre IDE.
Vérifier que le projet est en mode UTF8 pour votre IDE (pas de problèmes d'accents) : dans Eclipse, Window >
Preferences > Workspace > Text file encoding à Default (UTF-8).
Lire en détails la section « 1. Structuration des sources » du Mémento MiniJAVA et regarder les classes fournies.
Tester la génération (Run As > mvn generate-sources) et l'exécution de la classe principale main.Compiler du
compilateur (Run As > mvn install)
N.B. : L'utilisation de Maven en ligne de commande reste fonctionnelle mais peut poser des problèmes si l'IDE est actif
en même temps. Pour l'exécution en ligne de commande, on peut utiliser les commandes mvn clean generate-
sources et mvn clean install.
```
En guise de démonstration et pour donner plus d'explications, prenons l'exemple de la commande **mvn test -
Dtest=phase.b_syntax.SuccessfulMilestonesTest#jalonFile1** (après avoir exécuter la commande **mvn clean
install** ), ou dans l'IDE Eclipse, sélectionner la méthode **jalonFile1** dans la classe et utiliser le menu contextuel Run As >
JUnit Test. Remarquer (1) la commande **mvn test** utilisée pour exécuter les tests JUnit sans re-générer et re-compiler le
code, et  (2)  l'option JAVA **-Dtest=** utilisée pour spécifier l'unique méthode de test à exécuter : dans le paquetage
**phase.b_syntax** , la classe **SuccessfulMilestonesTest** , la méthode **jalonFile1**. Voici l'affichage de l'exécution :


```
[INFO] Running phase.b_syntax. SuccessfulMilestonesTest
=== Phase A Analyse Lexicale et Phase B Syntaxique ===
=== new Axiom ===
Reading file /home/denis/ Depots /csc4251- 4252 /csc4251- 4252 - compil/ GitLab /csc4251_4252-
minijava/target/test-classes/ Jalons / Test101 .txt
Parsing OK, Axiom = Axiom [ 2 / 1 ( 27 )- 6 / 2 ( 119 )]
= AST
Axiom [ 2 / 1 ( 27 )- 6 / 2 ( 119 )]
├─ KlassMain [ 2 / 1 ( 27 )- 6 / 2 ( 119 )]
│ ├─ Ident [ 2 / 7 ( 33 )- 2 / 14 ( 40 )] Test
│ ├─ Ident [ 3 / 36 ( 78 )- 3 / 40 ( 82 )] args
│ └─ StmtPrint [ 4 / 5 ( 90 )- 4 / 28 ( 113 )]
│ └─ ExprLiteralInt [ 4 / 24 ( 109 )- 4 / 26 ( 111 )] 42
└─ AstList
```
```
= Pretty Print
class Test101 {
public static void main( String [] args) {
System. out .println( 42 );
}
}
```
```
🚧 Fin provisoire de Compilation
[INFO] Tests run: 1 , Failures : 0 , Errors : 0 , Skipped : 0 , Time elapsed: 0.080 s -- in
phase.b_syntax. SuccessfulMilestonesTest
```
On reconnaît l'impression à l'écran de l'AST. Noter la fin de l'exécution avec le message « 🚧 Fin provisoire de Compilation ».
Ce message signifie que le compilateur n'a pas exécuté toutes les phases de compilation  : cf. l'instruction
**Compiler.stopAfterSyntax()** dans la méthode **setUp** annotée **@BeforeEach**.

Comme le code du compilateur MiniJAVA est organisé en paquetage selon les phases d'exécution du compilateur, de
l'analyse lexicale à l'exécution du code assembleur MIPS dans le simulateur MARS, voici représenté graphiquement les
phases du compilateur MiniJAVA :

```
lib/mars.java Exécution dans MARS
```
```
Fichier *.mips
```
```
Génération de code MIPSnew phase.e_codegen.
CodeGen().run()
```
```
Représentation intermédiaire
```
```
Représentation intermédiaire :- programme (liste de quadruplets),
```
- racine de la table des symboles,- listes des variables temporaires,
- listes des constantes,- listes des labels,
(pour les instructions de saut).

```
C'est un visiteur
```
```
AST avec attributs sémantiques :- nœud racine (Axiom),
```
- racine de la table des symboles (rootScope),- attribut sémantique « classe englobante »,
- attribut sémantique « portées »,- attribut sémantique « type ».

```
Enchaînement en séquence de visiteurs :- BuildSymTab,
```
- CheckInheritance,- TypeChecking,
- VarUndefUnused.

```
minijava.cup
phase.d_intermediate.ir.*phase.d_intermediate.*
```
```
représentation intermédiaireGénération de la
new phase.d_intermediate.Intermediate().run()
```
```
(AST décoré d'attributs sémantiques)Arbre Sémantique
phase.c_semantic.SemanticTree
```
```
AST avec Axiom racine
```
```
phase.c_semantic.symtab.*phase.c_semantic.*
```
```
new phase.c_semantic.Analyse sémantique
Semantic().run()
```
```
phase.b_syntax.ast.*phase.b_syntax.*
```
```
Analyse syntaxiquephase.b_syntax.
phase.b_syntax.YylexAnalyse lexicale parser
```
```
minijava.jflex
```
```
TOKENobjet
```
```
Phases du compilateur MiniJAVA
```
Les questions et la curiosité sont bienvenues.


```
Demande Importante : le projet MiniJAVA est déve-
loppé sans gestion de version. Or, beaucoup des
classes fournies dans le squelette au départ du projet
n'ont a priori pas besoin d'être modifiées. Par consé-
quent, lorsqu'une classe est modifiée sans que cela ne
fasse a priori partie des consignes des exercices (c'est
une classe qui n'est pas identifiée comme « à complé-
ter »), ajouter en commentaire JavaDoc la mention sui-
vante : «  // NOM, date  ».
```
## Phase 1 : Analyse lexicale et syntaxique

1. 1. Préliminaire
Le compilateur fourni est fonctionnel mais uniquement pour une syntaxe très minimaliste («  **System.out.println(42);**  »
dans le fichier **./src/test/resources/Jalons/Test101.txt** , qui correspond au Jalon 1). Dès que l'on étend la syntaxe,
le comportement du compilateur est indéfini.

Les différentes phases du compilateur sont exécutées en séquence dans la méthode **compil.Compiler::execute**  : les
analyses lexicale et syntaxique ensemble, puis l'analyse sémantique, ensuite la génération de la représentation
intermédiaire, et enfin la génération de code avec l'exécution du code MIPS généré par l'outils MARS.

À la fin de chaque phase, l'instruction en commentaire **Compiler.stopAfterXxxx()** permet d'arrêter la séquence. Par
exemple, l'instruction **Compiler.stopAfterSyntax()** est utilisée lorsque l'on souhaite compléter et tester la spécification
JFlex+CUP sans que les autres phases n'aient été écrites. Ce sont ces mêmes instructions utilisées dans les classes de test
**SuccessfulMilestonesTest** qui permettent de tester phase par phase le compilateur.

Comme pour les différentes phases du compilateur, le travail est à réaliser de manière incrémentale en ajoutant au fur et à
mesure les différentes règles de la grammaire (Jalons 1,..., 9) et en validant avec les tests JUnit afférents (voire avec un fichier
**input.txt** à compléter ou adapter).

L'ensemble du compilateur est réalisé dans un premier temps en ignorant les tableaux d'entiers (Jalon 9). La phase finale du
projet ajoute les tableaux d'entiers dans l'ensemble des phases du compilateur.

Attention : même si le travail sur les tableaux est présénté à la fin de cette page, lorsque vous avez un peu de temps à la fin
de la réalisation d'une phase, ajouter tout de suite les tableaux.

Remarque : Le langage MiniJAVA est un sous-ensemble du langage JAVA. Pour les tests, il peut donc être utile dans les
différentes phases du projet de comparer le comportement de votre compilateur MiniJAVA avec celui de **javac**.

1. 2. Analyse lexicale et syntaxique
Réaliser l'analyse lexicale et syntaxique de MiniJAVA pour les Jalons 2 à 7.

```
Lire la documentation du projet Mémento MiniJAVA, sections 2, 3, 4 et 10.
Écrire les spécifications JFlex et CUP pour réaliser l'analyse du langage MiniJAVA :
L'identificateur this peut être ignoré en temps que mot-clé dans l'analyse lexicale. Il est traité comme les
autres noms de variable dans l'analyse syntaxique. Le rôle particulier de this sera pris en compte au niveau
de l'analyse sémantique qui forgera la déclaration implicite de cette variable.
La gestion des localisations dans le fichier source (méthode AstNode::addPosition ) est optionnelle, mais
conseillée car elle aide lors du déverminage.
Construire l'Arbre de Syntaxe Abstraite en suivant les définitions du paquetage phase.b_syntax.ast.*.
```

```
Tester et valider l'analyse syntaxique en vérifiant l'impression des AST, et le résultat du visiteur
phase.b_syntax.PrettyPrint. Adapter si besoin la classe compil.util.Debug pour modifier les traces
imprimées par le compilateur.
Utiliser les classes de tests dans ./src/test/java/test pour les tests. En particulier :
pour tester les analyses avec des entrées correctes, utiliser la classe SuccessfulMilestonesTest avec :
soit les méthodes jalonString[1-7] , qui utilisent en entrée des chaînes de caractères définies dans
la classe de test,
soit les méthodes jalonFile[1-7] , qui utilisent en entrée les fichiers dans le répertoire
src/test/resources/Jalons/.
Nous proposons les deux formes (chaîne de caractères et fichiers) pour, lors du déverminage, laisser choisir
entre « jouer » avec des chaînes de caractères ou avec les contenus des fichiers ;
pour tester les analyses avec des entrées incorrectes, et qui doivent être détectées comme étant incorrectes,
utiliser la classe ErrorsLexicalSyntacticTest.
pour tester des exemples plus conséquents, utiliser la classe RunningTest avec les fichiers dans le répertoire
./src/test/resources/Running/ : les fichiers Test20[1-7].txt , AckermannFunction.txt ,
ImplemSimplisticBigNum.txt , etc.
```
Voici la construction par jalon de la spécification JFlex+CUP :
Jalon 2 : grammaire d'opérateur et priorités, cf. les exercices JFlex+CUP sur « Calculatrice »,
Jalon 3 : listes simples (cf. les exercices JFlex+CUP sur les « Grammaires de listes »),
Jalon 4 : listes avec séparateurs (cf. les exercices JFlex+CUP sur les « Grammaires de Listes »),
Jalon 5 : doubles listes (cf. les classes **KlassBody** et **MethBody** ),
Jalon 6 : autres expressions,
Jalon 7 : autres instructions.

Attention : Les classes du paquetage **phase.b_syntax.ast** sont celles qui peuvent être utilisées dans le code JAVA des

actions des règles de production de la spécification CUP. A priori, et sauf erreur de notre part, la liste des classes est
complète.

Solution

Nous conseillons de faire le travail autant que faire se peut sans regarder les éléments de réponse fournis (pour comprendre
la grammaire BNF ainsi que la structure du code fourni), puis de compléter avec la solution (pour éviter d'y passer trop de
temps). Et, pensez à tenir à jour le fichier **binome_note_travail_sur_le_projet.md**.

1. 3. Quelques questions sur l'analyse lexicale et l'analyse syntaxique
Dans le fichier **binome_note_travail_sur_le_projet.md** , copiez les énoncés et répondez aux questions ; pensez à
fournir quelques explications. Dans un programme MiniJAVA :

1. est-il possible de définir la valeur d'un entier sous la forme octale ?
2. dans une méthode, peut-on écrire «  **int a;  a  =  0;  int b;  b  =  n;** » ? ou doit-on plutôt écrire
    «  **int a; int b; a = 0; b = n;**  » ?
3. est-il possible de mettre un attribut de classe (static) dans la classe qui contient la méthode **main**  ?
4. est-il possible d'avoir une variable locale dans la méthode **main**  ?

1. 4. Analyse lexicale et analyse syntaxique du Projet MiniJAVA en autonomie : On ajoute les tableaux
Les éléments pour ajouter les tableaux à la grammaire existante, c'est-à-dire pour passer du Jalon  7 au Jalon  9, sont
disponibles à la fin de cette page dans la section intitulée « Projet MiniJAVA en autonomie : On ajoute les tableaux ».

1. 5. Résumé des actions À FAIRE d ans cette phase

1. ❑ Répondre aux questions posées dans le fichier **binome_note_travail_sur_le_projet.md**


2. ❑ Réaliser les spécifications JFlex+CUP pour les Jalons 2–7, y compris l'appel au visiteur **PrettyPrint** (pour voir dans
    la console le résultat de l'analyse lexicale et de l'analyse syntaxique) ainsi que les tests (intégrés à la construction du
    compilateur et qui « passent »).
3. ❑  Réaliser l'analyse lexicale ainsi que l'analyse syntaxique du Projet MiniJAVA, c'est-à-dire pour avoir aussi des
    tableaux.
4. ❑ Indiquer le statut des tâches pour cette phase dans le fichier **binome_note_travail_sur_le_projet.md**

## Phase 2 : Analyse Sémantique : Table des symboles

2. 1. Préliminaire
Cette étape suppose d'avoir une analyse lexicale et syntaxique opérationnelle pour le langage MiniJAVA. Compléter l'étape
précédente en utilisant éventuellement la solution.

Remarque : On n'oubliera pas de lire le Mémento MiniJAVA qui contient un ensemble d'informations utiles ou indispensables
qui ne sont pas reprises dans cette page : Sections 4 à 7 pour la phase d'analyse sémantique.

2. 2. Petite Visite, contre-visite, et fusion
Écrire un visiteur **phase.c_semantic.DisplayVarDeclarations** qui hérite de **syntax.ast.AstVisitorDefault** et qui
imprime l'ensemble des identificateurs des variables déclarées.
Le visiteur **phase.b_syntax.PrettyPrint** peut donner une idée de squelette, mais le travail demandé ici est beaucoup
plus court. **DisplayVarDeclarations** commence comme suit :

```
public class DisplayVarDeclarations extends AstVisitorDefault {
/**
* Le Writer pour impression.
*/
private final IndentWriter out = new IndentWriter ();
/**
* L'attribut servant à repérer lorsque l'on est à l'intérieur d'une méthode.
*/
private boolean insideMethod;
```
```
/**
* Constructeur.
*
* @param semTree l'arbre sémantique.
*/
public DisplayVarDeclarations ( final SemanticTree semTree) {
out.print("= Affichage des Identificateurs : ");
insideMethod = false ;
semTree.axiom().accept( this );
Debug .log(out);
}
...
```
L'appel au visiteur est inclut dans **phase.c_semantic.Semantic::execute**  : pour ce premier visiteur, la construction
d'une instance de la classe suffit (l'appel à la méthode **accept** sur l'objet axiome démarre la visite et la méthode
**Debug::log** affiche le log accumulé).

Adapter le visiteur pour préciser, pour chaque variable, s'il s'agit d'un attribut de classe, d'une variable locale, ou d'un
paramètre formel de méthode.


Voici un exemple de résultat d'exécution sur le fichier exemple **./src/test/resources/Jalons/Test105.txt**  :

```
= Affichage des Identificateurs : Test2 (klasse), a(field), b(field), Start(method),
i(formal), j(formal), k(local), un(method), Test3 (klasse), zero(method),
```
Au vu de l'énonce et de l'affichage, les méthodes **visit** sont à redéfinir pour les nœuds de type **Formal** , **Klass** , **Method** , et
**Variable** , et elles utilisent la méthode **IdentWriter::print** pour afficher les identificateurs ( **xxxId.name()** des nœuds).

Solution

Écrire un autre petit visiteur **phase.c_semantic.DisplayScopes** qui reconstruit uniquement la structure des accolades **{}**
du fichier d'origine.

Voici un exemple de résultat d'exécution sur le fichier exemple sur **./src/test/resources/Jalons/Test105.txt**  :

```
= Affichage des portées : Test2{Start{}un{}}Test3{zero{}}
```
Au vu de l'énonce et de l'affichage, les méthodes **visit** sont à redéfinir pour les nœuds de type **Klass** , **Method** , et
**StmtBlock**.

Solution

Fusionner les 2 visiteurs précédents dans un seul visiteur **DisplayVarDeclarationsInScopes**. On imprime ainsi
l'ensemble des identificateurs à l'intérieur de leur portée respective.

Voici un exemple de résultat d'exécution sur le fichier exemple sur **./src/test/resources/Jalons/Test105.txt**  :

```
= Affichage des identificateurs dans leur portée : Test2{a(field), b(field), Start{i(formal),
j(formal), k(local), }un{}}Test3{zero{}}
```
Solution

2. 3. Table des Symboles
Outre la section  7 du Mémento MiniJAVA, il convient de lire attentivement le contenu des classes du paquetage
**phase.c_semantic.symtab**.

La construction de la Table des symboles pour le compilateur MiniJAVA est réalisée par la classe
**phase.c_semantic.BuildSymTab**. Le squelette fourni est un visiteur qui ne fait rien, mais contient les helpers utiles pour
réaliser le travail. Analyser les helpers avant de commencer le travail, car souvent ils répondent à la question « où est-ce que
cela se trouve ? »

On notera que :

```
la table des symboles ( rootScope ) est un attribut de l'enregistrement phase.c_semantic.SemanticTree. C'est un
objet de type Scope ayant pour nom «  Root  » et n'ayant pas de portée parente ;
à la lecture de l'enregistrement SemanticTree , on voit que la table des symboles est un des attributs sémantiques de
l'analyse sémantique du projet MiniJAVA. Sans surprise, on trouvera que l'attribut qui sera étudié à l'étape suivant
celle-ci est le typage des nœuds de l'AST, principalement pour le contrôle du type, le langage JAVA étant un langage dit
fortement typé ;
```

```
la classe Object et sa méthode equals sont déjà intégrées dans la table des symboles avec le code fourni : la
méthode addObjectKlass est appelée au début de la méthode BuildSymTab::execute et crée un objet de type
InfoMethod pour la méthode Object::equals avant de l'ajouter dans la portée de la classe Object en appelant la
méthode newMethodScope. Par ailleurs, afin de les retrouver, les paramètres formels d'une méthode, ici equals ,
sont rassemblés dans une nouvelle portée dont le nom est construit comme la concaténation du nom de la méthode
et de la chaîne de caractères _args , ici equals_args. Ainsi, l'affichage à la console de la table des symboles
contiendra les lignes suivantes :
Scope Root
Scope Object
boolean equals(Object this, Object o)
Scope equals_args
Object this
Object o
Scope equals
```
Écrire la classe **BuildSymTab** qui construit la table des symboles pour le langage MiniJAVA :

```
Construire l'arbre des portées qui structure la table des symboles : cf. Mémento MiniJAVA, sources, et helpers.
Calculer l'attribut sémantique hérité currentScope qui associe à chaque nœud de l'AST la portée où se trouve le
nœud. Cet attribut réalise le lien vers les identificateurs visibles depuis ce nœud.
Stocker l'attribut sémantique currentScope (décoration de l'AST) dans la structure semantic.semanticTree
(attribut scopeAttr ) pour pouvoir le réutiliser dans la suite de l'analyse sémantique et dans les phases suivantes du
compilateur (cf. méthode helper setScope ).
Stocker dans l'arbre des portées l'ensemble des informations de déclaration d'identificateurs (classe, méthode,
variable/attribut) en utilisant les méthodes phase.c_semantic.symtab.Info*.
Gérer la « variable » this dont la déclaration est implicite dans l'AST :
Pour chaque méthode, ajouter dans la table des symboles une déclaration explicite de this comme premier
paramètre de la méthode. Le type de la variable this est le nom de la classe courante !
Il faut dont calculer l'attribut sémantique hérité currentKlass qui associe à chaque nœud de l'AST, la classe
englobante du nœud. Il n'est pas utile de stoker cet attribut dans l'arbre sémantique car l'attribut
BuildSymTab::currentKlass correctement mis à jour lors de la visite suffit.
Réaliser enfin la fonction sémantique allready defined qui détecte les erreurs de redéfinition d'identificateur au sein
d'une même portée. Ce n'est fonctionnellement pas l'endroit pour faire cela, mais c'est très économique de le faire ici
(et c'est déjà presqu'écrit avec le code de la méthode BuildSymTab::checkRedef  !).
Valider le travail en vérifiant l'impression de la table des symboles (passe 1).
```
Comme préparé dans les premiers visiteurs avec la fusion dans la classe **DisplayVarDeclarationsInScopes** , la table des

symboles est d'abord remplies pour la déclaration des portées et des variables. Donc, après la redéfinition de la visite par
défaut (montrée ci-dessous dans **defaultVisit** ), les visites des nœuds de l'AST de type **KlassMain** (aussi montrée ci-

dessous), **Klass** , **Method** , **Variable** , et **StmtBlock** doivent être redéfinies dans le visiteur **BuildSymTab**. Ensuite, on
n'oubliera pas de gérer **currentScope** et **currentKlass** comme indiqué ci-dessus. Besoin d'aide?

En guise d'exemple, voici la redéfinition de la visite par défaut ainsi que de la visite pour le nœud **KlassMain**  :


### /**

```
* Redéfinition de la visite par
défaut : Intégration de l'héritage par
défaut
* des attributs hérités (Scope,
Klass).
*/
@Override
public void defaultVisit(final
AstNode n) {
setKlass(n, currentKlass);
setScope(n, currentScope);
for (AstNode f : n) {
f.accept(this);
}
currentKlass = getKlass(n);
currentScope = getScope(n);
}
```
### /**

```
* Déclaration de la classe avec la méthode main
de Minijava. Pour l'exemple,
* mais inutile en pratique car on ne fera rien
avec dans la suite.
*/
@Override
public void visit(final KlassMain n) {
setKlass(n, currentKlass);
setScope(n, currentScope);
currentKlass = new
InfoKlass(n.klassId().name(), OBJECT);
currentScope = newKlassScope(currentScope,
currentKlass);
n.klassId().accept(this);
n.argId().accept(this);
final InfoMethod m = new InfoMethod("void",
"main", new InfoVar(n.argId().name(), "String[]"));
currentScope = newMethodScope(currentScope,
m);
n.stmt().accept(this);
currentKlass = getKlass(n);
currentScope = getScope(n);
}
```
Voici un exemple de résultat d'exécution sur le fichier exemple **./src/test/resources/Jalons/Test103.txt**  :


```
= Table des symboles (passe1)
Scope Root
class Object extends null
class Test103 extends Object
class Test3 extends Test
class Test2 extends Object
Scope Object
boolean equals(Object this, Object o)
Scope equals_args
Object this
Object o
Scope equals
Scope Test
void main(String[] args)
Scope main_args
String[] args
Scope main
Scope Test
int Start(Test2 this)
Scope Start_args
Test2 this
Scope Start
Scope Test
int zero(Test3 this)
Scope zero_args
Test3 this
Scope zero
```
Solution

2. 4. Table des symboles et héritage orienté objet (déja fait !)
Avant d'utiliser l'héritage des classes JAVA, il est urgent de valider l'absence de boucles dans l'héritage. Cette fonction
sémantique est réalisée par la classe **semantic.CheckInheritance** (algorithmique très basique et peu optimisé !).

Dans la même classe, on reconstruit aussi la racine de l'arbre des portées pour ajouter l'arbre d'héritage des classes comme
arbre d'héritage des visibilités des identificateurs. L'héritage orienté objet deviendra alors transparent pour la recherche
dans la table des symboles.

Parcourir rapidement le code et tester le fonctionnement en analysant l'impression de la table des symboles (passe 2).

Voici un exemple de résultat d'exécution sur le fichier exemple **./src/test/resources/Jalons/Test103.txt**. Comme
montré dans le tableau qui suit, pour que la classe enfant **Test3** inclut les identificateurs de la classe parente **Test2** , la
portée de la classe enfant est « déplacée » dans la portée de la classe parente : ce déplacement est opéré par la méthode
**Scope::addInheritance**.


```
= Table des symboles (passe1)
Scope Root
...
Scope Test
int Start(Test2 this)
Scope Start_args
Test2 this
Scope Start
Scope Test
int zero(Test3 this)
Scope zero_args
Test3 this
Scope zero
```
```
= Table des Symboles (passe2)
Scope Root
...
Scope Test
int Start(Test2 this)
Scope Start_args
Test2 this
Scope Start
Scope Test
int zero(Test3 this)
Scope zero_args
Test3 this
Scope zero
```
Les méthodes de test **test403SemanticError1** et **test403SemanticError2** de test de la classe de tests JUnit
**test.ErrorsSemanticsInheritanceTest** montrent deux exécutions avec un cycle dans l'arbre d'héritage :

```
## test403SemanticError
= Table des symboles (passe1)
Scope Root
...
class G extends H
class H extends G
...
Loop in ancestors from class class G extends H
Loop in ancestors from class class H extends G
...
CheckInheritance : Héritage JAVA invalide
...
```
```
## test403SemanticError
= Table des symboles (passe1)
Scope Root
...
class F extends F
...
Loop in ancestors from class class F extends F
...
CheckInheritance : Héritage JAVA invalide
...
```
Solution

2. 5. Allready defined, si ce n'est allready done
Écrire la fonction sémantique Identifier allready defined.

Solution


2. 6. (Bonus 1) Undefined e t Unused
Écrire un nouveau visiteur **phase.c_semantic.VarUndefUnused** qui vérifie que tous les identificateurs utilisés dans l'AST
sont bien liés à une déclaration dans la table des symboles.

Ignorer pour le moment les identificateurs de méthode, qui ne peuvent être traités qu'après le contrôle de type : rechercher
la méthode pour **obj.method()** nécessite de connaître le type de **obj**. N.B. : si l'on prend en compte la liaison dynamique
de JAVA, le test n'est plus après le contrôle de type mais éventuellement à l'exécution !

On peut aussi ignorer l'identificateur de classe de la classe parente dont le contrôle est déjà réalisé de fait dans
**semantic.CheckInheritance**.

Intégrer dans le visiteur **Undefined** précédent la fonction sémantique qui signale l'ensemble des variables déclarées mais
non utilisées. On notera que **semanticTree.rootScope.getAllVariables()** donne la collection de toutes les variables

du programme. Il suffit donc de supprimer au fur et à mesure les variables utilisées pour avoir en fin de visite les variables
**Unused**. Faire attention au cas particulier de la variable **this** qui a dû être systématiquement ajoutée comme premier
paramètre dans les méthodes.

Les méthodes **visit** à redéfinir sont celles pour les types **ExprCall** , **ExprNew** , **ExprIdent** , **StmtAssign** ,
**StmtArrayAssign** (pour les tableaux), et **Method** (attendre après le contrôle de type).

2. 7. Gestion d'erreurs (si ce n'est déjà fait !)
Cf. la section 5 du Mémento MiniJAVA ainsi que le code fourni...

2. 8. Quelques questions sur la construction de la table des symboles dans l'analyse sémantique
Dans le fichier **binome_note_travail_sur_le_projet.md** , copiez les énoncés et répondez aux questions ; pensez à
fournir quelques explications :

1. lorsque l'on écrit un visiteur héritant du visiteur par défaut **AstVisitorDefault** , à quoi sert l'appel à la méthode
    **defaultVisit** dans les méthodes redéfinies ?
2. lorsque l'on ajoute un nouveau type de nœud dans l'AST, faut-il modifier le visiteur par défaut **AstVisitorDefault**  ?
    si oui, pourquoi ?
3. que fait notre compilateur en cas d'erreur dans la gestion de l'héritage (détection d'un cycle) ?
4. notre compilateur considère-t-il comme une erreur de redéfinition l'écrasement d'un paramètre d'appel par une
    variable locale ? Qu'en est-il du compilateur **javac**  ?
5. notre compilateur accepte-t-il la séquence qui suit ? Qu'en est-il du compilateur **javac**  ?
    **{ int a; a = 0; b = 0; int b; }**

2. 9. Analyse sémantique — Construction de la table des symboles du Projet MiniJAVA en autonomie : On ajoute les tableaux
Les éléments pour ajouter les tableaux à la construction de la table des symboles de l'analyse sémantique existante, c'est-à-
dire pour passer du Jalon 7 au Jalon 9, sont disponibles à la fin de cette page dans la section intitulée « Projet MiniJAVA en
autonomie : On ajoute les tableaux ».

2. 10. Résumé des actions À FAIRE d ans cette phase

1. ❑ Répondre aux questions posées dans le fichier **binome_note_travail_sur_le_projet.md**
2. ❑  Réaliser la construction de la table des symboles (visiteur **BuildSymTab** , mais aussi les visiteurs
    **DisplayVarDeclarations** , **DisplayScopes** , et **DisplayVarDeclarationsInScopes** ) ainsi que les tests (intégrés
    à la construction du compilateur et qui « passent »). Attention : vérifier aussi les affichages ! Par exemple avec les
    exemples donnés dans l'énoncé.
3. ❑ Réaliser la construction de la table des symboles du Projet MiniJAVA, c'est-à-dire pour avoir aussi des tableaux.
4. ❑ Indiquer le statut des tâches pour cette phase dans le fichier **binome_note_travail_sur_le_projet.md**


## Phase 3 : Analyse Sémantique : Contrôle de type

Attention : hors bonus, cette étape est sans conteste la plus consommatrice de temps et la plus intéressante.

Remarque : on aura intérêt à considérer ensemble les cousins Type Top et Top Type.

3. 1. Préliminaire
Le schéma de liaison entre les identificateurs et leurs déclarations réalisé avec la table des symboles consiste à rechercher la
déclaration en partant de la portée courante et en remontant l'arbre des portées (cf. méthode
**phase.c_semantic.symtab.Scope::lookup*** ).

Ce schéma fonctionne pour les méthodes de classe ( **static** ) mais ne fonctionne pas pour les méthodes d'instance. En effet,
pour une méthode d'instance, la recherche ne dépend pas de la portée courante mais dépend de la classe concrète du
receveur ( **this** ). Pour **x.get()** , la déclaration de **get()** est à chercher à partir de la portée de la classe concrète de **x**.

Par conséquent, dans le cas d'une liaison statique (cas pour MiniJAVA), on considère le type formel (déclaré) de **x** qui est
connu lors de l'analyse sémantique (contrôle de type). Dans le cas d'une liaison dynamique (JAVA), on considère le type actuel
(réel) de **x** (celui de l'instanciation avec **new** ). La liaison dynamique est donc potentiellement réalisée à l'exécution ou dans
une phase d'analyse sémantique dynamique (flot d'exécution, etc.).

3. 2. Type Top : calcul de l'attribut **Type**
Écrire un visiteur qui calcule l'attribut **Type** de chaque expression dans l'AST MiniJAVA. Le **Type** est un objet de type **MJType**

avec des valeurs prédéfinies ( **compil.util.MJPrimitiveTypes** ) pour les types primitifs ou un objet de type
**compil.util.MJTypeClass** pour les types des classes. La classe **phase.c_semantic.TypeChecking** est fournie comme
squelette pour démarrer la construction du contrôle de type.

Le **Type** est un attribut synthétisé qui est stocké dans la structure **SemanticTree** pour la suite de la compilation : l'attribut
**Type** serait aussi nécessaire pour l'allocation mémoire dans la phase de génération de code assembleur. Divulgation : en
réalité, on ignorera l'attribut en allouant un mot de quatre octets pour toutes les variables quelque soit le type !

Remarque : La réalisation de cette question peut se faire en parallèle de la question suivante. Le test et la validation sont en
particulier communs aux 2 questions.

Comme indiquée au début de la phase, le travail à faire est conséquent. En effet, on doit redéfinir la visite pour la plupart des
nœuds de l'AST, en l'occurrence :

```
les nœuds Expr* pour positionner l'attribut de type ;
la plupart des nœuds Stmt* et Expr* pour vérifier (méthode checkType ) la compatibilité des types ;
le nœud Type pour valider (avec la méthode checkTypeName ) des noms de type dans les nœuds enfants des nœuds
Variable , Method et Formal  ;
le nœud Method pour vérifier la compatibilité du type de retour (type de returnExpr ).
```
En guise d'aide, cf. la description des nombreuses méthodes helpers ainsi que le pseudo-code de la visite des nœuds de type
**ExprCall** d ans la section qui suit.

Solution

3. 3. Top Type : contrôle de type
Intégrer dans le visiteur précédent le contrôle de type, c'est-à-dire la vérification de l'ensemble des contraintes de typage du
langage MiniJAVA.

Dans MiniJAVA, il n'y a pas de transtypage pour les types primitifs. Pour les types Objet, on a le transtypage naturel lié à
l'héritage des classes. Un objet possède le type de tous ces ancêtres. Ce mécanisme est implanté dans le squelette fourni


(méthode récursive **compareType** ) et l'on a aucun besoin de mémoriser ces cas de transtypage pour les phases suivantes de
la compilation (on ne fera pas de typage dynamique, par exemple pour la liaison tardive en cas de redéfinition de méthodes).

On notera l'absence de surcharge des opérateurs, c'est-à-dire la possibilité qu'un opérateur change de sémantique en
fonction du type des opérandes. Pour les méthodes, on ignore la liaison dynamique et les possibilités de surcharge
(overloading), mais on autorise la redéfinition (overriding) sans la réaliser dans les phases suivantes.

Étudier les nombreuses méthodes helpers :

```
erreur  : permet d'afficher un message d'erreur en gardant mémoire qu'il y a eu une erreur, mais sans arrêter
l'analyse. L'intérêt de ne pas s'arrêter à la première erreur est d'essayer d'en détecter plusieurs en une seule
exécution du compilateur MiniJAVA ;
getType  : par exemple, lors de la visite d'un nœud, permet d'obtenir le type d'un nœud enfant (il faut dans ce cas
avoir visiter cet enfant avant l'appel) ;
setType  : par exemple, sur un nœud opérande litéral d'une expression, permet de fixer le type. Conseil : utiliser le
type VOID lors d'une erreur, par exemple avec un opérateur binaire inconnu dans une expression ; cela permet de
continuer l'analyse du typage ;
getScope et lookupKlass  : par exemple, getScope cherche la méthode dans la portée d'une classe (trouvée avec
lookupKlass ) lors d'un appel de méthode (nœud de type ExprCall ) ;
compareType et checkType  : on fournit ces deux méthodes pour accélérer le développement, la seconde appelant la
première. Leur lecture est importante pour la compréhension de la gestion du typage pour l'héritage dans le
compilateur MiniJAVA. La méthode checkType est la méthode par excellence qui est appelée lors de la visite d'un
nœud ;
checkTypeName  : permet, par exemple, lors de la visite d'un nœud de déclaration d'un nouveau type ( ExprNew ) ou
d'utilisation d'un type ( Type ), de vérifier que le type est connu ;
lookupVarType  : après la recherche de la variable dans la portée d'un nœud de l'AST, cherche le type de la variable.
Cette méthode est utile lors de la visite des nœuds utilisant des identificateurs, et plus précisément ExprIdent et
StmtAssign. On notera que le type VOID est fourni lorsque la variable n'a pas été trouvée ;
```
Tester au fur et à mesure sur des exemples valides (p.ex. dans la classe de tests **SuccessfulMilestonesTest** ) ou invalides
(p.ex. dans la classe de tests **ErrorsSemanticsTypingTest** ). En cas de doute, on peut aussi comparer avec le
comportement du compilateur **javac** sur les mêmes exemples.

En guise d'aide, voici le pseudo-code de la visite des nœuds de type **ExprCall**  :

```
visit(ExprCall n)
visit du nœud enfant receiver
à partir du nœud receiver, obtenir le InfoKall kl (getType puis lookupKlass)
si kl == null, pb
visit du nœud enfant methodId
à partir du nœud methodId, obtenir le InfoMethod mthd (getScope de kl puis
lookupMethod dans la portée de kl)
si mthd == null, pb
si length de args de mthd != nb enfants de n + 1, pb // attention à this mis en arg
!
pour tout enfant e de n.args faire
visite de e
vérifier type e avec correspondant dans mthd.getArgs
type de n est type de retour de mthd
```

Solution

```
Attention aux potentiels « ... » dans le code inséré!
```

### ...

```
/////////////////// Visit ////////////////////
// Visites spécifiques :
// - Expr* : Positionner l'attribut Type
// - Stmt* + Expr* (sauf exceptions) : Compatibilité des Types
// - Type : Validité des noms de type dans Variable, Method, Formal
// - Method : returnType compatible avec Type (returnExpr)
```
_// Déclarations_
@Override
**public void** visit( **final AstMethod** n) {
defaultVisit(n);
checkType(n.returnType().type(), getType(n.returnExp()), "Invalid Type for
return in method " + n.methodId(),
n);
}

```
@Override
public void visit( final Type n) {
defaultVisit(n);
checkTypeName(n.type(), n);
}
```
```
// Expressions
@Override
public void visit( final ExprLiteralInt n) {
setType(n, MJPrimitiveTypes .INT);
}
```
```
@Override
public void visit( final ExprLiteralBool n) {
setType(n, MJPrimitiveTypes .BOOL);
}
```
@Override
**public void** visit( **final ExprCall** n) {
n.expForReceiver().accept( **this** );
**final InfoKlass** kl = lookupKlass(getType(n.expForReceiver()));
**if** (kl == **null** ) {
erreur(n, "Attempt to call a non-method (unknown class)");
setType(n, **MJPrimitiveTypes** .VOID);
**return** ;
}
n.methodId().accept( **this** );
**final InfoMethod** m = kl.getScope().lookupMethod(n.methodId().name());
_/*
* NB : pour gérer la surcharge, il faudrait faire un lookupAllMethods et
itérer_


_* sur la liste des méthodes pour trouver la première méthode qui passe le
* contrôle de type ...
*/_
**if** (m == **null** ) {
erreur(n, "Attempt to call a non-method (unknown method)");
setType(n, **MJPrimitiveTypes** .VOID);
**return** ;
}
**if** (m.getArgs().length != n.args().nbChildren() + 1 ) { _// attention à this
mis en arg_
erreur(n, "Call of method " + m + " does not match the number of
args");
setType(n, **MJPrimitiveTypes** .VOID);
**return** ;
}
**int** i = 1 ;
**for** ( **AstNode** f : n.args()) {
f.accept( **this** );
checkType(m.getArgs()[i++].type(), getType(f), "Call of method does
not match the signature :" + m, n);
}
setType(n, m.getReturnType());
}

```
@Override
public void visit( final ExprIdent n) {
defaultVisit(n);
setType(n, lookupVarType(n, n.varId().name()));
}
```
```
@Override
public void visit( final ExprNew n) {
defaultVisit(n);
MJTypeClass t = new MJTypeClass (n.klassId().name());
checkTypeName(t, n);
setType(n, t);
}
```
```
@Override
public void visit( final ExprOpBin n) {
defaultVisit(n);
final String msg1 = "Invalid Type for left arg " + n.op();
final String msg2 = "Invalid Type for right arg " + n.op();
switch (n.op()) {
case PLUS, MINUS, TIMES:
checkType( MJPrimitiveTypes .INT, getType(n.expr1()), msg1, n);
checkType( MJPrimitiveTypes .INT, getType(n.expr2()), msg2, n);
setType(n, MJPrimitiveTypes .INT);
```

```
break ;
case AND:
checkType( MJPrimitiveTypes .BOOL, getType(n.expr1()), msg1, n);
checkType( MJPrimitiveTypes .BOOL, getType(n.expr2()), msg2, n);
setType(n, MJPrimitiveTypes .BOOL);
break ;
case LESS:
checkType( MJPrimitiveTypes .INT, getType(n.expr1()), msg1, n);
checkType( MJPrimitiveTypes .INT, getType(n.expr2()), msg2, n);
setType(n, MJPrimitiveTypes .BOOL);
break ;
default :
setType(n, MJPrimitiveTypes .VOID);
break ;
}
}
```
```
@Override
public void visit( final ExprOpUn n) {
defaultVisit(n);
final String msg = "Invalid Type for operator " + n.op();
if (n.op() == compil.util. MJOperators .NOT) {
checkType( MJPrimitiveTypes .BOOL, getType(n.expr()), msg, n);
setType(n, MJPrimitiveTypes .BOOL);
} else {
setType(n, MJPrimitiveTypes .VOID);
}
}
```
_// Instructions_
@Override
**public void** visit( **final StmtPrint** n) {
defaultVisit(n);
checkType( **MJPrimitiveTypes** .INT, getType(n.expr()), "non integer for
printing", n);
}

@Override
**public void** visit( **final StmtAssign** n) {
defaultVisit(n);
checkType(lookupVarType(n, n.varId().name()), getType(n. **value** ()), "Type
mismatch in assignment", n);
}

```
@Override
public void visit( final StmtBlock n) {
defaultVisit(n);
}
```

```
@Override
public void visit( final StmtIf n) {
defaultVisit(n);
checkType( MJPrimitiveTypes .BOOL, getType(n.test()), "non boolean as
condition of if", n);
}
```
```
@Override
public void visit( final StmtWhile n) {
defaultVisit(n);
checkType( MJPrimitiveTypes .BOOL, getType(n.test()), "non boolean as
condition of while", n);
}
}
...
```
3. 4. Bonus 1 (redite)
Terminer et valider les questions « Undefined » et « Unused » de la phase précédente (phase 2) en intégrant la recherche des
méthodes. On ne traite que la liaison statique et l'on ignore le polymorphisme des méthodes.

3. 5. Quelques questions sur le contrôle de type dans l'analyse sémantique
Dans le fichier **binome_note_travail_sur_le_projet.md** , copiez les énoncés et répondez aux questions ; pensez à
fournir quelques explications :

1. Le compilateur MiniJAVA gère-t-il la surcharge ? Si ce n'est pas le cas, que fait le compilateur ? Pour cette question, cf.
    aussi la section 2.4 du Mémento MiniJAVA ;
2. Le compilateur MiniJAVA gère-t-il la redéfinition ? la liaison dynamique ? Si ce n'est pas le cas, que fait le compilateur ?
    Pour cette question, cf. aussi la section 2.4 du Mémento MiniJAVA ;
3. Dans le code du visiteur **TypeChecking** , comment voit-on que le type est un attribut synthétisé ?
4. Pourquoi la méthode **compareType** appelée par la méthode **checkType** est-elle récursive ?

3. 6. Analyse sémantique — Contrôle de type du Projet MiniJAVA en autonomie : On ajoute les tableaux
Les éléments pour ajouter les tableaux au contrôle de type de l'analyse sémantique existante, c'est-à-dire pour passer du
Jalon 7 au Jalon 9, sont disponibles à la fin de cette page dans la section intitulée « Projet MiniJAVA en autonomie : On ajoute
les tableaux ».

3. 7. Résumé des actions À FAIRE d ans cette phase

1. ❑ Répondre aux questions posées dans le fichier **binome_note_travail_sur_le_projet.md**
2. ❑ Réaliser le contrôle de type (visiteur **TypeChecking** ) ainsi que les tests (intégrés à la construction du compilateur et
    qui « passent »). Attention : vérifier aussi les affichages !
3. ❑ Réaliser le contrôle de type du Projet MiniJAVA, c'est-à-dire pour avoir aussi des tableaux.
4. ❑ Indiquer le statut des tâches pour cette phase dans le fichier **binome_note_travail_sur_le_projet.md**


## Phase 4 : Génération de la Forme Intermédiaire

## Phase 5 : Génération de l'assembleur MIPS

## Projet MiniJAVA en autonomie : On ajoute les tableaux

## Rendu et Barème du projet MiniJAVA

En plus des fonctionnalités dont la solution est fournie, le compilateur MiniJAVA intègre :
la gestion des tableaux d'entiers ;
des boni : Détails...

Consignes pour la livraison :

```
renseigner le fichier MarkDown binome_note_travail_sur_le_projet.md  : le fichier est rempli avec les noms des
auteurs et avec les réponses aux questions, et est à jour de ce qui a été fait. Entre autres, en lisant ce fichier, pour
chaque phase, on sait ce qui a été fait et on trouve si nécessaire des commentaires utiles pour le correcteur ;
faire le ménage avant de construire l'archive : retirer les répertoires et les fichiers *~ , *.mips , *backup , .DS_Store ,
etc. ;
utiliser le script livraison.sh pour la construction de l'archive à déposer dans Moodle.
```
Barème indicatif :
3 points : Sources d'origine et codes des phases 1 à 5 (éléments fournis), y compris les tests correspondants qui
passent :
une méthode de test annotée **@Disabled** est considérée comme un test qui ne passe pas ;
hormis un test : laisser de côté le test **test_other.RunningTest.testFilePeanoPlusUTF8Матрёшка**.
3 points : Fichier **binome_note_travail_sur_le_projet.md** qui (1) donne des réponses pertinentes aux questions
dans les différentes phases et (2) renseigne correctement sur ce qui est fait, fonctionne, ne fonctionne pas, etc.
9 Points : Tableaux d'entiers
1 à 2 points par bonus
Total : 15 sans bonus, 20 avec 4 boni, 24 avec les 7 boni

CSC4251_4252, Télécom SudParis, Pascal Hennequin, Denis Conan, J. Paul Gibson Dernière modification : Novembre 2025


