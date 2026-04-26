// Parser — รับ token จาก Lexer มาตรวจว่าเรียง syntax ไหม

import java.util.*;

public class Parser {
    private List<Token> tokens;
    private int pos;

    public Parser(List<Token> tokens) {
        this.tokens = tokens;
        this.pos = 0;
    }

    public List<ASTNode> parseProgram() {
        List<ASTNode> program = new ArrayList<>();
        skipNewlines();
        while (!isAtEnd()) {
            program.add(parseTopLevel());
            skipNewlines();
        }
        return program;
    }

    private ASTNode parseTopLevel() {
        Token cur = current();
        if (cur.type == Token.Type.FUNC)  return parseFunction();
        if (cur.type == Token.Type.START) return parseStart();
        if (cur.type == Token.Type.CLASS) return parseClass();
        return parseStatement();
    }

    private ASTNode.FuncDeclaration parseFunction() {
        int line = current().line;
        expect(Token.Type.FUNC);
        String returnType = parseTypeName();
        String name = expect(Token.Type.IDENTIFIER).value;
        expect(Token.Type.LPAREN);
        List<ASTNode.Parameter> params = parseParameterList();
        expect(Token.Type.RPAREN);
        List<ASTNode> body = parseBlock();
        return new ASTNode.FuncDeclaration(returnType, name, params, body, line);
    }

    private ASTNode.StartBlock parseStart() {
        int line = current().line;
        expect(Token.Type.START);
        List<ASTNode> body = parseBlock();
        return new ASTNode.StartBlock(body, line);
    }

    private ASTNode.ClassDeclaration parseClass() {
        int line = current().line;
        expect(Token.Type.CLASS);
        String name = expect(Token.Type.IDENTIFIER).value;
        expect(Token.Type.LBRACE);
        skipNewlines();
        List<ASTNode.VarDeclaration> fields = new ArrayList<>();
        List<ASTNode.FuncDeclaration> methods = new ArrayList<>();
        while (!check(Token.Type.RBRACE) && !isAtEnd()) {
            if (check(Token.Type.FUNC)) {
                methods.add(parseFunction());
            } else {
                fields.add(parseVarDeclaration());
            }
            skipNewlines();
        }
        expect(Token.Type.RBRACE);
        return new ASTNode.ClassDeclaration(name, fields, methods, line);
    }

    private List<ASTNode> parseBlock() {
        expect(Token.Type.LBRACE);
        skipNewlines();
        List<ASTNode> stmts = new ArrayList<>();
        while (!check(Token.Type.RBRACE) && !isAtEnd()) {
            stmts.add(parseStatement());
            skipNewlines();
        }
        expect(Token.Type.RBRACE);
        return stmts;
    }

    private ASTNode parseStatement() {
        skipNewlines();
        Token cur = current();

        if (cur.type == Token.Type.SHOW) return parseShow();
        if (cur.type == Token.Type.IF) return parseIf();
        if (cur.type == Token.Type.LOOP) return parseLoop();
        if (cur.type == Token.Type.WHILE) return parseWhile();
        if (cur.type == Token.Type.RETURN) return parseReturn();
        if (isTypeName(cur) && checkNext(Token.Type.IDENTIFIER)) return parseVarDeclaration();

        ASTNode expr = parseExpression();
        if (check(Token.Type.ASSIGN)) {
            advance();
            ASTNode value = parseExpression();
            expectNewlineOrEnd();
            return new ASTNode.Assignment(expr, value, cur.line);
        }
        expectNewlineOrEnd();
        return expr;
    }

    private ASTNode.VarDeclaration parseVarDeclaration() {
        int line = current().line;
        String typeName = parseTypeName();
        String name = expect(Token.Type.IDENTIFIER).value;
        ASTNode init = null;
        if (check(Token.Type.ASSIGN)) {
            advance();
            init = parseExpression();
        }
        expectNewlineOrEnd();
        return new ASTNode.VarDeclaration(typeName, name, init, line);
    }

    private ASTNode.ShowStatement parseShow() {
        int line = current().line;
        expect(Token.Type.SHOW);
        expect(Token.Type.LPAREN);
        ASTNode expr = parseExpression();
        expect(Token.Type.RPAREN);
        expectNewlineOrEnd();
        return new ASTNode.ShowStatement(expr, line);
    }

