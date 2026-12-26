package net.augustus;

import net.augustus.alt.AltUsernameGenerator;
import net.augustus.clickgui.ClickGuiScreen;
import net.augustus.commands.CommandManager;
import net.augustus.config.ConfigManager;
import net.augustus.cosmetics.MoreCosmeticsBootstrap;
import net.augustus.discord.Discord;
import net.augustus.discord.DiscordRpcManager;
import net.augustus.font.FontManager;
import net.augustus.modules.ModuleRegistry;
import net.augustus.modules.misc.helper.EventWarmupDummyModule;
import net.augustus.settings.Setting;
import net.augustus.settings.SettingDescriptionManager;
import net.augustus.settings.SettingManager;
import net.augustus.settings.SettingNameManager;
import net.augustus.ui.account.AccountAuthenticator;
import net.augustus.ui.account.AccountManagerScreen;
import net.augustus.ui.account.SyllableUsernameGenerator;
import net.augustus.ui.menu.ChangeLogLoader;
import net.augustus.ui.menu.ClientTabManager;
import net.augustus.utils.*;
import net.augustus.utils.file.ClientFileUtil;
import net.augustus.utils.file.ClientPaths;
import net.augustus.utils.file.NicknameStorage;
import net.augustus.utils.network.ProxyEntry;
import net.augustus.utils.rotation.RotationController;
import net.augustus.utils.rotation.YawPitchHelper;
import net.augustus.utils.shader.BackgroundShaderManager;
import net.augustus.viaversion.ViaAugustus;
import java.awt.Color;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ThreadLocalRandom;

import net.augustus.modules.ModuleManager;
import net.minecraft.client.Minecraft;
import smtc.MediaController;
import smtc.SmtcNative;

public class Augustus {
   public final boolean devMode;
   public final boolean betaMode;
   private static final Augustus INSTANCE = new Augustus();
   private final String name;
   private final String version;
   private final String authors;
   private volatile String username;
   private int clientColor;
   private final ModuleRegistry moduleRegistry;
   private ModuleManager moduleManager;
   private SettingManager settingManager;
   private CommandManager commandManager;
   private final ClientTabManager clientTabManager;
   private final ChangeLogLoader changeLogLoader;
   private ClickGuiScreen clickGui;
   private BackgroundShaderManager backgroundShaderManager;
   private RotationController rotationController;
   private SettingDescriptionManager settingDescriptionManager;
   private SettingNameManager settingNameManager;
   private ConfigManager configManager;
   private YawPitchHelper yawPitchHelper;
   private ProxyEntry proxy;
   private MouseWheelTracker mouseWheelTracker;
   private final DiscordRpcManager discordRpcManager;
   public boolean firstStart;
   private final TimeHelper timeHelper;
   private final ProtectorManager protectorManager;
   private EventWarmupDummyModule eventWarmupDummyModule;
   private boolean configEditingEnabled;
   private boolean shuttingDown;
   private static boolean initialized = false;
   public boolean starting = false;

   public static Augustus getInstance() {
      return INSTANCE;
   }

   public Augustus() {
      super();
      this.devMode = false;
      this.betaMode = false;
      this.name = "OpenAugustus Plus";
      this.version = "b4.24.0";
      this.authors = "E-sound, DasNeueUpdate, EnZaXD, Fable-5.2, LouF, hexwhite";
      this.clientColor = new Color(41, 146, 222).getRGB();
      this.proxy = null;
      this.firstStart = true;
      this.configEditingEnabled = true;
      this.shuttingDown = false;
      this.moduleRegistry = new ModuleRegistry();
      this.clientTabManager = new ClientTabManager();
      this.changeLogLoader = new ChangeLogLoader();
      this.discordRpcManager = new DiscordRpcManager();
      this.timeHelper = new TimeHelper();
      this.protectorManager = new ProtectorManager();
   }

   public void preStart() {
   }

   public void start() {
      MoreCosmeticsBootstrap.initialize(1);
      starting = true;

      try {
         String osName = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);

         if (osName.contains("win")) {
            File lib = new File(ClientPaths.FOLDER_NAME + "/natives/smtc_bridge.dll");
            ClientFileUtil.extractResource(
                "smtc/native/win-x64/smtc_bridge.dll",
                ClientPaths.FOLDER_NAME + "/natives",
                false
            );

            System.load(lib.getAbsolutePath());
            MediaController.getInstance().start();
         }
      } catch (Exception e) {
         e.printStackTrace();
      }

      try {
         this.initializeClient();
      } catch (Throwable e) {
         e.printStackTrace();
      }

