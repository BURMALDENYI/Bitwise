package com.flacplay.player;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

public class Id3 {
  Map<String, String> text = new HashMap<String, String>();
  public byte[] pic;
  public String get(String k) { String v = text.get(k); return v == null ? "" : v.trim(); }

  static int ss(byte[] b, int o) { return ((b[o] & 0x7F) << 21) | ((b[o + 1] & 0x7F) << 14) | ((b[o + 2] & 0x7F) << 7) | (b[o + 3] & 0x7F); }
  static int be(byte[] b, int o) { return ((b[o] & 0xFF) << 24) | ((b[o + 1] & 0xFF) << 16) | ((b[o + 2] & 0xFF) << 8) | (b[o + 3] & 0xFF); }

  static String dec(byte[] d, int o, int len) {
    if (len <= 1) return "";
    int enc = d[o];
    String cs = enc == 1 ? "UTF-16" : enc == 2 ? "UTF-16BE" : enc == 3 ? "UTF-8" : "ISO-8859-1";
    try {
      String s = new String(d, o + 1, len - 1, cs);
      int z = s.indexOf('\0');
      return z >= 0 ? s.substring(0, z) : s;
    } catch (Throwable e) { return ""; }
  }

  public static Id3 parse(byte[] d) {
    if (d == null || d.length < 10 || d[0] != 'I' || d[1] != 'D' || d[2] != '3') return null;
    Id3 r = new Id3();
    int ver = d[3];
    int size = ss(d, 6);
    int pos = 10, end = Math.min(d.length, 10 + size);
    if ((d[5] & 0x40) != 0 && d.length > 14) pos += ver == 4 ? ss(d, 10) : be(d, 10) + 4;
    while (pos + 10 <= end) {
      if (d[pos] == 0) break;
      String id = new String(d, pos, 4, StandardCharsets.ISO_8859_1);
      int fs = ver == 4 ? ss(d, pos + 4) : be(d, pos + 4);
      int st = pos + 10;
      if (fs <= 0 || st + fs > end) break;
      if (id.equals("APIC")) {
        int enc = d[st];
        int p = st + 1;
        while (p < st + fs && d[p] != 0) p++;
        p += 2;
        if (enc == 1 || enc == 2) { while (p + 1 < st + fs && !(d[p] == 0 && d[p + 1] == 0)) p += 2; p += 2; }
        else { while (p < st + fs && d[p] != 0) p++; p++; }
        if (p < st + fs && r.pic == null) r.pic = Arrays.copyOfRange(d, p, st + fs);
      } else if (id.charAt(0) == 'T' && !id.equals("TXXX")) {
        r.text.put(id, dec(d, st, fs));
      }
      pos = st + fs;
    }
    return r;
  }

  public static byte[] wavId3(String path) {
    RandomAccessFile r = null;
    try {
      r = new RandomAccessFile(path, "r");
      byte[] h = new byte[12];
      r.readFully(h);
      if (h[0] != 'R' || h[1] != 'I' || h[2] != 'F' || h[3] != 'F') return null;
      long len = r.length();
      while (r.getFilePointer() + 8 <= len) {
        byte[] ci = new byte[4];
        r.readFully(ci);
        long sz = Integer.reverseBytes(r.readInt()) & 0xFFFFFFFFL;
        String id = new String(ci, StandardCharsets.ISO_8859_1);
        if (id.equalsIgnoreCase("id3 ")) {
          if (sz > 30000000L) return null;
          byte[] d = new byte[(int) sz];
          r.readFully(d);
          return d;
        }
        r.seek(r.getFilePointer() + sz + (sz & 1));
      }
    } catch (Throwable e) {
    } finally { try { if (r != null) r.close(); } catch (Throwable e) {} }
    return null;
  }
}
