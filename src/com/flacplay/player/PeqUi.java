package com.flacplay.player;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.net.Uri;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Параметрический эквалайзер: список полос (тип, частота, усиление, Q), импорт AutoEq / Equalizer APO. */
public class PeqUi {
  public static final int RQ_PEQ = 705;
  static final int MAX = 16;
  static final String[] TYPES = {"PK", "LS", "HS", "LP", "HP", "NO"};

  /** Обновляет список полос после импорта файла, пока диалог открыт. */
  static Runnable refreshHook;

  // ------------------------------------------------------------ хранение

  static String serialize(ArrayList<float[]> bands) {
    StringBuilder sb = new StringBuilder();
    for (float[] b : bands) {
      if (sb.length() > 0) sb.append(';');
      sb.append((int) b[0]).append(',').append(b[1]).append(',').append(b[2]).append(',').append(b[3]);
    }
    return sb.toString();
  }

  static ArrayList<float[]> parse(String s) {
    ArrayList<float[]> out = new ArrayList<float[]>();
    if (s == null || s.length() == 0) return out;
    try {
      for (String part : s.split(";")) {
        String[] p = part.split(",");
        if (p.length < 4) continue;
        out.add(new float[]{Integer.parseInt(p[0]), Float.parseFloat(p[1]), Float.parseFloat(p[2]), Float.parseFloat(p[3])});
        if (out.size() >= MAX) break;
      }
    } catch (Throwable e) {}
    return out;
  }

  static float[] flat(ArrayList<float[]> bands) {
    int n = Math.min(MAX, bands.size());
    float[] r = new float[n * 4];
    for (int i = 0; i < n; i++) System.arraycopy(bands.get(i), 0, r, i * 4, 4);
    return r;
  }

  // ------------------------------------------------- импорт AutoEq / APO

  static final Pattern FILTER = Pattern.compile(
      "Filter\\s*\\d*\\s*:\\s*(ON|OFF)\\s+([A-Za-z]+)\\s+Fc\\s+([-\\d.,]+)\\s*Hz(?:\\s+Gain\\s+([-+\\d.,]+)\\s*dB)?(?:\\s+Q\\s+([-\\d.,]+))?",
      Pattern.CASE_INSENSITIVE);
  static final Pattern PREAMP = Pattern.compile("Preamp\\s*:\\s*([-+\\d.,]+)\\s*dB", Pattern.CASE_INSENSITIVE);

  static float num(String s, float def) {
    if (s == null) return def;
    try { return Float.parseFloat(s.replace(',', '.')); } catch (Throwable e) { return def; }
  }

  static int typeOf(String t) {
    t = t.toUpperCase(Locale.US);
    if (t.equals("PK") || t.equals("PEQ")) return 0;
    if (t.equals("LS") || t.equals("LSC")) return 1;
    if (t.equals("HS") || t.equals("HSC")) return 2;
    if (t.equals("LP") || t.equals("LPQ")) return 3;
    if (t.equals("HP") || t.equals("HPQ")) return 4;
    if (t.equals("NO") || t.equals("NOTCH")) return 5;
    return -1;
  }

  /** Разбирает текст Equalizer APO / AutoEq. Возвращает число найденных полос (0 — ничего). */
  static int importText(MainActivity a, String text) {
    if (text == null) return 0;
    ArrayList<float[]> bands = new ArrayList<float[]>();
    Matcher m = FILTER.matcher(text);
    while (m.find() && bands.size() < MAX) {
      if (m.group(1).equalsIgnoreCase("OFF")) continue;
      int t = typeOf(m.group(2));
      if (t < 0) continue;
      float f = num(m.group(3), 1000f);
      float g = num(m.group(4), 0f);
      float q = num(m.group(5), 0.707f);
      bands.add(new float[]{t, f, g, q});
    }
    if (bands.isEmpty()) return 0;
    float pre = 0f;
    Matcher pm = PREAMP.matcher(text);
    if (pm.find()) pre = num(pm.group(1), 0f);
    a.peq.clear();
    a.peq.addAll(bands);
    a.peqPre = pre;
    a.peqOn = true;
    a.eqOn = false;
    a.applyDsp(true);
    return bands.size();
  }

