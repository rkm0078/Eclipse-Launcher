package in.rkm.eclipse;

import static in.rkm.eclipse.Catalog.Entry;

import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.Uri;
import android.os.*;
import android.provider.*;
import android.util.*;
import android.view.*;
import android.view.animation.DecelerateInterpolator;
import android.widget.*;
import java.util.*;
import java.util.concurrent.*;

public class Home extends Activity {
  FrameLayout root, face;
  WallpaperTap wallpaperTap;
  ScreenLock screenLock;
  GridView drawer;
  LinearLayout date;
  TextClock clock, day;
  TextView battery;
  ImageView arrow;
  ImageView[] shortcuts = new ImageView[8];
  SharedPreferences prefs;
  Catalog catalog = new Catalog();
  boolean open, loaded;
  int revision;
  static final long RETURN_MS = 110;
  static final long WARM_REFRESH_MS = 500;
  final Runnable refreshApps = this::refresh;
  final ExecutorService worker = Executors.newSingleThreadExecutor();
  final LruCache<String, Drawable.ConstantState> cache = new LruCache<>(72);
  final Handler ui = new Handler(Looper.getMainLooper());
  final Apps adapter = new Apps();
  final BroadcastReceiver changes =
      new BroadcastReceiver() {
        public void onReceive(Context c, Intent i) {
          cache.evictAll();
          refresh();
        }
      };

  int dp(float v) {
    return Math.round(getResources().getDisplayMetrics().density * v);
  }

  FrameLayout.LayoutParams size(int w, int h) {
    return new FrameLayout.LayoutParams(w, h);
  }

  ImageView image() {
    ImageView v = new ImageView(this);
    v.setScaleType(ImageView.ScaleType.FIT_CENTER);
    return v;
  }

