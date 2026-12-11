package com.flacplay.player;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Locale;

/**
 * Чтение и запись тегов прямо в файле: FLAC (Vorbis comment) и MP3 (ID3v2.3 / 2.4).
 * Остальное содержимое файла (обложка, аудио, чужие теги) сохраняется как есть.
 * Запись идёт во временный файл рядом с оригиналом, который потом заменяет его целиком.
 */
public class TagEdit {
  public static class Fields {
    public String title = "", artist = "", albumArtist = "", album = "", genre = "", composer = "", year = "", track = "";

    public Fields copy() {
      Fields f = new Fields();
      f.title = title; f.artist = artist; f.albumArtist = albumArtist; f.album = album;
      f.genre = genre; f.composer = composer; f.year = year; f.track = track;
      return f;
    }
  }

  static final Charset UTF8 = Charset.forName("UTF-8");

  public static boolean supported(String path) {
    String p = path.toLowerCase(Locale.US);
    return p.endsWith(".flac") || p.endsWith(".mp3");
  }

  static boolean isFlac(String path) { return path.toLowerCase(Locale.US).endsWith(".flac"); }

  static String nz(String s) { return s == null ? "" : s.trim(); }

  // =============================================================== чтение

  public static Fields read(File f) throws IOException {
    return isFlac(f.getPath()) ? readFlac(f) : readMp3(f);
  }

  // ---------------------------------------------------------------- FLAC

  static class FlacBlock {
    int type;
    byte[] data;
  }

  /** Читает метаданные FLAC. audioStart[0] — смещение, с которого начинается аудио. */
  static ArrayList<FlacBlock> flacBlocks(RandomAccessFile in, long[] audioStart) throws IOException {
    byte[] mk = new byte[4];
    in.readFully(mk);
    if (mk[0] != 'f' || mk[1] != 'L' || mk[2] != 'a' || mk[3] != 'C') throw new IOException("not flac");
    ArrayList<FlacBlock> out = new ArrayList<FlacBlock>();
    boolean last = false;
    while (!last) {
      int h = in.read();
      if (h < 0) throw new IOException("truncated");
      last = (h & 0x80) != 0;
      int len = (in.read() << 16) | (in.read() << 8) | in.read();
      if (len < 0 || len > 64 * 1024 * 1024) throw new IOException("bad block");
      FlacBlock b = new FlacBlock();
      b.type = h & 0x7F;
      b.data = new byte[len];
      in.readFully(b.data);
      out.add(b);
    }
    audioStart[0] = in.getFilePointer();
    return out;
  }

  static int le32(byte[] b, int o) {
    return (b[o] & 0xFF) | ((b[o + 1] & 0xFF) << 8) | ((b[o + 2] & 0xFF) << 16) | ((b[o + 3] & 0xFF) << 24);
  }

  static void putLe32(ByteArrayOutputStream o, int v) {
    o.write(v & 0xFF); o.write((v >> 8) & 0xFF); o.write((v >> 16) & 0xFF); o.write((v >> 24) & 0xFF);
  }

  /** Vorbis comment: вендор + список "KEY=value". */
  static class Vorbis {
    byte[] vendor = new byte[0];
    ArrayList<String> items = new ArrayList<String>();

    static Vorbis parse(byte[] d) {
      Vorbis v = new Vorbis();
      try {
        int p = 0;
        int vl = le32(d, p); p += 4;
        if (vl < 0 || p + vl > d.length) return v;
        v.vendor = Arrays.copyOfRange(d, p, p + vl); p += vl;
        int n = le32(d, p); p += 4;
        for (int i = 0; i < n && p + 4 <= d.length; i++) {
          int l = le32(d, p); p += 4;
          if (l < 0 || p + l > d.length) break;
          v.items.add(new String(d, p, l, UTF8)); p += l;
        }
      } catch (Throwable e) {}
      return v;
    }

    byte[] build() {
      ByteArrayOutputStream o = new ByteArrayOutputStream();
      putLe32(o, vendor.length);
      o.write(vendor, 0, vendor.length);
      putLe32(o, items.size());
      for (String s : items) {
        byte[] b = s.getBytes(UTF8);
        putLe32(o, b.length);
        o.write(b, 0, b.length);
      }
      return o.toByteArray();
    }

    String get(String... keys) {
      for (String s : items) {
        int eq = s.indexOf('=');
        if (eq <= 0) continue;
        String k = s.substring(0, eq);
        for (String want : keys) if (k.equalsIgnoreCase(want)) return s.substring(eq + 1);
      }
      return "";
    }

