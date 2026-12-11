package com.flacplay.player;

import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CheckedTextView;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.SeekBar;
import android.widget.TextView;

/**
 * Единый стиль диалогов приложения: тёмная скруглённая панель в цвет темы,
 * акцентные кнопки и переключатели. Заменяет "старый андроид" вид стандартных AlertDialog.
 * Использование: new Dlg.Builder(context) вместо new AlertDialog.Builder(context).
 */
public class Dlg {
  public static class Builder extends AlertDialog.Builder {
    public Builder(Context c) { super(c); }

    @Override
    public AlertDialog create() {
      final AlertDialog d = super.create();
      d.setOnShowListener(new DialogInterface.OnShowListener() {
        @Override public void onShow(DialogInterface di) {
          try { style(d); } catch (Throwable ignored) {}
        }
      });
      return d;
    }
  }

  static int mix(int a, int b, float t) {
    int r = (int) (Color.red(a) * (1 - t) + Color.red(b) * t);
    int g = (int) (Color.green(a) * (1 - t) + Color.green(b) * t);
    int bl = (int) (Color.blue(a) * (1 - t) + Color.blue(b) * t);
    return Color.rgb(r, g, bl);
  }

  static float dp(View v, float x) { return x * v.getResources().getDisplayMetrics().density; }

  static void style(final AlertDialog d) {
    final Window w = d.getWindow();
    if (w == null) return;
    final View decor = w.getDecorView();
    final int acc = MainActivity.ACC;
    int top = MainActivity.inst != null ? MainActivity.inst.bgTop : 0xFF1E1E1E;
    final int panel = mix(top, Color.WHITE, 0.07f);
    final int sub = 0xFFB4B4B4;

    GradientDrawable bg = new GradientDrawable();
    bg.setColor(panel);
    bg.setCornerRadius(dp(decor, 28));
    bg.setStroke((int) Math.max(1, dp(decor, 1)), mix(panel, Color.WHITE, 0.12f));
    w.setBackgroundDrawable(bg);
    w.setDimAmount(0.7f);
    decor.setAlpha(0f);
    decor.setScaleX(0.94f);
    decor.setScaleY(0.94f);
    decor.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(190).start();

    TextView title = (TextView) find(d, "alertTitle");
    if (title != null) {
      title.setTextColor(Color.WHITE);
      title.setTextSize(21);
      title.setTypeface(Typeface.DEFAULT_BOLD);
    }
    View div = find(d, "titleDivider");
    if (div != null) div.setBackgroundColor(Color.TRANSPARENT);
    TextView msg = (TextView) d.findViewById(android.R.id.message);
    if (msg != null) { msg.setTextColor(0xFFDDDDDD); msg.setTextSize(15); }

    int[] btnTypes = {DialogInterface.BUTTON_POSITIVE, DialogInterface.BUTTON_NEGATIVE, DialogInterface.BUTTON_NEUTRAL};
    for (int type : btnTypes) {
      Button b = d.getButton(type);
      if (b == null) continue;
      boolean main = type == DialogInterface.BUTTON_POSITIVE;
      b.setAllCaps(false);
      b.setStateListAnimator(null);
      b.setMinWidth(0);
      b.setMinimumWidth(0);
      b.setMinHeight(0);
      b.setMinimumHeight(0);
      b.setTextSize(15);
      b.setTypeface(Typeface.DEFAULT_BOLD);
      b.setPadding((int) dp(decor, 22), (int) dp(decor, 11), (int) dp(decor, 22), (int) dp(decor, 11));
      GradientDrawable bb = new GradientDrawable();
      bb.setCornerRadius(dp(decor, 24));
      if (main) {
        bb.setColor(acc);
        b.setTextColor(Fx.onAcc(acc));
      } else {
        bb.setColor(0x1AFFFFFF);
        b.setTextColor(0xFFE0E0E0);
      }
      b.setBackground(bb);
    }

    ListView lv = d.getListView();
    if (lv != null) {
      lv.setDivider(new ColorDrawable(Color.TRANSPARENT));
      lv.setDividerHeight(0);
      lv.setSelector(new ColorDrawable(mix(panel, Color.WHITE, 0.12f)));
      lv.setOnHierarchyChangeListener(new ViewGroup.OnHierarchyChangeListener() {
        @Override public void onChildViewAdded(View parent, View child) { styleItem(child, acc); }
        @Override public void onChildViewRemoved(View parent, View child) {}
      });
      for (int i = 0; i < lv.getChildCount(); i++) styleItem(lv.getChildAt(i), acc);
    }
    tintTree(decor, acc, panel);
    Fonts.watch(decor, Fonts.DIALOG);
  }

  static View find(AlertDialog d, String name) {
    int id = d.getContext().getResources().getIdentifier(name, "id", "android");
    return id == 0 ? null : d.findViewById(id);
  }

  static void styleItem(View v, int acc) {
    if (v instanceof CheckedTextView) {
      CheckedTextView c = (CheckedTextView) v;
      c.setTextColor(Color.WHITE);
      c.setTextSize(16);
      try { c.setCheckMarkTintList(ColorStateList.valueOf(acc)); } catch (Throwable ignored) {}
    } else if (v instanceof TextView) {
      TextView t = (TextView) v;
      t.setTextColor(Color.WHITE);
      t.setTextSize(16);
    } else if (v instanceof ViewGroup) {
      ViewGroup g = (ViewGroup) v;
      for (int i = 0; i < g.getChildCount(); i++) styleItem(g.getChildAt(i), acc);
    }
  }

  /** Окрашивает в акцентный цвет чекбоксы, ползунки и поля ввода внутри пользовательских view. */
  static void tintTree(View v, int acc, int panel) {
    ColorStateList cs = ColorStateList.valueOf(acc);
    if (v instanceof SeekBar) {
      Fx.styleSeek((SeekBar) v, acc);
    } else if (v instanceof ProgressBar) {
      ((ProgressBar) v).setIndeterminateTintList(cs);
    } else if (v instanceof CompoundButton) {
      CompoundButton c = (CompoundButton) v;
      c.setButtonTintList(new ColorStateList(
          new int[][]{{android.R.attr.state_checked}, {}},
          new int[]{acc, 0xFF9A9A9A}));
      if (c instanceof CheckBox) c.setTextColor(Color.WHITE);
    } else if (v instanceof Button) {
      Button b = (Button) v;
      if (!(b.getBackground() instanceof GradientDrawable)) Fx.styleBtn(b, acc);
    } else if (v instanceof EditText && !"fx".equals(v.getTag())) {
      EditText e = (EditText) v;
      e.setTextColor(Color.WHITE);
      e.setHintTextColor(0xFF888888);
      e.setBackgroundTintList(cs);
    }
    if (v instanceof ViewGroup && !(v instanceof ListView)) {
      ViewGroup g = (ViewGroup) v;
      for (int i = 0; i < g.getChildCount(); i++) tintTree(g.getChildAt(i), acc, panel);
    }
  }
}
