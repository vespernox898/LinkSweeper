package app.linksweeper;

import android.accessibilityservice.AccessibilityService;
import android.view.accessibility.AccessibilityEvent;

/**
 * Optional. Its only use is that windows of an accessibility service may cover the status bar, which lets the
 * island grow around the camera hole. It asks for no events and may not read the screen (see res/xml/over_status_bar.xml).
 */
public final class OverStatusBar extends AccessibilityService {
    static OverStatusBar running;

    @Override protected void onServiceConnected() { running = this; App.get.onStatus.run(); }
    @Override public boolean onUnbind(android.content.Intent i) { running = null; App.get.onStatus.run(); return false; }
    @Override public void onDestroy() { running = null; super.onDestroy(); }
    @Override public void onAccessibilityEvent(AccessibilityEvent e) { }
    @Override public void onInterrupt() { }
}
