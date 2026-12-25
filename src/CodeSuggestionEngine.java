import java.util.*;

public class CodeSuggestionEngine {
    private static final String[][] WORDS = {
        {"add", "add rd, rs, rt  -> rd = rs + rt"},
        {"addi", "addi rt, rs, imm  -> rt = rs + immediate"},
        {"sub", "sub rd, rs, rt  -> rd = rs - rt"},
        {"and", "and rd, rs, rt  -> bitwise AND"},
        {"andi", "andi rt, rs, imm  -> bitwise AND immediate"},
        {"or", "or rd, rs, rt  -> bitwise OR"},
        {"ori", "ori rt, rs, imm  -> bitwise OR immediate"},
        {"xor", "xor rd, rs, rt  -> bitwise XOR"},
        {"xori", "xori rt, rs, imm  -> bitwise XOR immediate"},
        {"nor", "nor rd, rs, rt  -> bitwise NOR"},
        {"slt", "slt rd, rs, rt  -> rd=1 if rs<rt"},
        {"slti", "slti rt, rs, imm  -> rt=1 if rs<imm"},
        {"sll", "sll rd, rt, shamt  -> shift left logical"},
        {"srl", "srl rd, rt, shamt  -> shift right logical"},
        {"lw", "lw rt, offset(base)  -> load word from memory"},
        {"sw", "sw rt, offset(base)  -> store word to memory"},
        {"beq", "beq rs, rt, label  -> branch if equal"},
        {"bne", "bne rs, rt, label  -> branch if not equal"},
        {"j", "j label  -> jump to label"},
        {"li", "li rt, imm  -> load immediate pseudo instruction"},
        {"move", "move rd, rs  -> copy register value"},
        {"clear", "clear rd  -> set register to zero"},
        {"nop", "nop  -> no operation"},
        {"mult", "mult rs, rt  -> result in LO"},
        {"div", "div rs, rt  -> quotient LO, remainder HI"},
        {"mflo", "mflo rd  -> move LO to register"},
        {"mfhi", "mfhi rd  -> move HI to register"},
        {"add.s", "add.s fd, fs, ft  -> float addition"},
        {"sub.s", "sub.s fd, fs, ft  -> float subtraction"},
        {"mul.s", "mul.s fd, fs, ft  -> float multiplication"},
        {"div.s", "div.s fd, fs, ft  -> float division"},
        {"syscall", "syscall  -> uses $v0 service code"},
        {".data", ".data  -> data/variable section"},
        {".text", ".text  -> instruction/code section"},
        {".word", "name: .word value  -> integer variable"},
        {".space", "name: .space bytes  -> reserve memory"}
    };

    public java.util.List<String> suggest(String prefix){
        ArrayList<String> out=new ArrayList<>();
        if(prefix==null) return out;
        prefix=prefix.trim().toLowerCase();
        if(prefix.isEmpty()){
            out.add("Start typing an instruction: add, addi, lw, sw, beq, li, move...");
            out.add("Start typing a register: $t, $s, $a, $v, $f...");
            return out;
        }
        if(prefix.startsWith("$t")){ for(int i=0;i<=9;i++) out.add("$t"+i+"  -> temporary register"); return out; }
        if(prefix.startsWith("$s")){ for(int i=0;i<=7;i++) out.add("$s"+i+"  -> saved register"); return out; }
        if(prefix.startsWith("$a")){ for(int i=0;i<=3;i++) out.add("$a"+i+"  -> argument register"); return out; }
        if(prefix.startsWith("$v")){ for(int i=0;i<=1;i++) out.add("$v"+i+"  -> value/syscall register"); return out; }
        if(prefix.startsWith("$f")){ for(int i=0;i<32;i++) out.add("$f"+i+"  -> floating point register"); return out; }
        if(prefix.startsWith("$z")){ out.add("$zero  -> constant zero register"); return out; }
        if(prefix.startsWith("$")){
            out.add("$zero  -> always 0"); out.add("$at  -> assembler temporary");
            out.add("$sp  -> stack pointer"); out.add("$ra  -> return address");
            return out;
        }
        for(String[] w: WORDS) if(w[0].startsWith(prefix) && !w[0].equals(prefix)) out.add(w[0]+"    |    "+w[1]);
        return out;
    }
}
