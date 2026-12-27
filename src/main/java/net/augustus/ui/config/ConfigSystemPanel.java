package net.augustus.ui.config;

import net.augustus.Augustus;
import net.augustus.ClientManagers;
import net.augustus.clickgui.ClickGuiWindow;
import net.augustus.clickgui.CreateConfigScreen;
import net.augustus.clickgui.NewPanelChrome;
import net.augustus.config.ConfigManager;
import net.augustus.config.ModuleConfigStorage;
import net.augustus.font.CustomFontUtil;
import net.augustus.font.FontManager;
import net.augustus.render.RenderUtil;
import net.augustus.settings.options.NotificationCategoryOption;
import net.augustus.ui.notifications.NotificationLevel;
import net.augustus.ui.notifications.NotificationManager;
import net.augustus.ui.widgets.SmoothScrollBar;
import net.augustus.utils.ChatUtil;
import net.augustus.utils.audio.ClientSounds;
import net.augustus.utils.file.ClientFileUtil;
import net.augustus.utils.file.ClientPaths;
import net.augustus.utils.file.DirectoryWatchService;
import net.augustus.utils.file.DirectoryWatcher;
import net.augustus.utils.shader.RoundRectShader;
import java.awt.Desktop;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.network.PacketThreadUtil;
import org.lwjgl.opengl.GL11;

public class ConfigSystemPanel extends ClickGuiWindow {
   private static final float LOAD_BUTTON_SMALL_WIDTH;
   private static final float CREATE_BUTTON_SMALL_WIDTH;
   private static final float MY_CONFIGS_HEADER_WIDTH;
   private final CustomFontUtil itemFont;
   private int userConfigsScrollOffset;
   private final SmoothScrollBar userConfigsScrollBar;
   public final CopyOnWriteArrayList<AbstractConfigListItem> userConfigs;
   public final CopyOnWriteArrayList<AbstractConfigListItem> onlineConfigs;
   private final SmoothScrollBar onlineConfigsScrollBar;
   private int onlineConfigsScrollOffset;
   private CompletableFuture<Boolean> downloadFuture;
   private static final float ONLINE_CONFIGS_HEADER_WIDTH;
   private static final float FOLDER_BUTTON_SMALL_WIDTH;
   private static final float CREATE_BUTTON_WIDTH;
   private static final float REFRESH_BUTTON_WIDTH;
   private static final float FOLDER_BUTTON_WIDTH;
   private final CustomFontUtil headerFont;
   private static final float LOAD_BUTTON_WIDTH;
   private static final float DELETE_BUTTON_WIDTH;
   public CompletableFuture refreshFuture;
   private static final float REFRESH_BUTTON_SMALL_WIDTH;
   private static final String CONFIGS_DIRECTORY = ClientPaths.CLIENT_DIR + File.separator + "configs";
   private static final String ONLINE_CONFIGS_FOLDER = "onlineConfigs";
   private static final float SAVE_BUTTON_SMALL_WIDTH;
   private static final float DELETE_BUTTON_SMALL_WIDTH;
   // Tracked by name: list entries are recreated whenever a config file changes (file watcher, refresh, save),
   // so holding on to the item object made the highlight silently disappear after such a rebuild.
   private volatile String selectedConfigName;
   private volatile String selectedOnlineConfigName;
   private static final float SAVE_BUTTON_WIDTH;
   private static final Comparator<File> LOCAL_ENTRY_ORDER = Comparator.<File>comparingInt(file -> file.isDirectory() ? 0 : 1)
      .thenComparing(file -> file.getName().toLowerCase());
   private static final int ROW_HEIGHT = 25;
   private static final int NEW_LIST_TOP = 104;
   private static final int NEW_ROW_HEIGHT = 30;
   private static final int TREE_INDENT = 22;
   private static final int MAX_FOLDER_DEPTH = 16;
   private static final float FOLDER_ANIMATION_MS = 180.0F;
   private final Set<String> expandedFolders = ConcurrentHashMap.newKeySet();
   private final Map<String, Float> folderAnimation = new ConcurrentHashMap<>();
   private long lastAnimationTime = System.currentTimeMillis();
   private volatile List<VisibleRow> visibleLocalRows = new ArrayList<>();
   private static final int DRAG_THRESHOLD = 8;
   private String dragCandidateKey;
   private int dragStartX;
   private int dragStartY;
   private boolean draggingEntry;
   // Reading a config header parses the whole file, and the tree is rescanned after every move, create and delete,
   // so a header is kept until its file changes on disk.
   private final Map<String, CachedHeader> headerCache = new ConcurrentHashMap<>();

   private static final class CachedHeader {
      private final long lastModified;
      private final long length;
      private final String[] info;

      private CachedHeader(long lastModified, long length, String[] info) {
         this.lastModified = lastModified;
         this.length = length;
         this.info = info;
      }
   }

   private static final class VisibleRow {
      private final AbstractConfigListItem item;
      private final float top;
      private final float bottom;

      private VisibleRow(AbstractConfigListItem item, float top, float bottom) {
         this.item = item;
         this.top = top;
         this.bottom = bottom;
      }
   }

   private static final class FolderBlock {
      private final int depth;
      private final float end;
      private final float clipBottom;

      private FolderBlock(int depth, float end, float clipBottom) {
         this.depth = depth;
         this.end = end;
         this.clipBottom = clipBottom;
      }
   }

   private AbstractConfigListItem getSelectedConfig() {
      return this.findLocalEntry(this.selectedConfigName);
   }

   private AbstractConfigListItem findLocalEntry(String name) {
      if (name == null) {
         return null;
      }

      for (AbstractConfigListItem item : this.userConfigs) {
         if (item.getSelectionKey().equals(name)) {
            return item;
         }
      }

      return null;
   }

   private AbstractConfigListItem getSelectedOnlineConfig() {
      String name = this.selectedOnlineConfigName;
      if (name == null) {
         return null;
      }

      for (AbstractConfigListItem item : this.onlineConfigs) {
         if (item.getConfigName().equals(name)) {
            return item;
         }
      }

      return null;
   }

   private static File getFolderDirectory(String folder) {
      return folder.isEmpty() ? new File(CONFIGS_DIRECTORY) : new File(CONFIGS_DIRECTORY, folder);
   }

   private static String getFolderSubDirectory(String folder) {
      return folder.isEmpty() ? "configs" : "configs" + File.separator + folder;
   }

   public String getTargetFolder() {
      AbstractConfigListItem selected = this.getSelectedConfig();
      if (selected == null) {
         return "";
      }

      return selected instanceof FolderListItem ? ((FolderListItem)selected).getFolderPath() : selected.getParentFolder();
   }

   public File getTargetDirectory() {
      return getFolderDirectory(this.getTargetFolder());
   }

   public String getTargetSubDirectory() {
      return getFolderSubDirectory(this.getTargetFolder());
   }

   public void refreshLocalConfigs() {
      this.scanLocalConfigDirectory();
   }

   public void expandFolder(String folder) {
      while (!folder.isEmpty()) {
         this.expandedFolders.add(folder);
         int index = folder.lastIndexOf(File.separatorChar);
         folder = index < 0 ? "" : folder.substring(0, index);
      }
   }

   private void toggleFolder(String folder) {
      if (!this.expandedFolders.remove(folder)) {
         this.expandedFolders.add(folder);
      }

      ClientSounds.playSound(ClientSounds.AUGUSTUS_TEXTURE);
   }

   private String getDropTargetFolder(int mouseX, int mouseY, int columnWidth) {
      boolean newStyle = NewPanelChrome.isNewMode();
      int top = newStyle ? NEW_LIST_TOP : 90;
      int bottom = this.getHeight() - (newStyle ? 16 : this.cornerRadius);
      if (mouseX < columnWidth + 6 || mouseX > columnWidth * 2 - 6 || mouseY < top || mouseY > bottom) {
         return null;
      }

      for (VisibleRow row : this.visibleLocalRows) {
         if ((float)mouseY >= row.top && (float)mouseY < row.bottom) {
            return row.item instanceof FolderListItem ? ((FolderListItem)row.item).getFolderPath() : row.item.getParentFolder();
         }
      }

      return "";
   }

   private static boolean canMoveInto(AbstractConfigListItem item, String targetFolder) {
      if (targetFolder == null || targetFolder.equals(item.getParentFolder())) {
         return false;
      }

      if (item instanceof FolderListItem) {
         String path = ((FolderListItem)item).getFolderPath();
         return !targetFolder.equals(path) && !targetFolder.startsWith(path + File.separator);
      }

      return true;
   }

