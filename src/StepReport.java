public class StepReport {
    public boolean ok = true;
    public boolean halted = false;
    public String message = "";
    public String changedRegister = "";
    public String changedMemory = "";
    public String aluOperation = "";
    public String aluA = "";
    public String aluB = "";
    public String aluResult = "";
    public String explanation = "";
    public String consoleOutput = "";
    public int oldPc, newPc;
    public AssemblyLine line;
}
