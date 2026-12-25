import java.util.*;

public class AssemblyParser {
    public final ArrayList<AssemblyLine> instructions = new ArrayList<>();
    public final Map<String,Integer> textLabels = new LinkedHashMap<>();
    public final ArrayList<String> errors = new ArrayList<>();
    private final MemoryUnit memory;
    public AssemblyParser(MemoryUnit memory){ this.memory=memory; }

    public java.util.List<AssemblyLine> parse(String source){
        instructions.clear(); textLabels.clear(); errors.clear(); memory.reset();
        String[] lines = source.split("\\R", -1);
        boolean inData=false, inText=true;
        int instIndex=0;
        for(int i=0;i<lines.length;i++){
            String raw = lines[i];
            String line = stripComment(raw).trim();
            if(line.isEmpty()) continue;
            if(line.equals(".data")){ inData=true; inText=false; continue; }
            if(line.equals(".text")){ inData=false; inText=true; continue; }
            if(inData){ parseDataLine(i+1,line); continue; }
            if(inText){
                while(line.contains(":")){
                    int p=line.indexOf(':');
                    String label=line.substring(0,p).trim();
                    if(label.matches("[A-Za-z_][A-Za-z0-9_]*")) textLabels.put(label, instIndex);
                    else errors.add("Line "+(i+1)+": Invalid label '"+label+"'");
                    line=line.substring(p+1).trim();
                    if(line.isEmpty()) break;
                }
                if(line.isEmpty()) continue;
                String[] parts=line.split("\\s+",2);
                String op=parts[0].toLowerCase();
                ArrayList<String> args=new ArrayList<>();
                if(parts.length>1){
                    for(String a: parts[1].split(",")) args.add(a.trim());
                }
                AssemblyLine al=new AssemblyLine(i+1, instIndex, instIndex*4, op, args, line);
                instructions.add(al); instIndex++;
            }
        }
        SyntaxChecker checker = new SyntaxChecker();
        errors.addAll(checker.check(instructions, textLabels, memory));
        return instructions;
    }
    private String stripComment(String s){ int p=s.indexOf('#'); return p>=0?s.substring(0,p):s; }
    private void parseDataLine(int lineNo, String line){
        int c=line.indexOf(':');
        if(c<0){ errors.add("Line "+lineNo+": Data declaration needs a label"); return; }
        String label=line.substring(0,c).trim();
        String rest=line.substring(c+1).trim();
        try{
            if(rest.startsWith(".word")){
                int val=Integer.parseInt(rest.substring(5).trim()); memory.allocateWord(label,val);
            }else if(rest.startsWith(".space")){
                int bytes=Integer.parseInt(rest.substring(6).trim()); memory.allocateSpace(label,bytes);
            }else if(rest.startsWith(".asciiz")){
                String str=rest.substring(7).trim(); if(str.startsWith("\"")&&str.endsWith("\"")) str=str.substring(1,str.length()-1); str=str.replace("\\n", "\n"); memory.allocateString(label,str);
            }else errors.add("Line "+lineNo+": Unsupported data directive");
        }catch(Exception ex){ errors.add("Line "+lineNo+": Invalid data value"); }
    }
}
