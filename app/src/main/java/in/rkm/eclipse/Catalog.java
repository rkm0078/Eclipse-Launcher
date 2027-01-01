package in.rkm.eclipse;

import android.content.*;
import android.content.pm.*;
import android.net.Uri;
import android.provider.Telephony;
import android.telecom.TelecomManager;
import java.text.Collator;
import java.util.*;

final class Catalog {
  static final int[] icons = {
    R.drawable.gallery,
    R.drawable.files,
    R.drawable.browser,
    R.drawable.settings,
    R.drawable.phone,
    R.drawable.messages,
    R.drawable.music,
    R.drawable.camera
  };
  static final String[] slots = {
    "Gallery", "Files", "Browser", "Settings", "Phone", "Messages", "Music", "Camera"
  };
  private static final Map<String, Integer> map = new HashMap<>();

  static void add(int id, String packages) {
    for (String s : packages.split(" ")) map.put(s, id);
  }

  static {
    add(
        icons[0],
        "com.google.android.apps.photos com.coloros.gallery3d com.oplus.gallery"
            + " com.android.gallery3d com.sec.android.gallery3d com.miui.gallery");
    add(
        icons[1],
        "com.google.android.apps.nbu.files com.android.documentsui com.google.android.documentsui"
            + " com.coloros.filemanager com.oplus.filemanager com.sec.android.app.myfiles"
            + " com.android.fileexplorer");
    add(
        icons[2],
        "com.android.chrome com.chrome.beta com.android.browser com.heytap.browser"
            + " com.brave.browser org.mozilla.firefox com.microsoft.emmx"
            + " com.sec.android.app.sbrowser");
    add(icons[3], "com.android.settings");
    add(
        icons[4],
        "in.rkm.obsidian com.google.android.dialer com.samsung.android.dialer com.android.dialer"
            + " com.oplus.dialer com.oplus.dialer.contacts");
    add(
        icons[5],
        "in.rkm.messages com.google.android.apps.messaging com.android.mms"
            + " com.samsung.android.messaging com.android.messaging");
    add(
        icons[6],
        "in.rkm.music com.android.music com.heytap.music com.oplus.music"
            + " com.google.android.apps.youtube.music com.sec.android.app.music com.miui.player"
            + " org.videolan.vlc");
    add(
        icons[7],
        "com.android.camera com.android.camera2 com.oplus.camera com.oppo.camera"
            + " com.sec.android.app.camera com.google.android.GoogleCamera com.coloros.camera");
    add(
        R.drawable.contacts,
        "com.android.contacts com.google.android.contacts com.samsung.android.contacts"
            + " com.coloros.contacts");
    add(
        R.drawable.clock,
        "com.android.deskclock com.google.android.deskclock com.coloros.alarmclock"
            + " com.sec.android.app.clockpackage");
    add(
        R.drawable.calculator,
        "com.android.calculator2 com.google.android.calculator com.coloros.calculator"
            + " com.sec.android.app.popupcalculator com.miui.calculator");
    add(
        R.drawable.calendar,
        "com.android.calendar com.google.android.calendar com.samsung.android.calendar");
    add(R.drawable.maps, "com.google.android.apps.maps");
    add(R.drawable.github, "com.github.android");
    add(R.drawable.gmail, "com.google.android.gm");
    add(
        R.drawable.notes,
        "com.google.android.keep com.coloros.note com.oplus.note com.samsung.android.app.notes"
            + " com.miui.notes");
    add(R.drawable.playstore, "com.android.vending");
    add(
        R.drawable.recorder,
        "com.coloros.soundrecorder com.oplus.soundrecorder com.google.android.apps.recorder"
            + " com.android.soundrecorder com.sec.android.app.voicenote");
    add(R.drawable.spotify, "com.spotify.music");
    add(R.drawable.telegram, "org.telegram.messenger org.telegram.messenger.web");
    add(R.drawable.videos, "com.coloros.video com.heytap.video com.android.video");
    add(
        R.drawable.weather,
        "com.coloros.weather com.oplus.weather com.google.android.apps.weather com.miui.weather2");
    add(R.drawable.whatsapp, "com.whatsapp com.whatsapp.w4b");
    add(R.drawable.youtube, "com.google.android.youtube");
    add(R.drawable.chatgpt, "com.openai.chatgpt");
    add(
        R.drawable.compass,
        "com.coloros.compass com.oplus.compass com.oneplus.compass com.miui.compass"
            + " com.realme.compass");
    add(R.drawable.discord, "com.discord");
    add(R.drawable.facebook, "com.facebook.katana com.facebook.lite");
    add(R.drawable.freefire, "com.dts.freefiremax com.dts.freefireth");
    add(
        R.drawable.games,
        "com.oplus.games com.coloros.gamespace com.oplus.gamespace com.oneplus.gamespace"
            + " com.heytap.gamecenter com.nearme.gamecenter");
    add(R.drawable.google, "com.google.android.googlequicksearchbox");
    add(R.drawable.instagram, "com.instagram.android com.instagram.lite");
    add(R.drawable.linkedin, "com.linkedin.android");
    add(R.drawable.pawxy, "com.pawxy.browser");
    add(R.drawable.phonepe, "com.phonepe.app");
    add(R.drawable.snapchat, "com.snapchat.android");
    add(R.drawable.vegamovies, "com.vegamovies.app");
  }

