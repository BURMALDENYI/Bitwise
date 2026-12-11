package com.flacplay.player;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import java.util.HashMap;
import java.util.Map;

/**
 * Векторные иконки без ресурсов: контуры хранятся как SVG-path (сетка 24x24)
 * и рисуются обычным Canvas. Вместо unicode-символов, которые выглядят как "текст".
 */
public class Icons {
  static final Map<String, String> D = new HashMap<String, String>();
  static final Map<String, Path> CACHE = new HashMap<String, Path>();

  static {
    D.put("play", "M8 5v14l11-7z");
    D.put("pause", "M6 19h4V5H6v14zm8-14v14h4V5h-4z");
    D.put("next", "M6 18l8.5-6L6 6v12zM16 6v12h2V6h-2z");
    D.put("prev", "M6 6h2v12H6zm3.5 6l8.5 6V6z");
    D.put("close", "M19 6.41L17.59 5 12 10.59 6.41 5 5 6.41 10.59 12 5 17.59 6.41 19 12 13.41 17.59 19 19 17.59 13.41 12z");
    D.put("check", "M9 16.17L4.83 12l-1.42 1.41L9 19 21 7l-1.41-1.41z");
    D.put("minus", "M5 11h14v2H5z");
    D.put("add", "M19 13h-6v6h-2v-6H5v-2h6V5h2v6h6v2z");
    D.put("chevron_down", "M7.41 8.59L12 13.17l4.59-4.58L18 10l-6 6-6-6 1.41-1.41z");
    D.put("arrow_up", "M4 12l1.41 1.41L11 7.83V20h2V7.83l5.58 5.59L20 12l-8-8-8 8z");
    D.put("more", "M12 8c1.1 0 2-.9 2-2s-.9-2-2-2-2 .9-2 2 .9 2 2 2zm0 2c-1.1 0-2 .9-2 2s.9 2 2 2 2-.9 2-2-.9-2-2-2zm0 6c-1.1 0-2 .9-2 2s.9 2 2 2 2-.9 2-2-.9-2-2-2z");
    D.put("shuffle", "M10.59 9.17L5.41 4 4 5.41l5.17 5.17 1.42-1.41zM14.5 4l2.04 2.04L4 18.59 5.41 20 17.96 7.46 20 9.5V4h-5.5zm.33 9.41l-1.41 1.41 3.13 3.13L14.5 20H20v-5.5l-2.04 2.04-3.13-3.13z");
    D.put("repeat", "M7 7h10v3l4-4-4-4v3H5v6h2V7zm10 10H7v-3l-4 4 4 4v-3h12v-6h-2v4z");
    D.put("repeat_one", "M7 7h10v3l4-4-4-4v3H5v6h2V7zm10 10H7v-3l-4 4 4 4v-3h12v-6h-2v4zm-4-2V9h-1l-2 1v1h1.5v4H13z");
    D.put("timer", "M15 1H9v2h6V1zm-4 13h2V8h-2v6zm8.03-6.61l1.42-1.42c-.43-.51-.9-.99-1.41-1.41l-1.42 1.42C16.07 4.74 14.12 4 12 4c-4.97 0-9 4.03-9 9s4.02 9 9 9 9-4.03 9-9c0-2.12-.74-4.07-1.97-5.61zM12 20c-3.87 0-7-3.13-7-7s3.13-7 7-7 7 3.13 7 7-3.13 7-7 7z");
    D.put("favorite", "M12 21.35l-1.45-1.32C5.4 15.36 2 12.28 2 8.5 2 5.42 4.42 3 7.5 3c1.74 0 3.41.81 4.5 2.09C13.09 3.81 14.76 3 16.5 3 19.58 3 22 5.42 22 8.5c0 3.78-3.4 6.86-8.55 11.54L12 21.35z");
    D.put("favorite_border", "M16.5 3c-1.74 0-3.41.81-4.5 2.09C10.91 3.81 9.24 3 7.5 3 4.42 3 2 5.42 2 8.5c0 3.78 3.4 6.86 8.55 11.54L12 21.35l1.45-1.32C18.6 15.36 22 12.28 22 8.5 22 5.42 19.58 3 16.5 3zm-4.4 15.55l-.1.1-.1-.1C7.14 14.24 4 11.39 4 8.5 4 6.5 5.5 5 7.5 5c1.54 0 3.04.99 3.57 2.36h1.87C13.46 5.99 14.96 5 16.5 5c2 0 3.5 1.5 3.5 3.5 0 2.89-3.14 5.74-7.9 10.05z");
    D.put("thumb_down", "M15 3H6c-.83 0-1.54.5-1.84 1.22l-3.02 7.05c-.09.23-.14.47-.14.73v2c0 1.1.9 2 2 2h6.31l-.95 4.57-.03.32c0 .41.17.79.44 1.06L9.83 23l6.59-6.59c.36-.36.58-.86.58-1.41V5c0-1.1-.9-2-2-2zm4 0v12h4V3h-4z");
    D.put("thumb_down_border", "M15 3H6c-.83 0-1.54.5-1.84 1.22l-3.02 7.05c-.09.23-.14.47-.14.73v2c0 1.1.9 2 2 2h6.31l-.95 4.57-.03.32c0 .41.17.79.44 1.06L9.83 23l6.59-6.59c.36-.36.58-.86.58-1.41V5c0-1.1-.9-2-2-2zm0 12l-4.34 4.34L12 14H3v-2l3-7h9v10zm4-12h4v12h-4z");
    D.put("info", "M11 7h2v2h-2zm0 4h2v6h-2zm1-9C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2zm0 18c-4.41 0-8-3.59-8-8s3.59-8 8-8 8 3.59 8 8-3.59 8-8 8z");
    D.put("lyrics", "M14 17H4v2h10v-2zm6-8H4v2h16V9zM4 15h16v-2H4v2zM4 5v2h16V5H4z");
    D.put("music_note", "M12 3v10.55c-.59-.34-1.27-.55-2-.55-2.21 0-4 1.79-4 4s1.79 4 4 4 4-1.79 4-4V7h4V3h-6z");
    D.put("folder", "M10 4H4c-1.1 0-1.99.9-1.99 2L2 18c0 1.1.9 2 2 2h16c1.1 0 2-.9 2-2V8c0-1.1-.9-2-2-2h-8l-2-2z");
    D.put("album", "M12 2C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2zm0 14.5c-2.49 0-4.5-2.01-4.5-4.5S9.51 7.5 12 7.5s4.5 2.01 4.5 4.5-2.01 4.5-4.5 4.5zm0-5.5c-.55 0-1 .45-1 1s.45 1 1 1 1-.45 1-1-.45-1-1-1z");
    D.put("person", "M12 12c2.21 0 4-1.79 4-4s-1.79-4-4-4-4 1.79-4 4 1.79 4 4 4zm0 2c-2.67 0-8 1.34-8 4v2h16v-2c0-2.66-5.33-4-8-4z");
    D.put("people", "M16 11c1.66 0 2.99-1.34 2.99-3S17.66 5 16 5c-1.66 0-3 1.34-3 3s1.34 3 3 3zm-8 0c1.66 0 2.99-1.34 2.99-3S9.66 5 8 5C6.34 5 5 6.34 5 8s1.34 3 3 3zm0 2c-2.33 0-7 1.17-7 3.5V19h14v-2.5c0-2.33-4.67-3.5-7-3.5zm8 0c-.29 0-.62.02-.97.05 1.16.84 1.97 1.97 1.97 3.45V19h6v-2.5c0-2.33-4.67-3.5-7-3.5z");
    D.put("label", "M17.63 5.84C17.27 5.33 16.67 5 16 5L5 5.01C3.9 5.01 3 5.9 3 7v10c0 1.1.9 1.99 2 1.99L16 19c.67 0 1.27-.33 1.63-.84L22 12l-4.37-6.16z");
    D.put("date", "M9 11H7v2h2v-2zm4 0h-2v2h2v-2zm4 0h-2v2h2v-2zm2-7h-1V2h-2v2H8V2H6v2H5c-1.11 0-1.99.9-1.99 2L3 20c0 1.1.89 2 2 2h14c1.1 0 2-.9 2-2V6c0-1.1-.9-2-2-2zm0 16H5V9h14v11z");
    D.put("edit", "M3 17.25V21h3.75L17.81 9.94l-3.75-3.75L3 17.25zM20.71 7.04c.39-.39.39-1.02 0-1.41l-2.34-2.34c-.39-.39-1.02-.39-1.41 0l-1.83 1.83 3.75 3.75 1.83-1.83z");
    D.put("playlist", "M15 6H3v2h12V6zm0 4H3v2h12v-2zM3 16h8v-2H3v2zM17 6v8.18c-.31-.11-.65-.18-1-.18-1.66 0-3 1.34-3 3s1.34 3 3 3 3-1.34 3-3V8h3V6h-5z");
    D.put("list", "M3 13h2v-2H3v2zm0 4h2v-2H3v2zm0-8h2V7H3v2zm4 4h14v-2H7v2zm0 4h14v-2H7v2zM7 7v2h14V7H7z");
    D.put("bar_chart", "M5 9.2h3V19H5zM10.6 5h2.8v14h-2.8zm5.6 8H19v6h-2.8z");
    D.put("schedule", "M11.99 2C6.47 2 2 6.48 2 12s4.47 10 9.99 10C17.52 22 22 17.52 22 12S17.52 2 11.99 2zM12 20c-4.42 0-8-3.58-8-8s3.58-8 8-8 8 3.58 8 8-3.58 8-8 8zm.5-13H11v6l5.25 3.15.75-1.23-4.5-2.67z");
    D.put("history", "M13 3c-4.97 0-9 4.03-9 9H1l3.89 3.89.07.14L9 12H6c0-3.87 3.13-7 7-7s7 3.13 7 7-3.13 7-7 7c-1.93 0-3.68-.79-4.94-2.06l-1.42 1.42C8.27 19.99 10.51 21 13 21c4.97 0 9-4.03 9-9s-4.03-9-9-9zm-1 5v5l4.28 2.54.72-1.21-3.5-2.08V8H12z");
    D.put("search", "M15.5 14h-.79l-.28-.27C15.41 12.59 16 11.11 16 9.5 16 5.91 13.09 3 9.5 3S3 5.91 3 9.5 5.91 16 9.5 16c1.61 0 3.09-.59 4.23-1.57l.27.28v.79l5 4.99L20.49 19l-4.99-5zm-6 0C7.01 14 5 11.99 5 9.5S7.01 5 9.5 5 14 7.01 14 9.5 11.99 14 9.5 14z");
    D.put("tune", "M3 17v2h6v-2H3zM3 5v2h10V5H3zm10 16v-2h8v-2h-8v-2h-2v6h2zM7 9v2H3v2h4v2h2V9H7zm14 4v-2H11v2h10zm-6-4h2V7h4V5h-4V3h-2v6z");
    D.put("equalizer", "M10 20h4V4h-4v16zm-6 0h4v-8H4v8zM16 9v11h4V9h-4z");
    D.put("speed", "M4 18l8.5-6L4 6v12zm9-12v12l8.5-6L13 6z");
    D.put("graphic_eq", "M7 18h2V6H7v12zm4 4h2V2h-2v20zm-8-8h2v-4H3v4zm12 4h2V6h-2v12zm4-8v4h2v-4h-2z");
    D.put("library", "M20 2H8c-1.1 0-2 .9-2 2v12c0 1.1.9 2 2 2h12c1.1 0 2-.9 2-2V4c0-1.1-.9-2-2-2zm-2 5h-3v5.5c0 1.38-1.12 2.5-2.5 2.5S10 13.88 10 12.5s1.12-2.5 2.5-2.5c.57 0 1.08.19 1.5.51V5h4v2zM4 6H2v14c0 1.1.9 2 2 2h14v-2H4V6z");
    D.put("download", "M19 9h-4V3H9v6H5l7 7 7-7zM5 18v2h14v-2H5z");
    D.put("upload", "M9 16h6v-6h4l-7-7-7 7h4zm-4 2h14v2H5z");
    D.put("store", "M18 6h-2c0-2.21-1.79-4-4-4S8 3.79 8 6H6c-1.1 0-2 .9-2 2v12c0 1.1.9 2 2 2h12c1.1 0 2-.9 2-2V8c0-1.1-.9-2-2-2zm-6-2c1.1 0 2 .9 2 2h-4c0-1.1.9-2 2-2zm6 16H6V8h2v2c0 .55.45 1 1 1s1-.45 1-1V8h4v2c0 .55.45 1 1 1s1-.45 1-1V8h2v12z");
    D.put("delete", "M6 19c0 1.1.9 2 2 2h8c1.1 0 2-.9 2-2V7H6v12zM19 4h-3.5l-1-1h-5l-1 1H5v2h14V4z");
  }

