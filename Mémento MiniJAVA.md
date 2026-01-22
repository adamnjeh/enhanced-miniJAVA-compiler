# CSC4251_4252 — Compilation : du langage de haut

# niveau à l'assembleur

## Mémento du projet Minijava

Les différentes étapes de la réalisation du compilateur Minijava sont décrites dans la page Compilateur Minijava vers MIPS.

Ce mémento regroupe des documentations utiles tout au long de la réalisation du compilateur. En partie, ces informations
sont aussi accessibles via la documentation Java (Javadoc) que l'on peut générer pour le projet.

## 1. Structuration des sources

1. 1. Les paquetages du projet
La structure de données pour la table des symboles est fournie dans le paquetage **phase.c_semantic.symtab.***.

L'une des nouveautés du projet Maven pour le projet MiniJAVA est l'organisation en phases du code du compilateur. La voici :

```
compil : le paquetage contenant la classe principale du compilateur compil.Compiler et quelques classes
« globales » utilitaires dans le sous-paquetage util  :
compil.Compiler  : la classe principale du compilateur avec la méthode main , et plus important, la méthode
execute qui enchaîne les différentes phases du compilateur ;
l'interface compil.util.MJType et les classes MJPrimitiveTypes et MJTypeClass : l'interface pour les
types avec les types primitifs et les classes ;
l'énumération MJOperators  : l'énumération pour les noms des opérateurs des expressions ;
compil.util.Debug : ensembles d'options pour adapter les différents modes de trace à l'exécution. À
modifier régulièrement à la convenance ;
compil.util.IndentWriter  : classe utilitaire pour l'impression avec indentation. Cette classe est utilisée
dans les impressions de l'AST ;
compil.util.CompilerException  : pour le plaisir du lancée d'exceptions et une gestion des erreurs fatales
dans les différentes phases du compilateur ;
compil.util.AstLocations  : classe utilitaire représentant les positions dans le fichier source analysé.
phase.b_syntax  : les classes des phases d'analyse lexicale et syntaxique du compilateur. La classe Syntax est la
classe appelant la classe CupParse dans la méthode Syntax::execute. Les classes dans le paquetage
phase.b_syntax.ast sont celles qui peuvent être utilisées dans la spécification CUP. Pas de modifications
nécessaires, sauf par effet de bord, en modifiant les spécifications JFlex et CUP dans le répertoire
src/main/resources/specifications  ;
phase.c_semantic  : les classes de la phase d'analyse sémantique du compilateur. La classe Semantic est la classe
appelant les différents visiteurs dans la méthode Semantic::execute. Le sous-paquetage contient des classes pour
construire la table des symboles : interface SymbolTable puis première mise en œuvre dans la classe
SimpleSymbolTable , avant de construire la classe Scope qui regroupera les différentes tables des symboles pour
les classes, les méthodes ainsi que les variables. Le paquetage phase.c_semantic contiendra à terme les visiteurs
de l'analyse sémantique. À écrire ou compléter ;
```

```
phase.d_intermediate  : les classes de la phase de génération de la représentation intermédiaire sous la forme de
« code à 3 adresses ». La transformation de l'AST en code intermédiaire sera effectuée par une visite : classe visiteur
Intermediate et méthode Intermediate::execute. Le concept de « code à 3 adresses » est réalisé dans le record
JAVA IntermediateRepresentation. Le paquetage phase.d_intermediate.ir contient les classes des
différentes structures de données pour la représentation intermédiaire. Le résultat de cette phase est une instance
de la classe IntermediateRepresentation , c'est-à-dire des listes de variables, de constantes, d'étiquettes,
d'instructions, etc. À écrire ou compléter ;
phase.codegen : les classes de la phase d'allocation mémoire et de génération de l'assembleur MIPS. La classe
CodeGen enchaîne dans la méthode CodeGen::execute la visite du visiteur Allocator pour l'allocation mémoire, la
visite du visiteur ToMips pour l'écriture des instructions MIPS, et enfin, l'édition de lien, qui dans le cadre du
compilateur MiniJAVA correspond à l'ajout de la classe Object , et des méthodes Object::equals ,
System.out::println et System::exit. Le sous-paquetage phase.codegen.access contient des classes
utilitaires pour les accès depuis et vers la mémoire. À écrire ou compléter.
```
N.B. : les structures de données importantes partagées entre les différentes phases du compilateurs sont données et ne
nécessitent pas a priori de modifications :