   private void moveLocalEntry(AbstractConfigListItem item, String targetFolder) {
      boolean isFolder = item.isFolder();
      String name = item.getConfigName();
      String fileName = isFolder ? name : name + ".json";
      File source = new File(getFolderDirectory(item.getParentFolder()), fileName);
      File destination = new File(getFolderDirectory(targetFolder), fileName);
      String targetName = targetFolder.isEmpty() ? "MyConfigs" : targetFolder.replace(File.separatorChar, '/');
      if (destination.exists()) {
         notifyConfigStatus("§c" + name + " §7already exists in §c" + targetName, NotificationLevel.ERROR);
         return;
      }

      try {
         Files.move(source.toPath(), destination.toPath());
      } catch (IOException e) {
         notifyConfigStatus("Failed to move: §c" + name, NotificationLevel.ERROR);
         return;
      }

      this.moveCachedHeaders(source, destination);

      if (isFolder) {
         String newPath = targetFolder.isEmpty() ? name : targetFolder + File.separator + name;
         this.renameFolderState(((FolderListItem)item).getFolderPath(), newPath);
      }

      this.expandFolder(targetFolder);
      this.selectedConfigName = (isFolder ? "/" : "") + (targetFolder.isEmpty() ? "" : targetFolder + File.separator) + name;
      ClientSounds.playSound(ClientSounds.AUGUSTUS_TEXTURE2);
      notifyConfigStatus((isFolder ? "Folder" : "Config") + " moved: §c" + name + " §7-> §c" + targetName, NotificationLevel.INFO);
      this.scanLocalConfigDirectory();
   }

   private void renameFolderState(String oldPath, String newPath) {
      String prefix = oldPath + File.separator;
      for (String folder : new ArrayList<>(this.expandedFolders)) {
         if (folder.equals(oldPath) || folder.startsWith(prefix)) {
            this.expandedFolders.remove(folder);
            this.expandedFolders.add(newPath + folder.substring(oldPath.length()));
         }
      }

      for (String folder : new ArrayList<>(this.folderAnimation.keySet())) {
         if (folder.equals(oldPath) || folder.startsWith(prefix)) {
            Float progress = this.folderAnimation.remove(folder);
            if (progress != null) {
               this.folderAnimation.put(newPath + folder.substring(oldPath.length()), progress);
            }
         }
      }
   }

   private void renderDragOverlay(int columnWidth, int mouseX, int mouseY, int highlightColor, int textColor) {
      AbstractConfigListItem item = this.draggingEntry ? this.findLocalEntry(this.dragCandidateKey) : null;
      if (item == null) {
         return;
      }

      String target = this.getDropTargetFolder(mouseX, mouseY, columnWidth);
      if (canMoveInto(item, target)) {
         int color = highlightColor & 16777215 | 1342177280;
         if (target.isEmpty()) {
            RenderUtil.drawRect3(columnWidth + 3, 90, columnWidth * 2 - 3, this.getHeight() - this.cornerRadius, color & 16777215 | 536870912);
         } else {
            for (VisibleRow row : this.visibleLocalRows) {
               if (row.item instanceof FolderListItem && ((FolderListItem)row.item).getFolderPath().equals(target)) {
                  RenderUtil.drawRect3(columnWidth + 3, (int)row.top, columnWidth * 2 - 3, (int)row.bottom, color);
               }
            }
         }
      }

      this.itemFont.drawString(item.getDisplayName(), (double)(mouseX + 12), (double)(mouseY + 4), textColor);
   }

   private float getFolderOpenFactor(String folder) {
      float progress = this.folderAnimation.getOrDefault(folder, 0.0F);
      return progress * progress * (3.0F - 2.0F * progress);
   }

   private void updateFolderAnimations(List<AbstractConfigListItem> items) {
      long now = System.currentTimeMillis();
      float step = (float)Math.min(100L, now - this.lastAnimationTime) / FOLDER_ANIMATION_MS;
      this.lastAnimationTime = now;

      for (AbstractConfigListItem item : items) {
         if (item instanceof FolderListItem) {
            String path = ((FolderListItem)item).getFolderPath();
            float target = this.expandedFolders.contains(path) ? 1.0F : 0.0F;
            float progress = this.folderAnimation.getOrDefault(path, 0.0F);
            progress = target > progress ? Math.min(target, progress + step) : Math.max(target, progress - step);
            this.folderAnimation.put(path, progress);
         }
      }
   }

   private int renderLocalConfigTree(int columnWidth, int mouseX, int mouseY) {
      int columnLeft = this.getX() + columnWidth + 3;
      int columnRight = this.getX() + columnWidth * 2 - 3;
      float columnTop = 90.0F;
      float columnBottom = (float)(this.getHeight() - this.cornerRadius);
      List<AbstractConfigListItem> items = new ArrayList<>(this.userConfigs);
      this.updateFolderAnimations(items);

      Map<String, Float> contentHeights = new HashMap<>();
      for (int i = items.size() - 1; i >= 0; i--) {
         AbstractConfigListItem item = items.get(i);
         float height = (float)ROW_HEIGHT;
         if (item instanceof FolderListItem) {
            String path = ((FolderListItem)item).getFolderPath();
            height += this.getFolderOpenFactor(path) * contentHeights.getOrDefault(path, 0.0F);
         }

         contentHeights.merge(item.getParentFolder(), height, Float::sum);
      }

      List<VisibleRow> rows = new ArrayList<>();
      Deque<FolderBlock> blocks = new ArrayDeque<>();
      float startY = columnTop + (float)this.userConfigsScrollOffset;
      float y = startY;
      int fontHeight = (int)this.itemFont.getFontHeight();

      for (AbstractConfigListItem item : items) {
         while (!blocks.isEmpty() && blocks.peek().depth >= item.getDepth()) {
            y = blocks.pop().end;
         }

         float clipBottom = blocks.isEmpty() ? columnBottom : blocks.peek().clipBottom;
         float visibleTop = Math.max(y, columnTop);
         float visibleBottom = Math.min(y + (float)ROW_HEIGHT, clipBottom);
         if (visibleBottom > visibleTop) {
            RenderUtil.scissorRectScaled(
               (float)columnLeft, (float)this.getY() + visibleTop, (float)columnRight, (float)this.getY() + visibleBottom, 1.0
            );
            int x = columnWidth + 15 + item.getDepth() * TREE_INDENT;
            boolean selected = item.getSelectionKey().equals(this.selectedConfigName);
            item.renderItem(x, (int)y, columnWidth - 3, fontHeight, mouseX, mouseY, this.itemFont, selected);
            rows.add(new VisibleRow(item, visibleTop, visibleBottom));
         }

         y += (float)ROW_HEIGHT;
         if (item instanceof FolderListItem) {
            String path = ((FolderListItem)item).getFolderPath();
            float end = y + this.getFolderOpenFactor(path) * contentHeights.getOrDefault(path, 0.0F);
            blocks.push(new FolderBlock(item.getDepth(), end, Math.min(clipBottom, end)));
         }
      }

      while (!blocks.isEmpty()) {
         y = blocks.pop().end;
      }

      this.visibleLocalRows = rows;
      RenderUtil.scissorRectScaled((float)columnLeft, (float)this.getY() + columnTop, (float)columnRight, (float)this.getY() + columnBottom, 1.0);
      return (int)(y - startY);
   }

   private static boolean isValidFolderName(String name) {
      if (name.isEmpty() || name.equals(".") || name.equals("..") || name.endsWith(".")) {
         return false;
      }

      for (int i = 0; i < name.length(); i++) {
         char ch = name.charAt(i);
         if (ch < ' ' || "\\/:*?\"<>|".indexOf(ch) >= 0) {
            return false;
         }
      }

      return true;
   }

   public void createFolder(String name) {
      String folderName = name.trim();
      if (!isValidFolderName(folderName)) {
         notifyConfigStatus("Invalid folder name: §c" + folderName, NotificationLevel.ERROR);
         return;
      }

      String parentFolder = this.getTargetFolder();
      File folder = new File(getFolderDirectory(parentFolder), folderName);
      if (folder.exists()) {
         notifyConfigStatus("Folder already exists: §c" + folderName, NotificationLevel.ERROR);
      } else if (folder.mkdirs()) {
         ClientSounds.playSound(ClientSounds.AUGUSTUS_TEXTURE2);
         notifyConfigStatus("Folder created: §c" + folderName, NotificationLevel.INFO);
         this.expandFolder(parentFolder);
         this.scanLocalConfigDirectory();
      } else {
         notifyConfigStatus("Failed to create folder: §c" + folderName, NotificationLevel.ERROR);
      }
   }

   private synchronized void scanLocalConfigDirectory() {
      List<AbstractConfigListItem> items = new ArrayList<>();
      this.collectLocalEntries(getFolderDirectory(""), "", 0, items);
      this.userConfigs.clear();
      this.userConfigs.addAll(items);
   }

   private void collectLocalEntries(File directory, String folder, int depth, List<AbstractConfigListItem> items) {
      File[] files;
      try {
         files = directory.listFiles();
      } catch (Exception e) {
         return;
      }

      if (files == null) {
         return;
      }

      Arrays.sort(files, LOCAL_ENTRY_ORDER);
      for (File file : files) {
         AbstractConfigListItem item = this.createLocalEntry(file, folder);
         if (item != null) {
            item.setTreePosition(folder, depth);
            items.add(item);
            if (item instanceof FolderListItem && depth < MAX_FOLDER_DEPTH) {
               this.collectLocalEntries(file, ((FolderListItem)item).getFolderPath(), depth + 1, items);
            }
         }
      }
   }

