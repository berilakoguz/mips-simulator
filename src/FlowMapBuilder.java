import java.util.*;

public class FlowMapBuilder {
    public String build(java.util.List<AssemblyLine> lines, Map<String,Integer> labels){
        StringBuilder sb=new StringBuilder();
        Map<Integer,String> reverse=new HashMap<>();
        for(Map.Entry<String,Integer> e: labels.entrySet()) reverse.put(e.getValue(), e.getKey());
        for(AssemblyLine l: lines){
            if(reverse.containsKey(l.index)) sb.append("\n<").append(reverse.get(l.index)).append(">\n");
            sb.append("[").append(RegisterBank.hex(l.address)).append("] ").append(l.original).append("\n");
            if(l.op.equals("beq")||l.op.equals("bne")){
                sb.append("   ├─ if TRUE  → ").append(l.args.get(2)).append("\n");
                sb.append("   └─ if FALSE → next instruction\n");
            }else if(l.op.equals("j")){
                sb.append("   └─ jump → ").append(l.args.get(0)).append("\n");
            }else{
                sb.append("   ↓\n");
            }
        }
        return sb.toString();
    }
}
