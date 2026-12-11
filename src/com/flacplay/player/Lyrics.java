package com.flacplay.player;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.RandomAccessFile;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Тексты песен: теги файла (MP3/WAV: ID3v2 USLT, SYLT, TXXX; FLAC: Vorbis comment LYRICS и т.п.)
 * и внешние файлы .lrc / .txt рядом с треком. Поддерживается синхронный текст (LRC).
 */
public class Lyrics {
  public String text = "";
  public boolean synced;
  public long[] times = new long[0];   // мс, только для synced
  public String[] lines = new String[0];

  static final String[] KEYS = {
    "LYRICS", "UNSYNCEDLYRICS", "UNSYNCED LYRICS", "UNSYNCED_LYRICS", "LYRICSTEXT",
    "SYNCEDLYRICS", "SYNCED LYRICS", "LYRICS_SYNCED", "LRC"
  };

  static boolean isKey(String k) {
    String u = k.trim().toUpperCase();
    for (String s : KEYS) if (s.equals(u)) return true;
    return false;
  }

  /** null, если текста нет. Вызывать не из UI-потока. */
  public static Lyrics load(Track t) {
    if (t == null || t.path == null) return null;
    Lyrics emb = null;
    try {
      String p = t.path.toLowerCase();
      String raw = null;
      if (p.endsWith(".flac")) {
        raw = flacLyrics(t.path);
      } else if (p.endsWith(".mp3")) {
        Object[] r = id3Lyrics(readId3File(t.path));
        if (r != null) { raw = (String) r[0]; }
      } else if (p.endsWith(".wav")) {
        Object[] r = id3Lyrics(Id3.wavId3(t.path));
        if (r != null) { raw = (String) r[0]; }
      }
      if (raw != null && raw.trim().length() > 0) emb = fromRaw(raw);
    } catch (Throwable e) {}
    Lyrics ext = null;
    try { ext = external(t.path); } catch (Throwable e) {}
    if (ext != null && ext.synced && (emb == null || !emb.synced)) return ext;
    if (emb != null) return emb;
    return ext;
  }

  // ---------- разбор текста / LRC ----------

  static Lyrics fromRaw(String raw) {
    raw = raw.replace("\r\n", "\n").replace('\r', '\n');
    Lyrics r = new Lyrics();
    final List<Object[]> items = new ArrayList<Object[]>();
    long offset = 0;
    StringBuilder plain = new StringBuilder();
    for (String s : raw.split("\n", -1)) {
      // метки времени в начале строки: [mm:ss.xx][mm:ss.xx]текст
      List<Long> stamps = new ArrayList<Long>();
      int i = 0;
      while (i < s.length() && s.charAt(i) == '[') {
        int b = s.indexOf(']', i);
        if (b < 0) break;
        long ms = stampMs(s.substring(i + 1, b));
        if (ms < 0) break;
        stamps.add(ms);
        i = b + 1;
      }
      if (!stamps.isEmpty()) {
        String body = s.substring(i).replaceAll("<\\d+:\\d+(?:[.:]\\d+)?>", "").trim();
        for (Long ms : stamps) items.add(new Object[]{ms, body});
        continue;
      }
      String tr = s.trim();
      if (tr.startsWith("[") && tr.endsWith("]") && isLrcTag(tr.substring(1, tr.length() - 1))) {
        String in = tr.substring(1, tr.length() - 1);
        if (in.toLowerCase().startsWith("offset:")) {
          try { offset = Long.parseLong(in.substring(7).trim().replace("+", "")); } catch (Throwable e) {}
        }
        continue; // служебный тег LRC
      }
      plain.append(s).append('\n');
    }
    if (items.size() >= 2) {
      final long off = offset;
      Collections.sort(items, new Comparator<Object[]>() {
        public int compare(Object[] x, Object[] y) { return Long.compare((Long) x[0], (Long) y[0]); }
      });
      r.synced = true;
      r.times = new long[items.size()];
      r.lines = new String[items.size()];
      StringBuilder sb = new StringBuilder();
      for (int k = 0; k < items.size(); k++) {
        long tm = (Long) items.get(k)[0] - off;
        r.times[k] = tm < 0 ? 0 : tm;
        r.lines[k] = (String) items.get(k)[1];
        sb.append(r.lines[k]).append('\n');
      }
      r.text = sb.toString().trim();
    } else {
      r.text = plain.toString().trim();
    }
    if (r.text.length() == 0) return null;
    return r;
  }

  static boolean isLrcTag(String in) {
    int c = in.indexOf(':');
    if (c <= 0) return false;
    String k = in.substring(0, c).trim().toLowerCase();
    return k.equals("ar") || k.equals("ti") || k.equals("al") || k.equals("au") || k.equals("by")
        || k.equals("length") || k.equals("offset") || k.equals("re") || k.equals("ve") || k.equals("la");
  }

