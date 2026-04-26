// Interpreter - รัน logic จริง
// type checking ที่นี่เพราะ เขียนง่ายและเร็วเหมือน python (Dynamic type checking)

import java.util.*;

public class Interpreter {

    private static class Environment {
        Map<String, Object> variables = new HashMap<>();
        Map<String, String> types = new HashMap<>();
        Environment parent;

        Environment(Environment parent) { this.parent = parent; }
        void define(String name, String type, Object value) { variables.put(name, value); types.put(name, type); }
        Object get(String name) {
            if (variables.containsKey(name)) return variables.get(name);
            if (parent != null) return parent.get(name);
            throw new RuntimeException("Undefined variable: " + name);
        }
        String getType(String name) {
            if (types.containsKey(name)) return types.get(name);
            if (parent != null) return parent.getType(name);
            throw new RuntimeException("Undefined variable: " + name);
        }
        void set(String name, Object value) {
            if (variables.containsKey(name)) { variables.put(name, value); return; }
            if (parent != null) { parent.set(name, value); return; }
            throw new RuntimeException("Undefined variable: " + name);
        }
    }

    private static class AuFunction {
        String returnType; String name; List<ASTNode.Parameter> params; List<ASTNode> body; Environment closure;
        AuFunction(String returnType, String name, List<ASTNode.Parameter> params, List<ASTNode> body, Environment closure) {
            this.returnType = returnType; this.name = name; this.params = params; this.body = body; this.closure = closure;
        }
    }

    private static class AuClass {
        String name;
        List<ASTNode.VarDeclaration> fields;
        Map<String, AuFunction> methods = new HashMap<>();
        AuClass(String name, List<ASTNode.VarDeclaration> fields) {
            this.name = name; this.fields = fields;
        }
    }

    private static class AuInstance {
        AuClass auClass;
        Environment fields;
        AuInstance(AuClass auClass) {
            this.auClass = auClass;
            this.fields = new Environment(null);
        }
        @Override
        public String toString() { return "<instance of " + auClass.name + ">"; }
    }

    private static class ReturnSignal extends RuntimeException {
        Object value; ReturnSignal(Object value) { this.value = value; }
    }

    private Environment globalEnv = new Environment(null);
    private Map<String, AuFunction> functions = new HashMap<>();
    private Map<String, AuClass> classes = new HashMap<>();

    public void run(List<ASTNode> program) {
        for (ASTNode node : program) {
            if (node instanceof ASTNode.ClassDeclaration) {
                ASTNode.ClassDeclaration cd = (ASTNode.ClassDeclaration) node;
                AuClass cls = new AuClass(cd.name, cd.fields);
                classes.put(cd.name, cls);
                for (ASTNode.FuncDeclaration md : cd.methods) {
                    cls.methods.put(md.name, new AuFunction(md.returnType, md.name, md.params, md.body, globalEnv));
                }
            } else if (node instanceof ASTNode.FuncDeclaration) {
                ASTNode.FuncDeclaration fd = (ASTNode.FuncDeclaration) node;
                functions.put(fd.name, new AuFunction(fd.returnType, fd.name, fd.params, fd.body, globalEnv));
            }
        }
        for (ASTNode node : program) {
            if (node instanceof ASTNode.StartBlock) {
                executeBlock(((ASTNode.StartBlock) node).body, new Environment(globalEnv));
                return;
            }
        }
        for (ASTNode node : program) {
            if (!(node instanceof ASTNode.FuncDeclaration || node instanceof ASTNode.ClassDeclaration)) 
                executeStatement(node, globalEnv);
        }
    }

    private void executeBlock(List<ASTNode> statements, Environment env) {
        for (ASTNode stmt : statements) executeStatement(stmt, env);
    }

