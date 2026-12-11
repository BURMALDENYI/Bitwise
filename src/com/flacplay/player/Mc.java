package com.flacplay.player;

import android.media.MediaCodec;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.util.Log;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.nio.ShortBuffer;
import java.util.Locale;

/**
 * Декодер «остальных» форматов (m4a/aac/ogg/opus) через системный MediaCodec.
 * Нативный движок (jni/player.c) вызывает read/seek/close отсюда через JNI,
 * поэтому все эффекты (EQ, PEQ, реверб, ресемплер soxr, ReplayGain) работают и для этих форматов.
 * Отдаёт чередующийся float PCM.
 */
public final class Mc {
  private static final String TAG = "Mc";

  /** Расширения, которые играем через MediaCodec (flac/wav/mp3 остаются на нативных декодерах). */
  public static boolean handles(String path) {
    if (path == null) return false;
    String p = path.toLowerCase(Locale.US);
    return p.endsWith(".m4a") || p.endsWith(".aac") || p.endsWith(".ogg") || p.endsWith(".opus")
        || p.endsWith(".oga") || p.endsWith(".mka");
  }

  private MediaExtractor ex;
  private MediaCodec codec;
  private final MediaCodec.BufferInfo bi = new MediaCodec.BufferInfo();
  private int sr, ch;
  private long total;
  private boolean inEos, outEos, floatOut;
  private float[] pend = new float[0];
  private int pendOff, pendLen; // в сэмплах (кадр = ch сэмплов)
  private boolean needPts;
  private long skipFrames;      // сколько кадров выбросить после seek, чтобы попасть точно
  private long seekTarget;

  public int sr() { return sr; }
  public int ch() { return ch; }
  public long total() { return total; }

  /** Вызывается из JNI. Возвращает null, если файл не открылся или формат не поддержан. */
  public static Mc open(String path) {
    Mc m = new Mc();
    try {
      if (m.init(path)) return m;
    } catch (Throwable th) {
      Log.w(TAG, "open failed: " + path, th);
    }
    m.close();
    return null;
  }