   private void scanOnlineConfigDirectory() {
      List<AbstractConfigListItem> items = new ArrayList<>();
      File[] files = new File(ConfigManager.ONLINE_CONFIGS_DIRECTORY).listFiles(file -> file.getName().endsWith(".json"));
      if (files != null) {
         for (File file : files) {
            String name = file.getName().substring(0, file.getName().length() - 5);
            String[] info = Augustus.getInstance().getConfigManager().moduleConfigStorage.getConfigHeaderInfo(name, "onlineConfigs");
            items.add(new AbstractConfigListItem(name, info == null ? "" : info[info.length - 1], info == null ? "" : info[1], info == null ? "" : info[2], false) {
               @Override
               public void loadConfig() {
                  Augustus.getInstance().getConfigManager().snapshotAll();
                  Augustus.getInstance().getConfigManager().moduleConfigStorage.loadConfig(this.getConfigName(), "onlineConfigs");
               }
            });
         }
      }

      items.sort(Comparator.comparing(item -> item.getConfigName().toLowerCase()));
      this.onlineConfigs.clear();
      this.onlineConfigs.addAll(items);
   }

   private void downloadOnlineConfigs() {
      if (this.downloadFuture != null && !this.downloadFuture.isDone()) {
         notifyConfigStatus("The download is still running...", NotificationLevel.INFO);
         return;
      }

      notifyConfigStatus("Started configs download...", NotificationLevel.INFO);
      this.downloadFuture = CompletableFuture.supplyAsync(ConfigManager::downloadOnlineConfigs);
      this.downloadFuture.thenAccept(success -> {
         this.reloadAllConfigs();
         PacketThreadUtil.runOnMainThreadImmediate(
            () -> notifyConfigStatus(success ? "Finished configs download successfully." : "Failed to download configs.", success ? NotificationLevel.INFO : NotificationLevel.ERROR)
         );
      });
   }

   private void copyOnlineConfigToLocal(AbstractConfigListItem item) {
      String name = item.getConfigName();
      File source = new File(ConfigManager.ONLINE_CONFIGS_DIRECTORY, name + ".json");
      File destination = new File(getFolderDirectory(ONLINE_CONFIGS_FOLDER), name + ".json");
      boolean replaced = destination.exists();

      try {
         destination.getParentFile().mkdirs();
         Files.copy(source.toPath(), destination.toPath(), StandardCopyOption.REPLACE_EXISTING);
      } catch (IOException e) {
         notifyConfigStatus("Failed to copy: §c" + name, NotificationLevel.ERROR);
         return;
      }

      this.expandFolder(ONLINE_CONFIGS_FOLDER);
      this.scanLocalConfigDirectory();
      if (replaced) {
         item.loadConfig();
         return;
      }

      ClientSounds.playSound(ClientSounds.AUGUSTUS_TEXTURE2);
      notifyConfigStatus("Config copied: §c" + name + " §7-> §c" + ONLINE_CONFIGS_FOLDER, NotificationLevel.INFO);
   }

   private void onLocalConfigFileModified(File file) {
      this.loadLocalConfigEntry(file);
   }

   private void onLocalConfigFileDeleted(Path path) {
      this.scanLocalConfigDirectory();
   }

   @Override
   public void mouseClickMove(int mouseX, int mouseY, int clickedMouseButton, long timeSinceLastClick) {
      if (this.isVisible()) {
         super.mouseClickMove(mouseX, mouseY, clickedMouseButton, timeSinceLastClick);
         if (clickedMouseButton == 0 && this.dragCandidateKey != null && !this.draggingEntry) {
            ScaledResolution sr = new ScaledResolution(mc);
            int localX = mouseX * sr.getScaleFactor() - this.getX();
            int localY = mouseY * sr.getScaleFactor() - this.getY();
            if (Math.abs(localX - this.dragStartX) > DRAG_THRESHOLD || Math.abs(localY - this.dragStartY) > DRAG_THRESHOLD) {
               this.draggingEntry = true;
            }
         }
      }
   }

   public static void notifyConfigStatus(String str, NotificationLevel notificationLevel) {
      if (mc.theWorld != null) {
         ChatUtil.sendChat3(str);
         if (Augustus.getInstance().getModuleManager().notifications.isAugustusActive() && NotificationCategoryOption.CONFIG_SYSTEM.isSelected()) {
            NotificationManager.pushNotification("Configsystem", str, notificationLevel);
         }
      }
   }

   static {
      ONLINE_CONFIGS_HEADER_WIDTH = FontManager.consolas32.getStringWidth("OnlineConfigs");
      String str2 = "MyConfigs";
      MY_CONFIGS_HEADER_WIDTH = FontManager.consolas32.getStringWidth(str2);
      String str4 = "Create";
      CREATE_BUTTON_WIDTH = FontManager.consolas32.getStringWidth(str4);
      String str5 = "Load";
      LOAD_BUTTON_WIDTH = FontManager.consolas32.getStringWidth(str5);
      String str6 = "Save";
      SAVE_BUTTON_WIDTH = FontManager.consolas32.getStringWidth(str6);
      String str7 = "Folder";
      FOLDER_BUTTON_WIDTH = FontManager.consolas32.getStringWidth(str7);
      String str8 = "Refresh";
      REFRESH_BUTTON_WIDTH = FontManager.consolas32.getStringWidth(str8);
      String str9 = "Delete";
      DELETE_BUTTON_WIDTH = FontManager.consolas32.getStringWidth(str9);
      String str10 = "Create";
      CREATE_BUTTON_SMALL_WIDTH = FontManager.consolas30.getStringWidth(str10);
      String str11 = "Load";
      LOAD_BUTTON_SMALL_WIDTH = FontManager.consolas30.getStringWidth(str11);
      String str12 = "Save";
      SAVE_BUTTON_SMALL_WIDTH = FontManager.consolas30.getStringWidth(str12);
      String str13 = "Folder";
      FOLDER_BUTTON_SMALL_WIDTH = FontManager.consolas30.getStringWidth(str13);
      String str14 = "Refresh";
      REFRESH_BUTTON_SMALL_WIDTH = FontManager.consolas30.getStringWidth(str14);
      String str15 = "Delete";
      DELETE_BUTTON_SMALL_WIDTH = FontManager.consolas30.getStringWidth(str15);
   }

   private void loadLocalConfigEntry(File file) {
      String folder = getRelativeFolder(file.getAbsoluteFile().getParentFile());
      AbstractConfigListItem item = folder == null || file.isDirectory() ? null : this.createLocalEntry(file, folder);
      if (item == null) {
         this.scanLocalConfigDirectory();
         return;
      }

      item.setTreePosition(folder, folder.isEmpty() ? 0 : folder.split(Pattern.quote(File.separator)).length);
      int index = -1;
      for (int i = 0; i < this.userConfigs.size(); i++) {
         if (this.userConfigs.get(i).getSelectionKey().equals(item.getSelectionKey())) {
            index = i;
            break;
         }
      }

      if (index >= 0) {
         this.userConfigs.set(index, item);
      } else {
         this.scanLocalConfigDirectory();
      }
   }

   private static String getRelativeFolder(File directory) {
      Path root = new File(CONFIGS_DIRECTORY).toPath().toAbsolutePath().normalize();
      Path path = directory.toPath().toAbsolutePath().normalize();
      return path.startsWith(root) ? root.relativize(path).toString() : null;
   }

   private String[] getLocalHeaderInfo(File file, String name, String subDirectory) {
      String key = file.getAbsolutePath();
      long lastModified = file.lastModified();
      long length = file.length();
      CachedHeader cached = this.headerCache.get(key);
      if (cached != null && cached.lastModified == lastModified && cached.length == length) {
         return cached.info;
      }

      String[] info = Augustus.getInstance().getConfigManager().moduleConfigStorage.getConfigHeaderInfo(name, subDirectory);
      if (info == null) {
         // A file that could not be read is tried again on the next scan.
         this.headerCache.remove(key);
      } else {
         this.headerCache.put(key, new CachedHeader(lastModified, length, info));
      }

      return info;
   }

   // A move keeps the modification time, so the headers follow the files instead of being read again.
   private void moveCachedHeaders(File source, File destination) {
      String oldPath = source.getAbsolutePath();
      String newPath = destination.getAbsolutePath();
      String prefix = oldPath + File.separator;
      for (String key : new ArrayList<>(this.headerCache.keySet())) {
         if (key.equals(oldPath) || key.startsWith(prefix)) {
            CachedHeader header = this.headerCache.remove(key);
            if (header != null) {
               this.headerCache.put(newPath + key.substring(oldPath.length()), header);
            }
         }
      }
   }

   private AbstractConfigListItem createLocalEntry(File file, String folder) {
      String name = file.getName();
      if (file.isDirectory()) {
         String childFolder = folder.isEmpty() ? name : folder + File.separator + name;
         return new FolderListItem(name, () -> this.toggleFolder(childFolder), this.expandedFolders::contains);
      }

      if (name.endsWith(".json")) {
         try {
            String str = name.substring(0, name.length() - 5);
            String str2 = getFolderSubDirectory(folder);
            String[] configHeaderInfo = this.getLocalHeaderInfo(file, str, str2);
            String str3 = configHeaderInfo == null ? "" : configHeaderInfo[1];
            String str4 = configHeaderInfo == null ? "" : configHeaderInfo[2];
            String str5;
            if (configHeaderInfo != null && configHeaderInfo.length == 5) {
               str5 = configHeaderInfo[3];
            } else {
               str5 = "true";
            }

            String str6 = str5;
            String str7 = configHeaderInfo != null ? (configHeaderInfo.length == 5 ? configHeaderInfo[4] : configHeaderInfo[3]) : "";
            return new UserConfigListItem(str, str7, str3, str4, true, Boolean.parseBoolean(str6), str2);
         } catch (Exception e) {
            if (mc.theWorld != null) {
               notifyConfigStatus("Failed to load config: " + file.getName(), NotificationLevel.ERROR);
            }
         }
      }

      return null;
   }