    private void executeStatement(ASTNode node, Environment env) {
        if (node instanceof ASTNode.VarDeclaration) {
            ASTNode.VarDeclaration vd = (ASTNode.VarDeclaration) node;
            Object val = vd.initializer != null ? evaluate(vd.initializer, env) : defaultValue(vd.typeName);
            env.define(vd.name, vd.typeName, coerceType(vd.typeName, val, vd.line));
        }
        else if (node instanceof ASTNode.Assignment) {
            ASTNode.Assignment asgn = (ASTNode.Assignment) node;
            Object val = evaluate(asgn.value, env);
            if (asgn.target instanceof ASTNode.Variable) {
                String name = ((ASTNode.Variable) asgn.target).name;
                env.set(name, coerceType(env.getType(name), val, asgn.line));
            } else if (asgn.target instanceof ASTNode.ArrayAccess) {
                ASTNode.ArrayAccess aa = (ASTNode.ArrayAccess) asgn.target;
                List<Object> list = (List<Object>) evaluate(aa.array, env);
                list.set(toInt(evaluate(aa.index, env), aa.line), val);
            } else if (asgn.target instanceof ASTNode.PropertyAccess) {
                ASTNode.PropertyAccess pa = (ASTNode.PropertyAccess) asgn.target;
                Object obj = evaluate(pa.expression, env);
                if (obj instanceof AuInstance) {
                    AuInstance inst = (AuInstance) obj;
                    inst.fields.set(pa.propertyName, val);
                } else {
                    throw new RuntimeException("Runtime error at line " + asgn.line + ": Cannot set property of " + typeName(obj));
                }
            }
        }
        else if (node instanceof ASTNode.ShowStatement) {
            System.out.println(formatOutput(evaluate(((ASTNode.ShowStatement) node).expression, env)));
        }
        else if (node instanceof ASTNode.IfStatement) {
            ASTNode.IfStatement ifStmt = (ASTNode.IfStatement) node;
            if (isTruthy(evaluate(ifStmt.condition, env))) {
                executeBlock(ifStmt.thenBody, new Environment(env));
            } else if (ifStmt.elseBody != null) {
                executeBlock(ifStmt.elseBody, new Environment(env));
            }
        }
        else if (node instanceof ASTNode.LoopStatement) {
            ASTNode.LoopStatement loop = (ASTNode.LoopStatement) node;
            int from = toInt(evaluate(loop.from, env), loop.line);
            int to = toInt(evaluate(loop.to, env), loop.line);
            for (int i = from; i < to; i++) {
                Environment loopEnv = new Environment(env);
                loopEnv.define(loop.varName, "int", i);
                try { executeBlock(loop.body, loopEnv); } catch (ReturnSignal r) { throw r; }
            }
        }
        else if (node instanceof ASTNode.WhileStatement) {
            ASTNode.WhileStatement ws = (ASTNode.WhileStatement) node;
            while (isTruthy(evaluate(ws.condition, env))) {
                try { executeBlock(ws.body, new Environment(env)); } catch (ReturnSignal r) { throw r; }
            }
        }
        else if (node instanceof ASTNode.ReturnStatement) {
            ASTNode.ReturnStatement ret = (ASTNode.ReturnStatement) node;
            throw new ReturnSignal(ret.expression != null ? evaluate(ret.expression, env) : null);
        }
        else if (node instanceof ASTNode.FunctionCall) { evaluate(node, env); }
    }

