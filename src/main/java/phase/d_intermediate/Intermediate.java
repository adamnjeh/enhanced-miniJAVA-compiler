package phase.d_intermediate;

import compil.util.Debug;
import compil.util.MJPrimitiveTypes;
import compil.util.MJType;
import phase.b_syntax.ast.AstMethod;
import phase.b_syntax.ast.AstNode;
import phase.b_syntax.ast.AstVisitorDefault;
import phase.b_syntax.ast.Axiom;
import phase.b_syntax.ast.ExprArrayLength;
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
import phase.b_syntax.ast.StmtBlock;
import phase.b_syntax.ast.StmtIf;
import phase.b_syntax.ast.StmtPrint;
import phase.b_syntax.ast.StmtWhile;
import phase.c_semantic.SemanticAttribute;
import phase.c_semantic.SemanticTree;
import phase.d_intermediate.ir.IRConst;
import phase.d_intermediate.ir.IRLabel;
import phase.d_intermediate.ir.IRQuadruple;
import phase.d_intermediate.ir.IRTempVar;
import phase.d_intermediate.ir.IRVariable;
import phase.d_intermediate.ir.QAssign;
import phase.d_intermediate.ir.QAssignArrayFrom;
import phase.d_intermediate.ir.QAssignArrayTo;
import phase.d_intermediate.ir.QAssignUnary;
import phase.d_intermediate.ir.QCall;
import phase.d_intermediate.ir.QCallStatic;
import phase.d_intermediate.ir.QCopy;
import phase.d_intermediate.ir.QJump;
import phase.d_intermediate.ir.QJumpCond;
import phase.d_intermediate.ir.QLabel;
import phase.d_intermediate.ir.QLabelMeth;
import phase.d_intermediate.ir.QLength;
import phase.d_intermediate.ir.QNew;
import phase.d_intermediate.ir.QNewArray;
import phase.d_intermediate.ir.QParam;
import phase.d_intermediate.ir.QReturn;

/**
 * Génération de la forme intermédiaire (Code à 3 adresses).
 * 
 * @author Pascal Hennequin
 * @author Denis Conan
 */
public class Intermediate extends AstVisitorDefault {
    /**
     * l'axiome ou nœud racine de l'AST.
     */
    protected final Axiom axiom;
    /**
     * l'arbre sémantique.
     */
    protected final SemanticTree semanticTree;
    /**
     * La représentation intermédiaire en sortie de la génération.
     */
    protected final IntermediateRepresentation ir;
    /**
     * {@code true} si des erreurs dans la forme intermédiaire.
     */
    protected boolean error;
    /**
     * L'attribut synthétisé Var. Variable IR pour les résultats des expressions.
     */
    protected final SemanticAttribute<IRVariable> varAttr;
    /**
     * L'attribut synthétisé currentMethod. Utilisé comme portée pour les variables
     * IR temporaires.
     */
    protected String currentMethod;

    /**
     * Construit une génération de la forme intermédiaire.
     * 
     * @param axiom l'axiome ou nœud racine de l'AST.
     */
    public Intermediate(final Axiom axiom, final SemanticTree semanticTree) {
        this.axiom = axiom;
        this.semanticTree = semanticTree;
        this.ir = new IntermediateRepresentation(semanticTree);
        this.varAttr = new SemanticAttribute<>();
        this.currentMethod = null;
        this.error = false;
    }

    /**
     * Exécute la génération de la forme intermédiaire.
     * 
     * @return la forme intermédiaire.
     * @throws compil.util.CompilerException si programme Intermédiaire invalide.
     */
    public IntermediateRepresentation execute() {
        axiom.accept(this);
        if (Debug.INTERMED) {
            Debug.log(this.ir);
        }
        if (this.error) {
            throw new compil.util.CompilerException("Programme Intermédiaire invalide");
        }
        return this.ir;
    }

    // Helpers
    
    /**
     * Génération erreur sur variable null.
     * 
     * @param irv une variable.
     * @return la variable si non null, une variable "undef" sinon.
     */
    protected IRVariable nonNull(final IRVariable irv) {
        if (irv != null) {
            return irv;
        }
        this.error = true;
        return new IRVariable() { /* une variable indéfinie */
            public String name() {
                return "_UNDEF_";
            }

            public MJType type() {
                return MJPrimitiveTypes.VOID;
            }

            public String toString() {
                return "_UNDEF_";
            }
        };
    }

    /**
     * Retourne l'attribut Var.
     * 
     * @param n le nœud de l'AST.
     * @return la valeur de l'attribut Var.
     */
    protected IRVariable getVar(final AstNode n) {
        return nonNull(this.varAttr.get(n));
    }

    /**
     * Positionne l'attribut Var.
     * 
     * @param n   le nœud de l'AST.
     * @param irv la valeur de l'attribut Var.
     */
    protected void setVar(final AstNode n, final IRVariable irv) {
        this.varAttr.set(n, irv);
    }

