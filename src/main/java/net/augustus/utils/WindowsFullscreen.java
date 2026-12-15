package net.augustus.utils;

import com.sun.jna.Library;
import com.sun.jna.Memory;
import com.sun.jna.Native;
import com.sun.jna.Pointer;
import com.sun.jna.win32.StdCallLibrary;
import java.util.Locale;

/**
 * Borderless fullscreen that keeps the existing window alive, and the only place where window
 * geometry is read.
 *
 * <p>LWJGL 2 implements {@code Display.setFullscreen(true)} by destroying the whole native window
 * and creating a new one. That recreates the GL surface and the input objects, and the fresh window
 * does not always end up activated again - the picture looks right while the keyboard and the mouse
 * stay dead.
 *
 * <p>Instead of recreating anything the window style is switched to a popup and the window is
 * stretched over the monitor it currently sits on, which is what "borderless fullscreen" games do.
 * The render thread keeps the same window, the same GL context and the same input state.
 *
 * <p>All sizes come from the monitor/window itself and are expressed in the coordinate space of
 * this process, so they stay correct whether or not the process is DPI aware and no matter which
 * scaling factor Windows is configured with. Never use {@code Display.getDesktopDisplayMode()} for
 * geometry: it always reports physical pixels, which mismatches the virtualised space of a DPI
 * unaware process.
 */
public final class WindowsFullscreen {
   private static final int GWL_STYLE = -16;
   private static final long WS_POPUP = 0x80000000L;
   private static final long WS_VISIBLE = 0x10000000L;
   private static final long WS_CLIPSIBLINGS = 0x04000000L;
   private static final long WS_CLIPCHILDREN = 0x02000000L;
   private static final int SWP_FRAMECHANGED = 0x0020;
   private static final int SWP_SHOWWINDOW = 0x0040;
   private static final int SWP_NOZORDER = 0x0004;
   private static final int SWP_NOOWNERZORDER = 0x0200;
   private static final int MONITOR_DEFAULTTONEAREST = 2;
   private static final int SPI_GETWORKAREA = 0x0030;
   private static final int MONITORINFO_SIZE = 40;

   private static Pointer window;
   private static long savedStyle;
   private static int savedLeft;
   private static int savedTop;
   private static int savedWidth;
   private static int savedHeight;
   private static boolean borderless;

   private WindowsFullscreen() {
   }

   public static boolean isBorderless() {
      return borderless;
   }

   /**
    * Forgets the current window. Needed when the native window is destroyed and recreated (for
    * example when OptiFine applies antialiasing), the cached handle would point at a dead window.
    */
   public static void reset() {
      borderless = false;
      window = null;
   }

   /**
    * Switches the game window to borderless fullscreen on the monitor it currently occupies.
    * Returns false when the window could not be found or a native call failed, so the caller can
    * fall back to the LWJGL implementation.
    */
   public static boolean enter() {
      if (borderless) {
         return true;
      }

      if (!isWindows()) {
         return false;
      }

      try {
         Pointer hWnd = resolveWindow();
         if (hWnd == null) {
            return false;
         }

         int[] monitor = getMonitorRect(hWnd);
         Memory windowRect = new Memory(16L);
         if (monitor == null || !User32.INSTANCE.GetWindowRect(hWnd, windowRect)) {
            return false;
         }

         long style = getStyle(hWnd);
         if (!setStyle(hWnd, WS_POPUP | WS_VISIBLE | WS_CLIPSIBLINGS | WS_CLIPCHILDREN)) {
            return false;
         }

         int width = Math.max(1, monitor[2] - monitor[0]);
         int height = Math.max(1, monitor[3] - monitor[1]);
         boolean moved = User32.INSTANCE.SetWindowPos(
            hWnd, null, monitor[0], monitor[1], width, height,
            SWP_FRAMECHANGED | SWP_SHOWWINDOW | SWP_NOOWNERZORDER
         );
         if (!moved) {
            setStyle(hWnd, style);
            return false;
         }

         savedLeft = windowRect.getInt(0L);
         savedTop = windowRect.getInt(4L);
         savedWidth = Math.max(1, windowRect.getInt(8L) - savedLeft);
         savedHeight = Math.max(1, windowRect.getInt(12L) - savedTop);
         savedStyle = style;
         window = hWnd;
         borderless = true;
         return true;
      } catch (Throwable ignored) {
         return false;
      }
   }

   /** Restores the decorated window at its previous position and size. */
   public static boolean exit() {
      if (!borderless || !isWindows()) {
         borderless = false;
         window = null;
         return false;
      }

      try {
         setStyle(window, savedStyle);
         User32.INSTANCE.SetWindowPos(
            window, null, savedLeft, savedTop, savedWidth, savedHeight,
            SWP_FRAMECHANGED | SWP_NOZORDER
         );
         return true;
      } catch (Throwable ignored) {
         return false;
      } finally {
         borderless = false;
         window = null;
      }
   }

