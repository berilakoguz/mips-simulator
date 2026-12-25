# MIPS Instruction Simulator

**Joint project by [Beril Akoğuz](https://github.com/berilakoguz) and [Emre Yel](https://github.com/EmreYel141202).**

Step through MIPS assembly and inspect register changes, machine code and control flow in a Java Swing debugger.

![MIPS Instruction Simulator running on the desktop](docs/preview.png)

## Trace a program

Open **Basic Arithmetic** and run three steps. The two immediate values, 5 and 10, land in $t0 and $t1. The next instruction adds them and writes 15 to $t2. **Undo Step** returns to the previous machine state. The highlighted row, register table and execution log let you follow the same operation from three angles.

Try **Branch Loop** next, or use the following program to test a backward jump.

```asm
addi $t0, $zero, 3
loop: add $t1, $t1, $t0
addi $t0, $t0, -1
bne $t0, $zero, loop
add $s0, $t1, $zero
```

| Component | Responsibility |
| --- | --- |
| [AssemblyParser](src/AssemblyParser.java) | Collect labels, instructions and data |
| [BinaryEncoder](src/BinaryEncoder.java) | Convert instructions into machine representations |
| [ExecutionCore](src/ExecutionCore.java) | Step, branch, save state and roll back |
| [SimulatorWindow](src/SimulatorWindow.java) | Present the editor, register bank, history and statistics |

## Headless check

```sh
javac -encoding UTF-8 -d out @sources.txt test/SimulatorTest.java
java -cp out SimulatorTest
```

The check expects eleven steps, two taken branches and a final sum of six. It then undoes and replays the last instruction. The simulator models a teaching subset of MIPS. The [MARS exercise](examples/mips1.asm) uses additional assembly directives and the [pseudocode](examples/arithmetic-pseudocode.txt) is a separate sketch.

## Run with JDK 17 or later

```sh
javac -encoding UTF-8 -d out @sources.txt
java -cp out AppLauncher
```