      starting = false;
   }

   private void initializeClient() {
      if (initialized) {
         return;
      }

      this.username = NicknameStorage.load();

      CompletableFuture.runAsync(Discord.getInstance()::init);

      initialized = true;
      Setting.notifyListenersOnConfigLoad = true;
      this.yawPitchHelper = new PlayerRotationHandler();
      this.mouseWheelTracker = new MouseWheelTracker();
      this.shuttingDown = false;
      SystemTrayNotifier.init();
      FontManager.initFonts();
      this.protectorManager.init();
      this.rotationController = new RotationController();
      this.settingManager = new SettingManager();
      this.moduleManager = new ModuleManager();
      this.configManager = new ConfigManager();
      this.moduleManager.initModules();
      this.settingDescriptionManager = new SettingDescriptionManager();
      this.settingNameManager = new SettingNameManager();
      this.moduleManager.autoDisable.initModuleSettings(this.moduleManager);
      this.commandManager = new CommandManager();
      this.changeLogLoader.loadChangelog();
      ClientPaths.init();
      this.backgroundShaderManager = new BackgroundShaderManager();
      ClientManagers.init();
      this.clickGui = new ClickGuiScreen();
      this.settingDescriptionManager.initialize();
      this.settingNameManager.initialize();
      this.clientTabManager.initTabs();
      this.configManager.loadAll();
      MinotarAvatarCache.preloadAccountAvatars();

      try {
         ClientFileUtil.extractResource(
            "assets/augustus/sounds/alarm.ogg",
            ClientPaths.FOLDER_NAME + "/sounds",
            false
         );
      } catch (Exception e) {
         System.err.println("Failed to save sound");
      }

      CompletableFuture.runAsync(() -> {
         try {
            ViaAugustus.initialize();
         } catch (Throwable e2) {
            e2.printStackTrace();
         }

         // Start already picked the name the session began with; any other launch gets a fresh one here.
         String str = System.getProperty("openaugustus.startupUsername");
         if (str == null) {
            if (ThreadLocalRandom.current().nextBoolean()) {
               str = SyllableUsernameGenerator.generateUsername();
            } else {
               str = AltUsernameGenerator.generateUsername(16);
            }
         }

         AccountAuthenticator.loginStartupName(str);
      });
   }

   public static byte[] longToBytes(long l) {
      byte[] bytes = new byte[8];

      for (int i = 7; i >= 0; i--) {
         bytes[i] = (byte)((int)(l & 255L));
         l >>= 8;
      }

      return bytes;
   }

   public synchronized void stop() {
      if (this.shuttingDown) {
         return;
      }

      this.shuttingDown = true;

      try {
         if (this.configManager != null) {
            this.configManager.saveAll();
         }
      } catch (Throwable e) {
         System.err.println("[OpenAugustus] Failed to save client data on shutdown");
         e.printStackTrace();
      }

      try {
         Discord.getInstance().stop();
      } catch (Throwable e) {
         e.printStackTrace();
      }

      MediaController.getInstance().close();

      try {
         if (Minecraft.getMinecraft() != null && Minecraft.getMinecraft().getSession() != null) {
            Minecraft.getMinecraft().getSession().updatePlayTime(false);
         }
      } catch (Throwable e) {
         e.printStackTrace();
      }
   }

   public String getName() {
      return name;
   }

   public String getVersion() {
      return version;
   }

   public String getAuthors() {
      return authors;
   }

   public String getUsername() {
      return this.username;
   }

   public void setUsername(String username) {
      this.username = username;
   }

   public boolean hasUsername() {
      return this.username != null && !this.username.isEmpty();
   }

   public int getClientColor() {
      return this.clientColor;
   }

   public void setClientColor(int n) {
      this.clientColor = n;
   }

   public ModuleManager getModuleManager() {
      return this.moduleManager;
   }

   public SettingManager getSettingManager() {
      return this.settingManager;
   }

   public CommandManager getCommandManager() {
      return this.commandManager;
   }

   public BackgroundShaderManager getBackgroundShaderManager() {
      return this.backgroundShaderManager;
   }

   public YawPitchHelper getYawPitchHelper() {
      return this.yawPitchHelper;
   }

   public ModuleRegistry getModuleRegistry() {
      return this.moduleRegistry;
   }

   public ClickGuiScreen getClickGui() {
      return this.clickGui;
   }

   public MouseWheelTracker getMouseWheelTracker() {
      return this.mouseWheelTracker;
   }

   public DiscordRpcManager getDiscordRpcManager() {
      return this.discordRpcManager;
   }

   public RotationController getRotationController() {
      return this.rotationController;
   }

   public TimeHelper getTimeHelper() {
      return this.timeHelper;
   }

   public ClientTabManager getClientTabManager() {
      return this.clientTabManager;
   }

   public ChangeLogLoader getChangeLogLoader() {
      return this.changeLogLoader;
   }

   public ProtectorManager getProtectorManager() {
      return this.protectorManager;
   }

   public ProxyEntry getProxy() {
      return this.proxy;
   }

   public synchronized void setProxy(ProxyEntry proxyEntry) {
      this.proxy = proxyEntry;
   }

   public SettingDescriptionManager getSettingDescriptionManager() {
      return this.settingDescriptionManager;
   }

   public SettingNameManager getSettingNameManager() {
      return this.settingNameManager;
   }

   public ConfigManager getConfigManager() {
      return this.configManager;
   }

   public EventWarmupDummyModule getEventWarmupDummyModule() {
      return this.eventWarmupDummyModule;
   }

   public void setEventWarmupDummyModule(EventWarmupDummyModule event) {
      this.eventWarmupDummyModule = event;
   }

   public boolean isConfigEditingEnabled() {
      return this.configEditingEnabled;
   }

   public void setConfigEditingEnabled(boolean flag) {
      this.configEditingEnabled = flag;
   }
}