   private int[] getNewActionButtonRect(int index) {
      int width = this.getWidth();
      int colWidth = width / 3;
      int actionWidth = width - colWidth * 2;
      int buttonWidth = Math.min(164, Math.max(96, actionWidth - 36));
      int x = colWidth * 2 + (actionWidth - buttonWidth) / 2;
      int deleteY = this.getHeight() - 46;
      int spacing = Math.max(28, Math.min(40, (deleteY - 8 - NEW_LIST_TOP) / 5));
      int buttonHeight = Math.min(32, spacing - 2);
      int y = index < 5 ? NEW_LIST_TOP + index * spacing : deleteY;
      return new int[]{x, y, buttonWidth, buttonHeight};
   }

   private void drawNewWindowBody(int mouseX, int mouseY) {
      int width = this.getWidth();
      int height = this.getHeight();
      int colWidth = width / 3;
      int listBottom = height - 16;
      RoundRectShader shader = RoundRectShader.getInstance();
      shader.drawRoundedRect2((float)(colWidth - 0.5F), 52.0F, 1.0F, (float)(height - 62), 0.0F, NewPanelChrome.LINE);
      shader.drawRoundedRect2((float)(colWidth * 2 - 0.5F), 52.0F, 1.0F, (float)(height - 62), 0.0F, NewPanelChrome.LINE);
      CustomFontUtil headerFont = FontManager.rubikGuiBold;
      headerFont.drawString("Online Configs", 22, 66, NewPanelChrome.TEXT_DIM);
      headerFont.drawString("My Configs", colWidth + 22, 66, NewPanelChrome.TEXT_DIM);
      headerFont.drawString("Actions", colWidth * 2 + 22, 66, NewPanelChrome.TEXT_DIM);
      CustomFontUtil small = FontManager.rubikGuiSmall;
      String onlineCount = String.valueOf(this.onlineConfigs.size());
      String localCount = String.valueOf(this.userConfigs.size());
      small.drawString(onlineCount, colWidth - 24 - (int)small.getStringWidth(onlineCount), 69, NewPanelChrome.MUTED);
      small.drawString(localCount, colWidth * 2 - 24 - (int)small.getStringWidth(localCount), 69, NewPanelChrome.MUTED);
      shader.drawRoundedRect2(16.0F, 94.0F, (float)(width - 32), 1.0F, 0.0F, NewPanelChrome.LINE);
      this.drawNewOnlineList(colWidth, mouseX, mouseY, NEW_LIST_TOP, listBottom);
      this.drawNewLocalTree(colWidth, mouseX, mouseY, NEW_LIST_TOP, listBottom);
      this.drawNewActionButtons(colWidth, mouseX, mouseY);
      this.renderNewDragOverlay(colWidth, mouseX, mouseY);
   }

   private void drawNewOnlineList(int columnWidth, int mouseX, int mouseY, int listTop, int listBottom) {
      int viewHeight = listBottom - listTop;
      int contentHeight = this.onlineConfigs.size() * NEW_ROW_HEIGHT;
      this.onlineConfigsScrollBar.drawVerticalBar(columnWidth - 12, listTop, columnWidth - 4, listBottom, listTop - this.onlineConfigsScrollOffset, contentHeight, 0xFF5C5A5A);
      this.onlineConfigsScrollOffset = this.onlineConfigsScrollBar
         .updateScrollOffset(contentHeight, listTop, listBottom, this.onlineConfigsScrollOffset, 0, listTop, columnWidth - 12, viewHeight, mouseX, mouseY);
      GL11.glEnable(GL11.GL_SCISSOR_TEST);
      RenderUtil.scissorRectScaled(
         (float)(this.getX() + 8), (float)(this.getY() + listTop), (float)(this.getX() + columnWidth - 16), (float)(this.getY() + listBottom), 1.0
      );
      CustomFontUtil body = FontManager.rubikGuiBody;
      RoundRectShader shader = RoundRectShader.getInstance();
      int rowWidth = columnWidth - 24;

      for (int i = 0; i < this.onlineConfigs.size(); i++) {
         AbstractConfigListItem item = this.onlineConfigs.get(i);
         int rowTop = listTop + this.onlineConfigsScrollOffset + i * NEW_ROW_HEIGHT;
         if (rowTop + NEW_ROW_HEIGHT >= listTop && rowTop <= listBottom) {
            item.prepareItem(24, rowTop, rowWidth - 16, NEW_ROW_HEIGHT, mouseX, mouseY, body);
            boolean selected = item.getConfigName().equals(this.selectedOnlineConfigName);
            boolean hovered = NewPanelChrome.inside(8, rowTop, 8 + rowWidth, rowTop + NEW_ROW_HEIGHT, mouseX, mouseY);
            float hover = NewPanelChrome.animate("cfgOnlineHover#" + i + "#" + item.getConfigName(), hovered && !selected ? 1.0F : 0.0F, 18.0F);
            if (selected) {
               shader.drawRoundedRect2(8.0F, (float)rowTop, (float)rowWidth, (float)NEW_ROW_HEIGHT, 7.0F, NewPanelChrome.ROW_SELECTED);
               shader.drawRoundedRect2(9.0F, (float)(rowTop + 6), 3.0F, 18.0F, 1.5F, NewPanelChrome.ACCENT);
            } else if (hover > 0.01F) {
               shader.drawRoundedRect2(8.0F, (float)rowTop, (float)rowWidth, (float)NEW_ROW_HEIGHT, 7.0F, NewPanelChrome.withAlpha(0x16FFFFFF, hover));
            }

            int color = selected ? 0xFFFFFFFF : NewPanelChrome.mixColor(NewPanelChrome.TEXT_DIM, 0xFFFFFFFF, hover);
            body.drawString(item.getDisplayName(), 24, rowTop + (NEW_ROW_HEIGHT - (int)body.getFontHeight()) / 2 + 1, color);
         }
      }

      if (this.onlineConfigs.isEmpty()) {
         FontManager.rubikGuiSmall.drawString("No online configs", 24, listTop + 8, NewPanelChrome.MUTED);
      }

      RenderUtil.scissorRectScaled(
         (float)(this.getX() + 8), (float)(this.getY() + listTop), (float)(this.getX() + columnWidth - 16), (float)(this.getY() + listBottom), 1.0
      );
      GL11.glDisable(GL11.GL_SCISSOR_TEST);
   }

