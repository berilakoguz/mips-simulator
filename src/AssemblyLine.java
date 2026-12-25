import java.util.*;

public class AssemblyLine {
    public int sourceLine;
    public int index;
    public int address;
    public String label = "";
    public String op;
    public java.util.List<String> args;
    public String original;
    public AssemblyLine(int sourceLine, int index, int address, String op, java.util.List<String> args, String original){
        this.sourceLine=sourceLine; this.index=index; this.address=address; this.op=op.toLowerCase(); this.args=args; this.original=original;
    }
    public String format(){
        if(Arrays.asList("add","sub","and","or","xor","nor","slt","sll","srl","mult","div","mflo","mfhi").contains(op)) return "R-Type";
        if(Arrays.asList("addi","andi","ori","xori","slti","lw","sw","beq","bne","li","move","clear","nop").contains(op)) return "I/Pseudo";
        if("j".equals(op)) return "J-Type";
        if(op.endsWith(".s")) return "Float";
        if("syscall".equals(op)) return "Syscall";
        return "Other";
    }
}
