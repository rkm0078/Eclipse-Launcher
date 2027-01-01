package in.rkm.eclipse;

import android.app.AlertDialog;
import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.provider.Settings;

final class ScreenLock {
  private final Home home;
  private final DevicePolicyManager policy;
  private final ComponentName admin;

  ScreenLock(Home home) {
    this.home = home;
    policy = home.getSystemService(DevicePolicyManager.class);
    admin = new ComponentName(home, LockAdmin.class);
  }

  private boolean enabled() {
    try {
      return policy != null && policy.isAdminActive(admin);
    } catch (RuntimeException e) {
      return false;
    }
  }

  void doubleTap() {
    if (home.open || home.isFinishing() || home.isDestroyed()) return;
    if (enabled()) {
      try {
        policy.lockNow();
      } catch (RuntimeException ex) {
        home.toast("Android could not lock the screen. Check Device admin apps in Settings.");
      }
      return;
    }
    if (policy == null
        || !home.getPackageManager().hasSystemFeature(PackageManager.FEATURE_DEVICE_ADMIN)) {
      home.toast("Device administrator screen locking is unavailable on this device.");
      return;
    }
    new AlertDialog.Builder(home)
        .setTitle("Enable double-tap to lock?")
        .setMessage(
            "Android needs your approval to let Eclipse lock the screen. Only the screen lock"
                + " policy is requested.\n\n"
                + "After locking, unlock with your PIN, pattern or password. To disable this"
                + " feature before uninstalling, hold the wallpaper and select Turn off double-tap"
                + " lock.")
        .setNegativeButton("Cancel", null)
        .setPositiveButton(
            "Continue",
            (d, i) ->
                home.activity(
                    new Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN)
                        .putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, admin)
                        .putExtra(
                            DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                            home.getString(R.string.lock_explanation))))
        .show();
  }

  void hold() {
    if (!enabled()) {
      home.homeSettings();
      return;
    }
    new AlertDialog.Builder(home)
        .setTitle("Eclipse Launcher")
        .setItems(
            new String[] {"Home app settings", "Turn off double-tap lock"},
            (dialog, which) -> {
              if (which == 0) {
                home.homeSettings();
                return;
              }
              try {
                policy.removeActiveAdmin(admin);
                home.toast("Deactivating screen lock access");
              } catch (RuntimeException e) {
                home.toast("Turn off Eclipse in Device admin apps");
                home.activity(new Intent(Settings.ACTION_SECURITY_SETTINGS));
              }
            })
        .show();
  }
}
