import java.util.*;

public class StateBackup {
    public Map<String,Integer> regs;
    public Map<String,Float> fregs;
    public Map<Integer,Integer> memory;
    public int pc, hi, lo, ip;
    public StateBackup(RegisterBank b, MemoryUnit m, int ip){ regs=b.snapshotRegs(); fregs=b.snapshotFRegs(); memory=m.snapshot(); pc=b.pc(); hi=b.hi(); lo=b.lo(); this.ip=ip; }
}
