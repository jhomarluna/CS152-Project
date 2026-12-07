package edu.sjsu.fwjs;

import java.util.ArrayList;
import java.util.List;

import edu.sjsu.fwjs.parser.FeatherweightJavaScriptBaseVisitor;
import edu.sjsu.fwjs.parser.FeatherweightJavaScriptParser;

public class ExpressionBuilderVisitor extends FeatherweightJavaScriptBaseVisitor<Expression> {
    @Override
    public Expression visitProg(FeatherweightJavaScriptParser.ProgContext ctx) {
        List<Expression> stmts = new ArrayList<Expression>();
        for (int i=0; i<ctx.stat().size(); i++) {
            Expression exp = visit(ctx.stat(i));
            if (exp != null) stmts.add(exp);
        }
        return listToSeqExp(stmts);
    }

    @Override
    public Expression visitBareExpr(FeatherweightJavaScriptParser.BareExprContext ctx) {
        return visit(ctx.expr());
    }

    @Override
    public Expression visitIfThenElse(FeatherweightJavaScriptParser.IfThenElseContext ctx) {
        Expression cond = visit(ctx.expr());
        Expression thn = visit(ctx.block(0));
        Expression els = visit(ctx.block(1));
        return new IfExpr(cond, thn, els);
    }

    @Override
    public Expression visitIfThen(FeatherweightJavaScriptParser.IfThenContext ctx) {
        Expression cond = visit(ctx.expr());
        Expression thn = visit(ctx.block());
        return new IfExpr(cond, thn, null);
    }

    @Override
    public Expression visitInt(FeatherweightJavaScriptParser.IntContext ctx) {
        int val = Integer.valueOf(ctx.INT().getText());
        return new ValueExpr(new IntVal(val));
    }

    @Override 
    // Visits Boolean nodes
    public Expression visitBool(FeatherweightJavaScriptParser.BoolContext ctx) {
        boolean val = Boolean.valueOf(ctx.BOOL().getText());
        return new ValueExpr(new BoolVal(val));
    }

    @Override
    // Visits Null nodes
    public Expression visitNull(FeatherweightJavaScriptParser.NullContext ctx) {
        return new ValueExpr(new NullVal());
    }

    @Override
    // Visits variable reference nodes
    public Expression visitVarRef(FeatherweightJavaScriptParser.VarRefContext ctx) {
        String name = ctx.ID().getText();
        return new VarExpr(name);
    }

    @Override
    // Visits variable declaration nodes
    public Expression visitVarDecl(FeatherweightJavaScriptParser.VarDeclContext ctx) {
        String name = ctx.ID().getText();
        Expression exp = visit(ctx.expr());
        return new VarDeclExpr(name, exp);
    }

    @Override
    // Visits variable assignment nodes
    public Expression visitVarAssign(FeatherweightJavaScriptParser.VarAssignContext ctx) {
        String name = ctx.ID().getText();
        Expression exp = visit(ctx.expr());
        return new AssignExpr(name, exp);
    }

    @Override
    public Expression visitAddSub(FeatherweightJavaScriptParser.AddSubContext ctx) {
        Expression left = visit(ctx.expr(0));
        Expression right = visit(ctx.expr(1));

        Op op;
        if (ctx.op.getText().equals("+")) {
            op = Op.ADD;
        } else {
            op = Op.SUBTRACT;
        }

        return new BinOpExpr(op, left, right);
    }

    @Override
    public Expression visitMulDivMod(FeatherweightJavaScriptParser.MulDivModContext ctx) {
        Expression left = visit(ctx.expr(0));
        Expression right = visit(ctx.expr(1));

        Op op;

        switch (ctx.op.getText()) {
            case "*":
                op = Op.MULTIPLY;
                break;
            case "/":
                op = Op.DIVIDE;
                break;
            default:
                op = Op.MOD;
                break;
        }

        return new BinOpExpr(op, left, right);
    }

    @Override
    public Expression visitCmp(FeatherweightJavaScriptParser.CmpContext ctx) {
        Expression left = visit(ctx.expr(0));
        Expression right = visit(ctx.expr(1));

        Op op;

        switch (ctx.op.getText()) {
            case ">":
                op = Op.GT;
                break;
            case ">=":
                op = Op.GE;
                break;
            case "<":
                op = Op.LT;
                break;
            case "<=":
                op = Op.LE;
                break;
            default:
                op = Op.EQ;
                break;
        }

        return new BinOpExpr(op, left, right);
    }

    @Override
    public Expression visitWhile(FeatherweightJavaScriptParser.WhileContext ctx) {
        Expression cond = visit(ctx.expr());
        Expression body = visit(ctx.block());

        return new WhileExpr(cond, body);
    }

    @Override
    public Expression visitPrint(FeatherweightJavaScriptParser.PrintContext ctx) {
        Expression exp = visit(ctx.expr());

        return new PrintExpr(exp);
    }

    @Override
    public Expression visitParens(FeatherweightJavaScriptParser.ParensContext ctx) {
        return visit(ctx.expr());
    }

    @Override
    public Expression visitFullBlock(FeatherweightJavaScriptParser.FullBlockContext ctx) {
        List<Expression> stmts = new ArrayList<Expression>();
        for (int i=1; i<ctx.getChildCount()-1; i++) {
            Expression exp = visit(ctx.getChild(i));
            stmts.add(exp);
        }
        return listToSeqExp(stmts);
    }

    /**
     * Converts a list of expressions to one sequence expression,
     * if the list contained more than one expression.
     */
    private Expression listToSeqExp(List<Expression> stmts) {
        if (stmts.isEmpty()) return null;
        Expression exp = stmts.get(0);
        for (int i=1; i<stmts.size(); i++) {
            exp = new SeqExpr(exp, stmts.get(i));
        }
        return exp;
    }

    @Override
    public Expression visitSimpBlock(FeatherweightJavaScriptParser.SimpBlockContext ctx) {
        return visit(ctx.stat());
    }

    @Override
    public Expression visitEmptyStat(FeatherweightJavaScriptParser.EmptyStatContext ctx) {
        return new ValueExpr(new NullVal());
    }

    @Override
    public Expression visitFuncApp(FeatherweightJavaScriptParser.FuncAppContext ctx) {
        Expression function = new VarExpr(ctx.ID().getText());
        List<Expression> arguments = new ArrayList<Expression>();
    
        for (FeatherweightJavaScriptParser.ExprContext argument : ctx.expr()) {
            arguments.add(visit(argument));
        }
    
        return new FunctionAppExpr(function, arguments);
    }

    @Override
    public Expression visitFuncDec(FeatherweightJavaScriptParser.FuncDecContext ctx) {
        List<String> parameters = new ArrayList<String>();
    
        for (TerminalNode id : ctx.ID()) {
            parameters.add(id.getText());
        }
    
        return new FunctionDeclExpr(parameters, visit(ctx.block()));
    }
    
    @Override
    public Expression visitAssign(FeatherweightJavaScriptParser.AssignContext ctx) {
        return new AssignExpr(ctx.ID().getText(), visit(ctx.expr()));
    }
    
    @Override
    public Expression visitRef(FeatherweightJavaScriptParser.RefContext ctx) {
        return new VarExpr(ctx.ID().getText());
    }
    
    private Expression listToSeqExp(List<Expression> expressions) {
        if (expressions.isEmpty()) {
            return new ValueExpr(new NullVal());
        }
    
        Expression result = expressions.get(0);
        for (int i = 1; i < expressions.size(); i++) {
            result = new SeqExpr(result, expressions.get(i));
        }
    
        return result;
    }
}
