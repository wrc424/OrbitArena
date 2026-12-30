package orbitarena;

import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.util.Random;

/** Pre-render the nebula, arena markings and rim once per client. */
final class Starfield {
    private Starfield() {}

    static void glow(Graphics2D g, float x, float y, float r, Color color) {
        g.setPaint(new RadialGradientPaint(x, y, r, new float[]{0,.45f,1},
                new Color[]{color, alpha(color,color.getAlpha()/3), alpha(color,0)}));
        g.fill(new Ellipse2D.Float(x-r,y-r,2*r,2*r));
    }

    static Color alpha(Color c, int a) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), a);
    }

    static void smooth(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
    }

    private static double blend(double a, double b, double t) {
        return a + (b-a)*t*t*(3-2*t);
    }

    private static double cloud(double[][] grid, double x, double y) {
        double sum = 0;
        for (int period=128; period>=2; period/=2) {
            double u=x/period, v=y/period;
            int i=(int)u, j=(int)v;
            sum += Math.sqrt(period) * blend(
                    blend(grid[i][j],grid[i+1][j],u-i),
                    blend(grid[i][j+1],grid[i+1][j+1],u-i), v-j);
        }
        return sum / 34;
    }

    static BufferedImage build() {
        var bg = new BufferedImage(1040,768,BufferedImage.TYPE_INT_RGB);
        var r = new Random(712);
        double[][] noise = new double[400][400];
        for (double[] line : noise) for (int k=0; k<line.length; k++) line[k]=r.nextDouble();
        Graphics2D g=bg.createGraphics();
        smooth(g);
        g.setColor(new Color(0x070A1B));
        g.fillRect(0,0,1040,768);
        for (int y=0;y<768;y++) {
            for (int x=0;x<768;x++) {
                double f = cloud(noise,x,y);
                double d = Math.abs(x*.84+y-620+380*(f-.5));
                double fog = Math.pow(Math.max(0,1-d/260),2) * f*f;
                int red = (int)(9+f*9+fog*108*y/768);
                int green = (int)(13+f*12+fog*54);
                int blue = (int)(35+f*28+fog*156);
                bg.setRGB(x,y,red<<16|green<<8|blue);
            }
        }
        for(int i=0;i<1600;i++) {
            int x=r.nextInt(768), y=r.nextInt(768);
            int size=i%13==0?2:1;
            g.setColor(new Color(177,210,255,30+r.nextInt(150)));
            g.fillOval(x,y,size,size);
            if (i%57==0) {
                glow(g,x,y,9,new Color(104,154,255,148));
                g.setColor(new Color(205,228,255,142));
                g.drawLine(x-3,y,x+3,y);
                g.drawLine(x,y-3,x,y+3);
            }
        }
        g.translate(24,24);
        g.setClip(0,0,720,720);
        g.setColor(new Color(121,168,255,23));
        g.setStroke(new BasicStroke(.8f));
        double side=25, h=side*Math.sqrt(3)/2;
        for(int i=-10;i<=10;i++) {
            for(int j=-9;j<=9;j++) {
                double x=360+i*side*1.5, y=360+2*j*h+(i&1)*h;
                Path2D p=new Path2D.Double();
                p.moveTo(x-side/2,y-h);
                p.lineTo(x+side/2,y-h);
                p.lineTo(x+side,y);
                p.lineTo(x+side/2,y+h);
                g.draw(p);
            }
        }
        g.setColor(new Color(147,193,255,39));
        for(int d:new int[]{196,212,564}) g.drawOval(360-d/2,360-d/2,d,d);
        g.translate(360,360);
        for(int i=0;i<72;i++) {
            g.drawLine(0,108,0,i%9==0?120:112);
            g.rotate(Math.PI/36);
        }
        g.rotate(-.44);
        g.setStroke(new BasicStroke(6));
        g.drawOval(-32,-32,64,64);
        g.setStroke(new BasicStroke(3));
        g.drawOval(-60,-12,120,24);
        g.rotate(.44);
        g.setClip(null);
        for(int i=0;i<4;i++) {
            Color rim = new Color(i%2==0 ? 0x5FDDFE : 0xA784FF);
            g.setPaint(new GradientPaint(0,-360,alpha(rim,38),0,-310,alpha(rim,0)));
            g.fillRect(-360,-360,720,50);
            for(int k=8;k>=1;k--) {
                g.setStroke(new BasicStroke(k));
                g.setColor(alpha(rim,k==1?198:15));
                g.drawLine(-360,-360,360,-360);
            }
            g.setStroke(new BasicStroke(3));
            g.setColor(rim);
            for (int x:new int[]{-359,-38,300}) g.drawLine(x,-360,x+59,-360);
            for(int k=0;k<5;k++) {
                int x=-30+k*15;
                g.drawLine(x,-366,x+7,-366);
            }
            g.rotate(Math.PI/2);
        }
        g.dispose();
        return bg;
    }
}
