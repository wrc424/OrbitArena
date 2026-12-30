package orbitarena;

import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.util.*;
import static orbitarena.Starfield.*;

/** All mutable animation history stays on the Swing event thread. */
final class ArenaView {
    private final BufferedImage backdrop = Starfield.build();
    private static final Color ICE = new Color(0x65F5FF);
    private static final Color WHITE = new Color(0xF4F8FF), GOLD = new Color(0xFFD572);
    private static final Color MUTED = new Color(0x9BA9CD);
    private static final Color INK = new Color(0x080E26);
    private static final Font FACE = new Font("Microsoft YaHei",Font.BOLD,15);
    private static final Font NUMBER = new Font("Arial",Font.BOLD,16);
    private final Map<Integer, Deque<Point>> trails = new HashMap<>();
    private Client.View last;

    void reset() {
        trails.clear();
        last = null;
    }

    private static void text(Graphics2D g,String s,int x,int y,int size,Color c,double anchor) {
        g.setColor(c);
        g.setFont((s.chars().anyMatch(i -> i>127) ? FACE : NUMBER).deriveFont((float)size));
        g.drawString(s,x-(int)(g.getFontMetrics().stringWidth(s)*anchor),y);
    }

    void draw(Graphics2D g, Client.View view, int me, String status) {
        smooth(g);
        g.drawImage(backdrop,0,0,null);
        var field=(Graphics2D)g.create();
        field.translate(24,24);
        field.clipRect(-4,-4,728,728);
        double angle=view.tick()*.055;
        for(Point p:view.food()) crystal(field,p,angle);
        if (view!=last) {
            Set<Integer> active=new HashSet<>();
            for(Ball b:view.players()) {
                active.add(b.id);
                var path=trails.computeIfAbsent(b.id,key->new ArrayDeque<>());
                Point pos=new Point(b.x+b.size/2,b.y+b.size/2);
                if (!path.isEmpty() && path.getFirst().distance(pos)>75) path.clear();
                path.addFirst(pos);
                if(path.size()>13) path.removeLast();
            }
            trails.keySet().retainAll(active);
            last=view;
        }
        Ball self=null;
        for(Ball b:view.players()) {
            if (b.id==me) self=b;
            int i=0;
            for (Point p:trails.get(b.id)) {
                double radius=(b.size*.34)*(13-i)/13;
                field.setColor(alpha(b.color,(13-i)*(b.cooldown>83?12:6)));
                field.fill(new Ellipse2D.Double(p.x-radius,p.y-radius,2*radius,2*radius));
                i++;
            }
        }
        for(Ball b:view.players()) if(b.id!=me) sphere(field,b,false,angle);
        if(self!=null) sphere(field,self,true,angle);
        field.dispose();
        sidebar(g,view,self,status);
        if(status.equals("OFFLINE") || status.equals("CONNECTING")) {
            boolean offline=status.equals("OFFLINE");
            g.setColor(new Color(4,6,26,203));
            g.fillRect(24,24,720,720);
            text(g,offline ? "连接已断开" : "正在连接竞技场",384,368,32,WHITE,.5);
            text(g,offline ? "确认服务端已启动，按 R 重新加入" : "等待服务器响应",384,415,16,ICE,.5);
        }
    }

    private static void crystal(Graphics2D g,Point p,double t) {
        int x=p.x,y=p.y;
        double pulse=Math.sin(t*1.6+x*.12+y*.32);
        glow(g,x,y,17+(float)pulse*2,new Color(255,158,25,135));
        g.setColor(new Color(0xFFAD30));
        g.fillPolygon(new int[]{x-5,x,x+5,x},new int[]{y,y-7,y,y+7},4);
        g.setColor(new Color(0xFFF3A7));
        g.fillPolygon(new int[]{x-5,x,x+5,x},new int[]{y,y-7,y,y+2},4);
        g.setColor(Color.WHITE);
        g.fillPolygon(new int[]{x-4,x,x},new int[]{y,y-6,y+1},3);
        if(pulse>.75) {
            g.setColor(alpha(GOLD,155));
            g.drawLine(x-8,y,x+8,y);
            g.drawLine(x,y-10,x,y+10);
        }
    }