  @Override
  public void onCreate(Bundle b) {
    super.onCreate(b);
    prefs = getSharedPreferences("home", MODE_PRIVATE);
    if (Build.VERSION.SDK_INT >= 30) getWindow().setDecorFitsSystemWindows(false);
    else
      getWindow()
          .getDecorView()
          .setSystemUiVisibility(
              View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                  | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                  | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
    root =
        new FrameLayout(this) {
          int lastWidth = -1, lastHeight = -1;

          @Override
          protected void onMeasure(int widthSpec, int heightSpec) {
            int w = MeasureSpec.getSize(widthSpec) - face.getPaddingLeft() - face.getPaddingRight();
            int h =
                MeasureSpec.getSize(heightSpec) - face.getPaddingTop() - face.getPaddingBottom();
            if (w != lastWidth || h != lastHeight) {
              lastWidth = w;
              lastHeight = h;
              place(w, h);
            }
            super.onMeasure(widthSpec, heightSpec);
          }
        };
    root.setBackgroundColor(Color.BLACK);
    ImageView bg = image();
    bg.setScaleType(ImageView.ScaleType.FIT_XY);
    bg.setImageResource(R.drawable.eclipse);
    root.addView(bg, size(-1, -1));
    face = new FrameLayout(this);
    root.addView(face, size(-1, -1));
    screenLock = new ScreenLock(this);
    wallpaperTap = new WallpaperTap(face, screenLock::doubleTap);
    face.setOnTouchListener(wallpaperTap);
    face.setOnLongClickListener(
        v -> {
          wallpaperTap.reset();
          screenLock.hold();
          return true;
        });
    clock = new TextClock(this);
    clock.setTextColor(Color.WHITE);
    clock.setTypeface(Typeface.create("sans-serif-thin", 0));
    clock.setIncludeFontPadding(false);
    clock.setLetterSpacing(-.045f);
    android.text.SpannableString time = new android.text.SpannableString("HH:mm");
    time.setSpan(new android.text.style.ForegroundColorSpan(0xffff353c), 2, 3, 33);
    clock.setFormat12Hour(time);
    clock.setFormat24Hour(time);
    clock.setOnClickListener(v -> activity(new Intent(AlarmClock.ACTION_SHOW_ALARMS)));
    face.addView(clock, size(-2, -2));
    date = new LinearLayout(this);
    date.setGravity(Gravity.CENTER_VERTICAL);
    day = new TextClock(this);
    day.setFormat12Hour("EEE, d MMM");
    day.setFormat24Hour("EEE, d MMM");
    day.setTextColor(Color.WHITE);
    date.addView(day);
    battery = new TextView(this);
    battery.setTextColor(0xffdedede);
    battery.setCompoundDrawablePadding(dp(6));
    Drawable d = getDrawable(R.drawable.battery);
    d.setBounds(0, 0, dp(18), dp(18));
    battery.setCompoundDrawables(d, null, null, null);
    battery.setPadding(dp(14), 0, 0, 0);
    date.addView(battery);
    date.setOnClickListener(
        v ->
            activity(
                new Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse(
                        "content://com.android.calendar/time/" + System.currentTimeMillis()))));
    face.addView(date, size(-2, dp(44)));
    for (int i = 0; i < 8; i++) {
      final int slot = i;
      ImageView v = shortcuts[i] = image();
      face.addView(v, size(dp(60), dp(60)));
      v.setImageResource(Catalog.icons[i]);
      v.setContentDescription(Catalog.slots[i]);
      v.setOnClickListener(x -> openSlot(slot));
      v.setOnLongClickListener(
          x -> {
            pick(slot);
            return true;
          });
    }
    arrow = image();
    arrow.setImageResource(R.drawable.chevron);
    arrow.setPadding(dp(15), dp(15), dp(15), dp(15));
    arrow.setContentDescription("Open app drawer");
    arrow.setOnClickListener(v -> show(true, true));
    face.addView(arrow, size(dp(48), dp(48)));
    drawer = new GridView(this);
    drawer.setNumColumns(4);
    drawer.setStretchMode(GridView.STRETCH_COLUMN_WIDTH);
    drawer.setGravity(Gravity.CENTER);
    drawer.setVerticalScrollBarEnabled(false);
    drawer.setBackgroundColor(Color.BLACK);
    drawer.setSelector(new ColorDrawable(Color.TRANSPARENT));
    drawer.setClipToPadding(true);
    drawer.setAdapter(adapter);
    drawer.setVisibility(View.GONE);
    drawer.setOnItemClickListener((a, v, p, id) -> launch(adapter.getItem(p)));
    drawer.setOnItemLongClickListener(
        (a, v, p, id) -> {
          actions(adapter.getItem(p));
          return true;
        });
    root.addView(drawer, size(-1, -1));
    root.setOnApplyWindowInsetsListener(
        (v, ins) -> {
          int left = ins.getSystemWindowInsetLeft(),
              right = ins.getSystemWindowInsetRight(),
              top = ins.getSystemWindowInsetTop(),
              bottom = ins.getSystemWindowInsetBottom();
          if (Build.VERSION.SDK_INT >= 30) {
            Insets safe =
                ins.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            left = safe.left;
            top = safe.top;
            right = safe.right;
            bottom = safe.bottom;
          }
          face.setPadding(left, top, right, bottom);
          drawer.setPadding(left + dp(6), top + dp(14), right + dp(6), bottom + dp(14));
          return ins;
        });
    setContentView(root);
    if (Build.VERSION.SDK_INT >= 33)
      getOnBackInvokedDispatcher()
          .registerOnBackInvokedCallback(
              android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT, this::back);
  }

  int rowHeight;

