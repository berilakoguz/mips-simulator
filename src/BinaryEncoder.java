import java.util.*;

public class BinaryEncoder {
    private static final Map<String,Integer> regNums = new HashMap<>();
    static { for(int i=0;i<RegisterBank.GENERAL_NAMES.length;i++) regNums.put(RegisterBank.GENERAL_NAMES[i], i); }
    private static final Map<String,Integer> funct = new HashMap<>();
    static { funct.put("add",0x20); funct.put("sub",0x22); funct.put("and",0x24); funct.put("or",0x25); funct.put("xor",0x26); funct.put("nor",0x27); funct.put("slt",0x2A); funct.put("sll",0x00); funct.put("srl",0x02); funct.put("mult",0x18); funct.put("div",0x1A); funct.put("mflo",0x12); funct.put("mfhi",0x10); }
    private static final Map<String,Integer> opcodes = new HashMap<>();
    static { opcodes.put("addi",0x08); opcodes.put("andi",0x0C); opcodes.put("ori",0x0D); opcodes.put("xori",0x0E); opcodes.put("slti",0x0A); opcodes.put("lw",0x23); opcodes.put("sw",0x2B); opcodes.put("beq",0x04); opcodes.put("bne",0x05); opcodes.put("j",0x02); }
    public String binary(AssemblyLine l, Map<String,Integer> labels){ return toBin(word(l, labels)); }
    public String hex(AssemblyLine l, Map<String,Integer> labels){ return String.format("0x%08X", word(l,labels)); }
    public int word(AssemblyLine l, Map<String,Integer> labels){
        String op = l.op;
        if(op.equals("nop")) return 0;
        if(op.equals("clear")){ op="add"; return rWord(op, reg(l.args.get(0)), 0, 0, reg(l.args.get(0)), 0); }
        if(op.equals("move")){ return rWord("add", reg(l.args.get(1)),0,reg(l.args.get(0)),0,0); }
        if(op.equals("li")){ return iWord("addi",0,reg(l.args.get(0)), imm(l.args.get(1))); }
        if(funct.containsKey(op)){
            if(op.equals("sll")||op.equals("srl")) return rWord(op,0,reg(l.args.get(1)),reg(l.args.get(0)),imm(l.args.get(2)) & 31,0);
            if(op.equals("mult")||op.equals("div")) return rWord(op,reg(l.args.get(0)),reg(l.args.get(1)),0,0,0);
            if(op.equals("mflo")||op.equals("mfhi")) return rWord(op,0,0,reg(l.args.get(0)),0,0);
            return rWord(op,reg(l.args.get(1)),reg(l.args.get(2)),reg(l.args.get(0)),0,0);
        }
        if(opcodes.containsKey(op)){
            if(op.equals("j")){ int target=labels.getOrDefault(l.args.get(0),0); return (opcodes.get(op)<<26) | (target & 0x03FFFFFF); }
            if(op.equals("beq")||op.equals("bne")){ int target=labels.getOrDefault(l.args.get(2),0); int off=target-(l.index+1); return iWord(op,reg(l.args.get(0)),reg(l.args.get(1)),off); }
            if(op.equals("lw")||op.equals("sw")){ Mem m=mem(l.args.get(1)); return iWord(op,reg(m.base),reg(l.args.get(0)),m.offset); }
            return iWord(op,reg(l.args.get(1)),reg(l.args.get(0)),imm(l.args.get(2)));
        }
        return 0;
    }
    public String formatFields(AssemblyLine l, Map<String,Integer> labels){
        int w=word(l,labels);
        if(l.format().startsWith("R") || l.op.equals("move") || l.op.equals("clear") || l.op.equals("nop"))
            return "opcode=" + bits(w,31,26)+"  rs="+bits(w,25,21)+"  rt="+bits(w,20,16)+"  rd="+bits(w,15,11)+"  shamt="+bits(w,10,6)+"  funct="+bits(w,5,0);
        if(l.op.equals("j")) return "opcode="+bits(w,31,26)+"  address="+bits(w,25,0);
        return "opcode="+bits(w,31,26)+"  rs="+bits(w,25,21)+"  rt="+bits(w,20,16)+"  immediate="+bits(w,15,0);
    }
    private String bits(int w,int hi,int lo){ int len=hi-lo+1; int val=(w>>>lo)&((1<<len)-1); return String.format("%"+len+"s", Integer.toBinaryString(val)).replace(' ','0'); }
    private int rWord(String op,int rs,int rt,int rd,int sh,int dummy){ return (rs<<21)|(rt<<16)|(rd<<11)|(sh<<6)|funct.get(op); }
    private int iWord(String op,int rs,int rt,int im){ return (opcodes.get(op)<<26)|(rs<<21)|(rt<<16)|(im & 0xFFFF); }
    private int reg(String r){ return regNums.getOrDefault(r,0); }
    private int imm(String s){ return Integer.decode(s); }
    private String toBin(int v){ return String.format("%32s", Integer.toBinaryString(v)).replace(' ','0'); }
    public static class Mem { int offset; String base; Mem(int o,String b){offset=o;base=b;} }
    public static Mem mem(String s){ int p=s.indexOf('('); int q=s.indexOf(')'); return new Mem(Integer.decode(s.substring(0,p)), s.substring(p+1,q)); }
}