    private ASTNode.IfStatement parseIf() {
        int line = current().line;
        expect(Token.Type.IF);
        ASTNode condition = parseExpression();
        List<ASTNode> thenBody = parseBlock();
        skipNewlines();
        List<ASTNode> elseBody = null;
        if (check(Token.Type.ELSE)) {
            advance(); skipNewlines();
            if (check(Token.Type.IF)) {
                elseBody = new ArrayList<>();
                elseBody.add(parseIf());
            } else { elseBody = parseBlock(); }
        }
        return new ASTNode.IfStatement(condition, thenBody, elseBody, line);
    }

    private ASTNode.LoopStatement parseLoop() {
        int line = current().line;
        expect(Token.Type.LOOP);
        String varName = expect(Token.Type.IDENTIFIER).value;
        expect(Token.Type.FROM);
        ASTNode from = parseExpression();
        expect(Token.Type.TO);
        ASTNode to = parseExpression();
        List<ASTNode> body = parseBlock();
        return new ASTNode.LoopStatement(varName, from, to, body, line);
    }

    private ASTNode.WhileStatement parseWhile() {
        int line = current().line;
        expect(Token.Type.WHILE);
        ASTNode condition = parseExpression();
        List<ASTNode> body = parseBlock();
        return new ASTNode.WhileStatement(condition, body, line);
    }

    private ASTNode.ReturnStatement parseReturn() {
        int line = current().line;
        expect(Token.Type.RETURN);
        ASTNode expr = null;
        if (!check(Token.Type.NEWLINE) && !check(Token.Type.RBRACE) && !check(Token.Type.EOF)) {
            expr = parseExpression();
        }
        expectNewlineOrEnd();
        return new ASTNode.ReturnStatement(expr, line);
    }

    private ASTNode parseExpression() { return parseOr(); }
    private ASTNode parseOr() {
        ASTNode left = parseAnd();
        while (check(Token.Type.OR)) {
            int line = current().line; advance();
            left = new ASTNode.BinaryExpr(left, "or", parseAnd(), line);
        }
        return left;
    }
    private ASTNode parseAnd() {
        ASTNode left = parseEquality();
        while (check(Token.Type.AND)) {
            int line = current().line; advance();
            left = new ASTNode.BinaryExpr(left, "and", parseEquality(), line);
        }
        return left;
    }
    private ASTNode parseEquality() {
        ASTNode left = parseComparison();
        while (check(Token.Type.EQ) || check(Token.Type.NEQ)) {
            int line = current().line; String op = advance().value;
            left = new ASTNode.BinaryExpr(left, op, parseComparison(), line);
        }
        return left;
    }
    private ASTNode parseComparison() {
        ASTNode left = parseAddSub();
        while (check(Token.Type.LT) || check(Token.Type.GT) || check(Token.Type.LTE) || check(Token.Type.GTE)) {
            int line = current().line; String op = advance().value;
            left = new ASTNode.BinaryExpr(left, op, parseAddSub(), line);
        }
        return left;
    }
    private ASTNode parseAddSub() {
        ASTNode left = parseMulDiv();
        while (check(Token.Type.PLUS) || check(Token.Type.MINUS)) {
            int line = current().line; String op = advance().value;
            left = new ASTNode.BinaryExpr(left, op, parseMulDiv(), line);
        }
        return left;
    }
    private ASTNode parseMulDiv() {
        ASTNode left = parseUnary();
        while (check(Token.Type.STAR) || check(Token.Type.SLASH) || check(Token.Type.MOD)) {
            int line = current().line; String op = advance().value;
            left = new ASTNode.BinaryExpr(left, op, parseUnary(), line);
        }
        return left;
    }
    private ASTNode parseUnary() {
        if (check(Token.Type.NOT) || check(Token.Type.MINUS)) {
            int line = current().line; String op = advance().type == Token.Type.NOT ? "not" : "-";
            return new ASTNode.UnaryExpr(op, parseUnary(), line);
        }
        return parsePostfix();
    }
    private ASTNode parsePostfix() {
        ASTNode expr = parsePrimary();
        while (check(Token.Type.LBRACKET) || check(Token.Type.DOT)) {
            int line = current().line;
            if (check(Token.Type.LBRACKET)) {
                advance();
                ASTNode index = parseExpression();
                expect(Token.Type.RBRACKET);
                expr = new ASTNode.ArrayAccess(expr, index, line);
            } else {
                advance();
                String propertyName = expect(Token.Type.IDENTIFIER).value;
                if (check(Token.Type.LPAREN)) {
                    advance();
                    List<ASTNode> args = parseArgList();
                    expect(Token.Type.RPAREN);
                    expr = new ASTNode.MethodCall(expr, propertyName, args, line);
                } else {
                    expr = new ASTNode.PropertyAccess(expr, propertyName, line);
                }
            }
        }
        return expr;
    }

