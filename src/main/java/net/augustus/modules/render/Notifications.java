package net.augustus.modules.render;

import java.awt.Color;
import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import net.augustus.Augustus;
import net.augustus.ClientManagers;
import net.augustus.clickgui.ClickGuiScreen;
import net.augustus.events.listeners.RenderListener;
import net.augustus.font.FontManager;
import net.augustus.modules.Categorys;
import net.augustus.modules.Module;
import net.augustus.render.RenderUtil;
import net.augustus.settings.ActionSetting;
import net.augustus.settings.BlurShadowSettings;
import net.augustus.settings.BooleanValue;
import net.augustus.settings.ColorSetting;
import net.augustus.settings.DoubleValue;
import net.augustus.settings.MultiOptionSetting;
import net.augustus.settings.StringValue;
import net.augustus.settings.TextInputSetting;
import net.augustus.settings.options.NotificationCategoryOption;
import net.augustus.ui.notification.ToggleNotification;
import net.augustus.ui.notifications.HudNotification;
import net.augustus.ui.notifications.NotificationLevel;
import net.augustus.ui.notifications.NotificationManager;
import net.augustus.utils.SystemTrayNotifier;
import net.augustus.utils.file.ClientFileUtil;
import net.augustus.utils.render.BlurShaderRenderer;
import net.augustus.utils.render.ColorUtil;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.RenderDevice;
import net.minecraft.client.settings.VideoSettings;
import net.minecraft.util.MathHelper;

public class Notifications extends Module implements RenderListener {
   private static final BlurShaderRenderer BLUR_RENDERER;
   private static final String[] COLOR_MODES = new String[]{"Client color", "Notification type", "Fade", "Blank"};
   public static final double LBNG_SIZE_MIN = 0.5;
   public static final double LBNG_SIZE_MAX = 2.0;
   public final StringValue mode;
   public final BooleanValue blur;
   public final BooleanValue lbngShadow;
   public final BooleanValue avoidDuplications;
   public final StringValue position;
   public final DoubleValue duplicateTime;
   public final DoubleValue showDuration;
   public final DoubleValue speed;
   public final StringValue groupColorMode;
   public final StringValue progressColorMode;
   public final MultiOptionSetting notificationTypes;
   public final ColorSetting lbngBackground;
   public final DoubleValue lbngRadius;
   public final DoubleValue lbngSize;
   public final ColorSetting lbngEnable;
   public final ColorSetting lbngDisable;
   public final ColorSetting lbngInfo;
   public final ColorSetting lbngTitle;
   public final ColorSetting lbngMessage;
   public final ColorSetting lbngKnob;
   public final TextInputSetting lbngEnabledText;
   public final TextInputSetting lbngDisabledText;
   public final StringValue lbngFont;
   public final ActionSetting openCustomFontFolder;
   public final StringValue modes;
   public final StringValue side;
   public final DoubleValue y;
   public final DoubleValue animationTime;
   public final DoubleValue animationDuration;
   public final ColorSetting color2;
   public final BlurShadowSettings blurShadowSettings;
   public final ArrayList<ToggleNotification> activeNotifications;

