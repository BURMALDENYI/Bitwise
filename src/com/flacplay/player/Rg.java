package com.flacplay.player;

import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * ReplayGain: читает REPLAYGAIN_* из тегов (FLAC Vorbis comment, ID3v2 TXXX у MP3/WAV,
 * Vorbis comment у OGG) и считает линейный множитель громкости.
 * mode: 0 — выкл, 1 — по треку, 2 — по альбому (если альбомного тега нет — берётся трековый).
 */
public final class Rg {
  private Rg() {}

  public static final int OFF = 0, TRACK = 1, ALBUM = 2;
  private static final float MAX_LIN = 4.0f; // не больше +12 дБ

  /** Возвращает линейный множитель или 1.0, если тегов нет / режим выключен. Вызывать не из UI-потока. */
  public static float linear(String path, int mode) {
    if (mode == OFF || path == null) return 1.0f;
    try {
      Map<String, String> t = tags(path);
      if (t.isEmpty()) return 1.0f;
      float g = Float.NaN, peak = Float.NaN;
      if (mode == ALBUM) {
        g = num(t.get("replaygain_album_gain"));
        peak = num(t.get("replaygain_album_peak"));
      }
      if (Float.isNaN(g)) {
        g = num(t.get("replaygain_track_gain"));
        peak = num(t.get("replaygain_track_peak"));
      }
      if (Float.isNaN(g)) return 1.0f;
      float lin = (float) Math.pow(10.0, g / 20.0);
      // защита от клиппинга: если знаем пик, не усиливаем выше полной шкалы
      if (!Float.isNaN(peak) && peak > 0.0001f && lin * peak > 1.0f) lin = 1.0f / peak;
      if (lin > MAX_LIN) lin = MAX_LIN;
      if (lin < 0.01f) lin = 0.01f;
      return lin;
    } catch (Throwable e) {
      return 1.0f;
    }
  }

  /** "-6.54 dB", "+3.2", "0.98" → число; NaN, если не разобрать. */
  static float num(String s) {
    if (s == null) return Float.NaN;
    s = s.trim();
    int i = 0, n = s.length();
    while (i < n && " +".indexOf(s.charAt(i)) >= 0) i++;
    int st = i;
    if (i < n && s.charAt(i) == '-') i++;
    while (i < n && (Character.isDigit(s.charAt(i)) || s.charAt(i) == '.' || s.charAt(i) == ',')) i++;
    if (i <= st) return Float.NaN;
    try {
      String v = s.substring(st, i).replace(',', '.');
      return Float.parseFloat(v);
    } catch (Throwable e) {
      return Float.NaN;
    }
  }

  static Map<String, String> tags(String path) {
    String p = path.toLowerCase(Locale.US);
    if (p.endsWith(".flac")) return flac(path);
    if (p.endsWith(".mp3")) return id3(Lyrics.readId3File(path));
    if (p.endsWith(".wav")) return id3(Id3.wavId3(path));
    if (p.endsWith(".ogg") || p.endsWith(".oga")) return ogg(path);
    return new HashMap<String, String>();
  }

  private static int le32(byte[] b, int o) {
    return (b[o] & 0xFF) | ((b[o + 1] & 0xFF) << 8) | ((b[o + 2] & 0xFF) << 16) | ((b[o + 3] & 0xFF) << 24);
  }

  private static void put(Map<String, String> m, String key, String val) {
    String k = key.trim().toLowerCase(Locale.US);
    if (k.startsWith("replaygain_") && !m.containsKey(k)) m.put(k, val);
  }

  /** Разбор блока Vorbis comment (без framing-бита). */
  private static void vorbisComments(byte[] d, int p, int end, Map<String, String> out) {
    if (p + 4 > end) return;
    int vl = le32(d, p);
    p += 4;
    if (vl < 0 || p + vl + 4 > end) return;
    p += vl;
    int cnt = le32(d, p);
    p += 4;
    for (int i = 0; i < cnt && p + 4 <= end; i++) {
      int cl = le32(d, p);
      p += 4;
      if (cl < 0 || p + cl > end) break;
      String kv = new String(d, p, cl, StandardCharsets.UTF_8);
      p += cl;
      int eq = kv.indexOf('=');
      if (eq > 0) put(out, kv.substring(0, eq), kv.substring(eq + 1));
    }
  }

