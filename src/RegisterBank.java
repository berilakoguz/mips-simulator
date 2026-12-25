import java.util.*;

public class RegisterBank {
    public static final String[] GENERAL_NAMES = {
        "$zero","$at","$v0","$v1","$a0","$a1","$a2","$a3",
        "$t0","$t1","$t2","$t3","$t4","$t5","$t6","$t7",
        "$s0","$s1","$s2","$s3","$s4","$s5","$s6","$s7",
        "$t8","$t9","$k0","$k1","$gp","$sp","$fp","$ra"
    };
    private final LinkedHashMap<String,Integer> regs = new LinkedHashMap<>();
    private final LinkedHashMap<String,Float> fregs = new LinkedHashMap<>();
    private int pc = 0, hi = 0, lo = 0;

    public RegisterBank(){ reset(); }
    public void reset(){
        regs.clear(); for(String n: GENERAL_NAMES) regs.put(n, 0);
        regs.put("$sp", 0x7fffeffc);
        fregs.clear(); for(int i=0;i<32;i++) fregs.put("$f"+i, 0.0f);
        pc = hi = lo = 0;
    }
    public Set<String> names(){ return regs.keySet(); }
    public Set<String> floatNames(){ return fregs.keySet(); }
    public int read(String r){ check(r); return regs.get(r); }
    public void write(String r, int v){ check(r); if(!"$zero".equals(r)) regs.put(r, v); }
    public float readFloat(String r){ if(!fregs.containsKey(r)) throw new IllegalArgumentException("Invalid float register: "+r); return fregs.get(r); }
    public void writeFloat(String r, float v){ if(!fregs.containsKey(r)) throw new IllegalArgumentException("Invalid float register: "+r); fregs.put(r, v); }
    private void check(String r){ if(!regs.containsKey(r)) throw new IllegalArgumentException("Invalid register: "+r); }
    public boolean isRegister(String r){ return regs.containsKey(r); }
    public boolean isFloatRegister(String r){ return fregs.containsKey(r); }
    public int pc(){ return pc; } public void pc(int v){ pc=v; }
    public int hi(){ return hi; } public void hi(int v){ hi=v; }
    public int lo(){ return lo; } public void lo(int v){ lo=v; }
    public Map<String,Integer> snapshotRegs(){ return new LinkedHashMap<>(regs); }
    public Map<String,Float> snapshotFRegs(){ return new LinkedHashMap<>(fregs); }
    public void restore(Map<String,Integer> r, Map<String,Float> f, int pc, int hi, int lo){ regs.clear(); regs.putAll(r); fregs.clear(); fregs.putAll(f); this.pc=pc; this.hi=hi; this.lo=lo; }
    public static String hex(int v){ return String.format("0x%08X", v); }
    public static String bin(int v){ return String.format("%32s", Integer.toBinaryString(v)).replace(' ', '0'); }
}