   public Notifications() {
       super("Notifications", "Benachrichtigungen", Color.WHITE, Categorys.RENDER);
      this.mode = (StringValue)((StringValue)new StringValue(this, "Mode", "Augustus", new String[]{"Augustus", "AugustusOld", "LBNG"}).withChangeListener(() -> this.onModeChanged()));
      this.blur = (BooleanValue)((BooleanValue)new BooleanValue(this, "Blur", true).withVisibility(this::isModernMode));
      this.lbngShadow = (BooleanValue)((BooleanValue)new BooleanValue(this, "Shadow", true).withVisibility(this::isLbngMode));
      this.avoidDuplications = (BooleanValue)((BooleanValue)new BooleanValue(this, "AvoidDuplications", true).withVisibility(this::isModernMode));
      this.position = (StringValue)((StringValue)new StringValue(this, "Position", "Bottom right", new String[]{"Top right", "Top left", "Bottom right", "Bottom left"}).withVisibility(this::isModernMode));
      this.duplicateTime = new DoubleValue(this, "DuplicateTime", 0.20000000298023224, 0.0, 1.0, 1).visibleWhen(this::isModernMode);
      this.showDuration = new DoubleValue(this, "ShowDuration", 2.5, 0.0, 10.0, 1).visibleWhen(this::isModernMode);
      this.speed = new DoubleValue(this, "Speed", 5.0, 1.0, 10.0, 0).visibleWhen(this::isModernMode);
      this.groupColorMode = (StringValue)((StringValue)new StringValue(this, "GroupColorMode", "Blank", COLOR_MODES).withVisibility(this::isAugustusMode));
      this.progressColorMode = (StringValue)((StringValue)new StringValue(this, "ProgressColorMode", "Notification type", COLOR_MODES).withVisibility(this::isAugustusMode));
      this.notificationTypes = (MultiOptionSetting)new MultiOptionSetting(this, "NotificationTypes", NotificationCategoryOption.values()).withVisibility(this::isModernMode);
      this.lbngBackground = (ColorSetting)new ColorSetting(this, "LBNG Background", new Color(0, 0, 0, 173)).withVisibility(this::isLbngMode);
      this.lbngRadius = new DoubleValue(this, "LBNG Radius", 2.5, 0.0, 15.0, 1).visibleWhen(this::isLbngMode);
      this.lbngSize = new DoubleValue(this, "LBNG Size", 1.0, LBNG_SIZE_MIN, LBNG_SIZE_MAX, 2).visibleWhen(this::isLbngMode);
      this.lbngEnabledText = (TextInputSetting)new TextInputSetting(this, "EnabledText", "Enabled").withVisibility(this::isLbngMode);
      this.lbngDisabledText = (TextInputSetting)new TextInputSetting(this, "DisabledText", "Disabled").withVisibility(this::isLbngMode);
      StringValue lbngFontSetting = new StringValue(this, "LBNG Font", "Minecraft", FontManager.getFontOptions());
      lbngFontSetting.withVisibility(this::isLbngMode);
      lbngFontSetting.withChangeListener(() -> this.onLbngFontChanged());
      this.lbngFont = lbngFontSetting;
      ActionSetting openFontFolderSetting = new ActionSetting(this, "Open custom font folder", () -> openCustomFontsFolder());
      openFontFolderSetting.withVisibility(this::isLbngMode);
      this.openCustomFontFolder = openFontFolderSetting;
      this.lbngEnable = (ColorSetting)new ColorSetting(this, "LBNG Enable", new Color(0x4DAC68)).withVisibility(this::isLbngMode);
      this.lbngDisable = (ColorSetting)new ColorSetting(this, "LBNG Disable", new Color(0xFC4130)).withVisibility(this::isLbngMode);
      this.lbngInfo = (ColorSetting)new ColorSetting(this, "LBNG Info", new Color(0x4677FF)).withVisibility(this::isLbngMode);
      this.lbngTitle = (ColorSetting)new ColorSetting(this, "LBNG Title", Color.WHITE).withVisibility(this::isLbngMode);
      this.lbngMessage = (ColorSetting)new ColorSetting(this, "LBNG Message", new Color(0xD3D3D3)).withVisibility(this::isLbngMode);
      this.lbngKnob = (ColorSetting)new ColorSetting(this, "LBNG Knob", Color.WHITE).withVisibility(this::isLbngMode);
      this.modes = (StringValue)((StringValue)new StringValue(this, "OldMode", "Windows", new String[]{"Windows", "Basic"}).withVisibility(this::isAugustusOldMode));
      BlurShadowSettings shadowSettings = new BlurShadowSettings(this, "Old", null).withCustomShadowColor(Color.black);
      shadowSettings.withDisplayNamePrefix("");
      shadowSettings.withVisibility(this::isAugustusOldMode);
      this.blurShadowSettings = shadowSettings;
      this.side = (StringValue)((StringValue)new StringValue(this, "Side", "Right", new String[]{"Left", "Right"}).withVisibility(this::isOldBasicMode));
      this.y = new DoubleValue(this, "Y", 100.0, 0.0, 100.0, 2).visibleWhen(this::isOldBasicMode);
      this.animationTime = new DoubleValue(this, "AnimationTime", 400.0, 0.0, 1000.0, 0).visibleWhen(this::isOldBasicMode);
      this.animationDuration = new DoubleValue(this, "AnimationDuration", 2000.0, 0.0, 5000.0, 0).visibleWhen(this::isOldBasicMode);
      this.color2 = (ColorSetting)new ColorSetting(this, "Color", Augustus.getInstance().getClientColor()).withVisibility(this::isOldBasicMode);
      this.activeNotifications = new ArrayList<>();
      this.refreshLbngFontOptions();
      this.setToggled(true, false);
   }