    private Object evaluate(ASTNode node, Environment env) {
        if (node instanceof ASTNode.NumberLiteral) {
            ASTNode.NumberLiteral nl = (ASTNode.NumberLiteral) node; return nl.isInt ? (int) nl.value : nl.value;
        }
        if (node instanceof ASTNode.StringLiteral) return ((ASTNode.StringLiteral) node).value;
        if (node instanceof ASTNode.BooleanLiteral) return ((ASTNode.BooleanLiteral) node).value;
        if (node instanceof ASTNode.Variable) return env.get(((ASTNode.Variable) node).name);
        if (node instanceof ASTNode.ArrayLiteral) {
            List<Object> list = new ArrayList<>();
            for (ASTNode e : ((ASTNode.ArrayLiteral) node).elements) list.add(evaluate(e, env));
            return list;
        }
        if (node instanceof ASTNode.ArrayAccess) {
            ASTNode.ArrayAccess aa = (ASTNode.ArrayAccess) node;
            List<Object> list = (List<Object>) evaluate(aa.array, env);
            return list.get(toInt(evaluate(aa.index, env), aa.line));
        }
        if (node instanceof ASTNode.PropertyAccess) {
            ASTNode.PropertyAccess pa = (ASTNode.PropertyAccess) node;
            Object obj = evaluate(pa.expression, env);
            if (obj instanceof List && pa.propertyName.equals("length")) {
                return ((List<?>) obj).size();
            }
            if (obj instanceof String && pa.propertyName.equals("length")) {
                return ((String) obj).length();
            }
            if (obj instanceof AuInstance) {
                return ((AuInstance) obj).fields.get(pa.propertyName);
            }
            throw new RuntimeException("Runtime error at line " + pa.line + ": Object " + typeName(obj) + " has no property '" + pa.propertyName + "'");
        }
        if (node instanceof ASTNode.NewExpression) {
            ASTNode.NewExpression ne = (ASTNode.NewExpression) node;
            AuClass cls = classes.get(ne.className);
            if (cls == null) throw new RuntimeException("Undefined class: " + ne.className);
            AuInstance inst = new AuInstance(cls);
            for (ASTNode.VarDeclaration field : cls.fields) {
                Object val = field.initializer != null ? evaluate(field.initializer, env) : defaultValue(field.typeName);
                inst.fields.define(field.name, field.typeName, val);
            }
            return inst;
        }
        if (node instanceof ASTNode.MethodCall) {
            ASTNode.MethodCall mc = (ASTNode.MethodCall) node;
            Object obj = evaluate(mc.object, env);
            if (!(obj instanceof AuInstance)) throw new RuntimeException("Runtime error at line " + mc.line + ": Cannot call method on " + typeName(obj));
            AuInstance inst = (AuInstance) obj;
            AuFunction method = inst.auClass.methods.get(mc.methodName);
            if (method == null) throw new RuntimeException("Undefined method: " + mc.methodName + " in class " + inst.auClass.name);
            
            // ให้ fields ของ instance เป็น parent เพื่อให้เข้าถึง field ได้โดยตรง (ถ้าต้องการ)
            // และให้ parent ของ fields เป็น global เพื่อให้เรียก function อื่นได้
            inst.fields.parent = method.closure; 
            Environment mEnv = new Environment(inst.fields);
            
            mEnv.define("this", inst.auClass.name, inst);
            for (int i=0; i<method.params.size(); i++) {
                mEnv.define(method.params.get(i).name, method.params.get(i).typeName, evaluate(mc.args.get(i), env));
            }
            try { executeBlock(method.body, mEnv); } catch (ReturnSignal r) { return r.value; }
            return null;
        }
        if (node instanceof ASTNode.BinaryExpr) {
            ASTNode.BinaryExpr be = (ASTNode.BinaryExpr) node;
            Object left = evaluate(be.left, env); Object right = evaluate(be.right, env);
            String op = be.op;
            if (op.equals("+") && (left instanceof String || right instanceof String)) return formatOutput(left) + formatOutput(right);
            if (left instanceof Number && right instanceof Number) {
                double l = ((Number) left).doubleValue(); double r = ((Number) right).doubleValue();
                boolean bi = left instanceof Integer && right instanceof Integer;
                switch (op) {
                    case "+": return bi ? (int)(l+r) : l+r;
                    case "-": return bi ? (int)(l-r) : l-r;
                    case "*": return bi ? (int)(l*r) : l*r;
                    case "/": return bi ? (int)(l/r) : l/r;
                    case "%": return bi ? (int)(l%r) : l%r;
                    case "<": return l < r; case ">": return l > r;
                    case "<=": return l <= r; case ">=": return l >= r;
                    case "==": return l == r; case "!=": return l != r;
                }
            }
            if (op.equals("and")) return isTruthy(left) && isTruthy(right);
            if (op.equals("or")) return isTruthy(left) || isTruthy(right);
            if (op.equals("==")) return Objects.equals(left, right);
            if (op.equals("!=")) return !Objects.equals(left, right);
            throw new RuntimeException("Error: op " + op + " for types " + typeName(left) + ", " + typeName(right));
        }
        if (node instanceof ASTNode.UnaryExpr) {
            ASTNode.UnaryExpr ue = (ASTNode.UnaryExpr) node; Object val = evaluate(ue.operand, env);
            if (ue.op.equals("not")) return !isTruthy(val);
            if (ue.op.equals("-")) return val instanceof Integer ? -(int)val : -(double)val;
        }
        if (node instanceof ASTNode.FunctionCall) {
            ASTNode.FunctionCall fc = (ASTNode.FunctionCall) node;
            AuFunction func = functions.get(fc.name);
            if (func == null) throw new RuntimeException("Undefined function: " + fc.name);
            Environment fEnv = new Environment(func.closure);
            for (int i=0; i<func.params.size(); i++) fEnv.define(func.params.get(i).name, func.params.get(i).typeName, evaluate(fc.args.get(i), env));
            try { executeBlock(func.body, fEnv); } catch (ReturnSignal r) { return r.value; }
            return null;
        }
        return null;
    }

