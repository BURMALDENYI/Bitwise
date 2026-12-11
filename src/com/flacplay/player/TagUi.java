package com.flacplay.player;

import android.content.DialogInterface;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.text.InputType;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;

/** Диалог «Править теги»: поля трека, запись в файл, запрос доступа ко всем файлам при необходимости. */
public class TagUi {
  static final String[] KEYS = {"title", "artist", "albumartist", "album", "genre", "year", "composer", "trackno"};

  static String get(TagEdit.Fields f, int i) {
    switch (i) {
      case 0: return f.title;
      case 1: return f.artist;
      case 2: return f.albumArtist;
      case 3: return f.album;
      case 4: return f.genre;
      case 5: return f.year;
      case 6: return f.composer;
      default: return f.track;
    }
  }

  static void put(TagEdit.Fields f, int i, String v) {
    switch (i) {
      case 0: f.title = v; break;
      case 1: f.artist = v; break;
      case 2: f.albumArtist = v; break;
      case 3: f.album = v; break;
      case 4: f.genre = v; break;
      case 5: f.year = v; break;
      case 6: f.composer = v; break;
      default: f.track = v; break;
    }
  }

  static void edit(final MainActivity a, final Track t) {
    if (t == null) return;
    if (!TagEdit.supported(t.path)) {
      Toast.makeText(a, Tx.t("te_unsupported"), Toast.LENGTH_LONG).show();
      return;
    }
    final TagEdit.Fields before;
    try {
      before = TagEdit.read(new File(t.path));
    } catch (Throwable e) {
      Toast.makeText(a, Tx.t("te_fail"), Toast.LENGTH_LONG).show();
      return;
    }

    final int acc = MainActivity.ACC;
    ScrollView sv = new ScrollView(a);
    sv.setVerticalScrollBarEnabled(false);
    LinearLayout root = new LinearLayout(a);
    root.setOrientation(LinearLayout.VERTICAL);
    root.setPadding(Fx.dp(a, 18), Fx.dp(a, 4), Fx.dp(a, 18), Fx.dp(a, 6));
    sv.addView(root);

    final EditText[] et = new EditText[KEYS.length];
    for (int i = 0; i < KEYS.length; i++) {
      TextView lab = new TextView(a);
      lab.setText(I18n.x(KEYS[i]));
      lab.setTextSize(12);
      lab.setTextColor(0xFF9A9A9A);
      root.addView(lab, PeqUi.lp(-1, -2, Fx.dp(a, 4), Fx.dp(a, 10), 0, Fx.dp(a, 3)));
      EditText e = Fx.field(a, acc);
      if (i == 5 || i == 7) e.setInputType(InputType.TYPE_CLASS_NUMBER);
      else e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
      e.setText(get(before, i));
      et[i] = e;
      root.addView(e, PeqUi.lp(-1, -2, 0, 0, 0, 0));
    }

    new Dlg.Builder(a).setTitle(Tx.t("te_edit")).setView(sv)
        .setPositiveButton(Tx.t("te_save"), new DialogInterface.OnClickListener() {
          @Override public void onClick(DialogInterface d, int w) {
            TagEdit.Fields after = before.copy();
            for (int i = 0; i < et.length; i++) put(after, i, et[i].getText().toString().trim());
            save(a, t, before, after);
          }
        })
        .setNegativeButton(I18n.x("cancel"), (DialogInterface.OnClickListener) null)
        .show();
  }

  static void save(final MainActivity a, final Track t, final TagEdit.Fields before, final TagEdit.Fields after) {
    boolean any = false;
    for (int i = 0; i < KEYS.length; i++) if (!get(before, i).trim().equals(get(after, i).trim())) any = true;
    if (!any) return;
    new Thread(new Runnable() {
      @Override public void run() {
        Throwable err = null;
        File f = new File(t.path);
        try {
          TagEdit.write(f, before, after);
        } catch (Throwable e) { err = e; }
        final Throwable fe = err;
        a.runOnUiThread(new Runnable() {
          @Override public void run() {
            if (fe == null) done(a, t, after);
            else if (needsAllFiles()) askAllFiles(a);
            else Toast.makeText(a, Tx.t("te_fail"), Toast.LENGTH_LONG).show();
          }
        });
      }
    }).start();
  }

  static int toInt(String s) {
    try { return Integer.parseInt(s.trim()); } catch (Throwable e) { return 0; }
  }

  /** Обновляет трек в памяти и в кэше библиотеки, чтобы список сразу показал новые теги. */
  static void done(MainActivity a, Track t, TagEdit.Fields n) {
    File f = new File(t.path);
    String name = f.getName();
    int dot = name.lastIndexOf('.');
    if (dot > 0) name = name.substring(0, dot);
    t.title = n.title.length() > 0 ? n.title : name;
    t.albumArtist = n.albumArtist;
    t.artist = n.artist.length() > 0 ? n.artist : (n.albumArtist.length() > 0 ? n.albumArtist : Library.unkArtist());
    if (n.album.length() > 0) t.album = n.album;
    else { File p = f.getParentFile(); t.album = p == null ? Library.unkAlbum() : p.getName(); }
    t.genre = n.genre;
    t.composer = n.composer;
    t.year = toInt(n.year);
    t.no = toInt(n.track);
    t.mtime = f.lastModified();
    t.size = f.length();
    try { Library.saveRatings(a, a.all); } catch (Throwable ignored) {}
    Toast.makeText(a, Tx.t("te_saved"), Toast.LENGTH_SHORT).show();
    if (a.screen == 1) a.refreshListPreservingPosition();
  }

  // ------------------------------------------------ доступ ко всем файлам

  static boolean needsAllFiles() {
    if (Build.VERSION.SDK_INT < 30) return false;
    try {
      Object r = Class.forName("android.os.Environment").getMethod("isExternalStorageManager").invoke(null);
      return !Boolean.TRUE.equals(r);
    } catch (Throwable e) { return false; }
  }

  static void askAllFiles(final MainActivity a) {
    new Dlg.Builder(a).setTitle(Tx.t("te_edit")).setMessage(Tx.t("te_perm"))
        .setPositiveButton(Tx.t("ok"), new DialogInterface.OnClickListener() {
          @Override public void onClick(DialogInterface d, int w) {
            try {
              Intent it = new Intent("android.settings.MANAGE_APP_ALL_FILES_ACCESS_PERMISSION",
                  Uri.parse("package:" + a.getPackageName()));
              a.startActivity(it);
            } catch (Throwable e) {
              try { a.startActivity(new Intent("android.settings.MANAGE_ALL_FILES_ACCESS_PERMISSION")); }
              catch (Throwable e2) {}
            }
          }
        })
        .setNegativeButton(I18n.x("cancel"), (DialogInterface.OnClickListener) null)
        .show();
  }
}
