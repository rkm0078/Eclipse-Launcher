# Eclipse Launcher

A two-screen Android home app written in Java. The red eclipse is a built-in image that stays inside the launcher. The system wallpaper and lock screen design stay unchanged.

[Download APK](https://github.com/rkm0078/Eclipse-Launcher/releases/download/v1.3/Eclipse-Launcher-1.3.apk) · [Release notes and checksums](https://github.com/rkm0078/Eclipse-Launcher/releases/tag/v1.3) · Android 8.0+

<img src="docs/home.png" width="260" alt="Eclipse home screen"> <img src="docs/apps-0.png" width="260" alt="App drawer with outline icons">

*Simulated Android 15 views with sample apps. Android supplies the system bars.*

## Version 1.3 · Returning Home

Closing the drawer takes 110 ms at normal animation speed, down from 230 ms. Pressing Home skips the drawer animation. On a warm start, Eclipse reuses the shortcuts already on screen and waits half a second before rescanning installed apps and checking the battery. Cold starts still load immediately.

Android and the device manufacturer control the shrinking window when you swipe out of another app. Eclipse cannot set that animation’s duration. This update leaves system settings unchanged.

## Double-tap to lock

1. Install Eclipse or update your existing copy. Double-tap empty wallpaper on the home screen.
2. Read the disclosure and tap **Continue** to review the Android Device Administrator prompt. This optional feature requests the force-lock policy only. Cancel to keep using Eclipse without granting access.
3. Once enabled, double-tap empty wallpaper again to lock. On a secured phone the next unlock needs your PIN, pattern or password. Set a secure screen lock in Android first if you do not already have one.

To disable locking or before uninstalling, long-press empty space and choose **Turn off double-tap lock**. Alternatively search Android Settings for **Device admin apps** and deactivate Eclipse. Double-tapping after deactivation will ask you to opt in again. If your phone or administrator disallows activation, the rest of Eclipse works without it.

## Try it

Open **Eclipse Launcher** after installation. Long-press empty space on the home screen to open Android’s Home app settings. With locking enabled, select **Home app settings** from the menu. Select **Eclipse Launcher** to make it the default. To switch back, use the same shortcut and select your previous launcher. Keep your original launcher installed.

- Swipe up or tap the small chevron to see the alphabetical app drawer. Swipe down at the top, use Back, or press Home to return.
- Tap an icon to launch it. If the matching app isn't installed, tap the shortcut to assign one.
- Hold a home shortcut to replace it or restore the default. Hold an app in the drawer to choose its position or view Android app info. The slots count from left to right.
- Tap the clock for alarms or the date for the calendar, if supported by installed apps.

## Design and scope

The two rows have four shortcuts each, with text labels in the drawer only. The drawer has no title, search, or overflow menu. There are 37 bundled outline icon designs for recognized apps. Unrecognized apps keep their installed icons. The date line uses battery level instead of a weather service. The clock is 24-hour.

Eclipse lists launchable activities available to the current Android user. It does not combine work profiles or manage the system Recents screen. Device firmware controls navigation gestures and animations. The only optional administrator policy is force-lock. No accessibility service or runtime permissions are used. It has no analytics or network connection. Shortcut choices are saved in private app preferences.

## Build

Open this folder in Android Studio with JDK 17 or 21 and Android SDK 36 installed. Gradle downloads its dependencies on the first build.

    bash gradlew testDebugUnitTest assembleDebug

On Windows use gradlew.bat instead. Find the debug APK under app/build/outputs/apk/debug. For a personal release, use Android Studio's Generate Signed Bundle / APK with your own key. The signing key for the supplied build is private and excluded. A differently signed build cannot update the supplied build in place. Switch back to the original Home app before uninstalling Eclipse. Uninstalling resets your shortcuts.

## Source map

- WallpaperTap.java filters completed taps on the wallpaper, including movement limits and timeouts.
- ScreenLock.java handles opt-in, locking and revocation. LockAdmin.java is the Android administrator receiver. The policy declaration is in res/xml/lock_policy.xml.
- Home.java manages the two views, touch events, app launches and shortcut choices.
- Catalog.java discovers apps, sorts them, selects defaults and maps package names to artwork.
- app/src/main/res contains the standalone wallpaper and vector drawables.
- FlowTest.java exercises the UI and behavior in Robolectric with simulated Android 15. Test fixtures are not shipped in the APK.

## More simulated screen renders

These are app views from the Android 15 tests with sample apps and battery level. The operating system supplies its own status and navigation bars.

<img src="docs/drawer.png" width="260" alt="Drawer">

## Version 1.1

This release adds 13 vector icons for ChatGPT, Compass, Discord, Facebook, Free Fire MAX, Games, Google, Instagram, LinkedIn, Pawxy, PhonePe, Snapchat and VegaMovies. The grid clips scrolling content to keep it clear of the system bars. The icons apply to Eclipse only.

Icons are selected by package ID. For variants of Compass, Games and VegaMovies only, an exact app name can also select the artwork. This affects presentation only. App launches still use the original Android component. PhonePe uses a package match only.

To extend the theme, create a vector in app/src/main/res/drawable using the 24-unit viewport, add its package names to Catalog.java, and update the tests. Long-press a drawer item to check its package ID.

### Example 30-app grid

<img src="docs/apps-8.png" width="260" alt="End of drawer">