  void place(int w, int h) {
    if (w <= 0 || h <= 0) return;
    boolean wide = w > h;
    int scale = Math.min(w, Math.round(h * .52f));
    int fs = Math.min(w / 5, h / 7);
    clock.setTextSize(TypedValue.COMPLEX_UNIT_PX, fs);
    int pad = Math.round(w * .059f), top = Math.round(h * .04f);
    move(clock, pad, top, -2, -2);
    int detail = Math.min(dp(17), Math.max(dp(12), scale / 22));
    day.setTextSize(0, detail);
    battery.setTextSize(0, detail);
    move(date, pad + dp(2), top + Math.round(fs * 1.09f), -2, dp(44));
    int hit =
        Math.min(
            Math.min(w / 4, Math.min(dp(68), (int) (h * (wide ? .15 : .19)))),
            Math.max(dp(44), h / 6));
    for (int i = 0; i < 8; i++) {
      int x = (int) (w * (.155 + .23 * (i % 4)));
      int y = (int) (h * (i < 4 ? (wide ? .55 : .705) : (wide ? .87 : .92)));
      int glyph =
          Math.min(
              hit - dp(8), Math.min(dp(i < 4 ? 37 : 43), Math.round(w * (i < 4 ? .094f : .109f))));
      int space = Math.max(0, (hit - glyph) / 2);
      shortcuts[i].setPadding(space, space, space, space);
      move(shortcuts[i], x - hit / 2, y - hit / 2, hit, hit);
    }
    int arrowSize = Math.min(dp(48), (int) (h * (wide ? .15 : .09)));
    int inset = Math.max(0, (arrowSize - dp(18)) / 2);
    arrow.setPadding(inset, inset, inset, inset);
    move(
        arrow,
        (w - arrowSize) / 2,
        (int) (h * (wide ? .71 : .81)) - arrowSize / 2,
        arrowSize,
        arrowSize);
    rowHeight = Math.max(dp(90), Math.min(dp(145), (h - dp(28)) / 6));
    adapter.notifyDataSetChanged();
  }

  void move(View v, int x, int y, int w, int h) {
    FrameLayout.LayoutParams p = size(w, h);
    p.leftMargin = x;
    p.topMargin = y;
    v.setLayoutParams(p);
  }

  @Override
  protected void onStart() {
    super.onStart();
    IntentFilter f = new IntentFilter();
    f.addAction(Intent.ACTION_PACKAGE_ADDED);
    f.addAction(Intent.ACTION_PACKAGE_CHANGED);
    f.addAction(Intent.ACTION_PACKAGE_REMOVED);
    f.addDataScheme("package");
    if (Build.VERSION.SDK_INT >= 33) registerReceiver(changes, f, Context.RECEIVER_NOT_EXPORTED);
    else registerReceiver(changes, f);
    // Keep the existing home views ready while the system finishes its gesture.
    if (loaded) {
      ui.postDelayed(refreshApps, WARM_REFRESH_MS);
      ui.postDelayed(tick, WARM_REFRESH_MS);
    } else {
      refresh();
      updateBattery();
    }
  }

