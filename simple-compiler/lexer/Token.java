// Token.java — ทำหน้าที่เก็บข้อมูลของ Token

public class Token {
    public enum Type {
        // Literals
        NUMBER, STRING, BOOLEAN, IDENTIFIER,

        // Types
        TYPE_INT, TYPE_FLOAT, TYPE_STR, TYPE_BOOL, TYPE_VOID,

        // Keywords
        SHOW, IF, ELSE, LOOP, WHILE, FUNC, RETURN, START, FROM, TO, CLASS, NEW,

        // Operators
        PLUS, MINUS, STAR, SLASH, MOD,
        ASSIGN,
        EQ, NEQ, LT, GT, LTE, GTE,
        AND, OR, NOT,
        DOT,

        // Delimiters
        LPAREN, RPAREN,
        LBRACE, RBRACE,
        LBRACKET, RBRACKET,
        COMMA,

        // Special
        NEWLINE, EOF
    }

    public Type type;
    public String value;
    public int line;

    // ทุกๆ token จะเก็บ 3 อย่างนี้
    public Token(Type type, String value, int line) {
        this.type = type; // ประเภทของ
        this.value = value; // ค่าของ token
        this.line = line; // บรรทัดที่อยู่ (เอาไว้แสดง error)
    }

    public String toString() {
        return "Token(" + type + ", " + value + ", line=" + line + ")";
    }
}