    void set(String value, String... keys) {
      for (int i = items.size() - 1; i >= 0; i--) {
        String s = items.get(i);
        int eq = s.indexOf('=');
        if (eq <= 0) continue;
        String k = s.substring(0, eq);
        for (String want : keys) if (k.equalsIgnoreCase(want)) { items.remove(i); break; }
      }
      if (value.length() > 0) items.add(keys[0] + "=" + value);
    }
  }

  static String yearOf(String s) {
    s = nz(s);
    if (s.length() >= 4) {
      String y = s.substring(0, 4);
      boolean ok = true;
      for (int i = 0; i < 4; i++) if (!Character.isDigit(y.charAt(i))) ok = false;
      if (ok) return y;
    }
    return s;
  }

  static String leadNum(String s) {
    s = nz(s);
    int i = 0;
    while (i < s.length() && Character.isDigit(s.charAt(i))) i++;
    return s.substring(0, i);
  }

  static Fields readFlac(File f) throws IOException {
    RandomAccessFile in = new RandomAccessFile(f, "r");
    try {
      ArrayList<FlacBlock> bl = flacBlocks(in, new long[1]);
      Vorbis v = new Vorbis();
      for (FlacBlock b : bl) if (b.type == 4) { v = Vorbis.parse(b.data); break; }
      Fields r = new Fields();
      r.title = nz(v.get("TITLE"));
      r.artist = nz(v.get("ARTIST"));
      r.albumArtist = nz(v.get("ALBUMARTIST", "ALBUM ARTIST"));
      r.album = nz(v.get("ALBUM"));
      r.genre = nz(v.get("GENRE"));
      r.composer = nz(v.get("COMPOSER"));
      r.year = yearOf(v.get("DATE", "YEAR"));
      r.track = leadNum(v.get("TRACKNUMBER"));
      return r;
    } finally { in.close(); }
  }

  // ----------------------------------------------------------------- MP3

  static int ss(byte[] b, int o) { return ((b[o] & 0x7F) << 21) | ((b[o + 1] & 0x7F) << 14) | ((b[o + 2] & 0x7F) << 7) | (b[o + 3] & 0x7F); }
  static int be32(byte[] b, int o) { return ((b[o] & 0xFF) << 24) | ((b[o + 1] & 0xFF) << 16) | ((b[o + 2] & 0xFF) << 8) | (b[o + 3] & 0xFF); }

  static byte[] readHead(File f, int n) throws IOException {
    FileInputStream in = new FileInputStream(f);
    try {
      byte[] b = new byte[n];
      int off = 0;
      while (off < n) { int r = in.read(b, off, n - off); if (r < 0) break; off += r; }
      return off == n ? b : Arrays.copyOf(b, off);
    } finally { in.close(); }
  }

  static Fields readMp3(File f) throws IOException {
    Fields r = new Fields();
    byte[] h = readHead(f, 10);
    if (h.length < 10 || h[0] != 'I' || h[1] != 'D' || h[2] != '3') return r;
    int size = ss(h, 6);
    byte[] all = readHead(f, Math.min((int) f.length(), 10 + size));
    Id3 t = Id3.parse(all);
    if (t == null) return r;
    r.title = t.get("TIT2");
    r.artist = t.get("TPE1");
    r.albumArtist = t.get("TPE2");
    r.album = t.get("TALB");
    r.genre = t.get("TCON");
    r.composer = t.get("TCOM");
    r.year = yearOf(t.get("TYER").length() > 0 ? t.get("TYER") : t.get("TDRC"));
    r.track = leadNum(t.get("TRCK"));
    return r;
  }

  // ============================================================== запись

  /** Записывает изменённые поля. Пустое значение удаляет тег. Не изменённые поля не трогаются. */
  public static void write(File f, Fields before, Fields after) throws IOException {
    File tmp = new File(f.getPath() + ".tagtmp");
    try {
      if (isFlac(f.getPath())) writeFlac(f, tmp, before, after);
      else writeMp3(f, tmp, before, after);
      replace(f, tmp);
    } finally {
      if (tmp.exists()) tmp.delete();
    }
  }

  static void replace(File f, File tmp) throws IOException {
    if (!tmp.renameTo(f)) {
      if (f.exists() && !f.delete()) throw new IOException("cannot replace " + f);
      if (!tmp.renameTo(f)) throw new IOException("cannot rename " + tmp);
    }
  }

  static void copyRest(RandomAccessFile in, long from, FileOutputStream out) throws IOException {
    in.seek(from);
    byte[] buf = new byte[65536];
    int r;
    while ((r = in.read(buf)) > 0) out.write(buf, 0, r);
  }

  static boolean changed(String a, String b) { return !nz(a).equals(nz(b)); }

