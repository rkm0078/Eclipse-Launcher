package in.rkm.eclipse;

import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;

import android.app.*;
import android.app.admin.DevicePolicyManager;
import android.content.*;
import android.content.pm.*;
import android.graphics.*;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import org.robolectric.shadows.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35, qualifiers = "w360dp-h804dp-xxhdpi")
public class FlowTest {
  Home h;
  Catalog c;
  final String[] labels = {
    "Browser",
    "Calculator",
    "Calendar",
    "Camera",
    "Clock",
    "Contacts",
    "Files",
    "Gallery",
    "GitHub",
    "Gmail",
    "Maps",
    "Messages",
    "Music",
    "Notes",
    "Phone",
    "Play Store",
    "Recorder",
    "Settings",
    "Spotify",
    "Telegram",
    "Videos",
    "Weather",
    "WhatsApp",
    "YouTube"
  };
  final String[] pkgs = {
    "com.android.chrome",
    "com.coloros.calculator",
    "com.google.android.calendar",
    "com.oplus.camera",
    "com.android.deskclock",
    "com.android.contacts",
    "com.coloros.filemanager",
    "com.coloros.gallery3d",
    "com.github.android",
    "com.google.android.gm",
    "com.google.android.apps.maps",
    "in.rkm.messages",
    "in.rkm.music",
    "com.google.android.keep",
    "in.rkm.obsidian",
    "com.android.vending",
    "com.coloros.soundrecorder",
    "com.android.settings",
    "com.spotify.music",
    "org.telegram.messenger",
    "com.coloros.video",
    "com.coloros.weather",
    "com.whatsapp",
    "com.google.android.youtube"
  };

  @Before
  public void setup() {
    h = Robolectric.buildActivity(Home.class).setup().get();
    h.revision++;
    c = new Catalog();
    for (int i = labels.length - 1; i >= 0; i--)
      c.list.add(new Catalog.Entry(new ComponentName(pkgs[i], pkgs[i] + ".Main"), labels[i], null));
    c.choose(new String[8]);
    h.applyCatalog(c);
  }

  @Test
  public void userApps() {
    assertEquals(24, h.drawer.getCount());
    for (int i = 0; i < 24; i++) {
      assertEquals(labels[i], c.list.get(i).label);
      assertNotEquals(0, c.list.get(i).icon);
    }
  }

  @Test
  public void noSelf() {
    assertFalse(
        Catalog.scan(h).list.stream()
            .anyMatch(e -> e.component.getPackageName().equals(h.getPackageName())));
  }

