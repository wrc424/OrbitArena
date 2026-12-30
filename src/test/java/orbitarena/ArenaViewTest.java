package orbitarena;

import org.junit.jupiter.api.Test;
import java.awt.image.BufferedImage;
import java.util.Random;
import static org.junit.jupiter.api.Assertions.*;

class ArenaViewTest {
    @Test void rendersStatesWithoutChangingWorld() {
        var a = new Arena(new Random(42));
        var panel = new Client();
        panel.me = 1;
        var image = new BufferedImage(780,576,BufferedImage.TYPE_INT_RGB);
        panel.setSize(780,576);
        var g = image.createGraphics();
        try {
            panel.paint(g);
            for (int i=1; i<=32; i++) {
                a.join(i);
                if (i!=2 && i!=32) continue;
                panel.status = "LIVE";
                String snapshot = a.snapshot();
                panel.view = Client.View.decode(snapshot);
                panel.paint(g);
                panel.paint(g);
                assertEquals(snapshot,a.snapshot());
            }
            int fieldPixel = image.getRGB(310,270);
            panel.status = "OFFLINE";
            panel.paint(g);
            assertNotEquals(fieldPixel,image.getRGB(310,270));
        } finally {
            g.dispose();
        }
    }
}
