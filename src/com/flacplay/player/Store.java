package com.flacplay.player;

import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

/** Магазины, где можно купить треки в lossless-качестве (ссылки открываются в браузере). */
public class Store {
  // название | формат (одинаково на всех языках) | адрес
  static final String[][] SHOPS = {
      {"Qobuz", "FLAC \u00B7 Hi-Res", "https://www.qobuz.com/"},
      {"HDtracks", "FLAC \u00B7 ALAC \u00B7 WAV \u00B7 Hi-Res", "https://www.hdtracks.com/"},
      {"Bandcamp", "FLAC \u00B7 ALAC \u00B7 WAV", "https://bandcamp.com/"},
      {"7digital", "FLAC 16/24-bit", "https://www.7digital.com/"},
      {"Presto Music", "FLAC \u00B7 Hi-Res", "https://www.prestomusic.com/"},
      {"ProStudioMasters", "FLAC \u00B7 Hi-Res", "https://www.prostudiomasters.com/"},
      {"NativeDSD", "DSD \u00B7 FLAC \u00B7 Hi-Res", "https://www.nativedsd.com/"},
  };

  static void open(MainActivity a, String url) {
    try {
      Intent it = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
      it.addCategory(Intent.CATEGORY_BROWSABLE);
      a.startActivity(it);
    } catch (Throwable e) {
      Toast.makeText(a, Tx.t("store_fail"), Toast.LENGTH_SHORT).show();
    }
  }

  static void dialog(final MainActivity a) {
    final int acc = MainActivity.ACC;
    final Context c = a;
    final int W = LinearLayout.LayoutParams.MATCH_PARENT;
    final int H = LinearLayout.LayoutParams.WRAP_CONTENT;

    ScrollView sv = new ScrollView(a);
    sv.setVerticalScrollBarEnabled(false);
    LinearLayout root = new LinearLayout(a);
    root.setOrientation(LinearLayout.VERTICAL);
    root.setPadding(Fx.dp(c, 18), Fx.dp(c, 2), Fx.dp(c, 18), Fx.dp(c, 6));
    sv.addView(root);

    TextView hint = new TextView(c);
    hint.setText(Tx.t("store_hint"));
    hint.setTextSize(15);
    hint.setTextColor(0xFFCFCFCF);
    LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(W, H);
    hp.setMargins(Fx.dp(c, 2), 0, 0, Fx.dp(c, 12));
    root.addView(hint, hp);

    for (int i = 0; i < SHOPS.length; i++) {
      final String url = SHOPS[i][2];
      LinearLayout row = new LinearLayout(c);
      row.setOrientation(LinearLayout.HORIZONTAL);
      row.setGravity(Gravity.CENTER_VERTICAL);
      row.setBackground(Fx.rr(0x14FFFFFF, 18, c));
      row.setPadding(Fx.dp(c, 16), Fx.dp(c, 13), Fx.dp(c, 14), Fx.dp(c, 13));

      LinearLayout col = new LinearLayout(c);
      col.setOrientation(LinearLayout.VERTICAL);
      TextView name = new TextView(c);
      name.setText(SHOPS[i][0]);
      name.setTextSize(17);
      name.setTypeface(Typeface.DEFAULT_BOLD);
      name.setTextColor(Color.WHITE);
      col.addView(name);
      TextView fmt = new TextView(c);
      fmt.setText(SHOPS[i][1]);
      fmt.setTextSize(12.5f);
      fmt.setTextColor(acc);
      col.addView(fmt);
      row.addView(col, new LinearLayout.LayoutParams(0, H, 1f));

      TextView arrow = new TextView(c);
      arrow.setText("\u203A");
      arrow.setTextSize(24);
      arrow.setTextColor(acc);
      row.addView(arrow);

      row.setOnClickListener(new View.OnClickListener() {
        @Override public void onClick(View v) { open(a, url); }
      });
      Fx.press(row);
      LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(W, H);
      rp.setMargins(0, 0, 0, Fx.dp(c, 8));
      root.addView(row, rp);
    }

    new Dlg.Builder(a).setTitle(Tx.t("store_title")).setView(sv)
        .setPositiveButton(Tx.t("ok"), (DialogInterface.OnClickListener) null).show();
  }
}