  static Path parse(String d) {
    Path p = new Path();
    int n = d.length();
    int[] pos = {0};
    char cmd = 0, prev = 0;
    float cx = 0, cy = 0, sx = 0, sy = 0, lcx = 0, lcy = 0;
    while (true) {
      while (pos[0] < n && (d.charAt(pos[0]) == ' ' || d.charAt(pos[0]) == ',')) pos[0]++;
      if (pos[0] >= n) break;
      char c = d.charAt(pos[0]);
      if (Character.isLetter(c)) {
        cmd = c;
        pos[0]++;
        if (cmd == 'z' || cmd == 'Z') {
          p.close();
          cx = sx; cy = sy;
          prev = 'z';
          continue;
        }
      } else if (cmd == 0) {
        break;
      }
      boolean rel = Character.isLowerCase(cmd);
      char up = Character.toUpperCase(cmd);
      switch (up) {
        case 'M': {
          float x = num(d, pos), y = num(d, pos);
          if (rel) { x += cx; y += cy; }
          p.moveTo(x, y);
          cx = x; cy = y; sx = x; sy = y;
          cmd = rel ? 'l' : 'L'; // следующие пары — линии
          break;
        }
        case 'L': {
          float x = num(d, pos), y = num(d, pos);
          if (rel) { x += cx; y += cy; }
          p.lineTo(x, y);
          cx = x; cy = y;
          break;
        }
        case 'H': {
          float x = num(d, pos);
          if (rel) x += cx;
          p.lineTo(x, cy);
          cx = x;
          break;
        }
        case 'V': {
          float y = num(d, pos);
          if (rel) y += cy;
          p.lineTo(cx, y);
          cy = y;
          break;
        }
        case 'C': {
          float x1 = num(d, pos), y1 = num(d, pos), x2 = num(d, pos), y2 = num(d, pos), x = num(d, pos), y = num(d, pos);
          if (rel) { x1 += cx; y1 += cy; x2 += cx; y2 += cy; x += cx; y += cy; }
          p.cubicTo(x1, y1, x2, y2, x, y);
          lcx = x2; lcy = y2; cx = x; cy = y;
          break;
        }
        case 'S': {
          float x2 = num(d, pos), y2 = num(d, pos), x = num(d, pos), y = num(d, pos);
          if (rel) { x2 += cx; y2 += cy; x += cx; y += cy; }
          float x1 = cx, y1 = cy;
          if (prev == 'C' || prev == 'S') { x1 = 2 * cx - lcx; y1 = 2 * cy - lcy; }
          p.cubicTo(x1, y1, x2, y2, x, y);
          lcx = x2; lcy = y2; cx = x; cy = y;
          break;
        }
        case 'Q': {
          float x1 = num(d, pos), y1 = num(d, pos), x = num(d, pos), y = num(d, pos);
          if (rel) { x1 += cx; y1 += cy; x += cx; y += cy; }
          p.quadTo(x1, y1, x, y);
          cx = x; cy = y;
          break;
        }
        default:
          return p; // неизвестная команда — рисуем что успели
      }
      prev = up;
    }
    return p;
  }