  /** "mm:ss", "mm:ss.xx", "mm:ss:xx" -> мс, иначе -1. */
  static long stampMs(String s) {
    try {
      int c = s.indexOf(':');
      if (c <= 0) return -1;
      String m = s.substring(0, c);
      String rest = s.substring(c + 1);
      for (int i = 0; i < m.length(); i++) if (!Character.isDigit(m.charAt(i))) return -1;
      long min = Long.parseLong(m);
      long ms = 0;
      int d = -1;
      for (int i = 0; i < rest.length(); i++) { char ch = rest.charAt(i); if (ch == '.' || ch == ':') { d = i; break; } }
      String sec = d < 0 ? rest : rest.substring(0, d);
      if (sec.length() == 0) return -1;
      for (int i = 0; i < sec.length(); i++) if (!Character.isDigit(sec.charAt(i))) return -1;
      long sc = Long.parseLong(sec);
      if (d >= 0) {
        String frac = rest.substring(d + 1);
        if (frac.length() == 0) return -1;
        for (int i = 0; i < frac.length(); i++) if (!Character.isDigit(frac.charAt(i))) return -1;
        if (frac.length() > 3) frac = frac.substring(0, 3);
        long f = Long.parseLong(frac);
        ms = frac.length() == 1 ? f * 100 : frac.length() == 2 ? f * 10 : f;
      }
      return (min * 60 + sc) * 1000 + ms;
    } catch (Throwable e) { return -1; }
  }

  // ---------- внешние файлы ----------

  static Lyrics external(String path) {
    File f = new File(path);
    String name = f.getName();
    int dot = name.lastIndexOf('.');
    String base = dot > 0 ? name.substring(0, dot) : name;
    File dir = f.getParentFile();
    if (dir == null) return null;
    String[] exts = {".lrc", ".LRC", ".txt", ".TXT"};
    for (String e : exts) {
      File lf = new File(dir, base + e);
      if (lf.isFile() && lf.length() < 2000000) {
        byte[] b = Library.readAll(lf);
        if (b == null) continue;
        Lyrics l = fromRaw(decodeAuto(b));
        if (l != null) return l;
      }
    }
    return null;
  }

  /** UTF-8 (с BOM или без), UTF-16 по BOM, иначе cp1251/latin1 по эвристике. */
  static String decodeAuto(byte[] b) {
    try {
      if (b.length >= 3 && (b[0] & 0xFF) == 0xEF && (b[1] & 0xFF) == 0xBB && (b[2] & 0xFF) == 0xBF)
        return new String(b, 3, b.length - 3, StandardCharsets.UTF_8);
      if (b.length >= 2 && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xFE) return new String(b, 2, b.length - 2, "UTF-16LE");
      if (b.length >= 2 && (b[0] & 0xFF) == 0xFE && (b[1] & 0xFF) == 0xFF) return new String(b, 2, b.length - 2, "UTF-16BE");
      if (validUtf8(b)) return new String(b, StandardCharsets.UTF_8);
    } catch (Throwable e) {}
    return legacy(b, 0, b.length);
  }

  static boolean validUtf8(byte[] b) {
    int i = 0, n = b.length;
    while (i < n) {
      int c = b[i] & 0xFF;
      int need = c < 0x80 ? 0 : (c >> 5) == 6 ? 1 : (c >> 4) == 14 ? 2 : (c >> 3) == 30 ? 3 : -1;
      if (need < 0) return false;
      for (int k = 1; k <= need; k++) { if (i + k >= n || (b[i + k] & 0xC0) != 0x80) return false; }
      i += need + 1;
    }
    return true;
  }

  /** Однобайтовая кодировка из старых тегов: часто это cp1251, записанная как "ISO-8859-1". */
  static String legacy(byte[] d, int off, int end) {
    int high = 0, ascii = 0;
    for (int i = off; i < end; i++) {
      int c = d[i] & 0xFF;
      if (c >= 0x80) high++;
      else if ((c >= 'A' && c <= 'Z') || (c >= 'a' && c <= 'z')) ascii++;
    }
    try {
      if (high > 0 && high >= (high + ascii) * 0.35) return new String(d, off, end - off, Charset.forName("windows-1251"));
    } catch (Throwable e) {}
    return new String(d, off, end - off, StandardCharsets.ISO_8859_1);
  }

  // ---------- FLAC (Vorbis comment) ----------

