package com.personal.bookshelf;
import android.content.res.Resources; import android.graphics.*; import android.graphics.drawable.Drawable; import java.util.*;
class Sky extends Drawable {
  final int[] colors; final int phase; Bitmap cache; final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG); final float d = Resources.getSystem().getDisplayMetrics().density;
  Sky(int a, int b, int c, int phase) { colors = new int[] {a, b, c}; this.phase = phase; } // phase -1 = plain gradient
  static Sky now() { int h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
    if (h >= 22 || h < 5) return new Sky(0xFF171F4A, 0xFF090C22, 0xFF000000, 0);  // night
    if (h < 7) return new Sky(0xFF34487E, 0xFF5A4A78, 0xFF000000, 1);             // early morning
    if (h < 9) return new Sky(0xFF9A4F3A, 0xFF5A3355, 0xFF000000, 2);             // sunrise
    if (h < 17) return new Sky(0xFF1F63A0, 0xFF123C66, 0xFF000000, 3);            // afternoon
    if (h < 19) return new Sky(0xFF7A3B52, 0xFF3A2551, 0xFF000000, 4);            // dusk
    return new Sky(0xFF1B2552, 0xFF0C1030, 0xFF000000, 5); }                       // evening
  // painted once into a bitmap, so scrolling only draws a single image
  final Paint scaler = new Paint(Paint.FILTER_BITMAP_FLAG);
  public void draw(Canvas c) { Rect r = getBounds(); if (r.isEmpty()) return; int cw = Math.max(1, r.width() / 2), ch = Math.max(1, r.height() / 2);
    if (cache == null || cache.getWidth() != cw || cache.getHeight() != ch) { cache = Bitmap.createBitmap(cw, ch, Bitmap.Config.ARGB_8888); cache.setHasAlpha(false); Canvas cc = new Canvas(cache); cc.scale(.5f, .5f); paint(cc, r.width(), r.height()); }
    c.drawBitmap(cache, null, r, scaler); }
  void paint(Canvas c, float w, float h) {
    p.setShader(new LinearGradient(0, 0, w, h, colors, new float[] {0, .5f, 1}, Shader.TileMode.CLAMP)); c.drawRect(0, 0, w, h, p); p.setShader(null);
    Random g = new Random(7);
    switch (phase) {
      case 0: moon(c, .82f * w, .12f * h, .04f * w, 235); stars(c, g, w, h, 42, 255); break;
      case 1: moon(c, .85f * w, .10f * h, .03f * w, 150); stars(c, g, w, h, 8, 180); glow(c, .1f * w, h, .6f * w, 0xE58C8C, 70); break;
      case 2: glow(c, .78f * w, .86f * h, .42f * w, 0xFFB45A, 130); disc(c, .78f * w, .86f * h, .06f * w, 0xFFD58A); cloud(c, .12f * w, .17f * h, .16f * w, 55); cloud(c, .62f * w, .33f * h, .11f * w, 40); hills(c, w, h, 0x1A0E1C, 150); break;
      case 3: glow(c, .84f * w, .12f * h, .26f * w, 0xFFF2B0, 100); disc(c, .84f * w, .12f * h, .045f * w, 0xFFF6CC); cloud(c, .1f * w, .2f * h, .17f * w, 40); cloud(c, .55f * w, .4f * h, .13f * w, 32); cloud(c, .25f * w, .62f * h, .15f * w, 26); break;
      case 4: glow(c, .7f * w, .9f * h, .46f * w, 0xFF8F7A, 120); disc(c, .7f * w, .9f * h, .07f * w, 0xFFB38A); cloud(c, .15f * w, .22f * h, .15f * w, 30); stars(c, g, w, h, 6, 160); hills(c, w, h, 0x190F26, 175); break;
      case 5: stars(c, g, w, h, 20, 235); hills(c, w, h, 0x05081A, 120); break;
    }
  }
  void glow(Canvas c, float x, float y, float r, int col, int a) { p.setShader(new RadialGradient(x, y, r, (col & 0xFFFFFF) | (a << 24), col & 0xFFFFFF, Shader.TileMode.CLAMP)); c.drawCircle(x, y, r, p); p.setShader(null); }
  void disc(Canvas c, float x, float y, float r, int col) { p.setColor(0xFF000000 | col); c.drawCircle(x, y, r, p); }
  void moon(Canvas c, float x, float y, float r, int a) { Path o = new Path(), i = new Path(); o.addCircle(x, y, r, Path.Direction.CW); i.addCircle(x + r * .45f, y - r * .25f, r * .9f, Path.Direction.CW);
    o.op(i, Path.Op.DIFFERENCE); p.setColor(Color.argb(a, 243, 235, 200)); c.drawPath(o, p); }
  void star4(Canvas c, float x, float y, float r) { Path q = new Path(); q.moveTo(x, y - r); q.quadTo(x, y, x + r, y); q.quadTo(x, y, x, y + r); q.quadTo(x, y, x - r, y); q.quadTo(x, y, x, y - r); q.close(); c.drawPath(q, p); }
  void stars(Canvas c, Random g, float w, float h, int n, int a) {
    for (int i = 0; i < n; i++) { float x = g.nextFloat() * w, y = g.nextFloat() * h * .7f; boolean big = g.nextInt(100) < 30; float s = (big ? 4f + g.nextFloat() * 3f : .7f + g.nextFloat() * 1.2f) * d;
      p.setColor(Color.argb((int) (a * (.4f + .6f * g.nextFloat())), 255, 255, 255)); if (big) star4(c, x, y, s); else c.drawCircle(x, y, s, p); } }
  void cloud(Canvas c, float x, float y, float s, int a) { p.setColor(Color.argb(a, 255, 255, 255));
    c.drawCircle(x + s * .35f, y, s * .28f, p); c.drawCircle(x + s * .65f, y - s * .1f, s * .34f, p); c.drawCircle(x + s * .95f, y, s * .25f, p); c.drawRoundRect(x, y - s * .05f, x + s * 1.2f, y + s * .25f, s * .15f, s * .15f, p); }
  void hills(Canvas c, float w, float h, int col, int a) { p.setColor((col & 0xFFFFFF) | (a << 24)); Path q = new Path(); q.moveTo(0, h); q.lineTo(0, .93f * h);
    q.cubicTo(.2f * w, .88f * h, .35f * w, .97f * h, .55f * w, .92f * h); q.cubicTo(.7f * w, .88f * h, .85f * w, .95f * h, w, .9f * h); q.lineTo(w, h); q.close(); c.drawPath(q, p); }
  public void setAlpha(int a) {} public void setColorFilter(ColorFilter f) {} public int getOpacity() { return PixelFormat.OPAQUE; }
}