  static float num(String d, int[] pos) {
    int n = d.length(), i = pos[0];
    while (i < n && (d.charAt(i) == ' ' || d.charAt(i) == ',')) i++;
    int st = i;
    if (i < n && (d.charAt(i) == '-' || d.charAt(i) == '+')) i++;
    boolean dot = false;
    while (i < n) {
      char c = d.charAt(i);
      if (c >= '0' && c <= '9') i++;
      else if (c == '.' && !dot) { dot = true; i++; }
      else break;
    }
    pos[0] = i;
    if (i == st) return 0f;
    try { return Float.parseFloat(d.substring(st, i)); } catch (Throwable e) { return 0f; }
  }

  static synchronized Path path(String name) {
    Path p = CACHE.get(name);
    if (p == null) {
      String d = D.get(name);
      p = parse(d == null ? "" : d);
      CACHE.put(name, p);
    }
    return p;
  }

  /** Иконка заданного цвета и размера (px). */
  public static Drawable get(String name, int color, int px) {
    Ic ic = new Ic(path(name), color, px);
    ic.setBounds(0, 0, px, px);
    return ic;
  }

  static class Ic extends Drawable {
    final Path path;
    final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    final int size;

    Ic(Path p, int color, int size) {
      this.path = p;
      this.size = size;
      paint.setStyle(Paint.Style.FILL);
      paint.setColor(color);
    }

    @Override public void draw(Canvas c) {
      Rect b = getBounds();
      if (b.width() <= 0 || b.height() <= 0) return;
      c.save();
      c.translate(b.left, b.top);
      c.scale(b.width() / 24f, b.height() / 24f);
      c.drawPath(path, paint);
      c.restore();
    }
    @Override public int getIntrinsicWidth() { return size; }
    @Override public int getIntrinsicHeight() { return size; }
    @Override public void setAlpha(int a) { paint.setAlpha(a); invalidateSelf(); }
    @Override public void setColorFilter(ColorFilter f) { paint.setColorFilter(f); invalidateSelf(); }
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
  }
}
