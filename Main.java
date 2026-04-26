import java.nio.file.*;
import java.util.*;

public class Main {
    public static void main(String[] args) throws Exception {
        // อ่านชื่อไฟล์จาก argument ถ้าไม่มีให้แสดงข้อความว่าให้ใส่ชื่อไฟล์
        if (args.length == 0) {
            System.out.println("ใส่ชื่อไฟล์ .au ที่ต้องการรัน");
            return;
        }
        String filename = args[0];
        
        System.out.println("=== AU Language Beta* ===");
        System.out.println("กำลังทำงานที่ไฟล์: " + filename);
        System.out.println("------------------------------");
        
        // อ่านไฟล์
        String code = Files.readString(Path.of(filename));
        
        // Step 1: Lexer — แปลงเป็น tokens
        Lexer lexer = new Lexer(code);
        List<Token> tokens = lexer.tokenize();
        
        // Step 2: Parser — แปลง tokens เป็น AST
        Parser parser = new Parser(tokens);
        List<ASTNode> program = parser.parseProgram();
        
        // Step 3: Interpreter — execute AST
        Interpreter interpreter = new Interpreter();
        interpreter.run(program);
        
        System.out.println("------------------------------");
        System.out.println("=== เสร็จ ===");
    }
}