  void updateBattery() {
    int value =
        getSystemService(BatteryManager.class)
            .getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY);
    battery.setVisibility(value >= 0 && value <= 100 ? View.VISIBLE : View.GONE);
    battery.setText(value + "%");
    ui.removeCallbacks(tick);
    ui.postDelayed(tick, 60000);
  }

  final Runnable tick = this::updateBattery;

  @Override
  protected void onPause() {
    wallpaperTap.reset();
    super.onPause();
  }

  @Override
  protected void onStop() {
    ui.removeCallbacks(tick);
    ui.removeCallbacks(refreshApps);
    ++revision;
    unregisterReceiver(changes);
    super.onStop();
  }

  @Override
  protected void onDestroy() {
    worker.shutdownNow();
    ui.removeCallbacksAndMessages(null);
    super.onDestroy();
  }

  void refresh() {
    ui.removeCallbacks(refreshApps);
    int mine = ++revision;
    worker.execute(
        () -> {
          try {
            Catalog next = Catalog.scan(getApplicationContext());
            ui.post(
                () -> {
                  if (!isDestroyed() && mine == revision) applyCatalog(next);
                });
          } catch (RuntimeException e) {
            ui.post(
                () -> {
                  if (!isDestroyed() && mine == revision)
                    toast("Could not load apps. Long-press the wallpaper for Home settings.");
                });
          }
        });
  }

  void applyCatalog(Catalog next) {
    catalog = next;
    loaded = true;
    bindHome();
    adapter.notifyDataSetChanged();
  }

  void bindHome() {
    for (int i = 0; i < 8; i++) {
      Entry e = catalog.get(i, prefs);
      ImageView v = shortcuts[i];
      if (e == null) {
        v.setTag(null);
        v.setImageResource(Catalog.icons[i]);
        v.setContentDescription("Choose " + Catalog.slots[i] + " app");
      } else {
        v.setContentDescription(e.label);
        if (e == catalog.defaults[i] && e.icon == 0) {
          v.setTag(null);
          v.setImageResource(Catalog.icons[i]);
        } else bindIcon(v, e);
      }
    }
  }

  void bindIcon(ImageView v, Entry e) {
    v.setTag(e);
    if (e.icon != 0) {
      v.setImageResource(e.icon);
      return;
    }
    Drawable.ConstantState saved = cache.get(e.key());
    if (saved != null) {
      v.setImageDrawable(saved.newDrawable(getResources()));
      return;
    }
    v.setImageDrawable(getPackageManager().getDefaultActivityIcon());
    if (e.info == null || worker.isShutdown()) return;
    worker.execute(
        () -> {
          try {
            Drawable icon = e.info.loadIcon(getPackageManager());
            if (icon == null) return;
            ui.post(
                () -> {
                  if (isDestroyed()) return;
                  if (icon.getConstantState() != null) cache.put(e.key(), icon.getConstantState());
                  if (v.getTag() == e) v.setImageDrawable(icon);
                });
          } catch (RuntimeException ignored) {
          }
        });
  }

  void openSlot(int slot) {
    Entry e = catalog.get(slot, prefs);
    if (e != null) {
      launch(e);
      return;
    }
    if (slot == 3) {
      activity(new Intent(Settings.ACTION_SETTINGS));
      return;
    }
    pick(slot);
  }

  void toast(String s) {
    Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
  }

  void launch(Entry e) {
    if (activity(
        Intent.makeMainActivity(e.component)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)))
      show(false, false);
    else refresh();
  }

  boolean activity(Intent i) {
    try {
      startActivity(i);
      return true;
    } catch (RuntimeException ex) {
      toast("App unavailable");
      return false;
    }
  }

  void homeSettings() {
    activity(new Intent(Settings.ACTION_HOME_SETTINGS));
  }

  void pin(int slot, Entry entry) {
    SharedPreferences.Editor ed = prefs.edit();
    if (entry == null) ed.remove("pin" + slot);
    else ed.putString("pin" + slot, entry.key());
    ed.apply();
    bindHome();
    show(false, false);
  }

  String itemName(Entry e) {
    return e.label + "\n" + e.component.getPackageName();
  }

  void pick(int slot) {
    if (!loaded) {
      toast("Loading apps…");
      return;
    }
    ArrayList<Entry> choices = new ArrayList<>(catalog.list);
    String[] labels = new String[choices.size() + 1];
    labels[0] = "Restore default";
    for (int i = 0; i < choices.size(); i++) labels[i + 1] = itemName(choices.get(i));
    new AlertDialog.Builder(this)
        .setTitle("Choose shortcut")
        .setItems(labels, (d, p) -> pin(slot, p == 0 ? null : choices.get(p - 1)))
        .show();
  }

  void actions(Entry e) {
    new AlertDialog.Builder(this)
        .setTitle(itemName(e))
        .setItems(
            new String[] {"Place on home screen", "App info"},
            (d, p) -> {
              if (p == 1)
                activity(
                    new Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts("package", e.component.getPackageName(), null)));
              else {
                String[] slots = new String[8];
                for (int i = 0; i < 8; i++) {
                  Entry old = catalog.get(i, prefs);
                  slots[i] =
                      (i < 4 ? "Top " : "Dock ")
                          + (i % 4 + 1)
                          + "   ·   "
                          + (old == null ? Catalog.slots[i] : old.label);
                }
                new AlertDialog.Builder(this)
                    .setTitle("Replace shortcut")
                    .setItems(slots, (dd, slot) -> pin(slot, e))
                    .show();
              }
            })
        .show();
  }

  class Apps extends BaseAdapter {
    public int getCount() {
      return catalog.list.size();
    }

    public Entry getItem(int p) {
      return catalog.list.get(p);
    }

    public long getItemId(int p) {
      return p;
    }

    public View getView(int p, View old, ViewGroup parent) {
      LinearLayout row = (LinearLayout) old;
      if (row == null) {
        row = new LinearLayout(Home.this);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setGravity(Gravity.CENTER);
        ImageView icon = image();
        row.addView(icon, dp(39), dp(39));
        TextView name = new TextView(Home.this);
        name.setTextColor(Color.WHITE);
        name.setGravity(Gravity.CENTER);
        name.setTextSize(13);
        name.setIncludeFontPadding(false);
        name.setPadding(dp(2), dp(7), dp(2), 0);
        name.setMaxLines(1);
        name.setEllipsize(android.text.TextUtils.TruncateAt.END);
        row.addView(name, -1, -2);
      }
      row.setLayoutParams(new AbsListView.LayoutParams(-1, Math.max(dp(90), rowHeight)));
      Entry e = getItem(p);
      bindIcon((ImageView) row.getChildAt(0), e);
      ((TextView) row.getChildAt(1)).setText(e.label);
      return row;
    }
  }

  void show(boolean toApps, boolean animate) {
    wallpaperTap.reset();
    if (!toApps
        && !open
        && drawer.getVisibility() == View.GONE
        && face.getVisibility() == View.VISIBLE
        && face.getAlpha() == 1f) return;
    open = toApps;
    drawer.animate().cancel();
    face.animate().cancel();
    if (!animate) {
      drawer.setTranslationY(0);
      face.setAlpha(1);
      drawer.setVisibility(open ? 0 : 8);
      face.setVisibility(open ? 8 : 0);
      if (!open) drawer.setSelection(0);
      return;
    }
    float dy = Math.max(1, root.getHeight());
    face.setVisibility(View.VISIBLE);
    if (toApps && drawer.getVisibility() != View.VISIBLE) {
      drawer.setTranslationY(dy);
      drawer.setVisibility(View.VISIBLE);
    }
    face.animate().alpha(toApps ? .3f : 1f).setDuration(toApps ? 210 : 90).start();
    drawer
        .animate()
        .translationY(toApps ? 0 : dy)
        .setDuration(toApps ? 230 : RETURN_MS)
        .setInterpolator(new DecelerateInterpolator(1.65f))
        .withEndAction(
            () -> {
              if (open == toApps) {
                if (open) face.setVisibility(View.GONE);
                else {
                  drawer.setVisibility(View.GONE);
                  drawer.setSelection(0);
                }
              }
            })
        .start();
  }

  float startX, startY;
  boolean eligible, swiped;

  @Override
  public boolean dispatchTouchEvent(MotionEvent ev) {
    switch (ev.getActionMasked()) {
      case MotionEvent.ACTION_DOWN:
        startX = ev.getX();
        startY = ev.getY();
        eligible = !open || !drawer.canScrollVertically(-1);
        swiped = false;
        break;
      case MotionEvent.ACTION_POINTER_DOWN:
        eligible = false;
        break;
      case MotionEvent.ACTION_MOVE:
      case MotionEvent.ACTION_UP:
        if (swiped) return true;
        float delta = ev.getY() - startY;
        if (eligible && open && delta < -dp(9)) eligible = false;
        if (eligible
            && (open ? delta : -delta) > dp(46)
            && Math.abs(delta) > 1.25f * Math.abs(ev.getX() - startX)) {
          MotionEvent cancel = MotionEvent.obtain(ev);
          cancel.setAction(MotionEvent.ACTION_CANCEL);
          super.dispatchTouchEvent(cancel);
          cancel.recycle();
          swiped = true;
          show(!open, true);
          return true;
        }
        break;
    }
    return super.dispatchTouchEvent(ev);
  }

  @Override
  protected void onNewIntent(Intent intent) {
    super.onNewIntent(intent);
    setIntent(intent);
    show(false, false);
  }

  void back() {
    if (open) {
      show(false, true);
      return;
    }
    if (!getIntent().hasCategory(Intent.CATEGORY_HOME)) moveTaskToBack(true);
  }

  @Override
  public void onBackPressed() {
    back();
  }
}