   private void drawNewLocalTree(int columnWidth, int mouseX, int mouseY, int listTop, int listBottom) {
      float columnTop = (float)listTop;
      float columnBottom = (float)listBottom;
      int columnLeft = columnWidth + 10;
      int columnRight = columnWidth * 2 - 10;
      List<AbstractConfigListItem> items = new ArrayList<>(this.userConfigs);
      this.updateFolderAnimations(items);
      Map<String, Float> contentHeights = new HashMap<>();

      for (int i = items.size() - 1; i >= 0; i--) {
         AbstractConfigListItem item = items.get(i);
         float height = (float)NEW_ROW_HEIGHT;
         if (item instanceof FolderListItem) {
            String path = ((FolderListItem)item).getFolderPath();
            height += this.getFolderOpenFactor(path) * contentHeights.getOrDefault(path, 0.0F);
         }

         contentHeights.merge(item.getParentFolder(), height, Float::sum);
      }

      List<VisibleRow> rows = new ArrayList<>();
      Deque<FolderBlock> blocks = new ArrayDeque<>();
      float startY = columnTop + (float)this.userConfigsScrollOffset;
      float y = startY;
      CustomFontUtil body = FontManager.rubikGuiBody;
      RoundRectShader shader = RoundRectShader.getInstance();
      int rowWidth = columnRight - columnLeft;
      int fontHeight = (int)body.getFontHeight();
      GL11.glEnable(GL11.GL_SCISSOR_TEST);

      for (AbstractConfigListItem item : items) {
         while (!blocks.isEmpty() && blocks.peek().depth >= item.getDepth()) {
            y = blocks.pop().end;
         }

         float clipBottom = blocks.isEmpty() ? columnBottom : blocks.peek().clipBottom;
         float visibleTop = Math.max(y, columnTop);
         float visibleBottom = Math.min(y + (float)NEW_ROW_HEIGHT, clipBottom);
         if (visibleBottom > visibleTop && y + NEW_ROW_HEIGHT >= columnTop && y <= columnBottom) {
            RenderUtil.scissorRectScaled(
               (float)(this.getX() + columnLeft), (float)this.getY() + visibleTop, (float)(this.getX() + columnRight), (float)this.getY() + visibleBottom, 1.0
            );
            int depth = item.getDepth();
            int chevronX = columnLeft + 11 + depth * 20;
            int textX = chevronX + 14;
            item.prepareItem(textX, (int)y, columnRight - textX, NEW_ROW_HEIGHT, mouseX, mouseY, body);
            boolean selected = item.getSelectionKey().equals(this.selectedConfigName);
            boolean hovered = NewPanelChrome.inside(columnLeft, (int)y, columnRight, (int)y + NEW_ROW_HEIGHT, mouseX, mouseY);
            float hover = NewPanelChrome.animate("cfgLocalHover#" + item.getSelectionKey() + "#" + System.identityHashCode(item), hovered && !selected ? 1.0F : 0.0F, 18.0F);
            if (selected) {
               shader.drawRoundedRect2((float)columnLeft, (float)((int)y + 1), (float)rowWidth, 28.0F, 7.0F, NewPanelChrome.ROW_SELECTED);
               shader.drawRoundedRect2((float)(columnLeft + 1), (float)((int)y + 6), 3.0F, 18.0F, 1.5F, NewPanelChrome.ACCENT);
            } else if (hover > 0.01F) {
               shader.drawRoundedRect2((float)columnLeft, (float)((int)y + 1), (float)rowWidth, 28.0F, 7.0F, NewPanelChrome.withAlpha(0x16FFFFFF, hover));
            }

            int textY = (int)y + (NEW_ROW_HEIGHT - fontHeight) / 2 + 1;
            if (item instanceof FolderListItem) {
               String path = ((FolderListItem)item).getFolderPath();
               float factor = this.getFolderOpenFactor(path);
               int arrowColor = selected ? 0xFFFFFFFF : NewPanelChrome.mixColor(NewPanelChrome.GOLD, 0xFFEFC572, hover);
               GL11.glPushMatrix();
               GL11.glTranslatef((float)chevronX, (float)((int)y + NEW_ROW_HEIGHT / 2), 0.0F);
               GL11.glRotatef(90.0F * factor, 0.0F, 0.0F, 1.0F);
               RenderUtil.drawLine2(-2, -3, 2, 0, 1.4F, arrowColor);
               RenderUtil.drawLine2(2, 0, -2, 3, 1.4F, arrowColor);
               GL11.glPopMatrix();
               body.drawString(item.getConfigName(), textX, textY, selected ? 0xFFFFFFFF : NewPanelChrome.mixColor(NewPanelChrome.GOLD, 0xFFEFC572, hover));
            } else {
               body.drawString(item.getDisplayName(), textX, textY, selected ? 0xFFFFFFFF : NewPanelChrome.mixColor(NewPanelChrome.TEXT_DIM, 0xFFFFFFFF, hover));
            }

            rows.add(new VisibleRow(item, visibleTop, visibleBottom));
         }

         y += (float)NEW_ROW_HEIGHT;
         if (item instanceof FolderListItem) {
            String path = ((FolderListItem)item).getFolderPath();
            float end = y + this.getFolderOpenFactor(path) * contentHeights.getOrDefault(path, 0.0F);
            blocks.push(new FolderBlock(item.getDepth(), end, Math.min(clipBottom, end)));
         }
      }

      while (!blocks.isEmpty()) {
         y = blocks.pop().end;
      }

      this.visibleLocalRows = rows;
      int renderedHeight = (int)(y - startY);
      RenderUtil.scissorRectScaled((float)(this.getX() + columnLeft), (float)this.getY() + columnTop, (float)(this.getX() + columnRight), (float)this.getY() + columnBottom, 1.0);
      GL11.glDisable(GL11.GL_SCISSOR_TEST);
      this.userConfigsScrollBar.drawVerticalBar(columnWidth * 2 - 12, listTop, columnWidth * 2 - 4, listBottom, listTop - this.userConfigsScrollOffset, renderedHeight, 0xFF5C5A5A);
      this.userConfigsScrollOffset = this.userConfigsScrollBar
         .updateScrollOffset(renderedHeight, listTop, listBottom, this.userConfigsScrollOffset, columnWidth, listTop, columnWidth, listBottom - listTop, mouseX, mouseY);
      if (this.userConfigs.isEmpty()) {
         FontManager.rubikGuiSmall.drawString("No local configs", columnWidth + 22, listTop + 8, NewPanelChrome.MUTED);
      }
   }

   private void drawNewActionButtons(int columnWidth, int mouseX, int mouseY) {
      String[] labels = new String[]{"Create", "Load", "Save", "Folder", "Refresh", "Delete"};
      AbstractConfigListItem selectedConfig = this.getSelectedConfig();
      AbstractConfigListItem selectedOnline = this.getSelectedOnlineConfig();
      boolean loadEnabled = selectedConfig != null || selectedOnline != null;
      boolean saveEnabled = selectedConfig != null && !selectedConfig.isFolder();
      boolean deleteEnabled = selectedConfig != null;
      RoundRectShader shader = RoundRectShader.getInstance();
      CustomFontUtil body = FontManager.rubikGuiBody;

      for (int i = 0; i < labels.length; i++) {
         int[] rect = this.getNewActionButtonRect(i);
         int x = rect[0];
         int y = rect[1];
         int w = rect[2];
         int h = rect[3];
         boolean hovered = NewPanelChrome.inside(x, y, x + w, y + h, mouseX, mouseY);
         boolean enabled = i == 0 || i == 3 || i == 4 || i == 1 && loadEnabled || i == 2 && saveEnabled || i == 5 && deleteEnabled;
         float hover = NewPanelChrome.animate("cfgActionHover#" + i, hovered && enabled ? 1.0F : 0.0F, 18.0F);
         int fill;
         int textColor;
         if (i == 0) {
            fill = NewPanelChrome.mixColor(NewPanelChrome.ACCENT, 0xFF58B4EC, hover);
            textColor = 0xFFFFFFFF;
         } else if (i == 5) {
            fill = NewPanelChrome.mixColor(0xFF2C2929, 0xFF442B2B, hover);
            textColor = enabled ? NewPanelChrome.mixColor(0xFFD98B8B, 0xFFFFB0B0, hover) : NewPanelChrome.withAlpha(0xFFD98B8B, 0.45F);
         } else {
            fill = NewPanelChrome.mixColor(0xFF2C2B2B, 0xFF3B3A3A, hover);
            textColor = enabled ? NewPanelChrome.mixColor(NewPanelChrome.TEXT_DIM, 0xFFFFFFFF, hover) : NewPanelChrome.MUTED;
         }

         shader.drawRoundedRect2((float)x, (float)y, (float)w, (float)h, 8.0F, fill);
         if (i == 0) {
            shader.drawRoundedRect2((float)x, (float)y, (float)w, (float)h, 8.0F, NewPanelChrome.withAlpha(0xFFFFFFFF, hover * 0.10F));
         } else {
            shader.drawRoundedOutline2((float)x + 0.5F, (float)y + 0.5F, (float)w - 1.0F, (float)h - 1.0F, 7.5F, 1.0F, NewPanelChrome.withAlpha(0x1FFFFFFF, 0.65F + 0.35F * hover));
         }

         body.drawString(labels[i], x + (w - (int)body.getStringWidth(labels[i])) / 2, y + (h - (int)body.getFontHeight()) / 2 + 1, textColor);
      }
   }

   private void renderNewDragOverlay(int columnWidth, int mouseX, int mouseY) {
      AbstractConfigListItem item = this.draggingEntry ? this.findLocalEntry(this.dragCandidateKey) : null;
      if (item == null) {
         return;
      }

      String target = this.getDropTargetFolder(mouseX, mouseY, columnWidth);
      if (canMoveInto(item, target)) {
         RoundRectShader shader = RoundRectShader.getInstance();
         if (target.isEmpty()) {
            shader.drawRoundedRect2((float)(columnWidth + 8), (float)NEW_LIST_TOP, (float)(columnWidth - 16), (float)(this.getHeight() - 16 - NEW_LIST_TOP), 8.0F, 0x202F90D5);
            shader.drawRoundedOutline2((float)(columnWidth + 8), (float)NEW_LIST_TOP, (float)(columnWidth - 16), (float)(this.getHeight() - 16 - NEW_LIST_TOP), 8.0F, 1.0F, 0x803F9AD4);
         } else {
            for (VisibleRow row : this.visibleLocalRows) {
               if (row.item instanceof FolderListItem && ((FolderListItem)row.item).getFolderPath().equals(target)) {
                  shader.drawRoundedRect2((float)(columnWidth + 10), row.top + 1.0F, (float)(columnWidth - 20), 28.0F, 7.0F, 0x402F90D5);
                  shader.drawRoundedOutline2((float)(columnWidth + 10), row.top + 1.0F, (float)(columnWidth - 20), 28.0F, 7.0F, 1.0F, 0x903F9AD4);
               }
            }
         }
      }

      String name = item instanceof FolderListItem ? item.getConfigName() : item.getDisplayName();
      CustomFontUtil body = FontManager.rubikGuiBody;
      int pillWidth = Math.max(90, (int)body.getStringWidth(name) + 28);
      int pillX = mouseX + 12;
      int pillY = mouseY - 8;
      RoundRectShader.getInstance().drawRoundedRect2((float)pillX, (float)pillY, (float)pillWidth, 28.0F, 7.0F, 0xF2282727);
      RoundRectShader.getInstance().drawRoundedOutline2((float)pillX + 0.5F, (float)pillY + 0.5F, (float)pillWidth - 1.0F, 27.0F, 6.5F, 1.0F, 0x803F9AD4);
      body.drawString(name, pillX + 14, pillY + (28 - (int)body.getFontHeight()) / 2 + 1, 0xFFFFFFFF);
   }

