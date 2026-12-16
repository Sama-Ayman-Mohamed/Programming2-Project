package racing.ui;

import racing.model.RaceEvent;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.LineEvent;
import java.io.ByteArrayOutputStream;
import java.util.EnumMap;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Sound effects WITHOUT any sound files: every sound is generated from math
 * (sine waves and noise) and played with the standard javax.sound API.
 * If the computer has no audio, the game simply continues silently.
 */
public class SoundManager {
    private static final float RATE = 44100f;

    private final Map<RaceEvent, byte[]> sounds = new EnumMap<>(RaceEvent.class);
    private final ExecutorService player = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "sound-player");
        t.setDaemon(true);
        return t;
    });
    private final Random random = new Random();
    private boolean muted;
    private volatile boolean available = true;

    public SoundManager() {
        sounds.put(RaceEvent.COUNT, tone(660, 140, 0.45));
        sounds.put(RaceEvent.GO, tone(1040, 450, 0.5));
        sounds.put(RaceEvent.OBSTACLE, sweep(220, 60, 260, 0.7, true));
        sounds.put(RaceEvent.BOOST, sweep(300, 1100, 350, 0.45, false));
        sounds.put(RaceEvent.OIL, sweep(900, 200, 450, 0.4, false));
        sounds.put(RaceEvent.CAR_HIT, sweep(160, 60, 200, 0.7, false));
        sounds.put(RaceEvent.WALL, sweep(180, 50, 230, 0.8, true));
        sounds.put(RaceEvent.CHECKPOINT, tone(1300, 50, 0.2));
        sounds.put(RaceEvent.LAP, concat(tone(784, 90, 0.5), tone(988, 90, 0.5), tone(1175, 160, 0.5)));
        sounds.put(RaceEvent.WIN, concat(tone(523, 150, 0.5), tone(659, 150, 0.5),
                                         tone(784, 150, 0.5), tone(1047, 450, 0.5)));
    }

    public void play(RaceEvent event) {
        byte[] data = sounds.get(event);
        if (muted || !available || data == null) return;
        try {
            player.submit(() -> {
                try {
                    Clip clip = AudioSystem.getClip();
                    clip.open(new AudioFormat(RATE, 16, 1, true, false), data, 0, data.length);
                    clip.addLineListener(e -> {
                        if (e.getType() == LineEvent.Type.STOP) clip.close();
                    });
                    clip.start();
                } catch (Exception ex) {
                    available = false;   // no audio device: stay silent
                }
            });
        } catch (Exception ignored) { }
    }

    public boolean toggleMute() {
        muted = !muted;
        return muted;
    }

    public boolean isMuted() { return muted; }

    public void shutdown() { player.shutdownNow(); }

    // ---------------------------------------------------------- sound synthesis
    private byte[] tone(double freq, int ms, double volume) {
        return sweep(freq, freq, ms, volume, false);
    }

    /** A sound whose pitch slides from f0 to f1. noise=true makes it a crunchy "crash". */
    private byte[] sweep(double f0, double f1, int ms, double volume, boolean noise) {
        int n = (int) (RATE * ms / 1000.0);
        byte[] data = new byte[n * 2];
        double phase = 0;
        for (int i = 0; i < n; i++) {
            double t = i / (double) n;
            phase += 2 * Math.PI * (f0 + (f1 - f0) * t) / RATE;
            double wave = Math.sin(phase);
            if (noise) wave = 0.6 * (random.nextDouble() * 2 - 1) + 0.4 * wave;
            double envelope = Math.min(1.0, i / 200.0) * (1 - t);   // quick fade in, slow fade out
            short s = (short) (wave * envelope * volume * Short.MAX_VALUE);
            data[2 * i] = (byte) (s & 0xff);          // little endian, 16 bit
            data[2 * i + 1] = (byte) ((s >> 8) & 0xff);
        }
        return data;
    }

    private byte[] concat(byte[]... parts) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        for (byte[] p : parts) out.write(p, 0, p.length);
        return out.toByteArray();
    }
}
