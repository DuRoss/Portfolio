package com.personal.bookshelf;
import android.content.Context; import android.graphics.*; import android.view.View; import java.util.HashMap;
class Badge extends View {
  static final HashMap<String, Bitmap> made = new HashMap<String, Bitmap>(); // each number is drawn once, then reused
  String text = ""; final Paint draw = new Paint(Paint.FILTER_BITMAP_FLAG); final float d;
  Badge(Context c) { super(c); d = getResources().getDisplayMetrics().density; draw.setAlpha(204); }
  void set(String t) { if (!t.equals(text)) { text = t; invalidate(); } }
  public boolean hasOverlappingRendering() { return false; }
  protected void onDraw(Canvas c) {
    if (getWidth() == 0) return; String k = text + "/" + getWidth(); Bitmap b = made.get(k); if (b == null) made.put(k, b = render()); c.drawBitmap(b, 0, 0, draw); }
  Bitmap render() {
    Bitmap out = Bitmap.createBitmap(getWidth(), getHeight(), Bitmap.Config.ARGB_8888); Canvas c = new Canvas(out); Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    float r = (getWidth() / 2f - 4 * d) * .9f, x = getWidth() - 4 * d - r, y = getHeight() - 4 * d - r;
    p.setColor(Color.WHITE); p.setShadowLayer(3 * d, 0, d, 0x66000000); c.drawCircle(x, y, r, p); p.clearShadowLayer();
    p.setTypeface(Chrome.font(getContext())); p.setTextAlign(Paint.Align.CENTER); p.setTextSize(r * 1.05f); Rect box = new Rect(); p.getTextBounds("0", 0, 1, box);
    p.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_OUT)); p.setColor(Color.BLACK); c.drawText(text, x, y - box.exactCenterY(), p);
    p.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_OVER)); p.setColor(0x73000000); c.drawCircle(x, y, r - d, p);
    return out;
  }
}