  // Device-specific utilities and shortcuts may use different package IDs.
  // Match only exact labels here. Never infer a payment app from its name.
  static int artwork(String pkg, String title) {
    Integer known = map.get(pkg);
    if (known != null) return known;
    switch (title.toLowerCase(Locale.ROOT)) {
      case "compass":
        return R.drawable.compass;
      case "games":
        return R.drawable.games;
      case "vegamovies":
      case "vega movies":
        return R.drawable.vegamovies;
      default:
        return 0;
    }
  }

  static final class Entry {
    final ComponentName component;
    final String label;
    final int icon;
    final ResolveInfo info;

    Entry(ComponentName c, String name, ResolveInfo ri) {
      component = c;
      info = ri;
      label =
          name == null || name.trim().isEmpty()
              ? c.getPackageName()
              : name.trim().replace('\n', ' ');
      icon = artwork(c.getPackageName(), label);
    }

    String key() {
      return component.flattenToString();
    }
  }

  final List<Entry> list = new ArrayList<>();
  final Entry[] defaults = new Entry[8];
  final Map<String, Entry> index = new HashMap<>();

  static Catalog scan(Context ctx) {
    Catalog result = new Catalog();
    PackageManager pm = ctx.getPackageManager();
    Intent query = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
    for (ResolveInfo ri : pm.queryIntentActivities(query, 0)) {
      ActivityInfo ai = ri.activityInfo;
      if (ai == null || !ai.enabled || !ai.exported || ctx.getPackageName().equals(ai.packageName))
        continue;
      ComponentName c = new ComponentName(ai.packageName, ai.name);
      String label = ai.packageName;
      try {
        CharSequence l = ri.loadLabel(pm);
        if (l != null) label = l.toString();
      } catch (RuntimeException ignored) {
      }
      Entry e = new Entry(c, label, ri);
      if (result.index.put(e.key(), e) == null) result.list.add(e);
    }
    String[] preferred = {
      "com.google.android.apps.photos",
      "com.google.android.apps.nbu.files",
      "com.android.chrome",
      "com.android.settings",
      "in.rkm.obsidian",
      "in.rkm.messages",
      "in.rkm.music",
      "com.oplus.camera"
    };
    try {
      String sms = Telephony.Sms.getDefaultSmsPackage(ctx);
      if (sms != null) preferred[5] = sms;
    } catch (RuntimeException ignored) {
    }
    try {
      String dial = ctx.getSystemService(TelecomManager.class).getDefaultDialerPackage();
      if (dial != null) preferred[4] = dial;
    } catch (RuntimeException ignored) {
    }
    try {
      ResolveInfo r =
          pm.resolveActivity(
              new Intent(Intent.ACTION_VIEW, Uri.parse("https://example.org/")),
              PackageManager.MATCH_DEFAULT_ONLY);
      if (r != null && r.activityInfo != null) preferred[2] = r.activityInfo.packageName;
    } catch (RuntimeException ignored) {
    }
    result.choose(preferred);
    return result;
  }

  void choose(String[] preferred) {
    Collator collator = Collator.getInstance();
    list.sort(
        (a, b) -> {
          int v = collator.compare(a.label, b.label);
          return v == 0 ? a.key().compareTo(b.key()) : v;
        });
    for (Entry e : list) {
      index.put(e.key(), e);
      for (int i = 0; i < 8; i++) {
        if (e.component.getPackageName().equals(preferred[i])) defaults[i] = e;
        else if (defaults[i] == null && e.icon == icons[i]) defaults[i] = e;
      }
    }
  }

  Entry get(int i, SharedPreferences prefs) {
    Entry e = index.get(prefs.getString("pin" + i, ""));
    return e != null ? e : defaults[i];
  }
}
