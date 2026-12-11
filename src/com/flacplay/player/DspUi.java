package com.flacplay.player;

import android.content.Context;
import android.content.DialogInterface;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

import java.util.Locale;

/** Диалоги «Скорость» и «Эквалайзер» в едином современном стиле. */
public class DspUi {

  static String fx(float v) {
    String s = String.format(Locale.US, "%.3f", v);
    if (s.endsWith("0")) s = s.substring(0, s.length() - 1);
    return s + "\u00D7";
  }

  static LinearLayout.LayoutParams lp(int w, int h, int l, int t, int r, int b) {
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h);
    p.setMargins(l, t, r, b);
    return p;
  }

  // ================================================================ SPEED

  static void speed(final MainActivity a) {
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

    // ---------- карточка скорости
    LinearLayout sCard = Fx.card(c);
    sCard.addView(Fx.label(c, I18n.x("speed")));

    final TextView big = new TextView(c);
    big.setTextSize(46);
    big.setTypeface(Typeface.DEFAULT_BOLD);
    big.setTextColor(acc);
    big.setGravity(Gravity.CENTER);
    sCard.addView(big, lp(W, H, 0, Fx.dp(c, 2), 0, 0));

    final Fx.Slider speedS = new Fx.Slider(c, acc).range(0.25f, 4f, 0.01f);
    sCard.addView(speedS, lp(W, Fx.dp(c, 44), 0, 0, 0, Fx.dp(c, 6)));

    LinearLayout presets = new LinearLayout(c);
    presets.setOrientation(LinearLayout.HORIZONTAL);
    final float[] pv = {0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f};
    final String[] pn = {"0.5", "0.75", "1", "1.25", "1.5", "2"};
    final TextView[] chips = new TextView[pv.length];
    for (int i = 0; i < pv.length; i++) {
      final float val = pv[i];
      TextView ch = Fx.chip(c, pn[i], false, acc);
      ch.setPadding(Fx.dp(c, 2), Fx.dp(c, 9), Fx.dp(c, 2), Fx.dp(c, 9));
      chips[i] = ch;
      presets.addView(ch, lp(0, H, Fx.dp(c, 2), 0, Fx.dp(c, 2), 0));
      ((LinearLayout.LayoutParams) ch.getLayoutParams()).weight = 1f;
    }
    sCard.addView(presets);

    LinearLayout exact = new LinearLayout(c);
    exact.setOrientation(LinearLayout.HORIZONTAL);
    exact.setGravity(Gravity.CENTER_VERTICAL);
    final EditText speedE = Fx.field(c, acc);
    speedE.setInputType(8194);
    final TextView speedOk = Fx.chip(c, Tx.t("ok"), true, acc);
    speedOk.setPadding(Fx.dp(c, 20), Fx.dp(c, 11), Fx.dp(c, 20), Fx.dp(c, 11));
    exact.addView(speedE, lp(0, H, 0, 0, Fx.dp(c, 8), 0));
    ((LinearLayout.LayoutParams) speedE.getLayoutParams()).weight = 1f;
    exact.addView(speedOk, lp(H, H, 0, 0, 0, 0));
    sCard.addView(exact, lp(W, H, 0, Fx.dp(c, 12), 0, 0));
    root.addView(sCard, lp(W, H, 0, Fx.dp(c, 6), 0, 0));

    // ---------- карточка высоты тона
    LinearLayout pCard = Fx.card(c);
    LinearLayout pHead = new LinearLayout(c);
    pHead.setOrientation(LinearLayout.HORIZONTAL);
    pHead.setGravity(Gravity.CENTER_VERTICAL);
    TextView pLab = Fx.label(c, I18n.x("pitch"));
    pHead.addView(pLab, lp(0, H, 0, 0, 0, 0));
    ((LinearLayout.LayoutParams) pLab.getLayoutParams()).weight = 1f;
    final TextView pVal = new TextView(c);
    pVal.setTextSize(20);
    pVal.setTypeface(Typeface.DEFAULT_BOLD);
    pVal.setTextColor(Color.WHITE);
    pHead.addView(pVal);
    pCard.addView(pHead);

    final Fx.Slider pitchS = new Fx.Slider(c, acc).range(0.25f, 4f, 0.01f);
    pCard.addView(pitchS, lp(W, Fx.dp(c, 44), 0, Fx.dp(c, 2), 0, 0));

    LinearLayout pExact = new LinearLayout(c);
    pExact.setOrientation(LinearLayout.HORIZONTAL);
    pExact.setGravity(Gravity.CENTER_VERTICAL);
    final EditText pitchE = Fx.field(c, acc);
    pitchE.setInputType(8194);
    final TextView pitchOk = Fx.chip(c, Tx.t("ok"), true, acc);
    pitchOk.setPadding(Fx.dp(c, 20), Fx.dp(c, 11), Fx.dp(c, 20), Fx.dp(c, 11));
    pExact.addView(pitchE, lp(0, H, 0, 0, Fx.dp(c, 8), 0));
    ((LinearLayout.LayoutParams) pitchE.getLayoutParams()).weight = 1f;
    pExact.addView(pitchOk, lp(H, H, 0, 0, 0, 0));
    pCard.addView(pExact, lp(W, H, 0, Fx.dp(c, 6), 0, 0));

    LinearLayout linkRow = new LinearLayout(c);
    linkRow.setOrientation(LinearLayout.HORIZONTAL);
    linkRow.setGravity(Gravity.CENTER_VERTICAL);
    TextView linkT = new TextView(c);
    linkT.setText(I18n.x("pitch_link"));
    linkT.setTextSize(15);
    linkT.setTextColor(0xFFE8E8E8);
    linkRow.addView(linkT, lp(0, H, 0, 0, Fx.dp(c, 8), 0));
    ((LinearLayout.LayoutParams) linkT.getLayoutParams()).weight = 1f;
    final Switch linkSw = Fx.toggle(c, a.pitchLinked, acc);
    linkRow.addView(linkSw);
    pCard.addView(linkRow, lp(W, H, 0, Fx.dp(c, 4), 0, 0));
    root.addView(pCard, lp(W, H, 0, Fx.dp(c, 12), 0, 0));

    // ---------- сброс
    TextView reset = Fx.chip(c, I18n.x("reset"), false, acc);
    root.addView(reset, lp(W, H, 0, Fx.dp(c, 12), 0, Fx.dp(c, 4)));

    // ---------- обновление всех элементов из состояния
    final Runnable refresh = new Runnable() {
      @Override public void run() {
        big.setText(fx(a.speed));
        speedS.setValue(a.speed);
        pVal.setText(fx(a.pitch));
        pitchS.setValue(a.pitch);
        pitchS.setEnabled(!a.pitchLinked);
        pitchE.setText(String.format(Locale.US, "%.3f", a.pitch));
        pitchE.setEnabled(!a.pitchLinked);
        pitchE.setAlpha(a.pitchLinked ? 0.4f : 1f);
        pitchOk.setEnabled(!a.pitchLinked);
        pitchOk.setAlpha(a.pitchLinked ? 0.4f : 1f);
        speedE.setText(String.format(Locale.US, "%.3f", a.speed));
        for (int i = 0; i < chips.length; i++) {
          Fx.styleChip(chips[i], Math.abs(a.speed - pv[i]) < 0.005f, acc);
        }
      }
    };
    refresh.run();

    speedS.on(new Fx.Slider.Listener() {
      @Override public void onChange(Fx.Slider s, float v, boolean user) {
        a.speed = v;
        if (a.pitchLinked) a.pitch = v;
        big.setText(fx(a.speed));
        pVal.setText(fx(a.pitch));
        if (a.pitchLinked) { pitchS.setValue(a.pitch); pitchE.setText(String.format(Locale.US, "%.3f", a.pitch)); }
        speedE.setText(String.format(Locale.US, "%.3f", a.speed));
        for (int i = 0; i < chips.length; i++) {
          Fx.styleChip(chips[i], Math.abs(a.speed - pv[i]) < 0.005f, acc);
        }
      }
      @Override public void onStop(Fx.Slider s) { a.applyDsp(true); }
    });

    pitchS.on(new Fx.Slider.Listener() {
      @Override public void onChange(Fx.Slider s, float v, boolean user) {
        a.pitch = v;
        pVal.setText(fx(a.pitch));
        pitchE.setText(String.format(Locale.US, "%.3f", a.pitch));
      }
      @Override public void onStop(Fx.Slider s) { a.applyDsp(true); }
    });

    for (int i = 0; i < chips.length; i++) {
      final float val = pv[i];
      chips[i].setOnClickListener(new View.OnClickListener() {
        @Override public void onClick(View v) {
          a.speed = val;
          if (a.pitchLinked) a.pitch = val;
          a.applyDsp(true);
          refresh.run();
        }
      });
    }

    speedOk.setOnClickListener(new View.OnClickListener() {
      @Override public void onClick(View v) {
        try {
          float val = Float.parseFloat(speedE.getText().toString().trim().replace(',', '.'));
          if (Float.isNaN(val) || Float.isInfinite(val)) return;
          val = Math.max(0.25f, Math.min(4f, val));
          a.speed = val;
          if (a.pitchLinked) a.pitch = val;
          a.applyDsp(true);
          refresh.run();
        } catch (Exception ignored) {}
        a.hideKb();
      }
    });

    pitchOk.setOnClickListener(new View.OnClickListener() {
      @Override public void onClick(View v) {
        if (a.pitchLinked) return;
        try {
          float val = Float.parseFloat(pitchE.getText().toString().trim().replace(',', '.'));
          if (Float.isNaN(val) || Float.isInfinite(val)) return;
          a.pitch = Math.max(0.25f, Math.min(4f, val));
          a.applyDsp(true);
          refresh.run();
        } catch (Exception ignored) {}
        a.hideKb();
      }
    });

    linkSw.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
      @Override public void onCheckedChanged(CompoundButton b, boolean checked) {
        a.pitchLinked = checked;
        if (checked) a.pitch = a.speed;
        a.applyDsp(true);
        refresh.run();
      }
    });

    reset.setOnClickListener(new View.OnClickListener() {
      @Override public void onClick(View v) {
        a.speed = 1f;
        a.pitch = 1f;
        a.applyDsp(true);
        refresh.run();
      }
    });

    new Dlg.Builder(a).setTitle(I18n.x("speed")).setView(sv)
        .setPositiveButton(Tx.t("ok"), (DialogInterface.OnClickListener) null).show();
  }

  // ================================================================== EQ

  static final float[][] PRESETS = {
      {0, 0, 0, 0, 0, 0, 0, 0, 0, 0},
      {6, 5, 4, 2, 0, 0, 0, 0, 0, 0},
      {-2, -1, 0, 2, 3, 3, 2, 0, -1, -2},
      {0, 0, 0, 0, 0, 1, 2, 4, 5, 6}
  };

  static boolean same(float[] x, float[] y) {
    for (int i = 0; i < x.length; i++) if (Math.abs(x[i] - y[i]) > 0.05f) return false;
    return true;
  }

  static void eq(final MainActivity a) {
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

    // ---------- режим: графический / параметрический
    final LinearLayout gBox = new LinearLayout(c);
    gBox.setOrientation(LinearLayout.VERTICAL);
    final Switch[] swPair = new Switch[2];
    final LinearLayout pBox = PeqUi.build(a, acc, swPair);
    String[] modes = {Tx.t("peq_graphic"), Tx.t("peq_param")};
    root.addView(Fx.segmented(c, modes, a.peqOn ? 1 : 0, acc, new Fx.IntCb() {
      @Override public void on(int i) {
        gBox.setVisibility(i == 0 ? View.VISIBLE : View.GONE);
        pBox.setVisibility(i == 1 ? View.VISIBLE : View.GONE);
      }
    }), lp(W, H, 0, 0, 0, Fx.dp(c, 12)));
    gBox.setVisibility(a.peqOn ? View.GONE : View.VISIBLE);
    pBox.setVisibility(a.peqOn ? View.VISIBLE : View.GONE);
    root.addView(gBox, lp(W, H, 0, 0, 0, 0));
    root.addView(pBox, lp(W, H, 0, 0, 0, 0));

    // ---------- вкл/выкл
    LinearLayout head = new LinearLayout(c);
    head.setOrientation(LinearLayout.HORIZONTAL);
    head.setGravity(Gravity.CENTER_VERTICAL);
    TextView ht = new TextView(c);
    ht.setText(Tx.t("equalizer"));
    ht.setTextSize(16);
    ht.setTypeface(Typeface.DEFAULT_BOLD);
    ht.setTextColor(Color.WHITE);
    head.addView(ht, lp(0, H, 0, 0, 0, 0));
    ((LinearLayout.LayoutParams) ht.getLayoutParams()).weight = 1f;
    final Switch sw = Fx.toggle(c, a.eqOn, acc);
    swPair[0] = sw;
    head.addView(sw);
    gBox.addView(head, lp(W, H, Fx.dp(c, 2), Fx.dp(c, 2), Fx.dp(c, 2), Fx.dp(c, 8)));

    // ---------- полосы
    LinearLayout eqCard = Fx.card(c);
    eqCard.setPadding(Fx.dp(c, 8), Fx.dp(c, 10), Fx.dp(c, 8), Fx.dp(c, 6));
    final Fx.EqView ev = new Fx.EqView(c, acc, MainActivity.FL, a.gains);
    ev.setAlpha(a.eqOn ? 1f : 0.45f);
    eqCard.addView(ev, lp(W, Fx.dp(c, 240), 0, 0, 0, 0));
    gBox.addView(eqCard, lp(W, H, 0, 0, 0, 0));

    // ---------- пресеты
    final String[] pn = {Tx.t("eq_flat"), Tx.t("eq_bass"), Tx.t("eq_vocal"), Tx.t("eq_treble")};
    final TextView[] chips = new TextView[pn.length];
    LinearLayout pr = new LinearLayout(c);
    pr.setOrientation(LinearLayout.HORIZONTAL);
    for (int i = 0; i < pn.length; i++) {
      TextView ch = Fx.chip(c, pn[i], false, acc);
      ch.setPadding(Fx.dp(c, 4), Fx.dp(c, 10), Fx.dp(c, 4), Fx.dp(c, 10));
      chips[i] = ch;
      pr.addView(ch, lp(0, H, Fx.dp(c, 2), 0, Fx.dp(c, 2), 0));
      ((LinearLayout.LayoutParams) ch.getLayoutParams()).weight = 1f;
    }
    gBox.addView(pr, lp(W, H, 0, Fx.dp(c, 12), 0, 0));

    final Runnable markPresets = new Runnable() {
      @Override public void run() {
        for (int i = 0; i < chips.length; i++) Fx.styleChip(chips[i], same(a.gains, PRESETS[i]), acc);
      }
    };
    markPresets.run();

    ev.on(new Fx.EqView.Listener() {
      @Override public void onBand(int i, float v) {
        a.gains[i] = v;
        if (!a.eqOn) {
          a.eqOn = true;
          sw.setChecked(true); // слушатель переключателя применит DSP
        }
        a.applyDsp(false);
        markPresets.run();
      }
      @Override public void onStop() { a.applyDsp(true); }
    });

    for (int i = 0; i < chips.length; i++) {
      final int idx = i;
      chips[i].setOnClickListener(new View.OnClickListener() {
        @Override public void onClick(View v) {
          for (int k = 0; k < 10; k++) a.gains[k] = PRESETS[idx][k];
          ev.setGains(a.gains);
          a.applyDsp(true);
          markPresets.run();
        }
      });
    }

    sw.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
      @Override public void onCheckedChanged(CompoundButton b, boolean z) {
        a.eqOn = z;
        if (z) {
          a.peqOn = false;
          if (swPair[1] != null && swPair[1].isChecked()) swPair[1].setChecked(false);
        }
        ev.setAlpha(z ? 1f : 0.45f);
        a.applyDsp(true);
      }
    });

    // ---------- MP3 enhancer
    root.addView(Fx.label(c, Tx.t("enhancer")), lp(W, H, Fx.dp(c, 2), Fx.dp(c, 18), 0, Fx.dp(c, 8)));
    String[] en = {I18n.x("off"), Tx.t("enh_mix"), Tx.t("enh_solo")};
    root.addView(Fx.segmented(c, en, a.enhMode, acc, new Fx.IntCb() {
      @Override public void on(int i) {
        a.enhMode = i;
        a.applyDsp(true);
      }
    }), lp(W, H, 0, 0, 0, 0));

    // ---------- реверберация
    LinearLayout rev = new LinearLayout(c);
    rev.setOrientation(LinearLayout.HORIZONTAL);
    rev.setGravity(Gravity.CENTER_VERTICAL);
    rev.setBackground(Fx.rr(0x14FFFFFF, 16, c));
    rev.setPadding(Fx.dp(c, 16), Fx.dp(c, 13), Fx.dp(c, 16), Fx.dp(c, 13));
    TextView rt = new TextView(c);
    rt.setTextSize(15);
    rt.setTextColor(Color.WHITE);
    rt.setText(a.withIcon("graphic_eq", Tx.t("reverb"), 18));
    rev.addView(rt, lp(0, H, 0, 0, 0, 0));
    ((LinearLayout.LayoutParams) rt.getLayoutParams()).weight = 1f;
    TextView arrow = new TextView(c);
    arrow.setText("\u203A");
    arrow.setTextSize(22);
    arrow.setTextColor(acc);
    rev.addView(arrow);
    rev.setOnClickListener(new View.OnClickListener() {
      @Override public void onClick(View v) { a.reverbDialog(); }
    });
    Fx.press(rev);
    root.addView(rev, lp(W, H, 0, Fx.dp(c, 14), 0, Fx.dp(c, 4)));

    android.app.AlertDialog eqDlg = new Dlg.Builder(a).setTitle("EQ").setView(sv)
        .setPositiveButton(Tx.t("ok"), (DialogInterface.OnClickListener) null).create();
    eqDlg.setOnDismissListener(new DialogInterface.OnDismissListener() {
      @Override public void onDismiss(DialogInterface d) { PeqUi.refreshHook = null; }
    });
    eqDlg.show();
  }
}