    private ASTNode parsePrimary() {
        Token cur = current();
        if (cur.type == Token.Type.NUMBER) {
            advance(); return new ASTNode.NumberLiteral(Double.parseDouble(cur.value), !cur.value.contains("."), cur.line);
        }
        if (cur.type == Token.Type.STRING) { advance(); return new ASTNode.StringLiteral(cur.value, cur.line); }
        if (cur.type == Token.Type.BOOLEAN) { advance(); return new ASTNode.BooleanLiteral(cur.value.equals("true"), cur.line); }
        if (cur.type == Token.Type.NEW) {
            advance();
            String className = expect(Token.Type.IDENTIFIER).value;
            return new ASTNode.NewExpression(className, cur.line);
        }
        if (cur.type == Token.Type.LBRACKET) {
            advance(); int line = cur.line; List<ASTNode> elements = new ArrayList<>();
            if (!check(Token.Type.RBRACKET)) {
                elements.add(parseExpression());
                while (check(Token.Type.COMMA)) { advance(); elements.add(parseExpression()); }
            }
            expect(Token.Type.RBRACKET); return new ASTNode.ArrayLiteral(elements, line);
        }
        if (cur.type == Token.Type.LPAREN) { advance(); ASTNode expr = parseExpression(); expect(Token.Type.RPAREN); return expr; }
        if (cur.type == Token.Type.IDENTIFIER) {
            advance(); String name = cur.value;
            if (check(Token.Type.LPAREN)) {
                advance(); List<ASTNode> args = parseArgList(); expect(Token.Type.RPAREN);
                return new ASTNode.FunctionCall(name, args, cur.line);
            }
            return new ASTNode.Variable(name, cur.line);
        }
        throw error("Unexpected token: " + cur);
    }

    private List<ASTNode> parseArgList() {
        List<ASTNode> args = new ArrayList<>();
        if (!check(Token.Type.RPAREN)) {
            args.add(parseExpression());
            while (check(Token.Type.COMMA)) { advance(); args.add(parseExpression()); }
        }
        return args;
    }

    private List<ASTNode.Parameter> parseParameterList() {
        List<ASTNode.Parameter> params = new ArrayList<>();
        if (!check(Token.Type.RPAREN)) {
            params.add(new ASTNode.Parameter(parseTypeName(), expect(Token.Type.IDENTIFIER).value));
            while (check(Token.Type.COMMA)) { advance(); params.add(new ASTNode.Parameter(parseTypeName(), expect(Token.Type.IDENTIFIER).value)); }
        }
        return params;
    }

    private String parseTypeName() {
        Token cur = current();
        if (isTypeName(cur)) { advance(); return cur.value; }
        throw error("Expected type name, got " + cur);
    }

    private boolean isTypeName(Token t) {
        return t.type == Token.Type.TYPE_INT || t.type == Token.Type.TYPE_FLOAT ||
               t.type == Token.Type.TYPE_STR || t.type == Token.Type.TYPE_BOOL || 
               t.type == Token.Type.TYPE_VOID || t.type == Token.Type.IDENTIFIER;
    }

    private void skipNewlines() { while (!isAtEnd() && current().type == Token.Type.NEWLINE) pos++; }
    private void expectNewlineOrEnd() {
        if (!isAtEnd() && current().type != Token.Type.NEWLINE && current().type != Token.Type.RBRACE && current().type != Token.Type.EOF)
            throw error("Expected end of statement, got " + current());
        skipNewlines();
    }
    private Token expect(Token.Type type) {
        if (isAtEnd()) throw error("Unexpected end of file, expected " + type);
        Token cur = current(); if (cur.type != type) throw error("Expected " + type + " but got " + cur);
        return advance();
    }
    private boolean check(Token.Type type) { return !isAtEnd() && current().type == type; }
    private Token current() { return tokens.get(pos); }
    private Token advance() { return tokens.get(pos++); }
    private boolean checkNext(Token.Type type) {
        if (pos + 1 >= tokens.size()) return false;
        return tokens.get(pos + 1).type == type;
    }
    private boolean isAtEnd() { return pos >= tokens.size() || tokens.get(pos).type == Token.Type.EOF; }
    private RuntimeException error(String msg) { return new RuntimeException("Parse error at line " + (pos < tokens.size() ? tokens.get(pos).line : -1) + ": " + msg); }
}
