package vinneg.natpoacher;

import javafx.util.Pair;

import java.awt.image.BufferedImage;
import java.awt.image.ColorModel;
import java.awt.image.WritableRaster;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static java.awt.Color.BLACK;
import static vinneg.natpoacher.Log.log;

public class Seeker {

    public static final int R = 15;

    public static double ratio = 2;
    public static int threshold = 60;
    private final List<Pixel> candidates = new LinkedList<>();
    private final BufferedImage image;
    private int cx;
    private int cy;

    public Seeker(BufferedImage image) {
        this.image = image;
    }

    public static double square(double i) {
        return i * i;
    }

    public static double dist(double x, double y) {
        return Math.sqrt(square(x) + square(y));
    }

    public void fill() {
        int width = image.getWidth();
        int height = image.getHeight();

        cx = width / 2;
        cy = height / 2;

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int rgb = image.getRGB(x, y);

                if (test(rgb)) {
                    candidates.add(new Pixel(x, y));
                }
            }
        }

        if (candidates.size() < 5 && threshold > 5) {
            threshold -= 5;
            fill();
        }
    }

    public boolean test(int rgb) {
        int red = (rgb >> 16) & 0xFF;
        int green = (rgb >> 8) & 0xFF;
        int blue = rgb & 0xFF;

//        return red > Seeker.threshold && red > green * Seeker.ratio && red > blue * Seeker.ratio;
        return green > Seeker.threshold && green > red * Seeker.ratio && green > blue * Seeker.ratio;
    }

    public Pixel central() {
        final Mass center = new Mass(cx, cy);
        double max = Double.MAX_VALUE;
        Pixel res = null;

        for (Pixel p : candidates) {
            double cur = center.dist(p);

            if (cur < max) {
                res = p;
                max = cur;
            }
        }

        return res;
    }

    public Mass pull(Pixel central) {
        return pull(new Mass(central));
    }

    public Mass pull(Mass central) {
        Mass cur = new Mass(central);

        for (Pixel p : candidates) {
            if (central.include(p)) {
                cur.add(p);
            }
        }

        cur.shift();

        if (central.dist(cur) > 1) {
            cur = pull(cur);
        }

        candidates.removeAll(cur.bundle);

        return cur;
    }

    public static class Pixel {

        public final int x;
        public final int y;

        public Pixel(int x, int y) {
            this.x = x;
            this.y = y;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;

            if (o instanceof Pixel p) return this.x == p.x && this.y == p.y;

            return false;
        }

    }

    public static class Mass {

        public double x;
        public double y;
        public int m;
        public List<Pixel> bundle = new LinkedList<>();

        public Mass(double x, double y) {
            this.x = x;
            this.y = y;
            this.m = 1;
        }

        public Mass(double x, double y, int m) {
            this.x = x;
            this.y = y;
            this.m = m;
        }

        public Mass(Pixel source) {
            this(source.x, source.y);
        }

        public Mass(Mass source) {
            this(source.x, source.y);
        }

        public Mass add(Pixel p) {
            bundle.add(p);

            return this;
        }

        public boolean include(Pixel p) {
            double dx = x - p.x;
            double dy = y - p.y;

            return -R <= dx && dx <= R && -R <= dy && dy <= R;
        }

        public Mass shift() {
            double tx = 0;
            double ty = 0;

            for (Pixel p : bundle) {
                tx += p.x;
                ty += p.y;
            }

            this.x = tx / bundle.size();
            this.y = ty / bundle.size();

            return this;
        }

        public double dist(Pixel p) {
            return Seeker.dist(x - p.x, y - p.y);
        }

        public double dist(Mass m) {
            return Seeker.dist(x - m.x, y - m.y);
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;

            if (o instanceof Mass mass) return this.x == mass.x && this.y == mass.y;

            return false;
        }

    }

    public static BufferedImage define(BufferedImage img) {
        final double dr = 2;

        int width = img.getWidth();
        int height = img.getHeight();

        Map<Pair<Integer, Integer>, Integer> candidates = new HashMap<>();

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int rgb = img.getRGB(x, y);

                int red = (rgb >> 16) & 0xFF;
                int green = (rgb >> 8) & 0xFF;
                int blue = rgb & 0xFF;

//                if (red > green * dr && red > blue * dr) {
//                    candidates.put(new Pair<>(x, y), rgb);
//                }
                if (green > red * dr && green > blue * dr) {
                    candidates.put(new Pair<>(x, y), rgb);
                }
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

//                    return (int) Math.min((double) rr / rg, (double) rr / rb) - (int) Math.min((double) lr / lg, (double) lr / lb);
                    return (int) Math.min((double) rg / rr, (double) rg / rb) - (int) Math.min((double) lg / lr, (double) lg / lb);
                }).limit(50)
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

//                    return Math.min((double) r / g, (double) r / b);
                    return Math.min((double) g / r, (double) g / b);
                }).min()
                .ifPresent(v -> ratio = v);

        log("Ratio set to %f", ratio);

        filtered.values()
                .stream()
                .mapToInt(v -> (v >> 16) & 0xFF)
                .min()
                .ifPresent(v -> threshold = v);

        log("Threshold set to %d", threshold);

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
