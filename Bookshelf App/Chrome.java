package com.personal.bookshelf;
import android.content.*; import android.graphics.*; import android.graphics.drawable.GradientDrawable; import android.view.*; import android.widget.*;
import java.util.*;
class Chrome extends FrameLayout {
  final Main m; final Main.Reader r; ImageView mark; View toggle; final TextView label; final SeekBar seek; final ImageView peek; View pages; boolean only;
  static Typeface face; static Typeface font(Context x) { if (face == null) face = Typeface.createFromAsset(x.getAssets(), "head.ttf"); return face; }
  static ImageView icon(Main m, String name, String desc, final Runnable go) {
    ImageView v = new ImageView(m); v.setImageResource(m.res(name)); v.setColorFilter(accent()); v.setContentDescription(desc); v.setPadding(m.dp(10), m.dp(10), m.dp(10), m.dp(10));
    GradientDrawable g = new GradientDrawable(); g.setColor(pillBg()); g.setCornerRadius(m.dp(20)); v.setBackground(g);
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(m.dp(40), m.dp(40)); p.leftMargin = m.dp(10); v.setLayoutParams(p);
    v.setOnClickListener(new OnClickListener() { public void onClick(View x) { go.run(); }}); return v; }
  static int theme; static boolean dark; static final String[] NAMES = {"Light", "Dark", "Warm", "Royal Navy", "Hunter Green", "Dynamic"};
  static void setTheme(int t) { theme = t; dark = t != 0 && t != 2; }
  static int color(int light, int night) {
    if (dark) return night;
    if (theme == 2) { if (light == 0xFFF6F6F8) return 0xFFF4EEE2; if (light == 0xFFFFFFFF) return 0xFFFBF7EE; if (light == 0xFFE8EDF8) return 0xFFEAE1CF; if (light == 0xFFE2E2E7) return 0xFFE4DAC6;
      if (light == 0xFF1C1C1E) return 0xFF2E2922; if (light == 0xFF1D4ED8) return 0xFF8A5A2B; if (light == 0xF5FFFFFF) return 0xF5FBF7EE; }
    return light; }
  static void tint(SeekBar b) { android.content.res.ColorStateList a = android.content.res.ColorStateList.valueOf(accent()); b.setProgressTintList(a); b.setThumbTintList(a); b.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf((accent() & 0xFFFFFF) | 0x44000000)); }
  static void tint(Switch w) { int[][] st = {{android.R.attr.state_checked}, {}}; w.setThumbTintList(new android.content.res.ColorStateList(st, new int[] {accent(), 0xFF9E9E9E})); w.setTrackTintList(new android.content.res.ColorStateList(st, new int[] {(accent() & 0xFFFFFF) | 0x66000000, 0x44808080})); }
  static boolean sky() { return theme >= 3; }
  static int pillBg() { return sky() ? 0x26FFFFFF : color(0xFFE8EDF8, 0xFF2A3042); }
  static int accent() { return theme == 3 ? 0xFFAFC6FF : theme == 4 ? 0xFFA9E3C2 : theme == 5 ? 0xFFCFD8FF : color(0xFF1D4ED8, 0xFF9DB8FF); }
  static int strong() { return theme == 2 ? 0xFF8A5A2B : theme == 4 ? 0xFF2F8F5B : 0xFF2563EB; }
  static int card() { return theme == 3 ? 0xFF0B1730 : theme == 4 ? 0xFF0D2016 : theme == 5 ? 0xFF10152E : color(0xFFFFFFFF, 0xFF1F1F23); }
  static int bar() { return sky() ? card() : color(0xFFFFFFFF, 0xFF1C1C1E); }
  static int barSoft() { return sky() ? (card() & 0xFFFFFF) | 0xF5000000 : color(0xF5FFFFFF, 0xF51C1C1E); }
  static android.graphics.drawable.Drawable backdrop() {
    switch (theme) { case 3: return new Sky(0xFF123A78, 0xFF0A2147, 0xFF000000, -1); case 4: return new Sky(0xFF2B6A49, 0xFF123524, 0xFF000000, -1); case 5: return Sky.now();
      default: return new android.graphics.drawable.ColorDrawable(color(0xFFF6F6F8, 0xFF121214)); } }
  static int edge(boolean top) { android.graphics.drawable.Drawable d = backdrop(); if (d instanceof Sky) return top ? ((Sky) d).colors[0] : 0xFF000000; return color(0xFFF6F6F8, 0xFF121214); }
  static TextView pill(final Main m, String s, final Runnable go) {
    TextView t = new TextView(m); t.setText(s); t.setTextSize(15); t.setTypeface(font(m)); t.setIncludeFontPadding(false); t.setTextColor(accent()); t.setPadding(m.dp(18), m.dp(11), m.dp(18), m.dp(11));
    GradientDrawable g = new GradientDrawable(); g.setColor(pillBg()); g.setCornerRadius(m.dp(20)); t.setBackground(g);
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2); p.leftMargin = m.dp(10); t.setLayoutParams(p);
    t.setOnClickListener(new OnClickListener() { public void onClick(View v) { go.run(); }}); return t; }
  LinearLayout panel(int gravity) { LinearLayout l = new LinearLayout(m); l.setGravity(16); l.setPadding(m.dp(m.phone() ? 12 : 24), m.dp(14), m.dp(m.phone() ? 12 : 24), m.dp(14)); l.setBackgroundColor(barSoft()); l.setClickable(true);
    addView(l, new LayoutParams(-1, -2, gravity)); return l; }
  Chrome(final Main main, final Main.Reader reader) {
    super(main); m = main; r = reader;
    LinearLayout top = panel(Gravity.TOP); topBar = top; top.setBackgroundColor(bar());
    top.addView(icon(m, "back", "Back to library", new Runnable() { public void run() { m.onBackPressed(); }}));
    top.addView(new View(m), new LinearLayout.LayoutParams(0, 1, 1));
    Runnable cyc = new Runnable() { public void run() { r.spread = !r.spread; r.scale = 1; r.tx = r.ty = 0; r.invalidate(); update(); }};
    Runnable toc = new Runnable() { public void run() { only = false; openPages(); }}, bms = new Runnable() { public void run() { only = true; openPages(); }};
    if (m.phone()) { toggle = icon(m, "pages", "Spread or page", cyc); top.addView(toggle); top.addView(icon(m, "grid", "Contents", toc)); top.addView(icon(m, "bookmarks", "Bookmarks", bms)); }
    else { toggle = pill(m, "Spread", cyc); top.addView(toggle); top.addView(pill(m, "Contents", toc)); top.addView(pill(m, "Bookmarks", bms)); }
    top.addView(icon(m, "swap", "Reading order", new Runnable() { public void run() { r.rtl = !r.rtl; m.prefs.edit().putBoolean("rtl:" + r.id, r.rtl).apply(); r.scale = 1; r.tx = r.ty = 0; r.invalidate(); update();
      Toast.makeText(m, r.rtl ? "Reading order: right to left" : "Reading order: left to right", 0).show(); }}));
    mark = icon(m, "mark", "Bookmark this page", new Runnable() { public void run() { Set<String> s = marks(); String p = "" + r.start(); if (!s.remove(p)) s.add(p);
      m.prefs.edit().putStringSet("bm:" + r.id, s).apply(); update(); r.invalidate(); }});
    top.addView(mark);
    LinearLayout bottom = panel(Gravity.BOTTOM);
    label = m.text(14); bottom.addView(label);
    seek = new SeekBar(m); tint(seek); bottom.addView(seek, new LinearLayout.LayoutParams(0, -2, 1)); seek.setMax(r.book.count - 1);
    peek = new ImageView(m); peek.setVisibility(GONE); LayoutParams p = new LayoutParams(m.dp(180), m.dp(250), Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL); p.bottomMargin = m.dp(100); addView(peek, p);
    seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
      public void onProgressChanged(SeekBar s, int i, boolean user) { if (user) { label.setText("Page " + (i + 1)); peek.setVisibility(VISIBLE); thumb(i, peek); } }
      public void onStartTrackingTouch(SeekBar s) {}
      public void onStopTrackingTouch(SeekBar s) { peek.setVisibility(GONE); jump(s.getProgress()); }});
    update();
  }
  Set<String> marks() { return new HashSet<String>(m.prefs.getStringSet("bm:" + r.id, new HashSet<String>())); }
  void update() { label.setText("Page " + (r.start() + 1) + " of " + r.book.count); seek.setProgress(r.start()); mark.setImageResource(m.res(marks().contains("" + r.start()) ? "marked" : "mark")); String nm = r.spread ? "Page" : "Spread"; if (toggle instanceof TextView) ((TextView) toggle).setText(nm); else toggle.setContentDescription(nm); seek.setScaleX(r.rtl ? -1 : 1); refreshOffer(); }
  void jump(int i) { r.page = i; r.scale = 1; r.tx = r.ty = 0; m.prefs.edit().putInt(r.id, i).apply(); if (r.next(r.start()) >= r.book.count) m.prefs.edit().putBoolean("done:" + r.id, true).apply(); r.invalidate(); update(); }
  void thumb(final int i, final ImageView v) { v.setTag(i); final String k = r.id + "#" + i; Bitmap hit = Main.pageThumbs.get(k); if (hit != null) { v.setImageBitmap(hit); return; }
    r.bg.execute(new Runnable() { public void run() {
      if (!Integer.valueOf(i).equals(v.getTag())) return;
      try { final Bitmap b = m.thumb(r.book, new java.io.File(r.id), i); Main.pageThumbs.put(k, b); v.post(new Runnable() { public void run() { if (Integer.valueOf(i).equals(v.getTag())) v.setImageBitmap(b); }}); }
      catch (Throwable e) { android.util.Log.w("Bookshelf", e); } }}); }
  LinearLayout topBar; View offer; boolean quiet;
  static int solidPill() { int p = pillBg(); if ((p >>> 24) == 255) return p; int b = bar(); float a = (p >>> 24) / 255f;
    return 0xFF000000 | (int) (((b >> 16) & 255) * (1 - a) + ((p >> 16) & 255) * a) << 16 | (int) (((b >> 8) & 255) * (1 - a) + ((p >> 8) & 255) * a) << 8 | (int) ((b & 255) * (1 - a) + (p & 255) * a); }
  void hideOffer() { if (offer != null) { removeView(offer); offer = null; } }
  void refreshOffer() {
    if (getVisibility() != VISIBLE || r.next(r.start()) < r.book.count) { quiet = false; hideOffer(); return; }
    if (quiet || offer != null || getHeight() == 0) return;
    final java.io.File cur = new java.io.File(r.id), dir = cur.getParentFile(); Set<String> src = m.sources();
    if (dir == null || src.contains(cur.getPath()) || src.contains(dir.getPath())) return;
    List<java.io.File> sib = Main.list(dir); int at = sib.indexOf(cur); java.io.File found = null;
    for (int i = at + 1; at >= 0 && i < sib.size(); i++) if (!Main.folder(sib.get(i))) { found = sib.get(i); break; }
    if (found == null) return; final java.io.File target = found; final int cht = Math.max(m.dp(140), Math.min(m.dp(375), getHeight() - m.dp(240))), w = cht * 260 / 375;
    FrameLayout dim = new FrameLayout(m); dim.setBackgroundColor(0xCC000000);
    LinearLayout col = new LinearLayout(m); col.setOrientation(1); col.setGravity(Gravity.CENTER_HORIZONTAL);
    final ImageView cover = new ImageView(m); cover.setScaleType(ImageView.ScaleType.CENTER_CROP); cover.setBackgroundColor(0xFF2C2C2E); cover.setClipToOutline(true);
    cover.setOutlineProvider(new ViewOutlineProvider() { public void getOutline(View x, Outline o) { o.setRoundRect(0, 0, x.getWidth(), x.getHeight(), m.dp(10)); }});
    cover.setTag(target); Bitmap hit = Main.covers.get(target.getPath()); if (hit != null) cover.setImageBitmap(hit); else m.thumbs.execute(new Runnable() { public void run() { m.cover(target, cover); }});
    col.addView(cover, w, cht);
    TextView name = m.text(14); name.setTextColor(0xCCFFFFFF); name.setText(target.getName().replaceAll("\\.\\w+$", "")); name.setSingleLine(); name.setEllipsize(android.text.TextUtils.TruncateAt.END); name.setGravity(1); name.setPadding(0, m.dp(14), 0, m.dp(18)); col.addView(name, w, -2);
    LinearLayout buttons = new LinearLayout(m);
    TextView back = pill(m, "\u2039  Go back", new Runnable() { public void run() { quiet = true; hideOffer(); }});
    final TextView next = pill(m, "Read next  \u203A", new Runnable() { public void run() { hideOffer(); m.openNext(target); }});
    for (TextView b : new TextView[] {back, next}) { b.setGravity(Gravity.CENTER); ((GradientDrawable) b.getBackground()).setColor(solidPill());
      LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1); if (b == next) lp.leftMargin = m.dp(12); b.setLayoutParams(lp); buttons.addView(b); }
    col.addView(buttons, w, -2);
    dim.addView(col, new LayoutParams(-2, -2, Gravity.CENTER)); addView(dim, 0, new LayoutParams(-1, -1)); offer = dim;
  }
  void closePages() { removeView(pages); pages = null; }
  void openPages() {
    if (pages != null) closePages();
    final List<Integer> n = new ArrayList<Integer>(); if (only) { for (String s : marks()) n.add(Integer.parseInt(s)); Collections.sort(n); } else for (int i = 0; i < r.book.count; i++) n.add(i);
    LinearLayout box = new LinearLayout(m); box.setOrientation(1); box.setBackground(backdrop()); box.setClickable(true); box.setPadding(m.M(), m.dp(28), m.M(), 0);
    LinearLayout head = new LinearLayout(m); head.setGravity(16);
    TextView t = m.text(18); t.setTypeface(font(m)); t.setAllCaps(true); t.setIncludeFontPadding(false); t.setText(!only ? "Contents" : n.isEmpty() ? "No bookmarks yet" : "Bookmarks"); head.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
    head.setPadding(0, 0, 0, m.dp(14)); head.addView(icon(m, "close", "Close", new Runnable() { public void run() { closePages(); }})); box.addView(head);
    GridView g = new GridView(m); g.setNumColumns(-1); g.setColumnWidth(m.dp(150)); g.setVerticalSpacing(m.dp(20)); g.setHorizontalSpacing(m.dp(20)); g.setPadding(0, 0, 0, m.dp(24)); g.setClipToPadding(false);
    g.setAdapter(new BaseAdapter() { public int getCount() { return n.size(); } public Object getItem(int i) { return n.get(i); } public long getItemId(int i) { return i; }
      public View getView(int i, View v, ViewGroup x) {
        if (v == null) { LinearLayout l = new LinearLayout(m); l.setOrientation(1); l.addView(new ImageView(m), -1, m.dp(210)); TextView c = m.text(13); c.setGravity(1); l.addView(c, -1, -2); v = l; }
        ImageView im = (ImageView) ((ViewGroup) v).getChildAt(0); im.setImageDrawable(null); thumb(n.get(i), im); ((TextView) ((ViewGroup) v).getChildAt(1)).setText("" + (n.get(i) + 1)); return v; }});
    g.setOnItemClickListener(new AdapterView.OnItemClickListener() { public void onItemClick(AdapterView<?> a, View v, int i, long id) { jump(n.get(i)); closePages(); }});
    box.addView(g); if (!only) g.setSelection(r.start()); pages = box; addView(box, -1, -1);
  }
}
