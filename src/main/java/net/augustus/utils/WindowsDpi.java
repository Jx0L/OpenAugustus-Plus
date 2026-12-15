package net.augustus.utils;

import com.sun.jna.Library;
import com.sun.jna.Native;
import java.util.Locale;

/**
 * Windows draws every process that is not DPI aware into a virtual 96 DPI coordinate space. On a
 * scaled display (for example 2560x1600 at 150%) a Java 8 process therefore sees a 1707x1067
 * desktop, while the graphics driver still reports the real 2560x1600 mode. Fullscreen then builds a
 * 2560x1600 framebuffer for a 1707x1067 canvas: the picture is cropped/zoomed and the mouse
 * coordinates no longer match the framebuffer, which makes the game impossible to control.
 *
 * <p>Opting into DPI awareness before the AWT/LWJGL window exists makes every size report real
 * pixels, so the canvas, the framebuffer and the display mode always agree - at 100%, 125%, 150%,
 * 175%, 200% or any other custom scale factor.
 *
 * <p>Nothing here is required for correctness: when the call fails (no JNA, sandbox, non Windows)
 * the game keeps working, only the window keeps its virtualised size and Windows upscales it.
 */
public final class WindowsDpi {
   private static boolean initialized;
   private static boolean aware;
   private static double scale = 1.0D;

   private WindowsDpi() {
   }

   /**
    * Must be called before the first window (AWT frame or LWJGL Display) is created. Safe to call
    * multiple times, does nothing on other operating systems and never throws.
    */
   public static synchronized void enable() {
      if (initialized) {
         return;
      }

      initialized = true;
      scale = readScale();
      String osName = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
      if (!osName.contains("win")) {
         return;
      }

      try {
         // System DPI awareness: the process stops being scaled by the DWM and every size query
         // (GetSystemMetrics, GetClientRect, GetMonitorInfo, AWT) returns real pixels. This is the
         // level the AWT/LWJGL 2 window stack handles correctly; per monitor v2 would need
         // WM_DPICHANGED handling that LWJGL 2 does not implement.
         aware = User32.INSTANCE.SetProcessDPIAware();
      } catch (Throwable ignored) {
         // JNA missing, native dispatch blocked or the process is already DPI aware - the game
         // still runs, only the DPI virtualisation on scaled displays stays in place.
      }

      scale = readScale();
   }

   /** True when the process is DPI aware, i.e. window sizes are real pixels. */
   public static boolean isEnabled() {
      return aware;
   }

   /**
    * Scale factor of the primary display, for example 1.5 at 150%. Only meaningful once the process
    * is DPI aware, otherwise AWT keeps reporting 96 DPI and this returns 1.
    */
   public static double getScale() {
      if (scale <= 1.0D) {
         scale = readScale();
      }

      return scale;
   }

   private static double readScale() {
      try {
         double value = java.awt.Toolkit.getDefaultToolkit().getScreenResolution() / 96.0D;
         if (value < 1.0D) {
            value = 1.0D;
         }

         if (value > 3.0D) {
            value = 3.0D;
         }

         return value;
      } catch (Throwable ignored) {
         return 1.0D;
      }
   }

   private interface User32 extends Library {
      User32 INSTANCE = Native.load("user32", User32.class);

      boolean SetProcessDPIAware();
   }
}