  static void pick(MainActivity a) {
    try {
      Intent it = new Intent(Intent.ACTION_OPEN_DOCUMENT);
      it.addCategory(Intent.CATEGORY_OPENABLE);
      it.setType("*/*");
      a.startActivityForResult(it, RQ_PEQ);
    } catch (Throwable e) {
      Toast.makeText(a, Tx.t("peq_import_fail"), Toast.LENGTH_SHORT).show();
    }
  }

  /** Вызывается из onActivityResult. */
  static void onPicked(MainActivity a, Uri u) {
    String text = null;
    try {
      InputStream in = a.getContentResolver().openInputStream(u);
      if (in != null) {
        try {
          ByteArrayOutputStream bo = new ByteArrayOutputStream();
          byte[] buf = new byte[8192];
          int r;
          while ((r = in.read(buf)) > 0) {
            bo.write(buf, 0, r);
            if (bo.size() > 1024 * 1024) break;
          }
          text = new String(bo.toByteArray(), "UTF-8");
        } finally { in.close(); }
      }
    } catch (Throwable e) {}
    finishImport(a, text);
  }

  static void finishImport(MainActivity a, String text) {
    int n = importText(a, text);
    if (n > 0) {
      Toast.makeText(a, Tx.t("peq_imported") + ": " + n, Toast.LENGTH_SHORT).show();
      if (refreshHook != null) refreshHook.run();
    } else {
      Toast.makeText(a, Tx.t("peq_import_fail"), Toast.LENGTH_LONG).show();
    }
  }

  // ------------------------------------------------- график АЧХ

  /** Коэффициенты RBJ: тот же расчёт, что и в player.c. Возвращает null, если полоса ничего не меняет. */
  static double[] coef(int type, double f, double gdb, double q, double fs) {
    if (f < 10) f = 10;
    if (f > fs * 0.45) return null;
    if (q < 0.05) q = 0.05;
    if (q > 30) q = 30;
    if (type <= 2 && Math.abs(gdb) < 0.01) return null;
    double w0 = 2 * Math.PI * f / fs, cw = Math.cos(w0), sw = Math.sin(w0), al = sw / (2 * q);
    double b0, b1, b2, a0, a1, a2;
    if (type == 0) {
      double A = Math.pow(10, gdb / 40);
      b0 = 1 + al * A; b1 = -2 * cw; b2 = 1 - al * A; a0 = 1 + al / A; a1 = -2 * cw; a2 = 1 - al / A;
    } else if (type == 1 || type == 2) {
      double A = Math.pow(10, gdb / 40), sA = Math.sqrt(A);
      if (type == 1) {
        b0 = A * ((A + 1) - (A - 1) * cw + 2 * sA * al);
        b1 = 2 * A * ((A - 1) - (A + 1) * cw);
        b2 = A * ((A + 1) - (A - 1) * cw - 2 * sA * al);
        a0 = (A + 1) + (A - 1) * cw + 2 * sA * al;
        a1 = -2 * ((A - 1) + (A + 1) * cw);
        a2 = (A + 1) + (A - 1) * cw - 2 * sA * al;
      } else {
        b0 = A * ((A + 1) + (A - 1) * cw + 2 * sA * al);
        b1 = -2 * A * ((A - 1) + (A + 1) * cw);
        b2 = A * ((A + 1) + (A - 1) * cw - 2 * sA * al);
        a0 = (A + 1) - (A - 1) * cw + 2 * sA * al;
        a1 = 2 * ((A - 1) - (A + 1) * cw);
        a2 = (A + 1) - (A - 1) * cw - 2 * sA * al;
      }
    } else if (type == 3) {
      b0 = (1 - cw) / 2; b1 = 1 - cw; b2 = (1 - cw) / 2; a0 = 1 + al; a1 = -2 * cw; a2 = 1 - al;
    } else if (type == 4) {
      b0 = (1 + cw) / 2; b1 = -(1 + cw); b2 = (1 + cw) / 2; a0 = 1 + al; a1 = -2 * cw; a2 = 1 - al;
    } else {
      b0 = 1; b1 = -2 * cw; b2 = 1; a0 = 1 + al; a1 = -2 * cw; a2 = 1 - al;
    }
    return new double[]{b0 / a0, b1 / a0, b2 / a0, a1 / a0, a2 / a0};
  }