  @Test
  public void declaredHome() {
    Intent intent =
        new Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_HOME)
            .setPackage(h.getPackageName());
    assertFalse(
        h.getPackageManager()
            .queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
            .isEmpty());
  }

  @Test
  public void empty() {
    h.applyCatalog(new Catalog());
    assertEquals(0, h.drawer.getCount());
    h.openSlot(0);
    assertTrue(ShadowAlertDialog.getLatestAlertDialog().isShowing());
  }

  @Test
  public void settings() {
    h.face.performLongClick();
    assertEquals(Settings.ACTION_HOME_SETTINGS, shadowOf(h).getNextStartedActivity().getAction());
  }

  @Test
  public void opens() {
    h.arrow.performClick();
    assertTrue(h.open);
    h.back();
    assertFalse(h.open);
  }

  @Test
  public void homeButton() {
    h.show(true, false);
    h.onNewIntent(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME));
    assertFalse(h.open);
    assertEquals(8, h.drawer.getVisibility());
  }

  @Test
  public void defaultApps() {
    for (int i = 0; i < 8; i++) {
      assertEquals(Catalog.icons[i], c.get(i, h.prefs).icon);
      assertNotNull(h.shortcuts[i].getContentDescription());
    }
  }

  @Test
  public void pins() {
    h.pin(1, c.list.get(0));
    assertEquals("Browser", h.shortcuts[1].getContentDescription());
    h.applyCatalog(c);
    assertEquals("Browser", c.get(1, h.prefs).label);
    h.pin(1, null);
    assertEquals("Files", c.get(1, h.prefs).label);
  }

  @Test
  public void missingApp() {
    h.prefs.edit().putString("pin4", "missing/removed").apply();
    assertEquals("Phone", c.get(4, h.prefs).label);
  }

  @Test
  public void launchIntent() {
    h.shortcuts[4].performClick();
    Intent i = shadowOf(h).getNextStartedActivity();
    assertEquals("in.rkm.obsidian", i.getComponent().getPackageName());
    assertTrue(i.hasCategory(Intent.CATEGORY_LAUNCHER));
    assertNotEquals(0, i.getFlags() & Intent.FLAG_ACTIVITY_NEW_TASK);
  }

  @Test
  public void launchDrawer() {
    h.show(true, false);
    h.drawer.performItemClick(null, 12, 12);
    assertEquals(
        "in.rkm.music", shadowOf(h).getNextStartedActivity().getComponent().getPackageName());
    assertFalse(h.open);
  }

  void touch(int action, int y) {
    MotionEvent e = MotionEvent.obtain(0, 0, action, h.dp(175), h.dp(y), 0);
    h.dispatchTouchEvent(e);
    e.recycle();
  }

  @Test
  public void swipe() {
    touch(0, 410);
    touch(2, 250);
    touch(1, 200);
    assertTrue(h.open);
    touch(0, 250);
    touch(2, 360);
    touch(1, 430);
    assertFalse(h.open);
  }

  @Test
  public void smallMove() {
    touch(0, 410);
    touch(2, 390);
    touch(1, 390);
    assertFalse(h.open);
  }

  @Test
  public void scroll() {
    for (int i = 0; i < 40; i++) c.list.add(c.list.get(0));
    h.applyCatalog(c);
    h.show(true, false);
    measure(360, 804);
    assertTrue(h.drawer.canScrollVertically(1));
    h.drawer.setSelection(27);
    measure(360, 804);
    assertTrue(h.drawer.canScrollVertically(-1));
    touch(0, 270);
    touch(2, 420);
    touch(1, 460);
    assertTrue(h.open);
  }

  void measure(int width, int height) {
    int w = h.dp(width), ht = h.dp(height);
    for (int i = 0; i < 3; i++) {
      h.root.measure(
          View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
          View.MeasureSpec.makeMeasureSpec(ht, View.MeasureSpec.EXACTLY));
      h.root.layout(0, 0, w, ht);
    }
  }

  @Test
  public void fits() {
    for (int[] s : new int[][] {{320, 568}, {360, 804}, {412, 915}, {804, 360}}) {
      measure(s[0], s[1]);
      for (View v : h.shortcuts) {
        assertTrue(v.getBottom() <= h.root.getHeight());
        assertTrue(v.getLeft() >= 0);
        assertTrue(v.getRight() <= h.root.getWidth());
      }
      assertTrue(h.shortcuts[0].getBottom() <= h.arrow.getTop());
      assertTrue(h.arrow.getBottom() <= h.shortcuts[4].getTop());
    }
  }

  @Test
  @GraphicsMode(GraphicsMode.Mode.NATIVE)
  public void render() throws Exception {
    h.face.setPadding(0, h.dp(28), 0, h.dp(22));
    h.drawer.setPadding(h.dp(6), h.dp(42), h.dp(6), h.dp(36));
    h.battery.setVisibility(View.VISIBLE);
    h.battery.setText("82%");
    for (boolean apps : new boolean[] {false, true}) {
      h.show(apps, false);
      measure(360, 804);
      Bitmap b =
          Bitmap.createBitmap(h.root.getWidth(), h.root.getHeight(), Bitmap.Config.ARGB_8888);
      h.root.draw(new Canvas(b));
      if (apps) {
        assertEquals(24, h.drawer.getChildCount());
        assertEquals(4, h.drawer.getNumColumns());
      }
      String path = System.getProperty("eclipse.shots");
      if (path != null)
        try (FileOutputStream f =
            new FileOutputStream(path + (apps ? "/drawer.png" : "/home.png"))) {
          b.compress(Bitmap.CompressFormat.PNG, 100, f);
        }
    }
  }

  static final String[][] phoneApps = {
    {"Calculator", "com.coloros.calculator"}, {"Calendar", "com.google.android.calendar"},
    {"Camera", "com.oplus.camera"}, {"ChatGPT", "com.openai.chatgpt"},
    {"Chrome Beta", "com.chrome.beta"}, {"Clock", "com.android.deskclock"},
    {"Compass", "com.coloros.compass"}, {"Discord", "com.discord"},
    {"Facebook", "com.facebook.katana"}, {"Free Fire MAX", "com.dts.freefiremax"},
    {"Games", "com.oplus.games"}, {"Gmail", "com.google.android.gm"},
    {"Google", "com.google.android.googlequicksearchbox"}, {"Instagram", "com.instagram.android"},
    {"LinkedIn", "com.linkedin.android"}, {"Maps", "com.google.android.apps.maps"},
    {"Messages", "in.rkm.messages"}, {"Music", "in.rkm.music"},
    {"My Files", "com.coloros.filemanager"}, {"Pawxy", "com.pawxy.browser"},
    {"Phone", "in.rkm.obsidian"}, {"PhonePe", "com.phonepe.app"},
    {"Photos", "com.google.android.apps.photos"}, {"Play Store", "com.android.vending"},
    {"Recorder", "com.coloros.soundrecorder"}, {"Settings", "com.android.settings"},
    {"Snapchat", "com.snapchat.android"}, {"VegaMovies", "sample.variant"},
    {"WhatsApp", "com.whatsapp"}, {"YouTube", "com.google.android.youtube"}
  };

  Catalog installed() {
    Catalog result = new Catalog();
    for (String[] pair : phoneApps)
      result.list.add(
          new Catalog.Entry(new ComponentName(pair[1], pair[1] + ".Main"), pair[0], null));
    result.choose(new String[8]);
    return result;
  }

  @Test
  public void allThirtyIcons() {
    Catalog fixture = installed();
    Set<Integer> distinct = new HashSet<>();
    for (Catalog.Entry e : fixture.list) {
      assertNotEquals(e.label, 0, e.icon);
      assertNotNull(h.getDrawable(e.icon));
      assertTrue(e.label, distinct.add(e.icon));
    }
    assertEquals(30, distinct.size());
  }

  @Test
  public void paymentAppUsesPackage() {
    assertEquals(0, Catalog.artwork("example.unrelated", "PhonePe"));
    assertEquals(R.drawable.phonepe, Catalog.artwork("com.phonepe.app", "PhonePe"));
  }

  @Test
  public void variantPackages() {
    assertEquals(R.drawable.vegamovies, Catalog.artwork("some.variant", "VegaMovies"));
    assertEquals(R.drawable.games, Catalog.artwork("system.games", "Games"));
    assertEquals(R.drawable.compass, Catalog.artwork("device.compass", "Compass"));
    assertEquals(0, Catalog.artwork("demo", "Games Store"));
    assertEquals(
        R.drawable.google, Catalog.artwork("com.google.android.googlequicksearchbox", "Games"));
  }

  @Test
  public void newPins() {
    Catalog fixture = installed();
    h.applyCatalog(fixture);
    for (Catalog.Entry e : fixture.list) {
      h.pin(2, e);
      assertEquals(e.label, h.shortcuts[2].getContentDescription());
      assertEquals(e.key(), fixture.get(2, h.prefs).key());
      assertNotNull(h.shortcuts[2].getDrawable());
    }
  }

  @Test
  @GraphicsMode(GraphicsMode.Mode.NATIVE)
  public void realmeGrid() throws Exception {
    h.applyCatalog(installed());
    h.face.setPadding(0, h.dp(40), 0, h.dp(20));
    h.drawer.setPadding(h.dp(6), h.dp(54), h.dp(6), h.dp(34));
    h.show(true, false);
    measure(360, 804);
    assertTrue(h.drawer.getClipToPadding());
    for (int pos : new int[] {0, 8, 4}) {
      if (pos == 4) h.drawer.setSelectionFromTop(pos, -h.dp(62));
      else h.drawer.setSelection(pos);
      measure(360, 804);
      Bitmap b =
          Bitmap.createBitmap(h.root.getWidth(), h.root.getHeight(), Bitmap.Config.ARGB_8888);
      h.root.draw(new Canvas(b));
      if (pos == 4) assertTrue(h.drawer.getChildAt(0).getTop() < h.drawer.getPaddingTop());
      for (int y = 0; y < h.dp(40); y += 2)
        for (int x = 0; x < b.getWidth(); x += 2) assertEquals(Color.BLACK, b.getPixel(x, y));
      String path = System.getProperty("eclipse.shots");
      if (path != null)
        try (FileOutputStream f = new FileOutputStream(path + "/apps-" + pos + ".png")) {
          b.compress(Bitmap.CompressFormat.PNG, 100, f);
        }
    }
  }

  void event(long start, long t, int action, int x, int y) {
    MotionEvent e = MotionEvent.obtain(start, t, action, h.dp(x), h.dp(y), 0);
    h.root.dispatchTouchEvent(e);
    e.recycle();
  }

  void tap(long start, int x, int y) {
    event(start, start, MotionEvent.ACTION_DOWN, x, y);
    event(start, start + 45, MotionEvent.ACTION_UP, x, y);
  }

  void activate() {
    measure(360, 804);
    shadowOf(h.getSystemService(DevicePolicyManager.class))
        .setActiveAdmin(new ComponentName(h, LockAdmin.class));
  }

  boolean locked() {
    return h.getSystemService(KeyguardManager.class).isKeyguardLocked();
  }

  @Test
  public void doubleTapApproved() {
    activate();
    tap(500, 140, 303);
    assertFalse(locked());
    tap(670, 141, 305);
    assertTrue(locked());
  }

  @Test
  public void lockRequiresConsent() {
    shadowOf(h.getPackageManager()).setSystemFeature(PackageManager.FEATURE_DEVICE_ADMIN, true);
    measure(360, 804);
    tap(300, 126, 309);
    tap(450, 126, 309);
    AlertDialog dialog = ShadowAlertDialog.getLatestAlertDialog();
    assertTrue(dialog.isShowing());
    assertFalse(locked());
    assertNull(shadowOf(h).getNextStartedActivity());
    dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
    shadowOf(Looper.getMainLooper()).idle();
    Intent requested = shadowOf(h).getNextStartedActivity();
    assertEquals(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN, requested.getAction());
    assertEquals(
        new ComponentName(h, LockAdmin.class),
        requested.getParcelableExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN));
    assertFalse(locked());
  }

  @Test
  public void lockCancel() {
    shadowOf(h.getPackageManager()).setSystemFeature(PackageManager.FEATURE_DEVICE_ADMIN, true);
    measure(360, 804);
    tap(300, 126, 309);
    tap(450, 126, 309);
    AlertDialog dialog = ShadowAlertDialog.getLatestAlertDialog();
    dialog.getButton(AlertDialog.BUTTON_NEGATIVE).performClick();
    shadowOf(Looper.getMainLooper()).idle();
    assertFalse(locked());
    assertNull(shadowOf(h).getNextStartedActivity());
  }

  @Test
  public void lockIgnoresMotion() {
    activate();
    tap(100, 110, 305);
    event(240, 240, 0, 110, 305);
    event(240, 280, 2, 110, 240);
    event(240, 310, 1, 110, 305);
    assertFalse(locked());
    tap(1200, 125, 301);
    tap(1360, 313, 310);
    assertFalse(locked());
    tap(2100, 313, 310);
    assertFalse(locked());
    event(2250, 2250, 0, 313, 310);
    event(2250, 2260, 3, 313, 310);
    tap(2320, 313, 310);
    assertFalse(locked());
  }

  @Test
  public void lockSkipsDrawerAndShortcuts() {
    activate();
    h.show(true, false);
    measure(360, 804);
    tap(100, 140, 300);
    tap(230, 140, 300);
    assertFalse(locked());
    h.show(false, false);
    measure(360, 804);
    shadowOf(Looper.getMainLooper()).idle();
    while (shadowOf(h).getNextStartedActivity() != null) {
      // Discard earlier drawer clicks before verifying the home shortcut.
    }
    h.show(false, false);
    measure(360, 804);
    View icon = h.shortcuts[0];
    int x = (icon.getLeft() + icon.getRight()) / (2 * h.dp(1));
    int y = (icon.getTop() + icon.getBottom()) / (2 * h.dp(1));
    tap(500, x, y);
    tap(665, x, y);
    shadowOf(Looper.getMainLooper()).idle();
    assertFalse(locked());
    Intent intent = shadowOf(h).getNextStartedActivity();
    assertNotNull(intent);
    assertEquals("com.coloros.gallery3d", intent.getComponent().getPackageName());
  }

  @Test
  public void lockSkipsLongPress() {
    activate();
    tap(120, 150, 330);
    event(300, 300, 0, 150, 330);
    event(300, 1100, 1, 150, 330);
    assertFalse(locked());
  }

  @Test
  public void lockRevocation() {
    activate();
    h.face.performLongClick();
    AlertDialog dialog = ShadowAlertDialog.getLatestAlertDialog();
    assertTrue(dialog.isShowing());
    shadowOf(dialog).clickOnItem(1);
    assertFalse(
        h.getSystemService(DevicePolicyManager.class)
            .isAdminActive(new ComponentName(h, LockAdmin.class)));
  }

  @Test
  public void lockPolicyOnly() throws Exception {
    ActivityInfo receiver =
        h.getPackageManager()
            .getReceiverInfo(new ComponentName(h, LockAdmin.class), PackageManager.GET_META_DATA);
    assertEquals("android.permission.BIND_DEVICE_ADMIN", receiver.permission);
    android.content.res.XmlResourceParser xml = h.getResources().getXml(R.xml.lock_policy);
    List<String> tags = new ArrayList<>();
    while (xml.next() != org.xmlpull.v1.XmlPullParser.END_DOCUMENT)
      if (xml.getEventType() == org.xmlpull.v1.XmlPullParser.START_TAG) tags.add(xml.getName());
    xml.close();
    assertEquals(Arrays.asList("device-admin", "uses-policies", "force-lock"), tags);
  }

  @Test
  public void closeIsShorterThanOpening() {
    h.show(true, true);
    assertEquals(230L, h.drawer.animate().getDuration());
    h.back();
    assertEquals(110L, h.drawer.animate().getDuration());
    assertEquals(90L, h.face.animate().getDuration());
  }

  @Test
  public void homeInterruptsDrawerWithoutDimOverlay() {
    h.show(true, false);
    h.face.setAlpha(.3f);
    h.back();
    h.onNewIntent(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME));
    assertFalse(h.open);
    assertEquals(View.GONE, h.drawer.getVisibility());
    assertEquals(View.VISIBLE, h.face.getVisibility());
    assertEquals(1f, h.face.getAlpha(), 0f);
    assertEquals(0f, h.drawer.getTranslationY(), 0f);
  }

  @Test
  public void warmReturnReusesShortcutsBeforeRescan() {
    h.pin(0, c.list.get(2));
    h.onStop();
    int before = h.revision;
    h.onStart();
    assertEquals(before, h.revision);
    assertSame(c, h.catalog);
    assertEquals("Calendar", h.shortcuts[0].getContentDescription());
    shadowOf(Looper.getMainLooper()).idleFor(501, java.util.concurrent.TimeUnit.MILLISECONDS);
    assertEquals(before + 1, h.revision);
  }

  @Test
  public void leavingHomeCancelsPendingScan() {
    h.onStop();
    h.onStart();
    h.onStop();
    int before = h.revision;
    shadowOf(Looper.getMainLooper()).idleFor(600, java.util.concurrent.TimeUnit.MILLISECONDS);
    assertEquals(before, h.revision);
  }
}
