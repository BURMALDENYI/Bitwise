package com.flacplay.player;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.media.MediaMetadataRetriever;
import android.util.LruCache;
import android.widget.ImageView;
import java.io.File;
import java.io.RandomAccessFile;
import java.util.Arrays;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class Covers {
  static final Bitmap NONE = Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888);
  static final LruCache<String, Bitmap> cache = new LruCache<String, Bitmap>(24 * 1024 * 1024) {
    protected int sizeOf(String k, Bitmap b) { return b.getByteCount(); }
  };
  static final ExecutorService ex = Executors.newFixedThreadPool(3);

  public static String key(Track t) {
    File p = new File(t.path).getParentFile();
    return (p == null ? "" : p.getPath()) + "|" + t.album;
  }

  static int sample(int w, int h, int px) {
    int s = 1;
    while (w / (s * 2) >= px && h / (s * 2) >= px) s *= 2;
    return s;
  }
  static Bitmap decBytes(byte[] b, int px) {
    try {
      BitmapFactory.Options o = new BitmapFactory.Options();
      o.inJustDecodeBounds = true;
      BitmapFactory.decodeByteArray(b, 0, b.length, o);
      o.inSampleSize = sample(o.outWidth, o.outHeight, px);
      o.inJustDecodeBounds = false;
      return BitmapFactory.decodeByteArray(b, 0, b.length, o);
    } catch (Throwable e) { return null; }
  }
  static Bitmap decFile(File f, int px) {
    try {
      BitmapFactory.Options o = new BitmapFactory.Options();
      o.inJustDecodeBounds = true;
      BitmapFactory.decodeFile(f.getPath(), o);
      o.inSampleSize = sample(o.outWidth, o.outHeight, px);
      o.inJustDecodeBounds = false;
      return BitmapFactory.decodeFile(f.getPath(), o);
    } catch (Throwable e) { return null; }
  }

  static byte[] flacPicture(String path) {
    RandomAccessFile r = null;
    try {
      r = new RandomAccessFile(path, "r");
      byte[] m = new byte[4];
      r.readFully(m);
      if (m[0] != 'f' || m[1] != 'L' || m[2] != 'a' || m[3] != 'C') return null;
      byte[] best = null; int bestType = -1;
      boolean last = false;
      while (!last) {
        int h = r.read();
        if (h < 0) break;
        last = (h & 0x80) != 0;
        int type = h & 0x7F;
        int len = (r.read() << 16) | (r.read() << 8) | r.read();
        long next = r.getFilePointer() + len;
        if (type == 6 && len < 30000000) {
          int pt = r.readInt();
          int ml = r.readInt(); r.skipBytes(ml);
          int dl = r.readInt(); r.skipBytes(dl);
          r.skipBytes(16);
          int dn = r.readInt();
          if (dn > 0 && dn < 30000000) {
            byte[] d = new byte[dn];
            r.readFully(d);
            if (best == null || (pt == 3 && bestType != 3)) { best = d; bestType = pt; }
          }
        }
        r.seek(next);
      }
      return best;
    } catch (Throwable e) { return null; }
    finally { try { if (r != null) r.close(); } catch (Throwable e) {} }
  }

  static boolean isImg(String n) {
    return n.endsWith(".jpg") || n.endsWith(".jpeg") || n.endsWith(".png") || n.endsWith(".webp") || n.endsWith(".bmp");
  }

  static Bitmap fromDir(File dir, int px) {
    File[] fs = dir == null ? null : dir.listFiles();
    if (fs == null) return null;
    Arrays.sort(fs);
    String[] names = {"cover", "folder", "front", "album", "art", "scan", "booklet"};
    for (String nm : names) {
      for (File f : fs) {
        String n = f.getName().toLowerCase();
        if (n.contains(nm) && isImg(n)) { Bitmap b = decFile(f, px); if (b != null) return b; }
      }
    }
    for (File f : fs) {
      if (isImg(f.getName().toLowerCase())) { Bitmap b = decFile(f, px); if (b != null) return b; }
    }
    return null;
  }

  static Bitmap load(Track t, int px) {
    Bitmap b = null;
    byte[] pic = null;
    if (t.path.toLowerCase().endsWith(".flac")) pic = flacPicture(t.path);
    else if (t.path.toLowerCase().endsWith(".wav")) {
      Id3 i3 = Id3.parse(Id3.wavId3(t.path));
      if (i3 != null) pic = i3.pic;
    }
    if (pic == null) {
      MediaMetadataRetriever m = new MediaMetadataRetriever();
      try { m.setDataSource(t.path); pic = m.getEmbeddedPicture(); } catch (Throwable e) {}
      finally { try { m.release(); } catch (Throwable e) {} }
    }
    if (pic != null) b = decBytes(pic, px);
    if (b == null) {
      File dir = new File(t.path).getParentFile();
      b = fromDir(dir, px);
      if (b == null && dir != null) b = fromDir(dir.getParentFile(), px);
    }
    return b == null ? NONE : b;
  }


  /**
   * Квадратная обложка для уведомления / медиа-сессии. Почти квадратные обложки обрезаются по центру,
   * сильно прямоугольные вписываются целиком на тёмном фоне (ничего не режется).
   * Размер не больше px, но и не растягивается выше исходного.
   */
  static Bitmap loadSquare(Track t, int px) {
    Bitmap b = load(t, px);
    if (b == null || b == NONE || b.getWidth() <= 1) return NONE;
    try {
      int w = b.getWidth(), h = b.getHeight();
      float ratio = (float) w / (float) h;
      Bitmap sq;
      if (ratio > 0.85f && ratio < 1.18f) {
        int s = Math.min(w, h);
        sq = Bitmap.createBitmap(b, (w - s) / 2, (h - s) / 2, s, s);
        if (s > px) sq = Bitmap.createScaledBitmap(sq, px, px, true);
      } else {
        int s = Math.min(px, Math.max(w, h));
        sq = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(sq);
        c.drawColor(0xFF121212);
        float k = Math.min((float) s / w, (float) s / h);
        int dw = Math.max(1, Math.round(w * k)), dh = Math.max(1, Math.round(h * k));
        Paint p = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
        c.drawBitmap(Bitmap.createScaledBitmap(b, dw, dh, true), (s - dw) / 2f, (s - dh) / 2f, p);
      }
      return sq;
    } catch (Throwable e) {
      return b;
    }
  }

  public static void async(final Track t, final int px, final ImageView iv) {
    final String k = key(t) + "@" + px;
    iv.setTag(k);
    Bitmap b = cache.get(k);
    if (b != null) { iv.setImageBitmap(b == NONE ? null : b); return; }
    iv.setImageDrawable(null);
    ex.execute(new Runnable() { public void run() {
      final Bitmap r = load(t, px);
      cache.put(k, r);
      iv.post(new Runnable() { public void run() {
        if (k.equals(iv.getTag())) iv.setImageBitmap(r == NONE ? null : r);
      }});
    }});
  }
}