  static double magDb(double[] c, double f, double fs) {
    double w = 2 * Math.PI * f / fs;
    double c1 = Math.cos(w), s1 = Math.sin(w), c2 = Math.cos(2 * w), s2 = Math.sin(2 * w);
    double nr = c[0] + c[1] * c1 + c[2] * c2, ni = -(c[1] * s1 + c[2] * s2);
    double dr = 1 + c[3] * c1 + c[4] * c2, di = -(c[3] * s1 + c[4] * s2);
    double n = nr * nr + ni * ni, d = dr * dr + di * di;
    if (d <= 0 || n <= 0) return -120;
    return 10 * Math.log10(n / d);
  }

  static class Curve extends View {
    final MainActivity a;
    final int acc;
    final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    final float dens;

    Curve(Context c, MainActivity a, int acc) {
      super(c);
      this.a = a;
      this.acc = acc;
      dens = c.getResources().getDisplayMetrics().density;
    }

    @Override protected void onDraw(Canvas cv) {
      int w = getWidth(), h = getHeight();
      float l = 30 * dens, r = w - 6 * dens, t = 6 * dens, b = h - 16 * dens;
      final int N = 160;
      double fs = 48000;
      double[] db = new double[N + 1];
      double peak = 6;
      ArrayList<double[]> cs = new ArrayList<double[]>();
      for (float[] bd : a.peq) {
        double[] c = coef((int) bd[0], bd[1], bd[2], bd[3], fs);
        if (c != null) cs.add(c);
      }
      for (int i = 0; i <= N; i++) {
        double f = 20 * Math.pow(1000, i / (double) N);
        double s = a.peqPre;
        for (double[] c : cs) s += magDb(c, f, fs);
        db[i] = s;
        peak = Math.max(peak, Math.abs(s));
      }
      double range = Math.min(30, Math.ceil(peak / 3) * 3);
      p.setStyle(Paint.Style.STROKE);
      p.setStrokeWidth(Math.max(1, dens));
      p.setColor(0x22FFFFFF);
      float y0 = (t + b) / 2;
      cv.drawLine(l, y0, r, y0, p);
      cv.drawLine(l, t, r, t, p);
      cv.drawLine(l, b, r, b, p);
      p.setStyle(Paint.Style.FILL);
      p.setTextSize(9 * dens);
      p.setColor(0xFF8A8A8A);
      p.setTextAlign(Paint.Align.RIGHT);
      cv.drawText("+" + (int) range, l - 4 * dens, t + 8 * dens, p);
      cv.drawText("0", l - 4 * dens, y0 + 3 * dens, p);
      cv.drawText("-" + (int) range, l - 4 * dens, b, p);
      p.setTextAlign(Paint.Align.CENTER);
      int[] marks = {100, 1000, 10000};
      String[] ml = {"100", "1k", "10k"};
      for (int i = 0; i < marks.length; i++) {
        float x = l + (r - l) * (float) (Math.log(marks[i] / 20.0) / Math.log(1000));
        cv.drawText(ml[i], x, h - 3 * dens, p);
      }
      Path path = new Path();
      for (int i = 0; i <= N; i++) {
        float x = l + (r - l) * i / N;
        double v = Math.max(-range, Math.min(range, db[i]));
        float y = (float) (y0 - (v / range) * (y0 - t));
        if (i == 0) path.moveTo(x, y); else path.lineTo(x, y);
      }
      p.setStyle(Paint.Style.STROKE);
      p.setStrokeWidth(2 * dens);
      p.setColor(acc);
      cv.drawPath(path, p);
    }
  }

