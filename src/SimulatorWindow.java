import javax.swing.*;
import javax.swing.event.*;
import javax.swing.table.*;
import javax.swing.text.*;
import java.awt.*;
import java.awt.datatransfer.StringSelection;
import java.awt.event.*;
import java.io.*;
import java.util.*;

public class SimulatorWindow extends JFrame {
    private final ThemeManager theme = new ThemeManager();
    private final RegisterBank registers = new RegisterBank();
    private final MemoryUnit memory = new MemoryUnit();
    private final BinaryEncoder encoder = new BinaryEncoder();
    private final FlowMapBuilder flowMap = new FlowMapBuilder();
    private ExecutionCore core = new ExecutionCore(registers, memory);
    private java.util.List<AssemblyLine> assembled = new ArrayList<>();
    private Map<String,Integer> labels = new LinkedHashMap<>();
    private boolean assembledOk = false;
    private javax.swing.Timer runTimer;

    // Register glow/highlight state. These sets are updated after every Step.
    private final java.util.Set<String> activeGeneralRegisters = new LinkedHashSet<>();
    private final java.util.Set<String> activeFloatRegisters = new LinkedHashSet<>();
    private final java.util.Set<String> activeSpecialRegisters = new LinkedHashSet<>();
    private String lastChangedGeneralRegister = "";
    private String lastChangedFloatRegister = "";
    private String lastChangedSpecialRegister = "";

    // Current execution position highlight state.
    // activeMachineAddress marks the currently executed row in the center assembled-code table.
    // activeSourceLine marks the matching line in the left assembly editor.
    private int activeMachineAddress = Integer.MIN_VALUE;
    private int activeSourceLine = -1;
    private Object activeLineHighlightTag = null;

    private JPanel root, activityBar, cardPanel, editorScreen, projectsDrawer;
    private CardLayout cards = new CardLayout();
    private JTextArea codeArea, historyArea, errorsArea, aluArea, formatArea, memoryArea, consoleArea, flowArea, pipelineArea, statsArea, currentArea, suggestionsArea;
    private JTable machineTable, regTable, floatTable, specialTable, watchTable;
    private DefaultTableModel machineModel, regModel, floatModel, specialModel, watchModel;
    private JComboBox<String> demoBox, speedBox;
    private JTextField searchField, watchField;
    private JLabel pcLabel, statusLabel;
    private JButton compileBtn, stepBtn, runBtn, pauseBtn, resetBtn, undoBtn, themeBtn, projectsBtn;
    private JTabbedPane bottomTabs;
    private PieChartPanel chartPanel;