    /**
     * Ajoute une instruction au programme IR.
     * 
     * @param irq l'instruction ajoutée en fin de programme.
     */
    protected void add(final IRQuadruple irq) {
        this.ir.program().add(irq);
    }

    /**
     * Crée un label unique.
     * 
     * @return le label.
     */
    protected IRLabel buildLabel() {
        return this.ir.buildLabel();
    }

    /**
     * Crée un label avec nom.
     * 
     * @param name le nom de Label.
     * @return le label.
     */
    protected IRLabel buildLabel(final String name) {
        return this.ir.buildLabel(name);
    }

    /**
     * Crée une constante.
     * 
     * @param value la valeur de la constante.
     * @return la constante.
     */
    protected IRConst buildConst(final int value) {
        return this.ir.buildConst(value);
    }

    /**
     * Crée une variable temporaire dans la portée de la méthode.
     * 
     * @return la variable temporaire.
     */
    protected IRTempVar newTemp() {
        return this.ir.buildTemp(this.currentMethod);
    }

    /**
     * Recherche d'une variable de l'AST dans la table des symboles.
     * 
     * @param name le nom de la variable.
     * @param n    le nœud de l'AST (-> portée courante).
     * @return la variable IR ou {@code null} si indéfinie.
     */
    protected IRVariable lookupVar(final String name, final AstNode n) {
        return semanticTree.attrScope().get(n).lookupVariable(name);
    }

    /**
     * Évalue une opération binaire sur deux constantes.
     * 
     * @param op l'opérateur.
     * @param c1 la première constante.
     * @param c2 la deuxième constante.
     * @return le résultat de l'opération ou null si l'opération n'est pas supportée.
     */
    protected Integer evalBinaryConst(final compil.util.MJOperators op, final IRConst c1, final IRConst c2) {
        int v1 = c1.value();
        int v2 = c2.value();
        return switch (op) {
            case PLUS -> v1 + v2;
            case MINUS -> v1 - v2;
            case TIMES -> v1 * v2;
            case LESS -> v1 < v2 ? 1 : 0;
            case AND -> (v1 != 0 && v2 != 0) ? 1 : 0;
            default -> null;
        };
    }

    /**
     * Évalue une opération unaire sur une constante.
     * 
     * @param op l'opérateur.
     * @param c la constante.
     * @return le résultat de l'opération ou null si l'opération n'est pas supportée.
     */
    protected Integer evalUnaryConst(final compil.util.MJOperators op, final IRConst c) {
        int v = c.value();
        return switch (op) {
            case NOT -> v == 0 ? 1 : 0;
            case MINUS -> -v;
            default -> null;
        };
    }

    /////////////////// Visit ////////////////////
    @Override
    public void visit(final KlassMain n) {
        final String mainMeth = "main";
        add(new QLabel(buildLabel(mainMeth)));
        String saved = this.currentMethod;
        this.currentMethod = mainMeth;
        defaultVisit(n);
        this.currentMethod = saved;
        add(new QParam(buildConst(0)));
        add(new QCallStatic(buildLabel("_exit"), buildConst(1)));
    }

    @Override
    public void visit(final AstMethod n) {
        add(new QLabelMeth(buildLabel(n.methodId().name()), buildConst(1 + n.fargs().nbChildren())));
        String saved = this.currentMethod;
        this.currentMethod = n.methodId().name();
        defaultVisit(n);
        this.currentMethod = saved;
        add(new QReturn(getVar(n.returnExp())));
    }

    // Expressions
    @Override
    public void visit(final ExprOpBin n) {
        // Cas particulier : opérateur AND avec évaluation en court-circuit
        if (n.op() == compil.util.MJOperators.AND) {
            // traduction(exp1)
            n.expr1().accept(this);
            IRVariable var1 = getVar(n.expr1());
            
            // Optimisation : si exp1 est une constante
            if (var1 instanceof IRConst) {
                int val1 = ((IRConst) var1).value();
                if (val1 == 0) {
                    // exp1 est false, résultat = false sans évaluer exp2
                    setVar(n, buildConst(0));
                    return;
                } else {
                    // exp1 est true, résultat = exp2
                    n.expr2().accept(this);
                    setVar(n, getVar(n.expr2()));
                    return;
                }
            }
            
            // Traduction avec court-circuit : exp1 ? exp2 : false
            final IRLabel l0 = buildLabel();
            setVar(n, newTemp());
            add(new QCopy(var1, getVar(n)));
            add(new QJumpCond(l0, var1));  // saute à L0 si exp1 est false
            n.expr2().accept(this);
            add(new QCopy(getVar(n.expr2()), getVar(n)));
            add(new QLabel(l0));
            return;
        }
        
        // Pour les autres opérateurs
        defaultVisit(n);
        IRVariable var1 = getVar(n.expr1());
        IRVariable var2 = getVar(n.expr2());
        
        // Optimisation : évaluation des constantes à la compilation
        if (var1 instanceof IRConst && var2 instanceof IRConst) {
            Integer result = evalBinaryConst(n.op(), (IRConst) var1, (IRConst) var2);
            if (result != null) {
                setVar(n, buildConst(result));
                return;
            }
        }
        
        // Traduction générique
        setVar(n, newTemp());
        add(new QAssign(n.op(), var1, var2, getVar(n)));
    }

