// ASTNode.java — ส่วนที่กำหนดโครงสร้างการทำงานของภาษา

import java.util.*;

public abstract class ASTNode {
    public int line;

    public static class NumberLiteral extends ASTNode {
        public double value;
        public boolean isInt;
        public NumberLiteral(double value, boolean isInt, int line) {
            this.value = value; this.isInt = isInt; this.line = line;
        }
    }

    public static class StringLiteral extends ASTNode {
        public String value;
        public StringLiteral(String value, int line) {
            this.value = value; this.line = line;
        }
    }

    public static class BooleanLiteral extends ASTNode {
        public boolean value;
        public BooleanLiteral(boolean value, int line) {
            this.value = value; this.line = line;
        }
    }

    public static class Variable extends ASTNode {
        public String name;
        public Variable(String name, int line) {
            this.name = name; this.line = line;
        }
    }

    public static class BinaryExpr extends ASTNode {
        public ASTNode left;
        public String op;
        public ASTNode right;
        public BinaryExpr(ASTNode left, String op, ASTNode right, int line) {
            this.left = left; this.op = op; this.right = right; this.line = line;
        }
    }

    public static class UnaryExpr extends ASTNode {
        public String op;
        public ASTNode operand;
        public UnaryExpr(String op, ASTNode operand, int line) {
            this.op = op; this.operand = operand; this.line = line;
        }
    }

    public static class FunctionCall extends ASTNode {
        public String name;
        public List<ASTNode> args;
        public FunctionCall(String name, List<ASTNode> args, int line) {
            this.name = name; this.args = args; this.line = line;
        }
    }

    public static class ArrayLiteral extends ASTNode {
        public List<ASTNode> elements;
        public ArrayLiteral(List<ASTNode> elements, int line) {
            this.elements = elements; this.line = line;
        }
    }

    public static class ArrayAccess extends ASTNode {
        public ASTNode array;
        public ASTNode index;
        public ArrayAccess(ASTNode array, ASTNode index, int line) {
            this.array = array; this.index = index; this.line = line;
        }
    }

    public static class PropertyAccess extends ASTNode {
        public ASTNode expression;
        public String propertyName;
        public PropertyAccess(ASTNode expression, String propertyName, int line) {
            this.expression = expression; this.propertyName = propertyName; this.line = line;
        }
    }

    // Statements
    public static class VarDeclaration extends ASTNode {
        public String typeName;
        public String name;
        public ASTNode initializer;
        public VarDeclaration(String typeName, String name, ASTNode initializer, int line) {
            this.typeName = typeName; this.name = name; this.initializer = initializer; this.line = line;
        }
    }

    public static class Assignment extends ASTNode {
        public ASTNode target;
        public ASTNode value;
        public Assignment(ASTNode target, ASTNode value, int line) {
            this.target = target; this.value = value; this.line = line;
        }
    }

    public static class ShowStatement extends ASTNode {
        public ASTNode expression;
        public ShowStatement(ASTNode expression, int line) {
            this.expression = expression; this.line = line;
        }
    }

    public static class IfStatement extends ASTNode {
        public ASTNode condition;
        public List<ASTNode> thenBody;
        public List<ASTNode> elseBody;
        public IfStatement(ASTNode condition, List<ASTNode> thenBody, List<ASTNode> elseBody, int line) {
            this.condition = condition; this.thenBody = thenBody; this.elseBody = elseBody; this.line = line;
        }
    }

    public static class LoopStatement extends ASTNode {
        public String varName;
        public ASTNode from;
        public ASTNode to;
        public List<ASTNode> body;
        public LoopStatement(String varName, ASTNode from, ASTNode to, List<ASTNode> body, int line) {
            this.varName = varName; this.from = from; this.to = to; this.body = body; this.line = line;
        }
    }

    public static class WhileStatement extends ASTNode {
        public ASTNode condition;
        public List<ASTNode> body;
        public WhileStatement(ASTNode condition, List<ASTNode> body, int line) {
            this.condition = condition; this.body = body; this.line = line;
        }
    }

    public static class FuncDeclaration extends ASTNode {
        public String returnType;
        public String name;
        public List<Parameter> params;
        public List<ASTNode> body;
        public FuncDeclaration(String returnType, String name, List<Parameter> params, List<ASTNode> body, int line) {
            this.returnType = returnType; this.name = name; this.params = params; this.body = body; this.line = line;
        }
    }

    public static class Parameter {
        public String typeName;
        public String name;
        public Parameter(String typeName, String name) {
            this.typeName = typeName; this.name = name;
        }
    }

    public static class ReturnStatement extends ASTNode {
        public ASTNode expression;
        public ReturnStatement(ASTNode expression, int line) {
            this.expression = expression; this.line = line;
        }
    }

    public static class StartBlock extends ASTNode {
        public List<ASTNode> body;
        public StartBlock(List<ASTNode> body, int line) {
            this.body = body; this.line = line;
        }
    }

    public static class ClassDeclaration extends ASTNode {
        public String name;
        public List<VarDeclaration> fields;
        public List<FuncDeclaration> methods;
        public ClassDeclaration(String name, List<VarDeclaration> fields, List<FuncDeclaration> methods, int line) {
            this.name = name; this.fields = fields; this.methods = methods; this.line = line;
        }
    }

    public static class NewExpression extends ASTNode {
        public String className;
        public NewExpression(String className, int line) {
            this.className = className; this.line = line;
        }
    }

    public static class MethodCall extends ASTNode {
        public ASTNode object;
        public String methodName;
        public List<ASTNode> args;
        public MethodCall(ASTNode object, String methodName, List<ASTNode> args, int line) {
            this.object = object; this.methodName = methodName; this.args = args; this.line = line;
        }
    }
}
