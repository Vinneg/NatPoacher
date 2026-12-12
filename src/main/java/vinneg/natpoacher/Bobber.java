package vinneg.natpoacher;

import javafx.embed.swing.SwingFXUtils;
import javafx.scene.image.ImageView;
import vinneg.natpoacher.Seeker.Mass;

import java.awt.*;
import java.awt.image.BufferedImage;

import static java.awt.Color.BLACK;
import static java.awt.Color.BLUE;
import static vinneg.natpoacher.Log.log;

public class Bobber {

    public static final int SIDE = 2 * Seeker.R + 1;

    public final Clicker clicker;
    public final ImageView peep;

    public final int x;
    public final int y;
    public final Rectangle area;
    public Mass mass;

    public static double ratio = 2;
    public static int threshold = 48;

    public Bobber(Clicker clicker, ImageView peep) {
        this.clicker = clicker;
        this.peep = peep;

        Point cp = MouseInfo.getPointerInfo()
                .getLocation();

        this.x = cp.x;
        this.y = cp.y;

        this.area = new Rectangle(x - Seeker.R, y - Seeker.R, SIDE, SIDE);

        mass = getRedness();
    }

    public boolean test(int rgb) {
        int red = (rgb >> 16) & 0xFF;
        int green = (rgb >> 8) & 0xFF;
        int blue = rgb & 0xFF;

        return red > threshold && red > green * ratio && red > blue * ratio;
    }

    private Mass getRedness() {
        BufferedImage image = clicker.bobber(this);

        int m = 0;
        long xm = 0;
        long ym = 0;

        for (int y = 0; y < SIDE; y++) {
            for (int x = 0; x < SIDE; x++) {
                if (test(image.getRGB(x, y))) {
                    m++;
                    xm += x;
                    ym += y;
                } else {
                    image.setRGB(x, y, BLACK.getRGB());
                }
            }
        }

        Mass cm = new Mass((double) xm / m, (double) ym / m, m);

        image.setRGB((int) cm.x, (int) cm.y, BLUE.getRGB());
        image.setRGB((int) Math.max(0, cm.x - 1), (int) cm.y, BLUE.getRGB());
        image.setRGB((int) Math.min(SIDE - 1, cm.x + 1), (int) cm.y, BLUE.getRGB());
        image.setRGB((int) cm.x, (int) Math.max(0, cm.y - 1), BLUE.getRGB());
        image.setRGB((int) cm.x, (int) Math.min(SIDE - 1, cm.y + 1), BLUE.getRGB());

        peep.setImage(SwingFXUtils.toFXImage(image, null));

        return cm;
    }

    public boolean still() {
        Mass cur = getRedness();

        double r = ((double) cur.m) / mass.m;
        boolean resR = 0.5 <= r && r <= 1.5;
        if (!resR) {
            log("Bobber triggered with redness %f", r);
        }

        double d = cur.dist(mass);
        boolean resD = d < Seeker.R;
        if (!resD) {
            log("Bobber triggered with mass %f", d);
        }

        mass = cur;

        return resR && resD;
    }

}