   /**
    * Real client area of the game window in the coordinate space of this process. This is the size
    * the framebuffer must have - it is what the canvas actually gets, no matter whether Windows
    * virtualises the process, whether the window is borderless and what the desktop mode reports.
    */
   public static int getClientWidth() {
      int[] rect = getClientRect();
      return rect == null ? 0 : rect[0];
   }

   public static int getClientHeight() {
      int[] rect = getClientRect();
      return rect == null ? 0 : rect[1];
   }

   private static int[] getClientRect() {
      if (!isWindows()) {
         return null;
      }

      try {
         Pointer hWnd = borderless && window != null ? window : resolveWindow();
         if (hWnd == null) {
            return null;
         }

         Memory rect = new Memory(16L);
         if (!User32.INSTANCE.GetClientRect(hWnd, rect)) {
            return null;
         }

         int width = rect.getInt(8L);
         int height = rect.getInt(12L);
         return width > 0 && height > 0 ? new int[]{width, height} : null;
      } catch (Throwable ignored) {
         return null;
      }
   }

   /**
    * Primary screen size in the coordinate space of this process: real pixels when the JVM is DPI
    * aware, the virtualised 96 DPI pixels when it is not.
    */
   public static int getScreenWidth() {
      return isWindows() ? getSystemMetric(0) : 0;
   }

   public static int getScreenHeight() {
      return isWindows() ? getSystemMetric(1) : 0;
   }

   private static int getSystemMetric(int index) {
      try {
         return User32.INSTANCE.GetSystemMetrics(index);
      } catch (Throwable ignored) {
         return 0;
      }
   }

   /**
    * Usable desktop area (taskbar excluded) as {width, height} in the coordinate space of this
    * process, or null on other platforms.
    */
   public static int[] getWorkArea() {
      if (!isWindows()) {
         return null;
      }

      try {
         Memory rect = new Memory(16L);
         if (!User32.INSTANCE.SystemParametersInfoA(SPI_GETWORKAREA, 0, rect, 0)) {
            return null;
         }

         int width = rect.getInt(8L) - rect.getInt(0L);
         int height = rect.getInt(12L) - rect.getInt(4L);
         return width > 0 && height > 0 ? new int[]{width, height} : null;
      } catch (Throwable ignored) {
         return null;
      }
   }

   /** Brings the game window back to the foreground, used when a resize loses the activation. */
   public static void focus() {
      if (!isWindows()) {
         return;
      }

      try {
         Pointer hWnd = borderless && window != null ? window : resolveWindow();
         if (hWnd == null) {
            return;
         }

         User32.INSTANCE.SetForegroundWindow(hWnd);
         User32.INSTANCE.SetActiveWindow(hWnd);
         User32.INSTANCE.SetFocus(hWnd);
      } catch (Throwable ignored) {
      }
   }

   /** Monitor rectangle of the display the window is on, as {left, top, right, bottom}. */
   private static int[] getMonitorRect(Pointer hWnd) {
      try {
         Pointer monitor = User32.INSTANCE.MonitorFromWindow(hWnd, MONITOR_DEFAULTTONEAREST);
         if (monitor == null) {
            return null;
         }

         Memory info = new Memory(MONITORINFO_SIZE);
         info.clear();
         info.setInt(0L, MONITORINFO_SIZE);
         if (!User32.INSTANCE.GetMonitorInfoA(monitor, info)) {
            return null;
         }

         int left = info.getInt(4L);
         int top = info.getInt(8L);
         int right = info.getInt(12L);
         int bottom = info.getInt(16L);
         if (right - left <= 0 || bottom - top <= 0) {
            return null;
         }

         return new int[]{left, top, right, bottom};
      } catch (Throwable ignored) {
         return null;
      }
   }

   private static Pointer resolveWindow() {
      if (window != null && User32.INSTANCE.IsWindow(window)) {
         return window;
      }

      Pointer hWnd = User32.INSTANCE.GetActiveWindow();
      if (!isOwnWindow(hWnd)) {
         hWnd = User32.INSTANCE.GetForegroundWindow();
      }

      if (!isOwnWindow(hWnd)) {
         hWnd = scanOwnWindow();
      }

      if (!isOwnWindow(hWnd)) {
         return null;
      }

      // Cached so that the (comparatively expensive) window scan only happens once, the client
      // rectangle is read every frame.
      window = hWnd;
      return hWnd;
   }