  private boolean init(String path) throws Exception {
    ex = new MediaExtractor();
    ex.setDataSource(path);
    int idx = -1;
    MediaFormat fmt = null;
    for (int i = 0; i < ex.getTrackCount(); i++) {
      MediaFormat f = ex.getTrackFormat(i);
      String mime = f.getString(MediaFormat.KEY_MIME);
      if (mime != null && mime.startsWith("audio/")) { idx = i; fmt = f; break; }
    }
    if (idx < 0) return false;
    ex.selectTrack(idx);
    String mime = fmt.getString(MediaFormat.KEY_MIME);
    codec = MediaCodec.createDecoderByType(mime);
    codec.configure(fmt, null, null, 0);
    codec.start();
    sr = fmt.containsKey(MediaFormat.KEY_SAMPLE_RATE) ? fmt.getInteger(MediaFormat.KEY_SAMPLE_RATE) : 44100;
    ch = fmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT) ? fmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT) : 2;
    long durUs = fmt.containsKey(MediaFormat.KEY_DURATION) ? fmt.getLong(MediaFormat.KEY_DURATION) : 0;
    // Прогреваем: первый выходной буфер даёт реальные sr/ch (например, HE-AAC удваивает частоту).
    if (!fill()) return false;
    total = durUs > 0 ? durUs * (long) sr / 1000000L : 0;
    return sr > 0 && ch >= 1;
  }

  /** Декодирует ровно столько, чтобы в pend появились данные. false — поток закончился. */
  private boolean fill() {
    int idle = 0;
    while (pendOff >= pendLen) {
      if (outEos) return false;
      if (!inEos) {
        int ii = codec.dequeueInputBuffer(5000);
        if (ii >= 0) {
          ByteBuffer ib = codec.getInputBuffer(ii);
          int n = ib == null ? -1 : ex.readSampleData(ib, 0);
          if (n < 0) {
            codec.queueInputBuffer(ii, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM);
            inEos = true;
          } else {
            codec.queueInputBuffer(ii, 0, n, ex.getSampleTime(), 0);
            ex.advance();
          }
        }
      }
      int oi = codec.dequeueOutputBuffer(bi, 5000);
      if (oi >= 0) {
        idle = 0;
        ByteBuffer ob = codec.getOutputBuffer(oi);
        if (ob != null && bi.size > 0) {
          ob.position(bi.offset);
          ob.limit(bi.offset + bi.size);
          ob.order(ByteOrder.nativeOrder());
          convert(ob, bi.presentationTimeUs);
        }
        boolean eos = (bi.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0;
        codec.releaseOutputBuffer(oi, false);
        if (eos) outEos = true;
      } else if (oi == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
        MediaFormat of = codec.getOutputFormat();
        if (of.containsKey(MediaFormat.KEY_SAMPLE_RATE)) sr = of.getInteger(MediaFormat.KEY_SAMPLE_RATE);
        if (of.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) ch = of.getInteger(MediaFormat.KEY_CHANNEL_COUNT);
        floatOut = of.containsKey("pcm-encoding") && of.getInteger("pcm-encoding") == 4; // ENCODING_PCM_FLOAT
      } else if (++idle > 400) {
        return false; // кодек завис — не крутимся вечно
      }
    }
    return true;
  }

  private void convert(ByteBuffer ob, long ptsUs) {
    int samples;
    float[] dst;
    if (floatOut) {
      FloatBuffer fb = ob.asFloatBuffer();
      samples = fb.remaining();
      dst = ensure(samples);
      fb.get(dst, 0, samples);
    } else {
      ShortBuffer sb = ob.asShortBuffer();
      samples = sb.remaining();
      dst = ensure(samples);
      for (int i = 0; i < samples; i++) dst[i] = sb.get() / 32768f;
    }
    pendOff = 0;
    pendLen = samples - samples % Math.max(1, ch);
    if (needPts) {
      needPts = false;
      long startFrame = ptsUs * (long) sr / 1000000L;
      skipFrames = Math.max(0, seekTarget - startFrame);
    }
    if (skipFrames > 0) {
      long skipSamples = skipFrames * ch;
      int s = (int) Math.min(skipSamples, pendLen);
      pendOff = s;
      skipFrames -= s / Math.max(1, ch);
    }
  }

  private float[] ensure(int n) {
    if (pend.length < n) pend = new float[n];
    return pend;
  }

  /** Заполняет dst кадрами (frames * ch float). Возвращает число реально записанных кадров, 0 — конец. */
  public int read(float[] dst, int frames) {
    int want = frames * ch, w = 0;
    try {
      while (w < want) {
        if (pendOff >= pendLen) {
          if (!fill()) break;
          continue;
        }
        int n = Math.min(want - w, pendLen - pendOff);
        System.arraycopy(pend, pendOff, dst, w, n);
        pendOff += n;
        w += n;
      }
    } catch (Throwable th) {
      Log.w(TAG, "read failed", th);
      return w / Math.max(1, ch);
    }
    return w / Math.max(1, ch);
  }

  public void seek(long frame) {
    try {
      long us = frame * 1000000L / Math.max(1, sr);
      ex.seekTo(us, MediaExtractor.SEEK_TO_PREVIOUS_SYNC);
      codec.flush();
      inEos = false; outEos = false;
      pendOff = pendLen = 0;
      needPts = true; seekTarget = frame; skipFrames = 0;
    } catch (Throwable th) {
      Log.w(TAG, "seek failed", th);
    }
  }

  public void close() {
    try { if (codec != null) { codec.stop(); } } catch (Throwable ignored) {}
    try { if (codec != null) { codec.release(); } } catch (Throwable ignored) {}
    try { if (ex != null) { ex.release(); } } catch (Throwable ignored) {}
    codec = null; ex = null;
  }
}
