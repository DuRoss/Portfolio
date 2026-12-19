package com.personal.bookshelf;
import android.animation.*; import android.app.*; import android.content.*; import android.graphics.*; import android.graphics.pdf.PdfRenderer;
import android.net.Uri; import android.os.*; import android.provider.Settings; import android.util.LruCache; import android.view.*; import android.widget.*;
import java.io.*; import java.util.*; import java.util.concurrent.*; import java.util.zip.*;

public class Main extends Activity {
  File root, dir; SharedPreferences prefs; TextView title; ListView grid; LinearLayout recent; FrameLayout frame; Reader reader; Chrome bar; boolean listMode; View sheet; File series;
  List<File> items = new ArrayList<File>(); final ExecutorService thumbs = Executors.newFixedThreadPool(2);

  public void onCreate(Bundle s) {
    prefs = getSharedPreferences("p", 0);
    Chrome.setTheme(prefs.getInt("theme", prefs.getBoolean("dark", (getResources().getConfiguration().uiMode & 48) == 32) ? 1 : 0));
    activityTheme(); super.onCreate(s); lastWidth = getResources().getConfiguration().screenWidthDp; build(); trimCache();
  }
  void activityTheme() { setTheme(Chrome.dark ? android.R.style.Theme_Material_NoActionBar : android.R.style.Theme_Material_Light_NoActionBar); }
  LinearLayout lib;
  void build() {
    shownRecent = null; sheet = null; panel = null; searchOpen = false; searchText = ""; active = adapter; welcome = null; tourView = null;
    lib = new LinearLayout(this); lib.setOrientation(1); lib.setBackgroundColor(0); getWindow().setBackgroundDrawable(Chrome.backdrop()); listMode = prefs.getBoolean("list", false);
    getWindow().setStatusBarColor(0); getWindow().setStatusBarContrastEnforced(false);
    title = text(30); title.setTypeface(Chrome.font(this)); title.setSingleLine(); title.setAllCaps(true); title.setIncludeFontPadding(false);
    title.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
      if (!Environment.isExternalStorageManager()) startActivity(new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:" + getPackageName()))); }});
    grid = new ListView(this); grid.setScrollingCacheEnabled(false); grid.setDivider(null); grid.setSelector(new android.graphics.drawable.ColorDrawable(0));
    recent = new LinearLayout(this); recent.setOrientation(1); grid.addHeaderView(recent, null, false);
    adapter.registerDataSetObserver(new android.database.DataSetObserver() { public void onChanged() { rows.notifyDataSetChanged(); }});
    LinearLayout head = new LinearLayout(this); header = head; head.setGravity(16); head.setPadding(M(), dp(24), M(), dp(16));
    head.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
    mode = Chrome.icon(this, listMode ? "grid" : "list", "Grid or list view", new Runnable() { public void run() { listMode = !listMode; prefs.edit().putBoolean("list", listMode).apply(); mode.setImageResource(res(listMode ? "grid" : "list")); layout(); }}); head.addView(mode);
    final ImageView[] srt = new ImageView[1];
    srt[0] = Chrome.icon(this, "sort", "Sort books", new Runnable() { public void run() { sortMenu(srt[0]); }}); head.addView(srt[0]);
    final ImageView[] pal = new ImageView[1];
    pal[0] = Chrome.icon(this, "palette", "Choose a theme", new Runnable() { public void run() { themeMenu(pal[0]); }}); head.addView(pal[0]);
    head.addView(Chrome.icon(this, "search", "Search", new Runnable() { public void run() { toggleSearch(); }}));
    head.addView(Chrome.icon(this, "gear", "Settings", new Runnable() { public void run() { settings(); }}));
    grid.setPadding(0, 0, 0, dp(40)); recent.setPadding(M(), 0, M(), 0); grid.setClipToPadding(false); layout();
    lib.addView(headView(head)); lib.addView(searchBar()); lib.addView(grid, -1, -1);
    frame = new FrameLayout(this); frame.addView(lib); setContentView(frame);
    getWindow().setNavigationBarColor(0); getWindow().setNavigationBarContrastEnforced(false); getWindow().getInsetsController().setSystemBarsAppearance(Chrome.dark ? 0 : 24, 24);
  }
  protected void onResume() {
    super.onResume(); if (lib != null && Chrome.theme == 5) getWindow().setBackgroundDrawable(Chrome.backdrop());
    if (reader != null) return;
    maybeWelcome();
    if (!Environment.isExternalStorageManager()) { title.setText("Tap here to allow file access"); return; }
    listings.clear(); kinds.clear(); root = null;
    for (File f : getExternalFilesDirs(null)) { if (f == null) continue; String p = f.getPath();
      File b = new File(p.substring(0, p.indexOf("/Android")), "Books");
      if (b.isDirectory() && (root == null || !p.startsWith("/storage/emulated"))) root = b; }
    String chosen = prefs.getString("root", null); if (chosen != null && new File(chosen).isDirectory()) root = new File(chosen);
    if (!prefs.contains("sources") && root != null) prefs.edit().putStringSet("sources", sources()).apply();
    show(null); if (panel != null || prefs.getBoolean("reopen", false)) { prefs.edit().remove("reopen").apply(); settings(); }
  }
  Set<String> sources() {
    Set<String> v = prefs.getStringSet("sources", null); if (v != null) return new HashSet<String>(v);
    v = new HashSet<String>(prefs.getStringSet("added", new HashSet<String>())); if (root != null) v.add(root.getPath()); return v; }
  void show(File d) { items.clear();
    for (String p : sources()) { File f = new File(p); if (f.isDirectory()) { for (File x : list(f)) if (!items.contains(x)) items.add(x); } else if (f.exists() && !items.contains(f)) items.add(f); }
    final int sort = prefs.getInt("sort", 0);
    Collections.sort(items, new Comparator<File>() { public int compare(File a, File b) {
      int r = 0; if (sort == 1) r = Long.compare(prefs.getLong("t:" + b.getPath(), 0), prefs.getLong("t:" + a.getPath(), 0));
      if (sort == 2) r = (folder(b) ? n(b) : 1) - (folder(a) ? n(a) : 1);
      if (r != 0) return r; if (folder(a) != folder(b)) return folder(a) ? -1 : 1; return sortKey(a.getName()).compareTo(sortKey(b.getName())); }});
    title.setText(items.isEmpty() ? "Add books in Settings" : greeting()); adapter.notifyDataSetChanged(); if (searchText.isEmpty()) recents(); else doSearch(searchText); preload(new ArrayList<File>(items)); }
  View welcome, tourView; String[][] tourText; View[] tourViews; boolean readerTour, resetAsk; LinearLayout header;
  ImageView searchClear; Shelf active; String searchText = ""; boolean searchOpen; LinearLayout searchBox; EditText searchEdit;
  View searchBar() {
    searchBox = new LinearLayout(this); searchBox.setPadding(M(), 0, M(), 0); searchBox.setVisibility(View.GONE);
    searchEdit = new EditText(this); searchEdit.setHint("Search books and series"); searchEdit.setSingleLine(); searchEdit.setTextSize(16); searchEdit.setPadding(dp(20), 0, dp(44), 0);
    searchEdit.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH); searchEdit.setTextColor(Chrome.color(0xFF1C1C1E, 0xFFECECF0)); searchEdit.setHintTextColor(0x99808080);
    android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable(); g.setColor(Chrome.pillBg()); g.setCornerRadius(dp(22)); searchEdit.setBackground(g);
    searchEdit.addTextChangedListener(new android.text.TextWatcher() { public void beforeTextChanged(CharSequence a, int b, int c, int d) {} public void onTextChanged(CharSequence a, int b, int c, int d) {}
      public void afterTextChanged(android.text.Editable e) { searchClear.setVisibility(e.length() > 0 ? View.VISIBLE : View.GONE); doSearch(e.toString()); }});
    searchEdit.setOnEditorActionListener(new TextView.OnEditorActionListener() { public boolean onEditorAction(TextView v, int a, android.view.KeyEvent e) { keys(false); return true; }});
    FrameLayout wrap = new FrameLayout(this); wrap.addView(searchEdit, -1, dp(44));
    searchClear = new ImageView(this); searchClear.setImageResource(res("close")); searchClear.setColorFilter(Chrome.accent()); searchClear.setPadding(dp(13), dp(13), dp(13), dp(13)); searchClear.setContentDescription("Clear search"); searchClear.setVisibility(View.GONE);
    searchClear.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { searchEdit.setText(""); }});
    wrap.addView(searchClear, new FrameLayout.LayoutParams(dp(44), dp(44), Gravity.END));
    searchBox.addView(wrap, -1, dp(44)); return searchBox; }
  void keys(boolean show) { android.view.inputmethod.InputMethodManager im = (android.view.inputmethod.InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
    if (show) im.showSoftInput(searchEdit, 0); else im.hideSoftInputFromWindow(searchEdit.getWindowToken(), 0); }
  void toggleSearch() {
    searchOpen = !searchOpen; final int full = dp(60), from = searchOpen ? 0 : full, to = searchOpen ? full : 0;
    if (searchOpen) { searchBox.setVisibility(View.VISIBLE); searchEdit.requestFocus(); keys(true); } else { searchEdit.setText(""); keys(false); }
    ValueAnimator a = ValueAnimator.ofInt(from, to); a.setDuration(220);
    a.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() { public void onAnimationUpdate(ValueAnimator v) { int h = (Integer) v.getAnimatedValue(); ViewGroup.LayoutParams lp = searchBox.getLayoutParams(); lp.height = h; searchBox.setLayoutParams(lp); searchBox.setAlpha(h / (float) full); }});
    a.addListener(new AnimatorListenerAdapter() { public void onAnimationEnd(Animator x) { if (!searchOpen) searchBox.setVisibility(View.GONE); }}); a.start(); }
  static String norm(String t) { return t.toLowerCase().replaceAll("[^\\p{L}\\p{N}]+", " ").trim(); }
  // a series that matches is shown as the series; otherwise matching books inside it are shown
  void find(File f, String[] toks, List<File> out) {
    String n = norm(folder(f) ? f.getName() : f.getName().replaceAll("\\.\\w+$", "")); boolean all = true; for (String t : toks) if (!n.contains(t)) { all = false; break; }
    if (all) { out.add(f); return; } if (folder(f)) for (File x : list(f)) find(x, toks, out); }
  void doSearch(String q) {
    searchText = q.trim();
    if (searchText.isEmpty()) { active = adapter; rows.notifyDataSetChanged(); recents(); return; }
    String[] toks = norm(searchText).split(" "); List<File> out = new ArrayList<File>(); for (File f : items) find(f, toks, out);
    active = new Shelf(out, false); recents(); rows.notifyDataSetChanged();
    if (out.isEmpty()) { TextView t = text(16); t.setText("No matches"); t.setAlpha(.7f); t.setPadding(0, dp(8), 0, dp(8)); recent.addView(t); }
  }
  void chips(LinearLayout box, int wide, final Runnable refresh) {
    LinearLayout line = null; int used = 0; List<String> all = new ArrayList<String>(sources()); Collections.sort(all);
    for (final String p : all) { String name = new File(p).getName(); if (name.length() > 28) name = name.substring(0, 27) + "\u2026";
      TextView chip = Chrome.pill(this, name + "   \u2715", new Runnable() { public void run() { Set<String> v = sources(); v.remove(p); prefs.edit().putStringSet("sources", v).apply(); layout(); show(null); refresh.run(); }});
      chip.measure(0, 0); int w = chip.getMeasuredWidth() + dp(10);
      if (line == null || used + w > wide - dp(48)) { line = row(box, null); line.setPadding(0, dp(4), 0, dp(4)); used = 0; }
      if (line.getChildCount() == 0) ((LinearLayout.LayoutParams) chip.getLayoutParams()).leftMargin = 0;
      line.addView(chip); used += w; } }
  TextView pillAt(LinearLayout r, String t, Runnable go, int fill) {
    TextView p = Chrome.pill(this, t, go); if (r.getChildCount() == 0) ((LinearLayout.LayoutParams) p.getLayoutParams()).leftMargin = 0;
    if (fill != 0) { ((android.graphics.drawable.GradientDrawable) p.getBackground()).setColor(fill); p.setTextColor(Color.WHITE); } r.addView(p); return p; }
  void resetApp() {
    prefs.edit().clear().commit(); covers.evictAll(); pageThumbs.evictAll(); listings.clear(); kinds.clear(); Badge.made.clear();
    for (File d : new File[] {getCacheDir(), getFilesDir(), new File(getFilesDir(), "custom")}) { File[] all = d.listFiles(); if (all != null) for (File f : all) if (f.isFile()) f.delete(); }
    resetAsk = false; recreate(); }
  void closeWelcome() { if (welcome != null) { frame.removeView(welcome); welcome = null; bars(); } }
  void maybeWelcome() { if (tourView == null && (welcome != null || !prefs.getBoolean("welcomed", false))) showWelcome(); }
  void finishWelcome(boolean tour) {
    prefs.edit().putBoolean("welcomed", true).putBoolean("tourLib", tour).putBoolean("tourRead", tour).apply(); closeWelcome();
    if (tour) frame.postDelayed(new Runnable() { public void run() { libTour(); }}, 250); }
  void showWelcome() {
    closeWelcome();
    FrameLayout dim = new FrameLayout(this); dim.setBackgroundColor(0xCC000000); dim.setClickable(true);
    LinearLayout box = new LinearLayout(this); box.setOrientation(1); box.setPadding(dp(32), dp(32), dp(32), dp(28));
    ScrollView sv = new ScrollView(this); sv.addView(box); android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable(); g.setColor(Chrome.card()); g.setCornerRadius(dp(24)); sv.setBackground(g); sv.setClipToOutline(true);
    box.addView(heading("Welcome", 22));
    TextView body = text(15); body.setLineSpacing(0, 1.15f); body.setPadding(0, dp(14), 0, dp(8));
    body.setText("Bookshelf reads your comics, manga and PDF books straight from folders on your tablet.\n\nThe folders and books you choose are your library sources. Add as many as you like, and change them any time in Settings."); box.addView(body);
    if (!Environment.isExternalStorageManager()) { TextView need = text(15); need.setText("First, let Bookshelf read your files."); need.setPadding(0, dp(8), 0, 0); box.addView(need);
      pillAt(row(box, null), "Allow file access", new Runnable() { public void run() { startActivity(new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:" + getPackageName()))); }}, 0); }
    LinearLayout add = row(box, null);
    pillAt(add, "+ Add folder", new Runnable() { public void run() { startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE), 1); }}, 0);
    pillAt(add, "+ Add books", new Runnable() { public void run() { startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*").putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true), 3); }}, 0);
    TextView src = heading("Library sources", 13); src.setTextColor(Chrome.accent()); src.setPadding(0, dp(14), 0, dp(6)); box.addView(src);
    if (sources().isEmpty()) { TextView none = text(14); none.setAlpha(.7f); none.setText("No sources added yet"); box.addView(none); }
    else chips(box, Math.min(dp(560), getResources().getDisplayMetrics().widthPixels - dp(48)) - dp(16), new Runnable() { public void run() { showWelcome(); }});
    LinearLayout end = row(box, null); end.setPadding(0, dp(22), 0, 0);
    pillAt(end, "Start reading", new Runnable() { public void run() { finishWelcome(false); }}, 0); pillAt(end, "Take the tour", new Runnable() { public void run() { finishWelcome(true); }}, Chrome.strong());
    dim.addView(sv, new FrameLayout.LayoutParams(Math.min(dp(560), getResources().getDisplayMetrics().widthPixels - dp(48)), -2, Gravity.CENTER)); welcome = dim; frame.addView(dim); bars(); }
  void libTour() { LinearLayout h = header; if (h == null || reader != null) return;
    startTour(false, new String[][] {{"Grid or list", "Switch between a grid of covers and a simple list."}, {"Sort", "Order your library by name, most recently read, or number of books."},
      {"Themes", "Choose Light, Dark, Warm, Royal Navy, Hunter Green or Dynamic, which follows the time of day."}, {"Search", "Find a series or a book. If a series name matches you will see the series, otherwise matching books appear."},
      {"Settings", "Add or remove library sources, set grid columns, page turn style, reading order and more."},
      {"Series and Continue Reading", "Tap a series to open it. Press and hold any cover to pick a cover from a photo, or to set a series cover. Continue Reading keeps your latest books handy."}},
      new View[] {headIcons[0], headIcons[1], headIcons[2], headIcons[3], headIcons[4], null}); }
  void readerTour() { if (reader == null || bar == null) return; bar.setVisibility(View.VISIBLE); bar.update(); LinearLayout t = bar.topBar;
    startTour(true, new String[][] {{"Reading", "Swipe or tap the left and right sides to turn pages. Tap the middle to show or hide these controls. Pinch to zoom, or press and hold for a magnifier."},
      {"Back", "Return to your library. Your place is saved automatically."}, {"Spread or page", "In landscape, switch between a two-page spread and single pages. Covers stay on their own."},
      {"Contents", "See every page as a thumbnail and jump straight to one."}, {"Bookmarks", "Open the pages you have bookmarked."}, {"Reading order", "Switch between left to right and right to left, for manga. It is remembered for each book."},
      {"Bookmark", "Bookmark the page you are on."}, {"Timeline", "Drag the slider to move quickly through the book."}},
      new View[] {null, t.getChildAt(0), bar.toggle, t.getChildAt(3), t.getChildAt(4), t.getChildAt(5), bar.mark, bar.seek}); }
  void startTour(boolean reader, String[][] text, View[] views) { readerTour = reader; tourText = text; tourViews = views; tourStep(0); }
  void endTour() { if (tourView != null) frame.removeView(tourView); tourView = null; prefs.edit().putBoolean(readerTour ? "tourRead" : "tourLib", false).apply(); if (readerTour && bar != null) bar.setVisibility(View.GONE); bars(); }
  void tourStep(final int i) {
    if (tourView != null) frame.removeView(tourView); if (i >= tourText.length) { tourView = null; endTour(); return; }
    FrameLayout dim = new FrameLayout(this); dim.setBackgroundColor(0xA6000000); dim.setClickable(true);
    View t = tourViews[i]; FrameLayout.LayoutParams cp = new FrameLayout.LayoutParams(Math.min(dp(520), getResources().getDisplayMetrics().widthPixels - dp(48)), -2, Gravity.CENTER_HORIZONTAL | Gravity.TOP);
    if (t == null) cp.gravity = Gravity.CENTER;
    else { int[] a = new int[2], b = new int[2]; t.getLocationOnScreen(a); frame.getLocationOnScreen(b); int x = a[0] - b[0], y = a[1] - b[1];
      View ring = new View(this); android.graphics.drawable.GradientDrawable rg = new android.graphics.drawable.GradientDrawable(); rg.setColor(0x33FFFFFF); rg.setStroke(dp(3), Chrome.accent()); rg.setCornerRadius(dp(24)); ring.setBackground(rg);
      FrameLayout.LayoutParams rp = new FrameLayout.LayoutParams(t.getWidth() + dp(12), t.getHeight() + dp(12)); rp.leftMargin = x - dp(6); rp.topMargin = y - dp(6); dim.addView(ring, rp);
      if (y + t.getHeight() / 2 < frame.getHeight() / 2) cp.topMargin = y + t.getHeight() + dp(28); else { cp.gravity = Gravity.CENTER_HORIZONTAL | Gravity.BOTTOM; cp.bottomMargin = frame.getHeight() - y + dp(28); } }
    LinearLayout card = new LinearLayout(this); card.setOrientation(1); card.setPadding(dp(28), dp(24), dp(28), dp(20));
    android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable(); g.setColor(Chrome.card()); g.setCornerRadius(dp(24)); card.setBackground(g); card.setClickable(true);
    card.addView(heading(tourText[i][0], 16)); TextView body = text(15); body.setLineSpacing(0, 1.15f); body.setPadding(0, dp(10), 0, 0); body.setText(tourText[i][1]); card.addView(body);
    LinearLayout foot = new LinearLayout(this); foot.setGravity(16); foot.setPadding(0, dp(18), 0, 0);
    TextView prog = text(13); prog.setAlpha(.7f); prog.setText((i + 1) + " of " + tourText.length); foot.addView(prog, new LinearLayout.LayoutParams(0, -2, 1));
    foot.addView(Chrome.pill(this, "Skip", new Runnable() { public void run() { endTour(); }}));
    TextView nx = Chrome.pill(this, i == tourText.length - 1 ? "Done" : "Next", new Runnable() { public void run() { tourStep(i + 1); }});
    ((android.graphics.drawable.GradientDrawable) nx.getBackground()).setColor(Chrome.strong()); nx.setTextColor(Color.WHITE); foot.addView(nx);
    card.addView(foot); dim.addView(card, cp); tourView = dim; frame.addView(dim); bars(); }
  boolean phone() { return getResources().getConfiguration().smallestScreenWidthDp < 600; }
  int M() { return phone() ? dp(24) : dp(48); }
  View[] headIcons;
  View headView(LinearLayout head) {
    List<View> ic = new ArrayList<View>(); for (int i = 0; i < head.getChildCount(); i++) if (head.getChildAt(i) != title) ic.add(head.getChildAt(i)); headIcons = ic.toArray(new View[0]);
    if (!phone()) return head;
    head.removeAllViews(); head.setPadding(M(), 0, M(), dp(12)); head.setGravity(Gravity.CENTER_VERTICAL);
    for (int i = 0; i < ic.size(); i++) { if (i > 0) head.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1)); View v = ic.get(i); ((LinearLayout.LayoutParams) v.getLayoutParams()).leftMargin = 0; head.addView(v); }
    title.setSingleLine(false); title.setMaxLines(2); title.setAllCaps(true); title.setPadding(M(), dp(20), M(), dp(12));
    LinearLayout wrap = new LinearLayout(this); wrap.setOrientation(1); wrap.addView(title, -1, -2); wrap.addView(head, -1, -2); return wrap; }
  String greeting() { int h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY); return h >= 5 && h < 12 ? "Good morning" : h >= 12 && h < 18 ? "Good afternoon" : "Good evening"; }
  interface Pick { void on(int i); }
  void dropdown(View anchor, final String[] names, final int on, int gravity, final Pick pick) {
    final ListPopupWindow pop = new ListPopupWindow(this); pop.setAnchorView(anchor); pop.setDropDownGravity(gravity); pop.setWidth(dp(230)); pop.setVerticalOffset(dp(6)); pop.setModal(true);
    android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable(); bg.setColor(Chrome.card()); bg.setCornerRadius(dp(6)); bg.setPadding(0, dp(6), 0, dp(6)); pop.setBackgroundDrawable(bg);
    pop.setAdapter(new BaseAdapter() {
      public int getCount() { return names.length; } public Object getItem(int i) { return names[i]; } public long getItemId(int i) { return i; }
      public View getView(int i, View v, ViewGroup p) { TextView t = (TextView) v; if (t == null) { t = text(16); t.setPadding(dp(18), dp(13), dp(18), dp(13)); }
        android.text.SpannableString sp = new android.text.SpannableString((on >= 0 ? "\u25CF  " : "") + names[i]);
        if (on >= 0) sp.setSpan(new android.text.style.ForegroundColorSpan(i == on ? Chrome.accent() : 0), 0, 1, 0); t.setText(sp); return t; }});
    pop.setOnItemClickListener(new AdapterView.OnItemClickListener() { public void onItemClick(AdapterView<?> a, View v, int i, long id) { pop.dismiss(); pick.on(i); }});
    pop.show(); }
  void sortMenu(View anchor) { dropdown(anchor, new String[] {"Name", "Recently read", "Number of books"}, prefs.getInt("sort", 0), Gravity.END, new Pick() { public void on(int i) { prefs.edit().putInt("sort", i).apply(); show(null); }}); }
  void themeMenu(View anchor) { dropdown(anchor, Chrome.NAMES, Chrome.theme, Gravity.END, new Pick() { public void on(int i) { applyTheme(i); }}); }
  void applyTheme(int t) { // rebuild in the new colors, then fade the old picture away
    if (t == Chrome.theme || reader != null) return;
    boolean wasOpen = panel != null; int at = grid.getFirstVisiblePosition();
    Bitmap old = Bitmap.createBitmap(Math.max(1, frame.getWidth()), Math.max(1, frame.getHeight()), Bitmap.Config.ARGB_8888); frame.draw(new Canvas(old));
    prefs.edit().putInt("theme", t).apply(); Chrome.setTheme(t); activityTheme(); build(); show(null); if (wasOpen) settings(); grid.setSelection(at);
    final ImageView fade = new ImageView(this); fade.setImageBitmap(old); frame.addView(fade, -1, -1);
    fade.animate().alpha(0).setDuration(450).withEndAction(new Runnable() { public void run() { frame.removeView(fade); }}).start();
  }
  void openNext(File f) { if (reader == null) return; reader.shut(); frame.removeView(reader); frame.removeView(bar); reader = null; open(f); }
  ImageView mode;
  int res(String n) { return getResources().getIdentifier(n, "drawable", getPackageName()); }
  View panel; ScrollView scroller;
  void closeSettings() { frame.removeView(panel); panel = null; resetAsk = false; bars(); }
  void change(SharedPreferences.Editor e) { e.apply(); layout(); show(null); settings(); }
  TextView heading(String x, int size) { TextView t = text(size); t.setTypeface(Chrome.font(this)); t.setText(x); t.setAllCaps(true); t.setIncludeFontPadding(false); return t; }
  LinearLayout row(LinearLayout box, String name) { LinearLayout l = new LinearLayout(this); l.setGravity(16); l.setPadding(0, dp(8), 0, dp(8)); box.addView(l, -1, -2);
    if (name != null) { TextView t = text(16); t.setText(name); l.addView(t, new LinearLayout.LayoutParams(0, -2, 1)); } return l; }
  void section(LinearLayout box, String name) { boolean later = box.getChildCount() > 1;
    if (later) { View rule = new View(this); rule.setBackgroundColor(Chrome.color(0x1F000000, 0x1FFFFFFF)); LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, dp(1)); p.topMargin = dp(24); box.addView(rule, p); }
    TextView t = heading(name, 13); t.setTextColor(Chrome.accent()); t.setPadding(0, dp(later ? 24 : 22), 0, dp(10)); box.addView(t); }
  void settings() {
    final int y = panel == null ? 0 : scroller.getScrollY(); if (panel != null) { frame.removeView(panel); panel = null; }
    int wide = Math.min(dp(600), getResources().getDisplayMetrics().widthPixels - dp(48));
    FrameLayout dim = new FrameLayout(this); dim.setBackgroundColor(0xBF000000); dim.setPadding(0, dp(40), 0, dp(40));
    dim.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { closeSettings(); }});
    LinearLayout box = new LinearLayout(this); box.setOrientation(1); box.setPadding(dp(24), dp(24), dp(24), dp(24));
    scroller = new ScrollView(this); scroller.setClickable(true); scroller.addView(box);
    android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable(); g.setColor(Chrome.card()); g.setCornerRadius(dp(24)); scroller.setBackground(g); scroller.setClipToOutline(true);
    LinearLayout top = row(box, null); top.addView(heading("Settings", 18), new LinearLayout.LayoutParams(0, -2, 1));
    top.addView(Chrome.icon(this, "close", "Close settings", new Runnable() { public void run() { closeSettings(); }}));
    section(box, "Library source");
    TextView note = text(14); note.setText("The library shows books from these. Tap \u2715 to remove one; your files are not deleted."); note.setPadding(0, 0, 0, dp(8)); box.addView(note);
    LinearLayout add = row(box, null);
    add.addView(Chrome.pill(this, "+ Add folder", new Runnable() { public void run() { startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE), 1); }}));
    add.addView(Chrome.pill(this, "+ Add books", new Runnable() { public void run() { startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*").putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true), 3); }}));
    ((LinearLayout.LayoutParams) add.getChildAt(0).getLayoutParams()).leftMargin = 0;
    chips(box, wide, new Runnable() { public void run() { settings(); }});
    section(box, "Display");
    final int cols = prefs.getInt("cols", 0);
    final TextView count = text(16); count.setText("Grid columns: " + (cols == 0 ? "Auto" : "" + cols)); box.addView(count);
    SeekBar bar = new SeekBar(this); Chrome.tint(bar); bar.setMax(4); bar.setProgress(cols == 0 ? 0 : cols - 1); bar.setPadding(dp(6), dp(14), dp(6), dp(14)); box.addView(bar, -1, -2);
    bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
      public void onProgressChanged(SeekBar b, int v, boolean user) { count.setText("Grid columns: " + (v == 0 ? "Auto" : "" + (v + 1))); }
      public void onStartTrackingTouch(SeekBar b) {}
      public void onStopTrackingTouch(SeekBar b) { change(prefs.edit().putInt("cols", b.getProgress() == 0 ? 0 : b.getProgress() + 1)); }});
    final String[] sorts = {"Name", "Recently read", "Number of books"};
    final TextView[] drop = new TextView[1];
    drop[0] = Chrome.pill(this, sorts[prefs.getInt("sort", 0)] + "  \u25BE", new Runnable() { public void run() {
      dropdown(drop[0], sorts, prefs.getInt("sort", 0), Gravity.END, new Pick() { public void on(int i) { change(prefs.edit().putInt("sort", i)); }}); }});
    row(box, "Sort by").addView(drop[0]);
    Switch keep = new Switch(this); Chrome.tint(keep); keep.setChecked(prefs.getBoolean("recent", true)); row(box, "Continue reading").addView(keep);
    keep.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { public void onCheckedChanged(CompoundButton b, boolean on) { prefs.edit().putBoolean("recent", on).apply(); recents(); }});
    section(box, "Reading");
    LinearLayout turns = row(box, "Page turn"); String[] names = {"Curl", "Slide", "None"};
    for (int i = 0; i < 3; i++) { final int n = i; TextView b = Chrome.pill(this, names[i], new Runnable() { public void run() { change(prefs.edit().putInt("anim", n)); }});
      if (prefs.getInt("anim", 0) == i) { ((android.graphics.drawable.GradientDrawable) b.getBackground()).setColor(Chrome.strong()); b.setTextColor(Color.WHITE); } turns.addView(b); }
    LinearLayout order = row(box, "Reading order"); String[] sides = {"Left to right", "Right to left"};
    for (int i = 0; i < 2; i++) { final int n = i; TextView b = Chrome.pill(this, sides[i], new Runnable() { public void run() { change(prefs.edit().putBoolean("rtlDefault", n == 1)); }});
      if (prefs.getBoolean("rtlDefault", false) == (i == 1)) { ((android.graphics.drawable.GradientDrawable) b.getBackground()).setColor(Chrome.strong()); b.setTextColor(Color.WHITE); } order.addView(b); }
    Switch awake = new Switch(this); Chrome.tint(awake); awake.setChecked(prefs.getBoolean("awake", true)); row(box, "Keep screen on").addView(awake);
    awake.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { public void onCheckedChanged(CompoundButton b, boolean on) { prefs.edit().putBoolean("awake", on).apply(); }});
    Switch loupe = new Switch(this); Chrome.tint(loupe); loupe.setChecked(prefs.getBoolean("magnify", true)); row(box, "Hold to magnify").addView(loupe);
    loupe.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() { public void onCheckedChanged(CompoundButton b, boolean on) { prefs.edit().putBoolean("magnify", on).apply(); }});
    section(box, "Themes");
    final TextView[] theme = new TextView[1];
    theme[0] = Chrome.pill(this, Chrome.NAMES[Chrome.theme] + "  \u25BE", new Runnable() { public void run() { themeMenu(theme[0]); }});
    row(box, "Appearance").addView(theme[0]);
    section(box, "Backup and storage");
    LinearLayout bk = row(box, "Settings and reading progress");
    pillAt(bk, "Export", new Runnable() { public void run() { startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("application/json").putExtra(Intent.EXTRA_TITLE, "bookshelf-backup.json"), 4); }}, 0);
    pillAt(bk, "Import", new Runnable() { public void run() { startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"), 5); }}, 0);
    final TextView[] lim = new TextView[1];
    lim[0] = Chrome.pill(this, LIMIT_NAMES[Math.min(Math.max(prefs.getInt("cacheLimit", 2), 0), LIMITS.length - 1)] + "  \u25BE", new Runnable() { public void run() {
      dropdown(lim[0], LIMIT_NAMES, prefs.getInt("cacheLimit", 2), Gravity.END, new Pick() { public void on(int i) { prefs.edit().putInt("cacheLimit", i).apply(); trimCache(); settings(); }}); }});
    row(box, "Thumbnail cache limit").addView(lim[0]);
    pillAt(row(box, "Thumbnail cache (" + String.format("%.1f MB", cacheBytes() / 1048576f) + ")"), "Clear", new Runnable() { public void run() { clearThumbs(); settings(); }}, 0);
    pillAt(row(box, "Custom covers"), "Reset all", new Runnable() { public void run() { resetCovers(); Toast.makeText(Main.this, "Custom covers reset", 0).show(); }}, 0);
    section(box, "Help");
    pillAt(row(box, "Welcome tour"), "Take the tour", new Runnable() { public void run() { prefs.edit().putBoolean("tourLib", true).putBoolean("tourRead", true).apply(); closeSettings(); frame.postDelayed(new Runnable() { public void run() { libTour(); }}, 250); }}, 0);
    if (!resetAsk) pillAt(row(box, "Reset app and cache"), "Reset", new Runnable() { public void run() { resetAsk = true; settings(); }}, 0);
    else { TextView warn = text(14); warn.setText("This clears your sources, settings, custom covers and cache, then shows the welcome tour again. Your books are not touched."); box.addView(warn);
      LinearLayout ask = row(box, null); pillAt(ask, "Cancel", new Runnable() { public void run() { resetAsk = false; settings(); }}, 0); pillAt(ask, "Reset everything", new Runnable() { public void run() { resetApp(); }}, 0xFFB3261E); }
    dim.addView(scroller, new FrameLayout.LayoutParams(wide, -2, Gravity.CENTER)); panel = dim; frame.addView(dim); bars();
    scroller.post(new Runnable() { public void run() { scroller.scrollTo(0, y); }});
  }
  final AdapterView.OnItemClickListener pick = new AdapterView.OnItemClickListener() { public void onItemClick(AdapterView<?> a, View v, int i, long id) {
    File f = (File) a.getItemAtPosition(i); if (f.isDirectory()) openSeries(f); else open(f); }};
  void bars() { int d = sheet != null || panel != null ? 0xBF000000 : welcome != null ? 0xCC000000 : tourView != null ? 0xA6000000 : 0; getWindow().setStatusBarColor(d); getWindow().setNavigationBarColor(d); }
  void closeSeries() { frame.removeView(sheet); sheet = null; bars(); }
  BaseAdapter seriesAdapter; File coverTarget;
  float[] prog(File f) {
    if (!folder(f)) { String p = f.getPath(); int n = prefs.getInt("n:" + p, 0), pg = prefs.getInt(p, 0); boolean d = prefs.getBoolean("done:" + p, false); return new float[] {d ? 1 : n > 1 ? Math.min(1f, pg / (float) (n - 1)) : 0, d ? 1 : 0}; }
    int tot = 0, dn = 0; for (File x : list(f)) { if (folder(x)) continue; tot++; if (prefs.getBoolean("done:" + x.getPath(), false)) dn++; }
    return new float[] {tot == 0 ? 0 : dn / (float) tot, tot > 0 && dn == tot ? 1 : 0}; }
  void setDone(File f, boolean d) {
    if (folder(f)) { for (File x : list(f)) setDone(x, d); return; }
    String p = f.getPath(); int n = prefs.getInt("n:" + p, 0); SharedPreferences.Editor e = prefs.edit().putBoolean("done:" + p, d);
    if (!d) e.putInt(p, 0); else if (n > 0) e.putInt(p, n - 1); e.apply(); }
  void refreshAll() { shownRecent = null; recents(); adapter.notifyDataSetChanged(); if (seriesAdapter != null) seriesAdapter.notifyDataSetChanged(); }
  void itemMenu(final File f, View v, final boolean inSeries) {
    final String path = f.getPath(); final List<String> o = new ArrayList<String>();
    if (inSeries) o.add("Use as series cover"); o.add("Choose cover from photo");
    if (prefs.contains("mycover:" + path) || prefs.contains("cover:" + path)) o.add("Reset cover");
    if (inSeries && prefs.contains("cover:" + series.getPath())) o.add("Reset series cover");
    dropdown(v, o.toArray(new String[0]), -1, Gravity.START, new Pick() { public void on(int i) { String a = o.get(i);
      if (a.equals("Use as series cover")) { File src = coverSource(f); String k = "cover:" + series.getPath(); if (src == null) prefs.edit().remove(k).apply(); else prefs.edit().putString(k, src.getPath()).apply(); covers.remove(series.getPath()); }
      else if (a.equals("Reset series cover")) { prefs.edit().remove("cover:" + series.getPath()).apply(); covers.remove(series.getPath()); }
      else if (a.startsWith("Choose")) { coverTarget = f; startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*"), 6); return; }
      else { new File(prefs.getString("mycover:" + path, "")).delete(); prefs.edit().remove("mycover:" + path).remove("cover:" + path).apply(); covers.remove(path); }
      refreshAll(); }}); }
  void saveCover(File f, Uri u) {
    try { InputStream in = getContentResolver().openInputStream(u); BitmapFactory.Options o = new BitmapFactory.Options(); o.inJustDecodeBounds = true; BitmapFactory.decodeStream(in, null, o); in.close();
      int ss = 1; while (o.outWidth / (ss * 2) >= 960 && o.outHeight / (ss * 2) >= 1400) ss *= 2; o.inJustDecodeBounds = false; o.inSampleSize = ss;
      in = getContentResolver().openInputStream(u); Bitmap b = BitmapFactory.decodeStream(in, null, o); in.close();
      float want = 480f / 700f, have = (float) b.getWidth() / b.getHeight(); int cw = have > want ? (int) (b.getHeight() * want) : b.getWidth(), ch = have > want ? b.getHeight() : (int) (b.getWidth() / want);
      Bitmap crop = Bitmap.createScaledBitmap(Bitmap.createBitmap(b, (b.getWidth() - cw) / 2, (b.getHeight() - ch) / 2, cw, ch), 480, 700, true);
      File dir = new File(getFilesDir(), "custom"); dir.mkdirs(); File out = new File(dir, Integer.toHexString(f.getPath().hashCode()) + ".jpg"); FileOutputStream os = new FileOutputStream(out); crop.compress(Bitmap.CompressFormat.JPEG, 90, os); os.close();
      prefs.edit().putString("mycover:" + f.getPath(), out.getPath()).apply(); covers.remove(f.getPath()); refreshAll(); }
    catch (Throwable e) { Toast.makeText(this, "Could not use that picture", 1).show(); } }
  void resetCovers() { SharedPreferences.Editor e = prefs.edit(); for (String k : prefs.getAll().keySet()) if (k.startsWith("mycover:") || k.startsWith("cover:")) e.remove(k); e.apply();
    File[] a = new File(getFilesDir(), "custom").listFiles(); if (a != null) for (File x : a) x.delete(); covers.evictAll(); refreshAll(); }
  static final long[] LIMITS = {0, 100, 150, 250, 500, 1024}; static final String[] LIMIT_NAMES = {"Unlimited", "100 MB", "150 MB", "250 MB", "500 MB", "1 GB"};
  List<File> thumbFiles(File d) { List<File> l = new ArrayList<File>(); File[] a = d.listFiles(); if (a != null) for (File f : a) if (f.isFile() && f.getName().endsWith(".jpg")) l.add(f); return l; }
  // over the limit: delete the least recently used page previews first, then covers, down to 90% of the limit
  void trimCache() {
    final int li = Math.min(Math.max(prefs.getInt("cacheLimit", 2), 0), LIMITS.length - 1); if (li == 0) return; final long cap = LIMITS[li] * 1048576L;
    background(new Runnable() { public void run() { try {
      List<File> a = thumbFiles(getCacheDir()), b = thumbFiles(getFilesDir()); long tot = 0; for (File f : a) tot += f.length(); for (File f : b) tot += f.length(); if (tot <= cap) return;
      for (List<File> l : Arrays.asList(a, b)) { Collections.sort(l, new Comparator<File>() { public int compare(File x, File y) { return Long.compare(x.lastModified(), y.lastModified()); }});
        for (File f : l) { if (tot <= cap * 9 / 10) return; tot -= f.length(); f.delete(); } }
      } catch (Throwable e) { android.util.Log.w("Bookshelf", e); } }}); }
  long cacheBytes() { long t = 0; for (File d : new File[] {getCacheDir(), getFilesDir()}) { File[] a = d.listFiles(); if (a != null) for (File x : a) if (x.isFile()) t += x.length(); } return t; }
  void clearThumbs() { for (File d : new File[] {getCacheDir(), getFilesDir()}) { File[] a = d.listFiles(); if (a != null) for (File x : a) if (x.isFile()) x.delete(); }
    covers.evictAll(); pageThumbs.evictAll(); refreshAll(); preload(new ArrayList<File>(items)); }
  void exportBackup(Uri u) {
    try { org.json.JSONObject o = new org.json.JSONObject();
      for (Map.Entry<String, ?> e : prefs.getAll().entrySet()) { Object v = e.getValue(); org.json.JSONArray a = new org.json.JSONArray();
        if (v instanceof Set) { a.put("set"); a.put(new org.json.JSONArray((Collection) v)); } else { a.put(v instanceof Boolean ? "b" : v instanceof Integer ? "i" : v instanceof Long ? "l" : v instanceof Float ? "f" : "s"); a.put(v); } o.put(e.getKey(), a); }
      OutputStream os = getContentResolver().openOutputStream(u); os.write(o.toString().getBytes("UTF-8")); os.close(); Toast.makeText(this, "Backup saved", 0).show(); }
    catch (Throwable e) { Toast.makeText(this, "Could not save the backup", 1).show(); } }
  void importBackup(Uri u) {
    try { InputStream in = getContentResolver().openInputStream(u); ByteArrayOutputStream bo = new ByteArrayOutputStream(); byte[] buf = new byte[8192]; int n; while ((n = in.read(buf)) > 0) bo.write(buf, 0, n); in.close();
      org.json.JSONObject o = new org.json.JSONObject(bo.toString("UTF-8")); SharedPreferences.Editor e = prefs.edit().clear(); Iterator<String> it = o.keys();
      while (it.hasNext()) { String k = it.next(); org.json.JSONArray a = o.getJSONArray(k); String t = a.getString(0);
        if (t.equals("set")) { org.json.JSONArray z = a.getJSONArray(1); Set<String> v = new HashSet<String>(); for (int i = 0; i < z.length(); i++) v.add(z.getString(i)); e.putStringSet(k, v); }
        else if (t.equals("b")) e.putBoolean(k, a.getBoolean(1)); else if (t.equals("i")) e.putInt(k, a.getInt(1)); else if (t.equals("l")) e.putLong(k, a.getLong(1)); else if (t.equals("f")) e.putFloat(k, (float) a.getDouble(1)); else e.putString(k, a.getString(1)); }
      e.commit(); covers.evictAll(); pageThumbs.evictAll(); listings.clear(); kinds.clear(); recreate(); }
    catch (Throwable e) { Toast.makeText(this, "That does not look like a Bookshelf backup", 1).show(); } }
  void seriesMenu(final File x, View v) {
    final String k = "cover:" + series.getPath();
    dropdown(v, prefs.contains(k) ? new String[] {"Use as series cover", "Reset to default cover"} : new String[] {"Use as series cover"}, -1, Gravity.START, new Pick() { public void on(int i) {
      File src = i == 0 ? coverSource(x) : null;
      if (src == null) prefs.edit().remove(k).apply(); else prefs.edit().putString(k, src.getPath()).apply();
      covers.remove(series.getPath()); adapter.notifyDataSetChanged(); Toast.makeText(Main.this, "Series cover updated", 0).show(); }}); }
  BaseAdapter shelfRows(final Shelf sh) { return new BaseAdapter() {
    int per() { return listMode ? 1 : geo(false, seriesWidth())[0]; }
    public int getCount() { return (sh.getCount() + per() - 1) / per(); } public Object getItem(int i) { return i; } public long getItemId(int i) { return i; }
    public View getView(int r, View v, ViewGroup parent) {
      int n = per(); int[] g = geo(false, seriesWidth()); LinearLayout row = (LinearLayout) v;
      if (row == null) { row = slots(n, listMode ? -1 : g[1], g[2]); row.setPadding(0, 0, 0, dp(listMode ? 16 : 24)); }
      for (int k = 0; k < n; k++) fill((FrameLayout) row.getChildAt(k), sh, r * n + k);
      return row; } }; }
  void openSeries(File f) {
    if (sheet != null) closeSeries(); series = f;
    FrameLayout dim = new FrameLayout(this); dim.setBackgroundColor(0xBF000000); dim.setPadding(phone() ? dp(12) : dp(56), phone() ? dp(40) : dp(64), phone() ? dp(12) : dp(56), phone() ? dp(40) : dp(64));
    dim.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { closeSeries(); }});
    LinearLayout card = new LinearLayout(this); card.setOrientation(1); card.setClickable(true); card.setPadding(phone() ? dp(24) : dp(32), phone() ? dp(24) : dp(32), phone() ? dp(24) : dp(32), phone() ? dp(12) : dp(16));
    android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable(); g.setColor(Chrome.card()); g.setCornerRadius(dp(24)); card.setBackground(g);
    LinearLayout head = new LinearLayout(this); head.setGravity(16);
    TextView t = text(18); t.setTypeface(Chrome.font(this)); t.setSingleLine(); t.setText(f.getName()); t.setAllCaps(true); t.setIncludeFontPadding(false); head.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
    head.addView(Chrome.icon(this, "close", "Close", new Runnable() { public void run() { closeSeries(); }}));
    ListView books = new ListView(this); books.setDivider(null); books.setSelector(new android.graphics.drawable.ColorDrawable(0)); head.setPadding(0, 0, 0, dp(24)); books.setPadding(0, 0, 0, dp(8)); books.setClipToPadding(false);
    seriesAdapter = shelfRows(new Shelf(list(f), true)); books.setAdapter(seriesAdapter);
    card.addView(head); card.addView(books, new LinearLayout.LayoutParams(-1, 0, 1)); dim.addView(card, -1, -1); sheet = dim; frame.addView(dim); bars();
  }
  void columns(GridView g) { int n = prefs.getInt("cols", 0); g.setNumColumns(listMode ? 1 : n == 0 ? -1 : n); g.setColumnWidth(dp(190)); }
  void layout() { recents(); grid.setAdapter(rows); }
  int[] geo(boolean tiles) { return geo(tiles, getResources().getDisplayMetrics().widthPixels - 2 * M()); }
  int seriesWidth() { return getResources().getDisplayMetrics().widthPixels - 2 * (phone() ? dp(12) : dp(56)) - 2 * (phone() ? dp(24) : dp(32)); }
  int[] geo(boolean tiles, int W) {
    int min = phone() ? dp(24) : dp(20), cols = prefs.getInt("cols", 0), w, n;
    if (cols > 0) { n = cols; w = dp(300); } else { w = dp(160); n = Math.max(2, (W + min) / (w + min)); if (n == 2 && !tiles) w = dp(300); }
    if (tiles && n < 3) n = 3;
    w = Math.min(w, (W - min * (n - 1)) / n);
    return new int[] {n, w, n > 1 ? (W - n * w) / (n - 1) : 0}; }
  LinearLayout slots(int n, int w, int gap) { LinearLayout row = new LinearLayout(this); row.setBaselineAligned(false);
    for (int k = 0; k < n; k++) { LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, -2); if (k > 0) p.leftMargin = gap; row.addView(new FrameLayout(this), p); } return row; }
  void fill(FrameLayout slot, final Shelf shelf, int i) {
    View cell = slot.getChildAt(0);
    if (i >= shelf.getCount()) { if (cell != null) cell.setVisibility(View.GONE); return; }
    View out = shelf.getView(i, cell, slot); if (cell == null) slot.addView(out, -1, -2); out.setVisibility(View.VISIBLE);
    final File f = shelf.shown.get(i); out.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { if (f.isDirectory()) openSeries(f); else open(f); }});
    out.setOnLongClickListener(new View.OnLongClickListener() { public boolean onLongClick(View v) { itemMenu(f, v, shelf.inSeries); return true; }});
  }
  final BaseAdapter rows = new BaseAdapter() {
    int per() { return listMode ? 1 : geo(false)[0]; }
    public int getCount() { return (active.getCount() + per() - 1) / per(); } public Object getItem(int i) { return i; } public long getItemId(int i) { return i; }
    public View getView(int r, View v, ViewGroup parent) {
      int n = per(); int[] g = geo(false); LinearLayout row = (LinearLayout) v;
      if (row == null) { row = slots(n, listMode ? -1 : g[1], g[2]); row.setPadding(M(), 0, M(), dp(listMode ? 16 : 24)); }
      for (int k = 0; k < n; k++) fill((FrameLayout) row.getChildAt(k), active, r * n + k);
      return row; }
  };
  String shownRecent;
  void recents() {
    if (!searchText.isEmpty()) { recent.removeAllViews(); shownRecent = null; return; }
    final Map<String, ?> all = prefs.getAll(); List<String> read = new ArrayList<String>(); for (String k : all.keySet()) if (k.startsWith("t:") && isBook(k)) read.add(k);
    Collections.sort(read, new Comparator<String>() { public int compare(String a, String b) { return Long.compare((Long) all.get(b), (Long) all.get(a)); }});
    int[] g0 = geo(true); int want = getResources().getDisplayMetrics().widthPixels > getResources().getDisplayMetrics().heightPixels ? Math.min(6, g0[0]) : 3;
    List<File> found = new ArrayList<File>(); Set<String> from = sources();
    if (prefs.getBoolean("recent", true)) for (String k : read) { File f = new File(k.substring(2));
      for (String p : from) if ((f.getPath().equals(p) || f.getPath().startsWith(p + "/")) && f.isFile()) { found.add(f); break; }
      if (found.size() == want) break; }
    String now = found + "/" + geo(true)[0] + "/" + geo(true)[1]; if (now.equals(shownRecent)) return; shownRecent = now;
    recent.removeAllViews(); if (found.isEmpty()) return;
    Shelf shelf = new Shelf(found, false); shelf.tiles = true;
    TextView t = heading("Continue Reading", 17); t.setPadding(0, dp(4), 0, dp(14)); recent.addView(t);
    int[] g = geo(true); LinearLayout row = slots(g[0], g[1], g[2]); for (int k = 0; k < g[0]; k++) fill((FrameLayout) row.getChildAt(k), shelf, k); recent.addView(row);
    View rule = new View(this); rule.setBackgroundColor(Chrome.color(0x1F000000, 0x26FFFFFF));
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, dp(1)); p.setMargins(0, dp(20), 0, dp(32)); recent.addView(rule, p);
  }
  public void onConfigurationChanged(android.content.res.Configuration c) { super.onConfigurationChanged(c); if (c.screenWidthDp != lastWidth) { lastWidth = c.screenWidthDp; getWindow().setBackgroundDrawable(Chrome.backdrop()); layout(); if (sheet != null) { File x = series; closeSeries(); openSeries(x); } } }
  int lastWidth;
  protected void onActivityResult(int q, int result, Intent d) {
    if (result != RESULT_OK || d == null) return;
    if (q == 4) { exportBackup(d.getData()); return; } if (q == 5) { importBackup(d.getData()); return; } if (q == 6) { saveCover(coverTarget, d.getData()); return; }
    List<Uri> uris = new ArrayList<Uri>(); if (d.getClipData() != null) for (int i = 0; i < d.getClipData().getItemCount(); i++) uris.add(d.getClipData().getItemAt(i).getUri()); else uris.add(d.getData());
    Set<String> set = sources();
    for (Uri u : uris) {
      if (!"com.android.externalstorage.documents".equals(u.getAuthority())) { Toast.makeText(this, "Pick from tablet or SD card storage, not Downloads or Recent", 1).show(); continue; }
      String[] id = (q == 3 ? android.provider.DocumentsContract.getDocumentId(u) : android.provider.DocumentsContract.getTreeDocumentId(u)).split(":", 2);
      File f = new File((id[0].equals("primary") ? "/storage/emulated/0/" : "/storage/" + id[0] + "/") + (id.length > 1 ? id[1] : ""));
      if (q == 1 || isBook(f.getName())) set.add(f.getPath()); }
    prefs.edit().putStringSet("sources", set).apply(); }
  static final LruCache<String, Bitmap> covers = new LruCache<String, Bitmap>((int) (Runtime.getRuntime().maxMemory() / 5)) { protected int sizeOf(String k, Bitmap b) { return b.getByteCount(); } };
  static final LruCache<String, Bitmap> pageThumbs = new LruCache<String, Bitmap>((int) (Runtime.getRuntime().maxMemory() / 10)) { protected int sizeOf(String k, Bitmap b) { return b.getByteCount(); } };
  volatile int pass;
  int n(File f) { return list(f).size(); }
  static Bitmap fit(Bitmap b, int w, int h) { float k = Math.min((float) w / b.getWidth(), (float) h / b.getHeight());
    return k < 1 ? Bitmap.createScaledBitmap(b, Math.max(1, (int) (b.getWidth() * k)), Math.max(1, (int) (b.getHeight() * k)), true) : b; }
  File thumbFile(Book book, File src, int page) throws IOException {
    String name = (src.getPath() + src.lastModified() + "#" + page + (page == 0 ? "c2" : "")).hashCode() + ".jpg";
    File out = new File(page == 0 ? getFilesDir() : getCacheDir(), name); if (out.exists()) { long now = System.currentTimeMillis(); if (now - out.lastModified() > 86400000L) out.setLastModified(now); return out; }
    if (page == 0 && new File(getCacheDir(), name).renameTo(out)) return out;
    Book b = book != null ? book : new Book(src);
    try { File tmp = new File(out.getPath() + Thread.currentThread().getId()); FileOutputStream o = new FileOutputStream(tmp);
      fit(b.render(page, page == 0 ? 480 : 360, page == 0 ? 700 : 480), page == 0 ? 480 : 360, page == 0 ? 700 : 480).compress(Bitmap.CompressFormat.JPEG, 85, o); o.close(); tmp.renameTo(out); }
    finally { if (book == null) b.close(); }
    return out; }
  Bitmap thumb(Book book, File src, int page) throws IOException { BitmapFactory.Options o = new BitmapFactory.Options(); o.inPreferredConfig = Bitmap.Config.RGB_565; return BitmapFactory.decodeFile(thumbFile(book, src, page).getPath(), o); }
  File coverSource(File f) { String p = folder(f) ? prefs.getString("cover:" + f.getPath(), null) : null; return p != null && new File(p).exists() ? new File(p) : first(f); }
  void cover(final File f, final ImageView im) {
    try { String mc = prefs.getString("mycover:" + f.getPath(), null); final Bitmap bm; if (mc != null && new File(mc).exists()) bm = BitmapFactory.decodeFile(mc); else { File src = coverSource(f); if (src == null) return; bm = thumb(null, src, 0); } if (bm == null) return; bm.prepareToDraw(); covers.put(f.getPath(), bm);
      if (im != null) im.post(new Runnable() { public void run() { if (im.getTag() == f) im.setImageBitmap(bm); }}); }
    catch (Throwable e) { android.util.Log.w("Bookshelf", e); } }
  void background(Runnable r) { Thread t = new Thread(r); t.setPriority(Thread.MIN_PRIORITY); t.start(); }
  void preload(final List<File> top) { final int mine = ++pass; background(new Runnable() { public void run() {
    List<File> queue = new ArrayList<File>(top);
    for (int i = 0; i < queue.size() && mine == pass; i++) { File f = queue.get(i);
      try { if (f.isDirectory()) queue.addAll(list(f));
        if (covers.get(f.getPath()) != null) continue; File src = coverSource(f); if (src == null) continue;
        if (covers.size() < covers.maxSize() * 9L / 10) cover(f, null); else thumbFile(null, src, 0); }
      catch (Throwable e) { android.util.Log.w("Bookshelf", e); } } }}); }
  void warmPages(final File f, final Reader r) { background(new Runnable() { public void run() {
    try { Thread.sleep(300); Book b = new Book(f);
      try { int at = r.page;
        for (int d = 0; d < b.count && !r.shut; d++) for (int i : d == 0 ? new int[] {at} : new int[] {at + d, at - d}) {
          if (i < 0 || i >= b.count || r.shut) continue;
          String k = r.id + "#" + i;
          if (d >= 40) thumbFile(b, f, i); else if (pageThumbs.get(k) == null) { Bitmap t = thumb(b, f, i); if (t != null) pageThumbs.put(k, t); }
          Thread.sleep(10); }
      } finally { b.close(); } }
    catch (Throwable e) { android.util.Log.w("Bookshelf", e); } }}); }
  static String key(String n) { return n.toLowerCase().replaceAll("(\\d+)", "0000000000$1").replaceAll("0*(\\d{10})", "$1"); }
  static boolean isBook(String n) { n = n.toLowerCase(); return n.endsWith(".cbz") || n.endsWith(".pdf"); }
  static final Map<File, List<File>> listings = new ConcurrentHashMap<File, List<File>>();
  static final Map<File, Boolean> kinds = new ConcurrentHashMap<File, Boolean>();
  static final Map<String, String> sortKeys = new ConcurrentHashMap<String, String>();
  static boolean folder(File f) { Boolean v = kinds.get(f); if (v == null) kinds.put(f, v = f.isDirectory()); return v; }
  static String sortKey(String n) { String k = sortKeys.get(n); if (k == null) sortKeys.put(n, k = key(n)); return k; }
  static List<File> list(File d) {
    List<File> out = listings.get(d); if (out != null) return out;
    out = new ArrayList<File>(); File[] all = d.listFiles(); if (all == null) return out;
    for (File f : all) if (!f.getName().startsWith(".") && (folder(f) || isBook(f.getName()))) out.add(f);
    Collections.sort(out, new Comparator<File>() { public int compare(File a, File b) {
      if (folder(a) != folder(b)) return folder(a) ? -1 : 1; return sortKey(a.getName()).compareTo(sortKey(b.getName())); }});
    listings.put(d, out); return out;
  }
  static File first(File f) { if (!f.isDirectory()) return f; for (File c : list(f)) { File b = first(c); if (b != null) return b; } return null; }
  int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }
  TextView text(int size) { TextView t = new TextView(this); t.setTextSize(size); t.setTextColor(Chrome.color(0xFF1C1C1E, 0xFFECECF0)); return t; }

  class Shelf extends BaseAdapter {
    final List<File> shown; final boolean inSeries; boolean tiles; Shelf(List<File> l, boolean s) { shown = l; inSeries = s; }
    public int getCount() { return shown.size(); } public Object getItem(int i) { return shown.get(i); } public long getItemId(int i) { return i; }
    public View getView(int i, View v, ViewGroup parent) {
      final boolean asList = listMode && !tiles;
      if (v == null) { LinearLayout l = new LinearLayout(Main.this); l.setOrientation(asList ? 0 : 1); l.setGravity(asList ? 16 : 1); int pad = 0; l.setPadding(pad, pad, pad, pad); l.setClipToPadding(false);
        int cols = prefs.getInt("cols", 0), w = dp(asList ? 60 : 160);
        if (!asList) w = inSeries ? geo(false, seriesWidth())[1] : geo(tiles)[1];
        int h = asList ? dp(84) : w * 23 / 16;
        FrameLayout box = new FrameLayout(Main.this); box.setClipChildren(false);
        ImageView im = new ImageView(Main.this); im.setScaleType(ImageView.ScaleType.CENTER_CROP); im.setBackgroundColor(Chrome.color(0xFFE2E2E7, 0xFF2C2C2E)); im.setElevation(dp(6)); im.setClipToOutline(true);
        im.setOutlineProvider(new ViewOutlineProvider() { public void getOutline(View x, Outline o) { o.setRoundRect(0, 0, x.getWidth(), x.getHeight(), dp(6)); }});
        box.addView(im, w, h);
        Badge badge = new Badge(Main.this); badge.setElevation(dp(10)); badge.setOutlineProvider(null);
        box.addView(badge, new FrameLayout.LayoutParams(dp(asList ? 30 : 36), dp(asList ? 30 : 36), Gravity.BOTTOM | Gravity.RIGHT));
        l.addView(box, w, h);
        TextView t = text(asList ? 17 : 14); t.setSingleLine(); t.setEllipsize(android.text.TextUtils.TruncateAt.END); t.setTypeface(Chrome.font(Main.this)); t.setIncludeFontPadding(false); t.setGravity(asList ? 3 : 1); t.setPadding(dp(asList ? 20 : 0), dp(10), 0, dp(6)); l.addView(t, -1, -2); v = l; }
      final File f = shown.get(i); ViewGroup box = (ViewGroup) ((ViewGroup) v).getChildAt(0); final ImageView im = (ImageView) box.getChildAt(0); Badge badge = (Badge) box.getChildAt(1);
      badge.setVisibility(folder(f) ? View.VISIBLE : View.GONE); if (folder(f)) badge.set("" + n(f));
      ((TextView) ((ViewGroup) v).getChildAt(1)).setText(folder(f) ? f.getName() : f.getName().replaceAll("\\.\\w+$", ""));
      im.setTag(f); Bitmap hit = covers.get(f.getPath()); im.setImageBitmap(hit);
      if (hit == null) thumbs.execute(new Runnable() { public void run() { if (im.getTag() == f) cover(f, im); }});
      return v;
    }
  }
  final Shelf adapter = new Shelf(items, false);

  void open(File f) {
    try { reader = new Reader(new Book(f), f.getPath()); }
    catch (Exception e) { Toast.makeText(this, "Can't open this book. The file may be damaged or password protected.", 1).show(); return; }
    bar = new Chrome(this, reader); bar.setVisibility(View.GONE); frame.addView(reader); frame.addView(bar); warmPages(f, reader); if (reader.aspects == null) reader.scan(new float[reader.book.count], 0); if (prefs.getBoolean("tourRead", false)) frame.postDelayed(new Runnable() { public void run() { readerTour(); }}, 500); reader.setKeepScreenOn(prefs.getBoolean("awake", true));
    SharedPreferences.Editor e = prefs.edit(); for (File p = f; p != null; p = p.getParentFile()) e.putLong("t:" + p.getPath(), System.currentTimeMillis()); e.putInt("n:" + f.getPath(), reader.book.count); e.apply();
    getWindow().getInsetsController().setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
    getWindow().getInsetsController().hide(WindowInsets.Type.systemBars());
  }
  public void onBackPressed() {
    if (tourView != null) { endTour(); return; } if (welcome != null) { finishWelcome(false); return; }
    if (reader != null && bar.pages != null) bar.closePages(); else if (reader != null) { reader.shut(); frame.removeView(reader); frame.removeView(bar); reader = null; frame.post(new Runnable() { public void run() { if (prefs.getInt("sort", 0) == 1) show(null); else recents(); trimCache(); }}); getWindow().getInsetsController().show(WindowInsets.Type.systemBars()); }
    else if (panel != null) closeSettings(); else if (sheet != null) { File x = series; closeSeries(); if (!items.contains(x)) openSeries(x.getParentFile()); } else if (searchOpen) toggleSearch(); else super.onBackPressed();
  }

  static class Book {
    Boolean rtlHint; ZipFile zip; PdfRenderer pdf; List<ZipEntry> pages = new ArrayList<ZipEntry>(); int count;
    Book(File f) throws IOException {
      if (f.getName().toLowerCase().endsWith(".pdf")) { pdf = new PdfRenderer(ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY)); count = pdf.getPageCount(); }
      else { zip = new ZipFile(f);
        for (ZipEntry e : Collections.list(zip.entries())) { String n = e.getName().toLowerCase(); if (!n.startsWith("__macosx") && n.matches(".*\\.(jpe?g|png|webp|gif)")) pages.add(e); }
        Collections.sort(pages, new Comparator<ZipEntry>() { public int compare(ZipEntry a, ZipEntry b) { return key(a.getName()).compareTo(key(b.getName())); }});
        count = pages.size();
        try { ZipEntry ci = zip.getEntry("ComicInfo.xml"); if (ci != null) { InputStream in = zip.getInputStream(ci); byte[] buf = new byte[16384]; int n = in.read(buf); in.close(); String x = n > 0 ? new String(buf, 0, n, "UTF-8") : "";
          if (x.matches("(?s).*<Manga>\\s*YesAndRightToLeft\\s*</Manga>.*")) rtlHint = true; else if (x.matches("(?s).*<Manga>\\s*No\\s*</Manga>.*")) rtlHint = false; } } catch (Exception e) { } }
      if (count == 0) throw new IOException("empty");
    }
    Bitmap render(int i, int w, int h) throws IOException {
      if (pdf != null) { PdfRenderer.Page p = pdf.openPage(i); float k = Math.min((float) w / p.getWidth(), (float) h / p.getHeight());
        Bitmap b = Bitmap.createBitmap(Math.max(1, (int) (p.getWidth() * k)), Math.max(1, (int) (p.getHeight() * k)), Bitmap.Config.ARGB_8888);
        b.eraseColor(Color.WHITE); p.render(b, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY); p.close(); return b; }
      BitmapFactory.Options o = new BitmapFactory.Options(); o.inJustDecodeBounds = true;
      InputStream in = zip.getInputStream(pages.get(i)); BitmapFactory.decodeStream(in, null, o); in.close();
      float down = Math.max((float) o.outWidth / w, (float) o.outHeight / h); o.inSampleSize = 1;
      while (o.inSampleSize * 2 <= down) o.inSampleSize *= 2;
      o.inJustDecodeBounds = false; in = zip.getInputStream(pages.get(i)); Bitmap b = BitmapFactory.decodeStream(in, null, o); in.close();
      if (b == null) throw new IOException("bad image"); return b;
    }
    float aspect(int i) throws IOException {
      if (pdf != null) { PdfRenderer.Page p = pdf.openPage(i); float a = (float) p.getWidth() / p.getHeight(); p.close(); return a; }
      BitmapFactory.Options o = new BitmapFactory.Options(); o.inJustDecodeBounds = true; InputStream in = zip.getInputStream(pages.get(i)); BitmapFactory.decodeStream(in, null, o); in.close();
      return o.outHeight > 0 ? (float) o.outWidth / o.outHeight : .7f; }
    void close() { try { if (pdf != null) pdf.close(); if (zip != null) zip.close(); } catch (IOException e) { android.util.Log.w("Bookshelf", e); } }
  }

  class Reader extends View {
    final Book book; final String id; int page; boolean spread, shut, rtl; float scale = 1, tx, ty, dx; ValueAnimator anim;
    final ExecutorService bg = Executors.newSingleThreadExecutor(); final Set<Integer> pending = new HashSet<Integer>();
    final LruCache<Integer, Bitmap> cache = new LruCache<Integer, Bitmap>((int) (Runtime.getRuntime().maxMemory() / 3)) { protected int sizeOf(Integer k, Bitmap b) { return b.getByteCount(); } };
    final Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG); final ScaleGestureDetector pinch; final GestureDetector touch;
    Reader(Book b, String path) {
      super(Main.this); book = b; id = path; rtl = prefs.contains("rtl:" + path) ? prefs.getBoolean("rtl:" + path, false) : b.rtlHint != null ? b.rtlHint : prefs.getBoolean("rtlDefault", false); page = Math.min(prefs.getInt(id, 0), b.count - 1);
      String known = prefs.getString("asp:" + path + new File(path).lastModified(), null);
      if (known != null && known.length() == b.count) { float[] a = new float[b.count]; for (int i = 0; i < a.length; i++) a[i] = known.charAt(i) == '1' ? 1.4f : .7f; aspects = a; index(); }
      pinch = new ScaleGestureDetector(Main.this, new ScaleGestureDetector.SimpleOnScaleGestureListener() { public boolean onScale(ScaleGestureDetector d) {
        float n = Math.max(1, Math.min(5, scale * d.getScaleFactor())), k = n / scale;
        tx = d.getFocusX() - (d.getFocusX() - tx) * k; ty = d.getFocusY() - (d.getFocusY() - ty) * k; scale = n; dx = 0; clamp(); return true; }
        public void onScaleEnd(ScaleGestureDetector d) { sharpen(); }});
      touch = new GestureDetector(Main.this, new GestureDetector.SimpleOnGestureListener() {
        public boolean onDown(MotionEvent e) { return true; }
        public boolean onScroll(MotionEvent a, MotionEvent e, float x, float y) {
          if (pinch.isInProgress() || e.getPointerCount() > 1) return true;
          if (scale > 1) { tx -= x; ty -= y; clamp(); } else { dx -= x; invalidate(); } return true; }
        public boolean onSingleTapUp(MotionEvent e) { if (centre(e) || offering()) toggleBars(); else if (scale == 1) turn(e.getX() > getWidth() / 2);
          return true; }});
    }
    boolean centre(MotionEvent e) { return e.getX() > getWidth() / 3 && e.getX() < getWidth() * 2 / 3; }
    boolean offering() { return bar.offer != null && bar.getVisibility() == VISIBLE; }
    void toggleBars() { bar.setVisibility(bar.getVisibility() == VISIBLE ? GONE : VISIBLE); label(); }
    void zoomTo(final float target, final float fx, final float fy) {
      final float s0 = scale, x0 = tx, y0 = ty; ValueAnimator z = ValueAnimator.ofFloat(0, 1); z.setDuration(200);
      z.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() { public void onAnimationUpdate(ValueAnimator a) { float f = (Float) a.getAnimatedValue(), n = s0 + (target - s0) * f, k = n / s0;
        tx = fx - (fx - x0) * k; ty = fy - (fy - y0) * k; scale = n; if (n == 1) { tx = 0; ty = 0; } clamp(); }});
      z.addListener(new AnimatorListenerAdapter() { public void onAnimationEnd(Animator a) { sharpen(); }}); z.start(); }
    void clamp() { tx = Math.min(0, Math.max(tx, getWidth() * (1 - scale))); ty = Math.min(0, Math.max(ty, getHeight() * (1 - scale))); invalidate(); }
    volatile float[] aspects; volatile int[] sp;
    int start() { if (!spread || page == 0) return page; return sp != null ? sp[page] : (page - 1) / 2 * 2 + 1; }
    int span(int s) { if (!spread || s == 0) return 1; if (s + 1 >= book.count) return 1; return sp == null || sp[s + 1] == s ? 2 : 1; }
    int next(int s) { return s + span(s); }
    int prev(int s) { if (!spread || s <= 0) return s - 1; return sp != null ? sp[s - 1] : (s <= 1 ? s - 1 : s - 2); }
    // the cover and any wide scan stand alone; the other pages pair up in order
    void index() { float[] a = aspects; int n = book.count; int[] t = new int[n]; int i = 0;
      while (i < n) { int len = i > 0 && a[i] <= 1.05f && i + 1 < n && a[i + 1] <= 1.05f ? 2 : 1; for (int k = 0; k < len; k++) t[i + k] = i; i += len; } sp = t; }
    void scan(final float[] a, final int lo) { final int hi = Math.min(a.length, lo + 24);
      bg.execute(new Runnable() { public void run() { try { for (int i = lo; i < hi; i++) a[i] = book.aspect(i); if (shut) return; if (hi < a.length) scan(a, hi); else done(a, true); }
        catch (Throwable e) { android.util.Log.w("Bookshelf", e); if (!shut) done(a, false); } }}); }
    void done(float[] a, boolean save) { aspects = a; index();
      if (save) { StringBuilder sb = new StringBuilder(); for (float v : a) sb.append(v > 1.05f ? '1' : '0'); prefs.edit().putString("asp:" + id + new File(id).lastModified(), sb.toString()).apply(); }
      postInvalidate(); }
    int leftOf(int s) { return s == 0 || (s == 1 && span(1) == 1) ? (s == 0 ? -1 : -101) : s; }
    int rightOf(int s) { return s == 0 ? 0 : span(s) == 2 ? s + 1 : s == 1 ? 1 : -1; }
    float aspect(int i) { if (aspects != null) return aspects[i]; Bitmap b = cache.get(i); return b == null ? 0 : (float) b.getWidth() / b.getHeight(); }
    void label() { bar.update(); }
    float fy; final RectF last = new RectF(), all = new RectF(); final Map<Integer, Bitmap> sharp = new HashMap<Integer, Bitmap>();
    boolean lens; float mx, my, downX, downY;
    final Runnable hold = new Runnable() { public void run() { if (!shut && dx == 0) { lens = true; performHapticFeedback(0); sharpen(); invalidate(); } }};
    void drawLens(Canvas c, int s) {
      float r = dp(130), cx = Math.max(r, Math.min(getWidth() - r, mx)), cy = my - r - dp(48); if (cy < r) cy = my + r + dp(48);
      Paint q = new Paint(1); q.setColor(Color.BLACK); q.setShadowLayer(dp(12), 0, dp(4), 0x99000000); c.drawCircle(cx, cy, r, q);
      Path p = new Path(); p.addCircle(cx, cy, r, Path.Direction.CW);
      c.save(); c.clipPath(p); c.translate(cx - 2 * mx, cy - 2 * my); c.scale(2, 2); c.translate(tx, ty); c.scale(scale, scale);
      if (prefs.getInt("anim", 0) == 0 && spread && !wide(s)) openBook(c, s, -1); else sheet(c, s, 0);
      c.restore();
      q.clearShadowLayer(); q.setStyle(Paint.Style.STROKE); q.setStrokeWidth(dp(3)); q.setColor(Color.WHITE); c.drawCircle(cx, cy, r, q);
    }
    void sharpen() {
      if ((scale < 1.2f && !lens) || shut) return; final int s = start(), w = getWidth() * 3 / 2, h = getHeight() * 5 / 2;
      for (int k = s; k <= (spread && s > 0 ? s + 1 : s) && k < book.count; k++) { final int i = k; if (sharp.containsKey(i)) continue;
        bg.execute(new Runnable() { public void run() {
          try { final Bitmap r = fit(book.render(i, w, h), w, h); post(new Runnable() { public void run() { if ((scale > 1 || lens) && start() == s) { sharp.put(i, r); invalidate(); } }}); }
          catch (Throwable e) { android.util.Log.w("Bookshelf", e); } }}); }
    }
    protected void onSizeChanged(int w, int h, int a, int b) { spread = w > h; scale = 1; tx = ty = dx = 0; cache.evictAll(); pending.clear(); }
    public boolean onTouchEvent(MotionEvent ev) {
      MotionEvent e = ev; if (rtl) { Matrix mm = new Matrix(); mm.setScale(-1, 1, getWidth() / 2f, 0); e = MotionEvent.obtain(ev); e.transform(mm); }
      if (anim != null && anim.isRunning()) return true;
      fy = e.getY(); int act = e.getActionMasked(); mx = e.getX(); my = e.getY();
      if (lens) { if (act == 1 || act == 3) lens = false; invalidate(); return true; }
      if (act == 0) { downX = mx; downY = my; if (prefs.getBoolean("magnify", true)) postDelayed(hold, 1000); }
      else if (act != 2 || Math.hypot(mx - downX, my - downY) > ViewConfiguration.get(getContext()).getScaledTouchSlop()) removeCallbacks(hold);
      pinch.onTouchEvent(e); touch.onTouchEvent(e);
      if ((e.getActionMasked() == 1 || e.getActionMasked() == 3) && dx != 0 && (anim == null || !anim.isRunning())) {
        if (Math.abs(dx) > getWidth() * .15f) turn(dx < 0); else slide(0, start()); }
      return true;
    }
    void turn(boolean fwd) { int t = fwd ? next(start()) : prev(start()); if (t < 0 || t >= book.count) slide(0, start()); else slide(fwd ? -getWidth() : getWidth(), t); }
    void slide(float to, final int target) {
      anim = ValueAnimator.ofFloat(dx, to); anim.setDuration(prefs.getInt("anim", 0) == 2 ? 0 : 420);
      anim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() { public void onAnimationUpdate(ValueAnimator a) { dx = (Float) a.getAnimatedValue(); invalidate(); }});
      anim.addListener(new AnimatorListenerAdapter() { public void onAnimationEnd(Animator a) {
        page = target; dx = 0; prefs.edit().putInt(id, page).apply(); if (next(start()) >= book.count) prefs.edit().putBoolean("done:" + id, true).apply(); invalidate(); if (reader != null) label(); }});
      anim.start();
    }
    Bitmap get(final int i) {
      if (i < 0 || i >= book.count) return null;
      if (sharp.containsKey(i)) return sharp.get(i);
      Bitmap b = cache.get(i); if (b != null || shut || !pending.add(i)) return b;
      final int w = getWidth(), h = getHeight();
      bg.execute(new Runnable() { public void run() {
        try { final Bitmap r = fit(book.render(i, w, h), w, h); r.prepareToDraw(); post(new Runnable() { public void run() { cache.put(i, r); pending.remove(i); invalidate(); }}); }
        catch (Throwable e) { android.util.Log.w("Bookshelf", e); }
      }});
      return null;
    }
    void put(Canvas c, Bitmap b, RectF r) { if (rtl) { c.save(); c.scale(-1, 1, r.centerX(), 0); c.drawBitmap(b, null, r, paint); c.restore(); } else c.drawBitmap(b, null, r, paint); }
    void sheet(Canvas c, int s, float off) {
      if (s < 0 || s >= book.count) return;
      if (spread && !wide(s)) { openBook(c, s, -1, off); return; }
      boolean two = span(s) == 2; Bitmap a = get(s), b = two ? get(s + 1) : null;
      if (a == null || (two && b == null)) return;
      float wa = (float) a.getWidth() / a.getHeight(), wb = b == null ? 0 : (float) b.getWidth() / b.getHeight();
      float h = Math.min(getHeight(), getWidth() / (wa + wb)), x = off + (getWidth() - h * (wa + wb)) / 2, y = (getHeight() - h) / 2;
      last.set(x, y, x + h * (wa + wb), y + h); all.set(last); put(c, a, new RectF(x, y, x + h * wa, y + h));
      if (b != null) put(c, b, new RectF(x + h * wa, y, x + h * (wa + wb), y + h));
    }
    protected void onDraw(Canvas c) {
      if (scale == 1 && !lens) sharp.clear();
      c.drawColor(Color.BLACK);
      if (spread && sp == null && book.count > 2) { get(page); Paint q = new Paint(Paint.ANTI_ALIAS_FLAG); q.setColor(0x99FFFFFF); q.setTextSize(dp(15)); q.setTextAlign(Paint.Align.CENTER); c.drawText("Preparing pages\u2026", getWidth() / 2f, getHeight() / 2f, q); return; }
      if (rtl) c.scale(-1, 1, getWidth() / 2f, 0); c.save(); c.translate(tx, ty); c.scale(scale, scale);
      int s = start(), W = getWidth();
      int t = dx < 0 ? next(s) : dx > 0 ? prev(s) : -1; if (t >= book.count) t = -1;
      int style = prefs.getInt("anim", 0);
      if (style != 0) { sheet(c, s, style == 2 ? 0 : dx); if (style == 1 && t >= 0) sheet(c, t, dx < 0 ? dx + W : dx - W); }
      else if (spread && !wide(s) && (t < 0 || !wide(t))) openBook(c, s, t);
      else if (dx < 0 && t >= 0) { sheet(c, t, 0); curl(c, s, W + dx); }
      else if (dx > 0 && t >= 0) { sheet(c, s, 0); curl(c, t, dx); }
      else sheet(c, s, dx * .2f);
      if (dx == 0 && bar != null && bar.marks().contains("" + s)) { Path p = new Path(); float x = last.right - dp(54), y = last.top;
        p.moveTo(x, y); p.lineTo(x + dp(26), y); p.lineTo(x + dp(26), y + dp(48)); p.lineTo(x + dp(13), y + dp(36)); p.lineTo(x, y + dp(48)); Paint q = new Paint(1); q.setColor(0xFFD92D20); c.drawPath(p, q); }
      c.restore(); if (lens) drawLens(c, s);
      get(next(s)); if (spread) get(next(s) + 1); get(prev(s)); if (spread && prev(s) > 0) get(prev(s) + 1);
      int far = next(next(s)); get(far); if (spread) get(far + 1);
    }
    boolean wide(int s) { if (s <= 0) return false; if (span(s) == 2) return aspects == null && (aspect(s) > 1.05f || aspect(s + 1) > 1.05f); return aspect(s) > 1.05f; }
    float width(int i) { Bitmap b = get(i <= -100 ? -100 - i : i); return b == null ? getWidth() / 2f : Math.min(getWidth() / 2f, (float) getHeight() * b.getWidth() / b.getHeight()); }
    void shade(Canvas c, float from, float to, float top, float bottom, int color) { Paint q = new Paint(); q.setShader(new LinearGradient(from, 0, to, 0, color, 0, Shader.TileMode.CLAMP)); c.drawRect(Math.min(from, to), top, Math.max(from, to), bottom, q); }
    void slot(Canvas c, int i, int side) {
      boolean blank = i <= -100; Bitmap b = get(blank ? -100 - i : i); if (b == null) return;
      float sx = getWidth() / 2f, w = width(i), h = w * b.getHeight() / b.getWidth(), x = side > 0 ? sx : sx - w, y = (getHeight() - h) / 2;
      last.set(x, y, x + w, y + h); if (all.isEmpty()) all.set(last); else all.union(last);
      if (blank) { Paint q = new Paint(); q.setColor(0xFFEDEAE2); c.drawRect(last, q); } else put(c, b, last);
      shade(c, sx, sx + side * dp(24), y, y + h, 0x28000000); }
    void half(Canvas c, float f, int dir) { float far = f + dir * 3 * getWidth(); c.clipRect(Math.min(f, far), -getHeight(), Math.max(f, far), 2 * getHeight()); }
    void openBook(Canvas c, int s, int t) { openBook(c, s, t, dx * .2f); }
    void openBook(Canvas c, int s, int t, float rubber) { all.setEmpty();
      float W = getWidth(), H = getHeight(), sx = W / 2, cy = H / 2, p = t < 0 ? 0 : Math.min(1, Math.abs(dx) / W);
      float from = s == 0 ? width(0) / 2 : 0, to = t == 0 ? width(0) / 2 : t < 0 ? from : 0, move = (t < 0 ? rubber : 0) - (from * (1 - p) + to * p);
      int left = leftOf(s), right = rightOf(s);
      c.save(); c.translate(move, 0);
      if (t < 0) { slot(c, left, -1); slot(c, right, 1); }
      else {
        int d = t > s ? 1 : -1, tl = leftOf(t), tr = rightOf(t), turning = d > 0 ? right : left, back = d > 0 ? tl : tr;
        slot(c, d > 0 ? left : right, -d); slot(c, d > 0 ? tr : tl, d);
        float pw = width(turning), f = sx + d * pw * (1 - p), a = (.5f - fy / H) * 12 * (float) Math.sin(Math.PI * p) * d;
        c.save(); c.rotate(a, f, cy); half(c, f, -d); c.rotate(-a, f, cy); slot(c, turning, d); c.restore();
        c.save(); c.rotate(a, f, cy); shade(c, f, f + d * dp(50), 0, H, 0x88000000); c.restore();
        c.save(); c.rotate(a, f, cy); c.scale(-1, 1, f, cy); half(c, f, d); c.rotate(-a, f, cy); c.scale(-1, 1, sx, cy); slot(c, back, -d); c.restore();
        c.save(); c.rotate(a, f, cy); shade(c, f, f - d * Math.min(dp(60), pw * p), 0, H, 0x55000000); c.restore();
      }
      c.restore(); last.offset(move, 0); all.offset(move, 0);
    }
    void curl(Canvas c, int s, float f) {
      float W = getWidth(), H = getHeight(), cy = H / 2, a = (.5f - fy / H) * 16 * Math.min(1, f / W * 2) * Math.min(1, (W - f) / W * 4);
      c.save(); c.rotate(a, f, cy); c.clipRect(f - 3 * W, -H, f, 2 * H); c.rotate(-a, f, cy); c.drawColor(Color.BLACK); sheet(c, s, 0); c.restore();
      Paint q = new Paint(); c.save(); c.rotate(a, f, cy);
      q.setShader(new LinearGradient(f, 0, f + dp(60), 0, 0x99000000, 0, Shader.TileMode.CLAMP)); c.drawRect(f, -H, f + dp(60), 2 * H, q); c.restore();
      c.save(); c.rotate(a, f, cy); c.scale(-1, 1, f, cy); c.clipRect(f, -H, f + 3 * W, 2 * H); c.rotate(-a, f, cy); sheet(c, s, 0);
      q.setShader(null); q.setColor(0xD9F4F1EC); c.drawRect(all, q); c.restore();
      c.save(); c.rotate(a, f, cy); q.setColor(0xFF000000); q.setShader(new LinearGradient(f, 0, f - dp(70), 0, 0x55000000, 0, Shader.TileMode.CLAMP)); c.drawRect(f - Math.min(dp(70), W - f), cy - H / 2, f, cy + H / 2, q); c.restore();
    }
    void shut() { shut = true; removeCallbacks(hold); if (anim != null) anim.cancel(); bg.execute(new Runnable() { public void run() { book.close(); }}); bg.shutdown(); }
  }
}
