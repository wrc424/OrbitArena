package orbitarena;

import java.awt.Point;
import java.util.*;
import java.util.function.IntUnaryOperator;

/** 仅由定时线程持有。每帧先移动，再处理收集、吞并，最后编码。 */
final class Arena {
    static final int SIZE = 720;
    static final int[] COLORS = {0x56E4C0, 0xFFA96F, 0x77B9FF, 0xFF7799, 0xCBA1FF, 0xEE70EF, 0xBCF56B, 0x64F1FF};
    final Map<Integer, Ball> players = new TreeMap<>();
    final List<Point> food = new ArrayList<>();
    final Random random;
    long tick;

    Arena(Random random) {
        this.random = random;
        for (int i = 0; i < 42; i++) food.add(spawn());
    }

    Point spawn() {
        return new Point(6 + random.nextInt(SIZE - 12), 6 + random.nextInt(SIZE - 12));
    }

    Ball join(int id) {
        return players.computeIfAbsent(id, k -> new Ball(k, random.nextInt(SIZE - 32),
                random.nextInt(SIZE - 32), 32, COLORS[(k - 1) % COLORS.length]));
    }

    void step(IntUnaryOperator input) {
        tick++;
        for (Ball b : players.values()) {
            b.move(input.applyAsInt(b.id));
            for (int i = 0; i < food.size(); i++) {
                Point p = food.get(i);
                if (b.touches(p.x, p.y, b.size / 2 + 4)) {
                    b.grow(2);
                    b.score++;
                    food.set(i, spawn());
                }
            }
        }
        for (Ball b : players.values()) {
            for (Ball other : players.values()) {
                if (other.shield > 0 || b.shield > 0 || b.size < other.size + 8) continue;
                if (b.touches(other.x + other.size / 2, other.y + other.size / 2, b.size / 2)) {
                    b.score += 10;
                    b.grow(other.size / 4);
                    other.size = 32;
                    other.x = random.nextInt(SIZE - 32);
                    other.y = random.nextInt(SIZE - 32);
                    other.shield = 75;
                    other.score /= 2;
                    other.burst = other.cooldown = 0;
                }
            }
        }
    }

    String snapshot() {
        StringBuilder s = new StringBuilder().append(tick);
        for (Ball b : players.values()) {
            s.append(':').append(b.id).append('#').append(b.x).append('#').append(b.y)
                    .append('#').append(b.color.getRGB()).append('#').append(b.size)
                    .append('#').append(b.score).append('#').append(b.shield).append('#').append(b.cooldown);
        }
        s.append('|');
        for (Point p : food) s.append(p.x).append('#').append(p.y).append(':');
        return s.toString();
    }
}
