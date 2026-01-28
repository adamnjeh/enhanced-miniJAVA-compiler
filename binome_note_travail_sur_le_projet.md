
Ce projet est réalisé par :
- Njeh Adam
- Zaabar Azer Hassine

# Notes du binôme pour expliquer le travail réalisé et pour répondre aux questions sur le projet

Cette page au format
[MarkDown](https://docs.gitlab.com/ee/user/rich_text_editor.html#input-rules
"MarkDown") sert (1) à indiquer l'état d'avancement des travaux dans
le projet MiniJAVA, (2) à fournir vos réponses aux questions qui sont
posées dans l'énoncé, et (3) à toute autre information permettant de
mieux comprendre ce qui a été fait, ce qui est en cours de réalisation
sans être finalisé, et ce qui pose problème.

## Phase 1 : Analyse lexicale et syntaxique

### État d'avancement des travaux sur la phase

- [x] Spécification JFlex (minijava.jflex) : terminée
- [x] Spécification CUP (minijava.cup) : terminée
- [x] Jalons 1-7 : terminés
- [x] Jalon 9 (tableaux d'entiers) : terminé
- [x] Visiteur PrettyPrint : fonctionnel
- [x] Tests SuccessfulMilestonesTest : passent
- [x] Tests ErrorsLexicalSyntacticTest : passent

### Questions

**1. est-il possible de définir la valeur d'un entier sous la forme octale ?**

 Il n'est pas possible de définir un entier sous forme octale. La règle pour les nombres entiers est la suivante :
 ``` java
 Integer = 0 | [1-9] [0-9]*
```
Cela signifie qu'un entier est soit le chiffre 0 seul, soit un nombre commençant par un chiffre de 1 à 9 suivi par d'autres chiffres. Les littéraux commençant par 0 suivi d'autres chiffres (comme 07 ou 012 pour la notation octale) ne sont pas autorisés et provoqueront une erreur lexicale. Seuls les entiers en notation décimale sont acceptés.


 **2. dans une méthode, peut-on écrire « int a; a = 0; int b; b = n; » ? ou doit-on plutôt écrire « int a; int b; a = 0; b = n; » ?**

 Oui, les deux formes sont correctes. La grammaire du langage autorise l'entrelacement des déclarations de variables et des instructions dans un même bloc de méthode.

 **3. est-il possible de mettre un attribut de classe (static) dans la classe qui contient la méthode main ?**

 Non, ce n'est pas possible. La définition de la classe qui contient la méthode main est très stricte. Cette classe spéciale, définie par la règle klassMain, ne peut contenir que la méthode main et rien d'autre : ni attributs (qu'ils soient static ou non), ni autres méthodes.

De plus, le mot-clé static n'est autorisé que pour la déclaration de la méthode main. Il n'est pas possible de déclarer des attributs static dans aucune classe.

**4. est-il possible d'avoir une variable locale dans la méthode main ?**

Oui, c'est tout à fait possible. La grammaire permet à la méthode main d'avoir un corps qui est un bloc d'instructions. À l'intérieur de ce bloc, on peut déclarer des variables locales, tout comme dans n'importe quelle autre méthode.

### Commentaires du binôme sur la phase :

La phase 1 a été complétée avec succès. La spécification JFlex gère correctement les tokens (mots-clés, opérateurs, littéraux, identificateurs) et la spécification CUP implémente la grammaire complète de MiniJAVA avec les priorités et associativités correctes. Les tableaux d'entiers (`int[]`) et de booléens (`boolean[]`) sont supportés.

## Phase 2 : Analyse Sémantique : Table des symboles

### État d'avancement des travaux sur la phase

- [x] Visiteur DisplayVarDeclarations : terminé
- [x] Visiteur DisplayScopes : terminé
- [x] Visiteur DisplayVarDeclarationsInScopes : terminé
- [x] Visiteur BuildSymTab : terminé
- [x] Gestion de la variable `this` : terminée
- [x] Détection des redéfinitions (already defined) : terminée
- [x] CheckInheritance (cycles, héritage) : terminé
- [x] VarUndefUnused (identificateurs non définis/utilisés) : terminé
- [x] Support des tableaux dans la table des symboles : terminé
- [x] Tests SuccessfulMilestonesTest : passent
- [x] Tests ErrorsSemanticsUndefOrDupTest : passent
- [x] Tests ErrorsSemanticsInheritanceTest : passent

### Questions

**1. lorsque l'on écrit un visiteur héritant du visiteur par défaut AstVisitorDefault, à quoi sert l'appel à la méthode defaultVisit dans les méthodes redéfinies ?**

`AstVisitorDefault` fournit un comportement de visite “standard” centralisé dans `defaultVisit` : typiquement, il assure la descente récursive dans les sous-nœuds (et la propagation des informations/attributs nécessaires au fil du parcours) de manière uniforme pour tous les nœuds. Quand on redéfinit une méthode `visit()` dans un visiteur concret, appeler `defaultVisit(n)` permet donc de conserver automatiquement ce parcours par défaut, tout en ajoutant seulement le traitement spécifique (contrôles sémantiques, collecte d’infos, ...). Ca évite de réécrire la logique de traversée à la main et surtout d’oublier de visiter certains enfants, ce qui rend les passes plus fiables et plus faciles à maintenir.

**2. lorsque l'on ajoute un nouveau type de nœud dans l'AST, faut-il modifier le visiteur par défaut AstVisitorDefault ? si oui, pourquoi ?**

Oui, si on ajoute un nouveau type de nœud dans l’AST, il faut généralement mettre à jour le “contrat” de visite en ajoutant la méthode `visit(NouveauNoeud n)` (dans l’interface `AstVisitor`), puis fournir une implémentation correspondante dans `AstVisitorDefault` (souvent en déléguant à `defaultVisit(n)`). Sinon, les visiteurs existants ne compilent plus (car une méthode obligatoire manque), et le nouveau nœud risque de ne pas être parcouru automatiquement : on perd alors la traversée récursive “standard” (descente dans les enfants, propagation d’infos), ce qui peut provoquer des oublis de vérification sémantique ou de génération de code sur des sous-arbres.

**3. que fait notre compilateur en cas d'erreur dans la gestion de l'héritage (détection d'un cycle) ?**

En cas d’erreur sur l’héritage, notre passe de vérification de l’héritage (ex. `checkInheritance`) détecte la boucle, affiche un message d’erreur, puis signale l’échec de l’analyse sémantique. À la fin de la phase sémantique, le compilateur considère qu’il y a des “Semantic Error(s)” et interrompt la compilation en levant une exception (type `CompilerException`) : la compilation s’arrête donc avant les phases suivantes, et aucun code MIPS n’est généré.

**4. notre compilateur considère-t-il comme une erreur de redéfinition l'écrasement d'un paramètre d'appel par une variable locale ? Qu'en est-il du compilateur javac ?**

Dans notre compilateur, ce n’est pas considéré comme une redéfinition : les paramètres formels sont insérés dans une portée dédiée (portée des arguments), puis le corps de la méthode et les blocs (`StmtBlock`) créent des portées filles, comme l’insertion d’une variable ne vérifie les doublons que dans la portée courante, une variable locale peut donc porter le même nom qu’un paramètre (elle le masque/shadow). En revanche, avec le compilateur Java `javac`, redéclarer un identifiant déjà utilisé par un paramètre (même dans un bloc interne) est une erreur de compilation : un paramètre ne peut pas être masqué par une variable locale.

**5. notre compilateur accepte-t-il la séquence qui suit ? Qu'en est-il du compilateur javac ? `{ int a; a = 0; b = 0; int b; }`**

Notre compilateur l’accepte : même si le `int b;` apparaît après `b = 0;` dans le texte, la construction de la table des symboles insère d’abord toutes les déclarations locales du bloc, puis vérifie/visite les instructions ; ainsi, `b` est déjà connu au moment où l’affectation `b = 0;` est analysée. En revanche, `javac` refuse ce code : en Java, la portée d’une variable locale commence à sa déclaration, donc utiliser `b` avant `int b;` déclenche une erreur de compilation (variable non déclarée à cet endroit).

### Commentaires du binôme sur la phase :

La phase 2 a été complétée avec succès. La table des symboles est correctement construite avec l'arbre des portées. L'héritage Java est intégré dans l'arbre des portées après vérification de l'absence de cycles. Le bonus VarUndefUnused est implémenté avec la recherche des méthodes (liaison statique).

## Phase 3 : Analyse Sémantique : Contrôle de type

### État d'avancement des travaux sur la phase

- [x] Visiteur TypeChecking : terminé
- [x] Calcul de l'attribut Type pour toutes les expressions : terminé
- [x] Vérification des contraintes de typage : terminée
- [x] Support du transtypage implicite (héritage) : terminé
- [x] Support des tableaux (ExprArrayNew, ExprArrayLookup, ExprArrayLength) : terminé
- [x] Bonus VarUndefUnused avec recherche des méthodes : terminé
- [x] Tests SuccessfulMilestonesTest : passent
- [x] Tests ErrorsSemanticsTypingTest : passent
- [x] Tests ErrorsSemanticsArrayTest : passent

### Questions

**1. Le compilateur MiniJAVA gère-t-il la surcharge ? Si ce n'est pas le cas, que fait le compilateur ? (cf. aussi section 2.4 du Mémento MiniJAVA)**

Non, ce compilateur MiniJAVA ne gère pas la surcharge (overloading) : dans une même classe, on ne peut pas déclarer plusieurs méthodes portant le même nom avec des listes de paramètres différentes, car les méthodes sont indexées uniquement par leur nom dans la table des symboles. Ainsi, si on tente de redéfinir une méthode homonyme dans la même portée de classe, la construction de la table des symboles détecte une duplication d’identificateur (`Identifier already defined …`), signale une erreur sémantique et la compilation est interrompue (au lieu de sélectionner une "bonne" signature comme le ferait Java).

**2. Le compilateur MiniJAVA gère-t-il la redéfinition ? la liaison dynamique ? Si ce n'est pas le cas, que fait le compilateur ? (cf. aussi section 2.4 du Mémento MiniJAVA)**

La redéfinition (override) est prise en charge de façon partielle : une classe fille peut déclarer une méthode de même nom qu’une méthode héritée, ce qui la masque dans la table des symboles lors des recherches effectuées depuis la portée de la classe fille. En revanche, le compilateur ne fait pas de liaison dynamique (tardive) des appels de méthodes (pas de “dispatch” polymorphe) : un appel `e.m(...)` est résolu de manière statique à la compilation à partir du type **déclaré** du receveur `e` (la méthode recherchée est celle trouvée dans la classe correspondant à ce type, via l’héritage), et le code généré cible directement cette méthode. Conséquence, si l’objet réel à l’exécution est d’une sous-classe qui redéfinit `m`, cette redéfinition n’est pas sélectionnée automatiquement (elle ne sera utilisée que si le receveur est typé comme la sous-classe), ce qui limite/empêche le polymorphisme tel qu’en Java.

**3. Dans le code du visiteur TypeChecking, comment voit-on que le type est un attribut synthétisé ?**

On voit que `Type` est un attribut synthétisé parce qu’il est calculé **en remontant** à partir des sous-expressions : dans `TypeChecking`, les méthodes `visit(Expr...)` commencent typiquement par visiter les enfants (`accept(this)`), puis récupèrent leurs types via `getType(enfant)` et finissent par poser le type du nœud courant via `setType(n, ...)` (par exemple après un opérateur binaire/unnaire, un accès tableau, un appel de méthode, ...). Autrement dit, la valeur `Type(n)` n’est pas transmise par le parent (attribut hérité) mais produite par le nœud à partir des informations calculées sur ses fils et stockée dans `semanticTree.attrType()`, ce qui correspond exactement à la définition d’un attribut synthétisé.

**4. Pourquoi la méthode compareType appelée par la méthode checkType est-elle récursive ?**

`compareType(t1, t2)` est récursive parce qu’elle ne vérifie pas seulement l’égalité stricte des types : elle doit aussi décider si `t2` est compatible avec `t1` via le sous-typage (transtypage implicite **vers le haut** dans la hiérarchie des classes). Concrètement, si `t2` est un type de classe différent de `t1`, la méthode remonte la chaîne des ancêtres de `t2` (elle récupère la classe correspondant à `t2`, puis rappelle `compareType(t1, typeDuParentDe(t2))`, puis le parent du parent, ...) jusqu’à trouver `t1` ou atteindre la racine (`Object`/`null`). Cette récursion permet donc d’accepter des affectations/passage d’arguments du style « un `C` peut être utilisé là où on attend un `B` » lorsque `C extends B`.

### Commentaires du binôme sur la phase :

La phase 3 a été complétée avec succès. Le contrôle de type vérifie toutes les contraintes de typage de MiniJAVA, y compris le transtypage implicite via l'héritage (méthode récursive `compareType`). Les tableaux sont entièrement supportés avec vérification des types d'éléments.

## Phase 4 : Génération de la Représentation Intermédiaire (IR)

### État d'avancement des travaux sur la phase

- [x] Visiteur Intermediate : terminé
- [x] Traduction de toutes les expressions : terminée
- [x] Traduction de toutes les instructions : terminée
- [x] Support des tableaux (QNewArray, QAssignArrayFrom, QAssignArrayTo, QLength) : terminé
- [x] Optimisation des constantes à la compilation : terminée
- [x] Court-circuit pour l'opérateur AND : terminé
- [x] Tests SuccessfulMilestonesTest : passent

### Questions

**1. Pour traduire les nœuds de l'AST de type ExprNew, que fait notre compilateur ? Quel constructeur ?**

Notre compilateur traduit un nœud `ExprNew` (instanciation d'objet `new KlassName()`) en utilisant le constructeur `QNew(IRLabel, IRVariable)`. Concrètement :
- On visite d'abord les enfants via `defaultVisit(n)` (bien que `ExprNew` n'ait pas de sous-expressions)
- On crée une nouvelle variable temporaire avec `newTemp()` pour stocker l'adresse de l'objet créé
- On associe cette variable au nœud via `setVar(n, newTemp())`
- On émet l'instruction IR `QNew(buildLabel(n.klassId().name()), getVar(n))` qui représente l'allocation mémoire

Exemple : pour `new Test2()`, on génère quelque chose comme `t_0 = new Test2`, où `t_0` est la variable temporaire qui contiendra l'adresse de l'objet alloué.

**2. Quel est le rôle de l'attribut currentMethod ? Comment est-il manipulé ? Est-ce un attribut synthétisé ou hérité ?**

`currentMethod` est un **attribut hérité** (attribut de contexte) qui contient le nom de la méthode actuellement traduite. Son rôle est d'associer une portée locale aux variables temporaires `IRTempVar` générées, ce qui permet une meilleure gestion de l'allocation mémoire ultérieure (chaque variable temporaire appartient à une méthode spécifique).

**Manipulation :**
- Initialisé à `null` dans le constructeur de `Intermediate`
- Au début de la visite de `KlassMain` ou `AstMethod`, on sauvegarde l'ancienne valeur (`saved = this.currentMethod`)
- On positionne le nouveau contexte (`this.currentMethod = "main"` ou `this.currentMethod = n.methodId().name()`)
- On visite les enfants (la valeur est propagée/héritée vers le bas de l'arbre)
- À la fin, on restaure l'ancienne valeur (`this.currentMethod = saved`)

C'est un attribut hérité car il est transmis du parent vers les enfants lors de la traversée de l'AST, permettant aux nœuds descendants (expressions, instructions) de savoir dans quelle méthode ils se trouvent.

**3. Que fait notre compilateur du problème du dangling else ? Comment le traduit-on ?**

Le "dangling else" n'est pas un problème dans MiniJAVA car la grammaire est non ambiguë : chaque `if` a **obligatoirement** une clause `else` explicite (règle : `if (expr) stmt else stmt`). Il n'y a donc pas d'ambiguïté sur l'association else/if comme en C.

**Traduction :**
Notre compilateur traduit un `StmtIf` de manière classique avec deux labels :
1. On évalue la condition `test` et récupère son résultat dans une variable
2. On émet `QJumpCond(l1, getVar(n.test()))` : saute à `l1` si la condition est **fausse**
3. On traduit le bloc `ifTrue` (exécuté si condition vraie)
4. On émet `QJump(l2)` pour sauter à la fin
5. On pose le label `l1` (début du bloc else)
6. On traduit le bloc `ifFalse`
7. On pose le label `l2` (fin du if-else)

Cette structure garantit une exécution correcte : soit on exécute `ifTrue` puis on saute après `ifFalse`, soit on saute directement à `ifFalse`.

**4. Quel usage fait-on des étiquettes/labels ? Pour quels types de nœud de l'AST sont-elles utilisées et pourquoi ?**

Les labels (étiquettes) servent de **points de destination** pour les instructions de saut dans le code intermédiaire. On les utilise pour implémenter les structures de contrôle :

**1. Méthodes (`KlassMain`, `AstMethod`) :**
- Label de méthode avec `QLabelMeth` ou `QLabel` : marque le point d'entrée de la méthode
- Permet aux instructions `QCall` de savoir où sauter pour appeler une méthode
- Exemple : `"main"` ou `"Start"<2>` (méthode Start avec 2 paramètres)

**2. Instructions conditionnelles (`StmtIf`) :**
- Deux labels (`l1`, `l2`) pour gérer les branchements if-then-else
- `l1` marque le début du bloc `else`, `l2` marque la fin du `if`
- Utilisés avec `QJumpCond` (saut conditionnel) et `QJump` (saut inconditionnel)

**3. Boucles (`StmtWhile`) :**
- Deux labels (`l1`, `l2`) pour gérer l'itération
- `l1` marque le début de la boucle (où on reteste la condition), `l2` marque la sortie
- Permet de revenir au début avec `QJump(l1)` et de sortir avec `QJumpCond(l2, condition)`

**4. Appels de méthodes (`ExprCall`, `StmtPrint`) :**
- Labels pour identifier les fonctions appelées (nom de méthode ou fonction système comme `_println`, `_exit`)
- Utilisés dans `QCall` et `QCallStatic`

**Pourquoi ?** Les labels sont essentiels car le code intermédiaire est linéaire (séquence d'instructions), mais l'exécution n'est pas toujours séquentielle : il faut des points de repère pour implémenter les sauts conditionnels, boucles et appels de fonctions. C'est l'équivalent des adresses/numéros de ligne en langage machine.

### Commentaires du binôme sur la phase :

La phase 4 a été complétée avec succès. La représentation intermédiaire génère du code à 3 adresses correct pour tous les nœuds de l'AST. Des optimisations ont été ajoutées : évaluation des constantes à la compilation et court-circuit pour l'opérateur AND.

## Phase 5 : Génération de Code MIPS

### État d'avancement des travaux sur la phase

- [x] Visiteur ToMips : terminé
- [x] Convention d'appel MIPS (caller-save, callee-save) : terminée
- [x] Support des tableaux (allocation, accès, longueur) : terminé
- [x] Vérification des bornes de tableaux : terminée
- [x] Allocateur mémoire : terminé
- [x] LinkRuntime (édition de liens) : terminé
- [x] Tests SuccessfulMilestonesTest : passent (17/17)
- [x] Tests OtherRunningExamplesTest : passent (9/10, 1 skipped UTF8)
- [x] Tests BookModernCompilerTest : passent

### Questions

**1. Quels sont les instructions de la représentation intermédiaire (quadruplets) qui sont impliquées dans la réalisation de la convention d'appel ? Quelles sont les méthodes utilitaires de la classe ToMips que l'on peut enchaîner pour la mise en œuvre de la convention d'appel (de l'appel au retour, chez l'appelante et chez l'appelée) ? Indiquer la séquence.**

**Instructions IR impliquées dans la convention d'appel :**

1. **QParam** : Empile les paramètres avant un appel (collectés dans `ArrayList<IRVariable> params`)
2. **QCall** : Appel d'une méthode d'instance avec `nbArgs` paramètres
3. **QCallStatic** : Appel d'une fonction statique (comme `_println`, `_exit`)
4. **QLabelMeth** : Marque le point d'entrée d'une méthode avec son nombre de paramètres
5. **QReturn** : Retour depuis une méthode avec une valeur de retour

**Séquence complète de la convention d'appel :**

**CÔTÉ APPELANT (visit(QCall)) :**
```
1. callerSave()              // Sauvegarde T0-T9, FP, A0-A3 sur la pile
2. regLoad(A1-A3, params)    // Charge arguments 1,2,3 dans A1, A2, A3
3. regLoad(A0, params[0])    // Charge argument 0 (this) dans A0 (en dernier!)
4. mw.jumpIn(function)       // jal vers la fonction
5. callerRestore()           // Restaure T0-T9, FP, A0-A3 depuis la pile
6. regStore(V0, result)      // Récupère le résultat depuis V0
7. params.clear()            // Nettoie la liste des paramètres
```

**CÔTÉ APPELÉ (visit(QLabelMeth)) - PROLOGUE :**
```
1. mw.label(function)                    // Label de la méthode
2. mw.move(FP, SP)                       // FP = SP (sauvegarde SP)
3. mw.plus(SP, -frameSize)               // Alloue la trame
4. calleeSave()                          // Sauvegarde RA et S0-S7
5. mw.storeOffset(A1-A3, -40($fp)...)    // Recopie A1,A2,A3 en variables locales
```

**CÔTÉ APPELÉ (visit(QReturn)) - ÉPILOGUE :**
```
1. calleeRestore()           // Restaure RA et S0-S7
2. regLoad(V0, returnValue)  // Charge la valeur de retour dans V0
3. mw.move(SP, FP)           // Désalloue la trame (SP = FP)
4. mw.jumpOut()              // jr $ra (retour)
```

**Justifications de l'ordre :**
- **A0 chargé en dernier** : Évite l'écrasement. Si un argument dépend de `this` (ex: `rec.f(this.field)`), charger A0 en premier détruirait l'accès à `this.field`. On charge donc A1-A3 d'abord, puis A0.
- **callerSave avant les charges** : Les registres T0-T9 et A0-A3 peuvent contenir des valeurs de l'appelant qu'on doit préserver.
- **calleeSave après allocation trame** : RA contient l'adresse de retour, S0-S7 doivent être préservés par l'appelé.

**2. Dans une méthode d'instance, comment le compilateur MiniJAVA accède-t-il à un attribut de l'instance ? Via quel registre ?**

Le compilateur accède aux attributs d'instance via le **registre $A0** qui contient le pointeur `this`.

**Mécanisme détaillé :**

1. **Convention d'appel** : Lors d'un appel de méthode `objet.methode(args)`, le paramètre implicite `this` (le receveur de l'appel) est toujours passé comme premier paramètre dans le registre **$A0**.

2. **Allocation mémoire** : Dans la passe `Allocator`, les attributs de classe sont alloués avec un décalage (offset) depuis le début de l'objet. Par exemple, dans une classe avec héritage :
   ```
   class Test4 { int a; }           → a à l'offset 0($a0)
   class Test3 extends Test4 {      → a à l'offset 0($a0)
       int b; boolean c;             → b à l'offset 8($a0), c à l'offset 4($a0)
   }
   ```

3. **Accès via AccessOff** : L'allocateur crée un `AccessOff` pour chaque attribut d'instance. Par exemple `int a` devient `AccessOff(0, $a0)`, ce qui génère les instructions MIPS :
   - **Lecture** : `lw $v0, 0($a0)` (charge l'attribut `a` dans V0)
   - **Écriture** : `sw $v0, 0($a0)` (stocke V0 dans l'attribut `a`)

4. **Dans les méthodes** : Le paramètre `this` reste dans $A0 pendant l'exécution du prologue, puis les variables locales accèdent aux attributs via leur offset relatif à $A0.

**Exemple concret (Test109) :**
```java
class Test2 {
    int d;           // offset 20($a0)
    int[] e;         // offset 16($a0)
    
    public int Start(int y) {
        d = 4;       // Génère: li $v0, 4; sw $v0, 20($a0)
        e[0] = a;    // Charge e depuis 16($a0), puis accès tableau
    }
}
```

**3. Quelles sont les variables globales dans un programme MiniJAVA ? Où sont-elles en mémoire ?**

Dans MiniJAVA, les **variables globales** sont les **variables temporaires créées dans le main** (portée "main"). Elles sont les seules variables qui ne sont ni des paramètres, ni des variables locales de méthodes, ni des attributs d'instance.

**Variables globales :**
- Ce sont les `IRTempVar` dont le `scope()` est `"main"` (créées lors de la traduction du corps du main)
- Exemple : Dans Test109, `t_78` et `t_79` stockent respectivement l'objet `new Test2()` et le résultat de l'appel `Start(0)`

**Allocation en mémoire :**

1. **Segment de données (.data)** : Les variables globales sont allouées dans le **global pointer ($GP)** avec un offset. L'allocateur calcule un `globalSize` qui est la taille totale nécessaire.

2. **AccessOff avec $GP** : Chaque variable globale obtient un `AccessOff(offset, $gp)`. Par exemple :
   ```
   Access {t_78=0($gp), t_79=4($gp), ...}
   globalSize (main) 8  // 2 variables × 4 octets
   ```

3. **Accès MIPS** : 
   - **Lecture** : `lw $v0, 0($gp)` pour `t_78`
   - **Écriture** : `sw $v0, 4($gp)` pour `t_79`

**Pourquoi $GP ?**
- Le registre **$GP (Global Pointer)** est initialisé au début du programme pour pointer vers le segment de données
- Il permet un accès rapide aux variables globales avec des adresses relatives
- Les variables globales persistent pendant toute l'exécution du programme

**Résumé des zones mémoire dans MiniJAVA :**
- **Tas (heap)** : Objets et tableaux alloués dynamiquement (via `_new_object`)
- **Pile (stack)** : Variables locales de méthodes, paramètres sauvegardés, registres caller/callee-saved
- **Segment de données ($GP)** : Variables globales (temporaires du main)
- **Segment de code (.text)** : Instructions MIPS du programme

### Commentaires du binôme sur la phase :

La Phase 5 a été complétée avec succès. Tous les visiteurs de ToMips ont été implémentés pour générer du code MIPS correct à partir de la représentation intermédiaire. Les points clés de l'implémentation :

1. **Convention d'appel MIPS** : Respecte scrupuleusement la séparation caller-save (T0-T9, FP, A0-A3) et callee-save (RA, S0-S7). L'ordre de chargement des paramètres évite l'écrasement prématuré de $A0.

2. **Gestion des tableaux** : Les tableaux sont représentés avec la longueur dans le premier mot, suivie des données. La vérification des bornes (0 ≤ index < length) est systématique avec saut vers les labels d'erreur `_error_array_bounds` et `_error_negative_array_size`.

3. **Optimisations** : Le visiteur QCopy implémente deux optimisations pour éviter les copies inutiles quand la source ou la destination est déjà dans un registre (AccessReg).

4. **Tests** : Les 16 tests de milestones passent tous, et l'exécution MIPS (avec MARS) produit les résultats attendus. Le compilateur MiniJAVA est maintenant complet et fonctionnel !

## Résumé global du projet

### Fonctionnalités implémentées

- [x] Phase 1 : Analyse lexicale et syntaxique (Jalons 1-9)
- [x] Phase 2 : Table des symboles avec héritage
- [x] Phase 3 : Contrôle de type complet
- [x] Phase 4 : Génération de la représentation intermédiaire
- [x] Phase 5 : Génération de code MIPS
- [x] Tableaux d'entiers : support complet dans toutes les phases
- [x] Bonus VarUndefUnused : recherche des méthodes avec liaison statique

### Tests

- Tous les tests de milestones passent (phases 1-5)
- Tests d'erreurs sémantiques passent
- Exécution MIPS avec MARS fonctionnelle