   public void drawWindow(int n, int n2, float f) {
      if (NewPanelChrome.isNewMode()) {
         NewPanelChrome.render(this, n, n2, "Configs", (mouseX, mouseY) -> this.drawNewWindowBody(mouseX, mouseY));
         return;
      }

      super.drawWindow(n, n2, f);
      if (this.isRendered()) {
         ScaledResolution sr = new ScaledResolution(mc);
         GL11.glPushMatrix();
         GL11.glScaled(1.0 / (double)sr.getScaleFactor(), 1.0 / (double)sr.getScaleFactor(), 1.0);
         n *= sr.getScaleFactor();
         n2 *= sr.getScaleFactor();
         GL11.glPushMatrix();
         n -= this.getX();
         n2 -= this.getY();
         GL11.glTranslatef((float)this.getX(), (float)this.getY(), 0.0F);
         int n3 = this.getWidth() / 3;
         int colorInt = ClientManagers.moduleManager.clickGui.headerColor.getColorInt((byte)0);
         RenderUtil.drawRect3(n3 - 1, 30, n3 + 1, this.getHeight(), colorInt);
         RenderUtil.drawRect3(n3 * 2 - 1, 30, n3 * 2 + 1, this.getHeight(), colorInt);
         RenderUtil.drawRect3(0, 82, n3 * 2, 84, colorInt);
         this.drawClassicOutline();
         int colorInt2 = ClientManagers.moduleManager.clickGui.textColor.getColorInt((byte)0);
         GL11.glEnable(3089);
         RenderUtil.scissorRectScaled(
            (float)this.getX(),
            (float)this.getY(),
            (float)(this.getX() + this.getWidth()),
            (float)(this.getY() + this.getHeight()),
            1.0
         );
         this.headerFont.drawString("OnlineConfigs", (double)((int)((float)n3 / 2.0F - ONLINE_CONFIGS_HEADER_WIDTH / 2.0F)), 50.0, colorInt2);
         this.headerFont.drawString("MyConfigs", (double)((int)((float)n3 + (float)n3 / 2.0F - MY_CONFIGS_HEADER_WIDTH / 2.0F)), 50.0, colorInt2);
         int n13;
         int n14;
         int n19;
         RenderUtil.scissorRectScaled(
            (float)(this.getX() + this.cornerRadius),
            (float)(this.getY() + 90),
            (float)(this.getX() + n3 - 3),
            (float)(this.getY() + this.getHeight() - this.cornerRadius),
            1.0
         );
         int onlineHeight = 0;

         for (AbstractConfigListItem onlineConfig : this.onlineConfigs) {
            int itemWidth = n3 - 3;
            int itemX = (int)((float)itemWidth / 2.0F - this.itemFont.getStringWidth(onlineConfig.getConfigName()) / 2.0F);
            onlineConfig.renderItem(itemX, 90 + onlineHeight + this.onlineConfigsScrollOffset, itemWidth, (int)this.itemFont.getFontHeight(), n, n2, this.itemFont, onlineConfig.getConfigName().equals(this.selectedOnlineConfigName));
            onlineHeight += 25;
         }

         this.onlineConfigsScrollBar.drawVerticalBar(n3 - 15, (byte)90, n3 - 5, this.getHeight() - this.cornerRadius, 90 - this.onlineConfigsScrollOffset, onlineHeight, colorInt);
         this.onlineConfigsScrollOffset = this.onlineConfigsScrollBar
            .updateScrollOffset(onlineHeight, (byte)90, this.getHeight() - this.cornerRadius, this.onlineConfigsScrollOffset, 0, (byte)90, n3, this.getHeight() - this.cornerRadius - 90, n, n2);
         int n23 = this.renderLocalConfigTree(n3, n, n2);

         SmoothScrollBar smoothScrollBar = this.userConfigsScrollBar;
         int n30 = n3 * 2 - 15;
         n13 = n3 * 2 - 5;
         n14 = this.getHeight() - this.cornerRadius;
         smoothScrollBar.drawVerticalBar(n30, (byte)90, n13, n14, 90 - this.userConfigsScrollOffset, n23, colorInt);
         SmoothScrollBar userConfigsScrollBar2 = this.userConfigsScrollBar;
         n14 = this.getHeight() - this.cornerRadius;
         n19 = this.userConfigsScrollOffset;
         this.userConfigsScrollOffset = userConfigsScrollBar2.updateScrollOffset(n23, (byte)90, n14, n19, n3, (byte)90, n3, this.getHeight() - this.cornerRadius - 90, n, n2);
         RenderUtil.scissorRectScaled(
            (float)(this.getX() + n3 * 2 + 3),
            (float)(this.getY() + 40),
            (float)(this.getX() + this.getWidth() - this.cornerRadius),
            (float)(this.getY() + this.getHeight() - this.cornerRadius),
            1.0
         );
         int n55 = 50;
         CustomFontUtil headerFont2 = this.headerFont;
         double d = (double)((int)((float)(n3 * 2) + (float)n3 / 2.0F - CREATE_BUTTON_WIDTH / 2.0F));
         double d8 = (double)n55;
         int hoveredColor = RenderUtil.getHoveredColor(
            colorInt2,
            0.2,
            n,
            n2,
            (int)((float)(n3 * 2) + (float)n3 / 2.0F - CREATE_BUTTON_WIDTH / 2.0F - 10.0F),
            47,
            (int)CREATE_BUTTON_SMALL_WIDTH + 20,
            (int)this.itemFont.getFontHeight() + 6
         );
         double d10 = d;
         headerFont2.drawString("Create", d10, d8, hoveredColor);
         n55 += 35;
         CustomFontUtil headerFont3 = this.headerFont;
         d = (double)((int)((float)(n3 * 2) + (float)n3 / 2.0F - LOAD_BUTTON_WIDTH / 2.0F));
         double d11 = (double)n55;
         int hoveredColor2 = RenderUtil.getHoveredColor(
            colorInt2,
            0.2,
            n,
            n2,
            (int)((float)(n3 * 2) + (float)n3 / 2.0F - LOAD_BUTTON_WIDTH / 2.0F - 10.0F),
            82,
            (int)LOAD_BUTTON_SMALL_WIDTH + 20,
            (int)this.itemFont.getFontHeight() + 6
         );
         double d13 = d;
         headerFont3.drawString("Load", d13, d11, hoveredColor2);
         n55 += 35;
         CustomFontUtil headerFont4 = this.headerFont;
         d = (double)((int)((float)(n3 * 2) + (float)n3 / 2.0F - SAVE_BUTTON_WIDTH / 2.0F));
         double d14 = (double)n55;
         int hoveredColor3 = RenderUtil.getHoveredColor(
            colorInt2,
            0.2,
            n,
            n2,
            (int)((float)(n3 * 2) + (float)n3 / 2.0F - SAVE_BUTTON_WIDTH / 2.0F - 10.0F),
            117,
            (int)SAVE_BUTTON_SMALL_WIDTH + 20,
            (int)this.itemFont.getFontHeight() + 6
         );
         double d16 = d;
         headerFont4.drawString("Save", d16, d14, hoveredColor3);
         n55 += 35;
         CustomFontUtil headerFont5 = this.headerFont;
         d = (double)((int)((float)(n3 * 2) + (float)n3 / 2.0F - FOLDER_BUTTON_WIDTH / 2.0F));
         double d17 = (double)n55;
         int hoveredColor4 = RenderUtil.getHoveredColor(
            colorInt2,
            0.2,
            n,
            n2,
            (int)((float)(n3 * 2) + (float)n3 / 2.0F - FOLDER_BUTTON_WIDTH / 2.0F - 10.0F),
            152,
            (int)FOLDER_BUTTON_SMALL_WIDTH + 20,
            (int)this.itemFont.getFontHeight() + 6
         );
         double d19 = d;
         headerFont5.drawString("Folder", d19, d17, hoveredColor4);
         n55 += 35;
         CustomFontUtil headerFont6 = this.headerFont;
         d = (double)((int)((float)(n3 * 2) + (float)n3 / 2.0F - REFRESH_BUTTON_WIDTH / 2.0F));
         double d20 = (double)n55;
         int hoveredColor5 = RenderUtil.getHoveredColor(
            colorInt2,
            0.2,
            n,
            n2,
            (int)((float)(n3 * 2) + (float)n3 / 2.0F - REFRESH_BUTTON_WIDTH / 2.0F - 10.0F),
            187,
            (int)REFRESH_BUTTON_SMALL_WIDTH + 20,
            (int)this.itemFont.getFontHeight() + 6
         );
         double d22 = d;
         headerFont6.drawString("Refresh", d22, d20, hoveredColor5);

         CustomFontUtil headerFont8 = this.headerFont;
         d = (double)((int)((float)(n3 * 2) + (float)n3 / 2.0F - DELETE_BUTTON_WIDTH / 2.0F));
         double d26 = (double)((float)this.getHeight() - this.headerFont.getFontHeight() - 2.0F - (float)this.cornerRadius);
         int hoveredColor7 = RenderUtil.getHoveredColor(
            colorInt2,
            0.2,
            n,
            n2,
            (int)((float)(n3 * 2) + (float)n3 / 2.0F - DELETE_BUTTON_WIDTH / 2.0F - 10.0F),
            (int)((float)this.getHeight() - this.headerFont.getFontHeight() - 2.0F - (float)this.cornerRadius - 3.0F),
            (int)DELETE_BUTTON_SMALL_WIDTH + 20,
            (int)this.itemFont.getFontHeight() + 6
         );
         double d28 = d;
         headerFont8.drawString("Delete", d28, d26, hoveredColor7);
         GL11.glDisable(3089);
         this.renderDragOverlay(n3, n, n2, colorInt, colorInt2);
         n14 = this.getWidth();
         if (this.isMouseOver((byte)0, (byte)0, n14, this.getHeight() - this.cornerRadius, n, n2)) {
            for (AbstractConfigListItem onlineConfig : this.onlineConfigs) {
               onlineConfig.renderTooltip();
            }

            for (VisibleRow row : this.visibleLocalRows) {
               if ((float)n2 >= row.top && (float)n2 < row.bottom) {
                  row.item.renderTooltip();
               }
            }
         }

         GL11.glPopMatrix();
         GL11.glPopMatrix();
      }
   }

