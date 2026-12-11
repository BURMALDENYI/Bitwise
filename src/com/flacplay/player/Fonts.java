package com.flacplay.player;

import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.provider.OpenableColumns;
import android.util.TypedValue;
import android.database.Cursor;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.WeakHashMap;

/**
 * Свой шрифт: пользователь загружает .ttf/.otf и выбирает, где его применять —
 * везде или только в отдельных областях (списки, плеер, диалоги, нижняя панель).
 */
public class Fonts {
  public static final int LIB = 1, PLAYER = 2, DIALOG = 4, NAV = 8, ALL = 15;
  public static final int RQ_FONT = 704;

  static Typeface base;
  static String name = "";
  static int mask = ALL;
  static boolean every = true;
  /** Масштаб текста во всём приложении: 0.8 … 2.0 (1.0 = как задумано). */
  static float scale = 1f;
  static final float SCALE_MIN = 0.8f, SCALE_MAX = 2.0f, SCALE_STEP = 0.05f;
  /** Исходный размер текста каждого TextView: {база, последний применённый}. */
  private static final WeakHashMap<TextView, float[]> sizes = new WeakHashMap<TextView, float[]>();
  /** Исходная фиксированная высота элементов с текстом: {база, последняя применённая}. */
  private static final WeakHashMap<View, int[]> heights = new WeakHashMap<View, int[]>();
  /** Нижняя панель тесная (6 пунктов в ряд), поэтому растёт не больше этого. */
  static final float NAV_MAX = 1.15f;
  static int eff() { return every ? ALL : mask; }
  private static final Typeface[] cache = new Typeface[4];
  private static final ArrayList<Typeface> retired = new ArrayList<Typeface>();
  private static final ArrayList<Watcher> watchers = new ArrayList<Watcher>();
  private static int epoch = 0;

  // ----------------------------------------------------------- хранилище

  static File file(Context c) { return new File(c.getFilesDir(), "custom_font.bin"); }

  static void init(Context c) {
    SharedPreferences p = c.getSharedPreferences("font", 0);
    mask = p.getInt("mask", ALL);
    every = p.getBoolean("every", true);
    scale = clampScale(p.getFloat("scale", 1f));
    name = p.getString("name", "");
    File f = file(c);
    if (f.exists()) {
      try { setBase(Typeface.createFromFile(f)); } catch (Throwable e) { base = null; }
    }
  }

  static void save(Context c) {
    c.getSharedPreferences("font", 0).edit().putInt("mask", mask).putBoolean("every", every).putFloat("scale", scale).putString("name", name).apply();
  }

  private static void setBase(Typeface t) {
    for (int i = 0; i < 4; i++) if (cache[i] != null) { retired.add(cache[i]); cache[i] = null; }
    base = t;
    if (t != null) for (int i = 0; i < 4; i++) cache[i] = Typeface.create(t, i);
  }

  static boolean has() { return base != null; }

  static float clampScale(float v) {
    if (Float.isNaN(v)) return 1f;
    v = Math.max(SCALE_MIN, Math.min(SCALE_MAX, v));
    return Math.round(v / SCALE_STEP) * SCALE_STEP;
  }

  static void setScale(Context c, float v) {
    scale = clampScale(v);
    save(c);
    refreshAll();
  }

  /** Копирует выбранный файл во внутреннее хранилище и проверяет, что шрифт читается. */
  static boolean install(Context c, Uri u) {
    File tmp = new File(c.getFilesDir(), "custom_font.tmp");
    try {
      InputStream in = c.getContentResolver().openInputStream(u);
      if (in == null) return false;
      FileOutputStream os = new FileOutputStream(tmp);
      try {
        byte[] buf = new byte[16384];
        int r;
        long total = 0;
        while ((r = in.read(buf)) > 0) {
          os.write(buf, 0, r);
          total += r;
          if (total > 40L * 1024 * 1024) throw new java.io.IOException("too big");
        }
      } finally {
        os.close();
        in.close();
      }
      Typeface t = Typeface.createFromFile(tmp); // бросит исключение, если это не шрифт
      File dst = file(c);
      if (dst.exists()) dst.delete();
      if (!tmp.renameTo(dst)) return false;
      t = Typeface.createFromFile(dst);
      setBase(t);
      name = displayName(c, u);
      save(c);
      epoch++;
      return true;
    } catch (Throwable e) {
      tmp.delete();
      return false;
    }
  }

  static void clear(Context c) {
    file(c).delete();
    setBase(null);
    name = "";
    save(c);
    epoch++;
  }

