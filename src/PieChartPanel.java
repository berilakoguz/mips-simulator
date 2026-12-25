import javax.swing.*;
import java.awt.*;

public class PieChartPanel extends JPanel {
    public int r=1,i=1,j=1,mem=1,branch=1,sys=1,flt=1,cycles=0;
    public PieChartPanel(){ setOpaque(false); }
    public void updateValues(int r,int i,int j,int mem,int branch,int sys,int flt,int cycles){ this.r=Math.max(0,r); this.i=Math.max(0,i); this.j=Math.max(0,j); this.mem=Math.max(0,mem); this.branch=Math.max(0,branch); this.sys=Math.max(0,sys); this.flt=Math.max(0,flt); this.cycles=cycles; repaint(); }
    protected void paintComponent(Graphics g){ super.paintComponent(g); Graphics2D g2=(Graphics2D)g; g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON); int w=getWidth(); int h=getHeight(); g2.setColor(new Color(255,255,255,180)); g2.fillRoundRect(20,20,w-40,h-40,28,28); g2.setColor(new Color(55,45,88)); g2.setFont(new Font("Segoe UI",Font.BOLD,26)); g2.drawString("📊 Analysis & Graphics",45,65); g2.setFont(new Font("Segoe UI",Font.PLAIN,16)); g2.drawString("Estimated cycles: " + cycles,45,95);
        int total=r+i+j+mem+branch+sys+flt; if(total<=0) total=1; int x=70,y=130,size=Math.min(300,h-190); int start=0; int[] vals={r,i,j,mem,branch,sys,flt}; Color[] cs={new Color(255,108,180),new Color(72,143,255),new Color(255,199,60),new Color(77,211,140),new Color(166,110,255),new Color(255,117,88),new Color(48,215,218)}; String[] names={"R-Type","I-Type","J-Type","Memory","Branch","Syscall","Float"}; for(int k=0;k<vals.length;k++){ int ang=Math.round(vals[k]*360f/total); g2.setColor(cs[k]); g2.fillArc(x,y,size,size,start,ang); start+=ang; } g2.setColor(Color.WHITE); g2.setStroke(new BasicStroke(4)); g2.drawOval(x,y,size,size); int lx=x+size+70; int ly=y+10; g2.setFont(new Font("Segoe UI",Font.BOLD,16)); for(int k=0;k<vals.length;k++){ g2.setColor(cs[k]); g2.fillRoundRect(lx,ly+k*34,22,22,8,8); g2.setColor(new Color(65,45,78)); g2.drawString(names[k]+": "+vals[k], lx+34, ly+18+k*34); } }
}
