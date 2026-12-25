import javax.swing.*;
import java.awt.*;

public class HelpDialog extends JDialog {
    public HelpDialog(JFrame owner){
        super(owner,"Help / Tutorial",true); setSize(760,560); setLocationRelativeTo(owner);
        JTabbedPane tabs=new JTabbedPane();
        addTab(tabs,"Start", "MIPS is a RISC assembly language. This simulator helps you write assembly, assemble it into machine code, and execute it step by step.\n\nUse Compile / Assemble first, then Step or Run.");
        addTab(tabs,"Registers", "General registers: $zero, $v0, $a0, $t0, $s0, $sp, $ra...\n$zero is always 0.\nFloating registers: $f0-$f31.\nSpecial registers: PC, HI, LO.");
        addTab(tabs,"Instructions", "add: rd = rs + rt\nsub: rd = rs - rt\nand/or/xor/nor: bitwise operations\nslt: set less than\nsll/srl: shift operations\naddi/andi/ori/xori/slti: immediate operations\nlw/sw: memory load and store\nbeq/bne: conditional branches\nj: jump\nli/move/clear/nop: pseudo instructions\nmult/div/mflo/mfhi: HI/LO operations\nadd.s/sub.s/mul.s/div.s: floating point operations.");
        addTab(tabs,"Machine Code", "R-Type: opcode | rs | rt | rd | shamt | funct\nI-Type: opcode | rs | rt | immediate\nJ-Type: opcode | address\n\nThe middle table displays binary and hexadecimal machine code.");
        addTab(tabs,"PC & Flow", "PC means Program Counter. Normal MIPS instructions are 4 bytes, so PC usually increases by 4. Branches and jumps can change the PC. The Control Flow Map shows loop and branch logic.");
        addTab(tabs,"Data & Syscall", ".data defines memory variables. .word stores integers, .space reserves bytes.\nSyscall examples:\n$v0=1 print integer\n$v0=5 read integer\n$v0=10 exit.");
        add(tabs);
    }
    private void addTab(JTabbedPane tabs,String title,String text){ JTextArea a=new JTextArea(text); a.setLineWrap(true); a.setWrapStyleWord(true); a.setFont(new Font("Segoe UI",Font.PLAIN,16)); a.setEditable(false); a.setBorder(BorderFactory.createEmptyBorder(15,15,15,15)); tabs.add(title,new JScrollPane(a)); }
}
