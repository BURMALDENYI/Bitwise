package com.flacplay.player;
import android.content.Context;
import android.media.MediaMetadataRetriever;
import android.os.Environment;
import android.util.Log;
import org.json.JSONArray;
import java.io.*;
import java.util.*;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public class Library {
  public interface Progress { void on(int done, int total); }

  static final String TAG = "Library";
  static final int KEY_DISC_NUMBER = 14; // MediaMetadataRetriever.METADATA_KEY_DISC_NUMBER

  /** Читает файл целиком, null если его нет или он не читается. */
  static byte[] readAll(File f) {
    try {
      if (!f.exists()) return null;
      byte[] b = new byte[(int) f.length()];
      FileInputStream in = new FileInputStream(f);
      try {
        int off = 0;
        while (off < b.length) { int r = in.read(b, off, b.length - off); if (r < 0) break; off += r; }
        if (off < b.length) return Arrays.copyOf(b, off);
      } finally { in.close(); }
      return b;
    } catch (Throwable e) { Log.w(TAG, "read failed: " + f, e); return null; }
  }

  /** Запись через временный файл + rename: при сбое старый файл остаётся целым. */
  static void writeAtomic(File f, byte[] data) throws IOException {
    File tmp = new File(f.getPath() + ".tmp");
    FileOutputStream fo = new FileOutputStream(tmp);
    try {
      fo.write(data);
      fo.flush();
      try { fo.getFD().sync(); } catch (Throwable e) {}
    } finally { fo.close(); }
    if (!tmp.renameTo(f)) {
      // на некоторых ФС rename поверх существующего файла не срабатывает
      if (f.exists() && !f.delete()) throw new IOException("cannot replace " + f);
      if (!tmp.renameTo(f)) throw new IOException("cannot rename " + tmp);
    }
  }

  static List<File> roots() {
    List<File> r = new ArrayList<File>();
    Set<String> seen = new HashSet<String>();
    // Весь внутренний накопитель целиком (раньше — только Music/Download/Podcasts)
    add(r, seen, Environment.getExternalStorageDirectory());
    // SD-карты и USB-накопители: корень каждого тома
    File[] vols = new File("/storage").listFiles();
    if (vols != null) {
      for (File v : vols) {
        String n = v.getName();
        if (n.equals("emulated") || n.equals("self")) continue;
        add(r, seen, v);
      }
    }
    return r;
  }

  static void add(List<File> r, Set<String> seen, File f) {
    try {
      if (f == null || !f.isDirectory()) return;
      String k = f.getCanonicalPath();
      if (seen.add(k)) r.add(f);
    } catch (Throwable e) {}
  }

  public static List<Track> load(Context c, Progress pr) {
    File cf = new File(c.getFilesDir(), "lib2.json");
    Map<String, Track> old = new HashMap<String, Track>();
    try {
      byte[] b = readAll(cf);
      if (b != null) {
        JSONArray a = new JSONArray(new String(b, "UTF-8"));
        for (int i = 0; i < a.length(); i++) { Track t = Track.fromJson(a.getJSONObject(i)); old.put(t.path, t); }
      }
    } catch (Throwable e) { Log.w(TAG, "cache parse failed", e); }

    List<File> fl = new ArrayList<File>();
    Set<String> seenFiles = new HashSet<String>();
    for (File root : roots()) walk(root, fl, seenFiles, 0);
    Collections.sort(fl);

    final int n = fl.size();
    List<Track> out = new ArrayList<Track>(n);
    ExecutorService pool = Executors.newFixedThreadPool(3);
    try {
      List<Future<Track>> fut = new ArrayList<Future<Track>>(n);
      for (int i = 0; i < n; i++) {
        final File f = fl.get(i);
        final Track o = old.get(f.getPath());
        if (o != null && o.mtime == f.lastModified() && o.size == f.length() && o.disc >= 0) {
          fut.add(null);
          out.add(o);
        } else {
          fut.add(pool.submit(new Callable<Track>() { public Track call() { return read(f); } }));
          out.add(null);
        }
      }
      for (int i = 0; i < n; i++) {
        Future<Track> ft = fut.get(i);
        if (ft != null) {
          Track t;
          try { t = ft.get(); } catch (Throwable e) { t = null; }
          if (t == null) t = fallback(fl.get(i));
          out.set(i, t);
        }
        if (pr != null && i % 10 == 0) pr.on(i, n);
      }
    } finally { pool.shutdownNow(); }

    for (Track t : out) if (t.disc < 0) t.disc = 0;
    localizeUnknown(out);
    saveRatings(c, out);
    return out;
  }

  static void walk(File d, List<File> out, Set<String> seen, int depth) {
    if (depth > 12) return;
    File[] a = d.listFiles();
    if (a == null) return;
    for (File f : a) if (f.getName().equals(".nomedia")) return; // уважаем .nomedia
    for (File f : a) {
      if (f.isDirectory()) {
        // Android/ — данные и кэши других приложений: пропускаем в корне тома
        if (depth == 0 && f.getName().equals("Android")) continue;
        // Notifications — звуки уведомлений, не музыка
        if (f.getName().equalsIgnoreCase("Notifications")) continue;
        if (!f.getName().startsWith(".")) walk(f, out, seen, depth + 1);
      } else {
        String n = f.getName().toLowerCase();
        if (n.endsWith(".flac") || n.endsWith(".wav") || n.endsWith(".mp3") || Mc.handles(n)) {
          if (seen.add(f.getPath())) out.add(f);
        }
      }
    }
  }

  static String s(MediaMetadataRetriever m, int key) {
    try { String v = m.extractMetadata(key); return v == null ? "" : v.trim(); } catch (Throwable e) { return ""; }
  }
  static int year(String y) {
    for (int i = 0; i + 4 <= y.length(); i++) {
      boolean ok = true;
      for (int j = 0; j < 4; j++) if (!Character.isDigit(y.charAt(i + j))) { ok = false; break; }
      if (ok) return Integer.parseInt(y.substring(i, i + 4));
    }
    return 0;
  }
  static int num(String s) {
    long v = 0; int i = 0;
    while (i < s.length() && Character.isDigit(s.charAt(i)) && v < 100000000L) { v = v * 10 + (s.charAt(i) - '0'); i++; }
    return (int) v;
  }

  static Track fallback(File f) {
    Track t = new Track();
    t.path = f.getPath(); t.mtime = f.lastModified(); t.size = f.length();
    String name = f.getName();
    int dot = name.lastIndexOf('.');
    if (dot > 0) name = name.substring(0, dot);
    t.title = name; t.artist = unkArtist();
    File p = f.getParentFile();
    t.album = p == null ? unkAlbum() : p.getName();
    return t;
  }

  static Track read(File f) {
    Track t = new Track();
    t.path = f.getPath(); t.mtime = f.lastModified(); t.size = f.length();
    String name = f.getName();
    int dot = name.lastIndexOf('.');
    if (dot > 0) name = name.substring(0, dot);
    MediaMetadataRetriever m = new MediaMetadataRetriever();
    try {
      m.setDataSource(f.getPath());
      t.title = s(m, MediaMetadataRetriever.METADATA_KEY_TITLE);
      t.artist = s(m, MediaMetadataRetriever.METADATA_KEY_ARTIST);
      t.albumArtist = s(m, MediaMetadataRetriever.METADATA_KEY_ALBUMARTIST);
      t.album = s(m, MediaMetadataRetriever.METADATA_KEY_ALBUM);
      t.genre = s(m, MediaMetadataRetriever.METADATA_KEY_GENRE);
      t.composer = s(m, MediaMetadataRetriever.METADATA_KEY_COMPOSER);
      String y = s(m, MediaMetadataRetriever.METADATA_KEY_YEAR);
      if (y.length() == 0) y = s(m, MediaMetadataRetriever.METADATA_KEY_DATE);
      t.year = year(y);
      t.no = num(s(m, MediaMetadataRetriever.METADATA_KEY_CD_TRACK_NUMBER));
      t.disc = num(s(m, KEY_DISC_NUMBER));
      t.dur = num(s(m, MediaMetadataRetriever.METADATA_KEY_DURATION));
    } catch (Throwable e) {
      Log.w(TAG, "metadata failed: " + f, e);
    } finally { try { m.release(); } catch (Throwable e) {} }
    if (f.getName().toLowerCase().endsWith(".wav")) {
      try {
        Id3 i3 = Id3.parse(Id3.wavId3(f.getPath()));
        if (i3 != null) {
          if (t.title.length() == 0) t.title = i3.get("TIT2");
          if (t.artist.length() == 0) t.artist = i3.get("TPE1");
          if (t.albumArtist.length() == 0) t.albumArtist = i3.get("TPE2");
          if (t.album.length() == 0) t.album = i3.get("TALB");
          if (t.genre.length() == 0) t.genre = i3.get("TCON");
          if (t.composer.length() == 0) t.composer = i3.get("TCOM");
          if (t.year == 0) t.year = year(i3.get("TYER").length() > 0 ? i3.get("TYER") : i3.get("TDRC"));
          if (t.no == 0) t.no = num(i3.get("TRCK"));
          if (t.disc == 0) t.disc = num(i3.get("TPOS"));
        }
      } catch (Throwable e) {}
    }
    if (t.title.length() == 0) t.title = name;
    if (t.artist.length() == 0) t.artist = t.albumArtist.length() > 0 ? t.albumArtist : unkArtist();
    if (t.album.length() == 0) { File p = f.getParentFile(); t.album = p == null ? unkAlbum() : p.getName(); }
    return t;
  }

  // "Неизвестный исполнитель/альбом" на текущем языке (в режиме тарабарщины остаётся английский)
  static boolean gib() { try { return I18n.idx == I18n.P.length - 1; } catch (Throwable e) { return false; } }
  static String unkArtist() { return gib() ? "Unknown artist" : Tx.t("unknown_artist"); }
  static String unkAlbum() { return gib() ? "Unknown album" : Tx.t("unknown_album"); }

  static boolean isUnk(String s, String key) {
    if (s == null) return false;
    if (s.equals(key.equals("unknown_artist") ? "Unknown artist" : "Unknown album")) return true;
    for (String[] r : Tx.T) {
      if (!r[0].equals(key)) continue;
      for (int i = 1; i < r.length; i++) if (r[i].equals(s)) return true;
    }
    return false;
  }

  /** Заменяет "Unknown artist/album" любого языка на текущий (кэш библиотеки хранит старую строку). */
  public static void localizeUnknown(List<Track> all) {
    if (all == null || gib()) return;
    String a = unkArtist(), b = unkAlbum();
    for (Track t : all) {
      if (isUnk(t.artist, "unknown_artist")) t.artist = a;
      if (isUnk(t.album, "unknown_album")) t.album = b;
    }
  }

  public static void saveRatings(Context c, List<Track> all) {
    try {
      JSONArray a = new JSONArray();
      // копия списка: его могут менять из другого потока
      for (Track t : new ArrayList<Track>(all)) a.put(t.toJson());
      writeAtomic(new File(c.getFilesDir(), "lib2.json"), a.toString().getBytes("UTF-8"));
    } catch (Throwable e) { Log.w(TAG, "save failed", e); }
  }
}
