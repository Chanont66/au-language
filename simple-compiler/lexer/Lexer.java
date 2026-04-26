// Lexer — ทำงานแรกสุด ตัดข้อความเป็นชิ้นๆ

import java.util.*;

public class Lexer {
    private String source;
    private int pos;
    private int line;
    private List<Token> tokens;

    private static final Map<String, Token.Type> KEYWORDS = new HashMap<>();
    static {
        KEYWORDS.put("int",    Token.Type.TYPE_INT);
        KEYWORDS.put("float",  Token.Type.TYPE_FLOAT);
        KEYWORDS.put("str",    Token.Type.TYPE_STR);
        KEYWORDS.put("bool",   Token.Type.TYPE_BOOL);
        KEYWORDS.put("void",   Token.Type.TYPE_VOID);
        KEYWORDS.put("show",   Token.Type.SHOW);
        KEYWORDS.put("if",     Token.Type.IF);
        KEYWORDS.put("else",   Token.Type.ELSE);
        KEYWORDS.put("loop",   Token.Type.LOOP);
        KEYWORDS.put("while",  Token.Type.WHILE);
        KEYWORDS.put("func",   Token.Type.FUNC);
        KEYWORDS.put("return", Token.Type.RETURN);
        KEYWORDS.put("start",  Token.Type.START);
        KEYWORDS.put("from",   Token.Type.FROM);
        KEYWORDS.put("to",     Token.Type.TO);
        KEYWORDS.put("true",   Token.Type.BOOLEAN);
        KEYWORDS.put("false",  Token.Type.BOOLEAN);
        KEYWORDS.put("and",    Token.Type.AND);
        KEYWORDS.put("or",     Token.Type.OR);
        KEYWORDS.put("not",    Token.Type.NOT);
        KEYWORDS.put("class",  Token.Type.CLASS);
        KEYWORDS.put("new",    Token.Type.NEW);
    }

    public Lexer(String source) {
        this.source = source;
        this.pos = 0;
        this.line = 1;
        this.tokens = new ArrayList<>();
    }

    public List<Token> tokenize() {
        while (pos < source.length()) {
            char c = current();

            if (c == ' ' || c == '\t' || c == '\r') {
                pos++; continue;
            }

            if (c == '/' && peek() == '/') {
                while (pos < source.length() && current() != '\n') pos++;
                continue;
            }

            if (c == '\n') {
                if (tokens.isEmpty() || tokens.get(tokens.size()-1).type != Token.Type.NEWLINE) {
                    tokens.add(new Token(Token.Type.NEWLINE, "\\n", line));
                }
                line++; pos++; continue;
            }

            if (c == '"') { tokens.add(readString()); continue; }
            if (Character.isDigit(c)) { tokens.add(readNumber()); continue; }
            if (Character.isLetter(c) || c == '_') { tokens.add(readIdentifier()); continue; }

            switch (c) {
                case '+': tokens.add(new Token(Token.Type.PLUS, "+", line)); pos++; break;
                case '-': tokens.add(new Token(Token.Type.MINUS, "-", line)); pos++; break;
                case '*': tokens.add(new Token(Token.Type.STAR, "*", line)); pos++; break;
                case '/': tokens.add(new Token(Token.Type.SLASH, "/", line)); pos++; break;
                case '%': tokens.add(new Token(Token.Type.MOD, "%", line)); pos++; break;
                case '(': tokens.add(new Token(Token.Type.LPAREN, "(", line)); pos++; break;
                case ')': tokens.add(new Token(Token.Type.RPAREN, ")", line)); pos++; break;
                case '{': tokens.add(new Token(Token.Type.LBRACE, "{", line)); pos++; break;
                case '}': tokens.add(new Token(Token.Type.RBRACE, "}", line)); pos++; break;
                case '[': tokens.add(new Token(Token.Type.LBRACKET, "[", line)); pos++; break;
                case ']': tokens.add(new Token(Token.Type.RBRACKET, "]", line)); pos++; break;
                case ',': tokens.add(new Token(Token.Type.COMMA, ",", line)); pos++; break;
                case '.': tokens.add(new Token(Token.Type.DOT, ".", line)); pos++; break;

                case '=':
                    if (peek() == '=') { tokens.add(new Token(Token.Type.EQ, "==", line)); pos += 2; }
                    else { tokens.add(new Token(Token.Type.ASSIGN, "=", line)); pos++; }
                    break;
                case '!':
                    if (peek() == '=') { tokens.add(new Token(Token.Type.NEQ, "!=", line)); pos += 2; }
                    else { tokens.add(new Token(Token.Type.NOT, "!", line)); pos++; }
                    break;
                case '<':
                    if (peek() == '=') { tokens.add(new Token(Token.Type.LTE, "<=", line)); pos += 2; }
                    else { tokens.add(new Token(Token.Type.LT, "<", line)); pos++; }
                    break;
                case '>':
                    if (peek() == '=') { tokens.add(new Token(Token.Type.GTE, ">=", line)); pos += 2; }
                    else { tokens.add(new Token(Token.Type.GT, ">", line)); pos++; }
                    break;
                default:
                    throw new RuntimeException("Lexer error: character '" + c + "' at line " + line);
            }
        }
        tokens.add(new Token(Token.Type.EOF, "EOF", line));
        return tokens;
    }

    private char current() { return source.charAt(pos); }
    private char peek() { return pos + 1 < source.length() ? source.charAt(pos + 1) : '\0'; }

    private Token readString() {
        pos++; StringBuilder sb = new StringBuilder();
        while (pos < source.length() && current() != '"') {
            if (current() == '\\') {
                pos++;
                if (pos < source.length()) {
                    switch (current()) {
                        case 'n': sb.append('\n'); break;
                        case '"': sb.append('"'); break;
                        default: sb.append(current());
                    }
                }
            } else { sb.append(current()); }
            pos++;
        }
        pos++; return new Token(Token.Type.STRING, sb.toString(), line);
    }

    private Token readNumber() {
        StringBuilder sb = new StringBuilder();
        boolean hasDecimal = false;
        while (pos < source.length() && (Character.isDigit(current()) || current() == '.')) {
            if (current() == '.') { if (hasDecimal) break; hasDecimal = true; }
            sb.append(current()); pos++;
        }
        return new Token(Token.Type.NUMBER, sb.toString(), line);
    }

    private Token readIdentifier() {
        StringBuilder sb = new StringBuilder();
        while (pos < source.length() && (Character.isLetterOrDigit(current()) || current() == '_')) {
            sb.append(current()); pos++;
        }
        String word = sb.toString();
        if (KEYWORDS.containsKey(word)) {
            Token.Type type = KEYWORDS.get(word);
            if (pos < source.length() && current() == '[' && peek() == ']') {
                pos += 2;
                return new Token(type, word + "[]", line);
            }
            return new Token(type, word, line);
        }
        return new Token(Token.Type.IDENTIFIER, word, line);
    }
}