```
phase.b_syntax.ast.*  : l'Arbre de Syntaxe Abstraite pour MiniJAVA avec patron de conception Visiteur.
Par ailleurs, la classe syntax.PrettyPrint fournit un visiteur opérationnel pour l'AST MiniJAVA.
phase.c_semantic.symtab.*  : la table des symboles avec portées et héritage orienté objet.
phase.d_intermediate.ir.*  : la définition de la Représentation Intermédiaire du compilateur.
phase.e_codegen.access.*  : le transfert MIPS entre les registres et les variables intermédiaires.
```
1. 2. Quelques fichiers utiles
Dans le répertoire **src/test/resources/Jalons/** , des exemples de sources MiniJAVA valides ou pas pour les tests.
Par exemple, un fichier de test qui doit « compiler », au sens MiniJAVA du terme, pour les différents jalons identifiés
dans l'énoncé du projet : du jalon 101 au jalon 107, qui sont construits lors des séances, puis le jalon 109 (avec les
tableaux), que vous construisez en mode projet. Autres exemples, les répertoires **SyntaxError** et **SemanticError**
contiennent des exemples qui ne doivent pas «  compiler », au sens MiniJAVA du terme. Derniers exemples, des
exemples plus conséquents sont dans les répertoires **Modern** et **Running**.
Dans le répertoire **src/test/java** , des classes de test pour les différentes étapes de développement du compilateur
MiniJAVA, en débutant avec **phase.b_syntax.ErrorsLexicalSyntacticTest** et
**phase.b_syntax.SuccessfulMilestonesTest**. Au besoin, ajouter ou retirer l'annotation JUnit **@Disabled** sur
une méthode de test annotée **@Test** pour respectivement exécuter ou ne pas exécuter le test avec la commande
**mvn clean install** ou **mvn test** , ou dans l'IDE Eclipse avec le menu contextuel Run As > JUnit Test. Par ailleurs,
comme pour l'arborescence **src/test/resources** , d'autres classes de tests sont disponibles.
Dans le répertoire **Docs**  : une partie des documentations données dans ce mémento.


1. 3. Demande importante

```
Le projet MiniJAVA est développé sans gestion de ver-
sion. Or, beaucoup des classes fournies dans le sque-
lette au départ du projet n'ont a priori pas besoin
d'être modifiées. Par conséquent, lorsqu'une classe est
modifiée sans que cela ne fasse a priori partie des
consignes des exercices (c'est une classe qui n'est pas
identifiée comme « à compléter »), ajouter en com-
mentaire JavaDoc la mention suivante :
«  // NOM, date  ».
```

## 2. Définition du langage MiniJAVA

2. 1. La grammaire BNF de MiniJAVA

```
minijava.bnf
m1 Axiom ::= ClassMain ClassList
m1 ClassMain ::= "class" Identifier "{" "public" "static" "void" "main"
"(" "String" "[" "]" Identifier ")" "{" Statement "}" "}"
m1 Identifier ::= <IDENTIFIER>
m1 ClassList ::= /*vide */
m3 | ( Class )+
m3 Class ::= "class" Identifier Parent "{" ClassBody "}"
m3 Parent ::= ("extends" Identifier )?
m3 ClassBody ::= /* vide */
#m3/m4-only | Method
m5 | ( Variable | Method )+
m3 Method ::= "public" Type Identifier "(" FormalArgs ")"
"{" MethodBody "return" Expression ";" "}"
m3 MethodBody ::= /* vide */
m5 | ( Variable | Statement )+
m5 Variable ::= Type Identifier ";"
m3 Type ::= Identifier
m3 | "int"
m3 | "boolean"
m3 FormalArgs ::= /* vide */
m4 | Type Identifier ("," Type Identifier )*
m3 Args ::= /* vide */
m4 | Expression ("," Expression )*
m1 Statement ::= "System" "." "out" "." "println" "(" Expression ")" ";"
m6 | Identifier "=" Expression ";"
m7 | "{" MethodBody "}"
m7 | "if" "(" Expression ")" Statement "else" Statement
m7 | "while" "(" Expression ")" Statement
m1 Expression ::= <INTEGER_LITERAL>
m2 | "(" Expression ")"
m2 | Expression ("&&"|"<"|"+"|"-"|"*") Expression
m3 | Expression "." Identifier "(" Args ")"
m3 | "new" Identifier "(" ")"
m4 | Identifier
m6 | <BOOLEAN_LITERAL>
m6 | "!" Expression
m6 | "this"
m9 Type ::= "int" "[" "]"
m9 Expression ::= Expression "[" Expression "]"
m9 | Expression "." "length"
m9 | "new" "int" "[" Expression "]"
m9 Statement ::= Identifier "[" Expression "]" "=" Expression ";"
```
La première colonne donne une décomposition par jalon (milestone) pour la définition de la syntaxe MiniJAVA et le


développement des autres phases du compilateur. Les fichiers de tests **src/test/resources/Jalons/Test10***
reprennent les mêmes jalons. Les classes de test **phase.*.SuccessfulMilestonesTest** utilisent ces mêmes jalons.

2. 2. Différences avec la version originale
Les différences avec la grammaire de Andrew J. Appel, Modern Compiler Implementation in Java sont :
**ClassBody ::= (Variable|Method)*** au lieu de **Variable* Method***. Plus conforme et plus général. Évite un
conflit LR inutile (ou une récursivité droite).
**MethodBody ::= (Variable|Statement)*** au lieu de **Variable* Statement***.
Gestion des variables de bloc : **"{" (Variable|Statement)* "}"** remplace **"{" (Statement)* "}"**.
Un token **<BOOLEAN_LITERAL>** à la place de 2 tokens **true** et **false**.
**"System" "." "out" "." "println"** remplace **"System.out.println"**. Juste pour le plaisir de la conformité
JAVA.

2. 3. Précisions lexicales pour MiniJAVA
Dans un esprit de conformité avec JAVA, l'analyse lexicale de MiniJAVA intègre :
Les commentaires : **//** et **/* */**.
La définition du token **<INTEGER_LITERAL>** par **0|[1-9][0-9]***. Pas de compatibilité avec la notation octale !
La définition JFlex du token **IDENTIFIER** par **[:jletter:][:jletterdigit:]***
Chouette ! c'est JAVA qui valide les identificateurs MiniJAVA.
Chouette ! **src/test/resources/Running/PeanoPlusUTF8Матрёшка.txt** montre du cyrillique !

(Bonus 0) On peut aussi ajouter l'utilisation du souligné (underscore) ainsi que les formes hexadécimales et binaires pour les
littéraux Entiers de JAVA.

2. 4. Quelques Hypothèses sémantiques pour MiniJAVA et le compilateur
Pour la réalisation du compilateur, on suppose que :
la méthode **System.out.println(...)** n'imprime que des entiers ;
l'attribut **length** ne s'applique que sur un tableau ;
il existe une classe **Object** (rappel : une classe sans **extends** est traitée comme **extends Object** ) ;
la classe **Object** contient la méthode **Object.equals(Object)** : cf. implémentation fournie dans
**phase.c_semantic.BuildSymTab** et **phase.e_codegen.LinkRuntime**  ;
l'héritage des méthodes, le polymorphisme et la redéfinition (overridding) ne seront pas gérés intégralement dans la
compilation. En pratique, la génération finale MIPS pourra supposer les méthodes identifiées uniquement par leur
nom. Plus précisément, la redéfinition est gérée dans la phase sémantique avec le contrôle de type, mais le code MIPS
généré n'utilisera que le nom de la méthode pour former le label MIPS, n'autorisant donc pas plusieurs méthodes
avec le même nom (surcharge), et n'autorisant donc pas plus la rédéfinition de méthode ;
la liaison « dynamique » ou « tardive » n'est pas gérée par le compilateur ;
le nombre de paramètres des méthodes pourra être borné à trois dans la génération finale ;
(optionnel) les variables sont initialisées.

## 3. Priorité et Associativité

3. 1. Priorité et associativités dans JAVA
La définition des priorités et associativités dans JAVA (et donc pour MiniJAVA) :


```
Priorité Opérateur Type Associativité
```
```
1 (basse)
```
### =

### += -= *= ...

```
Affectations Droite
```
```
2? : Opérateur Ternaire Droite
3 || OU logique Gauche
4 && ET logique Gauche
5 | OU inclusif bit à bit Gauche
6 ^ OU exclusif bit à bit Gauche
7 & ET bit à bit Gauche
8 == != Égalités Gauche
```
```
9
```
### < <= > >=

```
instanceof
Comparaisons Gauche
```
```
10 << >> >>> Décalages bits Gauche
11 + - Addition Soustraction Gauche
12 * / % Multiplication, division, moduloGauche
```
### 13

### ++ --

### + -! ~

```
( type )
```
```
Pré-incréments
Opérateurs unaires
Transtypage
```
```
Droite
```
```
14 ++ -- Post-incréments Droite
```
```
15 (haute)
```
### ()

### []

### ·

```
Parenthèses
Élément de tableau
Sélection attribut/méthode
```
```
Gauche
```
Attention : il n'y a pas de définition explicite des priorités et des associativités dans Java Language Specification. La table
précédente est obtenue par inférence à partir de la grammaire LL non ambiguë de la spécification JAVA (ici JAVA 8).

Attention : il existe un effet de bord gênant des priorités dans CUP : lorsque des tokens ont une priorité déclarée dans CUP,
ils sont considérés comme plus prioritaires que les tokens sans priorité. Ainsi quand on ajoute un nouveau token dans la
spécification avec un nouveau conflit Shift/Reduce, CUP ne signalera éventuellement pas ce conflit qu'il considère déjà résolu
avec la priorité par défaut.

## 4. Description de l'AST

4. 1. Nœuds de l'AST de MiniJAVA
Voici une description synthétique de l'AST (paquetage **phase.b_syntax.ast.*** ) avec les constructeurs de chaque nœud.
Dans le code, ce sont des record JAVA qui sont utilisés : cf. la section 2 du Mémento JAVA.

N.B. : les attributs des nœuds sont des arguments de la fabrique (méthode **build** ), les autres arguments étant (1) le label,

(2) les nœuds enfants dans l'AST ainsi que (3)  la position du nœud dans le texte analysé.


### AST_DESCRIPTION

===> **Classes Abstraites** <===
**AstNode** ( **AstNode** ... fils) _// classe ancêtre ..._
**Expr** ( **AstNode** ... fils) _// classe abstraite pour Expr*_
**Stmt** ( **AstNode** ... fils) _// classe abstraite pour Stmt*_
===> **Listes** <===
**AstList** <R **extends AstNode** > () _// AstNode avec fils homogènes_
**void add** (R node) _// avec construction itérative_
===> Déclarations et autres <===
**Axiom** ( **KlassMain** klassMain, **AstList** < **Klass** > klassList)
_// Programme Minijava_
**Formal** ( **Type** typeId, **Ident** varId) _// Paramètre formel de méthode_
**Ident** ( **String** name) _// Identificateurs_
**Klass** ( **Ident** klassId, **Ident** parentId, **AstList** < **Variable** > vars,
**AstList** < **Method** > methods) _// Déclaration de classe_
**KlassMain** ( **Ident** klassId, **Ident** argId, **Stmt** stmt)
_// Déclaration classe main()_
**Method** ( **Type** returnType, **Ident** methodId, **AstList** < **Formal** > fargs,
**AstList** < **Variable** > vars, **AstList** < **Stmt** > stmts, **Expr** returnExp)
_// Déclaration de méthode_
**Type** (compil.util. **MJType** type) _// Identificateur de type_
**Variable** ( **Type** typeId, **Ident** varId) _// Déclaration de variable_
===> **Expression** <===
**ExprArrayLength** ( **Expr** array) _// Taille d'un tableau_
**ExprArrayLookup** ( **Expr** array, **Expr** index)
_// Accès élément d'un tableau_
**ExprArrayNew** ( **Expr** size) _// Instanciation d'un tableau entiers_
( **Expr** size, compil.util. **MJType** type) _// autres types de tableau_
**ExprCall** ( **Expr** receiver, **Ident** methodId, **AstList** < **Expr** > args)
_// Appel de méthode d'objet_
**ExprIdent** ( **Ident** varId) _// Utilisation de Variable_
**ExprLiteralBool** ( **Boolean value** ) _// Constante Booléenne_
**ExprLiteralInt** ( **Integer value** ) _// Constante Entière_
**ExprNew** ( **Ident** klassId) _// Instanciation d'objet_
**ExprOpBin** ( **Expr** expr1, compil.util. **MJOpertors** op, **Expr** expr2)
_// Opérateur Binaire_
**ExprOpUn** (compil.util. **MJOperators** op, **Expr** expr)
_// Opérateur Unaire_
===> **Instructions** <===
**StmtArrayAssign** ( **Ident** arrayId, **Expr** index, **Expr value** )
_// Affectation élément tableau_
**StmtAssign** ( **Ident** varId, **Expr value** )
_// Affectation de variable_
**StmtBlock** ( **AstList** < **Variable** > vars, **AstList** < **Stmt** > stmts)
_// Bloc d'instructions_
**StmtIf** ( **Expr** test, **Stmt** ifTrue, **Stmt** ifFalse)
_// Instruction if then else_


```
StmtPrint ( Expr expr) // Impression valeur entière
StmtWhile ( Expr test, Stmt body) // Boucle While.
```
## 5. Gestion des erreurs

5. 1. Éléments
Le traitement d'erreurs n'est pas la priorité pour notre compilateur MiniJAVA. C'est une question importante pour la
réalisation d'un compilateur, mais un peu gourmande en temps pour cet enseignement.

Il convient toutefois de pouvoir stopper l'exécution en cas d'erreurs. L'exception **compil.util.CompilerException** est
définie pour cela.

Souvent une erreur ne nécessite pas un arrêt immédiat de l'exécution, mais interdit de passer à la phase suivante de la
compilation. C'est par exemple pratique de pouvoir exécuter toutes les fonctions de l'analyse sémantique même si une des
fonctions implique de ne pas continuer la génération. On gère ce cas par exemple dans la phase sémantique (méthode
**phase.c_semantic.Semantic::execute** ) en utilisant un booléen **error** , qui est activé en cas d'erreur et testé en fin de
phase pour lever une exception : les visiteurs sont exécutés en séquence sous la forme «  **error = [visiteur].execute()
|| error**  » et une exception est levée à la fin de la séquence si «  **error**  ».

## 6. Décoration d'Arbres

6. 1. Attributs sémantiques
Les phases d'analyse sémantique et de génération de la forme intermédiaire travaillent à partir de l'arbre de syntaxe abstrait
et consistent principalement à ajouter dans l'arbre des informations utiles ou nécessaires pour la génération finale du code
MIPS : par exemple,

```
la liaison des identificateurs avec leur déclarations ;
le typage pour les expressions du langage ;
les transtypages implicites dans les expressions ;
la nature des variables (statique/dynamique, locale/globale, etc.) ainsi que les contraintes pour leur implantation
mémoire (pile, tas, registre, etc.) ;
les chemins d'exécution pour l'analyse sémantique dynamique (cf. coutures d'arbres) ;
...
```
6. 2. Calcul des attributs sémantiques par parcours récursif
Le calcul des attributs se fait naturellement en utilisant un parcours récursif en profondeur de l'AST. Différents choix sont
toutefois possibles sur la façon de partager ou de propager les valeurs des attributs entre voisins :

1. solution « parcours récursif pure » : les attributs hérités sont des paramètres d'appel de la fonction récursive, les
    attributs synthétisées sont des valeurs de retour de la fonction récursive.
2. solution «  parcours récursive sans paramètres »  : les attributs hérités sont gérés avec une variable globale
    **currentValue** et une variable locale **savedValue** suivant le schéma :
       AttrType currentValue=rootValue;
       visit(AstNode node) {
       AttrType savedValue = currentValue; // Sauvegarde
       currentValue = calcul(currentValue,node); // Héritage de l'attribut
       for (AstNode enfants : node) visit(enfant); // Récursions
       currentValue = savedValue; // Restauration
       }


3. solution «  parours récursif sans retour »  : les attributs synthétisés sont gérés avec une variable globale **retour**
    suivant le schéma :
       AttrType retour;
       visit(AstNode node) {
       visit(enfant1); // Récursion
       AttrType r1 = retour; // Sauvegarde temporaire
       visit(enfant2); // ...
       AttrType r2 = retour;
       ...
       retour = calcul(r1,r2,...); // Synthèse de l'attribut
       return;
       }
4. solution « parcours avec stockage » : les schémas précédents peuvent être simplifiés si les valeurs des attributs sont
    stockées pour chaque nœud de récursion et accessibles entre nœuds voisins (cf. section suivante).

6. 3. Mise en œuvre pour le compilateur MiniJAVA
Pour éviter de « polluer » les classes de l'AST, le choix est de n'avoir qu'un unique prototype pour le parcours récursif (patron
Visiteur) et donc une solution « sans paramètres et sans retour ». Le stockage des attributs se fait aussi de façon neutre pour
l'AST, en utilisant un dictionnaire de type **Map<AstNode,AttrType>** pour chaque attribut sémantique. La classe générique

**phase.c_semantic.SemanticAttribut<R>** donne une interface rapide pour le stockage des attributs.

Le stockage des Attributs permet de simplifier le schéma « parcours récursif sans retour » dans lequel on n'a plus besoin de
la variable **retour** car on peut accéder à l'attribut d'un enfant avec le dictionnaire de l'attribut. De même, le schéma
« parcours récursif sans paramètre » n'a plus besoin de la variable **savedValue** pour sauvegarder la valeur de l'attribut.

Pour le compilateur MiniJAVA, on réalise donc le calcul des attributs sémantiques suivant les deux schémas qui suivent :

```
pour les attributs hérités :
SemanticAttribute attr = new SemanticAttributey<AttrType>();
AttrType currentValue = rootValue;
visit(AstNode node) {
attr.set(node, currentValue); // Stockage
currentValue = calcul(currentValue,node); // Héritage de l'attribut
for (AstNode enfants : mode) visit(enfant); // Récursions
currentValue = attr.get(node); // Restauration
}
```
```
pour les attributs synthétisés :
SemanticAttribute attr = new SemanticAttribute<AttrType>();
visit(AstNode node) {
for (AstNode enfant : mode) visit(enfant); // Récursions
AttrType tmp = calcul(attr.get(enfant1),attrget(enfant2)...) // Synthèse de l'attribut
attr.set(node, tmp) ; // Stockage
return;
}
```

## 7. Table des Symboles

7. 1. Portées pour MiniJAVA
Dans Java ou MiniJAVA, les portées sont produites par (de la granularité la plus fine à la granularité la plus forte) :

```
les « blocs d'instructions » avec des variables locales,
les « méthodes » avec les variables locales et les paramètres. Pour notre compilateur, on choisit d'utiliser 2 portées
différentes pour les paramètres (portée parente) et pour les variables locales (portée enfant). Ce n'est pas un choix
très naturel, mais cela rend service dans la phase de génération de code.
les « classes » avec les attributs et les méthodes (et les classes internes en JAVA),
la « Racine », qui est la portée globale contenant les classes.
```
En pratique, comme nous excluons la possibilité d'avoir des classes internes ainsi que des blocs de code static (qui sont
exécutés au chargement de la classe dans la machine virtuelle, donc avant toute autre méthode de la classe), une table des
symboles pour MiniJAVA possède des portées « classe » à la racine, qui contiennent des portées « méthode » au deuxième
niveaux, et ensuite des portées « bloc » sur les niveaux suivants.

7. 2. Tables des symboles et portées
La structure de données pour la table des symboles est fournie dans le paquetage **phase.c_semantic.symtab.*** :
interface **SymbolTable** et classe **SimpleSymbolTable**. Chaque portée (classe **Scope** ) possède sa table des symboles ; en
fait, comme on sépare les espaces de nommage avec d'un côté les variables, de l'autre les méthodes, chaque portée possède
des tables de symboles. On ajoute une troisième collection ou table de symboles pour les classes enfants (lorsque la portée
est une portée de classe) : c'est la réalisation de l'arbre des portées.

7. 3. L'arbre des portées (avec la gestion des visibilités)
L'arbre des portées est un arbre défini dans la classe **phase.c_semantic.symtab.Scope**  :

```
l'arbre est chaîné dans les 2 sens (enfants et parent) ;
les nœuds de l'arbre correspondent aux différentes portées des déclarations des identificateurs. Un identificateur est
visible dans sa portée, ainsi que dans les portées descendantes dans la table des symboles ;
un identificateur dans une portée peut devenir invisible dans une portée enfant qui définit un identificateur de même
nom. C'est le cas par exemple lorsqu'une classe enfant introduit un identificateur qui est déjà utilisé dans une classe
parente, le second « cache » le premier ;
de manière spécifique pour l'orienté objet, la tables de symboles intègre le concept d'héritage de classe, c'est-à-dire
qu'un identificateur est aussi recherché en remontant si besoin l'arbre d'héritage des classes. Ainsi, la recherche d'un
identificateur (méthodes lookUp* ) à un endroit d'un programme consiste donc à rechercher l'identificateur dans la
portée courante, et en cas d'échec à remonter dans les portées parentes jusqu'à la racine.
```
La liaison entre l'AST et l'arbre des portées est réalisée avec un attribut sémantique hérité (argument
**SemanticAttribute<Scope> attrScope** du record **SemanticTree** ) qui associe à chaque nœud de l'AST sa portée
courante.

Remarque : L'héritage des classes est codé dans la structure d'arbre des portées en utilisant la classe
**phase.c_semantic.CheckInheritance** qui vérifie l'absence de boucles dans l'héritage, puis modifie la table des symboles
en intégrant l'arbre d'héritage à la racine de l'arbre des portées. La construction de la table des symboles est donc réalisée
en deux passes.
N.B.  : l'effet de la seconde passe est visible dans l'affichage de la méthode de test
**phase.c_semantic.SuccessfulMilestonesTest#jalonFile**.

7. 4. Séparation des identificateurs
La table des symboles gère de façon séparée les identificateurs pour les noms de classes, les noms de méthodes, et les noms
de variables ou d'attributs :


```
chaque Scope de la table des symboles contient 3 dictionnaires de type Map<String,Info> pour les identificateurs
définis localement dans la portée : l'attribut variables pour les objets InfoVar , ; l'attribut methods pour les objets
InfoMethod , et l'attribut klasses pour les objets InfoKlass  ;
la table des symboles Scope décline l'interface traditionnelle suivant la nature des identificateurs avec les méthodes
lookupVariable , insertVariable , getVariables , lookupKlass , etc., lookupMethod , etc. ;
les méthodes lookup* intègrent la recherche récursive en remontant l'arbre des portées. Les autres méthodes
agissent uniquement sur la portée courante.
```
## 8. Représentation Intermédiaire

8. 1. Hypothèses pour la génération de code
Pour simplifier les phases suivantes de la compilation, on réduit un peu le spectre du compilateur en supposant que :

```
les méthodes deviennent maintenant globales, c'est-à-dire que les noms de méthodes sont uniques dans le fichier
source. Ainsi, dans la représentation intermédiaire comme dans le code final MIPS, une méthode correspond à un
label avec le nom de la méthode. En cas de duplication, la détection se fera au niveau de l'assemblage avec MARS et
un message duplicated label  ;
toutes les « variables » de MiniJAVA ou de la forme intermédiaire possède une mise en œuvre en mémoire identique
avec un mot de 32 bits. On simplifie ainsi le calcul des tailles, des alignements, etc.
```
8. 2. Classes, interfaces, et records
La Représentation Intermédiaire est fournie dans le paquetage **phase.d_intermediate.ir.*** et le record
**phase.d_intermediate.IntermediateRepresentation**.

La Représentation Intermédiaire utilise un schéma « code à 3 adresses » : un programme est une séquence d'instructions
**IRquadruple** , et une instruction peut potentiellement utiliser trois variables (ou « adresses », ou **IRvariable** ) : **arg1** , **arg2** ,
**result** , et une opération **op** (un énumérateur de **compil.util.MJOperators** ). Cette utilisation est spécifique pour chaque
type d'instruction.

Les « adresses » **IRVariable** se déclinent en :

```
IRConst pour des constantes ou valeurs immediate de l'assembleur MIPS,
IRLabel pour des noms de labels/étiquettes qui deviendront des adresses de saut dans l'assembleur MIPS,
IRTempVar pour des variables ajoutées dans la génération de code intermédiaire (variables temporaires pour
exécuter les calculs, etc.),
phase.c_semantic.symtab.InfoVar pour les variables issues du code source (la classe InfoVar implémente
aussi l'interface IRVariable ).
```
Voici une description synthétique de la forme Intermédiaire du compilateur MiniJAVA :


### IR_DESCRIPTION

===> **IntermediateRepresentation** .java <===
**List** < **IRQuadruple** > program; _// Programme intermédiaire_
**Scope** rootScope; _// Table de symboles de l'AST_
**List** < **IRTempVar** > tempos; _// Symboles IR : tempo_
**List** < **IRConst** > consts; _// Symboles IR : const_
**List** < **IRLabel** > labels; _// Symboles IR : label_
**IRTempo** buildTemp( **String** scope) _// Variable Tempo (scope=currentMethodName)_
**IRConst** buildConst( **int value** ) _// Variable Const_
**IRLabel** buildLabel( **String** name) _// Variable Label_
**IRLabel** buildLabel() _// Variable label (nom unique autogénéré)_
===> **IRQuadruple** .java : **interface** pour Q*.java <===
**MJOperators** op()
**IRVariable** arg
**IRVariable** arg
**IRVariable** result _// « result = arg1 op arg2 »_
===> records Q*.java <===
**QAssign** ( **MJOperators** op, **IRVariable** arg1, **IRVariable** arg2, **IRVariable** result)
_// result = arg1 op arg_
**QAssignArrayFrom** ( **IRVariable** arg1, **IRVariable** arg2, **IRVariable** result)
_// result = arg1[arg2]_
**QAssignArrayTo** ( **IRVariable** arg1, **IRVariable** arg2, **IRVariable** result)
_// result[arg2] = arg_
**QAssignUnary** ( **MJOperators** op, **IRVariable** arg1, **IRVariable** result)
_// result = op arg_
**QCall** ( **IRLabel** arg1, **IRConst** arg2, **IRVariable** result)
_// result = Call arg1 <nbParam=arg2>_
**QCallStatic** ( **IRLabel** arg1, **IRConst** arg2)
_// static void Call arg1 <nbParam=arg2>_
**QCopy** ( **IRVariable** arg1, **IRVariable** result)
_// result = arg_
**QJump** ( **IRLabel** arg1) _// Goto arg_
**QJumpCond** ( **IRLabel** arg1, **IRVariable** arg2)
_// IfFalse arg2 Goto arg_
**QLabel** ( **IRLabel** arg1) _// Label arg_
**QLabelMeth** ( **IRLabel** arg1, **IRConst** arg2)
_// LabelMeth arg1 <nbParam=arg2>_
**QLength** ( **IRVariable** arg1, **IRVariable** result)
_// result = length(arg1)_
**QNew** ( **IRLabel** arg1, **IRVariable** result)
_// result = new arg_
**QNewArray** ( **IRLabel** arg1, **IRVariable** arg2, **IRVariable** result)
_// result = new arg1[arg2]_
**QParam** ( **IRVariable** arg1) _// Param arg_
**QReturn** ( **IRVariable** arg1) _// Return arg_


## 9. Génération MIPS

9. 1. Classes et allocation mémoire
La génération du code MIPS est réalisée dans le paquetage **phase.e_codegen** (ainsi que dans le paquetage
**phase.e_codegen.access** ).

Les classes utilisées sont :

```
MIPSRegister  : une énumération pour gérer les noms de registre MIPS dans les différentes classes du paquetage ;
MipsWriter  : une classe utilitaire pour écrire le texte MIPS dans un fichier. Cette classe contient un ensemble de
méthodes dites helpers pour produire et formater un jeu d'instructions MIPS suffisant pour notre compilateur ;
Allocator  : une classe utilitaire pour l'allocation mémoire de l'ensemble des variables de la forme intermédiaire.
Cette classe contient la création pour chaque variable d'une instance de type access.Access qui produit le code
MIPS pour les méthodes de chargement ou de sauvegarde entre une variable et un registre. Cette classe produit aussi
le code MIPS pour la construction de la trame d'appel d'une méthode (paramètres et variables locales de la
méthode) ;
N.B. 1 : la méthode Allocator::methodAlloc gère l'allocation pour les arguments, et ce quelque soit leur
nombre, c'est-à-dire ≥ 4 ;
N.B. 2  : les méthodes tempoAlloc et methodAlloc traitent différemment la méthode de classe main
(allocation statique en utilisant le registre $gp ) des méthodes d'instances (allocation dans la pile en utilisant le
registre $fp ).
ToMips  : la classe du visiteur qui traduit la forme intermédiaire en programme MIPS ;
LinkRuntime  : la classe utilitaire qui ajoute un runtime MIPS (prédéfini). Le code assembleur du runtime est ajouté (à
la fin du) au programme produit par la traduction ToMips  ;
CodeGen  : la classe appelée par le compilateur (classe compil.Compiler ) pour la phase de génération de code du
compilateur. La méthode Codegen::execute enchaîne : la création du fichier MIPS, l'allocation mémoire, la
traduction de la forme intermédiaire en code MIPS et l'ajout du runtime MIPS.
```
Quelques remarques importantes pour l'allocation mémoire :

```
MiniJAVA ne contient pas l'accès explicite aux champs d'un objet autrement que sur this. Dans la grammaire, le seul
usage du token DOT est l'appel d'une méthode. Les attributs d'un objet ne sont accédés que sur la variable this qui
est toujours dans le registre $a0  ;
la taille d'un objet est définie en prenant la somme des attributs de la classe et de ces ancêtres. De même pour le
calcul des offsets permettant d'accéder aux champs ;
les attributs sont toujours accédés sous la forme offset($a0)  ;
seul la méthode main() contient des variables globales (temporaires). Elles sont référencées par offset($gp)  ;
les variables locales (temporaires ou du programme) sont enregistrées dans le cadre d'appel ;
les tailles des cadres d'appel ( framesize ) sont calculées à partir d'une partie fixe (sauvegarde des registres) et
incrémentées pour chaque déclaration de variable locale ;
les variables locales (= presque toutes les variables) sont accédées par offset($fp) (convention du cadre d'appel :
les variables locales d'une méthode sont dans la pile) ;
```

```
pour simplifier l'écriture de notre compilateur, on choisit de ne pas allouer les paramètres d'appels 1, 2 et 3 dans les
registres $a_i (pour rappel, $a_0 est utilisé pour this ), mais de les allouer comme de vraies variables locales dans le
cadre d'appel. Il faudra donc, qu'à l'appel d'une fonction, que l'on initialise ces variables locales avec les valeurs des
registres. Ce choix est un choix d'implémentation de l'appelée qui ne change rien à la convention d'appel ;
N.B. sur ce choix : il est sous-optimal car il ne profite pas des allocations dans un registre encouragées par la
convention d'appel. Mais, en contre-partie, il évite des risques d'écrasement quand on doit faire un appel et
remplacer, dans les registres $a_i , les paramètres d'appel de l'appelante par ceux de l'appelée.
Par exemple, une traduction un peu rapide de f(int toto, int tutu) { this.f(tutu,toto) } sous
une forme move $a1, $a2 ; move $a2, $a1; jal f est clairement fausse ;
la seule allocation de variable dans un registre est celle de this dans le registre $a_0. Un compilateur performant
réaliserait ici un travail important pour une allocation optimale dans les registres $t_i$, $s_i$ des variables locales
ou temporaires de notre forme intermédiaire. (cf. Algorithme de coloration de graphe).
```
9. 2. Utilisation des registres et convention d'appel
La convention d'appel est illustrée dans les exercices des TP sur l'assembleur MIPS ainsi que dans les diapositives du cours.

La classe **phase.e_codegen.Allocator** implémente déjà l'allocation mémoire à l'intérieur du cadre d'appel (frame) et la
position des arguments dans les registres et sur la pile.

```
MIPS_REGISTER
====> Registres et Convention d'appel MIPS <====
$gp Référence aux variables globales
$fp Frame Pointer :
Référence aux variables locales de méthode
Sauvegardé par l'appelant
$sp La pile ...
$ra Adresse de retour
Sauvegardé par l'appelé
$a0-$a3 Les 4 premiers arguments de méthode.
$a0=this
Sauvegardés par l'appelant
$v0 Valeurs de retour de méthode
Non sauvegardés
$v0 $v1 Calculs temporaires des instructions IR
Non sauvegardés
$s0-$s7 Inutilisés, disponibles si besoin
Sauvegardés par l'appelé
$t0-$t9 Inutilisés, disponibles si besoin
Sauvegardés par l'appelant
```

### MIPS_CALL

```
====> Séquences d'appel <====
appelant :
instruction*
### OUVERTURE ###
# - Sauvegarde dans la pile des registres non "préservés" : $fp, $a*, $t*, $v*
# - Écriture des arguments dans $a0, $a1, $a2, $a3, puis dans la pile
# N.B. Danger écrasement : si les valeurs des arguments de l'appelé dépendent
# des arguments de l'appelant, il ne faut pas prendre ces valeurs dans
# les registres $a_i mais dans la sauvegarde des $a_i sur la pile!
jal appelé
## FERMETURE ###
# - Lecture de la valeur de retour dans $v
# - Suppression des arguments eventuels dans la pile
# - Restauration des registres non "préservés"
instruction*
```
```
appelé:
### PROLOGUE ###
# - Création du cadre d'appel sur la pile ($fp = $sp , $sp += framesize)
# - Sauvegarde dans le cadre d'appel des registres "préservés" : $ra, $s*
# - liaisons des arguments $a0, $a1, $a2, $a3 comme variables locales :
# allocation de ces variables dans les registres $a_i$
# versus
# recopie dans la frame avec les autres variables locales (évite le
# risque d'écrasement des $a_i)
instruction*
### ÉPILOGUE ###
# Écriture de la valeur de retour dans $v
# Restauration des registres "préservés"
# Suppression du cadre d'appel/restauration de la pile ($sp = $fp)
jr $ra
```
9. 3. Sélection d'instructions
Pour la réalisation du compilateur MiniJAVA, on peut se limiter à un ensemble réduit d'instructions MIPS (cf. helpers dans la
classe **phase.e_codegen.MipsWriter** ).


### MIPS_INSTRUCTION_SET

```
====> Instructions MIPS pour Minijava ( MipsWriter ) <====
==> Jumps <==
jump( String name) "j " + name
jumpIfNot( Reg r0, String name)
"beq " + r0 + ", $zero, " + name
jumpIn( String name) "jal " + name
jumpOut() "jr $ra"
==> Load / Store <==
load( Reg r0, int immediate)
"li " + r0 + ", " + immediate
loadOffset( Reg r0, int offset, Reg r1)
"lw " + r0 + ", " + offset + "(" + r1 + ")"
storeOffset( Reg r0, int offset, Reg r1)
"sw " + r0 + ", " + offset + "(" + r1 + ")"
move( Reg r0, Reg r1) "move " + r0 + ", " + r
==> Operations <==
plus( Reg r0, Reg r1) "add " + r0 + ", " + r0 + ", " + r
plus( Reg r0, int immediate)
"addi " + r0 + ", " + r0 + ", " + immediate
moins( Reg r0, Reg r1) "sub " + r0 + ", " + r0 + ", " + r
fois( Reg r0, Reg r1) "mult " + r0 + ", " + r1 + "\n" +
"mflo " + r
fois4( Reg r0) "sll " + r0 + ", " + r0 + ", 2"
et( Reg r0, Reg r1) "and " + r0 + ", " + r0 + ", " + r
inferieur( Reg r0, Reg r1)
"slt " + r0 + ", " + r0 + ", " + r
not ( Reg r0) "seq " + r0 + ", $zero, " + r
==> Misc <==
inRange( Reg r0, Reg r1, Reg r2) // r0 = ( 0 <= r1 < r2 )
"sltu " + r0 + ", " + r1 + ", " + r2);
```
9. 4. Édition des liens, Runtime
L'environnement d'exécution (interaction avec le système d'exploitation) du code produit par le compilateur est réalisé par la
classe **phase.e_codegen.LinkRuntime** qui fait la concaténation d'un Runtime MIPS au code produit par la traduction du
code intermédiaire. Ce code fournit les fonctions :

```
_new_object pour l'allocation dynamique de mémoires ( malloc ). La mémoire allouée est initialisée à zéro ;
equals pour la méthode boolean Object.equals(Object o)  ;
_system_out_println pour l'impression d'une valeur entière ;
_system_exit pour la terminaison avec exit status et impression.
```

### RUNTIME_MIPS

### #### RUNTIME MIPS ####

_new_object:
_## "void *malloc(int size)"
## IN $a0 = number of bytes
## OUT $v0 = allocated address_
li $v0, 9
syscall _# sbrk
# initialize with zeros_
move $t0, $a
move $t1, $v
__LoopIn: _# do until $t0=_
beq $t0, $zero, __LoopOut
sb $zero, 0 ($t1)
addi $t1, $t1, 1
addi $t0, $t0, - 1
j __LoopIn
__LoopOut: _# done_
jr $ra

equals: _## boolean Object.equals(Object)_
seq $v0, $a0, $a
jr $ra

_system_out_println:
_## void System.out.println(int x)
## IN $a0 = integer to print_
li $v0, 1
syscall _# print int_
li $a0, 10 _# char LineFeed_
li $v0, 11
syscall _# print char_
jr $ra

_system_exit:
_## void System.exit(int status)
## IN $a0 = exit status_
move $a1, $a
la $a0, **MsgExit**
li $v0, 4
syscall _# print string_
move $a0, $a
li $v0, 1
syscall _# print int_
li $v0, 17
syscall _# exit with status_


```
.data
MsgExit : .asciiz "Exit status "
```
## 10. Résumé AST et IR par milestone

Apparition des différents nœuds de l'AST et des instructions Intermédiaires en fonction des jalons du langage MiniJAVA :

```
Ja-
lon
phase.b_syntax.ast.* phase.d_intermediate.ir.*
```
```
1 Hello World Axiom, KlassMain, Ident, ExprLiteralInt, StmtPrint QLabel, QParam, QCallStatic
2 Calculette ExprOpBin QAssign
```
```
3
```
```
Classes, Méthodes,
Instanciation Klass, Method, Type, ExprNew, ExprCall QLabelMeth, QReturn, QCall, QNew
```
```
4
```
```
Paramètres formels et
Arguments
Formal, ExprIdent
```
```
5 Variables Variable
6 Expressions ExprOpUn, ExprLiteralBool, StmtAssign QAssignUnary, QCopy
7 Instructions StmtBlock, StmtIf, StmtWhile QJump, QJumpCond
```
```
9 Tableaux d'entiers
```
```
StmtArrayAssign, ExprArrayNew, ExprArrayLoo-
kup, ExprArrayLength
```
```
QAssignArrayFrom, QAssignArrayTo, QNe-
wArray, QLength
```
CSC4251_4252, Télécom SudParis, Pascal Hennequin, Denis Conan, J.Paul Gibson Last modified: Novembre 2025


