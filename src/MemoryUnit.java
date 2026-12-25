import java.util.*;

public class MemoryUnit {
    private final TreeMap<Integer,Integer> words = new TreeMap<>();
    private final Map<String,Integer> labels = new LinkedHashMap<>();
    private final Map<Integer,String> strings = new LinkedHashMap<>();
    private final ArrayList<String> history = new ArrayList<>();
    private int nextData = 0x10010000;

    public void reset(){ words.clear(); labels.clear(); strings.clear(); history.clear(); nextData = 0x10010000; }
    public int allocateWord(String label, int value){ int addr = nextData; labels.put(label, addr); words.put(addr, value); nextData += 4; return addr; }
    public int allocateSpace(String label, int bytes){ int addr = nextData; labels.put(label, addr); nextData += Math.max(4, bytes); return addr; }
    public int allocateString(String label, String value){ int addr = nextData; labels.put(label, addr); strings.put(addr, value); nextData += value.length()+1; return addr; }
    public boolean hasLabel(String l){ return labels.containsKey(l); }
    public int labelAddress(String l){ return labels.get(l); }
    public String readStringAt(int addr){ return strings.getOrDefault(addr, ""); }
    public int loadWord(int addr){ if(addr % 4 != 0) throw new IllegalArgumentException("Unaligned address: "+RegisterBank.hex(addr)); return words.getOrDefault(addr,0); }
    public void storeWord(int addr, int val){ if(addr % 4 != 0) throw new IllegalArgumentException("Unaligned address: "+RegisterBank.hex(addr)); words.put(addr,val); history.add(RegisterBank.hex(addr)+" <= "+val); }
    public Map<Integer,Integer> snapshot(){ return new TreeMap<>(words); }
    public void restore(Map<Integer,Integer> snap){ words.clear(); words.putAll(snap); }
    public Set<Map.Entry<Integer,Integer>> entries(){ return words.entrySet(); }
    public java.util.List<String> history(){ return history; }
}