   public ConfigSystemPanel(String str, int n, int n2, int n3, int n4) {
      super(str, n, n2, n3, n4);
      this.userConfigs = new CopyOnWriteArrayList<>();
      this.userConfigsScrollBar = new SmoothScrollBar();
      this.onlineConfigs = new CopyOnWriteArrayList<>();
      this.onlineConfigsScrollBar = new SmoothScrollBar();
      this.userConfigsScrollOffset = 0;
      this.itemFont = FontManager.consolas30;
      this.headerFont = FontManager.consolas32;
      this.refreshFuture = null;
      DirectoryWatcher directoryWatcher = DirectoryWatchService.watch(CONFIGS_DIRECTORY);
      Consumer consumer = obj -> {
         this.onLocalConfigFileModified(((Path)obj).toFile());
      };
      directoryWatcher = directoryWatcher.includeDirectories().onCreate(consumer).onModify(consumer);
      directoryWatcher.onDelete(obj2 -> this.onLocalConfigFileDeleted((Path)obj2)).register();
   }

   @Override
   public void mouseReleased(int mouseX, int mouseY, int state) {
      if (this.isVisible()) {
         super.mouseReleased(mouseX, mouseY, state);
      }

      if (state != 0 || this.dragCandidateKey == null) {
         return;
      }

      AbstractConfigListItem item = this.findLocalEntry(this.dragCandidateKey);
      boolean dragged = this.draggingEntry;
      this.dragCandidateKey = null;
      this.draggingEntry = false;
      if (item == null || !this.isVisible()) {
         return;
      }

      if (!dragged) {
         if (item.isFolder()) {
            item.loadConfig();
         }

         return;
      }

      ScaledResolution sr = new ScaledResolution(mc);
      int localX = mouseX * sr.getScaleFactor() - this.getX();
      int localY = mouseY * sr.getScaleFactor() - this.getY();
      String target = this.getDropTargetFolder(localX, localY, this.getWidth() / 3);
      if (canMoveInto(item, target)) {
         this.moveLocalEntry(item, target);
      }
   }

   private void handleNewMouseClicked(int mouseX, int mouseY, int mouseButton) {
      int width = this.getWidth();
      int columnWidth = width / 3;
      int listTop = NEW_LIST_TOP;
      int listBottom = this.getHeight() - 16;
      AbstractConfigListItem selectedConfig = this.getSelectedConfig();
      AbstractConfigListItem selectedOnlineConfig = this.getSelectedOnlineConfig();

      for (int i = 0; i < 6; i++) {
         int[] rect = this.getNewActionButtonRect(i);
         if (!NewPanelChrome.inside(rect[0], rect[1], rect[0] + rect[2], rect[1] + rect[3], mouseX, mouseY)) {
            continue;
         }

         if (i == 0) {
            if (Augustus.getInstance().isConfigEditingEnabled()) {
               ClientSounds.playSound(ClientSounds.AUGUSTUS_TEXTURE);
               mc.displayGuiScreen(new CreateConfigScreen(Augustus.getInstance().getClickGui(), this));
            }
         } else if (i == 1) {
            if (selectedConfig != null) {
               selectedConfig.loadConfig();
            } else if (selectedOnlineConfig != null) {
               selectedOnlineConfig.loadConfig();
            }
         } else if (i == 2) {
            if (Augustus.getInstance().isConfigEditingEnabled() && selectedConfig != null && !selectedConfig.isFolder()) {
               String configName = selectedConfig.getConfigName();
               ModuleConfigStorage storage = Augustus.getInstance().getConfigManager().moduleConfigStorage;
               boolean editable = selectedConfig.isEditable();
               String parentFolder = selectedConfig.getParentFolder();
               storage.saveConfig(configName, getFolderSubDirectory(parentFolder), editable);
               this.loadLocalConfigEntry(new File(getFolderDirectory(parentFolder), configName + ".json"));
            }
         } else if (i == 3) {
            ClientSounds.playSound(ClientSounds.AUGUSTUS_TEXTURE);

            try {
               Desktop.getDesktop().open(this.getTargetDirectory().getAbsoluteFile());
            } catch (Exception e) {
               notifyConfigStatus("Error opening folder", NotificationLevel.ERROR);
            }
         } else if (i == 4) {
            this.downloadOnlineConfigs();
            ClientSounds.playSound(ClientSounds.AUGUSTUS_TEXTURE);
         } else if (i == 5 && selectedConfig != null) {
            String configName = selectedConfig.getConfigName();
            String selectionKey = selectedConfig.getSelectionKey();
            boolean isFolder = selectedConfig.isFolder();
            File target = new File(getFolderDirectory(selectedConfig.getParentFolder()), isFolder ? configName : configName + ".json");
            if (this.refreshFuture == null || this.refreshFuture.isDone()) {
               this.refreshFuture = CompletableFuture.runAsync(() -> {
                  ClientFileUtil.moveToTrashOrDelete(target);
                  if (selectionKey.equals(this.selectedConfigName)) {
                     this.selectedConfigName = null;
                  }

                  PacketThreadUtil.runOnMainThreadImmediate(this::scanLocalConfigDirectory);
               });
               ClientSounds.playSound(ClientSounds.AUGUSTUS_TEXTURE2);
               notifyConfigStatus((isFolder ? "Folder" : "Config") + " moved to trash bin: §c" + configName, NotificationLevel.ERROR);
            }
         }

         return;
      }

      if (mouseButton == 0) {
         this.dragCandidateKey = null;
         this.draggingEntry = false;
      }

      if (mouseX >= columnWidth + 6 && mouseX < columnWidth * 2 - 6 && mouseY >= listTop && mouseY < listBottom) {
         for (VisibleRow row : this.visibleLocalRows) {
            if ((float)mouseY >= row.top && (float)mouseY < row.bottom) {
               AbstractConfigListItem item = row.item;
               if (mouseButton == 0) {
                  this.selectedConfigName = item.getSelectionKey();
                  this.selectedOnlineConfigName = null;
                  this.dragCandidateKey = item.getSelectionKey();
                  this.dragStartX = mouseX;
                  this.dragStartY = mouseY;
                  this.draggingEntry = false;
                  if (!item.isFolder()) {
                     try {
                        item.mouseClicked(item.getX() + 1, item.getY() + 1, mouseButton);
                     } catch (IOException e) {
                        notifyConfigStatus("Error loading config", NotificationLevel.ERROR);
                     }
                  }
               }

               break;
            }
         }
      }

      if (mouseButton == 0 && mouseX >= 8 && mouseX < columnWidth - 16 && mouseY >= listTop && mouseY < listBottom) {
         int index = (int)Math.floor((double)(mouseY - listTop - this.onlineConfigsScrollOffset) / (double)NEW_ROW_HEIGHT);
         if (index >= 0 && index < this.onlineConfigs.size()) {
            AbstractConfigListItem onlineConfig = this.onlineConfigs.get(index);
            this.selectedOnlineConfigName = onlineConfig.getConfigName();
            this.selectedConfigName = null;
            this.copyOnlineConfigToLocal(onlineConfig);
         }
      }
   }

   @Override
   public void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
      if (NewPanelChrome.isNewMode()) {
         int[] local = NewPanelChrome.mouseClicked(this, mouseX, mouseY, mouseButton);
         if (this.isVisible() && local != null) {
            this.handleNewMouseClicked(local[0], local[1], mouseButton);
         }

         return;
      }

