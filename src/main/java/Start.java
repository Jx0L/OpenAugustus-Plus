import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import net.augustus.utils.OSUtil;
import net.augustus.utils.WindowsDpi;
import net.minecraft.client.main.Main;

public class Start {
   private static final String NATIVES_DIR_NAME = "openaugustus-natives-4.23.3";

   public static Object[] concat(Object[] array, Object[] array2) {
      Object[] array3 = Arrays.copyOf(array, array.length + array2.length);
      System.arraycopy(array2, 0, array3, array.length, array2.length);
      return array3;
   }

   public static void main(String[] args) {
      // Must happen before any AWT or LWJGL window exists: on a scaled Windows display the process
      // is otherwise rendered into a virtual 96 DPI space, and fullscreen ends up cropped/zoomed
      // with mismatched mouse coordinates.
      WindowsDpi.enable();
      setupNativeLibraryPaths();
      String[] safeArgs = args != null ? args : new String[0];
      List<String> finalArgs = new ArrayList<>();

      if (!hasOption(safeArgs, "--version")) {
         finalArgs.add("--version");
         finalArgs.add("beta");
      }
      if (!hasOption(safeArgs, "--username")) {
         finalArgs.add("--username");
         finalArgs.add("Dalbaeb");
      }
      if (!hasOption(safeArgs, "--accessToken")) {
         finalArgs.add("--accessToken");
         finalArgs.add("0");
      }
      if (!hasOption(safeArgs, "--assetsDir")) {
         finalArgs.add("--assetsDir");
         finalArgs.add(resolveAssetsDir());
      }
      if (!hasOption(safeArgs, "--gameDir")) {
         finalArgs.add("--gameDir");
         finalArgs.add(resolveGameDir());
      }
      if (!hasOption(safeArgs, "--assetIndex")) {
         finalArgs.add("--assetIndex");
         finalArgs.add("1.8");
      }
      if (!hasOption(safeArgs, "--userProperties")) {
         finalArgs.add("--userProperties");
         finalArgs.add("{}");
      }

      finalArgs.addAll(Arrays.asList(safeArgs));
      Main.main(finalArgs.toArray(new String[0]));
   }

   private static boolean hasOption(String[] args, String option) {
      for (String arg : args) {
         if (option.equals(arg) || arg.startsWith(option + "=")) {
            return true;
         }
      }
      return false;
   }

   private static File resolveMinecraftDir() {
      String osName = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
      if (osName.contains("win")) {
         String appData = System.getenv("APPDATA");
         if (appData != null && !appData.isEmpty()) {
            File appDataMc = new File(appData, ".minecraft");
            if (appDataMc.isDirectory()) {
               return appDataMc;
            }
         }
      }
      return new File(OSUtil.detectOS().getMinecraftDirectory());
   }

   private static String resolveGameDir() {
      File mcDir = resolveMinecraftDir();
      if (mcDir.isDirectory()) {
         return mcDir.getAbsolutePath();
      }
      return ".";
   }

   private static String resolveAssetsDir() {
      File localAssets = new File("assets");
      if (new File(localAssets, "indexes/1.8.json").isFile()) {
         return localAssets.getAbsolutePath();
      }

      File mcAssets = new File(resolveMinecraftDir(), "assets");
      if ((new File(mcAssets, "indexes/1.8.json")).isFile()) {
         return mcAssets.getAbsolutePath();
      }

      return "assets";
   }

   static void setupNativeLibraryPaths() {
      String existingLwjgl = System.getProperty("org.lwjgl.librarypath");
      String existingJInput = System.getProperty("net.java.games.input.librarypath");
      if (existingLwjgl != null && !existingLwjgl.isEmpty() && existingJInput != null && !existingJInput.isEmpty()) {
         return;
      }

      String arch = System.getProperty("os.arch", "amd64").toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9._-]", "_");
      File nativesDir = new File(System.getProperty("java.io.tmpdir"), NATIVES_DIR_NAME + "-" + arch);
      if (!nativesDir.exists() && !nativesDir.mkdirs()) {
         return;
      }

      for (String resourceName : getNativeResourceNames()) {
         extractNativeIfPresent(resourceName, nativesDir);
      }

      String nativesPath = nativesDir.getAbsolutePath();
      if (existingLwjgl == null || existingLwjgl.isEmpty()) {
         System.setProperty("org.lwjgl.librarypath", nativesPath);
      }
      if (existingJInput == null || existingJInput.isEmpty()) {
         System.setProperty("net.java.games.input.librarypath", nativesPath);
      }
   }

   private static String[] getNativeResourceNames() {
      String osName = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
      if (osName.contains("win")) {
         return new String[]{
            "lwjgl64.dll",
            "lwjgl.dll",
            "lwjgl32.dll",
            "OpenAL64.dll",
            "OpenAL32.dll",
            "jinput-dx8_64.dll",
            "jinput-dx8.dll",
            "jinput-raw_64.dll",
            "jinput-raw.dll",
            "lwjgl_nanovg.dll",
            "lwjgl_nanovg32.dll"
         };
      }
      if (osName.contains("mac")) {
         return new String[]{
            "liblwjgl.dylib",
            "openal.dylib",
            "libjinput-osx.dylib",
            "liblwjgl_nanovg.dylib"
         };
      }
      return new String[]{
         "liblwjgl.so",
         "liblwjgl64.so",
         "libopenal.so",
         "libopenal64.so",
         "libjinput-linux.so",
         "libjinput-linux64.so",
         "liblwjgl_nanovg.so"
      };
   }

   private static void extractNativeIfPresent(String resourceName, File targetDir) {
      File outFile = new File(targetDir, resourceName);
      if (outFile.isFile() && outFile.length() > 0L) {
         return;
      }
      try (InputStream in = Start.class.getResourceAsStream("/" + resourceName)) {
         if (in == null) {
            return;
         }
         byte[] buffer = new byte[8192];
         try (FileOutputStream out = new FileOutputStream(outFile)) {
            int read;
            while ((read = in.read(buffer)) != -1) {
               out.write(buffer, 0, read);
            }
         }
      } catch (IOException ignored) {
      }
   }
}