  // ----------------------------------------------------------- интерфейс

  static LinearLayout.LayoutParams lp(int w, int h, int l, int t, int r, int b) {
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h);
    p.setMargins(l, t, r, b);
    return p;
  }

  static String fmt(float v) {
    String s = String.format(Locale.US, "%.2f", v);
    if (s.indexOf('.') >= 0) {
      while (s.endsWith("0")) s = s.substring(0, s.length() - 1);
      if (s.endsWith(".")) s = s.substring(0, s.length() - 1);
    }
    return s;
  }

  static EditText field(Context c, int acc, String value) {
    EditText e = Fx.field(c, acc);
    e.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL | InputType.TYPE_NUMBER_FLAG_SIGNED);
    e.setText(value);
    e.setGravity(Gravity.CENTER);
    return e;
  }

  interface FloatCb { void on(float v); }

  static void watch(EditText e, final FloatCb cb) {
    e.addTextChangedListener(new TextWatcher() {
      @Override public void beforeTextChanged(CharSequence s, int i, int j, int k) {}
      @Override public void onTextChanged(CharSequence s, int i, int j, int k) {}
      @Override public void afterTextChanged(Editable s) {
        String t = s.toString().trim();
        if (t.length() == 0 || t.equals("-") || t.equals(".") || t.equals("-.")) return;
        try { cb.on(Float.parseFloat(t)); } catch (Throwable ignored) {}
      }
    });
  }

  static LinearLayout labeled(Context c, String label, EditText e) {
    LinearLayout l = new LinearLayout(c);
    l.setOrientation(LinearLayout.VERTICAL);
    TextView t = new TextView(c);
    t.setText(label);
    t.setTextSize(11);
    t.setTextColor(0xFF9A9A9A);
    t.setSingleLine(true);
    l.addView(t, lp(-2, -2, Fx.dp(c, 4), 0, 0, Fx.dp(c, 2)));
    l.addView(e, lp(-1, -2, 0, 0, 0, 0));
    return l;
  }

  /** Блок параметрического эквалайзера. sw[0] — переключатель графического EQ, sw[1] заполняется здесь. */
  static LinearLayout build(final MainActivity a, final int acc, final Switch[] sw) {
    final Context c = a;
    final int W = -1, H = -2;
    final LinearLayout box = new LinearLayout(c);
    box.setOrientation(LinearLayout.VERTICAL);

    // ---------- вкл/выкл
    LinearLayout head = new LinearLayout(c);
    head.setGravity(Gravity.CENTER_VERTICAL);
    TextView ht = new TextView(c);
    ht.setText(Tx.t("peq_param"));
    ht.setTextSize(16);
    ht.setTypeface(Typeface.DEFAULT_BOLD);
    ht.setTextColor(Color.WHITE);
    head.addView(ht, new LinearLayout.LayoutParams(0, H, 1f));
    final Switch on = Fx.toggle(c, a.peqOn, acc);
    sw[1] = on;
    head.addView(on);
    box.addView(head, lp(W, H, Fx.dp(c, 2), Fx.dp(c, 2), Fx.dp(c, 2), Fx.dp(c, 8)));

    // ---------- график
    LinearLayout gc = Fx.card(c);
    gc.setPadding(Fx.dp(c, 8), Fx.dp(c, 8), Fx.dp(c, 8), Fx.dp(c, 4));
    final Curve curve = new Curve(c, a, acc);
    curve.setAlpha(a.peqOn ? 1f : 0.45f);
    gc.addView(curve, lp(W, Fx.dp(c, 150), 0, 0, 0, 0));
    box.addView(gc, lp(W, H, 0, 0, 0, 0));

    on.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
      @Override public void onCheckedChanged(CompoundButton b, boolean z) {
        a.peqOn = z;
        if (z) {
          a.eqOn = false;
          if (sw[0] != null && sw[0].isChecked()) sw[0].setChecked(false);
        }
        curve.setAlpha(z ? 1f : 0.45f);
        a.applyDsp(true);
      }
    });

    // ---------- предусиление
    LinearLayout pre = new LinearLayout(c);
    pre.setGravity(Gravity.CENTER_VERTICAL);
    TextView pt = new TextView(c);
    pt.setText(Tx.t("peq_preamp") + ", dB");
    pt.setTextSize(15);
    pt.setTextColor(Color.WHITE);
    pre.addView(pt, new LinearLayout.LayoutParams(0, H, 1f));
    final EditText preEt = field(c, acc, fmt(a.peqPre));
    pre.addView(preEt, new LinearLayout.LayoutParams(Fx.dp(c, 96), H));
    box.addView(pre, lp(W, H, Fx.dp(c, 2), Fx.dp(c, 12), Fx.dp(c, 2), Fx.dp(c, 4)));
    watch(preEt, new FloatCb() {
      @Override public void on(float v) {
        a.peqPre = Math.max(-30f, Math.min(12f, v));
        curve.invalidate();
        a.applyDsp(true);
      }
    });

    // ---------- полосы
    final LinearLayout list = new LinearLayout(c);
    list.setOrientation(LinearLayout.VERTICAL);
    box.addView(list, lp(W, H, 0, 0, 0, 0));

    final Runnable[] rebuild = new Runnable[1];
    rebuild[0] = new Runnable() {
      @Override public void run() {
        list.removeAllViews();
        preEt.setText(fmt(a.peqPre));
        for (int i = 0; i < a.peq.size(); i++) {
          final float[] band = a.peq.get(i);
          LinearLayout card = Fx.card(c);
          card.setPadding(Fx.dp(c, 12), Fx.dp(c, 10), Fx.dp(c, 12), Fx.dp(c, 10));

          // тип + удалить
          FitRow tr = new FitRow(c);
          final TextView[] chips = new TextView[TYPES.length];
          TextView num = new TextView(c);
          num.setText(String.valueOf(i + 1));
          num.setTextSize(13);
          num.setTypeface(Typeface.DEFAULT_BOLD);
          num.setTextColor(acc);
          num.setGravity(Gravity.CENTER);
          num.setPadding(Fx.dp(c, 4), 0, Fx.dp(c, 10), 0);
          tr.addView(num, new LinearLayout.LayoutParams(-2, -2));

          final EditText gainEt = field(c, acc, fmt(band[2]));
          final int[] cur = {(int) band[0]};
          for (int k = 0; k < TYPES.length; k++) {
            final int type = k;
            TextView ch = Fx.chip(c, TYPES[k], k == cur[0], acc);
            ch.setPadding(Fx.dp(c, 9), Fx.dp(c, 7), Fx.dp(c, 9), Fx.dp(c, 7));
            chips[k] = ch;
            ch.setOnClickListener(new View.OnClickListener() {
              @Override public void onClick(View v) {
                cur[0] = type;
                band[0] = type;
                for (int q = 0; q < chips.length; q++) Fx.styleChip(chips[q], q == type, acc);
                boolean g = type <= 2;
                gainEt.setEnabled(g);
                gainEt.setAlpha(g ? 1f : 0.35f);
                curve.invalidate();
                a.applyDsp(true);
              }
            });
            tr.addView(ch, lp(-2, -2, 0, 0, Fx.dp(c, 4), 0));
          }
          final int idx = i;
          TextView del = Fx.chip(c, "\u2715", false, acc);
          del.setPadding(Fx.dp(c, 10), Fx.dp(c, 7), Fx.dp(c, 10), Fx.dp(c, 7));
          del.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
              if (idx < a.peq.size()) a.peq.remove(idx);
              a.applyDsp(true);
              rebuild[0].run();
            }
          });
          tr.addView(del, lp(-2, -2, Fx.dp(c, 4), 0, 0, 0));
          card.addView(tr, lp(W, H, 0, 0, 0, Fx.dp(c, 8)));

          // частота / усиление / Q
          LinearLayout fr = new LinearLayout(c);
          EditText fEt = field(c, acc, fmt(band[1]));
          EditText qEt = field(c, acc, fmt(band[3]));
          boolean g = band[0] <= 2;
          gainEt.setEnabled(g);
          gainEt.setAlpha(g ? 1f : 0.35f);
          fr.addView(labeled(c, Tx.t("peq_freq") + ", Hz", fEt), lp(0, H, 0, 0, Fx.dp(c, 6), 0));
          fr.addView(labeled(c, Tx.t("peq_gain") + ", dB", gainEt), lp(0, H, 0, 0, Fx.dp(c, 6), 0));
          fr.addView(labeled(c, "Q", qEt), lp(0, H, 0, 0, 0, 0));
          for (int k = 0; k < 3; k++) ((LinearLayout.LayoutParams) fr.getChildAt(k).getLayoutParams()).weight = 1f;
          card.addView(fr, lp(W, H, 0, 0, 0, 0));

          watch(fEt, new FloatCb() { @Override public void on(float v) {
            band[1] = Math.max(10f, Math.min(22000f, v)); curve.invalidate(); a.applyDsp(true); } });
          watch(gainEt, new FloatCb() { @Override public void on(float v) {
            band[2] = Math.max(-30f, Math.min(30f, v)); curve.invalidate(); a.applyDsp(true); } });
          watch(qEt, new FloatCb() { @Override public void on(float v) {
            band[3] = Math.max(0.05f, Math.min(30f, v)); curve.invalidate(); a.applyDsp(true); } });

          list.addView(card, lp(W, H, 0, Fx.dp(c, 8), 0, 0));
        }
        curve.invalidate();
      }
    };
    rebuild[0].run();
    refreshHook = new Runnable() {
      @Override public void run() {
        on.setChecked(a.peqOn);
        if (sw[0] != null && a.peqOn && sw[0].isChecked()) sw[0].setChecked(false);
        curve.setAlpha(a.peqOn ? 1f : 0.45f);
        rebuild[0].run();
      }
    };

    // ---------- кнопки
    FitRow br = new FitRow(c);
    TextView add = Fx.chip(c, "+ " + Tx.t("peq_add"), true, acc);
    TextView imp = Fx.chip(c, Tx.t("peq_import"), false, acc);
    TextView paste = Fx.chip(c, Tx.t("peq_paste"), false, acc);
    TextView rst = Fx.chip(c, I18n.x("reset"), false, acc);
    br.addView(add, lp(-2, -2, 0, 0, Fx.dp(c, 6), 0));
    br.addView(imp, lp(-2, -2, 0, 0, Fx.dp(c, 6), 0));
    br.addView(paste, lp(-2, -2, 0, 0, Fx.dp(c, 6), 0));
    br.addView(rst, lp(-2, -2, 0, 0, 0, 0));
    box.addView(br, lp(W, H, 0, Fx.dp(c, 12), 0, 0));

    add.setOnClickListener(new View.OnClickListener() {
      @Override public void onClick(View v) {
        if (a.peq.size() >= MAX) return;
        a.peq.add(new float[]{0, 1000f, 0f, 1f});
        a.applyDsp(true);
        rebuild[0].run();
      }
    });
    imp.setOnClickListener(new View.OnClickListener() {
      @Override public void onClick(View v) { pick(a); }
    });
    paste.setOnClickListener(new View.OnClickListener() {
      @Override public void onClick(View v) {
        String text = null;
        try {
          ClipboardManager cm = (ClipboardManager) a.getSystemService(Context.CLIPBOARD_SERVICE);
          ClipData cd = cm == null ? null : cm.getPrimaryClip();
          if (cd != null && cd.getItemCount() > 0) {
            CharSequence cs = cd.getItemAt(0).coerceToText(a);
            if (cs != null) text = cs.toString();
          }
        } catch (Throwable ignored) {}
        finishImport(a, text);
      }
    });
    rst.setOnClickListener(new View.OnClickListener() {
      @Override public void onClick(View v) {
        a.peq.clear();
        a.peqPre = 0f;
        a.applyDsp(true);
        rebuild[0].run();
      }
    });
    return box;
  }
}