  static void writeFlac(File f, File tmp, Fields o, Fields n) throws IOException {
    RandomAccessFile in = new RandomAccessFile(f, "r");
    try {
      long[] audio = new long[1];
      ArrayList<FlacBlock> bl = flacBlocks(in, audio);
      Vorbis v = null;
      for (FlacBlock b : bl) if (b.type == 4) { v = Vorbis.parse(b.data); break; }
      if (v == null) { v = new Vorbis(); v.vendor = "Bitwise".getBytes(UTF8); }

      if (changed(o.title, n.title)) v.set(nz(n.title), "TITLE");
      if (changed(o.artist, n.artist)) v.set(nz(n.artist), "ARTIST");
      if (changed(o.albumArtist, n.albumArtist)) v.set(nz(n.albumArtist), "ALBUMARTIST", "ALBUM ARTIST");
      if (changed(o.album, n.album)) v.set(nz(n.album), "ALBUM");
      if (changed(o.genre, n.genre)) v.set(nz(n.genre), "GENRE");
      if (changed(o.composer, n.composer)) v.set(nz(n.composer), "COMPOSER");
      if (changed(o.year, n.year)) v.set(nz(n.year), "DATE", "YEAR");
      if (changed(o.track, n.track)) v.set(nz(n.track), "TRACKNUMBER");

      ArrayList<FlacBlock> out = new ArrayList<FlacBlock>();
      boolean placed = false;
      for (FlacBlock b : bl) {
        if (b.type == 1) continue; // старый padding выбрасываем: размер блока изменился
        if (b.type == 4) {
          if (placed) continue;
          FlacBlock nb = new FlacBlock();
          nb.type = 4; nb.data = v.build();
          out.add(nb);
          placed = true;
        } else out.add(b);
      }
      if (!placed) {
        FlacBlock nb = new FlacBlock();
        nb.type = 4; nb.data = v.build();
        out.add(Math.min(1, out.size()), nb); // сразу после STREAMINFO
      }

      FileOutputStream fo = new FileOutputStream(tmp);
      try {
        fo.write(new byte[]{'f', 'L', 'a', 'C'});
        for (int i = 0; i < out.size(); i++) {
          FlacBlock b = out.get(i);
          int len = b.data.length;
          if (len > 0xFFFFFF) throw new IOException("block too big");
          fo.write((i == out.size() - 1 ? 0x80 : 0) | b.type);
          fo.write((len >> 16) & 0xFF); fo.write((len >> 8) & 0xFF); fo.write(len & 0xFF);
          fo.write(b.data);
        }
        copyRest(in, audio[0], fo);
        fo.flush();
        try { fo.getFD().sync(); } catch (Throwable e) {}
      } finally { fo.close(); }
    } finally { in.close(); }
  }

  // ---- ID3v2

  static byte[] id3Text(String id, String text, int ver) {
    byte[] body;
    if (ver == 4) {
      byte[] t = text.getBytes(UTF8);
      body = new byte[t.length + 1];
      body[0] = 3;
      System.arraycopy(t, 0, body, 1, t.length);
    } else {
      boolean latin = true;
      for (int i = 0; i < text.length(); i++) if (text.charAt(i) > 255) { latin = false; break; }
      if (latin) {
        byte[] t;
        try { t = text.getBytes("ISO-8859-1"); } catch (Throwable e) { t = text.getBytes(); }
        body = new byte[t.length + 1];
        body[0] = 0;
        System.arraycopy(t, 0, body, 1, t.length);
      } else {
        byte[] t;
        try { t = text.getBytes("UTF-16LE"); } catch (Throwable e) { t = text.getBytes(); }
        body = new byte[t.length + 3];
        body[0] = 1; body[1] = (byte) 0xFF; body[2] = (byte) 0xFE;
        System.arraycopy(t, 0, body, 3, t.length);
      }
    }
    byte[] fr = new byte[10 + body.length];
    for (int i = 0; i < 4; i++) fr[i] = (byte) id.charAt(i);
    int sz = body.length;
    if (ver == 4) { fr[4] = (byte) ((sz >> 21) & 0x7F); fr[5] = (byte) ((sz >> 14) & 0x7F); fr[6] = (byte) ((sz >> 7) & 0x7F); fr[7] = (byte) (sz & 0x7F); }
    else { fr[4] = (byte) (sz >> 24); fr[5] = (byte) (sz >> 16); fr[6] = (byte) (sz >> 8); fr[7] = (byte) sz; }
    System.arraycopy(body, 0, fr, 10, body.length);
    return fr;
  }

  static boolean idIn(String id, String... ids) {
    for (String s : ids) if (s.equals(id)) return true;
    return false;
  }