  static Map<String, String> flac(String path) {
    Map<String, String> out = new HashMap<String, String>();
    RandomAccessFile r = null;
    try {
      r = new RandomAccessFile(path, "r");
      byte[] m = new byte[4];
      r.readFully(m);
      if (m[0] != 'f' || m[1] != 'L' || m[2] != 'a' || m[3] != 'C') return out;
      boolean last = false;
      while (!last) {
        int h = r.read();
        if (h < 0) break;
        last = (h & 0x80) != 0;
        int type = h & 0x7F;
        int len = (r.read() << 16) | (r.read() << 8) | r.read();
        long next = r.getFilePointer() + len;
        if (type == 4 && len > 8 && len < 8000000) {
          byte[] d = new byte[len];
          r.readFully(d);
          vorbisComments(d, 0, len, out);
          return out;
        }
        r.seek(next);
      }
    } catch (Throwable e) {
    } finally { try { if (r != null) r.close(); } catch (Throwable e) {} }
    return out;
  }

  static Map<String, String> id3(byte[] d) {
    Map<String, String> out = new HashMap<String, String>();
    try {
      if (d == null || d.length < 10 || d[0] != 'I' || d[1] != 'D' || d[2] != '3') return out;
      int ver = d[3];
      int size = Id3.ss(d, 6);
      int pos = 10, end = Math.min(d.length, 10 + size);
      if ((d[5] & 0x40) != 0 && d.length > 14) pos += ver == 4 ? Id3.ss(d, 10) : Id3.be(d, 10) + 4;
      while (pos + 10 <= end) {
        if (d[pos] == 0) break;
        String id = new String(d, pos, 4, StandardCharsets.ISO_8859_1);
        int fs = ver == 4 ? Id3.ss(d, pos + 4) : Id3.be(d, pos + 4);
        int st = pos + 10;
        if (fs <= 1 || st + fs > end) break;
        if (id.equals("TXXX")) {
          int enc = d[st];
          boolean wide = enc == 1 || enc == 2;
          String cs = enc == 1 ? "UTF-16" : enc == 2 ? "UTF-16BE" : enc == 3 ? "UTF-8" : "ISO-8859-1";
          int p = st + 1, q = p;
          if (wide) { while (q + 1 < st + fs && !(d[q] == 0 && d[q + 1] == 0)) q += 2; }
          else { while (q < st + fs && d[q] != 0) q++; }
          if (q < st + fs) {
            String key = new String(d, p, q - p, cs);
            int vs = q + (wide ? 2 : 1);
            if (vs <= st + fs) {
              String val = new String(d, vs, st + fs - vs, cs);
              int z = val.indexOf('\0');
              if (z >= 0) val = val.substring(0, z);
              put(out, key, val);
            }
          }
        }
        pos = st + fs;
      }
    } catch (Throwable e) {}
    return out;
  }

  /** Vorbis comment в OGG лежит в первых страницах — ищем «REPLAYGAIN_*=» прямо в байтах. */
  static Map<String, String> ogg(String path) {
    Map<String, String> out = new HashMap<String, String>();
    RandomAccessFile r = null;
    try {
      r = new RandomAccessFile(path, "r");
      byte[] b = new byte[(int) Math.min(r.length(), 131072)];
      r.readFully(b);
      String s = new String(b, StandardCharsets.ISO_8859_1);
      String low = s.toLowerCase(Locale.US);
      String[] keys = {"replaygain_track_gain", "replaygain_track_peak", "replaygain_album_gain", "replaygain_album_peak"};
      for (String k : keys) {
        int i = low.indexOf(k + "=");
        if (i < 0) continue;
        int st = i + k.length() + 1, e = st;
        while (e < b.length && b[e] >= 32 && b[e] < 127) e++;
        put(out, k, s.substring(st, e));
      }
    } catch (Throwable e) {
    } finally { try { if (r != null) r.close(); } catch (Throwable e) {} }
    return out;
  }
}
