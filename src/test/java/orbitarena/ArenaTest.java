package orbitarena;

import java.io.*;
import java.net.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ArenaTest {
    @Test void boundsDashAndShield() {
        Arena a = new Arena(new Random(1));
        a.food.clear();
        Ball x = a.join(1), y = a.join(2);
        x.x = x.y = y.x = y.y = 0;
        x.grow(16);
        a.step(i -> 0);
        assertEquals(0, x.score);
        x.shield = y.shield = 0;
        a.step(i -> 0);
        assertEquals(10, x.score);
        assertEquals(75, y.shield);
        x.move(21);
        assertEquals(0, x.x);
        assertEquals(0, x.y);
        assertEquals(90, x.cooldown);
    }

    @Test void fullRoomFrame() {
        var a = new Arena(new Random(2));
        for (int i = 1; i <= 32; i++) a.join(i);
        var view = Client.View.decode(a.snapshot());
        assertEquals(32, view.players().size());
        assertEquals(42, view.food().size());
    }

    Client.View until(DataInputStream in, int count) throws IOException {
        for (int i = 0; i < 60; i++) {
            var v = Client.View.decode(in.readUTF());
            if (v.players().size() == count) return v;
        }
        throw new AssertionError("人数未同步");
    }

    @Test void realSockets() throws IOException {
        try (var s = new Server(0, "127.0.0.1")) {
            s.start();
            try (Socket first = new Socket("127.0.0.1", s.port())) {
                first.setSoTimeout(3000);
                var in = new DataInputStream(first.getInputStream());
                int id = in.readInt();
                try (Socket second = new Socket("127.0.0.1", s.port())) {
                    second.setSoTimeout(3000);
                    var peer = new DataInputStream(second.getInputStream());
                    assertNotEquals(id, peer.readInt());
                    var start = until(in, 2);
                    var remote = until(peer, 2);
                    assertEquals(start.tick(), remote.tick());
                    assertEquals(start.food(), remote.food());
                    Ball me = start.players().stream().filter(b -> b.id == id).findFirst().orElseThrow();
                    first.getOutputStream().write(me.x < 350 ? 8 : 4);
                    boolean moved = false;
                    for (int i = 0; i < 25 && !moved; i++) {
                        moved = until(peer, 2).players().stream().anyMatch(b -> b.id == id && b.x != me.x);
                    }
                    assertTrue(moved);
                }
                assertEquals(id, until(in, 1).players().getFirst().id);
            }
        }
    }
}
