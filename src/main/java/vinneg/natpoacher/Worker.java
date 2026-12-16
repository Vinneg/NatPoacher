package vinneg.natpoacher;

import javafx.scene.control.Label;
import javafx.scene.image.ImageView;

import java.awt.event.KeyEvent;
import java.security.NoSuchAlgorithmException;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static java.lang.System.currentTimeMillis;
import static vinneg.natpoacher.Log.log;

public class Worker implements Runnable {

    private static Thread main;
    private static long nextLure = 0;

    private static final int BUFF_DURATION = 600_000;
    private static final int LURE_DURATION = 30_000;
    private static final int BUFF_CAST = 6_000 + 100;

    public final Clicker clicker;
    public final ImageView peep;
    private final Label tar;
    public final MouseCursor mouseCursor;

    public Worker(Clicker clicker, ImageView peep, Label tar) throws NoSuchAlgorithmException {
        this.clicker = clicker;
        this.peep = peep;
        this.tar = tar;

        this.mouseCursor = new MouseCursor();
    }

    @Override
    public void run() {
        clicker.delay(2_000);

        clicker.altZ();

        AtomicInteger noBobber = new AtomicInteger();

        while (!Thread.currentThread().isInterrupted()) {
            if (nextLure < currentTimeMillis()) {
                // lure
                clicker.key(KeyEvent.VK_SEMICOLON);
                clicker.delay(BUFF_CAST);

                nextLure = currentTimeMillis() + BUFF_DURATION + 1_000;

                clicker.delay(1_000);
            }

            // fishing
            if (Thread.currentThread().isInterrupted()) {
                break;
            }

            clicker.altZ();
            clicker.key(KeyEvent.VK_B);

            clicker.key(KeyEvent.VK_QUOTE);
            clicker.delay(1_500);

            // seek for bobber
            Seeker seeker = new Seeker(clicker.screen());
            seeker.fill();
            int attempt = 0;

            Seeker.Mass m = null;
            do {
                if (Thread.currentThread().isInterrupted()) {
                    break;
                }
                m = Optional.of(seeker)
                        .map(Seeker::central)
                        .map(seeker::pull)
                        .map(v -> {
                            v.y += 80;
                            v.x -= 15;
                            return v;
                        }).map(clicker::move)
                        .orElse(null);

                attempt++;
                clicker.delay(25);
            } while (m != null && !mouseCursor.isGear() && attempt < 15);

            if (Thread.currentThread().isInterrupted()) {
                break;
            }

            clicker.altZ();

            if (m == null || attempt >= 15) {
                log("Bobber not found %d times", noBobber.incrementAndGet());

                clicker.delay(500);

                if (noBobber.getPlain() > 35) {
                    log("Bobber not found 25 times in a row. Exit");
                    return;
                }

                continue;
            } else {
                noBobber.set(0);
            }

            // bobber found
            Bobber bobber = new Bobber(clicker, peep, tar);

            log("Bobber found with redness %d", bobber.mass.m);

            long et = currentTimeMillis() + LURE_DURATION;
            boolean bite = false;

            for (long t = 0; t < et && !bite && !Thread.currentThread().isInterrupted(); t = currentTimeMillis()) {
                clicker.delay(25);
                bite = !bobber.still();
            }

            if (Thread.currentThread().isInterrupted()) {
                break;
            }

            if (bite) {
                clicker.click();
            } else {
                log("Bobber not triggered");
            }

            peep.setImage(null);

            if (Thread.currentThread().isInterrupted()) {
                break;
            }

            // clear bags
            clicker.delay(1_000);
            clicker.key(KeyEvent.VK_SLASH);
            clicker.delay(1_000);
        }

        if (!Thread.currentThread().isInterrupted()) {
            clicker.delay(2_000);
            clicker.key(KeyEvent.VK_SLASH);
        }

        log("Fishing finished");
    }

    public static void start(Clicker clicker, ImageView peep, Label tar) throws NoSuchAlgorithmException {
        if (main == null) {
            Worker worker = new Worker(clicker, peep, tar);

            main = new Thread(worker, UUID.randomUUID().toString());
        }

        main.start();
    }

    public static void stop() {
        if (main == null) {
            return;
        }

        try {
            main.interrupt();
            main.join(3 * 60 * 1_000); // ждём до 3 минут
        } catch (InterruptedException ex) {
            throw new RuntimeException(ex);
        } finally {
            main = null;
        }
    }

}