    private boolean isTruthy(Object v) {
        if (v == null) return false; if (v instanceof Boolean) return (boolean) v;
        if (v instanceof Integer) return (int)v != 0; return true;
    }
    private int toInt(Object v, int line) {
        if (v instanceof Integer) return (int) v; if (v instanceof Double) return (int)(double) v;
        throw new RuntimeException("Expected int at line " + line);
    }
    private Object defaultValue(String t) {
        if (t.equals("int")) return 0; if (t.equals("float")) return 0.0;
        if (t.equals("str")) return ""; if (t.equals("bool")) return false;
        if (t.endsWith("[]")) return new ArrayList<>(); return null;
    }
    private Object coerceType(String t, Object v, int l) {
        if (v == null) return defaultValue(t);

        if (t.equals("int")) {
            if (v instanceof Integer) return v;
            if (v instanceof Double) return (int)(double)v;
            throw new RuntimeException("Runtime error at line " + l + ": Cannot assign " + typeName(v) + " to int");
        }
        if (t.equals("float")) {
            if (v instanceof Double) return v;
            if (v instanceof Integer) return (double)(int)v;
            throw new RuntimeException("Runtime error at line " + l + ": Cannot assign " + typeName(v) + " to float");
        }
        if (t.equals("str")) {
            if (v instanceof String) return v;
            throw new RuntimeException("Runtime error at line " + l + ": Cannot assign " + typeName(v) + " to str");
        }
        if (t.equals("bool")) {
            if (v instanceof Boolean) return v;
            throw new RuntimeException("Runtime error at line " + l + ": Cannot assign " + typeName(v) + " to bool");
        }
        return v; // สำหรับ Array หรือพื้นฐานอื่นๆ
    }

    private String typeName(Object v) {
        if (v == null) return "null";
        if (v instanceof Integer) return "int";
        if (v instanceof Double) return "float";
        if (v instanceof String) return "str";
        if (v instanceof Boolean) return "bool";
        if (v instanceof List) return "array";
        return v.getClass().getSimpleName();
    }

    private String formatOutput(Object v) {
        if (v instanceof Double && (double)v == (int)(double)v) return String.valueOf((int)(double)v);
        return String.valueOf(v);
    }
}
