package vinneg.natpoacher;

import javafx.application.Platform;
import javafx.embed.swing.SwingFXUtils;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Background;
import javafx.scene.layout.BackgroundFill;
import javafx.scene.layout.CornerRadii;
import javafx.scene.paint.Color;
import javafx.util.Pair;
import vinneg.natpoacher.Seeker.Mass;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.awt.image.ColorModel;
import java.awt.image.WritableRaster;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import static java.awt.Color.BLACK;
import static java.awt.Color.BLUE;
import static vinneg.natpoacher.Log.log;

public class Bobber {

    public static final int SIDE = 2 * Seeker.R + 1;

    public final Clicker clicker;
    public final ImageView peep;
    public final Label tar;

    public final int x;
    public final int y;
    public final Rectangle area;
    public Mass mass;

    public static double ratio = 1.7;
    public static int threshold = 60;

    public Bobber(Clicker clicker, ImageView peep, Label tar) {
        this.clicker = clicker;
        this.peep = peep;
        this.tar = tar;

        Point cp = MouseInfo.getPointerInfo()
                .getLocation();

        int cx = cp.x - 2 * Seeker.R;
        int cy = cp.y - 2 * Seeker.R;

        int dim = 4 * Seeker.R + 1;

        BufferedImage image = clicker.rect(new Rectangle(cx, cy, dim, dim));

        double tx = 0;
        double ty = 0;
        int n = 0;

        for (int y = 0; y < dim; y++) {
            for (int x = 0; x < dim; x++) {
                int rgb = image.getRGB(x, y);

                if (test(rgb)) {
                    tx += x;
                    ty += y;
                    n++;
                }
            }
        }

        if (n == 0) {
            x = cp.x;
            y = cp.y;
        } else {
            x = cx + (int) (tx / n);
            y = cy + (int) (ty / n);
        }

        this.area = new Rectangle(x - Seeker.R, y - Seeker.R, SIDE, SIDE);

        define(clicker.rect(this.area));

        Platform.runLater(() -> {
            Optional.of(Bobber.threshold)
                    .map(v -> Color.color((double) v / 256, v / Bobber.ratio / 256, v / Bobber.ratio / 256))
                    .map(v -> new BackgroundFill(v, CornerRadii.EMPTY, null))
                    .map(Background::new)
                    .ifPresent(tar::setBackground);

            tar.setText("%d=T-R=%.2f".formatted(Bobber.threshold, Bobber.ratio));
        });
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

    public static BufferedImage define(BufferedImage img) {
        final double dr = 1.7;

        int width = img.getWidth();
        int height = img.getHeight();

        Map<Pair<Integer, Integer>, Integer> candidates = new HashMap<>();

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int rgb = img.getRGB(x, y);

                int red = (rgb >> 16) & 0xFF;
                int green = (rgb >> 8) & 0xFF;
                int blue = rgb & 0xFF;

                if (red > green * dr && red > blue * dr) {
                    candidates.put(new Pair<>(x, y), rgb);
                }
//                if (green > red * dr && green > blue * dr) {
//                    candidates.put(new Pair<>(x, y), rgb);
//                }
            }
        }

        Map<Pair<Integer, Integer>, Integer> filtered = candidates.entrySet()
                .stream()
                .sorted((le, re) -> {
                    int l = le.getValue();
                    int r = re.getValue();

                    int lr = (l >> 16) & 0xFF;
                    int lg = (l >> 8) & 0xFF;
                    int lb = l & 0xFF;

                    int rr = (r >> 16) & 0xFF;
                    int rg = (r >> 8) & 0xFF;
                    int rb = r & 0xFF;

                    return (int) Math.min((double) rr / rg, (double) rr / rb) - (int) Math.min((double) lr / lg, (double) lr / lb);
//                    return (int) Math.min((double) rg / rr, (double) rg / rb) - (int) Math.min((double) lg / lr, (double) lg / lb);
                }).limit(100)
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));

        ColorModel cm = img.getColorModel();
        WritableRaster raster = img.copyData(null);
        BufferedImage copy = new BufferedImage(cm, raster, cm.isAlphaPremultiplied(), null);

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                if (filtered.get(new Pair<>(x, y)) == null) {
                    copy.setRGB(x, y, BLACK.getRGB());
                }
            }
        }

        filtered.values()
                .stream()
                .mapToDouble(v -> {
                    int r = (v >> 16) & 0xFF;
                    int g = (v >> 8) & 0xFF;
                    int b = v & 0xFF;

                    return Math.min((double) r / g, (double) r / b);
//                    return Math.min((double) g / r, (double) g / b);
                }).min()
                .ifPresent(v -> ratio = v);

//        log("Ratio set to %f", ratio);

        filtered.values()
                .stream()
                .mapToInt(v -> (v >> 16) & 0xFF)
                .min()
                .ifPresent(v -> threshold = v);

//        log("Threshold set to %d", threshold);

        return copy;
    }

    private static String toRGB(List<Integer> source) {
        return source.stream()
                .map(rgb -> {
                    int red = (rgb >> 16) & 0xFF;
                    int green = (rgb >> 8) & 0xFF;
                    int blue = rgb & 0xFF;

                    return "[" + red + " " + green + " " + blue + "]";
                }).collect(Collectors.joining(", "));
    }

}