   public void onEnable() {
      this.refreshLbngFontOptions();
   }

   public void onDisable() {
   }

   public void updateEventSubscriptions() {
      this.toggleEventSubscription((byte)32, 2147483647);
   }

   public boolean isAugustusMode() {
      return "Augustus".equals(this.mode.getSelectedValue());
   }

   public boolean isAugustusOldMode() {
      return "AugustusOld".equals(this.mode.getSelectedValue());
   }

   public boolean isLbngMode() {
      return "LBNG".equals(this.mode.getSelectedValue());
   }

   public float getLbngScale() {
      double value = this.lbngSize != null ? this.lbngSize.getValue() : 1.0;
      if (Double.isNaN(value) || Double.isInfinite(value)) {
         return 1.0F;
      }

      return (float)Math.max(LBNG_SIZE_MIN, Math.min(LBNG_SIZE_MAX, value));
   }

   public boolean isModernMode() {
      return this.isAugustusMode() || this.isLbngMode();
   }

   public boolean isAugustusActive() {
      return this.isToggled() && this.isModernMode();
   }

   public boolean isAugustusOldActive() {
      return this.isToggled() && this.isAugustusOldMode();
   }

   private boolean isOldBasicMode() {
      return this.isAugustusOldMode() && "Basic".equals(this.modes.getSelectedValue());
   }

   private void onModeChanged() {
      if (this.activeNotifications != null) {
         this.activeNotifications.clear();
      }

      NotificationManager.clearNotifications();
      if (this.isLbngMode()) {
         this.refreshLbngFontOptions();
      }
   }

   private void onLbngFontChanged() {
   }

   private void refreshLbngFontOptions() {
      FontManager.reloadCustomFonts();
      HashSet<String> names = new HashSet<>(Arrays.asList(FontManager.getFontOptions()));
      names.addAll(FontManager.customDynamicFonts.keySet());
      ArrayList<String> sorted = new ArrayList<>(names);
      Collections.sort(sorted);
      this.lbngFont.setOptions(sorted.toArray(new String[0]));
   }

   private static void openCustomFontsFolder() {
      ClientFileUtil.openFolder(FontManager.CLIENT_DATA_DIR + File.separator + "fonts");
   }

   public void pushModuleToggleNotification(Module module) {
      if (!this.isToggled()) {
         return;
      }

      if (this.isAugustusOldMode()) {
         this.pushOldModuleToggleNotification(module);
         return;
      }

      if (module instanceof ClickGui) {
         return;
      }

      if (this.isLbngMode()) {
         if (NotificationCategoryOption.MODULE_TOGGLES.isSelected()) {
            String title = module.isToggled() ? this.getLbngEnabledText() : this.getLbngDisabledText();
            NotificationManager.pushNotification(title, module.getName2(), module.isToggled() ? NotificationLevel.ENABLED : NotificationLevel.DISABLED);
         }
         return;
      }

      if (NotificationCategoryOption.MODULE_TOGGLES.isSelected()) {
         String str = module.isToggled() ? "§aenabled" : "§cdisabled";
         NotificationManager.pushNotification(module.getName2(), str, NotificationLevel.INFO);
      }
   }

   public String getLbngEnabledText() {
      return this.normalizeLbngToggleText(this.lbngEnabledText.getValue(), "Enabled", "开启");
   }

   public String getLbngDisabledText() {
      return this.normalizeLbngToggleText(this.lbngDisabledText.getValue(), "Disabled", "关闭");
   }

   private String normalizeLbngToggleText(String value, String fallback, String legacyChinese) {
      if (value == null) {
         return fallback;
      }

      String trimmed = value.trim();
      if (trimmed.isEmpty() || legacyChinese.equals(trimmed)) {
         return fallback;
      }

      return value;
   }

