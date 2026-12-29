package orbitarena;

import java.awt.*;

public class Ball {
    int x, y, size, score, shield = 75, cooldown, burst;
    final int id;
    Color color;


    public Ball(int id, int x, int y, int size, int rgb) {
        this.id = id;
        this.x = x;
        this.y = y;
        this.size = size;
        color = new Color(rgb);//将rgb转换为 Color对象
    }


    void move(int mask) {
        if (shield > 0) shield--;
        if (cooldown > 0) cooldown--;
        if ((mask & 16) != 0 && cooldown == 0) {
            burst = 6;
            cooldown = 90;
        }
        int dx = ((mask >> 3) & 1) - ((mask >> 2) & 1);
        int dy = ((mask >> 1) & 1) - (mask & 1);
        int speed = burst > 0 ? 11 : Math.max(3, 6 - size / 32);
        if (burst > 0) burst--;
        if (dx * dy != 0) speed = (int) Math.round(speed / Math.sqrt(2));
        x = Math.clamp(x + dx * speed, 0, Arena.SIZE - size);
        y = Math.clamp(y + dy * speed, 0, Arena.SIZE - size);
    }

    boolean touches(int cx, int cy, int radius) {
        int dx = x + size / 2 - cx;
        int dy = y + size / 2 - cy;
        return dx * dx + dy * dy <= radius * radius;
    }

    void grow(int amount) {
        int old = size;
        size = Math.min(96, size + amount);
        x = Math.clamp(x - (size - old) / 2, 0, Arena.SIZE - size);
        y = Math.clamp(y - (size - old) / 2, 0, Arena.SIZE - size);
    }

    void draw(Graphics g) {
        g.setColor(color);
        g.fillOval(x, y, size, size);
    }
}