  static void writeMp3(File f, File tmp, Fields o, Fields n) throws IOException {
    byte[] h = readHead(f, 10);
    int ver = 4;
    long audioFrom = 0;
    ArrayList<byte[]> keep = new ArrayList<byte[]>();
    String trckOld = "";

    if (h.length >= 10 && h[0] == 'I' && h[1] == 'D' && h[2] == '3') {
      ver = h[3];
      if (ver != 3 && ver != 4) throw new IOException("unsupported id3 version " + ver);
      if ((h[5] & 0x80) != 0) throw new IOException("unsynchronised tag");
      int size = ss(h, 6);
      boolean footer = ver == 4 && (h[5] & 0x10) != 0;
      audioFrom = 10 + size + (footer ? 10 : 0);
      byte[] d = readHead(f, Math.min((int) Math.min(f.length(), Integer.MAX_VALUE), 10 + size));
      int pos = 10, end = d.length;
      if ((h[5] & 0x40) != 0 && d.length > 14) pos += ver == 4 ? ss(d, 10) : be32(d, 10) + 4;

      boolean yearChanged = changed(o.year, n.year);
      while (pos + 10 <= end) {
        if (d[pos] == 0) break;
        String id = new String(d, pos, 4, Charset.forName("ISO-8859-1"));
        int fs = ver == 4 ? ss(d, pos + 4) : be32(d, pos + 4);
        int st = pos + 10;
        if (fs < 0 || st + fs > end) break;
        boolean drop = false;
        if (id.equals("TIT2") && changed(o.title, n.title)) drop = true;
        else if (id.equals("TPE1") && changed(o.artist, n.artist)) drop = true;
        else if (id.equals("TPE2") && changed(o.albumArtist, n.albumArtist)) drop = true;
        else if (id.equals("TALB") && changed(o.album, n.album)) drop = true;
        else if (id.equals("TCON") && changed(o.genre, n.genre)) drop = true;
        else if (id.equals("TCOM") && changed(o.composer, n.composer)) drop = true;
        else if (id.equals("TRCK")) { trckOld = Id3.dec(d, st, fs); if (changed(o.track, n.track)) drop = true; }
        else if (idIn(id, "TYER", "TDRC") && yearChanged) drop = true;
        if (!drop) keep.add(Arrays.copyOfRange(d, pos, st + fs));
        pos = st + fs;
      }
    }

    ArrayList<byte[]> add = new ArrayList<byte[]>();
    if (changed(o.title, n.title) && nz(n.title).length() > 0) add.add(id3Text("TIT2", nz(n.title), ver));
    if (changed(o.artist, n.artist) && nz(n.artist).length() > 0) add.add(id3Text("TPE1", nz(n.artist), ver));
    if (changed(o.albumArtist, n.albumArtist) && nz(n.albumArtist).length() > 0) add.add(id3Text("TPE2", nz(n.albumArtist), ver));
    if (changed(o.album, n.album) && nz(n.album).length() > 0) add.add(id3Text("TALB", nz(n.album), ver));
    if (changed(o.genre, n.genre) && nz(n.genre).length() > 0) add.add(id3Text("TCON", nz(n.genre), ver));
    if (changed(o.composer, n.composer) && nz(n.composer).length() > 0) add.add(id3Text("TCOM", nz(n.composer), ver));
    if (changed(o.year, n.year) && nz(n.year).length() > 0) add.add(id3Text(ver == 4 ? "TDRC" : "TYER", nz(n.year), ver));
    if (changed(o.track, n.track) && nz(n.track).length() > 0) {
      String total = "";
      int sl = trckOld.indexOf('/');
      if (sl >= 0) total = trckOld.substring(sl); // сохраняем "/12"
      add.add(id3Text("TRCK", nz(n.track) + total, ver));
    }

    int total = 0;
    for (byte[] b : keep) total += b.length;
    for (byte[] b : add) total += b.length;

    RandomAccessFile in = new RandomAccessFile(f, "r");
    try {
      FileOutputStream fo = new FileOutputStream(tmp);
      try {
        byte[] hd = new byte[10];
        hd[0] = 'I'; hd[1] = 'D'; hd[2] = '3'; hd[3] = (byte) ver; hd[4] = 0; hd[5] = 0;
        hd[6] = (byte) ((total >> 21) & 0x7F); hd[7] = (byte) ((total >> 14) & 0x7F);
        hd[8] = (byte) ((total >> 7) & 0x7F); hd[9] = (byte) (total & 0x7F);
        fo.write(hd);
        for (byte[] b : add) fo.write(b);
        for (byte[] b : keep) fo.write(b);
        copyRest(in, audioFrom, fo);
        fo.flush();
        try { fo.getFD().sync(); } catch (Throwable e) {}
      } finally { fo.close(); }
    } finally { in.close(); }
  }
}
