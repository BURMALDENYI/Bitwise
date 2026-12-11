package com.flacplay.player;

/* JADX INFO: loaded from: /data/data/com.termux/files/home/gd-mod/player2/recovery/extracted/classes.dex */
public class Native {
    public static native void setEnh(int mode);
    /** ReplayGain: линейный множитель громкости (1.0 = без изменений). */
    public static native void setGain(float lin);
    /** Параметры реверба: {on, dry, wet, decay(s), size, damp, predelay(ms), width, lowcut(Hz), highcut(Hz)} */
    public static native void setReverb(float[] p);
  public static native void close(long j);

    public static native long[] info(long j);

    public static native long open(String str);

    public static native long pos(long j);

    public static native int read(long j, byte[] bArr, int i, int i2);

    public static native void seek(long j, long j2);

    public static native void setEq(float[] fArr, boolean z, float f);
    /** Параметрический EQ: полосы {тип, Hz, dB, Q} подряд, до 16 штук; pre — предусиление в dB. */
    public static native void setPeq(float[] bands, boolean on, float pre);

    public static native void setLog(String str);

    public static native int setOut(long j, int i);

    public static native void setSpeed(double d);
    public static native void setPlaybackParams(float speed, float pitch, boolean linked);

    static {
        System.loadLibrary("c++_shared");
        System.loadLibrary("SoundTouch");
        System.loadLibrary("player");
    }
}
