import java.util.*;

public class SyntaxChecker {
    private static final Set<String> OPS = new HashSet<>(Arrays.asList(
        "add","sub","and","or","xor","nor","slt","sll","srl","addi","andi","ori","xori","slti","lw","sw","beq","bne","j","li","move","clear","nop","mult","div","mflo","mfhi","add.s","sub.s","mul.s","div.s","syscall"));
    public java.util.List<String> check(java.util.List<AssemblyLine> lines, Map<String,Integer> labels, MemoryUnit mem){
        ArrayList<String> e=new ArrayList<>(); RegisterBank bank=new RegisterBank();
        for(AssemblyLine l: lines){
            if(!OPS.contains(l.op)){ e.add("Line "+l.sourceLine+": Unknown instruction '"+l.op+"'"); continue; }
            int n=l.args.size();
            try{
                switch(l.op){
                    case "add":case "sub":case "and":case "or":case "xor":case "nor":case "slt": req(l,3,e); reg(bank,l.args,0,e,l); reg(bank,l.args,1,e,l); reg(bank,l.args,2,e,l); break;
                    case "sll":case "srl": req(l,3,e); reg(bank,l.args,0,e,l); reg(bank,l.args,1,e,l); imm(l.args.get(2), e,l); break;
                    case "addi":case "andi":case "ori":case "xori":case "slti": req(l,3,e); reg(bank,l.args,0,e,l); reg(bank,l.args,1,e,l); imm(l.args.get(2), e,l); break;
                    case "lw":case "sw": req(l,2,e); reg(bank,l.args,0,e,l); memArg(l.args.get(1), e,l, bank); break;
                    case "beq":case "bne": req(l,3,e); reg(bank,l.args,0,e,l); reg(bank,l.args,1,e,l); if(!labels.containsKey(l.args.get(2))) e.add("Line "+l.sourceLine+": Undefined label '"+l.args.get(2)+"'"); break;
                    case "j": req(l,1,e); if(!labels.containsKey(l.args.get(0))) e.add("Line "+l.sourceLine+": Undefined label '"+l.args.get(0)+"'"); break;
                    case "li": req(l,2,e); reg(bank,l.args,0,e,l); imm(l.args.get(1), e,l); break;
                    case "move": req(l,2,e); reg(bank,l.args,0,e,l); reg(bank,l.args,1,e,l); break;
                    case "clear": req(l,1,e); reg(bank,l.args,0,e,l); break;
                    case "nop": req(l,0,e); break;
                    case "mult":case "div": req(l,2,e); reg(bank,l.args,0,e,l); reg(bank,l.args,1,e,l); break;
                    case "mflo":case "mfhi": req(l,1,e); reg(bank,l.args,0,e,l); break;
                    case "add.s":case "sub.s":case "mul.s":case "div.s": req(l,3,e); freg(bank,l.args,0,e,l); freg(bank,l.args,1,e,l); freg(bank,l.args,2,e,l); break;
                    case "syscall": req(l,0,e); break;
                }
            }catch(Exception ignored){}
        }
        return e;
    }
    private void req(AssemblyLine l,int r,List<String> e){ if(l.args.size()!=r) e.add("Line "+l.sourceLine+": '"+l.op+"' expects "+r+" operand(s), found "+l.args.size()); }
    private void reg(RegisterBank b,List<String> a,int i,List<String> e,AssemblyLine l){ if(a.size()>i && !b.isRegister(a.get(i))) e.add("Line "+l.sourceLine+": Invalid register '"+a.get(i)+"'"); }
    private void freg(RegisterBank b,List<String> a,int i,List<String> e,AssemblyLine l){ if(a.size()>i && !b.isFloatRegister(a.get(i))) e.add("Line "+l.sourceLine+": Invalid float register '"+a.get(i)+"'"); }
    private void imm(String s,List<String> e,AssemblyLine l){ try{ Integer.decode(s); }catch(Exception ex){ e.add("Line "+l.sourceLine+": Invalid immediate '"+s+"'"); } }
    private void memArg(String s,List<String> e,AssemblyLine l,RegisterBank b){
        if(!s.matches("-?\\d+\\(\\$[A-Za-z0-9]+\\)")){ e.add("Line "+l.sourceLine+": Invalid memory format '"+s+"' (use offset($reg))"); return; }
        String r=s.substring(s.indexOf('(')+1,s.indexOf(')')); if(!b.isRegister(r)) e.add("Line "+l.sourceLine+": Invalid base register '"+r+"'");
    }
}