  static String displayName(Context c, Uri u) {
    Cursor cur = null;
    try {
      cur = c.getContentResolver().query(u, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null);
      if (cur != null && cur.moveToFirst()) {
        String s = cur.getString(0);
        if (s != null) {
          int d = s.lastIndexOf('.');
          return d > 0 ? s.substring(0, d) : s;
        }
      }
    } catch (Throwable ignored) {
    } finally {
      if (cur != null) cur.close();
    }
    return "Custom";
  }

  // ------------------------------------------------------------ применение

  private static boolean isCustom(Typeface t) {
    if (t == null) return false;
    for (int i = 0; i < 4; i++) if (cache[i] == t) return true;
    return retired.contains(t);
  }

  /** Подгоняет размер текста под выбранный масштаб, не накапливая ошибку. */
  private static void applySize(TextView tv, float scale) {
    if ("nofs".equals(tv.getTag())) return;
    float cur = tv.getTextSize();
    float[] e = sizes.get(tv);
    if (e == null) {
      if (Math.abs(scale - 1f) < 0.001f) return;
      e = new float[]{cur, cur};
      sizes.put(tv, e);
    } else if (Math.abs(cur - e[1]) > 0.5f) {
      e[0] = cur; // приложение само поменяло размер — это новая база
    }
    float target = e[0] * scale;
    if (Math.abs(cur - target) > 0.5f) tv.setTextSize(TypedValue.COMPLEX_UNIT_PX, target);
    e[1] = tv.getTextSize();
  }

  private static boolean hasText(View v) {
    if (v instanceof TextView) return ((TextView) v).getText().length() > 0;
    if (v instanceof ViewGroup) {
      ViewGroup g = (ViewGroup) v;
      for (int i = 0; i < g.getChildCount(); i++) if (hasText(g.getChildAt(i))) return true;
    }
    return false;
  }

  /** Фиксированная высота кнопок/панелей с текстом растёт вместе с текстом, иначе он «уезжает». */
  private static void applyHeight(View v, float scale) {
    if ("nofs".equals(v.getTag())) return;
    if (v.getParent() instanceof android.widget.AdapterView) return;
    ViewGroup.LayoutParams lp = v.getLayoutParams();
    if (lp == null) return;
    int[] e = heights.get(v);
    if (e == null) {
      if (scale <= 1.001f || lp.height <= 0 || !hasText(v)) return;
      e = new int[]{lp.height, lp.height};
      heights.put(v, e);
    } else if (lp.height != e[1]) {
      if (lp.height <= 0) { heights.remove(v); return; }
      e[0] = lp.height; // приложение само поменяло высоту — новая база
    }
    int target = Math.round(e[0] * Math.max(1f, scale));
    if (lp.height != target) {
      lp.height = target;
      v.setLayoutParams(lp);
    }
    e[1] = lp.height;
  }

  private static void walk(View v, boolean on, int scope) {
    float scale = scope == NAV ? Math.min(Fonts.scale, NAV_MAX) : Fonts.scale;
    applyHeight(v, scale);
    if (v instanceof TextView) {
      TextView tv = (TextView) v;
      applySize(tv, scale);
      Typeface cur = tv.getTypeface();
      int style = cur == null ? Typeface.NORMAL : cur.getStyle();
      if (on && base != null) {
        Typeface want = cache[style & 3];
        if (want != null && cur != want) tv.setTypeface(want);
      } else if (isCustom(cur)) {
        tv.setTypeface(Typeface.create(Typeface.DEFAULT, style));
      }
    }
    if (v instanceof ViewGroup) {
      ViewGroup g = (ViewGroup) v;
      for (int i = 0; i < g.getChildCount(); i++) walk(g.getChildAt(i), on, scope);
    }
  }

  private static class Watcher implements ViewTreeObserver.OnGlobalLayoutListener, View.OnAttachStateChangeListener {
    final View root;
    final int scope;
    int seen = -1;
    Watcher(View r, int s) { root = r; scope = s; }

    void update(boolean force) {
      boolean on = base != null && (eff() & scope) != 0;
      if (on || force || seen != epoch || Math.abs(scale - 1f) > 0.001f) {
        seen = epoch;
        walk(root, on, scope);
      }
    }
    @Override public void onGlobalLayout() { update(false); }
    @Override public void onViewAttachedToWindow(View v) {}
    @Override public void onViewDetachedFromWindow(View v) {
      watchers.remove(this);
      try { root.getViewTreeObserver().removeOnGlobalLayoutListener(this); } catch (Throwable ignored) {}
    }
  }

  /** Следит за поддеревом и держит на нём шрифт согласно настройкам области. */
  static void watch(View root, int scope) {
    if (root == null) return;
    Watcher w = new Watcher(root, scope);
    watchers.add(w);
    root.addOnAttachStateChangeListener(w);
    root.getViewTreeObserver().addOnGlobalLayoutListener(w);
    w.update(true);
  }

