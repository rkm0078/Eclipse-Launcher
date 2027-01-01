package in.rkm.eclipse;

import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;

/** Recognize only completed taps delivered to the wallpaper, never child controls. */
final class WallpaperTap implements View.OnTouchListener {
  private final Runnable action;
  private final int moveSlop, pairSlop;
  private long firstUp = -1, down;
  private float x, y;
  private boolean tracking, second;

  WallpaperTap(View wallpaper, Runnable action) {
    this.action = action;
    ViewConfiguration config = ViewConfiguration.get(wallpaper.getContext());
    moveSlop = config.getScaledTouchSlop();
    pairSlop = config.getScaledDoubleTapSlop();
  }

  void reset() {
    firstUp = -1;
    tracking = second = false;
  }

  private boolean close(MotionEvent e, int radius) {
    float dx = e.getX() - x, dy = e.getY() - y;
    return dx * dx + dy * dy <= radius * radius;
  }

  @Override
  public boolean onTouch(View v, MotionEvent e) {
    long now = e.getEventTime();
    if (e.getPointerCount() != 1 || (e.getFlags() & MotionEvent.FLAG_WINDOW_IS_OBSCURED) != 0) {
      reset();
      return false;
    }
    switch (e.getActionMasked()) {
      case MotionEvent.ACTION_DOWN:
        second =
            firstUp >= 0
                && now - firstUp >= 40
                && now - firstUp <= ViewConfiguration.getDoubleTapTimeout()
                && close(e, pairSlop);
        firstUp = -1;
        tracking = true;
        down = now;
        x = e.getX();
        y = e.getY();
        break;
      case MotionEvent.ACTION_MOVE:
        if (!close(e, moveSlop)) reset();
        break;
      case MotionEvent.ACTION_UP:
        if (!tracking
            || now - down >= Math.min(300, ViewConfiguration.getLongPressTimeout())
            || !close(e, moveSlop)) reset();
        else if (second) {
          reset();
          action.run();
        } else {
          tracking = false;
          firstUp = now;
        }
        break;
      default:
        reset();
    }
    // Let the existing view handle long presses and the activity handle swipes.
    return false;
  }
}
