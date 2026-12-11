package com.flacplay.player;
import android.content.Context;
import android.util.Log;
import org.json.JSONObject;
import java.io.*;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class Plays {
  static Map<String, long[]> data = new HashMap<String, long[]>();
  static String monthKey = "";
  static boolean loaded = false;
  static File file;
  // запись на диск в отдельном потоке, чтобы не тормозить воспроизведение
  static final ExecutorService io = Executors.newSingleThreadExecutor();

  static synchronized void ensure(Context c) {
    if (loaded) return;
    loaded = true;
    file = new File(c.getFilesDir(), "plays.json");
    String curKey = new SimpleDateFormat("yyyy-MM", Locale.US).format(new Date());
    try {
      byte[] b = Library.readAll(file);
      if (b != null) {
        JSONObject o = new JSONObject(new String(b, "UTF-8"));
        monthKey = o.optString("month", curKey);
        JSONObject map = o.optJSONObject("p");
        if (map != null) {
          Iterator<String> it = map.keys();
          while (it.hasNext()) {
            String k = it.next();
            JSONObject v = map.getJSONObject(k);
            data.put(k, new long[]{v.optLong("t", 0), v.optLong("m", 0)});
          }
        }
      }
    } catch (Throwable e) { Log.w("Plays", "load failed", e); }
    if (!monthKey.equals(curKey)) {
      monthKey = curKey;
      for (long[] v : data.values()) v[1] = 0;
    }
  }

  /** Вызывать, когда трек реально прослушан (порог, а не просто старт). */
  public static synchronized void record(Context c, String path) {
    ensure(c);
    long[] v = data.get(path);
    if (v == null) { v = new long[]{0, 0}; data.put(path, v); }
    v[0]++; v[1]++;
    save();
  }

  public static synchronized long total(Context c, String path) {
    ensure(c);
    long[] v = data.get(path);
    return v == null ? 0 : v[0];
  }

  public static synchronized long month(Context c, String path) {
    ensure(c);
    long[] v = data.get(path);
    return v == null ? 0 : v[1];
  }

  // вызывается под synchronized: снимок делаем сразу, пишем уже в фоне
  static void save() {
    final byte[] bytes;
    try {
      JSONObject root = new JSONObject();
      root.put("month", monthKey);
      JSONObject map = new JSONObject();
      for (Map.Entry<String, long[]> e : data.entrySet()) {
        JSONObject o = new JSONObject();
        o.put("t", e.getValue()[0]);
        o.put("m", e.getValue()[1]);
        map.put(e.getKey(), o);
      }
      root.put("p", map);
      bytes = root.toString().getBytes("UTF-8");
    } catch (Throwable e) { Log.w("Plays", "serialize failed", e); return; }
    final File f = file;
    io.execute(new Runnable() { public void run() {
      try { Library.writeAtomic(f, bytes); } catch (Throwable e) { Log.w("Plays", "save failed", e); }
    }});
  }
}