    public SimulatorWindow(){
        setTitle("Mips Edu Simulator Colorful - VS Style");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1500,980);
        setLocationRelativeTo(null);
        buildUi();
        applyTheme();
        loadDemo("Basic Arithmetic");
        setRunnable(false);
    }

    private void buildUi(){
        root = new JPanel(new BorderLayout()); setContentPane(root);
        buildActivityBar();
        cardPanel = new JPanel(cards);
        editorScreen = buildEditorScreen();
        chartPanel = new PieChartPanel();
        JPanel chartWrap = new JPanel(new BorderLayout()); chartWrap.add(chartPanel, BorderLayout.CENTER);
        cardPanel.add(editorScreen,"editor"); cardPanel.add(chartWrap,"analysis");
        root.add(activityBar,BorderLayout.WEST); root.add(cardPanel,BorderLayout.CENTER);
    }

    private void buildActivityBar(){
        activityBar = new JPanel(); activityBar.setLayout(new BoxLayout(activityBar,BoxLayout.Y_AXIS)); activityBar.setPreferredSize(new Dimension(76,10));
        JButton edit = activityButton("CODE","Kod Editörü");
        JButton analysis = activityButton("DATA","Analiz & Grafik");
        projectsBtn = activityButton("DEMO","Hazır Projeler");
        edit.addActionListener(e->cards.show(cardPanel,"editor"));
        analysis.addActionListener(e->{ updateChart(); cards.show(cardPanel,"analysis"); });
        projectsBtn.addActionListener(e->{ cards.show(cardPanel,"editor"); toggleProjectsDrawer(); });
        activityBar.add(Box.createVerticalStrut(18)); activityBar.add(edit); activityBar.add(Box.createVerticalStrut(12)); activityBar.add(analysis); activityBar.add(Box.createVerticalStrut(12)); activityBar.add(projectsBtn); activityBar.add(Box.createVerticalGlue());
    }
    private JButton activityButton(String icon,String tip){
        JButton b=new JButton(icon); b.setToolTipText(tip); b.setMaximumSize(new Dimension(66,52));
        b.addMouseListener(new MouseAdapter(){ public void mouseEntered(MouseEvent e){ b.setBackground(theme.accent); b.setForeground(Color.WHITE); } public void mouseExited(MouseEvent e){ theme.styleActivityButton(b); }});
        return b;
    }

    private JPanel buildEditorScreen(){
        JPanel panel = new JPanel(new BorderLayout(8,8));
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT,8,6));
        demoBox = new JComboBox<>(new String[]{"Basic Arithmetic","Memory Load Store","Branch Loop","HI LO Division","Syscall Input Output","Floating Point Demo","Fibonacci","Factorial"});
        demoBox.addActionListener(e->loadDemo((String)demoBox.getSelectedItem()));
        compileBtn=button("Compile / Assemble"); stepBtn=button("Step"); runBtn=button("Run"); pauseBtn=button("Pause"); resetBtn=button("Reset"); undoBtn=button("Undo Step");
        JButton loadBtn=button("Load File"); JButton saveBtn=button("Save File"); JButton exportBtn=button("Export Summary"); JButton helpBtn=button("Help / Tutorial"); themeBtn=button("Theme Toggle: Blue");
        speedBox=new JComboBox<>(new String[]{"Slow","Normal","Fast"});
        top.add(new JLabel("Demo:")); top.add(demoBox); top.add(compileBtn); top.add(stepBtn); top.add(runBtn); top.add(pauseBtn); top.add(resetBtn); top.add(undoBtn); top.add(new JLabel("Speed:")); top.add(speedBox); top.add(loadBtn); top.add(saveBtn); top.add(exportBtn); top.add(helpBtn); top.add(themeBtn);
        panel.add(top,BorderLayout.NORTH);
        compileBtn.addActionListener(e->assemble()); stepBtn.addActionListener(e->step()); runBtn.addActionListener(e->runAuto()); pauseBtn.addActionListener(e->pauseRun()); resetBtn.addActionListener(e->resetSim()); undoBtn.addActionListener(e->undoStep()); themeBtn.addActionListener(e->{ theme.toggle(); themeBtn.setText(theme.isBlue()?"Theme Toggle: Pink":"Theme Toggle: Blue"); applyTheme(); });
        loadBtn.addActionListener(e->loadFile()); saveBtn.addActionListener(e->saveFile()); exportBtn.addActionListener(e->exportSummary()); helpBtn.addActionListener(e->new HelpDialog(this).setVisible(true));

        JSplitPane mainSplit = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        mainSplit.setResizeWeight(0.38);
        mainSplit.setLeftComponent(buildLeftPanel());
        JSplitPane centerRight = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        centerRight.setResizeWeight(0.62);
        centerRight.setLeftComponent(buildCenterPanel());
        centerRight.setRightComponent(buildRightPanel());
        mainSplit.setRightComponent(centerRight);
        panel.add(mainSplit,BorderLayout.CENTER);
        panel.add(buildBottomPanel(),BorderLayout.SOUTH);
        return panel;
    }

    private JPanel buildLeftPanel(){
        JPanel p=new JPanel(new BorderLayout(4,4));
        JPanel header=new JPanel(new BorderLayout(5,5));
        JLabel title=new JLabel("  Assembly Code Editor"); title.setFont(new Font("Segoe UI",Font.BOLD,15)); header.add(title,BorderLayout.WEST);
        suggestionsArea = new JTextArea(4,20);
        suggestionsArea.setEditable(false);
        suggestionsArea.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        suggestionsArea.setMargin(new Insets(4, 8, 4, 8));
        suggestionsArea.setLineWrap(true);
        suggestionsArea.setWrapStyleWord(true);
        suggestionsArea.setText("Subtle suggestions appear here... e.g. add, addi, lw, $t0");
        suggestionsArea.setOpaque(true);
        JScrollPane suggestionScroll = new JScrollPane(suggestionsArea);
        suggestionScroll.setPreferredSize(new Dimension(10,82));
        header.add(suggestionScroll,BorderLayout.SOUTH);
        p.add(header,BorderLayout.NORTH);
        codeArea=new JTextArea(); codeArea.setTabSize(4);
        codeArea.getDocument().addDocumentListener(new DocumentListener(){ public void insertUpdate(DocumentEvent e){ codeChanged(); } public void removeUpdate(DocumentEvent e){ codeChanged(); } public void changedUpdate(DocumentEvent e){ codeChanged(); }});
        codeArea.addKeyListener(new KeyAdapter(){ public void keyReleased(KeyEvent e){ updateSuggestions(); }});
        JScrollPane sp=new JScrollPane(codeArea); sp.setRowHeaderView(new LineNumberView(codeArea, theme)); p.add(sp,BorderLayout.CENTER);
        projectsDrawer=buildProjectsDrawer(); projectsDrawer.setVisible(false); p.add(projectsDrawer,BorderLayout.EAST);
        return p;
    }
    private JPanel buildProjectsDrawer(){
        JPanel d=new JPanel(); d.setLayout(new BoxLayout(d,BoxLayout.Y_AXIS)); d.setPreferredSize(new Dimension(210,10));
        JLabel h=new JLabel("💾 Ready Projects"); h.setAlignmentX(Component.CENTER_ALIGNMENT); h.setFont(new Font("Segoe UI",Font.BOLD,16)); d.add(Box.createVerticalStrut(12)); d.add(h); d.add(Box.createVerticalStrut(12));
        String[] names={"Fibonacci","Factorial","Branch Loop","Memory Load Store","Syscall Input Output"};
        for(String n:names){ JButton b=button(n); b.setAlignmentX(Component.CENTER_ALIGNMENT); b.setMaximumSize(new Dimension(180,36)); b.addActionListener(e->{ loadDemo(n); projectsDrawer.setVisible(false); }); d.add(b); d.add(Box.createVerticalStrut(10)); }
        return d;
    }
    private void toggleProjectsDrawer(){ projectsDrawer.setVisible(!projectsDrawer.isVisible()); editorScreen.revalidate(); editorScreen.repaint(); }

    private JPanel buildCenterPanel(){
        JPanel p=new JPanel(new BorderLayout(5,5));
        JPanel search=new JPanel(new BorderLayout(5,5)); search.add(new JLabel("Search instruction:"),BorderLayout.WEST); searchField=new JTextField(); search.add(searchField,BorderLayout.CENTER);
        JButton copyHex=button("Copy Hex"); JButton copyBin=button("Copy Binary"); JPanel cp=new JPanel(new FlowLayout(FlowLayout.RIGHT)); cp.add(copyHex); cp.add(copyBin); search.add(cp,BorderLayout.EAST); p.add(search,BorderLayout.NORTH);
        machineModel=new DefaultTableModel(new Object[]{"Address","Source Line","Instruction","Format","Binary Code","Hex Code","Explanation"},0){ public boolean isCellEditable(int r,int c){ return false; }};
        machineTable=new JTable(machineModel);
        installMachineTableHighlightRenderer();
        p.add(new JScrollPane(machineTable),BorderLayout.CENTER);
        searchField.getDocument().addDocumentListener(new DocumentListener(){ public void insertUpdate(DocumentEvent e){ filterMachine(); } public void removeUpdate(DocumentEvent e){ filterMachine(); } public void changedUpdate(DocumentEvent e){ filterMachine(); }});
        copyHex.addActionListener(e->copyCell(5)); copyBin.addActionListener(e->copyCell(4));
        return p;
    }
    private JPanel buildRightPanel(){
        JPanel p=new JPanel(new BorderLayout(5,5));
        pcLabel=new JLabel("PC: 0x00000000"); pcLabel.setFont(new Font("Consolas",Font.BOLD,18)); p.add(pcLabel,BorderLayout.NORTH);
        JTabbedPane tabs=new JTabbedPane();
        regModel=new DefaultTableModel(new Object[]{"Register","Decimal","Hex"},0); regTable=new JTable(regModel); installRegisterGlowRenderer(regTable, "general"); tabs.add("General Registers",new JScrollPane(regTable));
        floatModel=new DefaultTableModel(new Object[]{"Register","Value"},0); floatTable=new JTable(floatModel); installRegisterGlowRenderer(floatTable, "float"); tabs.add("Floating Registers",new JScrollPane(floatTable));
        specialModel=new DefaultTableModel(new Object[]{"Name","Value","Hex"},0); specialTable=new JTable(specialModel); installRegisterGlowRenderer(specialTable, "special"); tabs.add("Special Registers",new JScrollPane(specialTable));
        p.add(tabs,BorderLayout.CENTER);
        JPanel watch=new JPanel(new BorderLayout(4,4)); watch.add(new JLabel("Register Watch List"),BorderLayout.NORTH); watchModel=new DefaultTableModel(new Object[]{"Reg","Value"},0); watchTable=new JTable(watchModel); watch.add(new JScrollPane(watchTable),BorderLayout.CENTER); JPanel addWatch=new JPanel(new BorderLayout()); watchField=new JTextField("$t0"); JButton add=button("Watch"); add.addActionListener(e->addWatch()); addWatch.add(watchField,BorderLayout.CENTER); addWatch.add(add,BorderLayout.EAST); watch.add(addWatch,BorderLayout.SOUTH); watch.setPreferredSize(new Dimension(260,160)); p.add(watch,BorderLayout.SOUTH);
        return p;
    }
    private JPanel buildBottomPanel(){
        JPanel p=new JPanel(new BorderLayout(5,5));
        // Expanded upward so Execution History, ALU Monitor and Current Step Details are readable.
        p.setPreferredSize(new Dimension(10,315));
        bottomTabs=new JTabbedPane();
        historyArea=area(); errorsArea=area(); aluArea=area(); formatArea=area(); memoryArea=area(); consoleArea=area(); flowArea=area(); pipelineArea=area(); statsArea=area(); currentArea=area();
        bottomTabs.add("Execution History",new JScrollPane(historyArea)); bottomTabs.add("Error List",new JScrollPane(errorsArea)); bottomTabs.add("ALU Monitor",new JScrollPane(aluArea)); bottomTabs.add("Machine Format Viewer",new JScrollPane(formatArea)); bottomTabs.add("Memory Viewer",new JScrollPane(memoryArea)); bottomTabs.add("Console I/O",new JScrollPane(consoleArea)); bottomTabs.add("Control Flow Map",new JScrollPane(flowArea)); bottomTabs.add("Statistics",new JScrollPane(statsArea)); bottomTabs.add("Mini Pipeline",new JScrollPane(pipelineArea));
        p.add(bottomTabs,BorderLayout.CENTER);
        JPanel current=new JPanel(new BorderLayout()); JLabel h=new JLabel(" Current Step Details"); h.setFont(new Font("Segoe UI",Font.BOLD,15)); current.add(h,BorderLayout.NORTH); current.add(new JScrollPane(currentArea),BorderLayout.CENTER); current.setPreferredSize(new Dimension(500,10));
        currentArea.setFont(new Font("Consolas", Font.PLAIN, 14));
        historyArea.setFont(new Font("Consolas", Font.PLAIN, 14));
        aluArea.setFont(new Font("Consolas", Font.PLAIN, 14));
        formatArea.setFont(new Font("Consolas", Font.PLAIN, 14));
        memoryArea.setFont(new Font("Consolas", Font.PLAIN, 14));
        p.add(current,BorderLayout.EAST);
        statusLabel=new JLabel(" Ready"); p.add(statusLabel,BorderLayout.SOUTH);
        return p;
    }
    private JTextArea area(){ JTextArea a=new JTextArea(); a.setEditable(false); a.setFont(new Font("Consolas",Font.PLAIN,13)); a.setLineWrap(true); a.setWrapStyleWord(true); return a; }
    private JButton button(String text){ JButton b=new JButton(text); return b; }

    private void applyTheme(){
        UIManager.put("Button.disabledText", Color.WHITE);
        UIManager.put("Button.disabledForeground", Color.WHITE);
        UIManager.put("ComboBox.background", theme.panel);
        UIManager.put("ComboBox.foreground", theme.text);
        UIManager.put("TabbedPane.selected", theme.panel);
        SwingUtilities.updateComponentTreeUI(this);
        applyThemeRecursive(root); root.setBackground(theme.bg); activityBar.setBackground(theme.panel2);
        theme.styleTextArea(codeArea);
        for(JTextArea a: new JTextArea[]{historyArea,errorsArea,aluArea,formatArea,memoryArea,consoleArea,flowArea,pipelineArea,statsArea,currentArea,suggestionsArea}){
            a.setBackground(theme.panel); a.setForeground(theme.text); a.setCaretColor(theme.primary);
        }
        suggestionsArea.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        suggestionsArea.setMargin(new Insets(4, 8, 4, 8));
        suggestionsArea.setForeground(theme.muted);
        suggestionsArea.setBackground(theme.panel2);
        for(JTable t: new JTable[]{machineTable,regTable,floatTable,specialTable,watchTable}) theme.styleTable(t);
        for(AbstractButton b: allButtons(root)) theme.styleButton(b);
        for(Component c: activityBar.getComponents()) if(c instanceof AbstractButton) theme.styleActivityButton((AbstractButton)c);
        for(JComboBox<?> cb: allCombos(root)){ cb.setBackground(theme.panel); cb.setForeground(theme.text); cb.setFont(new Font("Segoe UI", Font.PLAIN, 12)); }
        for(JTextField tf: allTextFields(root)){ tf.setBackground(theme.editorBg); tf.setForeground(theme.text); tf.setCaretColor(theme.primary); tf.setBorder(BorderFactory.createLineBorder(theme.line)); }
        pcLabel.setForeground(theme.ok); statusLabel.setForeground(theme.muted);
        if(activeSourceLine > 0) highlightEditorLine(activeSourceLine);
        if(machineTable != null) machineTable.repaint();
        setRunnable(assembledOk);
        repaint();
    }
    private void applyThemeRecursive(Component c){
        if(c instanceof JPanel || c instanceof JTabbedPane){ c.setBackground(theme.bg); c.setForeground(theme.text); }
        if(c instanceof JLabel){ c.setForeground(theme.text); }
        if(c instanceof JScrollPane){ theme.styleScroll((JScrollPane)c); }
        if(c instanceof Container) for(Component ch: ((Container)c).getComponents()) applyThemeRecursive(ch);
    }
    private java.util.List<AbstractButton> allButtons(Component c){ ArrayList<AbstractButton> list=new ArrayList<>(); if(c instanceof AbstractButton) list.add((AbstractButton)c); if(c instanceof Container) for(Component ch: ((Container)c).getComponents()) list.addAll(allButtons(ch)); return list; }
    private java.util.List<JComboBox<?>> allCombos(Component c){ ArrayList<JComboBox<?>> list=new ArrayList<>(); if(c instanceof JComboBox) list.add((JComboBox<?>)c); if(c instanceof Container) for(Component ch: ((Container)c).getComponents()) list.addAll(allCombos(ch)); return list; }
    private java.util.List<JTextField> allTextFields(Component c){ ArrayList<JTextField> list=new ArrayList<>(); if(c instanceof JTextField) list.add((JTextField)c); if(c instanceof Container) for(Component ch: ((Container)c).getComponents()) list.addAll(allTextFields(ch)); return list; }

    private void assemble(){
        AssemblyParser parser = new AssemblyParser(memory); assembled = parser.parse(codeArea.getText()); labels = parser.textLabels;
        machineModel.setRowCount(0); errorsArea.setText(""); historyArea.setText(""); consoleArea.setText(""); currentArea.setText(""); clearExecutionPositionHighlight();
        if(!parser.errors.isEmpty()){
            for(String e: parser.errors) errorsArea.append(e+"\n"); bottomTabs.setSelectedIndex(1); statusLabel.setText(" Errors found. Fix them before running."); setRunnable(false); assembledOk=false; return;
        }
        for(AssemblyLine l: assembled){
            machineModel.addRow(new Object[]{RegisterBank.hex(l.address), l.sourceLine, l.original, l.format(), encoder.binary(l,labels), encoder.hex(l,labels), explanationFor(l)});
        }
        core = new ExecutionCore(registers, memory); registers.reset(); core.load(assembled, labels); updateViews(); assembledOk=true; setRunnable(true); flowArea.setText(flowMap.build(assembled, labels)); statusLabel.setText(" Assemble completed: "+assembled.size()+" instructions.");
    }
    private String explanationFor(AssemblyLine l){ if(l.op.equals("add")) return "Adds two registers"; if(l.op.equals("lw")) return "Loads word from memory"; if(l.op.equals("sw")) return "Stores word to memory"; if(l.op.equals("beq")||l.op.equals("bne")) return "Conditional branch"; return "Executes " + l.op; }
    private void step(){ if(!assembledOk){ assemble(); if(!assembledOk) return; } StepReport r=core.step(); applyReport(r); if(!core.hasNext()) setRunnable(false); }
    private void applyReport(StepReport r){
        if(!r.ok){ errorsArea.append(r.message+"\n"); bottomTabs.setSelectedIndex(1); statusLabel.setText(r.message); return; }
        updateRegisterGlowState(r);
        String changed = readableChangedRegister();
        String changedMemory = r.changedMemory==null || r.changedMemory.isEmpty() ? "None" : r.changedMemory;
        if(r.line!=null){
            updateExecutionPositionHighlight(r.line);
            historyArea.append(r.message + " | Updated Register: " + changed + " | Memory: " + changedMemory + " | PC " + RegisterBank.hex(r.oldPc)+" -> "+RegisterBank.hex(r.newPc)+"\n");
            currentArea.setText(
                "Current PC: "+RegisterBank.hex(r.oldPc)+
                "\nAssembly: "+r.line.original+
                "\nBinary: "+encoder.binary(r.line,labels)+
                "\nHex: "+encoder.hex(r.line,labels)+
                "\nType: "+r.line.format()+
                "\nOperation: "+r.explanation+
                "\nActive Registers: "+readableActiveRegisters()+
                "\nUpdated Register: "+changed+
                "\nChanged Memory: "+changedMemory+
                "\nNext PC: "+RegisterBank.hex(r.newPc));
            formatArea.setText(encoder.formatFields(r.line,labels));
            pipelineArea.setText("IF: Fetch instruction from PC\nID: Decode " + r.line.op + " and read operands\nEX: " + r.aluOperation + "\nMEM: " + (r.changedMemory.isEmpty()?"No memory write":"Memory updated at "+r.changedMemory) + "\nWB: " + (changed.equals("None")?"No register write":"Write back to "+changed));
        }
        aluArea.setText("Operation: "+r.aluOperation+"\nInput A: "+r.aluA+"\nInput B: "+r.aluB+"\nResult: "+r.aluResult+"\nDestination: "+changed+"\nActive Registers: "+readableActiveRegisters()+"\nExplanation: "+r.explanation);
        if(!r.consoleOutput.isEmpty()){ consoleArea.append(r.consoleOutput+"\n"); bottomTabs.setSelectedIndex(5); }
        updateViews(); statusLabel.setText(r.message + " | Updated Register: " + changed); updateChart();
    }
    private void updateRegisterGlowState(StepReport r){
        activeGeneralRegisters.clear();
        activeFloatRegisters.clear();
        activeSpecialRegisters.clear();
        lastChangedGeneralRegister = "";
        lastChangedFloatRegister = "";
        lastChangedSpecialRegister = "";
        if(r==null) return;
        activeSpecialRegisters.add("PC");
        if(r.line!=null){
            for(String arg: r.line.args){
                collectRegistersFromArgument(arg);
            }
        }
        String dest = r.changedRegister==null?"":r.changedRegister.trim();
        if(dest.equalsIgnoreCase("LO/HI") || dest.equalsIgnoreCase("HI/LO")){
            lastChangedSpecialRegister = "LO/HI";
            activeSpecialRegisters.add("LO");
            activeSpecialRegisters.add("HI");
        }else if(dest.equalsIgnoreCase("LO") || dest.equalsIgnoreCase("HI")){
            lastChangedSpecialRegister = dest.toUpperCase();
            activeSpecialRegisters.add(lastChangedSpecialRegister);
        }else if(registers.isFloatRegister(dest)){
            lastChangedFloatRegister = dest;
            activeFloatRegisters.add(dest);
        }else if(registers.isRegister(dest)){
            lastChangedGeneralRegister = dest;
            activeGeneralRegisters.add(dest);
        }
        if(r.line!=null && (r.line.op.equals("mult") || r.line.op.equals("div"))){
            lastChangedSpecialRegister = "LO/HI";
            activeSpecialRegisters.add("LO");
            activeSpecialRegisters.add("HI");
        }
    }

    private void collectRegistersFromArgument(String arg){
        if(arg==null) return;
        String clean = arg.replace(",", "").trim();
        if(registers.isRegister(clean)) activeGeneralRegisters.add(clean);
        if(registers.isFloatRegister(clean)) activeFloatRegisters.add(clean);
        int open = clean.indexOf('('), close = clean.indexOf(')');
        if(open>=0 && close>open){
            String base = clean.substring(open+1, close).trim();
            if(registers.isRegister(base)) activeGeneralRegisters.add(base);
            if(registers.isFloatRegister(base)) activeFloatRegisters.add(base);
        }
    }

    private String readableChangedRegister(){
        if(!lastChangedGeneralRegister.isEmpty()) return lastChangedGeneralRegister;
        if(!lastChangedFloatRegister.isEmpty()) return lastChangedFloatRegister;
        if(!lastChangedSpecialRegister.isEmpty()) return lastChangedSpecialRegister;
        return "None";
    }

    private String readableActiveRegisters(){
        java.util.List<String> all = new ArrayList<>();
        all.addAll(activeGeneralRegisters);
        all.addAll(activeFloatRegisters);
        all.addAll(activeSpecialRegisters);
        return all.isEmpty()?"None":String.join(", ", all);
    }

    private void updateViews(){
        pcLabel.setText("PC: "+RegisterBank.hex(registers.pc())); regModel.setRowCount(0); for(String n: registers.names()) regModel.addRow(new Object[]{n, registers.read(n), RegisterBank.hex(registers.read(n))});
        floatModel.setRowCount(0); for(String n: registers.floatNames()) floatModel.addRow(new Object[]{n, registers.readFloat(n)});
        specialModel.setRowCount(0); specialModel.addRow(new Object[]{"PC",registers.pc(),RegisterBank.hex(registers.pc())}); specialModel.addRow(new Object[]{"HI",registers.hi(),RegisterBank.hex(registers.hi())}); specialModel.addRow(new Object[]{"LO",registers.lo(),RegisterBank.hex(registers.lo())});
        memoryArea.setText("Memory Words:\n"); for(Map.Entry<Integer,Integer> e: memory.entries()) memoryArea.append(RegisterBank.hex(e.getKey())+" = "+e.getValue()+"\n"); memoryArea.append("\nMemory Change History:\n"); for(String h: memory.history()) memoryArea.append(h+"\n");
        statsArea.setText("Total Instructions: "+assembled.size()+"\nExecuted Instructions: "+core.executed+"\nR-Type Count: "+core.rCount+"\nI-Type Count: "+core.iCount+"\nJ-Type Count: "+core.jCount+"\nMemory Instruction Count: "+core.memoryCount+"\nBranch Instruction Count: "+core.branchCount+"\nBranch Taken Count: "+core.branchTaken+"\nSyscall Count: "+core.syscallCount+"\nFloat Instruction Count: "+core.floatCount+"\nCurrent PC: "+RegisterBank.hex(registers.pc())+"\nExecution Status: "+(core.hasNext()?"Running/Ready":"Finished")); updateWatch(); repaintRegisterTables();
    }
    private void setRunnable(boolean on){
        // Step/Run/Pause/Undo are not allowed before assemble.
        // Disabled = white text. Enabled/clickable = dark pink or dark blue text.
        for(JButton b: new JButton[]{stepBtn, runBtn, pauseBtn, undoBtn}){
            b.setEnabled(on);
            if(b!=null) theme.styleButton(b);
        }
        // Always-clickable buttons must also stay readable with dark themed text.
        for(JButton b: new JButton[]{compileBtn, resetBtn, themeBtn, projectsBtn}){
            if(b!=null){
                b.setEnabled(true);
                theme.styleButton(b);
            }
        }
    }
    private void resetSim(){ pauseRun(); clearRegisterGlowState(); clearExecutionPositionHighlight(); registers.reset(); memory.reset(); machineModel.setRowCount(0); assembledOk=false; assembled.clear(); labels.clear(); historyArea.setText(""); errorsArea.setText(""); consoleArea.setText(""); currentArea.setText(""); updateViews(); setRunnable(false); statusLabel.setText(" Reset completed."); }
    private void undoStep(){ if(!assembledOk){ statusLabel.setText(" Assemble first, then use Undo Step."); return; } core.undo(); updateViews(); historyArea.append("Undo Step: previous state restored.\n"); }
    private void runAuto(){ if(!assembledOk){ assemble(); if(!assembledOk) return; } int delay=speedBox.getSelectedIndex()==0?900:speedBox.getSelectedIndex()==1?400:120; pauseRun(); runTimer=new javax.swing.Timer(delay,e->{ if(core.hasNext()) step(); else pauseRun(); }); runTimer.start(); }
    private void pauseRun(){ if(runTimer!=null) runTimer.stop(); }
    private void codeChanged(){ if(assembledOk){ assembledOk=false; setRunnable(false); machineModel.setRowCount(0); clearExecutionPositionHighlight(); statusLabel.setText(" Source changed. Please reassemble before continuing."); JOptionPane.showMessageDialog(this,"Source code changed. Please reassemble before continuing."); } lintNow(); }
    private void lintNow(){ AssemblyParser p=new AssemblyParser(new MemoryUnit()); p.parse(codeArea.getText()); errorsArea.setText(""); for(String e:p.errors) errorsArea.append(e+"\n"); }
    private void updateSuggestions(){
        try{
            int pos=codeArea.getCaretPosition();
            String text=codeArea.getText(0,pos);
            String[] lines=text.split("\\R",-1);
            String last=lines[lines.length-1];
            String[] parts=last.split("[\\s,]+",-1);
            String prefix=parts.length==0?"":parts[parts.length-1];
            java.util.List<String> s=new CodeSuggestionEngine().suggest(prefix);
            if(s.isEmpty()) suggestionsArea.setText("No suggestion for: " + prefix + "\nTip: try add, addi, lw, sw, beq, $t, $s, $a, $f, .data");
            else suggestionsArea.setText(String.join("\n",s));
            suggestionsArea.setCaretPosition(0);
        }catch(Exception ignored){}
    }
    private void filterMachine(){ TableRowSorter<DefaultTableModel> sorter=new TableRowSorter<>(machineModel); machineTable.setRowSorter(sorter); String q=searchField.getText().trim(); sorter.setRowFilter(q.isEmpty()?null:RowFilter.regexFilter("(?i)"+q)); }
    private void copyCell(int modelCol){ int row=machineTable.getSelectedRow(); if(row<0) return; int mr=machineTable.convertRowIndexToModel(row); String v=String.valueOf(machineModel.getValueAt(mr,modelCol)); Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(v),null); }
    private void addWatch(){ String r=watchField.getText().trim(); if(registers.isRegister(r)){ watchModel.addRow(new Object[]{r,registers.read(r)}); updateWatch(); } }
    private void updateWatch(){ for(int i=0;i<watchModel.getRowCount();i++){ String r=String.valueOf(watchModel.getValueAt(i,0)); if(registers.isRegister(r)) watchModel.setValueAt(registers.read(r),i,1); } }
    private void updateChart(){ chartPanel.updateValues(core.rCount, core.iCount, core.jCount, core.memoryCount, core.branchCount, core.syscallCount, core.floatCount, core.executed*5); }
    private void loadFile(){ JFileChooser ch=new JFileChooser(); if(ch.showOpenDialog(this)==JFileChooser.APPROVE_OPTION){ try{ codeArea.setText(new String(java.nio.file.Files.readAllBytes(ch.getSelectedFile().toPath()))); }catch(Exception ex){ JOptionPane.showMessageDialog(this,ex.getMessage()); } } }
    private void saveFile(){ JFileChooser ch=new JFileChooser(); if(ch.showSaveDialog(this)==JFileChooser.APPROVE_OPTION){ try{ java.nio.file.Files.write(ch.getSelectedFile().toPath(), codeArea.getText().getBytes()); }catch(Exception ex){ JOptionPane.showMessageDialog(this,ex.getMessage()); } } }
    private void exportSummary(){ JFileChooser ch=new JFileChooser(); ch.setSelectedFile(new File("mips_summary.txt")); if(ch.showSaveDialog(this)==JFileChooser.APPROVE_OPTION){ try(PrintWriter pw=new PrintWriter(ch.getSelectedFile())){ pw.println("SOURCE CODE\n"+codeArea.getText()); pw.println("\nEXECUTION HISTORY\n"+historyArea.getText()); pw.println("\nREGISTERS"); for(String n:registers.names()) pw.println(n+" = "+registers.read(n)); pw.println("\nSTATISTICS\n"+statsArea.getText()); }catch(Exception ex){ JOptionPane.showMessageDialog(this,ex.getMessage()); } } }
    private void loadDemo(String name){
        Map<String,String> demos=new LinkedHashMap<>();
        demos.put("Basic Arithmetic","addi $t0, $zero, 5\naddi $t1, $zero, 10\nadd $t2, $t0, $t1\nsub $s0, $t2, $t0\nxor $s1, $t0, $t1\n");
        demos.put("Memory Load Store","addi $t0, $zero, 42\nsw $t0, 0($zero)\nlw $s0, 0($zero)\n");
        demos.put("Branch Loop","addi $t0, $zero, 0\naddi $t1, $zero, 3\nloop:\naddi $t0, $t0, 1\nbne $t0, $t1, loop\nadd $s0, $t0, $t1\n");
        demos.put("HI LO Division","addi $t0, $zero, 10\naddi $t1, $zero, 3\ndiv $t0, $t1\nmflo $s0\nmfhi $s1\n");
        demos.put("Syscall Input Output","li $v0, 5\nsyscall\nmove $a0, $v0\nli $v0, 1\nsyscall\nli $v0, 10\nsyscall\n");
        demos.put("Floating Point Demo","add.s $f2, $f0, $f1\nsub.s $f3, $f1, $f0\nmul.s $f4, $f2, $f3\n");
        demos.put("Fibonacci","addi $t0, $zero, 0\naddi $t1, $zero, 1\naddi $t2, $zero, 6\naddi $t3, $zero, 0\nfib_loop:\nadd $t4, $t0, $t1\nmove $t0, $t1\nmove $t1, $t4\naddi $t3, $t3, 1\nbne $t3, $t2, fib_loop\nmove $s0, $t1\n");
        demos.put("Factorial","addi $t0, $zero, 5\naddi $t1, $zero, 1\nfact_loop:\nmult $t1, $t0\nmflo $t1\naddi $t0, $t0, -1\nbne $t0, $zero, fact_loop\nmove $s0, $t1\n");
        codeArea.setText(demos.getOrDefault(name,demos.get("Basic Arithmetic"))); resetSim(); codeArea.setText(demos.getOrDefault(name,demos.get("Basic Arithmetic")));
    }


    private void installMachineTableHighlightRenderer(){
        DefaultTableCellRenderer renderer = new DefaultTableCellRenderer(){
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column){
                Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                int modelRow = table.convertRowIndexToModel(row);
                boolean active = false;
                if(modelRow >= 0 && modelRow < machineModel.getRowCount()){
                    String addr = String.valueOf(machineModel.getValueAt(modelRow, 0));
                    active = addr.equals(RegisterBank.hex(activeMachineAddress));
                }
                if(isSelected){
                    c.setBackground(theme.accent);
                    c.setForeground(Color.WHITE);
                }else if(active){
                    c.setBackground(theme.isBlue() ? new Color(205, 228, 255) : new Color(255, 222, 241));
                    c.setForeground(theme.text);
                }else{
                    c.setBackground(row % 2 == 0 ? theme.panel : theme.tableAlt);
                    c.setForeground(theme.text);
                }
                if(c instanceof JComponent){
                    if(active){
                        ((JComponent)c).setBorder(BorderFactory.createMatteBorder(0, 0, 3, 0, theme.isBlue() ? new Color(0, 92, 220) : new Color(210, 35, 135)));
                    }else{
                        ((JComponent)c).setBorder(BorderFactory.createEmptyBorder(0, 6, 0, 6));
                    }
                }
                return c;
            }
        };
        machineTable.setDefaultRenderer(Object.class, renderer);
        machineTable.setDefaultRenderer(Integer.class, renderer);
    }

    private void updateExecutionPositionHighlight(AssemblyLine line){
        if(line == null) return;
        activeMachineAddress = line.address;
        activeSourceLine = line.sourceLine;
        highlightEditorLine(activeSourceLine);
        selectMachineRowByAddress(activeMachineAddress);
        if(machineTable != null) machineTable.repaint();
    }

    private void selectMachineRowByAddress(int address){
        if(machineTable == null || machineModel == null) return;
        String target = RegisterBank.hex(address);
        for(int i=0;i<machineModel.getRowCount();i++){
            if(target.equals(String.valueOf(machineModel.getValueAt(i,0)))){
                int viewRow = machineTable.convertRowIndexToView(i);
                if(viewRow >= 0){
                    machineTable.getSelectionModel().setSelectionInterval(viewRow, viewRow);
                    machineTable.scrollRectToVisible(machineTable.getCellRect(viewRow, 0, true));
                }
                break;
            }
        }
    }

    private void highlightEditorLine(int oneBasedLine){
        if(codeArea == null || oneBasedLine <= 0) return;
        Highlighter highlighter = codeArea.getHighlighter();
        if(activeLineHighlightTag != null){
            highlighter.removeHighlight(activeLineHighlightTag);
            activeLineHighlightTag = null;
        }
        try{
            int start = codeArea.getLineStartOffset(oneBasedLine - 1);
            int end = codeArea.getLineEndOffset(oneBasedLine - 1);
            Color c = theme.isBlue() ? new Color(210, 232, 255) : new Color(255, 225, 243);
            activeLineHighlightTag = highlighter.addHighlight(start, end, new DefaultHighlighter.DefaultHighlightPainter(c));
            codeArea.setCaretPosition(start);
            Rectangle rect = codeArea.modelToView(start);
            if(rect != null) codeArea.scrollRectToVisible(rect);
        }catch(Exception ignored){}
    }

    private void clearExecutionPositionHighlight(){
        activeMachineAddress = Integer.MIN_VALUE;
        activeSourceLine = -1;
        if(codeArea != null && activeLineHighlightTag != null){
            codeArea.getHighlighter().removeHighlight(activeLineHighlightTag);
            activeLineHighlightTag = null;
        }
        if(machineTable != null){
            machineTable.clearSelection();
            machineTable.repaint();
        }
    }

    private void installRegisterGlowRenderer(JTable table, String tableType){
        RegisterGlowRenderer renderer = new RegisterGlowRenderer(tableType);
        table.setDefaultRenderer(Object.class, renderer);
        table.setDefaultRenderer(Integer.class, renderer);
        table.setDefaultRenderer(Float.class, renderer);
        table.setDefaultRenderer(Double.class, renderer);
    }

    private void repaintRegisterTables(){
        if(regTable!=null) regTable.repaint();
        if(floatTable!=null) floatTable.repaint();
        if(specialTable!=null) specialTable.repaint();
        if(watchTable!=null) watchTable.repaint();
    }

    private void clearRegisterGlowState(){
        activeGeneralRegisters.clear();
        activeFloatRegisters.clear();
        activeSpecialRegisters.clear();
        lastChangedGeneralRegister = "";
        lastChangedFloatRegister = "";
        lastChangedSpecialRegister = "";
        repaintRegisterTables();
    }

    private Color glowColor(boolean changed){
        if(theme.isBlue()){
            return changed ? new Color(165, 210, 255) : new Color(220, 238, 255);
        }
        return changed ? new Color(255, 188, 224) : new Color(255, 231, 245);
    }

    private Color glowBorderColor(){
        return theme.isBlue() ? new Color(0, 102, 255) : new Color(214, 41, 140);
    }

    private boolean isChangedRegisterRow(String name, String type){
        if("general".equals(type)) return name.equals(lastChangedGeneralRegister);
        if("float".equals(type)) return name.equals(lastChangedFloatRegister);
        if("special".equals(type)){
            if(name.equals(lastChangedSpecialRegister)) return true;
            return "LO/HI".equals(lastChangedSpecialRegister) && ("LO".equals(name) || "HI".equals(name));
        }
        return false;
    }

    private boolean isActiveRegisterRow(String name, String type){
        if("general".equals(type)) return activeGeneralRegisters.contains(name);
        if("float".equals(type)) return activeFloatRegisters.contains(name);
        if("special".equals(type)) return activeSpecialRegisters.contains(name);
        return false;
    }

    private class RegisterGlowRenderer extends DefaultTableCellRenderer {
        private final String tableType;
        RegisterGlowRenderer(String tableType){ this.tableType = tableType; setOpaque(true); }
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column){
            Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            String name = String.valueOf(table.getModel().getValueAt(row, 0));
            boolean changed = isChangedRegisterRow(name, tableType);
            boolean active = isActiveRegisterRow(name, tableType);
            if(isSelected){
                c.setBackground(theme.accent);
                c.setForeground(Color.WHITE);
            }else if(changed){
                c.setBackground(glowColor(true));
                c.setForeground(theme.text);
            }else if(active){
                c.setBackground(glowColor(false));
                c.setForeground(theme.text);
            }else{
                c.setBackground(row % 2 == 0 ? theme.panel : theme.tableAlt);
                c.setForeground(theme.text);
            }
            if(c instanceof JComponent){
                if(changed || active){
                    ((JComponent)c).setBorder(BorderFactory.createMatteBorder(0, 0, changed ? 3 : 2, 0, glowBorderColor()));
                }else{
                    ((JComponent)c).setBorder(BorderFactory.createEmptyBorder(0, 6, 0, 6));
                }
            }
            return c;
        }
    }

    static class LineNumberView extends JComponent implements DocumentListener {
        private final JTextArea text;
        private final ThemeManager theme;
        LineNumberView(JTextArea t, ThemeManager theme){ text=t; this.theme=theme; t.getDocument().addDocumentListener(this); setPreferredSize(new Dimension(42,10)); }
        protected void paintComponent(Graphics g){
            super.paintComponent(g);
            g.setColor(theme.lineNumberBg);
            g.fillRect(0,0,getWidth(),getHeight());
            g.setColor(theme.muted);
            FontMetrics fm=g.getFontMetrics(text.getFont()); int lineHeight=fm.getHeight(); int lines=text.getLineCount();
            for(int i=0;i<lines;i++) g.drawString(String.valueOf(i+1), 10, (i+1)*lineHeight);
        }
        public void insertUpdate(DocumentEvent e){ repaint(); } public void removeUpdate(DocumentEvent e){ repaint(); } public void changedUpdate(DocumentEvent e){ repaint(); }
    }
}
