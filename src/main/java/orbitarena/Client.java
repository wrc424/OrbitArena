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

    private final ArenaView display = new ArenaView();
    private String serverHost;
    private int serverPort;

    private void reconnect() {
        status = "CONNECTING";
        view = new View(0, List.of(), List.of());
        display.reset();
        mask = me = 0;
        repaint();
        Thread.startVirtualThread(() -> connect(serverHost, serverPort));
    }

    void connect(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new java.net.InetSocketAddress(host, port), 4000);
            var in = new DataInputStream(socket.getInputStream());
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
        double scale = Math.min(getWidth() / 1040.0, getHeight() / 768.0);
        g.translate((getWidth() - 1040 * scale) / 2, (getHeight() - 768 * scale) / 2);
        g.scale(scale, scale);
        display.draw(g, view, me, status);
        g.dispose();
    }

    void showGame() {
        JFrame f = new JFrame("Orbit Arena");
        f.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setPreferredSize(new Dimension(1040, 768));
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
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_R && status.equals("OFFLINE")) reconnect();
                else mask |= bit(e);
            }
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
            client.serverHost = args.length > 0 ? args[0] : "127.0.0.1";
            client.serverPort = args.length > 1 ? Integer.parseInt(args[1]) : 9527;
            client.showGame();
            client.reconnect();
        });
    }
}
