import java.util.*;
import javax.swing.JOptionPane;

public class ExecutionCore {
    private java.util.List<AssemblyLine> code = new ArrayList<>();
    private Map<String,Integer> labels = new LinkedHashMap<>();
    private final RegisterBank regs; private final MemoryUnit mem;
    private int ip=0; private boolean halted=false;
    private final Stack<StateBackup> undo = new Stack<>();
    public int executed=0, rCount=0, iCount=0, jCount=0, memoryCount=0, branchCount=0, branchTaken=0, syscallCount=0, floatCount=0;
    public ExecutionCore(RegisterBank r, MemoryUnit m){ regs=r; mem=m; }
    public void load(java.util.List<AssemblyLine> lines, Map<String,Integer> labs){ code=new ArrayList<>(lines); labels=new LinkedHashMap<>(labs); ip=0; halted=false; undo.clear(); resetStats(); regs.pc(0); }
    public void resetStats(){ executed=rCount=iCount=jCount=memoryCount=branchCount=branchTaken=syscallCount=floatCount=0; }
    public boolean hasNext(){ return !halted && ip>=0 && ip<code.size(); }
    public void undo(){ if(undo.empty()) return; StateBackup s=undo.pop(); regs.restore(s.regs,s.fregs,s.pc,s.hi,s.lo); mem.restore(s.memory); ip=s.ip; halted=false; }
    public StepReport step(){
        StepReport out=new StepReport();
        if(!hasNext()){ out.halted=true; out.message="Program finished."; return out; }
        undo.push(new StateBackup(regs,mem,ip));
        AssemblyLine l=code.get(ip); out.line=l; out.oldPc=regs.pc();
        try{
            String op=l.op; java.util.List<String>a=l.args; int next=ip+1;
            switch(op){
                case "add": arith(out,"ADD",a.get(0),a.get(1),a.get(2), regs.read(a.get(1))+regs.read(a.get(2))); break;
                case "sub": arith(out,"SUB",a.get(0),a.get(1),a.get(2), regs.read(a.get(1))-regs.read(a.get(2))); break;
                case "and": arith(out,"AND",a.get(0),a.get(1),a.get(2), regs.read(a.get(1))&regs.read(a.get(2))); break;
                case "or": arith(out,"OR",a.get(0),a.get(1),a.get(2), regs.read(a.get(1))|regs.read(a.get(2))); break;
                case "xor": arith(out,"XOR",a.get(0),a.get(1),a.get(2), regs.read(a.get(1))^regs.read(a.get(2))); break;
                case "nor": arith(out,"NOR",a.get(0),a.get(1),a.get(2), ~(regs.read(a.get(1))|regs.read(a.get(2)))); break;
                case "slt": arith(out,"SLT",a.get(0),a.get(1),a.get(2), regs.read(a.get(1))<regs.read(a.get(2))?1:0); break;
                case "sll": regs.write(a.get(0), regs.read(a.get(1)) << Integer.decode(a.get(2))); fill(out,"SLL",a.get(1),a.get(2),String.valueOf(regs.read(a.get(0))),a.get(0)); break;
                case "srl": regs.write(a.get(0), regs.read(a.get(1)) >>> Integer.decode(a.get(2))); fill(out,"SRL",a.get(1),a.get(2),String.valueOf(regs.read(a.get(0))),a.get(0)); break;
                case "addi": imm(out,"ADDI",a.get(0),a.get(1),Integer.decode(a.get(2)), regs.read(a.get(1))+Integer.decode(a.get(2))); break;
                case "andi": imm(out,"ANDI",a.get(0),a.get(1),Integer.decode(a.get(2)), regs.read(a.get(1))&Integer.decode(a.get(2))); break;
                case "ori": imm(out,"ORI",a.get(0),a.get(1),Integer.decode(a.get(2)), regs.read(a.get(1))|Integer.decode(a.get(2))); break;
                case "xori": imm(out,"XORI",a.get(0),a.get(1),Integer.decode(a.get(2)), regs.read(a.get(1))^Integer.decode(a.get(2))); break;
                case "slti": imm(out,"SLTI",a.get(0),a.get(1),Integer.decode(a.get(2)), regs.read(a.get(1))<Integer.decode(a.get(2))?1:0); break;
                case "li": regs.write(a.get(0), Integer.decode(a.get(1))); fill(out,"LOAD IMMEDIATE","0",a.get(1),String.valueOf(regs.read(a.get(0))),a.get(0)); break;
                case "move": regs.write(a.get(0), regs.read(a.get(1))); fill(out,"MOVE",a.get(1),"$zero",String.valueOf(regs.read(a.get(0))),a.get(0)); break;
                case "clear": regs.write(a.get(0),0); fill(out,"CLEAR",a.get(0),"0","0",a.get(0)); break;
                case "nop": fill(out,"NOP","-","-","-",""); break;
                case "lw": { BinaryEncoder.Mem mm=BinaryEncoder.mem(a.get(1)); int addr=regs.read(mm.base)+mm.offset; int val=mem.loadWord(addr); regs.write(a.get(0),val); memoryCount++; fill(out,"LOAD WORD",mm.base,String.valueOf(mm.offset),String.valueOf(val),a.get(0)); } break;
                case "sw": { BinaryEncoder.Mem mm=BinaryEncoder.mem(a.get(1)); int addr=regs.read(mm.base)+mm.offset; int val=regs.read(a.get(0)); mem.storeWord(addr,val); memoryCount++; out.changedMemory=RegisterBank.hex(addr); fill(out,"STORE WORD",a.get(0),RegisterBank.hex(addr),String.valueOf(val),""); } break;
                case "beq": { boolean take=regs.read(a.get(0))==regs.read(a.get(1)); branchCount++; if(take){ branchTaken++; next=labels.get(a.get(2)); } fill(out,"BEQ COMPARE",a.get(0),a.get(1),String.valueOf(take),""); } break;
                case "bne": { boolean take=regs.read(a.get(0))!=regs.read(a.get(1)); branchCount++; if(take){ branchTaken++; next=labels.get(a.get(2)); } fill(out,"BNE COMPARE",a.get(0),a.get(1),String.valueOf(take),""); } break;
                case "j": next=labels.get(a.get(0)); jCount++; fill(out,"JUMP",a.get(0),"-","target instruction "+next,""); break;
                case "mult": { long res=(long)regs.read(a.get(0))*(long)regs.read(a.get(1)); regs.lo((int)res); regs.hi((int)(res>>>32)); fill(out,"MULT",a.get(0),a.get(1),String.valueOf(res),"LO/HI"); } break;
                case "div": { int b=regs.read(a.get(1)); if(b==0) throw new ArithmeticException("division by zero"); regs.lo(regs.read(a.get(0))/b); regs.hi(regs.read(a.get(0))%b); fill(out,"DIV",a.get(0),a.get(1),"LO=" + regs.lo() + ", HI="+regs.hi(),"LO/HI"); } break;
                case "mflo": regs.write(a.get(0), regs.lo()); fill(out,"MFLO","LO","-",String.valueOf(regs.lo()),a.get(0)); break;
                case "mfhi": regs.write(a.get(0), regs.hi()); fill(out,"MFHI","HI","-",String.valueOf(regs.hi()),a.get(0)); break;
                case "add.s": case "sub.s": case "mul.s": case "div.s": floatOp(out, op, a); floatCount++; break;
                case "syscall": syscall(out); syscallCount++; break;
                default: throw new IllegalArgumentException("Unsupported instruction: "+op);
            }
            if(l.format().startsWith("R") || l.op.equals("move") || l.op.equals("clear") || l.op.equals("nop")) rCount++;
            if(l.format().startsWith("I")) iCount++;
            ip=next; regs.pc(ip*4); out.newPc=regs.pc(); executed++;
            out.message = "Step " + executed + ": " + l.original + " executed.";
            out.explanation = explain(l, out);
        }catch(Exception ex){ out.ok=false; out.message="Runtime error at line "+l.sourceLine+": "+ex.getMessage(); halted=true; }
        return out;
    }
    private void arith(StepReport o,String name,String rd,String rs,String rt,int val){ regs.write(rd,val); fill(o,name,rs+"="+regs.read(rs),rt+"="+regs.read(rt),String.valueOf(val),rd); }
    private void imm(StepReport o,String name,String rt,String rs,int im,int val){ regs.write(rt,val); fill(o,name,rs+"="+regs.read(rs),String.valueOf(im),String.valueOf(val),rt); }
    private void fill(StepReport o,String op,String a,String b,String res,String dest){ o.aluOperation=op; o.aluA=a; o.aluB=b; o.aluResult=res; o.changedRegister=dest; }
    private void floatOp(StepReport o,String op,java.util.List<String>a){ float x=regs.readFloat(a.get(1)), y=regs.readFloat(a.get(2)), z=0; if(op.equals("add.s")) z=x+y; if(op.equals("sub.s")) z=x-y; if(op.equals("mul.s")) z=x*y; if(op.equals("div.s")) z=x/y; regs.writeFloat(a.get(0),z); fill(o,op.toUpperCase(),a.get(1)+"="+x,a.get(2)+"="+y,String.valueOf(z),a.get(0)); }
    private void syscall(StepReport o){ int v0=regs.read("$v0"); if(v0==1) o.consoleOutput=String.valueOf(regs.read("$a0")); else if(v0==5){ String s=JOptionPane.showInputDialog(null,"Enter integer input:","Console Input",JOptionPane.QUESTION_MESSAGE); regs.write("$v0", Integer.parseInt(s==null||s.isEmpty()?"0":s)); o.consoleOutput="[input] "+regs.read("$v0"); } else if(v0==10){ halted=true; o.halted=true; o.consoleOutput="[program exited]"; } else if(v0==4){ o.consoleOutput="[string output requires label address in memory]"; } fill(o,"SYSCALL","$v0="+v0,"-",o.consoleOutput, v0==5?"$v0":""); }
    private String explain(AssemblyLine l, StepReport o){ return "This instruction performs " + o.aluOperation + " and updates " + (o.changedRegister.isEmpty()?"control/memory state":o.changedRegister) + "."; }
}
