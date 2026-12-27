package com.gravejack.game;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.SoundPool;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/** Small synthesised tones. Two notes are written to the cache once, then played at different speeds for pitch. */
final class Sfx {
    private static final int RATE = 22050, BASE = 440;
    private static Sfx instance;
    private final SoundPool pool = new SoundPool.Builder().setMaxStreams(8).setAudioAttributes(
            new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).build();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private volatile int soft, sharp, thump;
    boolean muted;

    static Sfx get(Context c) {
        if (instance == null) instance = new Sfx(c.getApplicationContext());
        return instance;
    }

    private Sfx(Context c) {
        muted = new Store(c).flag("muted");
        new Thread(() -> {
            try {
                soft = pool.load(tone(c, "soft.wav", false), 1);
                sharp = pool.load(tone(c, "sharp.wav", true), 1);
                thump = pool.load(wav(c, "thump.wav", thumpWave()), 1);
            } catch (IOException e) {
                Log.w("Sfx", "Playing without sound", e);
            }
        }).start();
    }

    private static String tone(Context c, String name, boolean square) throws IOException {
        double[] out = new double[RATE * 35 / 100];
        for (int i = 0; i < out.length; i++) {
            double p = (double) i * BASE / RATE % 1, wave = square ? (p < 0.5 ? 0.35 : -0.35) : 4 * Math.abs(p - 0.5) - 1;
            out[i] = wave * Math.exp(-7.0 * i / out.length) * Math.min(1, i / 60.0) * 0.43;
        }
        return wav(c, name, out);
    }

    /** One low heartbeat. */
    private static double[] thumpWave() {
        double[] out = new double[RATE * 3 / 10];
        double phase = 0;
        for (int i = 0; i < out.length; i++) {
            double t = (double) i / out.length;
            phase += 2 * Math.PI * (95 - 50 * t) / RATE;
            out[i] = Math.sin(phase) * Math.exp(-5 * t) * Math.min(1, i / 80.0) * 0.95;
        }
        return out;
    }

    private static String wav(Context c, String name, double[] wave) throws IOException {
        int n = wave.length;
        ByteBuffer b = ByteBuffer.allocate(44 + n * 2).order(ByteOrder.LITTLE_ENDIAN);
        b.put("RIFF".getBytes()).putInt(36 + n * 2).put("WAVEfmt ".getBytes()).putInt(16).putShort((short) 1).putShort((short) 1)
                .putInt(RATE).putInt(RATE * 2).putShort((short) 2).putShort((short) 16).put("data".getBytes()).putInt(n * 2);
        for (double v : wave) b.putShort((short) (v * 32000));
        File f = new File(c.getCacheDir(), name);
        try (FileOutputStream out = new FileOutputStream(f)) {
            out.write(b.array());
        }
        return f.getPath();
    }

    void note(double hz) { play(soft, hz); }

    void hit(double hz) { play(sharp, hz); }

    void thump() {
        if (!muted && thump != 0) pool.play(thump, 0.6f, 0.6f, 1, 0, 1);
    }

    void chord(double... notes) {
        for (int i = 0; i < notes.length; i++) {
            double hz = notes[i];
            handler.postDelayed(() -> note(hz), i * 90L);
        }
    }

    private void play(int sound, double hz) {
        if (!muted && sound != 0) pool.play(sound, 0.6f, 0.6f, 1, 0, (float) Math.max(0.5, Math.min(2, hz / BASE)));
    }
}
