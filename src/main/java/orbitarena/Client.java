package orbitarena;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.net.Socket;
import java.util.*;
import java.util.List;

public final class Client extends JPanel {
    record View(long tick, List<Ball> players, List<Point> food) {
        static View decode(String frame) {
            var parts = frame.split("\\|", 2);
            var items = parts[0].split(":");
            var balls = new ArrayList<Ball>();
            for (int i = 1; i < items.length; i++) {
                int[] v = Arrays.stream(items[i].split("#")).mapToInt(Integer::parseInt).toArray();
                Ball b = new Ball(v[0], v[1], v[2], v[4], v[3]);
                b.score = v[5];
                b.shield = v[6];
                b.cooldown = v[7];
                balls.add(b);
            }
            balls.sort(Comparator.comparingInt((Ball b) -> b.score).reversed());
            var food = new ArrayList<Point>();
            for (String item : parts[1].split(":")) {
                if (item.isEmpty()) continue;
                String[] p = item.split("#");
                food.add(new Point(Integer.parseInt(p[0]), Integer.parseInt(p[1])));
            }
            return new View(Long.parseLong(items[0]), balls, food);
        }
    }

    volatile View view = new View(0, List.of(), List.of());
    volatile String status = "CONNECTING";
    volatile int me, mask;

    void connect(String host, int port) {
        try (Socket socket = new Socket(host, port);
             var in = new DataInputStream(socket.getInputStream())) {
            socket.setTcpNoDelay(true);
            socket.setSoTimeout(5000);
            me = in.readInt();
            status = "LIVE";
            Thread.startVirtualThread(() -> {
                try (var out = socket.getOutputStream()) {
                    while (!socket.isClosed()) {
                        out.write(mask);
                        Thread.sleep(25);
                    }
                } catch (IOException | InterruptedException ignored) {}
            });
            while (true) {
                view = View.decode(in.readUTF());
                repaint();
            }
        } catch (IOException e) {
            status = "OFFLINE";
            repaint();
        }
    }

    @Override protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        double scale = Math.min(getWidth() / 960.0, getHeight() / 720.0);
        g.translate((getWidth() - 960 * scale) / 2, (getHeight() - 720 * scale) / 2);
        g.scale(scale, scale);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setPaint(new GradientPaint(0, 0, new Color(0x11253D), 720, 700, new Color(0x081122)));
        g.fillRect(0, 0, 720, 720);
        var frame = view;
        g.setColor(new Color(0x294051));
        for (int x = 0; x < 720; x += 30)
            for (int y = 0; y < 720; y += 30) g.fillOval(x, y, 3, 3);
        for (Point p : frame.food) {
            g.setColor(new Color(0x393644));
            g.fillOval(p.x - 8, p.y - 8, 16, 16);
            g.setColor(new Color(0xFFDA87));
            g.fillOval(p.x - 4, p.y - 4, 8, 8);
        }
        int cooldown = 0;
        for (Ball b : frame.players) {
            g.setStroke(new BasicStroke(2));
            if (b.id == me) {
                cooldown = b.cooldown;
                g.setColor(Color.WHITE);
                g.drawOval(b.x - 5, b.y - 5, b.size + 10, b.size + 10);
            }
            if (b.shield > 0) {
                g.setColor(b.color);
                g.drawArc(b.x - 10, b.y - 10, b.size + 20, b.size + 20, 90, b.shield * 360 / 75);
            }
            b.draw(g);
            g.setColor(new Color(0x0A1729));
            g.setFont(new Font("Dialog", Font.BOLD, 14));
            g.drawString("" + b.id, b.x + b.size / 2 - 5, b.y + b.size / 2 + 5);
        }
        g.setColor(new Color(0x0C192C));
        g.fillRect(720, 0, 240, 720);
        g.setColor(Color.WHITE);
        g.setFont(new Font("Dialog", Font.BOLD, 26));
        g.drawString("Orbit Arena", 746, 55);
        g.setFont(new Font("Monospaced", Font.BOLD, 15));
        g.setColor(new Color(0x56E4C0));
        g.drawString(status + "  /  P" + me, 746, 88);
        g.setColor(new Color(0x9CB5D0));
        g.drawString("TOP  08       SCORE", 746, 145);
        int y = 185;
        for (Ball b : frame.players.stream().limit(8).toList()) {
            g.setColor(b.color);
            g.drawString("P" + b.id + (b.id == me ? "  YOU" : ""), 746, y);
            g.drawString("" + b.score, 879, y);
            y += 36;
        }
        g.setColor(Color.WHITE);
        g.drawString("ARROWS    Move", 746, 556);
        g.drawString("SPACE     Dash", 746, 588);
        g.setColor(new Color(0x56E4C0));
        g.fillRoundRect(746, 610, 182 * (90 - cooldown) / 90, 6, 6, 6);
        g.setColor(new Color(0x9CB5D0));
        g.drawString("FRAME " + frame.tick, 746, 678);
        g.dispose();
    }

    void showGame() {
        JFrame f = new JFrame("Orbit Arena");
        f.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setPreferredSize(new Dimension(880, 660));
        setBackground(new Color(0x081122));
        f.add(this);
        f.addKeyListener(new KeyAdapter() {
            int bit(KeyEvent e) {
                return switch (e.getKeyCode()) {
                    case KeyEvent.VK_UP -> 1;
                    case KeyEvent.VK_DOWN -> 2;
                    case KeyEvent.VK_LEFT -> 4;
                    case KeyEvent.VK_RIGHT -> 8;
                    case KeyEvent.VK_SPACE -> 16;
                    default -> 0;
                };
            }
            public void keyPressed(KeyEvent e) { mask |= bit(e); }
            public void keyReleased(KeyEvent e) { mask &= ~bit(e); }
        });
        f.addWindowFocusListener(new WindowAdapter() {
            public void windowLostFocus(WindowEvent e) { mask = 0; }
        });
        f.pack();
        f.setLocationByPlatform(true);
        f.setVisible(true);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            Client client = new Client();
            client.showGame();
            Thread.startVirtualThread(() -> client.connect(args.length > 0 ? args[0] : "127.0.0.1",
                    args.length > 1 ? Integer.parseInt(args[1]) : 9527));
        });
    }
}