  /** Принудительно перерисовать все отслеживаемые области (после смены настроек). */
  static void refreshAll() {
    epoch++;
    for (Watcher w : new ArrayList<Watcher>(watchers)) w.update(true);
  }

  // ------------------------------------------------------------- тексты

  static String t(String k) {
    if ("reset".equals(k)) return I18n.x("reset");
    return Tx.t("f_" + k);
  }

  // --------------------------------------------------------------- выбор файла

  static void pick(MainActivity a) {
    try {
      Intent it = new Intent(Intent.ACTION_OPEN_DOCUMENT);
      it.addCategory(Intent.CATEGORY_OPENABLE);
      it.setType("*/*");
      it.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{
          "font/ttf", "font/otf", "font/sfnt", "application/x-font-ttf",
          "application/x-font-otf", "application/font-sfnt", "application/octet-stream"});
      a.startActivityForResult(it, RQ_FONT);
    } catch (Throwable e) {
      Toast.makeText(a, t("bad"), Toast.LENGTH_SHORT).show();
    }
  }

  /** Вызывается из onActivityResult. */
  static void onPicked(MainActivity a, Uri u) {
    if (u != null && install(a, u)) {
      refreshAll();
      Toast.makeText(a, t("done"), Toast.LENGTH_SHORT).show();
    } else {
      Toast.makeText(a, t("bad"), Toast.LENGTH_LONG).show();
    }
    dialog(a);
  }

  // ------------------------------------------------------------------ диалог

  private static android.app.AlertDialog openDlg;

  static void dialog(final MainActivity a) {
    try { if (openDlg != null) openDlg.dismiss(); } catch (Throwable ignored) {}
    final int acc = MainActivity.ACC;
    final Context c = a;
    final int W = LinearLayout.LayoutParams.MATCH_PARENT;
    final int H = LinearLayout.LayoutParams.WRAP_CONTENT;

    ScrollView sv = new ScrollView(a);
    sv.setVerticalScrollBarEnabled(false);
    LinearLayout root = new LinearLayout(a);
    root.setOrientation(LinearLayout.VERTICAL);
    root.setPadding(Fx.dp(c, 18), Fx.dp(c, 4), Fx.dp(c, 18), Fx.dp(c, 6));
    sv.addView(root);

    // ---------- превью
    LinearLayout prev = Fx.card(c);
    prev.addView(Fx.label(c, has() ? name : t("system")));
    final TextView big = new TextView(c);
    big.setText("Aa Bb Яя");
    big.setTextSize(40);
    big.setTextColor(acc);
    big.setGravity(Gravity.CENTER);
    prev.addView(big, new LinearLayout.LayoutParams(W, H));
    TextView sample = new TextView(c);
    sample.setText("Aa Bb \u042F\u044F \u00C9\u00E9 0123 \u266A");
    sample.setTextSize(15);
    sample.setTextColor(Color.WHITE);
    sample.setGravity(Gravity.CENTER);
    prev.addView(sample, new LinearLayout.LayoutParams(W, H));
    root.addView(prev);
    if (has()) {
      big.setTypeface(cache[Typeface.BOLD]);
      sample.setTypeface(cache[Typeface.NORMAL]);
    }

    // ---------- кнопки
    LinearLayout btns = new LinearLayout(c);
    btns.setOrientation(LinearLayout.HORIZONTAL);
    final TextView load = Fx.chip(c, t("load"), true, acc);
    LinearLayout.LayoutParams lp1 = new LinearLayout.LayoutParams(0, H, 1f);
    lp1.setMargins(0, 0, Fx.dp(c, 6), 0);
    btns.addView(load, lp1);
    if (has()) {
      TextView rst = Fx.chip(c, t("reset"), false, acc);
      btns.addView(rst, new LinearLayout.LayoutParams(H, H));
      rst.setOnClickListener(new View.OnClickListener() {
        @Override public void onClick(View v) {
          clear(a);
          refreshAll();
          dialog(a);
        }
      });
    }
    LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(W, H);
    bl.setMargins(0, Fx.dp(c, 12), 0, 0);
    root.addView(btns, bl);
    load.setOnClickListener(new View.OnClickListener() {
      @Override public void onClick(View v) { pick(a); }
    });

    // ---------- размер шрифта
    {
      LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(W, H);
      sl.setMargins(Fx.dp(c, 2), Fx.dp(c, 18), 0, Fx.dp(c, 8));
      final TextView sizeLabel = Fx.label(c, t("size") + " · " + Math.round(scale * 100) + "%");
      root.addView(sizeLabel, sl);

      LinearLayout sc = Fx.card(c);
      TextView hint = new TextView(c);
      hint.setText(t("size_hint"));
      hint.setTextSize(13);
      hint.setTextColor(0xFFB4B4B4);
      sc.addView(hint, new LinearLayout.LayoutParams(W, H));

      // превью не масштабируется общим механизмом — показывает выбранный размер напрямую
      final TextView pv = new TextView(c);
      pv.setTag("nofs");
      pv.setText("Aa Bb \u042F\u044F 0123 \u266A");
      pv.setTextColor(Color.WHITE);
      pv.setSingleLine(true);
      pv.setGravity(Gravity.CENTER);
      pv.setTextSize(16f * scale);
      if (has()) pv.setTypeface(cache[Typeface.NORMAL]);
      LinearLayout.LayoutParams pl = new LinearLayout.LayoutParams(W, Fx.dp(c, 64));
      pl.setMargins(0, Fx.dp(c, 4), 0, 0);
      sc.addView(pv, pl);

      final Fx.Slider sl2 = new Fx.Slider(c, acc).range(SCALE_MIN, SCALE_MAX, SCALE_STEP);
      sl2.setValue(scale);
      sl2.on(new Fx.Slider.Listener() {
        @Override public void onChange(Fx.Slider s, float v, boolean user) {
          sizeLabel.setText(t("size") + " · " + Math.round(v * 100) + "%");
          pv.setTextSize(16f * v);
        }
        @Override public void onStop(Fx.Slider s) { setScale(a, s.getValue()); }
      });
      sc.addView(sl2, new LinearLayout.LayoutParams(W, H));

      if (Math.abs(scale - 1f) > 0.001f) {
        TextView rs = Fx.chip(c, t("reset"), false, acc);
        LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(H, H);
        rl.gravity = Gravity.END;
        rl.setMargins(0, Fx.dp(c, 6), 0, 0);
        sc.addView(rs, rl);
        rs.setOnClickListener(new View.OnClickListener() {
          @Override public void onClick(View v) {
            setScale(a, 1f);
            dialog(a);
          }
        });
      }
      root.addView(sc);
    }

    // ---------- где применять
    if (has()) {
      LinearLayout.LayoutParams ll = new LinearLayout.LayoutParams(W, H);
      ll.setMargins(Fx.dp(c, 2), Fx.dp(c, 18), 0, Fx.dp(c, 8));
      root.addView(Fx.label(c, t("where")), ll);

      final LinearLayout card = Fx.card(c);
      final Switch all = Fx.toggle(c, every, acc);
      card.addView(row(c, t("everywhere"), all, true));

      final int[] bits = {LIB, PLAYER, DIALOG, NAV};
      final String[] keys = {"lib", "player", "dialog", "nav"};
      final LinearLayout sub = new LinearLayout(c);
      sub.setOrientation(LinearLayout.VERTICAL);
      for (int i = 0; i < 4; i++) {
        final int bit = bits[i];
        Switch sw = Fx.toggle(c, (mask & bit) != 0, acc);
        sw.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
          @Override public void onCheckedChanged(CompoundButton b, boolean z) {
            mask = z ? (mask | bit) : (mask & ~bit);
            save(a);
            refreshAll();
          }
        });
        sub.addView(row(c, t(keys[i]), sw, false));
      }
      sub.setVisibility(every ? View.GONE : View.VISIBLE);
      card.addView(sub);
      root.addView(card);

      all.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
        @Override public void onCheckedChanged(CompoundButton b, boolean z) {
          every = z;
          sub.setVisibility(z ? View.GONE : View.VISIBLE);
          save(a);
          refreshAll();
        }
      });
    }

    android.app.AlertDialog dd = new Dlg.Builder(a).setTitle(t("title")).setView(sv)
        .setPositiveButton(Tx.t("ok"), (DialogInterface.OnClickListener) null).create();
    dd.show();
    openDlg = dd;
  }

  private static LinearLayout row(Context c, String text, Switch s, boolean bold) {
    LinearLayout r = new LinearLayout(c);
    r.setOrientation(LinearLayout.HORIZONTAL);
    r.setGravity(Gravity.CENTER_VERTICAL);
    TextView t = new TextView(c);
    t.setText(text);
    t.setTextSize(15);
    t.setTextColor(bold ? Color.WHITE : 0xFFE0E0E0);
    if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
    p.setMargins(0, Fx.dp(c, 6), Fx.dp(c, 8), Fx.dp(c, 6));
    r.addView(t, p);
    r.addView(s);
    return r;
  }
}