    private static void sphere(Graphics2D g,Ball b,boolean own,double t) {
        int r=b.size/2, x=b.x+r, y=b.y+r;
        Color c=b.color;
        glow(g,x,y,r*2.5f,alpha(c,171));
        g.setPaint(new RadialGradientPaint(x-r*.32f,y-r*.46f,r*1.64f,
                new float[]{0,.23f,.6f,.82f,1}, new Color[]{WHITE,c,c.darker(),c.darker().darker(),c}));
        g.fillOval(x-r,y-r,b.size,b.size);
        g.setColor(alpha(Color.WHITE,194));
        g.setStroke(new BasicStroke(1.4f));
        g.drawOval(x-r,y-r,b.size,b.size);
        g.setColor(alpha(WHITE,120));
        g.drawArc(x-r+3,y-r+3,b.size-6,b.size-6,65,77);
        g.setColor(c);
        g.drawArc(x-r+3,y-r+3,b.size-6,b.size-6,230,85);
        // A narrow moving specular arc and luminous orbital band distinguish players
        // from the stationary crystals. Neither changes the physical radius.
        var orbit=(Graphics2D)g.create();
        orbit.translate(x,y);
        orbit.rotate(-.42+.18*Math.sin(t*.6+b.id));
        orbit.setColor(alpha(WHITE,80));
        orbit.setStroke(new BasicStroke(1.2f));
        orbit.drawArc(-r,-r/3,2*r,2*r/3,183,168);
        orbit.setColor(alpha(c,190));
        orbit.setStroke(new BasicStroke(1.7f));
        orbit.drawArc(-r-4,-r/3,2*r+8,2*r/3,152,233);
        orbit.setColor(WHITE);
        double q = t + b.id;
        orbit.fillOval((int)((r+4)*Math.cos(q))-2,(int)(r/3.0*Math.sin(q))-2,4,4);
        orbit.dispose();
        if(own) {
            g.setStroke(new BasicStroke(2));
            g.setColor(WHITE);
            for(int i=0;i<4;i++)
                g.drawArc(x-r-5,y-r-5,b.size+10,b.size+10,(int)(t*20)+i*90,52);
        }
        if(b.shield>0) {
            g.setColor(alpha(c,50));
            g.fillOval(x-r-10,y-r-10,b.size+20,b.size+20);
            g.setColor(c);
            g.setStroke(new BasicStroke(2.6f));
            g.drawArc(x-r-10,y-r-10,b.size+20,b.size+20,90,b.shield*360/75);
        }
        int tagY=y-r<43 ? y+r+30 : y-r-16;
        String tag = own ? "YOU" : "P"+b.id;
        int tagX = Math.clamp(x,26,694);
        g.setColor(own ? WHITE : alpha(INK,205));
        g.fillRoundRect(tagX-23,tagY-16,46,21,10,10);
        text(g,tag,tagX,tagY,13,own ? INK : WHITE,.5);
        if(own && tagY<y) {
            g.setColor(WHITE);
            g.fillPolygon(new int[]{tagX-5,tagX+5,tagX},new int[]{tagY+4,tagY+4,tagY+10},3);
        }
    }

    private static void logo(Graphics2D g) {
        var logo=(Graphics2D)g.create();
        logo.translate(819,61);
        logo.rotate(-.47);
        glow(logo,0,0,48,new Color(72,139,255,95));
        logo.setPaint(new GradientPaint(-22,-22,ICE,19,24,new Color(0x8367FF)));
        logo.setStroke(new BasicStroke(6));
        logo.drawOval(-19,-19,38,38);
        logo.setStroke(new BasicStroke(2));
        logo.drawOval(-34,-7,68,14);
        logo.setColor(WHITE);
        logo.fillOval(23,-8,7,7);
        logo.dispose();
        var word=(Graphics2D)g.create();
        word.translate(861,65);
        word.shear(-.21,0);
        word.setFont(new Font("Arial Black",Font.BOLD,32));
        word.setPaint(new GradientPaint(0,-28,WHITE,0,0,new Color(0xA7D3FF)));
        word.drawString("ORBIT",0,0);
        word.dispose();
        text(g,"A  R  E  N  A",861,86,14,ICE,0);
    }