   private void migrateLbngToggleTexts() {
      String enabled = this.lbngEnabledText.getValue();
      if (enabled != null && "开启".equals(enabled.trim())) {
         this.lbngEnabledText.setValue("Enabled");
      }

      String disabled = this.lbngDisabledText.getValue();
      if (disabled != null && "关闭".equals(disabled.trim())) {
         this.lbngDisabledText.setValue("Disabled");
      }
   }

   private void pushOldModuleToggleNotification(Module module) {
      switch (this.modes.getSelectedValue()) {
         case "Windows":
            String title = "Module (" + module.getName2() + ") Notification";
            String state = module.isToggled() ? "on" : "off";
            SystemTrayNotifier.displayNotification(title, module.getName2() + " toggled " + state);
            break;
         case "Basic":
            if (!(mc.currentScreen instanceof ClickGuiScreen)) {
               String text = module.getName2() + " toggled ";
               int x;
               if (this.side.getSelectedValue().equalsIgnoreCase("Right")) {
                  x = mc.getFramebuffer().framebufferWidth - (int)(FontManager.esp32.getStringWidth(text) + 10.0F);
               } else {
                  x = 0;
               }

               int y = (int)((double)(mc.getFramebuffer().framebufferHeight - 60) * (this.y.getValue() / 100.0));
               int width = (int)(FontManager.esp32.getStringWidth(text) + 10.0F);
               int animTime = (int)this.animationTime.getValue();
               int duration = (int)this.animationDuration.getValue();
               this.activeNotifications.add(0, new ToggleNotification(x, y, width, 60, module, animTime, duration, this.color2.getColorInt((byte)0)));
            }
      }
   }

   public void renderOldNotifications(float f) {
      if (!this.isAugustusOldActive()) {
         return;
      }

      boolean flag = false;

      for (ToggleNotification toggleNotification : this.activeNotifications) {
         if (flag) {
            this.activeNotifications.remove(toggleNotification);
         }

         if (Math.abs(System.currentTimeMillis() - toggleNotification.getCreatedTime()) > (long)toggleNotification.getDisplayDuration()) {
            this.activeNotifications.remove(toggleNotification);
         } else {
            toggleNotification.render(f, this.blurShadowSettings);
            flag = true;
         }
      }
   }

   public void onRender(float f, ScaledResolution sr) {
      if (this.isToggled() && this.isLbngMode()) {
         this.migrateLbngToggleTexts();
      }
      if (this.isModernMode()) {
         this.renderNotifications(false);
      }

      RenderUtil.resetGlColorState();
   }

   public void renderNotifications(boolean flag) {
      if (!this.isAugustusActive()) {
         return;
      }

      if (!NotificationManager.isEmpty()) {
         NotificationManager.updateNotifications();
         if (this.isLbngMode()) {
            HudNotification.ensureLbngFonts();
         }
         if (this.blur.getValue() && !VideoSettings.current().ofFastRender && !RenderDevice.isAntialiasing() && !VideoSettings.isAnisotropicFiltering()) {
            BLUR_RENDERER.beginMaskCapture(true, flag);
            NotificationManager.renderNotifications(false);
            BLUR_RENDERER.endMaskCapture();
            BLUR_RENDERER.renderBlurPass(flag, (int)ClientManagers.moduleManager.blur.sigma.getValue());
         }

         NotificationManager.renderNotifications(true);
      }
   }

   public int resolveNotificationColor(HudNotification hudNotification, String str) {
      switch (str) {
         case "Client color":
            return Augustus.getInstance().getClientColor();
         case "Notification type":
            return hudNotification.getLevel().getColor().getRGB();
         case "Fade":
            long time = hudNotification.elapsedTimer.getTime();
            return ColorUtil.blendColors(Color.RED, Color.GREEN, (double)(1.0F - MathHelper.clamp_float((float)time / (float)hudNotification.getTotalDuration(), 0.0F, 1.0F)));
         default:
            return Color.GRAY.getRGB();
      }
   }

   static {
      BLUR_RENDERER = new BlurShaderRenderer();
   }
}