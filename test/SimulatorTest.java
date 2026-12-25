/** Headless regression test for the example in the README. */
public class SimulatorTest {
    public static void main(String[] args) {
        var registers = new RegisterBank();
        var memory = new MemoryUnit();
        var parser = new AssemblyParser(memory);
        var cpu = new ExecutionCore(registers, memory);
        var program = parser.parse("""
            addi $t0, $zero, 3
            loop: add $t1, $t1, $t0
            addi $t0, $t0, -1
            bne $t0, $zero, loop
            add $s0, $t1, $zero
            """);
        if (!parser.errors.isEmpty()) throw new AssertionError(parser.errors);
        cpu.load(program, parser.textLabels);
        int steps = 0;
        while (cpu.hasNext()) {
            if (++steps > 20) throw new AssertionError("Execution did not terminate");
            StepReport result = cpu.step();
            if (!result.ok) throw new AssertionError(result.message);
        }
        if (steps != 11 || registers.read("$s0") != 6 || cpu.branchTaken != 2)
            throw new AssertionError("Unexpected branch or register state");
        cpu.undo();
        if (registers.read("$s0") != 0 || !cpu.hasNext()) throw new AssertionError("Undo");
        cpu.step();
        if (registers.read("$s0") != 6) throw new AssertionError("Replay");
        System.out.println("PASS   loop, register state, undo and replay");
    }
}