    private static void sidebar(Graphics2D g,Client.View v,Ball self,String status) {
        int x=790;
        g.setPaint(new GradientPaint(768,0,new Color(0x111738),1040,730,new Color(0x080D21)));
        g.fillRect(768,0,272,768);
        logo(g);
        Color player=self==null ? ICE : self.color;
        int score=self==null ? 0 : self.score;
        int rank=self==null ? 0 : v.players().indexOf(self)+1;
        g.setColor(alpha(player,20));
        g.fillRoundRect(x,119,228,99,20,20);
        g.setColor(alpha(player,65));
        g.setStroke(new BasicStroke(1));
        g.drawRoundRect(x,119,228,99,20,20);
        text(g,"我的得分",x+16,149,14,MUTED,0);
        text(g,""+score,x+15,199,40,WHITE,0);
        text(g,"#"+rank,x+210,196,28,player,1);
        text(g,self==null ? "—" : "P"+self.id,x+210,149,15,player,1);
        text(g,"竞技排名",x,262,19,WHITE,0);
        text(g,status.equals("OFFLINE") ? "离线" : v.players().size()+" 人在线",1017,261,13,MUTED,1);
        int i=0;
        for(Ball b:v.players()) {
            if(i>=8) break;
            int y=297+i*36;
            if (b==self) {
                g.setColor(alpha(b.color,30));
                g.fillRoundRect(x,y-21,228,33,10,10);
                g.setColor(b.color);
                g.fillRoundRect(x,y-15,3,22,3,3);
            }
            if(i==0) {
                g.setColor(GOLD);
                g.fillPolygon(new int[]{x+11,x+15,x+20,x+25,x+30,x+28,x+13},
                        new int[]{y-11,y-7,y-14,y-7,y-11,y,y},7);
                g.fillRect(x+13,y+2,15,2);
            } else text(g,""+(i+1),x+20,y+1,14,i==1?WHITE:i==2?new Color(0xFFB78F):MUTED,.5);
            g.setColor(b.color);
            g.fillOval(x+44,y-10,12,12);
            text(g,"P"+b.id,x+68,y+2,15,WHITE,0);
            if(b==self) text(g,"YOU",x+126,y+1,11,b.color,0);
            text(g,""+b.score,1004,y+2,16,i==0?GOLD:WHITE,1);
            i++;
        }
        if (v.players().size()<=4 && self!=null) {
            g.setColor(new Color(0x253055));
            g.drawLine(x,452,1018,452);
            text(g,"对局目标",x,481,15,WHITE,0);
            crystal(g,new Point(x+9,508),v.tick()*.055);
            text(g,"收集晶体，增大体型",x+30,514,14,MUTED,0);
            g.setColor(player);
            g.setStroke(new BasicStroke(2));
            g.drawOval(x+1,530,16,16);
            g.fillOval(x+7,536,5,5);
            text(g,"吞并小球，夺取积分",x+30,545,14,MUTED,0);
        }
        g.setColor(new Color(0x253055));
        g.drawLine(x,578,1018,578);
        int charge=self==null ? 0 : 90-self.cooldown;
        g.setColor(ICE);
        g.fillPolygon(new int[]{x+9,x,x+7,x+4,x+18,x+11,x+16},
                new int[]{596,609,609,620,605,605,596},7);
        text(g,"冲刺",x+26,615,16,WHITE,0);
        text(g,charge==90?"就绪":(charge*100/90)+"%",1017,615,14,ICE,1);
        for(int j=0;j<18;j++) {
            int a=x+1+j*13;
            g.setColor(j<charge/5?Color.getHSBColor(.50f+j*.009f,.56f,1):new Color(0x293254));
            g.fillPolygon(new int[]{a+3,a+12,a+9,a},new int[]{630,630,641,641},4);
        }
        text(g,"方向键  移动      空格  冲刺",x,680,14,MUTED,0);
        g.setColor(status.equals("OFFLINE")?Color.ORANGE:ICE);
        g.fillOval(x,725,8,8);
        text(g,status,x+17,734,12,MUTED,0);
        text(g,"F "+v.tick(),1018,734,12,MUTED,1);
    }
}
