package com.flacplay.player;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.ClipDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewParent;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

/**
 * Современные виджеты для диалогов: слайдер, вертикальный эквалайзер, чипы,
 * сегмент-контрол, переключатель. Всё красится в акцентный цвет обложки.
 */
public class Fx {

  public interface IntCb { void on(int i); }

  // ---------------------------------------------------------------- helpers

  static float dens(Context c) { return c.getResources().getDisplayMetrics().density; }
  static int dp(Context c, float v) { return Math.round(v * dens(c)); }

  static int alpha(int c, float a) {
    int al = Math.max(0, Math.min(255, Math.round(a * 255f)));
    return (c & 0x00FFFFFF) | (al << 24);
  }

  /** Цвет текста/иконок поверх акцентной заливки. */
  static int onAcc(int c) {
    double l = (0.299 * Color.red(c) + 0.587 * Color.green(c) + 0.114 * Color.blue(c)) / 255.0;
    return l > 0.6 ? 0xFF101010 : Color.WHITE;
  }

  static GradientDrawable rr(int color, float radiusDp, Context c) {
    GradientDrawable g = new GradientDrawable();
    g.setColor(color);
    g.setCornerRadius(dp(c, radiusDp));
    return g;
  }

  static void press(View v) {
    v.setOnTouchListener(new View.OnTouchListener() {
      @Override public boolean onTouch(View view, MotionEvent e) {
        int a = e.getActionMasked();
        if (a == MotionEvent.ACTION_DOWN) view.animate().scaleX(0.94f).scaleY(0.94f).setDuration(80).start();
        else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL)
          view.animate().scaleX(1f).scaleY(1f).setDuration(140).start();
        return false;
      }
    });
  }

  // ------------------------------------------------------------- components

  /** Карточка-контейнер: полупрозрачная панель с тонкой рамкой. */
  static LinearLayout card(Context c) {
    LinearLayout l = new LinearLayout(c);
    l.setOrientation(LinearLayout.VERTICAL);
    GradientDrawable g = rr(0x0FFFFFFF, 20, c);
    g.setStroke(Math.max(1, dp(c, 1)), 0x16FFFFFF);
    l.setBackground(g);
    l.setPadding(dp(c, 16), dp(c, 14), dp(c, 16), dp(c, 14));
    return l;
  }

  /** Мелкий заголовок секции. */
  static TextView label(Context c, String t) {
    TextView v = new TextView(c);
    v.setText(t == null ? "" : t.toUpperCase());
    v.setTextSize(11);
    v.setTextColor(0xFF9A9A9A);
    v.setTypeface(Typeface.DEFAULT_BOLD);
    v.setLetterSpacing(0.08f);
    return v;
  }

  static void styleChip(TextView v, boolean sel, int acc) {
    Context c = v.getContext();
    GradientDrawable g = new GradientDrawable();
    g.setCornerRadius(dp(c, 22));
    if (sel) {
      g.setColor(acc);
      v.setTextColor(onAcc(acc));
      v.setTypeface(Typeface.DEFAULT_BOLD);
    } else {
      g.setColor(0x1AFFFFFF);
      g.setStroke(Math.max(1, dp(c, 1)), 0x20FFFFFF);
      v.setTextColor(0xFFE8E8E8);
      v.setTypeface(Typeface.DEFAULT);
    }
    v.setBackground(g);
  }

  static TextView chip(Context c, String t, boolean sel, int acc) {
    TextView v = new TextView(c);
    v.setText(t);
    v.setGravity(Gravity.CENTER);
    v.setTextSize(13);
    v.setSingleLine(true);
    v.setPadding(dp(c, 12), dp(c, 9), dp(c, 12), dp(c, 9));
    styleChip(v, sel, acc);
    press(v);
    return v;
  }

  /** Сегмент-контрол: одна скруглённая плашка, выбранный пункт залит акцентом. */
  static LinearLayout segmented(Context c, String[] names, int sel, final int acc, final IntCb cb) {
    final LinearLayout box = new LinearLayout(c);
    box.setOrientation(LinearLayout.HORIZONTAL);
    box.setBackground(rr(0x14FFFFFF, 24, c));
    box.setPadding(dp(c, 3), dp(c, 3), dp(c, 3), dp(c, 3));
    final TextView[] segs = new TextView[names.length];
    for (int i = 0; i < names.length; i++) {
      final int idx = i;
      TextView t = new TextView(c);
      t.setText(names[i]);
      t.setGravity(Gravity.CENTER);
      t.setTextSize(13);
      t.setSingleLine(true);
      t.setPadding(dp(c, 6), dp(c, 10), dp(c, 6), dp(c, 10));
      segs[i] = t;
      paintSeg(t, i == sel, acc);
      t.setOnClickListener(new View.OnClickListener() {
        @Override public void onClick(View v) {
          for (int k = 0; k < segs.length; k++) paintSeg(segs[k], k == idx, acc);
          if (cb != null) cb.on(idx);
        }
      });
      press(t);
      box.addView(t, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
    }
    return box;
  }

  private static void paintSeg(TextView t, boolean on, int acc) {
    Context c = t.getContext();
    if (on) {
      t.setBackground(rr(acc, 20, c));
      t.setTextColor(onAcc(acc));
      t.setTypeface(Typeface.DEFAULT_BOLD);
    } else {
      t.setBackground(null);
      t.setTextColor(0xFFCFCFCF);
      t.setTypeface(Typeface.DEFAULT);
    }
  }

  static Switch toggle(Context c, boolean checked, int acc) {
    Switch s = new Switch(c);
    s.setChecked(checked);
    s.setThumbTintList(new ColorStateList(
        new int[][]{{android.R.attr.state_checked}, {}},
        new int[]{acc, 0xFFC4C4C4}));
    s.setTrackTintList(new ColorStateList(
        new int[][]{{android.R.attr.state_checked}, {}},
        new int[]{alpha(acc, 0.45f), 0x44FFFFFF}));
    return s;
  }

  /** Поле ввода числа в скруглённой плашке. Тег "fx" защищает от повторной перекраски в Dlg. */
  static EditText field(Context c, int acc) {
    EditText e = new EditText(c);
    e.setTag("fx");
    e.setSingleLine(true);
    e.setTextColor(Color.WHITE);
    e.setHintTextColor(0xFF777777);
    e.setTextSize(15);
    e.setHighlightColor(alpha(acc, 0.35f));
    e.setBackground(rr(0x14FFFFFF, 14, c));
    e.setPadding(dp(c, 14), dp(c, 10), dp(c, 14), dp(c, 10));
    return e;
  }

  /** Современный вид для обычного SeekBar (тонкий трек, круглый бегунок). */
  static void styleSeek(SeekBar s, int acc) {
    Context c = s.getContext();
    int h = dp(c, 4);
    GradientDrawable bg = rr(0x2EFFFFFF, 3, c);
    bg.setSize(-1, h);
    GradientDrawable fg = rr(acc, 3, c);
    fg.setSize(-1, h);
    ClipDrawable clip = new ClipDrawable(fg, Gravity.START, ClipDrawable.HORIZONTAL);
    LayerDrawable ld = new LayerDrawable(new Drawable[]{bg, clip});
    ld.setId(0, android.R.id.background);
    ld.setId(1, android.R.id.progress);
    ld.setLayerHeight(0, h);
    ld.setLayerHeight(1, h);
    ld.setLayerGravity(0, Gravity.CENTER_VERTICAL);
    ld.setLayerGravity(1, Gravity.CENTER_VERTICAL);
    GradientDrawable thumb = new GradientDrawable();
    thumb.setShape(GradientDrawable.OVAL);
    thumb.setColor(acc);
    thumb.setSize(dp(c, 20), dp(c, 20));
    s.setProgressDrawable(ld);
    s.setThumb(thumb);
    s.setSplitTrack(false);
  }

  /** Как styleChip, но для обычных Button внутри диалогов. */
  static void styleBtn(android.widget.Button b, int acc) {
    Context c = b.getContext();
    b.setAllCaps(false);
    b.setStateListAnimator(null);
    b.setMinWidth(0);
    b.setMinimumWidth(0);
    b.setMinHeight(0);
    b.setMinimumHeight(0);
    b.setTextSize(13);
    b.setPadding(dp(c, 12), dp(c, 9), dp(c, 12), dp(c, 9));
    styleChip(b, false, acc);
  }

  // ----------------------------------------------------------------- Slider

  /** Горизонтальный слайдер: тонкий трек, акцентная заливка, круглый бегунок с «ореолом». */
  public static class Slider extends View {
    public interface Listener {
      void onChange(Slider s, float v, boolean user);
      void onStop(Slider s);
    }

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private final float dens;
    private float min = 0f, max = 1f, val = 0f, step = 0f;
    private boolean bipolar, down;
    private int acc;
    private Listener l;

    public Slider(Context c, int acc) {
      super(c);
      this.acc = acc;
      this.dens = c.getResources().getDisplayMetrics().density;
    }

    public Slider range(float mn, float mx, float st) { min = mn; max = mx; step = st; return this; }
    public Slider bipolar(boolean b) { bipolar = b; return this; }
    public Slider on(Listener li) { l = li; return this; }
    public float getValue() { return val; }

    public void setValue(float v) { val = snap(v); invalidate(); }

    @Override public void setEnabled(boolean e) {
      super.setEnabled(e);
      setAlpha(e ? 1f : 0.35f);
    }

    private float snap(float v) {
      if (step > 0f) v = Math.round((v - min) / step) * step + min;
      v = Math.max(min, Math.min(max, v));
      return Math.round(v * 10000f) / 10000f;
    }

    @Override protected void onMeasure(int w, int h) {
      setMeasuredDimension(resolveSize((int) (200 * dens), w), resolveSize((int) (44 * dens), h));
    }

    @Override protected void onDraw(Canvas cv) {
      float pad = 16 * dens;
      float x0 = pad, x1 = getWidth() - pad, cy = getHeight() / 2f;
      float th = 4 * dens;
      float frac = (max - min) == 0 ? 0 : (val - min) / (max - min);
      float tx = x0 + (x1 - x0) * frac;

      p.setStyle(Paint.Style.FILL);
      p.setColor(0x2EFFFFFF);
      r.set(x0, cy - th / 2, x1, cy + th / 2);
      cv.drawRoundRect(r, th, th, p);

      float from = x0;
      if (bipolar) from = x0 + (x1 - x0) * ((0f - min) / (max - min));
      p.setColor(acc);
      r.set(Math.min(from, tx), cy - th / 2, Math.max(from, tx), cy + th / 2);
      cv.drawRoundRect(r, th, th, p);

      if (down) {
        p.setColor(alpha(acc, 0.22f));
        cv.drawCircle(tx, cy, 18 * dens, p);
      }
      p.setColor(acc);
      cv.drawCircle(tx, cy, 10 * dens, p);
      p.setColor(alpha(onAcc(acc), 0.30f));
      cv.drawCircle(tx, cy, 3.2f * dens, p);
    }

    private void upd(float x, boolean user) {
      float pad = 16 * dens;
      float f = (x - pad) / Math.max(1f, getWidth() - 2 * pad);
      f = Math.max(0f, Math.min(1f, f));
      float v = snap(min + f * (max - min));
      if (v != val) {
        val = v;
        invalidate();
        if (l != null) l.onChange(this, val, user);
      }
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
      if (!isEnabled()) return false;
      switch (e.getActionMasked()) {
        case MotionEvent.ACTION_DOWN: {
          down = true;
          ViewParent pr = getParent();
          if (pr != null) pr.requestDisallowInterceptTouchEvent(true);
          upd(e.getX(), true);
          invalidate();
          return true;
        }
        case MotionEvent.ACTION_MOVE:
          upd(e.getX(), true);
          return true;
        case MotionEvent.ACTION_UP:
        case MotionEvent.ACTION_CANCEL:
          down = false;
          invalidate();
          if (l != null) l.onStop(this);
          return true;
        default:
          return super.onTouchEvent(e);
      }
    }
  }

  // ----------------------------------------------------------------- EqView

  /** Вертикальный 10-полосный эквалайзер со сглаженной кривой АЧХ. */
  public static class EqView extends View {
    public interface Listener {
      void onBand(int i, float v);
      void onStop();
    }

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF r = new RectF();
    private final float dens;
    private final int n;
    private final float[] g;
    private final String[] labels;
    private final float range = 12f;
    private int acc, active = -1;
    private Listener l;

    public EqView(Context c, int acc, String[] hz, float[] gains) {
      super(c);
      this.acc = acc;
      this.dens = c.getResources().getDisplayMetrics().density;
      this.n = gains.length;
      this.g = new float[n];
      System.arraycopy(gains, 0, g, 0, n);
      this.labels = new String[n];
      for (int i = 0; i < n; i++) {
        String s = hz[i];
        try {
          int f = Integer.parseInt(s.trim());
          s = f >= 1000 ? (f % 1000 == 0 ? (f / 1000) + "k" : (f / 1000f) + "k") : String.valueOf(f);
        } catch (Exception ignored) {}
        labels[i] = s;
      }
      p.setTextAlign(Paint.Align.CENTER);
    }

    public EqView on(Listener li) { l = li; return this; }

    public void setGains(float[] v) {
      for (int i = 0; i < n && i < v.length; i++) g[i] = v[i];
      invalidate();
    }

    @Override protected void onMeasure(int w, int h) {
      setMeasuredDimension(resolveSize((int) (260 * dens), w), resolveSize((int) (240 * dens), h));
    }

    private float topY() { return 22 * dens; }
    private float botY() { return getHeight() - 26 * dens; }
    private float colW() { return (getWidth() - 8 * dens) / n; }
    private float cx(int i) { return 4 * dens + colW() * (i + 0.5f); }
    private float yOf(float v) { return topY() + (range - v) / (2 * range) * (botY() - topY()); }

    @Override protected void onDraw(Canvas cv) {
      float tr = 4 * dens;
      float y0 = yOf(0f);

      // линия нуля и тонкие направляющие +/-6
      p.setStyle(Paint.Style.STROKE);
      p.setStrokeWidth(Math.max(1f, dens));
      p.setColor(0x14FFFFFF);
      cv.drawLine(4 * dens, yOf(6f), getWidth() - 4 * dens, yOf(6f), p);
      cv.drawLine(4 * dens, yOf(-6f), getWidth() - 4 * dens, yOf(-6f), p);
      p.setColor(0x38FFFFFF);
      cv.drawLine(4 * dens, y0, getWidth() - 4 * dens, y0, p);

      p.setStyle(Paint.Style.FILL);
      for (int i = 0; i < n; i++) {
        float x = cx(i);
        boolean act = i == active;
        // трек
        p.setColor(0x1CFFFFFF);
        r.set(x - tr / 2, topY(), x + tr / 2, botY());
        cv.drawRoundRect(r, tr, tr, p);
        // заливка от нуля
        float y = yOf(g[i]);
        p.setColor(act ? acc : alpha(acc, 0.78f));
        r.set(x - tr / 2, Math.min(y, y0), x + tr / 2, Math.max(y, y0));
        cv.drawRoundRect(r, tr, tr, p);
      }

      // сглаженная кривая
      path.reset();
      for (int i = 0; i < n; i++) {
        float x = cx(i), y = yOf(g[i]);
        if (i == 0) path.moveTo(x, y);
        else {
          float px = cx(i - 1), py = yOf(g[i - 1]);
          float mx = (px + x) / 2f;
          path.cubicTo(mx, py, mx, y, x, y);
        }
      }
      p.setStyle(Paint.Style.STROKE);
      p.setStrokeWidth(2f * dens);
      p.setStrokeCap(Paint.Cap.ROUND);
      p.setColor(alpha(acc, 0.45f));
      cv.drawPath(path, p);

      // бегунки, значения, подписи
      p.setStyle(Paint.Style.FILL);
      for (int i = 0; i < n; i++) {
        float x = cx(i), y = yOf(g[i]);
        boolean act = i == active;
        if (act) {
          p.setColor(alpha(acc, 0.22f));
          cv.drawCircle(x, y, 17 * dens, p);
        }
        p.setColor(acc);
        cv.drawCircle(x, y, (act ? 9.5f : 7.5f) * dens, p);
        p.setColor(alpha(onAcc(acc), 0.30f));
        cv.drawCircle(x, y, 2.6f * dens, p);

        // значение сверху
        p.setTypeface(act ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        p.setTextSize((act ? 11f : 9.5f) * dens);
        p.setColor(act ? acc : 0xFF8A8A8A);
        String vs = Math.abs(g[i]) < 0.05f ? "0" : String.format(java.util.Locale.US, "%+.1f", g[i]);
        cv.drawText(vs, x, 13 * dens, p);

        // частота снизу
        p.setTypeface(act ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        p.setTextSize(10.5f * dens);
        p.setColor(act ? Color.WHITE : 0xFFA5A5A5);
        cv.drawText(labels[i], x, getHeight() - 8 * dens, p);
      }
    }

    private void upd(float y) {
      if (active < 0) return;
      float f = (y - topY()) / Math.max(1f, botY() - topY());
      f = Math.max(0f, Math.min(1f, f));
      float v = range - f * 2f * range;
      v = Math.round(v * 10f) / 10f;
      if (Math.abs(v) < 0.3f) v = 0f; // магнит к нулю
      if (v != g[active]) {
        g[active] = v;
        invalidate();
        if (l != null) l.onBand(active, v);
      }
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
      switch (e.getActionMasked()) {
        case MotionEvent.ACTION_DOWN: {
          ViewParent pr = getParent();
          if (pr != null) pr.requestDisallowInterceptTouchEvent(true);
          int b = (int) ((e.getX() - 4 * dens) / Math.max(1f, colW()));
          active = Math.max(0, Math.min(n - 1, b));
          upd(e.getY());
          invalidate();
          return true;
        }
        case MotionEvent.ACTION_MOVE:
          upd(e.getY());
          return true;
        case MotionEvent.ACTION_UP:
        case MotionEvent.ACTION_CANCEL:
          active = -1;
          invalidate();
          if (l != null) l.onStop();
          return true;
        default:
          return super.onTouchEvent(e);
      }
    }
  }
}