  static String flacLyrics(String path) {
    RandomAccessFile r = null;
    try {
      r = new RandomAccessFile(path, "r");
      byte[] m = new byte[4];
      r.readFully(m);
      if (m[0] == 'I' && m[1] == 'D' && m[2] == '3') return null; // ID3 перед fLaC — не поддерживаем
      if (m[0] != 'f' || m[1] != 'L' || m[2] != 'a' || m[3] != 'C') return null;
      boolean last = false;
      String best = null;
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
          int p = 0;
          int vl = le32(d, p); p += 4 + vl;
          if (vl < 0 || p + 4 > len) { r.seek(next); continue; }
          int cnt = le32(d, p); p += 4;
          for (int i = 0; i < cnt && p + 4 <= len; i++) {
            int cl = le32(d, p); p += 4;
            if (cl < 0 || p + cl > len) break;
            String kv = new String(d, p, cl, StandardCharsets.UTF_8);
            p += cl;
            int eq = kv.indexOf('=');
            if (eq > 0 && isKey(kv.substring(0, eq))) {
              String v = kv.substring(eq + 1);
              if (v.trim().length() > 0) {
                Lyrics l = fromRaw(v);
                if (l != null && l.synced) return v; // синхронный предпочтительнее
                if (best == null) best = v;
              }
            }
          }
        }
        r.seek(next);
      }
      return best;
    } catch (Throwable e) {
      return null;
    } finally { try { if (r != null) r.close(); } catch (Throwable e) {} }
  }

  static int le32(byte[] b, int o) {
    if (o < 0 || o + 4 > b.length) return -1;
    return (b[o] & 0xFF) | ((b[o + 1] & 0xFF) << 8) | ((b[o + 2] & 0xFF) << 16) | ((b[o + 3] & 0xFF) << 24);
  }

  // ---------- ID3v2 (MP3 / WAV) ----------

  static byte[] readId3File(String path) {
    RandomAccessFile r = null;
    try {
      r = new RandomAccessFile(path, "r");
      byte[] h = new byte[10];
      r.readFully(h);
      if (h[0] != 'I' || h[1] != 'D' || h[2] != '3') return null;
      int size = ((h[6] & 0x7F) << 21) | ((h[7] & 0x7F) << 14) | ((h[8] & 0x7F) << 7) | (h[9] & 0x7F);
      if (size <= 0 || size > 16000000) return null;
      byte[] d = new byte[10 + size];
      System.arraycopy(h, 0, d, 0, 10);
      r.readFully(d, 10, size);
      return d;
    } catch (Throwable e) {
      return null;
    } finally { try { if (r != null) r.close(); } catch (Throwable e) {} }
  }

  static int ss(byte[] b, int o) { return ((b[o] & 0x7F) << 21) | ((b[o + 1] & 0x7F) << 14) | ((b[o + 2] & 0x7F) << 7) | (b[o + 3] & 0x7F); }
  static int be32(byte[] b, int o) { return ((b[o] & 0xFF) << 24) | ((b[o + 1] & 0xFF) << 16) | ((b[o + 2] & 0xFF) << 8) | (b[o + 3] & 0xFF); }

  /** Возвращает {String raw} или null. */
  static Object[] id3Lyrics(byte[] d) {
    if (d == null || d.length < 10 || d[0] != 'I' || d[1] != 'D' || d[2] != '3') return null;
    int ver = d[3] & 0xFF;
    int flags = d[5] & 0xFF;
    int size = ss(d, 6);
    int end = Math.min(d.length, 10 + size);
    byte[] body = d;
    int pos = 10;
    if ((flags & 0x80) != 0) { // unsynchronisation на уровне тега
      ByteArrayOutputStream bo = new ByteArrayOutputStream(end);
      for (int i = 0; i < end; i++) {
        bo.write(d[i]);
        if ((d[i] & 0xFF) == 0xFF && i + 1 < end && d[i + 1] == 0) i++;
      }
      body = bo.toByteArray();
      end = body.length;
    }
    if (ver >= 3 && (flags & 0x40) != 0 && end > 14) pos += ver == 4 ? ss(body, 10) : be32(body, 10) + 4;
    String uslt = null, sylt = null, txxx = null;
    String bestSynced = null;
    int idLen = ver == 2 ? 3 : 4, hdr = ver == 2 ? 6 : 10;
    while (pos + hdr <= end) {
      if (body[pos] == 0) break;
      String id = new String(body, pos, idLen, StandardCharsets.ISO_8859_1);
      int fs;
      if (ver == 2) fs = ((body[pos + 3] & 0xFF) << 16) | ((body[pos + 4] & 0xFF) << 8) | (body[pos + 5] & 0xFF);
      else if (ver == 4) fs = ss(body, pos + 4);
      else fs = be32(body, pos + 4);
      int st = pos + hdr;
      if (fs <= 0 || st + fs > end) break;
      if (id.equals("USLT") || id.equals("ULT")) {
        String v = uslt(body, st, st + fs);
        if (v != null && v.trim().length() > 0 && uslt == null) uslt = v;
      } else if (id.equals("SYLT") || id.equals("SLT")) {
        String v = sylt(body, st, st + fs);
        if (v != null && v.length() > 0 && sylt == null) sylt = v;
      } else if (id.equals("TXXX") || id.equals("TXX")) {
        int enc = body[st] & 0xFF;
        int q = st + 1;
        int dz = findTerm(body, q, st + fs, enc);
        if (dz >= 0) {
          String desc = decodeEnc(body, q, dz, enc);
          int vs = dz + termLen(enc);
          if (isKey(desc) && vs < st + fs) {
            String v = decodeEnc(body, vs, st + fs, enc);
            if (v.trim().length() > 0 && txxx == null) txxx = v;
          }
        }
      }
      pos = st + fs;
    }
    // синхронный (SYLT или LRC в USLT) приоритетнее
    if (sylt != null) return new Object[]{sylt};
    if (uslt != null) { Lyrics l = fromRaw(uslt); if (l != null && l.synced) return new Object[]{uslt}; }
    if (txxx != null) { Lyrics l = fromRaw(txxx); if (l != null && l.synced) return new Object[]{txxx}; }
    if (uslt != null) return new Object[]{uslt};
    if (txxx != null) return new Object[]{txxx};
    return null;
  }

  static int termLen(int enc) { return (enc == 1 || enc == 2) ? 2 : 1; }

  /** Позиция терминатора строки в кодировке enc (в диапазоне [from, to)), либо -1. */
  static int findTerm(byte[] b, int from, int to, int enc) {
    if (enc == 1 || enc == 2) {
      for (int i = from; i + 1 < to; i += 2) if (b[i] == 0 && b[i + 1] == 0) return i;
      return -1;
    }
    for (int i = from; i < to; i++) if (b[i] == 0) return i;
    return -1;
  }

  static String decodeEnc(byte[] b, int from, int to, int enc) {
    if (to <= from) return "";
    try {
      switch (enc) {
        case 1: {
          // UTF-16 с BOM; без BOM считаем little-endian как большинство тегов в Windows
          if (to - from >= 2) {
            int b0 = b[from] & 0xFF, b1 = b[from + 1] & 0xFF;
            if (b0 == 0xFF && b1 == 0xFE) return new String(b, from + 2, to - from - 2, "UTF-16LE");
            if (b0 == 0xFE && b1 == 0xFF) return new String(b, from + 2, to - from - 2, "UTF-16BE");
          }
          return new String(b, from, to - from, "UTF-16LE");
        }
        case 2: return new String(b, from, to - from, "UTF-16BE");
        case 3: return new String(b, from, to - from, StandardCharsets.UTF_8);
        default: return legacy(b, from, to);
      }
    } catch (Throwable e) { return ""; }
  }

  static String uslt(byte[] b, int st, int end) {
    if (end - st < 5) return null;
    int enc = b[st] & 0xFF;
    int p = st + 4; // кодировка + язык(3)
    int dz = findTerm(b, p, end, enc);
    if (dz < 0) return null;
    p = dz + termLen(enc);
    String s = decodeEnc(b, p, end, enc);
    int z = s.indexOf('\0');
    if (z >= 0) s = s.substring(0, z);
    return s;
  }

  /** SYLT с таймстампами в миллисекундах -> LRC-текст. */
  static String sylt(byte[] b, int st, int end) {
    if (end - st < 7) return null;
    int enc = b[st] & 0xFF;
    int tsFormat = b[st + 4] & 0xFF;
    if (tsFormat != 2) return null; // 1 = кадры MPEG — не поддерживаем
    int p = st + 6; // enc, lang(3), format, content type
    int dz = findTerm(b, p, end, enc);
    if (dz < 0) return null;
    p = dz + termLen(enc);
    StringBuilder sb = new StringBuilder();
    while (p < end) {
      int z = findTerm(b, p, end, enc);
      if (z < 0 || z + termLen(enc) + 4 > end) break;
      String txt = decodeEnc(b, p, z, enc).replace("\n", "").replace("\r", "");
      int q = z + termLen(enc);
      long ms = ((long) (b[q] & 0xFF) << 24) | ((b[q + 1] & 0xFF) << 16) | ((b[q + 2] & 0xFF) << 8) | (b[q + 3] & 0xFF);
      p = q + 4;
      long sec = ms / 1000;
      sb.append('[').append(sec / 60).append(':').append(sec % 60 < 10 ? "0" : "").append(sec % 60)
        .append('.').append((ms % 1000) / 10 < 10 ? "0" : "").append((ms % 1000) / 10).append(']')
        .append(txt.trim()).append('\n');
    }
    return sb.length() == 0 ? null : sb.toString();
  }

  /** Индекс активной строки для позиции posMs (синхронный текст), -1 если ещё не началось. */
  public int indexAt(long posMs) {
    int idx = -1;
    for (int i = 0; i < times.length; i++) {
      if (times[i] <= posMs) idx = i; else break;
    }
    return idx;
  }
}