    @Override
    public void visit(final ExprOpUn n) {
        n.expr().accept(this);
        IRVariable var = getVar(n.expr());
        
        // Cas particulier : opérateur NOT avec évaluation conditionnelle
        if (n.op() == compil.util.MJOperators.NOT) {
            // Optimisation : si exp est une constante
            if (var instanceof IRConst) {
                int val = ((IRConst) var).value();
                setVar(n, buildConst(val == 0 ? 1 : 0));
                return;
            }
            
            // Traduction avec labels : exp ? false : true
            final IRLabel l0 = buildLabel();
            final IRLabel l1 = buildLabel();
            setVar(n, newTemp());
            add(new QJumpCond(l0, var));  // saute à L0 si exp est false
            // exp est true, résultat = false
            add(new QCopy(buildConst(0), getVar(n)));
            add(new QJump(l1));
            add(new QLabel(l0));
            // exp est false, résultat = true
            add(new QCopy(buildConst(1), getVar(n)));
            add(new QLabel(l1));
            return;
        }
        
        // Pour les autres opérateurs unaires (MINUS)
        // Optimisation : évaluation des constantes à la compilation
        if (var instanceof IRConst) {
            Integer result = evalUnaryConst(n.op(), (IRConst) var);
            if (result != null) {
                setVar(n, buildConst(result));
                return;
            }
        }
        
        // Traduction générique
        setVar(n, newTemp());
        add(new QAssignUnary(n.op(), var, getVar(n)));
    }

    @Override
    public void visit(final ExprLiteralInt n) {
        setVar(n, buildConst(n.value()));
    }

    @Override
    public void visit(final ExprLiteralBool n) {
        setVar(n, buildConst(n.value() ? 1 : 0));
    }

    @Override
    public void visit(final ExprCall n) {
        defaultVisit(n);
        add(new QParam(getVar(n.expForReceiver()))); // this
        for (AstNode f : n.args()) {
            add(new QParam(getVar(f)));
        }
        setVar(n, newTemp());
        add(new QCall(buildLabel(n.methodId().name()), buildConst(n.args().nbChildren() + 1), getVar(n)));
    }

    @Override
    public void visit(final ExprIdent n) {
        setVar(n, lookupVar(n.varId().name(), n));
    }

    @Override
    public void visit(final ExprNew n) {
        defaultVisit(n);
        setVar(n, newTemp());
        add(new QNew(buildLabel(n.klassId().name()), getVar(n)));
    }

    @Override
    public void visit(final ExprArrayNew n) {
        defaultVisit(n);
        setVar(n, newTemp());
        add(new QNewArray(buildLabel("int"), getVar(n.expForSize()), getVar(n)));
    }

    @Override
    public void visit(final ExprArrayLookup n) {
        defaultVisit(n);
        setVar(n, newTemp());
        add(new QAssignArrayFrom(getVar(n.expForArray()), getVar(n.expForIndex()), getVar(n)));
    }

    @Override
    public void visit(final ExprArrayLength n) {
        defaultVisit(n);
        setVar(n, newTemp());
        add(new QLength(getVar(n.expForArray()), getVar(n)));
    }

    // Instructions
    
    @Override
    public void visit(final StmtPrint n) {
        defaultVisit(n);
        add(new QParam(getVar(n.expr())));
        add(new QCallStatic(buildLabel("_println"), buildConst(1)));
    }

    @Override
    public void visit(final StmtAssign n) {
        defaultVisit(n);
        add(new QCopy(getVar(n.value()), lookupVar(n.varId().name(), n)));
    }

    @Override
    public void visit(final StmtBlock n) {
        defaultVisit(n);
    }

    @Override
    public void visit(final StmtIf n) {
        final IRLabel l1 = buildLabel();
        final IRLabel l2 = buildLabel();
        n.test().accept(this);
        add(new QJumpCond(l1, getVar(n.test())));
        n.ifTrue().accept(this);
        add(new QJump(l2));
        add(new QLabel(l1));
        n.ifFalse().accept(this);
        add(new QLabel(l2));
    }

    @Override
    public void visit(final StmtWhile n) {
        final IRLabel l1 = buildLabel();
        final IRLabel l2 = buildLabel();
        add(new QLabel(l1));
        n.test().accept(this);
        add(new QJumpCond(l2, getVar(n.test())));
        n.body().accept(this);
        add(new QJump(l1));
        add(new QLabel(l2));
    }

    @Override
    public void visit(final StmtArrayAssign n) {
        defaultVisit(n);
        add(new QAssignArrayTo(getVar(n.value()), getVar(n.index()), lookupVar(n.arrayId().name(), n)));
    }
}
