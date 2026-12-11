package com.flacplay.player;

import android.content.Context;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.HashMap;

/**
 * Горизонтальный ряд кнопок, который всегда помещается по ширине.
 * Сам применяет масштаб шрифта и, если кнопки не влезают, уменьшает текст,
 * а высоту кнопок увеличивает вместе с масштабом, чтобы текст не «уезжал».
 * Дочерние TextView помечаются тегом "nofs": общий механизм Fonts их не трогает.
 */
public class FitRow extends LinearLayout {
  private final HashMap<View, float[]> base = new HashMap<View, float[]>();

  public FitRow(Context c) {
    super(c);
    setOrientation(HORIZONTAL);
  }

  private void apply(float s, float f) {
    float hs = Math.max(1f, s);
    for (int i = 0; i < getChildCount(); i++) {
      View ch = getChildAt(i);
      float[] b = base.get(ch);
      if (b == null) {
        if (!(ch instanceof TextView)) continue;
        ViewGroup.LayoutParams lp = ch.getLayoutParams();
        b = new float[]{((TextView) ch).getTextSize(), lp == null ? -2 : lp.height};
        base.put(ch, b);
        ch.setTag("nofs");
      }
      TextView tv = (TextView) ch;
      float want = b[0] * s * f;
      if (Math.abs(tv.getTextSize() - want) > 0.5f) tv.setTextSize(TypedValue.COMPLEX_UNIT_PX, want);
      ViewGroup.LayoutParams lp = ch.getLayoutParams();
      if (lp != null && b[1] > 0) lp.height = Math.round(b[1] * hs);
    }
  }

  @Override protected void onMeasure(int wSpec, int hSpec) {
    float s = Fonts.scale;
    int avail = MeasureSpec.getSize(wSpec);
    float f = 1f;
    for (int it = 0; it < 16; it++) {
      apply(s, f);
      super.onMeasure(MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED), hSpec);
      if (avail <= 0 || getMeasuredWidth() <= avail || f < 0.4f) break;
      f *= 0.92f;
    }
    super.onMeasure(wSpec, hSpec);
  }
}