      if (this.isVisible()) {
         int n = this.getWidth() / 3;
         super.mouseClicked(mouseX, mouseY, mouseButton);
         ScaledResolution sr = new ScaledResolution(mc);
         mouseX *= sr.getScaleFactor();
         mouseY *= sr.getScaleFactor();
         mouseX -= this.getX();
         mouseY -= this.getY();
         AbstractConfigListItem selectedConfig = this.getSelectedConfig();
         if (!Augustus.getInstance().isConfigEditingEnabled()) {
            Augustus.getInstance().getClass();
         } else {
            float f = (float)(n * 2) + (float)n / 2.0F;
            String str = "Create";
            f = (float)((int)(f - this.headerFont.getStringWidth(str) / 2.0F - 10.0F));
            String str2 = "Create";
            if (RenderUtil.isHovered(
               f, 47.0F, (float)((int)this.itemFont.getStringWidth(str2) + 20), (float)((int)this.itemFont.getFontHeight() + 6), mouseX, mouseY
            )) {
               System.out.println("Create");
               ClientSounds.playSound(ClientSounds.AUGUSTUS_TEXTURE);
               mc.displayGuiScreen(new CreateConfigScreen(Augustus.getInstance().getClickGui(), this));
            }
         }

         float f2 = (float)(n * 2) + (float)n / 2.0F;
         int n2;
         String str3 = "Load";
         f2 = (float)((int)(f2 - this.headerFont.getStringWidth(str3) / 2.0F - 10.0F));
         int n3;
         String str4 = "Load";
         if (RenderUtil.isHovered(f2, 82.0F, (float)((int)this.itemFont.getStringWidth(str4) + 20), (float)((int)this.itemFont.getFontHeight() + 6), mouseX, mouseY)) {
            AbstractConfigListItem selectedOnlineConfig = this.getSelectedOnlineConfig();
            if (selectedConfig != null) {
               selectedConfig.loadConfig();
            } else if (selectedOnlineConfig != null) {
               selectedOnlineConfig.loadConfig();
            }
         }

         if (!Augustus.getInstance().isConfigEditingEnabled()) {
            Augustus.getInstance().getClass();
         } else {
            f2 = (float)(n * 2) + (float)n / 2.0F;
            String str7 = "Save";
            f2 = (float)((int)(f2 - this.headerFont.getStringWidth(str7) / 2.0F - 10.0F));
            String str8 = "Save";
            if (RenderUtil.isHovered(
                  f2, 117.0F, (float)((int)this.itemFont.getStringWidth(str8) + 20), (float)((int)this.itemFont.getFontHeight() + 6), mouseX, mouseY
               )
               && selectedConfig != null
               && !selectedConfig.isFolder()) {
               String configName2 = selectedConfig.getConfigName();
               ModuleConfigStorage moduleConfigStorage2 = Augustus.getInstance().getConfigManager().moduleConfigStorage;
               boolean isEditable = selectedConfig.isEditable();
               String parentFolder = selectedConfig.getParentFolder();
               moduleConfigStorage2.saveConfig(configName2, getFolderSubDirectory(parentFolder), isEditable);
               this.loadLocalConfigEntry(new File(getFolderDirectory(parentFolder), configName2 + ".json"));
            }
         }

         f2 = (float)(n * 2) + (float)n / 2.0F;
         String str12 = "Folder";
         f2 = (float)((int)(f2 - this.headerFont.getStringWidth(str12) / 2.0F - 10.0F));
         String str13 = "Folder";
         if (RenderUtil.isHovered(f2, 152.0F, (float)((int)this.itemFont.getStringWidth(str13) + 20), (float)((int)this.itemFont.getFontHeight() + 6), mouseX, mouseY)
            )
          {
            ClientSounds.playSound(ClientSounds.AUGUSTUS_TEXTURE);

            try {
               Desktop.getDesktop().open(this.getTargetDirectory().getAbsoluteFile());
            } catch (Exception e) {
               NotificationLevel error = NotificationLevel.ERROR;
               notifyConfigStatus("Error opening folder", error);
            }

            System.out.println("Opend Folder");
         }

         f2 = (float)(n * 2) + (float)n / 2.0F;
         String str14 = "Refresh";
         f2 = (float)((int)(f2 - this.headerFont.getStringWidth(str14) / 2.0F - 10.0F));
         String str15 = "Refresh";
         if (RenderUtil.isHovered(f2, 187.0F, (float)((int)this.itemFont.getStringWidth(str15) + 20), (float)((int)this.itemFont.getFontHeight() + 6), mouseX, mouseY)
            )
          {
            this.downloadOnlineConfigs();
            ClientSounds.playSound(ClientSounds.AUGUSTUS_TEXTURE);
         }

         f2 = (float)(n * 2) + (float)n / 2.0F;
         String str18 = "Delete";
         f2 = (float)((int)(f2 - this.headerFont.getStringWidth(str18) / 2.0F - 10.0F));
         float f3 = (float)((int)((float)this.getHeight() - this.headerFont.getFontHeight() - 2.0F - (float)this.cornerRadius - 3.0F));
         String str19 = "Delete";
         if (RenderUtil.isHovered(f2, f3, (float)((int)this.itemFont.getStringWidth(str19) + 20), (float)((int)this.itemFont.getFontHeight() + 6), mouseX, mouseY)
            && selectedConfig != null) {
            String configName5 = selectedConfig.getConfigName();
            String selectionKey = selectedConfig.getSelectionKey();
            boolean isFolder = selectedConfig.isFolder();
            File target = new File(getFolderDirectory(selectedConfig.getParentFolder()), isFolder ? configName5 : configName5 + ".json");
            if (this.refreshFuture == null || this.refreshFuture.isDone()) {
               this.refreshFuture = CompletableFuture.runAsync(() -> {
                  ClientFileUtil.moveToTrashOrDelete(target);
                  if (selectionKey.equals(this.selectedConfigName)) {
                     this.selectedConfigName = null;
                  }

                  PacketThreadUtil.runOnMainThreadImmediate(this::scanLocalConfigDirectory);
               });
               ClientSounds.playSound(ClientSounds.AUGUSTUS_TEXTURE2);
               notifyConfigStatus((isFolder ? "Folder" : "Config") + " moved to trash bin: §c" + configName5, NotificationLevel.ERROR);
               System.out.println("Delete");
            }
         }

         if (mouseButton == 0) {
            this.dragCandidateKey = null;
            this.draggingEntry = false;
         }

         for (VisibleRow row : this.visibleLocalRows) {
            AbstractConfigListItem configListItem5 = row.item;
            int n24 = this.getX() + n + 3;
            n2 = this.getY() + 90;
            int n25 = this.getX() + n * 2 - 3;
            n3 = this.getY() + this.getHeight() - this.cornerRadius;
            boolean isMouseWithinBounds = this.isMouseWithinBounds(n24, n2, n25, n3, mouseX + this.getX(), mouseY + this.getY())
               && (float)mouseY >= row.top
               && (float)mouseY < row.bottom;
            if (isMouseWithinBounds && configListItem5.getFontRenderer() != null) {
               f2 = (float)(configListItem5.getX() - 5);
               if (RenderUtil.isHovered(f2, (float)configListItem5.getY(), (float)((int)(configListItem5.getFontRenderer().getStringWidth(configListItem5.getDisplayName()) + 10.0F)), (float)(configListItem5.getHeight() + 2), mouseX, mouseY)
                  && mouseButton == 0) {
                  this.selectedConfigName = configListItem5.getSelectionKey();
                  this.selectedOnlineConfigName = null;
                  this.dragCandidateKey = configListItem5.getSelectionKey();
                  this.dragStartX = mouseX;
                  this.dragStartY = mouseY;
               }
            }

            if (isMouseWithinBounds && !configListItem5.isFolder()) {
               configListItem5.mouseClicked(mouseX, mouseY, mouseButton);
            }
         }

         if (mouseButton == 0
            && this.isMouseWithinBounds(this.getX() + this.cornerRadius, this.getY() + 90, this.getX() + n - 3, this.getY() + this.getHeight() - this.cornerRadius, mouseX + this.getX(), mouseY + this.getY())) {
            for (AbstractConfigListItem onlineConfig : this.onlineConfigs) {
               if (onlineConfig.getFontRenderer() != null
                  && RenderUtil.isHovered((float)(onlineConfig.getX() - 5), (float)onlineConfig.getY(), (float)((int)(onlineConfig.getFontRenderer().getStringWidth(onlineConfig.getDisplayName()) + 10.0F)), (float)(onlineConfig.getHeight() + 2), mouseX, mouseY)) {
                  this.selectedOnlineConfigName = onlineConfig.getConfigName();
                  this.selectedConfigName = null;
                  this.copyOnlineConfigToLocal(onlineConfig);
                  break;
               }
            }
         }
      }
   }

   public ConfigSystemPanel initPanel() {
      this.refreshFuture = CompletableFuture.runAsync(() -> this.reloadAllConfigs());
      super.closeWindow();
      return this;
   }

   private void reloadAllConfigs() {
      this.scanLocalConfigDirectory();
      this.scanOnlineConfigDirectory();
   }

   @Override
   public void keyTyped(char typedChar, int keyCode) throws IOException {
      if (this.isVisible()) {
         super.keyTyped(typedChar, keyCode);
      }
   }

}