   /**
    * Largest visible top level window of this process. Needed when the game window is not the
    * active one, for example when the game is started and the launcher keeps the focus.
    */
   private static Pointer scanOwnWindow() {
      final Memory result = new Memory(16L);
      result.setLong(0L, 0L);
      result.setInt(8L, 0);

      try {
         final int processId = Kernel32.INSTANCE.GetCurrentProcessId();
         User32.INSTANCE.EnumWindows(new WndEnumProc() {
            public boolean callback(Pointer hWnd, Pointer lParam) {
               try {
                  if (!User32.INSTANCE.IsWindowVisible(hWnd)) {
                     return true;
                  }

                  int[] owner = new int[1];
                  User32.INSTANCE.GetWindowThreadProcessId(hWnd, owner);
                  if (owner[0] != processId) {
                     return true;
                  }

                  Memory rect = new Memory(16L);
                  if (!User32.INSTANCE.GetClientRect(hWnd, rect)) {
                     return true;
                  }

                  int width = rect.getInt(8L);
                  int height = rect.getInt(12L);
                  if (width < 64 || height < 64) {
                     return true;
                  }

                  if (width * height > result.getInt(8L)) {
                     result.setLong(0L, Pointer.nativeValue(hWnd));
                     result.setInt(8L, width * height);
                  }
               } catch (Throwable ignored) {
               }

               return true;
            }
         }, Pointer.NULL);
      } catch (Throwable ignored) {
         return null;
      }

      long handle = result.getLong(0L);
      return handle == 0L ? null : new Pointer(handle);
   }

   private static boolean isOwnWindow(Pointer hWnd) {
      if (hWnd == null) {
         return false;
      }

      try {
         if (!User32.INSTANCE.IsWindow(hWnd)) {
            return false;
         }

         int[] owner = new int[1];
         User32.INSTANCE.GetWindowThreadProcessId(hWnd, owner);
         return owner[0] == Kernel32.INSTANCE.GetCurrentProcessId();
      } catch (Throwable ignored) {
         return true;
      }
   }

   private static long getStyle(Pointer hWnd) {
      try {
         return is64Bit()
            ? User32.INSTANCE.GetWindowLongPtrA(hWnd, GWL_STYLE)
            : (long)User32.INSTANCE.GetWindowLongA(hWnd, GWL_STYLE);
      } catch (Throwable ignored) {
         return 0L;
      }
   }

   private static boolean setStyle(Pointer hWnd, long style) {
      try {
         int result = is64Bit()
            ? (User32.INSTANCE.SetWindowLongPtrA(hWnd, GWL_STYLE, style) == 0L ? 0 : 1)
            : User32.INSTANCE.SetWindowLongA(hWnd, GWL_STYLE, (int)style);
         return result != 0;
      } catch (Throwable ignored) {
         return false;
      }
   }

   private static boolean is64Bit() {
      return Native.POINTER_SIZE == 8;
   }

   private static boolean isWindows() {
      return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win");
   }

   public interface WndEnumProc extends StdCallLibrary.StdCallCallback {
      boolean callback(Pointer hWnd, Pointer lParam);
   }

   private interface User32 extends StdCallLibrary {
      User32 INSTANCE = Native.load("user32", User32.class);

      Pointer GetActiveWindow();

      Pointer GetForegroundWindow();

      boolean IsWindow(Pointer hWnd);

      boolean IsWindowVisible(Pointer hWnd);

      boolean EnumWindows(WndEnumProc callback, Pointer lParam);

      boolean SetForegroundWindow(Pointer hWnd);

      Pointer SetActiveWindow(Pointer hWnd);

      Pointer SetFocus(Pointer hWnd);

      long GetWindowLongPtrA(Pointer hWnd, int index);

      long SetWindowLongPtrA(Pointer hWnd, int index, long value);

      int GetWindowLongA(Pointer hWnd, int index);

      int SetWindowLongA(Pointer hWnd, int index, int value);

      boolean SetWindowPos(Pointer hWnd, Pointer insertAfter, int x, int y, int width, int height, int flags);

      boolean GetWindowRect(Pointer hWnd, Pointer rect);

      boolean GetClientRect(Pointer hWnd, Pointer rect);

      int GetSystemMetrics(int index);

      int GetWindowThreadProcessId(Pointer hWnd, int[] processId);

      Pointer MonitorFromWindow(Pointer hWnd, int flags);

      boolean GetMonitorInfoA(Pointer monitor, Pointer info);

      boolean SystemParametersInfoA(int action, int param, Pointer value, int winIni);
   }

   private interface Kernel32 extends Library {
      Kernel32 INSTANCE = Native.load("kernel32", Kernel32.class);

      int GetCurrentProcessId();
   }
}