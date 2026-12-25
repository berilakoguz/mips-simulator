import java.awt.*;
import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.*;
import javax.swing.plaf.basic.BasicButtonUI;

public class ThemeManager {
    public enum Mode { PINK, BLUE }
    private Mode mode = Mode.PINK;

    public Color bg, panel, panel2, text, muted, primary, primaryDark, accent, danger, ok, tableAlt, line, editorBg, lineNumberBg, inactiveButton;

    public ThemeManager() { applyPink(); }
    public Mode getMode(){ return mode; }
    public boolean isBlue(){ return mode == Mode.BLUE; }
    public void toggle(){ if(mode == Mode.PINK) applyBlue(); else applyPink(); }

    private void applyPink(){
        mode = Mode.PINK;
        // Soft powder-pink theme: girly, colorful, but still readable.
        bg = new Color(255, 245, 250);
        panel = new Color(255, 253, 255);
        panel2 = new Color(255, 235, 246);
        editorBg = new Color(255, 252, 255);
        lineNumberBg = new Color(255, 247, 252);   // no strong pink block in editor
        text = new Color(58, 32, 52);
        muted = new Color(116, 68, 103);
        primary = new Color(27, 106, 255);          // blue buttons + white text
        primaryDark = new Color(12, 70, 180);
        inactiveButton = new Color(151, 190, 255);  // still readable, not greyed out
        accent = new Color(255, 117, 181);
        danger = new Color(215, 35, 74);
        ok = new Color(16, 166, 98);
        tableAlt = new Color(255, 247, 252);
        line = new Color(235, 185, 216);
    }
    private void applyBlue(){
        mode = Mode.BLUE;
        // Blue pro theme: VS-like cool look.
        bg = new Color(226, 240, 255);
        panel = new Color(248, 252, 255);
        panel2 = new Color(214, 233, 255);
        editorBg = new Color(252, 254, 255);
        lineNumberBg = new Color(236, 246, 255);
        text = new Color(18, 37, 69);
        muted = new Color(66, 96, 138);
        primary = new Color(20, 103, 245);
        primaryDark = new Color(7, 64, 165);
        inactiveButton = new Color(128, 177, 252);
        accent = new Color(0, 190, 245);
        danger = new Color(225, 54, 91);
        ok = new Color(17, 157, 103);
        tableAlt = new Color(238, 247, 255);
        line = new Color(120, 181, 255);
    }

    public Color buttonText(){
        return mode == Mode.PINK ? new Color(118, 25, 88) : new Color(8, 55, 145);
    }
    public Color buttonFill(){
        return mode == Mode.PINK ? new Color(255, 229, 244) : new Color(219, 236, 255);
    }
    public Color disabledFill(){
        return mode == Mode.PINK ? new Color(198, 135, 176) : new Color(92, 137, 200);
    }

    public void styleButton(AbstractButton b){
        b.setUI(new BasicButtonUI());
        b.setFocusPainted(false);
        b.setContentAreaFilled(true);
        b.setBorderPainted(true);
        b.setOpaque(true);
        b.setBorder(new CompoundBorder(new LineBorder(primaryDark, 1, true), new EmptyBorder(8, 16, 8, 16)));
        if(b.isEnabled()){
            // Clickable buttons: readable dark pink / dark blue text, never white.
            b.setBackground(buttonFill());
            b.setForeground(buttonText());
        }else{
            // Non-clickable buttons: white text as requested.
            b.setBackground(disabledFill());
            b.setForeground(Color.WHITE);
        }
        b.setFont(new Font("Segoe UI", Font.BOLD, 12));
        b.setMargin(new Insets(6, 12, 6, 12));
        b.setCursor(b.isEnabled() ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR) : Cursor.getDefaultCursor());
    }
    public void styleActivityButton(AbstractButton b){
        b.setUI(new BasicButtonUI());
        b.setFocusPainted(false);
        b.setContentAreaFilled(true);
        b.setBorderPainted(true);
        b.setOpaque(true);
        b.setBackground(mode == Mode.PINK ? new Color(255, 228, 243) : new Color(201, 226, 255));
        b.setForeground(mode == Mode.PINK ? new Color(130, 35, 95) : new Color(0, 74, 170));
        b.setBorder(new CompoundBorder(new LineBorder(line, 1, true), new EmptyBorder(12, 6, 12, 6)));
        b.setFont(new Font("Segoe UI", Font.BOLD, 13));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }
    public void styleTable(JTable t){
        t.setRowHeight(26);
        t.setFont(new Font("Consolas", Font.PLAIN, 12));
        t.setForeground(text);
        t.setBackground(panel);
        t.setSelectionBackground(accent);
        t.setSelectionForeground(Color.WHITE);
        t.setGridColor(line);
        JTableHeader h = t.getTableHeader();
        h.setBackground(panel2);
        h.setForeground(mode == Mode.PINK ? new Color(126, 40, 96) : new Color(10, 62, 156));
        h.setFont(new Font("Segoe UI", Font.BOLD, 12));
        h.setBorder(new LineBorder(line, 1));
    }
    public void styleTextArea(JTextArea a){
        a.setFont(new Font("Consolas", Font.PLAIN, 14));
        a.setForeground(text);
        a.setCaretColor(primaryDark);
        a.setBackground(editorBg);
        a.setSelectionColor(accent);
        a.setBorder(new EmptyBorder(10,10,10,10));
    }
    public void styleScroll(JScrollPane sp){
        sp.getViewport().setBackground(panel);
        sp.setBorder(new LineBorder(line, 1, true));
        sp.getVerticalScrollBar().setUnitIncrement(16);
        sp.getVerticalScrollBar().setBackground(panel2);
        sp.getHorizontalScrollBar().setBackground(panel2);
    }
}
