package net.augustus.clickgui;

import net.augustus.Augustus;
import net.augustus.ClientManagers;
import net.augustus.config.ClipboardConfigCodec;
import net.augustus.config.ConfigManager;
import net.augustus.config.JsonConfigFile;
import net.augustus.events.listeners.ClickGuiListener;
import net.augustus.font.CustomFontUtil;
import net.augustus.font.FontManager;
import net.augustus.render.RenderUtil;
import net.augustus.render.WindowFadeRenderer;
import net.augustus.settings.BooleanValue;
import net.augustus.settings.DoubleValue;
import net.augustus.settings.DynamicSettingList;
import net.augustus.settings.KeybindSetting;
import net.augustus.settings.MultiModeSetting;
import net.augustus.settings.MultiOptionSetting;
import net.augustus.settings.NamedOptionSetting;
import net.augustus.settings.EnumSettingOption;
import net.augustus.settings.RangeSetting;
import net.augustus.settings.SelectableOption;
import net.augustus.settings.Setting;
import net.augustus.settings.SettingChangeListener;
import net.augustus.settings.SettingVisibilityRegistry;
import net.augustus.settings.StringValue;
import net.augustus.settings.TextInputSetting;
import net.augustus.settings.property.StringProperty;
import net.augustus.ui.UiIconResources;
import net.augustus.ui.widgets.SmoothScrollBar;
import net.augustus.utils.ChatUtil;
import net.augustus.utils.audio.ClientSounds;
import net.augustus.utils.input.KeyboardInputUtil;
import net.augustus.utils.render.BlurShadowManager;
import net.augustus.utils.render.ColorUtil;
import net.augustus.utils.shader.RoundRectShader;
import java.awt.Color;
import java.awt.Toolkit;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.StringSelection;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Locale;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.augustus.modules.Categorys;
import net.augustus.modules.Module;
import net.augustus.modules.ModuleManager;
import net.augustus.modules.misc.ClientAntiCheat;
import net.augustus.modules.render.ClickGui;
import net.augustus.modules.RotationModule;
import net.augustus.modules.EntityRotationModule;
import net.augustus.settings.SettingGroup;
import net.augustus.settings.SettingNameManager;
import net.augustus.utils.TimeHelper;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.GL11;

public class MainClickGuiWindow extends ClickGuiWindow {
   public int tooltipX;
   public int tooltipY;
   private CategoryTabButton contextMenuCategory;
   private boolean hoveringModuleContextMenu;
   private final StringProperty selectedModule2;
   private boolean hoveringCategoryContextMenu;
   private CategoryTabButton selectedCategory2;
   private final TimeHelper timeHelper;
   private CustomFontUtil moduleFont;
   public SettingGroup contextMenuSetting;
   private ModuleSettingsPanel settingsPanel;
   private Module hoveredModule;
   private int moduleScrollOffset;
   private Module contextMenuModule;
   public Module selectedModule;
   private final ArrayList categoryTabs;
   public int contextMenuY;
   public int contextMenuX;
   private static final Queue PENDING_SETTING_LISTENERS = new ConcurrentLinkedQueue();
   private static final int SEARCH_WIDTH = 212;
   private static final int SEARCH_HEIGHT = 22;
   private static final int SEARCH_TOGGLE_WIDTH = 96;
   private static final int SEARCH_GAP = 6;
   /** Scope of the search: every category (global) or only the selected tab. Kept for the session. */
   public static boolean globalSearch = true;
   private final SearchField searchField;
   private String lastSearchText;
   private int categoryScrollOffset;
   private SmoothScrollBar categoryScrollBar;
   private final StringProperty selectedCategory;
   private SmoothScrollBar moduleScrollBar;
   private static final int NEW_TOP_HEIGHT = 52;
   private static final int NEW_SIDEBAR_WIDTH = 232;
   private static final int NEW_MODULE_ROW_HEIGHT = 34;
   private static final int NEW_ROW_HEIGHT = 38;
   private static final int NEW_DOUBLE_EDITOR_WIDTH = 62;
   private static final int HIT_CATEGORY = 1;
   private static final int HIT_CONFIGS_TAB = 2;
   private static final int HIT_MODULE = 3;
   private static final int HIT_MODULE_SWITCH = 4;
   private static final int HIT_KEYBIND = 5;
   private static final int HIT_MORE = 6;
   private static final int HIT_BOOLEAN = 7;
   private static final int HIT_GROUP = 8;
   private static final int HIT_DOUBLE = 9;
   private static final int HIT_STRING = 10;
   private static final int HIT_FALLBACK = 11;
   private static final int HIT_MENU_SHOW = 12;
   private static final int HIT_MENU_SOUND = 13;
   private static final int HIT_MENU_HOLD = 14;
   private static final int HIT_MENU_LOAD = 15;
   private static final int HIT_MENU_RESET = 16;
   private static final int HIT_SEARCH = 17;
   private static final int HIT_MINIMIZE = 18;
   private static final int HIT_MAXIMIZE = 19;
   private static final int HIT_CLOSE = 20;
   private static final int HIT_SEARCH_CLEAR = 21;
   private static final int HIT_CONFIG_LOAD = 22;
   private static final int HIT_CONFIG_SAVE = 23;
   private static final int HIT_DOUBLE_VALUE = 24;
   private static final int HIT_MULTI_OPTION = 25;
   private static final int HIT_MULTI_TOGGLE = 26;
   private static final int HIT_NAMED_OPTION = 27;
   private static final int HIT_NAMED_TOGGLE = 28;
   private static final int HIT_TEXT_INPUT = 29;
   private static final int HIT_DYNAMIC_ADD = 30;
   private static final int HIT_DYNAMIC_REMOVE = 31;
   private static final int HIT_KEYBIND_SETTING = 32;
   private final ArrayList newHitTargets = new ArrayList();
   private final ArrayList newSettingRows = new ArrayList();
   private final Map<DoubleValue, RangeSetting> newRangeSettingOwners = new HashMap<>();
   private final SmoothScrollBar newModuleScrollBar = new SmoothScrollBar();
   private final SmoothScrollBar newSettingsScrollBar = new SmoothScrollBar();
   private int newModuleScrollOffset;
   private int newSettingsScrollOffset;
   private boolean newConfigsSelected;
   private boolean newMoreMenuOpen;
   private Module newMenuModule;
   private DoubleValue newDraggingDouble;
   private DoubleValue newEditingDouble;
   private String newEditingDoubleText = "";
   private int newEditingDoubleCaret;
   private int newEditingDoubleSelectionAnchor;
   private long newEditingDoubleEditTime;
   private float newEditingDoubleScroll;
   private TextInputSetting newEditingTextSetting;
   private String newEditingText = "";
   private int newEditingTextCaret;
   private int newEditingTextSelectionAnchor;
   private long newEditingTextEditTime;
   private float newEditingTextScroll;
   private KeybindSetting newListeningKeybind;
   private DoubleValue newLastDoubleValueClick;
   private long newLastDoubleValueClickTime;
   private int newDraggingTrackX;
   private int newDraggingTrackW;
   private Setting newActiveSetting;
   private Setting newHoverDescription;
   private String newHoverDescriptionText = "";
   private int newPopupX;
   private int newPopupY;
   private int newPopupWidth;
   private int newPopupHeight;
   private int newLastLocalMouseX;
   private int newLastLocalMouseY;
   private static final ResourceLocation NEW_CLIENT_LOGO = new ResourceLocation("augustus", "pictures/logo.png");
   private final HashMap newSwitchAnimations = new HashMap();
   private final HashMap newGroupAnimations = new HashMap();
   private final HashMap newStringExpanded = new HashMap();
   private final HashMap newMultiExpanded = new HashMap();
   private final HashMap newHoverAnimations = new HashMap();
   private final HashMap newSliderAnimations = new HashMap();
   private final HashMap newPillGrids = new HashMap();
   private long newLastFrameNanos;
   private float newFrameDelta = 0.016F;
   private float newTabIndicatorX = Float.NaN;
   private float newTabIndicatorW = 0.0F;
   private float newTabIndicatorAlpha = 0.0F;
   private float newSelectedRowY = Float.NaN;
   private float newSelectedRowAlpha = 0.0F;
   private float newPanelProgress = 1.0F;
   private int newPanelVersion;
   private int newLastPanelVersion = -1;
   private float newPopupProgress = 0.0F;

   private float animateNew(Map map, Object key, float target, float speed) {
      Float previous = (Float)map.get(key);
      float current = previous == null ? target : previous;
      float factor = (float)(1.0 - Math.exp(-(double)(speed * this.newFrameDelta)));
      current += (target - current) * factor;
      if (Math.abs(current - target) < 0.0015F) {
         current = target;
      }

      map.put(key, current);
      return current;
   }

   private static float newClamp01(float value) {
      return Math.max(0.0F, Math.min(1.0F, value));
   }

   private static float newEaseOutCubic(float value) {
      value = newClamp01(value);
      float inverted = 1.0F - value;
      return 1.0F - inverted * inverted * inverted;
   }

   private static float newEvaluateGroupAnimation(NewGroupAnimation animation, long now) {
      if (animation.durationNanos <= 0L) {
         return animation.to;
      }

      float progress = newClamp01((float)(now - animation.startNanos) / (float)animation.durationNanos);
      float eased = progress * progress * (3.0F - 2.0F * progress);
      return animation.from + (animation.to - animation.from) * eased;
   }

   private float animateGroupExpansion(SettingGroup group) {
      return this.animateExpandable(group, group.isExpanded());
   }

   private float animateStringExpansion(StringValue setting) {
      return this.animateExpandable(setting, this.isNewStringExpanded(setting));
   }

   private float animateMultiExpansion(Setting setting) {
      return this.animateExpandable(setting, this.isNewMultiExpanded(setting));
   }

   private float animateNamedExpansion(NamedOptionSetting setting) {
      return this.animateExpandable(setting, this.isNewNamedExpanded(setting));
   }

   private boolean isNewNamedExpanded(NamedOptionSetting setting) {
      return Boolean.TRUE.equals(this.newStringExpanded.get(setting));
   }

   private void toggleNewNamedExpanded(NamedOptionSetting setting) {
      this.newStringExpanded.put(setting, !this.isNewNamedExpanded(setting));
   }

   private boolean isNewStringExpanded(StringValue setting) {
      return Boolean.TRUE.equals(this.newStringExpanded.get(setting));
   }

   private void toggleNewStringExpanded(StringValue setting) {
      this.newStringExpanded.put(setting, !this.isNewStringExpanded(setting));
   }

   private boolean isNewMultiExpanded(Setting setting) {
      return Boolean.TRUE.equals(this.newMultiExpanded.get(setting));
   }

   private void toggleNewMultiExpanded(Setting setting) {
      this.newMultiExpanded.put(setting, !this.isNewMultiExpanded(setting));
   }

   private float animateExpandable(Object key, boolean expanded) {
      float target = expanded ? 1.0F : 0.0F;
      if (!ClientManagers.moduleManager.clickGui.animation.getValue()) {
         this.newGroupAnimations.remove(key);
         return target;
      }

      long now = System.nanoTime();
      NewGroupAnimation animation = (NewGroupAnimation)this.newGroupAnimations.get(key);
      if (animation == null) {
         this.newGroupAnimations.put(key, new NewGroupAnimation(target, now));
         return target;
      }

      if (animation.to != target) {
         float current = newEvaluateGroupAnimation(animation, now);
         float remaining = Math.abs(target - current);
         animation.from = current;
         animation.to = target;
         animation.startNanos = now;
         animation.durationNanos = Math.max(80000000L, (long)(3.0E8 * Math.max(0.35, remaining)));
      }

      return newEvaluateGroupAnimation(animation, now);
   }

   private static int newColorMix(int from, int to, float amount) {
      amount = newClamp01(amount);
      int fromA = from >>> 24 & 0xFF;
      int fromR = from >> 16 & 0xFF;
      int fromG = from >> 8 & 0xFF;
      int fromB = from & 0xFF;
      int toA = to >>> 24 & 0xFF;
      int toR = to >> 16 & 0xFF;
      int toG = to >> 8 & 0xFF;
      int toB = to & 0xFF;
      int a = Math.round((float)fromA + (float)(toA - fromA) * amount);
      int r = Math.round((float)fromR + (float)(toR - fromR) * amount);
      int g = Math.round((float)fromG + (float)(toG - fromG) * amount);
      int b = Math.round((float)fromB + (float)(toB - fromB) * amount);
      return (a & 0xFF) << 24 | (r & 0xFF) << 16 | (g & 0xFF) << 8 | b & 0xFF;
   }

   private static int newWithAlpha(int color, float alpha) {
      int a = color >>> 24 & 0xFF;
      int newAlpha = Math.max(0, Math.min(255, Math.round((float)a * newClamp01(alpha))));
      if (newAlpha <= 0) {
         return 0;
      }

      return newAlpha << 24 | color & 0xFFFFFF;
   }

   private static int newOpaque(int color) {
      return color | 0xFF000000;
   }

   private static int newBackgroundColor() {
      return ClientManagers.moduleManager.clickGui.backgroundColor.getColorInt((byte)0);
   }

   private static int newHeaderColor() {
      return ClientManagers.moduleManager.clickGui.headerColor.getColorInt((byte)0);
   }

   private static int newTextColor() {
      return ClientManagers.moduleManager.clickGui.textColor.getColorInt((byte)0);
   }

   private static int newAccentColor() {
      return ClientManagers.moduleManager.clickGui.hoverTextColor.getColorInt((byte)0);
   }

   private static int newEnabledColor() {
      return ClientManagers.moduleManager.clickGui.enabledColor.getColorInt((byte)0);
   }

   private static int newDisabledColor() {
      return ClientManagers.moduleManager.clickGui.disabledColor.getColorInt((byte)0);
   }

   private static int newOutlineColor() {
      return ClientManagers.moduleManager.clickGui.outlineColor.getColorInt((byte)0);
   }

   private static int newAccentBrightColor() {
      return newColorMix(newAccentColor(), 0xFFFFFFFF, 0.24F);
   }

   private static int newMutedTextColor() {
      return newWithAlpha(newTextColor(), 0.62F);
   }

   private static int newDimTextColor() {
      return newWithAlpha(newTextColor(), 0.86F);
   }

   private static int newSurfaceColor() {
      return newColorMix(newOpaque(newHeaderColor()), 0xFFFFFFFF, 0.035F);
   }

   private static int newSurfaceHoverColor() {
      return newColorMix(newSurfaceColor(), 0xFFFFFFFF, 0.085F);
   }

   private static int newInputColor() {
      return newColorMix(newOpaque(newHeaderColor()), 0xFF000000, 0.26F);
   }

   private static int newBorderColor() {
      return newColorMix(newOpaque(newHeaderColor()), 0xFFFFFFFF, 0.12F);
   }

   private static int newLineColor() {
      return newWithAlpha(newColorMix(newOpaque(newHeaderColor()), 0xFFFFFFFF, 0.10F), 0.55F);
   }

   private static int newSelectedSurfaceColor() {
      return newColorMix(newOpaque(newHeaderColor()), newAccentColor(), 0.18F);
   }

   private static int newOutlineBorderColor() {
      return newWithAlpha(newColorMix(newOpaque(newOutlineColor()), 0xFFFFFFFF, 0.22F), 0.85F);
   }

   private static final class NewHitTarget {
      final int kind;
      final int x1;
      int y1;
      final int x2;
      int y2;
      final int auxX;
      final int auxW;
      final Object target;
      final String text;

      NewHitTarget(int kind, int x1, int y1, int x2, int y2, Object target) {
         this(kind, x1, y1, x2, y2, target, null, 0, 0);
      }

      NewHitTarget(int kind, int x1, int y1, int x2, int y2, Object target, String text) {
         this(kind, x1, y1, x2, y2, target, text, 0, 0);
      }

      NewHitTarget(int kind, int x1, int y1, int x2, int y2, Object target, String text, int auxX, int auxW) {
         this.kind = kind;
         this.x1 = x1;
         this.y1 = y1;
         this.x2 = x2;
         this.y2 = y2;
         this.target = target;
         this.text = text;
         this.auxX = auxX;
         this.auxW = auxW;
      }

      boolean isHovered(int mouseX, int mouseY) {
         return mouseX >= this.x1 && mouseY >= this.y1 && mouseX < this.x2 && mouseY < this.y2;
      }
   }

   private static final class NewGroupAnimation {
      float from;
      float to;
      long startNanos;
      long durationNanos;

      NewGroupAnimation(float value, long now) {
         this.from = value;
         this.to = value;
         this.startNanos = now;
         this.durationNanos = 1L;
      }
   }

   private static final class NewPillGrid {
      int contentWidth;
      Object sourceRef;
      String languageKey = "";
      int visibilitySignature;
      int count;
      String[] labels;
      String[] hitTexts;
      int[] sourceIndices;
      int[] widths;
      int[] textWidths;
      int[] xs;
      int[] ys;
      int[] textColors;
      float[] hoverValues;
      float[] selectionValues;
      int height;
   }

   private static final class NewSettingRow {
      final Setting setting;
      final int indent;
      final int height;
      final int depth;
      final float groupExpansion;
      final boolean panelHeader;
      final boolean panelOptions;
      DynamicSettingList listOwner;
      int entryIndex = -1;
      int y;
      int clipTop = -1;
      int clipBottom = Integer.MAX_VALUE;

      NewSettingRow(Setting setting, int indent, int height, float groupExpansion) {
         this(setting, indent, height, groupExpansion, false, false);
      }

      NewSettingRow(Setting setting, int indent, int height, float groupExpansion, boolean panelHeader, boolean panelOptions) {
         this.setting = setting;
         this.indent = indent;
         this.height = Math.max(1, height);
         this.depth = Math.max(0, indent / 16);
         this.groupExpansion = newClamp01(groupExpansion);
         this.panelHeader = panelHeader;
         this.panelOptions = panelOptions;
      }
   }

   private void handleCategoryContextMenuClick(int n, int n2) {
      if (this.contextMenuCategory != null) {
         if (Augustus.getInstance().isConfigEditingEnabled()) {
            if (RenderUtil.isHovered((float)this.contextMenuX, (float)this.contextMenuY, 130.0F, 19.0F, n, n2)) {
               Categorys categorys = this.contextMenuCategory.getCategorys();
               if (!ClipboardConfigCodec.importCategory(categorys)) {
                  ClientSounds.playSound(ClientSounds.AUGUSTUS_TEXTURE6);
                  ChatUtil.sendChat3("Failed to import " + categorys.name() + " to clipboard");
               }
            } else if (RenderUtil.isHovered((float)this.contextMenuX, (float)(this.contextMenuY + 21), 130.0F, 19.0F, n, n2)) {
               if (!ClipboardConfigCodec.exportCategory(this.contextMenuCategory.getCategorys())) {
                  ClientSounds.playSound(ClientSounds.AUGUSTUS_TEXTURE6);
                  ChatUtil.sendChat3("Failed to export " + this.contextMenuCategory.getCategorys().name() + " to clipboard");
               }
            } else if (RenderUtil.isHovered((float)this.contextMenuX, (float)(this.contextMenuY + 40), 130.0F, 19.0F, n, n2) && this.selectedCategory2 != null) {
               int n3 = 0;
               List modulesByCategory = ClientManagers.moduleManager.getModulesByCategory(this.selectedCategory2.getCategorys());

               for (Module module : (Iterable<Module>)(modulesByCategory)) {
                  n3 += module.isLoadFromConfig() ? 1 : 0;
               }

               boolean flag3 = (double)n3 / (double)modulesByCategory.size() < 0.5;

               for (Module module2 : (Iterable<Module>)(modulesByCategory)) {
                  module2.setLoadFromConfig(flag3);
               }
            } else if (RenderUtil.isHovered((float)this.contextMenuX, (float)(this.contextMenuY + 59), 130.0F, 19.0F, n, n2) && this.selectedCategory2 != null) {
               int n4 = 0;
               List modulesByCategory2 = ClientManagers.moduleManager.getModulesByCategory(this.selectedCategory2.getCategorys());

               for (Module module3 : (Iterable<Module>)(modulesByCategory2)) {
                  n4 += module3.isShownInArrayList() ? 1 : 0;
               }

               boolean flag4 = (double)n4 / (double)modulesByCategory2.size() < 0.5;

               for (Module module4 : (Iterable<Module>)(modulesByCategory2)) {
                  module4.setShowInArrayList(flag4);
               }
            }

            return;
         }

         Augustus.getInstance().getClass();
      }
   }

   public static void enqueueSettingChangeListener(SettingChangeListener listener) {
      PENDING_SETTING_LISTENERS.add(listener);
   }

   @Override
   public void drawWindow(int n, int n2, float f) {
      if (this.isRendered()) {
         SettingVisibilityRegistry.registerAll();
         ClickGuiListener.onClickGui4();

         for (Module module : (Iterable<Module>)(ClientManagers.moduleManager.getModules())) {
            if (module instanceof RotationModule) {
               ((RotationModule)module).initVisibilityConditions();
            } else if (module instanceof EntityRotationModule) {
               ((EntityRotationModule)module).initVisibilityConditions();
            }
         }

         if (ClientManagers.moduleManager.clickGui.isNewGuiMode()) {
            this.drawNewGuiWindow(n, n2, f);
            return;
         }

         super.drawWindow(n, n2, f);
         ScaledResolution sr = new ScaledResolution(mc);
         GL11.glPushMatrix();
         GL11.glScaled(1.0 / (double)sr.getScaleFactor(), 1.0 / (double)sr.getScaleFactor(), 1.0);
         n *= sr.getScaleFactor();
         n2 *= sr.getScaleFactor();
         GL11.glPushMatrix();
         n -= this.getX();
         n2 -= this.getY();
         GL11.glTranslatef((float)this.getX(), (float)this.getY(), 0.0F);
         GL11.glEnable(3089);
         RenderUtil.scissorRectScaled(
            (float)this.getX(),
            (float)this.getY(),
            (float)(this.getX() + this.getWidth() - 150),
            (float)(this.getY() + this.getHeight()),
            1.0
         );
         if (!ClickGuiScreen.configEditable || ClickGuiScreen.protectedConfigCreator) {
            this.moduleFont.drawString(SettingNameManager.translate("config protected but feel free to edit :)"), 120.0, 6.0, Color.GREEN.getRGB());
         }

         int colorInt = ClientManagers.moduleManager.clickGui.headerColor.getColorInt((byte)0);
         int colorInt2 = ClientManagers.moduleManager.clickGui.textColor.getColorInt((byte)0);
         GL11.glDisable(3089);
         RenderUtil.drawLine2(200, 90, this.getWidth(), 90, 3.0F, colorInt);
         RenderUtil.drawLine2(200, 30, 200, this.getHeight(), 3.0F, colorInt);
         this.drawClassicOutline();
         GL11.glEnable(3089);
         RenderUtil.scissorRectScaled(
            (float)this.getX(),
            (float)this.getY(),
            (float)(this.getX() + this.getWidth()),
            (float)(this.getY() + this.getHeight()),
            1.0
         );
         RenderUtil.scissorRectScaled(
            (float)(this.getX() + 210),
            (float)(this.getY() + 30),
            (float)(this.getX() + this.getWidth() - this.cornerRadius),
            (float)(this.getY() + 90),
            1.0
         );
         int n3 = 0;
         this.hoveringModuleContextMenu = this.contextMenuModule != null && RenderUtil.isHovered((float)this.contextMenuX, (float)this.contextMenuY, 130.0F, 59.0F, n, n2);
         this.hoveringCategoryContextMenu = this.contextMenuCategory != null && RenderUtil.isHovered((float)this.contextMenuX, (float)this.contextMenuY, 130.0F, 78.0F, n, n2);

         for (CategoryTabButton categoryTabButton : (Iterable<CategoryTabButton>)(this.categoryTabs)) {
            categoryTabButton.drawTab(n, n2, 220 + n3 + this.categoryScrollOffset, (byte)50, this.hoveringModuleContextMenu);
            n3 += categoryTabButton.getTextWidth() + 30;
         }

         RenderUtil.drawLine2(
            this.selectedCategory2.getX(), this.selectedCategory2.bottom - this.selectedCategory2.getPaddingY(), this.selectedCategory2.right - this.selectedCategory2.getPaddingX(), this.selectedCategory2.bottom - this.selectedCategory2.getPaddingY(), 2.0F, colorInt2
         );
         SmoothScrollBar categoryScrollBar2 = this.categoryScrollBar;
         int n6 = this.getWidth() - this.cornerRadius;
         int n7 = 220 - this.categoryScrollOffset;
         int n8 = ((CategoryTabButton)this.categoryTabs.get(this.categoryTabs.size() - 1)).right - 220;
         categoryScrollBar2.drawHorizontalBar((short)220, (byte)75, n6, (byte)85, n7, n8, colorInt);
         SmoothScrollBar categoryScrollBar3 = this.categoryScrollBar;
         int n12 = ((CategoryTabButton)this.categoryTabs.get(this.categoryTabs.size() - 1)).right - 220;
         int n13 = this.getWidth() - this.cornerRadius;
         n8 = this.categoryScrollOffset;
         int n14 = this.getWidth() - this.cornerRadius - 220;
         this.categoryScrollOffset = categoryScrollBar3.updateScrollOffset(n12, (short)220, n13, n8, (short)220, (byte)35, n14, (byte)50, n, n2);
         RenderUtil.scissorRectScaled(
            (float)this.getX(),
            (float)(this.getY() + 30),
            (float)(this.getX() + 195),
            (float)(this.getY() + this.getHeight() - this.cornerRadius),
            1.0
         );
         int n19 = 0;
         List<Module> visibleModules = this.getVisibleModules();

         for (Module module2 : visibleModules) {
            if (!module2.isHiddenInGui()) {
               n7 = 40 + n19 + this.moduleScrollOffset;
               boolean flag2 = this.hoveringModuleContextMenu;
               CustomFontUtil moduleFont4 = this.moduleFont;
               module2.renderInClickGui(n, n2, (byte)20, n7, this.selectedModule, moduleFont4, flag2);
               n19 += (int)this.moduleFont.getFontHeight() + 5;
               if (!module2.equals(this.selectedModule)) {
                  module2.setBindingKey(false);
               }
            }
         }

         if (visibleModules.isEmpty()) {
            this.moduleFont.drawString("No module found", 20.0, 40.0, ColorUtil.applyAlphaMask(colorInt2, 150));
         }

         categoryScrollBar2 = this.moduleScrollBar;
         n13 = this.getHeight() - this.cornerRadius;
         categoryScrollBar2.drawVerticalBar((short)185, (byte)40, (short)195, n13, 40 - this.moduleScrollOffset, n19, colorInt);
         SmoothScrollBar moduleScrollBar2 = this.moduleScrollBar;
         n13 = this.getHeight() - this.cornerRadius;
         n8 = this.moduleScrollOffset;
         int cornerRadius2 = this.cornerRadius;
         n14 = 200 - this.cornerRadius;
         this.moduleScrollOffset = moduleScrollBar2.updateScrollOffset(n19, (byte)40, n13, n8, cornerRadius2, (byte)30, n14, this.getHeight() - this.cornerRadius - 30, n, n2);
         GL11.glPushMatrix();
         RenderUtil.scissorRectScaled(
            (float)(this.getX() + 210),
            (float)(this.getY() + 95),
            (float)(this.getX() + this.getWidth() - this.cornerRadius),
            (float)(this.getY() + this.getHeight() - this.cornerRadius),
            1.0
         );
         if (Augustus.getInstance().getMouseWheelTracker().lastDelta != 0
            && RenderUtil.isHovered(210.0F, 95.0F, (float)(this.getWidth() - this.cornerRadius), (float)(this.getHeight() - this.cornerRadius), n, n2)) {
            this.contextMenuSetting = null;
         }

         GL11.glTranslatef(210.0F, 95.0F, 0.0F);
         ModuleSettingsPanel settingsPanel2 = this.settingsPanel;
         int n28 = n - 210;
         n12 = n2 - 95;
         n6 = this.getWidth() - 210 - this.cornerRadius;
         n13 = this.getHeight() - 95 - this.cornerRadius;
         n7 = this.getX() + 210;
         n8 = this.getY() + 95;
         boolean flag4 = this.hoveringModuleContextMenu;
         Module selectedModule4 = this.selectedModule;
         settingsPanel2.drawPanel(n28, n12, n6, n13, n7, n8, this.cornerRadius, selectedModule4, flag4);
         GL11.glTranslatef(-210.0F, -95.0F, 0.0F);
         GL11.glDisable(3089);
         n19 = 0;
         if (ClientManagers.moduleManager.clickGui.moduleDescriptions.getValue()) {
            n7 = this.getHeight() - this.cornerRadius - 30;
            if (this.isMouseOver((byte)0, (byte)30, (short)195, n7, n, n2)) {
               if (Augustus.getInstance().getMouseWheelTracker().lastDelta != 0) {
                  this.contextMenuModule = null;
               }

               boolean flag5 = false;

               for (Module module3 : visibleModules) {
                  if (!module3.isHiddenInGui()) {
                     n6 = 40 + n19 + this.moduleScrollOffset;
                     n7 = (int)(this.moduleFont.getFontHeight() + 2.0F);
                     if (this.isMouseOver((byte)18, n6, (short)160, n7, n, n2)) {
                        flag5 = true;
                        if (this.hoveredModule == null || !this.hoveredModule.equals(module3)) {
                           this.timeHelper.reset();
                           this.tooltipX = -1337;
                           this.tooltipY = -1337;
                        }

                        this.hoveredModule = module3;
                     }

                     if (!module3.getDescription().isEmpty()) {
                        if (this.timeHelper.reached2(750L)) {
                           n6 = 40 + n19 + this.moduleScrollOffset;
                           n7 = (int)(this.moduleFont.getFontHeight() + 2.0F);
                           if (this.isMouseOver((byte)18, n6, (short)160, n7, n, n2)) {
                              if (this.tooltipX == -1337 && this.tooltipY == -1337) {
                                 this.tooltipX = n;
                                 this.tooltipY = n2;
                              }

                              CustomFontUtil consolas30 = FontManager.consolas30;
                              String description = module3.getDescription();
                              int tooltipY2 = this.tooltipY;
                              drawTooltip(consolas30, description, this.tooltipX, tooltipY2);
                           }
                        }
                     }

                     n19 += (int)(this.moduleFont.getFontHeight() + 5.0F);
                  }
               }

               if (!flag5) {
                  this.timeHelper.reset();
                  this.tooltipX = -1337;
                  this.tooltipY = -1337;
               }
            }
         }

         if (this.contextMenuModule != null) {
            this.drawModuleContextMenu(n, n2);
         }

         if (this.contextMenuCategory != null) {
            this.drawCategoryContextMenu(n, n2);
         }

         if (this.contextMenuSetting != null) {
            this.drawSettingContextMenu(n, n2);
         }

         GL11.glPopMatrix();
         GL11.glDisable(3089);
         GL11.glPopMatrix();
         GL11.glPopMatrix();
      }
   }

   private static boolean newInside(int x1, int y1, int x2, int y2, int mouseX, int mouseY) {
      return mouseX >= x1 && mouseY >= y1 && mouseX < x2 && mouseY < y2;
   }

   private static String prettyCategory(String name) {
      if (name == null || name.isEmpty()) {
         return "";
      }

      return name.charAt(0) + name.substring(1).toLowerCase(Locale.ROOT);
   }

   private int getNewSearchWidth() {
      return 214;
   }

   private int getNewSearchHeight() {
      return 34;
   }

   private int getNewSearchY() {
      return 9;
   }

   private int getNewSearchX() {
      return this.getWidth() - 116 - this.getNewSearchWidth();
   }

   private void drawNewGuiWindow(int mouseX, int mouseY, float partialTicks) {
      long now = System.nanoTime();
      if (this.newLastFrameNanos == 0L) {
         this.newFrameDelta = 0.016F;
      } else {
         this.newFrameDelta = Math.max(0.004F, Math.min(0.05F, (float)(now - this.newLastFrameNanos) / 1.0E9F));
      }

      this.newLastFrameNanos = now;
      ScaledResolution sr = new ScaledResolution(mc);
      int scale = sr.getScaleFactor();
      int scaledMouseX = mouseX * scale;
      int scaledMouseY = mouseY * scale;
      if (this.mouseDragging && !this.isFullScreen()) {
         if (this.draggingTitleBar) {
            this.setX(scaledMouseX - (this.dragStartMouseX - this.dragStartWindowX));
            this.setY(scaledMouseY - (this.dragStartMouseY - this.dragStartWindowY));
            this.setWindowX(this.getX());
            this.setWindowY(this.getRawY());
         }

         if (this.resizing) {
            this.setWidth(Math.max(700, scaledMouseX - this.getX()));
            this.setHeight(Math.max(420, scaledMouseY - this.getY()));
         }
      }

      int localMouseX = scaledMouseX - this.getX();
      int localMouseY = scaledMouseY - this.getY();
      this.newLastLocalMouseX = localMouseX;
      this.newLastLocalMouseY = localMouseY;
      GL11.glPushMatrix();
      GL11.glScaled(1.0 / (double)scale, 1.0 / (double)scale, 1.0);
      GL11.glTranslatef((float)this.getX(), (float)this.getY(), 0.0F);
      ClickGui clickGui = ClientManagers.moduleManager.clickGui;
      float fadeAlpha = this.getFadeAlpha();
      boolean fadeVisible = fadeAlpha > 0.0F;
      int backgroundColor = clickGui.backgroundColor.getColorInt((byte)0);
      if (!WindowFadeRenderer.isCapturingSnapshot()) {
         BlurShadowManager.enableOneShotPass(fadeVisible && clickGui.clickGui.isBlurActive(), fadeVisible && clickGui.clickGui.isShadowActive());
         BlurShadowManager.submitRenderTask(false, pass -> this.renderBackgroundPass(backgroundColor, clickGui, pass, fadeAlpha));
      }
      if (!this.isFullScreen() && clickGui.backgroundColor.getAlpha() > 0) {
         RenderUtil.drawResizeCornerTriangle(
            (float)(this.getWidth() - 20),
            (float)(this.getHeight() - 20),
            (float)this.getWidth(),
            (float)this.getHeight(),
            this.frameRadius(),
            (byte)1,
            ColorUtil.applyAlphaMask(clickGui.headerColor.getColorInt((byte)0), 80)
         );
      }

      if (!this.isFullScreen() && clickGui.outline.getValue()) {
         RoundRectShader.getInstance().drawRoundedOutline2(0.5F, 0.5F, (float)this.getWidth() - 1.0F, (float)this.getHeight() - 1.0F, this.frameRadius(), 1.0F, newOutlineBorderColor());
      }

      this.newHitTargets.clear();
      this.newSettingRows.clear();
      this.newHoverDescription = null;
      this.newHoverDescriptionText = "";
      this.drawNewTopBar(localMouseX, localMouseY);
      this.drawNewSidebar(localMouseX, localMouseY);
      this.drawNewMainPanel(localMouseX, localMouseY);
      if (this.newMoreMenuOpen) {
         this.drawNewMoreMenu(localMouseX, localMouseY);
      }

      if (this.newHoverDescription != null && !this.newHoverDescriptionText.isEmpty()) {
         this.drawNewTooltip(this.newHoverDescriptionText, localMouseX + 14, localMouseY + 16);
      }

      GL11.glPopMatrix();
   }

   private void drawNewTopBar(int mouseX, int mouseY) {
      int width = this.getWidth();
      CustomFontUtil body = FontManager.rubikGuiBody;
      RoundRectShader shader = RoundRectShader.getInstance();
      float topInset = this.frameRadius() > 0.5F ? 1.0F : 0.0F;
      RenderUtil.drawTopRoundedRect(
         topInset,
         topInset,
         (float)width - topInset * 2.0F,
         (float)NEW_TOP_HEIGHT - topInset,
         Math.max(0.0F, this.frameRadius() - topInset),
         (byte)1,
         newHeaderColor()
      );
      shader.drawRoundedRect2(0.0F, (float)NEW_TOP_HEIGHT - 1.0F, (float)width, 1.0F, 0.0F, newLineColor());
      UiIconResources.drawIcon(NEW_CLIENT_LOGO, 18, 10, 32, 32, 1.0);
      ArrayList tabs = this.categoryTabs;
      int count = tabs.size();
      String[] labels = new String[count];
      int[] widths = new int[count];
      int totalWidth = 0;

      for (int i = 0; i < tabs.size(); i++) {
         CategoryTabButton tab = (CategoryTabButton)tabs.get(i);
         labels[i] = prettyCategory(tab.getCategorys().name());
         widths[i] = Math.max(28, (int)body.getStringWidth(labels[i]) + 22);
         totalWidth += widths[i];
      }

      int startX = 60;
      int searchX = this.getNewSearchX();
      int available = searchX - 18 - startX;
      int gap = count > 1 ? (available - totalWidth) / (count - 1) : 0;
      gap = Math.max(5, Math.min(24, gap));
      if (available < totalWidth + gap * (count - 1)) {
         gap = 4;
      }

      int[] tabX = new int[count];
      int activeIndex = -1;
      int x = startX;

      for (int i = 0; i < count; i++) {
         tabX[i] = x;
         boolean active = ((CategoryTabButton)tabs.get(i)) == this.selectedCategory2;
         if (active) {
            activeIndex = i;
         }

         x += widths[i] + gap;
      }

      float targetIndicatorX = activeIndex >= 0 ? (float)tabX[activeIndex] : 0.0F;
      float targetIndicatorW = activeIndex >= 0 ? (float)widths[activeIndex] : 0.0F;
      if (Float.isNaN(this.newTabIndicatorX)) {
         this.newTabIndicatorX = targetIndicatorX;
         this.newTabIndicatorW = targetIndicatorW;
         this.newTabIndicatorAlpha = activeIndex >= 0 ? 1.0F : 0.0F;
      } else {
         float tabFactor = (float)(1.0 - Math.exp(-16.0 * (double)this.newFrameDelta));
         this.newTabIndicatorX += (targetIndicatorX - this.newTabIndicatorX) * tabFactor;
         this.newTabIndicatorW += (targetIndicatorW - this.newTabIndicatorW) * tabFactor;
         float targetAlpha = activeIndex >= 0 ? 1.0F : 0.0F;
         float alphaFactor = (float)(1.0 - Math.exp(-18.0 * (double)this.newFrameDelta));
         this.newTabIndicatorAlpha += (targetAlpha - this.newTabIndicatorAlpha) * alphaFactor;
         if (Math.abs(targetIndicatorX - this.newTabIndicatorX) < 0.05F) {
            this.newTabIndicatorX = targetIndicatorX;
         }

         if (Math.abs(targetIndicatorW - this.newTabIndicatorW) < 0.05F) {
            this.newTabIndicatorW = targetIndicatorW;
         }
      }

      if (activeIndex >= 0 && this.newTabIndicatorAlpha > 0.01F) {
         int indicatorColor = newColorMix(newOpaque(newHeaderColor()), newAccentColor(), 0.32F);
         shader.drawRoundedRect2(this.newTabIndicatorX, 12.0F, this.newTabIndicatorW, 28.0F, 7.0F, newWithAlpha(indicatorColor, this.newTabIndicatorAlpha));
      }

      for (int i = 0; i < count; i++) {
         boolean active = i == activeIndex;
         int tabLeft = tabX[i];
         boolean hovered = newInside(tabLeft, 11, tabLeft + widths[i], 41, mouseX, mouseY);
         float hover = this.animateNew(newHoverAnimations, "tabHover#" + i, hovered && !active ? 1.0F : 0.0F, 18.0F);
         if (!active && hover > 0.01F) {
            shader.drawRoundedRect2((float)tabLeft, 12.0F, (float)widths[i], 28.0F, 7.0F, newWithAlpha(0x18FFFFFF, hover));
         }

         int color = active
            ? newColorMix(newAccentColor(), newAccentBrightColor(), hover)
            : newColorMix(newTextColor(), 0xFFFFFFFF, 0.25F + 0.65F * hover);
         int textX = tabLeft + (widths[i] - (int)body.getStringWidth(labels[i])) / 2;
         int textY = 12 + (28 - (int)body.getFontHeight()) / 2 + 1;
         body.drawString(labels[i], textX, textY, color);
         this.newHitTargets.add(new NewHitTarget(HIT_CATEGORY, tabLeft, 11, tabLeft + widths[i], 41, tabs.get(i)));
      }

      int searchY = this.getNewSearchY();
      int searchH = this.getNewSearchHeight();
      boolean searchHovered = newInside(searchX, searchY, searchX + this.getNewSearchWidth(), searchY + searchH, mouseX, mouseY);
      float searchHoverAnim = this.animateNew(newHoverAnimations, "search#hover", searchHovered ? 1.0F : 0.0F, 18.0F);
      float searchFocusAnim = this.animateNew(newHoverAnimations, "search#focus", this.searchField.isFocused() ? 1.0F : 0.0F, 18.0F);
      shader.drawRoundedRect2((float)searchX, (float)searchY, (float)this.getNewSearchWidth(), (float)searchH, 8.0F, newInputColor());
      int searchBorder = newColorMix(newBorderColor(), newSurfaceHoverColor(), searchHoverAnim);
      searchBorder = newColorMix(searchBorder, newAccentColor(), searchFocusAnim);
      shader.drawRoundedOutline2((float)searchX, (float)searchY, (float)this.getNewSearchWidth(), (float)searchH, 8.0F, 1.0F, searchBorder);
      int iconCx = searchX + 18;
      int iconCy = searchY + searchH / 2;
      int searchIconColor = newColorMix(newMutedTextColor(), newTextColor(), Math.max(searchHoverAnim, searchFocusAnim));
      shader.drawRoundedOutline2((float)(iconCx - 5), (float)(iconCy - 5), 10.0F, 10.0F, 5.0F, 1.3F, searchIconColor);
      RenderUtil.drawLine2(iconCx + 3, iconCy + 3, iconCx + 7, iconCy + 7, 1.4F, searchIconColor);
      this.searchField.drawNew(
         searchX,
         searchY,
         this.getNewSearchWidth(),
         searchH,
         this.getX(),
         this.getY(),
         body,
         newTextColor(),
         "Search modules & settings",
         searchHovered,
         "",
         30
      );
      this.newHitTargets.add(new NewHitTarget(HIT_SEARCH, searchX, searchY, searchX + this.getNewSearchWidth(), searchY + searchH, null));
      if (!this.searchField.getText().isEmpty()) {
         this.newHitTargets.add(
            new NewHitTarget(HIT_SEARCH_CLEAR, searchX + this.getNewSearchWidth() - 26, searchY, searchX + this.getNewSearchWidth(), searchY + searchH, null)
         );
      }

      int closeCx = width - 26;
      int maxCx = width - 58;
      int minCx = width - 90;
      int controlCy = 26;
      int[] centers = new int[]{minCx, maxCx, closeCx};
      int[] kinds = new int[]{HIT_MINIMIZE, HIT_MAXIMIZE, HIT_CLOSE};

      for (int i = 0; i < 3; i++) {
         int cx = centers[i];
         boolean hovered = newInside(cx - 15, 11, cx + 15, 41, mouseX, mouseY);
         float hover = this.animateNew(newHoverAnimations, "ctrl#" + i, hovered ? 1.0F : 0.0F, 20.0F);
         if (hover > 0.01F) {
            int controlHoverColor = i == 2 ? newWithAlpha(newDisabledColor(), 0.30F * hover) : newWithAlpha(0xFFFFFFFF, 0.11F * hover);
            shader.drawRoundedRect2((float)(cx - 15), 11.0F, 30.0F, 30.0F, 6.0F, controlHoverColor);
         }

         int color = newColorMix(newDimTextColor(), 0xFFFFFFFF, hover);
         if (i == 0) {
            RenderUtil.drawLine2(cx - 6, controlCy, cx + 6, controlCy, 1.5F, color);
         } else if (i == 1) {
            shader.drawRoundedOutline2((float)(cx - 5), (float)(controlCy - 5), 10.0F, 10.0F, 1.5F, 1.2F, color);
         } else {
            RenderUtil.drawLine2(cx - 5, controlCy - 5, cx + 5, controlCy + 5, 1.5F, color);
            RenderUtil.drawLine2(cx + 5, controlCy - 5, cx - 5, controlCy + 5, 1.5F, color);
         }

         this.newHitTargets.add(new NewHitTarget(kinds[i], cx - 15, 11, cx + 15, 41, null));
      }
   }

   private void drawNewSidebar(int mouseX, int mouseY) {
      int width = this.getWidth();
      int height = this.getHeight();
      RoundRectShader.getInstance().drawRoundedRect2((float)NEW_SIDEBAR_WIDTH - 1.0F, (float)NEW_TOP_HEIGHT, 1.0F, (float)(height - NEW_TOP_HEIGHT), 0.0F, newLineColor());
      if (this.newConfigsSelected) {
         FontManager.rubikGuiSmall.drawString("Configuration", 24.0, 72.0, newMutedTextColor());
         this.newSelectedRowAlpha = this.animateNew(this.newHoverAnimations, "sidebar#selectedAlpha", 0.0F, 18.0F);
         return;
      }

      ArrayList visibleModules = new ArrayList();

      for (Module listed : this.getVisibleModules()) {
         if (!listed.isHiddenInGui()) {
            visibleModules.add(listed);
         }
      }

      int listTop = 62;
      int listBottom = height - 12;
      int contentHeight = visibleModules.size() * NEW_MODULE_ROW_HEIGHT;
      this.newModuleScrollOffset = this.newModuleScrollBar.updateScrollOffset(
         contentHeight, listTop, listBottom, this.newModuleScrollOffset, 6, listTop, 216, listBottom - listTop, mouseX, mouseY
      );
      int selectedIndex = -1;

      for (int i = 0; i < visibleModules.size(); i++) {
         if (visibleModules.get(i) == this.selectedModule) {
            selectedIndex = i;
            break;
         }
      }

      float targetRowY = Float.NaN;
      float targetRowAlpha = 0.0F;
      if (selectedIndex >= 0) {
         targetRowY = (float)(listTop + this.newModuleScrollOffset + selectedIndex * NEW_MODULE_ROW_HEIGHT + 1);
         if (targetRowY + 32.0F > (float)listTop && targetRowY < (float)listBottom) {
            targetRowAlpha = 1.0F;
         }
      }

      if (!Float.isNaN(targetRowY)) {
         if (Float.isNaN(this.newSelectedRowY)) {
            this.newSelectedRowY = targetRowY;
         } else {
            this.newSelectedRowY += (targetRowY - this.newSelectedRowY) * (float)(1.0 - Math.exp(-20.0 * (double)this.newFrameDelta));
            if (Math.abs(targetRowY - this.newSelectedRowY) < 0.05F) {
               this.newSelectedRowY = targetRowY;
            }
         }
      }

      this.newSelectedRowAlpha = this.animateNew(this.newHoverAnimations, "sidebar#selectedAlpha", targetRowAlpha, 18.0F);
      GL11.glEnable(GL11.GL_SCISSOR_TEST);
      RenderUtil.scissorRectScaled((float)this.getX(), (float)(this.getY() + listTop), (float)(this.getX() + NEW_SIDEBAR_WIDTH - 6), (float)(this.getY() + listBottom), 1.0);
      CustomFontUtil body = FontManager.rubikGuiBody;
      RoundRectShader shader = RoundRectShader.getInstance();
      if (this.newSelectedRowAlpha > 0.01F && !Float.isNaN(this.newSelectedRowY)) {
         shader.drawRoundedRect2(12.0F, this.newSelectedRowY, 208.0F, 32.0F, 7.0F, newWithAlpha(newSelectedSurfaceColor(), this.newSelectedRowAlpha));
         shader.drawRoundedRect2(13.0F, this.newSelectedRowY + 7.0F, 3.0F, 18.0F, 1.5F, newWithAlpha(newAccentColor(), this.newSelectedRowAlpha));
      }

      int rowY = listTop + this.newModuleScrollOffset;

      for (int i = 0; i < visibleModules.size(); i++) {
         Module module = (Module)visibleModules.get(i);
         int rowTop = rowY + 1;
         if (rowY + NEW_MODULE_ROW_HEIGHT >= listTop && rowY <= listBottom) {
            boolean selected = module == this.selectedModule;
            boolean hovered = newInside(12, rowTop, 220, rowTop + 32, mouseX, mouseY);
            float hover = this.animateNew(this.newHoverAnimations, "modHover#" + i, hovered && !selected ? 1.0F : 0.0F, 18.0F);
            if (!selected && hover > 0.01F) {
               shader.drawRoundedRect2(12.0F, (float)rowTop, 208.0F, 32.0F, 7.0F, newWithAlpha(0x16FFFFFF, hover));
            }

            float toggle = this.animateNew(this.newSwitchAnimations, module, module.isToggled() ? 1.0F : 0.0F, 16.0F);
            int offColor = selected ? newTextColor() : newColorMix(newDimTextColor(), newTextColor(), hover);
            int onColor = selected ? newColorMix(newAccentColor(), 0xFFFFFFFF, 0.12F) : newAccentColor();
            int textColor = newColorMix(offColor, onColor, toggle);
            int textY = rowTop + (32 - (int)body.getFontHeight()) / 2 + 1;
            body.drawString(module.getName2(), 27, textY, textColor);
            if (toggle > 0.02F) {
               float dotSize = 3.5F + 1.5F * toggle;
               shader.drawRoundedRect2(202.5F - dotSize / 2.0F, (float)rowTop + 16.5F - dotSize / 2.0F, dotSize, dotSize, dotSize / 2.0F, newWithAlpha(newAccentColor(), toggle));
            }

            if (rowTop >= listTop && rowTop + 32 <= listBottom) {
               this.newHitTargets.add(new NewHitTarget(HIT_MODULE, 12, rowTop, 220, rowTop + 32, module));
            }
         }

         rowY += NEW_MODULE_ROW_HEIGHT;
      }

      GL11.glDisable(GL11.GL_SCISSOR_TEST);
      if (visibleModules.isEmpty()) {
         FontManager.rubikGuiSmall.drawString("No module found", 24.0, 76.0, newMutedTextColor());
      }

      this.newModuleScrollBar.drawVerticalBar(222, listTop, 226, listBottom, listTop - this.newModuleScrollOffset, contentHeight, newWithAlpha(newTextColor(), 0.35F));
   }

   private void drawNewMainPanel(int mouseX, int mouseY) {
      int width = this.getWidth();
      int height = this.getHeight();
      int contentX = NEW_SIDEBAR_WIDTH + 16;
      int contentRight = width - 26;
      if (this.newLastPanelVersion != this.newPanelVersion) {
         this.newLastPanelVersion = this.newPanelVersion;
         this.newPanelProgress = 0.0F;
      }

      this.newPanelProgress += (1.0F - this.newPanelProgress) * (float)(1.0 - Math.exp(-16.0 * (double)this.newFrameDelta));
      if (this.newPanelProgress > 0.998F) {
         this.newPanelProgress = 1.0F;
      }

      int panelSlideX = Math.round((1.0F - newEaseOutCubic(this.newPanelProgress)) * 18.0F);
      if (this.newConfigsSelected) {
         this.drawNewConfigsPanel(mouseX, mouseY, contentX + panelSlideX, contentRight + panelSlideX);
         return;
      }

      Module module = this.selectedModule;
      if (module == null) {
         return;
      }

      FontManager.rubikGuiTitle.drawString(module.getName2(), contentX, 60.0, newTextColor());
      if (module.getDescription() != null && !module.getDescription().isEmpty()) {
         FontManager.rubikGuiSmall.drawString(module.getDescription(), contentX, 86.0, newMutedTextColor());
      }

      int switchW = 42;
      int switchH = 22;
      int switchX = contentRight - switchW;
      int switchY = 62;
      boolean switchHovered = newInside(switchX - 4, switchY - 4, switchX + switchW + 4, switchY + switchH + 4, mouseX, mouseY);
      this.drawNewSwitch(switchX, switchY, switchW, switchH, module.isToggled(), switchHovered, module);
      this.newHitTargets.add(new NewHitTarget(HIT_MODULE_SWITCH, switchX - 4, switchY - 4, switchX + switchW + 4, switchY + switchH + 4, module));
      int moreCx = switchX - 24;
      boolean moreHovered = newInside(moreCx - 14, 58, moreCx + 14, 88, mouseX, mouseY);
      float moreHover = this.animateNew(this.newHoverAnimations, "more#hover", moreHovered || this.newMoreMenuOpen ? 1.0F : 0.0F, 18.0F);
      int moreColor = newColorMix(newMutedTextColor(), newTextColor(), moreHover);
      RoundRectShader shader = RoundRectShader.getInstance();
      if (moreHover > 0.01F) {
         shader.drawRoundedRect2((float)(moreCx - 14), 59.0F, 28.0F, 28.0F, 7.0F, newWithAlpha(newAccentColor(), 0.14F * moreHover));
      }

      for (int i = -1; i <= 1; i++) {
         shader.drawRoundedRect2((float)(moreCx + i * 7 - 1.5F), 71.5F, 3.0F, 3.0F, 1.5F, moreColor);
      }

      this.newHitTargets.add(new NewHitTarget(HIT_MORE, moreCx - 15, 58, moreCx + 15, 88, module));
      String keyText = module.isBindingKey() ? "..." : KeyboardInputUtil.getKeyDisplayName(module.getKeyCode());
      CustomFontUtil body = FontManager.rubikGuiBody;
      int keyW = Math.max(32, (int)body.getStringWidth(keyText) + 16);
      int keyBoxX = moreCx - 20 - keyW;
      int keyBoxY = 61;
      int keyBoxH = 24;
      int keyLabelW = (int)body.getStringWidth("Key");
      int keyLabelX = keyBoxX - 8 - keyLabelW;
      body.drawString("Key", keyLabelX, keyBoxY + (keyBoxH - (int)body.getFontHeight()) / 2 + 1, newMutedTextColor());
      shader.drawRoundedRect2((float)keyBoxX, (float)keyBoxY, (float)keyW, (float)keyBoxH, 6.0F, newInputColor());
      shader.drawRoundedOutline2((float)keyBoxX, (float)keyBoxY, (float)keyW, (float)keyBoxH, 6.0F, 1.0F, newBorderColor());
      body.drawString(keyText, keyBoxX + (keyW - (int)body.getStringWidth(keyText)) / 2, keyBoxY + (keyBoxH - (int)body.getFontHeight()) / 2 + 1, newColorMix(newTextColor(), 0xFFFFFFFF, 0.28F));
      this.newHitTargets.add(new NewHitTarget(HIT_KEYBIND, keyLabelX - 4, 58, keyBoxX + keyW + 4, 88, module));
      shader.drawRoundedRect2((float)contentX, 124.0F, (float)(contentRight - contentX), 1.0F, 0.0F, newLineColor());
      int rowsTop = 138;
      int rowsBottom = height - 14;
      int contentHeight = this.layoutNewSettingRows(module);
      this.newSettingsScrollOffset = this.newSettingsScrollBar.updateScrollOffset(
         contentHeight, rowsTop, rowsBottom, this.newSettingsScrollOffset, contentX - 6, rowsTop, contentRight - contentX + 12, rowsBottom - rowsTop, mouseX, mouseY
      );
      this.applyNewSettingsClip();
      int contentTop = rowsTop + 4 + this.newSettingsScrollOffset;

      for (int rowIndex = 0; rowIndex < this.newSettingRows.size(); rowIndex++) {
         NewSettingRow row = (NewSettingRow)this.newSettingRows.get(rowIndex);
         int rowY = contentTop + row.y;
         int visibleTop = Math.max(rowsTop, rowY);
         int visibleBottom = Math.min(rowsBottom, rowY + row.height);
         if (row.clipTop >= 0) {
            visibleTop = Math.max(visibleTop, contentTop + row.clipTop);
         }

         if (row.clipBottom != Integer.MAX_VALUE) {
            visibleBottom = Math.min(visibleBottom, contentTop + row.clipBottom);
         }

         if (visibleBottom - visibleTop > 0) {
            int hitCountBefore = this.newHitTargets.size();
            boolean rowClipped = visibleTop > rowY || visibleBottom < rowY + row.height;
            if (rowClipped) {
               GL11.glEnable(GL11.GL_SCISSOR_TEST);
               RenderUtil.scissorRectScaled(
                  (float)(this.getX() + contentX - 8),
                  (float)(this.getY() + visibleTop),
                  (float)(this.getX() + contentRight + 26),
                  (float)(this.getY() + visibleBottom),
                  1.0
               );
            }

            this.drawNewSettingRow(row, contentX + row.indent + panelSlideX, contentRight + panelSlideX, rowY, mouseX, mouseY);
            if (rowClipped) {
               this.applyNewSettingsClip();
               boolean blockPanelHits = row.panelOptions && row.groupExpansion < 0.999F;
               for (int hitIndex = this.newHitTargets.size() - 1; hitIndex >= hitCountBefore; hitIndex--) {
                  NewHitTarget hit = (NewHitTarget)this.newHitTargets.get(hitIndex);
                  if (blockPanelHits) {
                     this.newHitTargets.remove(hitIndex);
                  } else {
                     hit.y1 = Math.max(hit.y1, visibleTop);
                     hit.y2 = Math.min(hit.y2, visibleBottom);
                     if (hit.y2 <= hit.y1) {
                        this.newHitTargets.remove(hitIndex);
                     }
                  }
               }
            }

            NewSettingRow nextRow = rowIndex + 1 < this.newSettingRows.size() ? (NewSettingRow)this.newSettingRows.get(rowIndex + 1) : null;
            int nextDepth = nextRow == null ? 0 : nextRow.depth;
            if (row.depth > 0 && nextDepth < row.depth) {
               int baseLeft = contentX + panelSlideX;
               int closeLeft = baseLeft + nextDepth * 16 + 4;
               int closeWidth = contentRight - closeLeft - 10;
               int closeY = Math.min(rowY + row.height, visibleBottom) - 1;
               if (closeWidth > 4 && closeY >= visibleTop) {
                  RoundRectShader.getInstance().drawRoundedRect2(
                     (float)closeLeft, (float)closeY, (float)closeWidth, 1.0F, 0.0F, newWithAlpha(newAccentColor(), 0.38F)
                  );
               }
            }
         }
      }

      GL11.glDisable(GL11.GL_SCISSOR_TEST);
      if (this.newSettingRows.isEmpty()) {
         FontManager.rubikGuiSmall.drawString("No settings", contentX + 2, rowsTop + 10, newMutedTextColor());
      }

      this.newSettingsScrollBar.drawVerticalBar(width - 18, rowsTop, width - 14, rowsBottom, rowsTop - this.newSettingsScrollOffset, contentHeight, newWithAlpha(newTextColor(), 0.35F));
   }

   private boolean isNewSettingVisible(Setting setting, Module module) {
      setting.setCachedVisible(setting.isVisible());
      if (!setting.isVisible() || !setting.isCachedVisible()) {
         return false;
      }

      return setting.isVisualOnly() || !module.isLoadFromConfig() || Augustus.getInstance().isConfigEditingEnabled();
   }

   private int getNewSettingHeight(Setting setting, int indent) {
      if (setting instanceof SettingGroup) {
         return 42;
      } else if (setting instanceof StringValue) {
         int availableWidth = Math.max(120, this.getWidth() - NEW_SIDEBAR_WIDTH - 16 - 26 - indent);
         return this.getNewStringRowHeight((StringValue)setting, availableWidth);
      } else if (setting instanceof BooleanValue || setting instanceof DoubleValue) {
         return NEW_ROW_HEIGHT;
      } else {
         return Math.max(NEW_ROW_HEIGHT, setting.getHeight() + 8);
      }
   }

   private int getNewStringOptionWidth(CustomFontUtil font, StringValue setting, String option) {
      if (option == null) {
         return 0;
      }

      String display = SettingNameManager.displayOption(setting, option);
      return Math.max(34, (int)font.getStringWidth(display) + 18);
   }

   private boolean useNewStringWrapLayout(StringValue setting, int availableWidth) {
      String[] options = setting.getOptions();
      if (options == null || options.length == 0) {
         return false;
      }

      CustomFontUtil body = FontManager.rubikGuiBody;
      int labelWidth = (int)body.getStringWidth(setting.getDisplayName());
      int total = 0;
      int count = 0;

      for (String option : options) {
         if (option != null) {
            if (count > 0) {
               total += 6;
            }

            total += this.getNewStringOptionWidth(body, setting, option);
            count++;
         }
      }

      return count > 3 || total > Math.max(80, availableWidth - labelWidth - 28);
   }

   private int getNewStringRowHeight(StringValue setting, int availableWidth) {
      if (!this.useNewStringWrapLayout(setting, availableWidth)) {
         return NEW_ROW_HEIGHT;
      }

      String[] options = setting.getOptions();
      CustomFontUtil body = FontManager.rubikGuiBody;
      int contentWidth = Math.max(60, availableWidth - 4);
      int lines = 1;
      int x = 0;

      for (String option : options) {
         if (option == null) {
            continue;
         }

         int width = Math.min(contentWidth, this.getNewStringOptionWidth(body, setting, option));
         if (x > 0 && x + width > contentWidth) {
            lines++;
            x = 0;
         }

         x += width + 6;
      }

      return 60 + (lines - 1) * 30;
   }

   private int getNewStringOptionsHeight(StringValue setting, int availableWidth) {
      return this.getNewPillGrid(setting, availableWidth).height;
   }

   private int getNewNamedOptionsHeight(NamedOptionSetting setting, int availableWidth) {
      return this.getNewPillGrid(setting, availableWidth).height;
   }

   private String getNewOptionLanguageKey() {
      ClickGui clickGui = ClientManagers.moduleManager.clickGui;
      if (clickGui != null && clickGui.settingNames != null && clickGui.settingNames.getSelectedValue() != null) {
         return clickGui.settingNames.getSelectedValue();
      }

      return "";
   }

   /**
    * Builds (and caches) the wrapped pill layout for a setting's selectable options. Long lists
    * (e.g. BlocksToFastbreak with ~200 blocks) used to re-measure every label and relayout every
    * frame, which caused visible stutter while expanded.
    */
   private NewPillGrid getNewPillGrid(Setting setting, int availableWidth) {
      int contentWidth = Math.max(60, Math.max(60, availableWidth) - 4);
      String languageKey = this.getNewOptionLanguageKey();
      Object sourceRef = null;
      int visibilitySignature = 0;
      if (setting instanceof StringValue) {
         sourceRef = ((StringValue)setting).getOptions();
      } else if (setting instanceof NamedOptionSetting) {
         sourceRef = ((NamedOptionSetting)setting).getOptions();
      } else if (setting instanceof MultiOptionSetting) {
         SelectableOption[] options = ((MultiOptionSetting)setting).getOptions();
         sourceRef = options;
         if (options != null) {
            for (SelectableOption option : options) {
               String name = option == null ? null : option.getName();
               visibilitySignature = 31 * visibilitySignature + (option != null && option.isVisible() && name != null && !name.isEmpty() ? name.hashCode() : 0);
            }
         }
      } else if (setting instanceof MultiModeSetting) {
         MultiModeSetting multiMode = (MultiModeSetting)setting;
         int count = multiMode.getSubModeCount();
         sourceRef = setting;
         for (int i = 0; i < count; i++) {
            String name = multiMode.getSubModeName(i);
            visibilitySignature = 31 * visibilitySignature + (name != null && !name.isEmpty() ? name.hashCode() : 0);
         }
      }

      NewPillGrid cached = (NewPillGrid)this.newPillGrids.get(setting);
      if (cached != null
         && cached.contentWidth == contentWidth
         && cached.sourceRef == sourceRef
         && cached.visibilitySignature == visibilitySignature
         && cached.languageKey.equals(languageKey)) {
         return cached;
      }

      ArrayList<String> labels = new ArrayList<>();
      ArrayList<String> hitTexts = new ArrayList<>();
      ArrayList<Integer> indices = new ArrayList<>();
      if (setting instanceof StringValue) {
         String[] options = ((StringValue)setting).getOptions();
         if (options != null) {
            for (int i = 0; i < options.length; i++) {
               String option = options[i];
               if (option == null) {
                  continue;
               }

               labels.add(SettingNameManager.displayOption(setting, option));
               hitTexts.add(option);
               indices.add(i);
            }
         }
      } else if (setting instanceof NamedOptionSetting) {
         EnumSettingOption[] options = ((NamedOptionSetting)setting).getOptions();
         if (options != null) {
            for (int i = 0; i < options.length; i++) {
               EnumSettingOption option = options[i];
               String display = this.getNewNamedOptionDisplay((NamedOptionSetting)setting, option);
               if (display == null) {
                  continue;
               }

               labels.add(display);
               hitTexts.add(option.getDisplayName());
               indices.add(i);
            }
         }
      } else if (setting instanceof MultiOptionSetting || setting instanceof MultiModeSetting) {
         int count = this.getNewMultiOptionCount(setting);
         for (int i = 0; i < count; i++) {
            if (!this.isNewMultiOptionVisible(setting, i)) {
               continue;
            }

            String raw = this.getNewMultiOptionName(setting, i);
            String display = SettingNameManager.displayOption(setting, raw);
            labels.add(display == null || display.isEmpty() ? raw : display);
            hitTexts.add(String.valueOf(i));
            indices.add(i);
         }
      }

      NewPillGrid grid = new NewPillGrid();
      grid.contentWidth = contentWidth;
      grid.sourceRef = sourceRef;
      grid.languageKey = languageKey;
      grid.visibilitySignature = visibilitySignature;
      grid.count = labels.size();
      grid.labels = labels.toArray(new String[grid.count]);
      grid.hitTexts = hitTexts.toArray(new String[grid.count]);
      grid.sourceIndices = new int[grid.count];
      grid.widths = new int[grid.count];
      grid.textWidths = new int[grid.count];
      grid.xs = new int[grid.count];
      grid.ys = new int[grid.count];
      grid.textColors = new int[grid.count];
      grid.hoverValues = new float[grid.count];
      grid.selectionValues = new float[grid.count];
      CustomFontUtil body = FontManager.rubikGuiBody;
      int x = 0;
      int row = 0;
      for (int i = 0; i < grid.count; i++) {
         grid.sourceIndices[i] = indices.get(i);
         String label = grid.labels[i] == null ? "" : grid.labels[i];
         int textWidth = (int)body.getStringWidth(label);
         int width = Math.min(contentWidth, Math.max(34, textWidth + 18));
         if (row == 0) {
            row = 1;
            x = 0;
         } else if (x > 0 && x + width > contentWidth) {
            row++;
            x = 0;
         }

         grid.textWidths[i] = textWidth;
         grid.widths[i] = width;
         grid.xs[i] = x;
         grid.ys[i] = (row - 1) * 30;
         x += width + 6;
      }

      grid.height = grid.count == 0 ? 0 : row * 30 + 6;
      this.newPillGrids.put(setting, grid);
      return grid;
   }

   private String getNewNamedOptionDisplay(NamedOptionSetting setting, EnumSettingOption option) {
      if (option == null) {
         return null;
      }

      String raw = option.getDisplayName();
      if (raw == null || raw.isEmpty()) {
         return null;
      }

      String display = SettingNameManager.displayOption(setting, raw);
      return display == null || display.isEmpty() ? raw : display;
   }

   private int getNewNamedOptionWidth(CustomFontUtil font, NamedOptionSetting setting, EnumSettingOption option) {
      String display = this.getNewNamedOptionDisplay(setting, option);
      return display == null ? 0 : Math.max(34, (int)font.getStringWidth(display) + 18);
   }

   private int getNewMultiOptionCount(Setting setting) {
      if (setting instanceof MultiOptionSetting) {
         SelectableOption[] options = ((MultiOptionSetting)setting).getOptions();
         return options == null ? 0 : options.length;
      } else {
         return setting instanceof MultiModeSetting ? ((MultiModeSetting)setting).getSubModeCount() : 0;
      }
   }

   private String getNewMultiOptionName(Setting setting, int index) {
      if (setting instanceof MultiOptionSetting) {
         SelectableOption[] options = ((MultiOptionSetting)setting).getOptions();
         return options == null || index < 0 || index >= options.length || options[index] == null ? "" : options[index].getName();
      } else {
         return setting instanceof MultiModeSetting ? ((MultiModeSetting)setting).getSubModeName(index) : "";
      }
   }

   private boolean isNewMultiOptionVisible(Setting setting, int index) {
      if (setting instanceof MultiOptionSetting) {
         SelectableOption[] options = ((MultiOptionSetting)setting).getOptions();
         if (options == null || index < 0 || index >= options.length || options[index] == null || !options[index].isVisible()) {
            return false;
         }

         String name = options[index].getName();
         return name != null && !name.isEmpty();
      } else if (setting instanceof MultiModeSetting) {
         String name = ((MultiModeSetting)setting).getSubModeName(index);
         return name != null && !name.isEmpty();
      } else {
         return false;
      }
   }

   private boolean isNewMultiOptionSelected(Setting setting, int index) {
      if (setting instanceof MultiOptionSetting) {
         SelectableOption[] options = ((MultiOptionSetting)setting).getOptions();
         return options != null && index >= 0 && index < options.length && options[index] != null && options[index].isSelected();
      } else {
         return setting instanceof MultiModeSetting && ((MultiModeSetting)setting).isSubModeEnabled(index);
      }
   }

   private void toggleNewMultiOption(Setting setting, int index) {
      if (setting instanceof MultiOptionSetting) {
         ((MultiOptionSetting)setting).toggleOption(index);
      } else if (setting instanceof MultiModeSetting) {
         ((MultiModeSetting)setting).toggleSubMode(index);
      }
   }

   private String getNewMultiSummary(Setting setting) {
      int count = this.getNewMultiOptionCount(setting);
      int selectedCount = 0;
      String singleName = null;
      for (int i = 0; i < count; i++) {
         if (this.isNewMultiOptionVisible(setting, i) && this.isNewMultiOptionSelected(setting, i)) {
            selectedCount++;
            singleName = SettingNameManager.displayOption(setting, this.getNewMultiOptionName(setting, i));
         }
      }

      if (selectedCount == 0) {
         return "None";
      } else {
         return selectedCount == 1 && singleName != null ? singleName : selectedCount + " selected";
      }
   }

   private int getNewMultiOptionsHeight(Setting setting, int availableWidth) {
      return this.getNewPillGrid(setting, availableWidth).height;
   }

   private int layoutNewSettingRows(Module module) {
      this.newSettingRows.clear();
      this.newRangeSettingOwners.clear();
      return this.layoutNewSettingsList(module.getSettings(), module, this.newSettingRows, 0, 0);
   }

   private int layoutNewSettingsList(List settings, Module module, ArrayList rows, int indent, int startY) {
      int cursor = startY;
      for (Object object : settings) {
         Setting setting = (Setting)object;
         if (this.isNewSettingVisible(setting, module)) {
            cursor += this.layoutNewSettingItem(setting, module, rows, indent, cursor);
         }
      }

      return cursor - startY;
   }

   private int layoutNewGroupChildren(SettingGroup group, Module module, ArrayList rows, int indent, int startY) {
      int cursor = startY;
      for (Object object : group.getChildren()) {
         Setting setting = (Setting)object;
         setting.setCachedVisible(setting.isVisible());
         if (setting.isVisible() && setting.isCachedVisible() && (setting.isVisualOnly() || !module.isLoadFromConfig() || Augustus.getInstance().isConfigEditingEnabled())) {
            cursor += this.layoutNewSettingItem(setting, module, rows, indent, cursor);
         }
      }

      return cursor - startY;
   }

   private int layoutNewSettingItem(Setting setting, Module module, ArrayList rows, int indent, int y) {
      if (setting instanceof SettingGroup) {
         SettingGroup group = (SettingGroup)setting;
         float expansion = this.animateGroupExpansion(group);
         int headerHeight = 42;
         NewSettingRow header = new NewSettingRow(group, indent, headerHeight, expansion);
         header.y = y;
         rows.add(header);
         int childStart = y + headerHeight;
         int childIndex = rows.size();
         int childHeight = 0;
         if (group.isExpanded() || expansion > 0.0005F) {
            childHeight = this.layoutNewGroupChildren(group, module, rows, indent + 16, childStart);
         }

         int visibleHeight = childHeight <= 0 ? 0 : Math.max(0, Math.min(childHeight, Math.round((float)childHeight * expansion)));
         int clipBottom = childStart + visibleHeight;
         for (int i = childIndex; i < rows.size(); i++) {
            NewSettingRow child = (NewSettingRow)rows.get(i);
            child.clipTop = child.clipTop < 0 ? childStart : Math.max(child.clipTop, childStart);
            child.clipBottom = Math.min(child.clipBottom, clipBottom);
         }

         return headerHeight + visibleHeight;
      } else if (setting instanceof StringValue) {
         StringValue stringValue = (StringValue)setting;
         int availableWidth = Math.max(120, this.getWidth() - NEW_SIDEBAR_WIDTH - 16 - 26 - indent);
         if (this.useNewStringWrapLayout(stringValue, availableWidth)) {
            boolean expanded = this.isNewStringExpanded(stringValue);
            float expansion = this.animateStringExpansion(stringValue);
            int headerHeight = NEW_ROW_HEIGHT;
            NewSettingRow header = new NewSettingRow(stringValue, indent, headerHeight, expansion, true, false);
            header.y = y;
            rows.add(header);
            int childStart = y + headerHeight;
            int childIndex = rows.size();
            int optionsHeight = this.getNewStringOptionsHeight(stringValue, availableWidth);
            if (expanded || expansion > 0.0005F) {
               NewSettingRow optionsRow = new NewSettingRow(stringValue, indent, optionsHeight, expansion, false, true);
               optionsRow.y = childStart;
               rows.add(optionsRow);
            }

            int visibleHeight = optionsHeight <= 0 ? 0 : Math.max(0, Math.min(optionsHeight, Math.round((float)optionsHeight * expansion)));
            int clipBottom = childStart + visibleHeight;
            for (int i = childIndex; i < rows.size(); i++) {
               NewSettingRow child = (NewSettingRow)rows.get(i);
               child.clipTop = child.clipTop < 0 ? childStart : Math.max(child.clipTop, childStart);
               child.clipBottom = Math.min(child.clipBottom, clipBottom);
            }

            return headerHeight + visibleHeight;
         }

         int rowHeight = NEW_ROW_HEIGHT;
         NewSettingRow row = new NewSettingRow(setting, indent, rowHeight, 1.0F);
         row.y = y;
         rows.add(row);
         return rowHeight;
      } else if (setting instanceof NamedOptionSetting) {
         NamedOptionSetting namedSetting = (NamedOptionSetting)setting;
         int availableWidth = Math.max(120, this.getWidth() - NEW_SIDEBAR_WIDTH - 16 - 26 - indent);
         boolean expanded = this.isNewNamedExpanded(namedSetting);
         float expansion = this.animateNamedExpansion(namedSetting);
         int headerHeight = NEW_ROW_HEIGHT;
         NewSettingRow header = new NewSettingRow(namedSetting, indent, headerHeight, expansion, true, false);
         header.y = y;
         rows.add(header);
         int childStart = y + headerHeight;
         int childIndex = rows.size();
         int optionsHeight = this.getNewNamedOptionsHeight(namedSetting, availableWidth);
         if (optionsHeight > 0 && (expanded || expansion > 0.0005F)) {
            NewSettingRow optionsRow = new NewSettingRow(namedSetting, indent, optionsHeight, expansion, false, true);
            optionsRow.y = childStart;
            rows.add(optionsRow);
         }

         int visibleHeight = optionsHeight <= 0 ? 0 : Math.max(0, Math.min(optionsHeight, Math.round((float)optionsHeight * expansion)));
         int clipBottom = childStart + visibleHeight;
         for (int i = childIndex; i < rows.size(); i++) {
            NewSettingRow child = (NewSettingRow)rows.get(i);
            child.clipTop = child.clipTop < 0 ? childStart : Math.max(child.clipTop, childStart);
            child.clipBottom = Math.min(child.clipBottom, clipBottom);
         }

         return headerHeight + visibleHeight;
      } else if (setting instanceof MultiOptionSetting || setting instanceof MultiModeSetting) {
         int availableWidth = Math.max(120, this.getWidth() - NEW_SIDEBAR_WIDTH - 16 - 26 - indent);
         boolean expanded = this.isNewMultiExpanded(setting);
         float expansion = this.animateMultiExpansion(setting);
         int headerHeight = NEW_ROW_HEIGHT;
         NewSettingRow header = new NewSettingRow(setting, indent, headerHeight, expansion, true, false);
         header.y = y;
         rows.add(header);
         int childStart = y + headerHeight;
         int childIndex = rows.size();
         int optionsHeight = this.getNewMultiOptionsHeight(setting, availableWidth);
         if (optionsHeight > 0 && (expanded || expansion > 0.0005F)) {
            NewSettingRow optionsRow = new NewSettingRow(setting, indent, optionsHeight, expansion, false, true);
            optionsRow.y = childStart;
            rows.add(optionsRow);
         }

         int visibleHeight = optionsHeight <= 0 ? 0 : Math.max(0, Math.min(optionsHeight, Math.round((float)optionsHeight * expansion)));
         int clipBottom = childStart + visibleHeight;
         for (int i = childIndex; i < rows.size(); i++) {
            NewSettingRow child = (NewSettingRow)rows.get(i);
            child.clipTop = child.clipTop < 0 ? childStart : Math.max(child.clipTop, childStart);
            child.clipBottom = Math.min(child.clipBottom, clipBottom);
         }

         return headerHeight + visibleHeight;
      } else if (setting instanceof DynamicSettingList) {
         DynamicSettingList list = (DynamicSettingList)setting;
         NewSettingRow header = new NewSettingRow(list, indent, NEW_ROW_HEIGHT, 1.0F);
         header.y = y;
         rows.add(header);
         int cursor = y + NEW_ROW_HEIGHT;
         List entries = list.getEntries();
         if (entries != null) {
            for (int i = 0; i < entries.size(); i++) {
               Object object = entries.get(i);
               if (object instanceof Setting) {
                  Setting entry = (Setting)object;
                  if (entry.isVisible()) {
                     if (entry instanceof TextInputSetting) {
                        NewSettingRow entryRow = new NewSettingRow(entry, indent + 16, NEW_ROW_HEIGHT, 1.0F);
                        entryRow.listOwner = list;
                        entryRow.entryIndex = i;
                        entryRow.y = cursor;
                        rows.add(entryRow);
                        cursor += NEW_ROW_HEIGHT;
                     } else {
                        int before = rows.size();
                        int used = this.layoutNewSettingItem(entry, module, rows, indent + 16, cursor);
                        if (rows.size() > before) {
                           NewSettingRow topRow = (NewSettingRow)rows.get(before);
                           topRow.listOwner = list;
                           topRow.entryIndex = i;
                        }

                        cursor += used;
                     }
                  }
               }
            }
         }

         return cursor - y;
      } else if (setting instanceof TextInputSetting || setting instanceof KeybindSetting) {
         NewSettingRow row = new NewSettingRow(setting, indent, NEW_ROW_HEIGHT, 1.0F);
         row.y = y;
         rows.add(row);
         return NEW_ROW_HEIGHT;
      } else if (setting instanceof RangeSetting) {
         RangeSetting rangeSetting = (RangeSetting)setting;
         this.newRangeSettingOwners.put(rangeSetting.min, rangeSetting);
         this.newRangeSettingOwners.put(rangeSetting.max, rangeSetting);
         NewSettingRow minRow = new NewSettingRow(rangeSetting.min, indent, NEW_ROW_HEIGHT, 1.0F);
         minRow.y = y;
         rows.add(minRow);
         NewSettingRow maxRow = new NewSettingRow(rangeSetting.max, indent, NEW_ROW_HEIGHT, 1.0F);
         maxRow.y = y + NEW_ROW_HEIGHT;
         rows.add(maxRow);
         return NEW_ROW_HEIGHT * 2;
      } else {
         int rowHeight = this.getNewSettingHeight(setting, indent);
         NewSettingRow row = new NewSettingRow(setting, indent, rowHeight, 1.0F);
         row.y = y;
         rows.add(row);
         return rowHeight;
      }
   }

   private void drawNewSwitch(int x, int y, int width, int height, boolean on, boolean hovered, Object key) {
      float progress = this.animateNew(this.newSwitchAnimations, key, on ? 1.0F : 0.0F, 16.0F);
      float hover = this.animateNew(this.newHoverAnimations, "switchHover#" + key.hashCode(), hovered ? 1.0F : 0.0F, 18.0F);
      int onColor = newEnabledColor();
      int offColor = newColorMix(newDisabledColor(), 0xFFFFFFFF, 0.10F * hover);
      int trackColor = newColorMix(offColor, onColor, progress);
      RoundRectShader.getInstance().drawRoundedRect2((float)x, (float)y, (float)width, (float)height, height / 2.0F, trackColor);
      float knob = height - 6.0F;
      float travel = (float)(width - 6) - knob;
      float knobX = (float)x + 3.0F + travel * progress;
      float knobSize = knob * (1.0F + 0.07F * hover);
      float knobY = (float)y + ((float)height - knobSize) / 2.0F;
      if (progress > 0.01F) {
         RoundRectShader.getInstance().drawRoundedRect2(knobX - 0.8F, knobY - 0.8F, knobSize + 1.6F, knobSize + 1.6F, (knobSize + 1.6F) / 2.0F, newWithAlpha(onColor, 0.35F * progress));
      }

      int knobColor = newColorMix(newTextColor(), 0xFFFFFFFF, 0.86F + 0.14F * hover);
      RoundRectShader.getInstance().drawRoundedRect2(knobX, knobY, knobSize, knobSize, knobSize / 2.0F, knobColor);
   }

   private void drawNewInfoIcon(int x, int y) {
      RoundRectShader shader = RoundRectShader.getInstance();
      int iconColor = newMutedTextColor();
      shader.drawRoundedOutline2((float)x, (float)y, 12.0F, 12.0F, 6.0F, 1.15F, iconColor);
      float centerX = (float)x + 6.0F;
      shader.drawRoundedRect2(centerX - 0.9F, (float)y + 3.05F, 1.8F, 1.8F, 0.9F, iconColor);
      shader.drawRoundedRect2(centerX - 0.9F, (float)y + 5.55F, 1.8F, 3.85F, 0.9F, iconColor);
   }

   private void applyNewSettingsClip() {
      int contentX = NEW_SIDEBAR_WIDTH + 16;
      int contentRight = this.getWidth() - 26;
      int rowsTop = 138;
      int rowsBottom = this.getHeight() - 14;
      GL11.glEnable(GL11.GL_SCISSOR_TEST);
      RenderUtil.scissorRectScaled(
         (float)(this.getX() + contentX - 8), (float)(this.getY() + rowsTop), (float)(this.getX() + contentRight + 26), (float)(this.getY() + rowsBottom), 1.0
      );
   }

   private void drawNewDoubleEditor(int right, int y, int rowHeight) {
      CustomFontUtil body = FontManager.rubikGuiBody;
      RoundRectShader shader = RoundRectShader.getInstance();
      int boxWidth = NEW_DOUBLE_EDITOR_WIDTH;
      int boxHeight = 24;
      int boxX = right - boxWidth;
      int boxY = y + (rowHeight - boxHeight) / 2;
      shader.drawRoundedRect2((float)boxX, (float)boxY, (float)boxWidth, (float)boxHeight, 6.0F, newInputColor());
      shader.drawRoundedOutline2((float)boxX + 0.5F, (float)boxY + 0.5F, (float)boxWidth - 1.0F, (float)boxHeight - 1.0F, 5.5F, 1.0F, newAccentColor());
      String text = this.newEditingDoubleText == null ? "" : this.newEditingDoubleText;
      int caret = Math.max(0, Math.min(text.length(), this.newEditingDoubleCaret));
      int anchor = Math.max(0, Math.min(text.length(), this.newEditingDoubleSelectionAnchor));
      int padding = 8;
      int textHeight = (int)body.getFontHeight();
      int textY = boxY + (boxHeight - textHeight) / 2 + 1;
      double caretPixel = body.getStringWidth(text.substring(0, caret));
      int contentWidth = boxWidth - padding * 2;
      float targetScroll = this.newEditingDoubleScroll;
      if (caretPixel - (double)targetScroll > (double)contentWidth) {
         targetScroll = (float)(caretPixel - (double)contentWidth);
      }

      if (caretPixel - (double)targetScroll < 0.0) {
         targetScroll = (float)caretPixel;
      }

      targetScroll = Math.max(0.0F, targetScroll);
      this.newEditingDoubleScroll += (targetScroll - this.newEditingDoubleScroll) * 0.45F;
      if (Math.abs(targetScroll - this.newEditingDoubleScroll) < 0.3F) {
         this.newEditingDoubleScroll = targetScroll;
      }

      int textX = boxX + padding - Math.round(this.newEditingDoubleScroll);
      int selectionStart = Math.min(caret, anchor);
      int selectionEnd = Math.max(caret, anchor);
      GL11.glEnable(GL11.GL_SCISSOR_TEST);
      RenderUtil.scissorRectScaled(
         (float)(this.getX() + boxX + padding),
         (float)(this.getY() + boxY + 1),
         (float)(this.getX() + boxX + boxWidth - padding),
         (float)(this.getY() + boxY + boxHeight - 1),
         1.0
      );
      if (selectionStart != selectionEnd) {
         double selStart = (double)textX + body.getStringWidth(text.substring(0, selectionStart));
         double selEnd = (double)textX + body.getStringWidth(text.substring(0, selectionEnd));
         RenderUtil.drawRect(selStart, textY - 1.0, selEnd, textY + textHeight - 1.0, newWithAlpha(newAccentColor(), 0.47F));
      }

      if (text.isEmpty()) {
         body.drawString("0", textX, textY, newMutedTextColor());
      } else {
         body.drawString(text, textX, textY, newTextColor());
      }

      if (selectionStart == selectionEnd && (System.currentTimeMillis() - this.newEditingDoubleEditTime) % 1000L < 550L) {
         double caretX = (double)textX + caretPixel;
         RenderUtil.drawRect(caretX, textY - 1.0, caretX + 1.0, textY + textHeight - 1.0, newTextColor());
      }

      this.applyNewSettingsClip();
   }

   private void drawNewHierarchyGuides(NewSettingRow row, int left, int y) {
      if (row.depth <= 0) {
         return;
      }

      RoundRectShader shader = RoundRectShader.getInstance();
      int baseLeft = left - row.indent;

      for (int level = 1; level <= row.depth; level++) {
         int guideX = baseLeft + (level - 1) * 16 + 4;
         boolean immediate = level == row.depth;
         int guideColor = newWithAlpha(newAccentColor(), immediate ? 0.42F : 0.20F);
         shader.drawRoundedRect2((float)guideX, (float)y, 2.0F, (float)row.height, 1.0F, guideColor);
      }

      int immediateGuideX = baseLeft + (row.depth - 1) * 16 + 6;
      int targetX = left + 1;
      int tickY = y + row.height / 2 - (row.setting instanceof SettingGroup ? 2 : 0);
      if (targetX > immediateGuideX && !row.panelOptions) {
         shader.drawRoundedRect2(
            (float)immediateGuideX, (float)tickY, (float)(targetX - immediateGuideX), 1.0F, 0.0F, newWithAlpha(newAccentColor(), 0.30F)
         );
      }
   }

   private void drawNewSettingRow(NewSettingRow row, int left, int right, int y, int mouseX, int mouseY) {
      Setting setting = row.setting;
      CustomFontUtil body = FontManager.rubikGuiBody;
      RoundRectShader shader = RoundRectShader.getInstance();
      this.drawNewHierarchyGuides(row, left, y);
      if (row.panelOptions && setting instanceof StringValue) {
         this.drawNewStringOptions((StringValue)setting, left, right, y, mouseX, mouseY);
         this.drawNewSettingDivider(row, left, right, y);
         return;
      }

      if (row.panelOptions && setting instanceof NamedOptionSetting) {
         this.drawNewNamedOptions((NamedOptionSetting)setting, left, right, y, mouseX, mouseY);
         this.drawNewSettingDivider(row, left, right, y);
         return;
      }

      if (row.panelOptions && (setting instanceof MultiOptionSetting || setting instanceof MultiModeSetting)) {
         this.drawNewMultiOptions(setting, left, right, y, mouseX, mouseY);
         this.drawNewSettingDivider(row, left, right, y);
         return;
      }

      if (setting instanceof DynamicSettingList) {
         this.drawNewDynamicListHeader((DynamicSettingList)setting, row, left, right, y, mouseX, mouseY);
         this.drawNewSettingDivider(row, left, right, y);
         return;
      }

      if (setting instanceof TextInputSetting) {
         this.drawNewTextInputRow((TextInputSetting)setting, row, left, right, y, mouseX, mouseY);
         this.drawNewSettingDivider(row, left, right, y);
         return;
      }

      if (setting instanceof SettingGroup) {
         SettingGroup group = (SettingGroup)setting;
         boolean hovered = newInside(left, y, right, y + row.height - 4, mouseX, mouseY);
         float hover = this.animateNew(this.newHoverAnimations, "groupHover#" + System.identityHashCode(group), hovered ? 1.0F : 0.0F, 18.0F);
         int color = newColorMix(newAccentColor(), newAccentBrightColor(), hover);
         float expanded = row.groupExpansion;
         int arrowCx = left + 4;
         int arrowCy = y + row.height / 2 - 2;
         GL11.glPushMatrix();
         GL11.glTranslatef((float)arrowCx, (float)arrowCy, 0.0F);
         GL11.glRotatef(90.0F * expanded, 0.0F, 0.0F, 1.0F);
         RenderUtil.drawLine2(-2, -3, 2, 0, 1.4F, color);
         RenderUtil.drawLine2(2, 0, -2, 3, 1.4F, color);
         GL11.glPopMatrix();

         String label = group.getDisplayName();
         int labelX = left + 14;
         int labelY = y + (row.height - 4 - (int)FontManager.rubikGuiBold.getFontHeight()) / 2 + 1;
         FontManager.rubikGuiBold.drawString(label, labelX, labelY, color);
         int lineStart = labelX + (int)FontManager.rubikGuiBold.getStringWidth(label) + 10;
         int lineEnd = row.listOwner != null ? right - 32 : right - 4;
         if (lineStart < lineEnd) {
            shader.drawRoundedRect2((float)lineStart, (float)(arrowCy), (float)(lineEnd - lineStart), 1.0F, 0.0F, newWithAlpha(newAccentColor(), 0.24F * (0.75F + 0.25F * hover)));
         }

         if (group.hasDescription() && newInside(labelX, y, labelX + (int)FontManager.rubikGuiBold.getStringWidth(label), y + row.height - 4, mouseX, mouseY)) {
            this.newHoverDescription = group;
            this.newHoverDescriptionText = group.getDescription();
         }

         this.newHitTargets.add(new NewHitTarget(HIT_GROUP, left, y, right, y + row.height - 4, group));
         if (row.listOwner != null) {
            this.drawNewDynamicRemoveButton(row, right, y, row.height - 4, mouseX, mouseY);
         }

         return;
      }

      CustomFontUtil titleFont = body;
      String label = setting.getDisplayName();
      int labelX = left + 2;
      int textY = y + (row.height - (int)titleFont.getFontHeight()) / 2 + 1;
      boolean rowHovered = newInside(left, y, right, y + row.height, mouseX, mouseY);
      float rowHover = this.animateNew(this.newHoverAnimations, "rowHover#" + System.identityHashCode(setting), rowHovered ? 1.0F : 0.0F, 18.0F);
      if (rowHover > 0.01F) {
         shader.drawRoundedRect2((float)(left - 4), (float)(y + 2), (float)(right - left + 8), (float)(row.height - 4), 6.0F, newWithAlpha(newAccentColor(), 0.065F * rowHover));
      }

      if (setting instanceof BooleanValue) {
         BooleanValue booleanValue = (BooleanValue)setting;
         titleFont.drawString(label, labelX, textY, newColorMix(newTextColor(), 0xFFFFFFFF, rowHover));
         int infoX = labelX + (int)titleFont.getStringWidth(label) + 10;
         if (booleanValue.hasDescription()) {
            this.drawNewInfoIcon(infoX, y + (row.height - 12) / 2);
            if (newInside(infoX, y + (row.height - 12) / 2, infoX + 12, y + (row.height - 12) / 2 + 12, mouseX, mouseY)) {
               this.newHoverDescription = booleanValue;
               this.newHoverDescriptionText = booleanValue.getDescription();
            }
         }

         int switchW = 42;
         int switchX = right - switchW;
         int switchY = y + (row.height - 22) / 2;
         boolean switchHovered = newInside(switchX - 4, switchY - 4, switchX + switchW + 4, switchY + 26, mouseX, mouseY);
         this.drawNewSwitch(switchX, switchY, switchW, 22, booleanValue.getValue(), switchHovered, booleanValue);
         this.newHitTargets.add(new NewHitTarget(HIT_BOOLEAN, left, y, right, y + row.height, booleanValue));
      } else if (setting instanceof DoubleValue) {
         DoubleValue doubleValue = (DoubleValue)setting;
         boolean hovered = rowHovered;
         titleFont.drawString(label, labelX, textY, newColorMix(newTextColor(), 0xFFFFFFFF, rowHover));
         int decimalPlaces = doubleValue.getDecimalPlaces();
         double value = doubleValue.getValue();
         String valueText = decimalPlaces <= 0 ? String.valueOf(Math.round(value)) : String.format(Locale.ROOT, "%." + decimalPlaces + "f", value);
         int valueW = (int)titleFont.getStringWidth(valueText);
         int trackW = 150;
         int trackX = right - 80 - trackW;
         double minValue = doubleValue.getMinValue();
         double maxValue = doubleValue.getMaxValue();
         float ratio = maxValue > minValue ? (float)((value - minValue) / (maxValue - minValue)) : 0.0F;
         ratio = Math.max(0.0F, Math.min(1.0F, ratio));
         float sliderSpeed = this.newDraggingDouble == doubleValue ? 34.0F : 18.0F;
         ratio = this.animateNew(this.newSliderAnimations, doubleValue, ratio, sliderSpeed);
         float knobHover = this.animateNew(this.newHoverAnimations, "knobHover#" + System.identityHashCode(doubleValue), hovered ? 1.0F : 0.0F, 20.0F);
         if (ClientManagers.moduleManager.clickGui.isClassicStyle()) {
            int sliderHeight = 16;
            int sliderY = y + (row.height - sliderHeight) / 2;
            int borderColor = newColorMix(newBorderColor(), newColorMix(newBorderColor(), 0xFFFFFFFF, 0.22F), Math.max(rowHover, knobHover));
            shader.drawRoundedRect2((float)trackX, (float)sliderY, (float)trackW, (float)sliderHeight, 3.0F, newInputColor());
            shader.drawRoundedOutline2(
               (float)trackX + 0.5F, (float)sliderY + 0.5F, (float)trackW - 1.0F, (float)sliderHeight - 1.0F, 2.5F, 1.0F, borderColor
            );
            if (ratio > 0.0F) {
               float fillWidth = Math.max(1.0F, (float)(trackW - 4) * ratio);
               shader.drawRoundedRect2(
                  (float)(trackX + 2), (float)(sliderY + 2), fillWidth, (float)(sliderHeight - 4), 1.5F, newColorMix(newAccentColor(), newAccentBrightColor(), knobHover)
               );
            }
         } else {
            int trackY = y + row.height / 2 - 2;
            int trackColor = newColorMix(newOpaque(newBackgroundColor()), newTextColor(), 0.16F);
            shader.drawRoundedRect2((float)trackX, (float)trackY, (float)trackW, 4.0F, 2.0F, trackColor);
            if (ratio > 0.0F) {
               shader.drawRoundedRect2((float)trackX, (float)trackY, (float)Math.max(2.0F, trackW * ratio), 4.0F, 2.0F, newColorMix(newAccentColor(), newAccentBrightColor(), knobHover));
            }

            float knobSize = 8.5F + 1.5F * knobHover;
            float knobX = (float)trackX + (float)trackW * ratio - knobSize / 2.0F;
            shader.drawRoundedRect2(knobX, (float)(trackY + 2) - knobSize / 2.0F, knobSize, knobSize, knobSize / 2.0F, newColorMix(newTextColor(), 0xFFFFFFFF, 0.72F + 0.28F * knobHover));
         }
         boolean editing = this.newEditingDouble == doubleValue;
         int valueHitLeft = editing ? right - NEW_DOUBLE_EDITOR_WIDTH : Math.max(trackX + trackW + 8, right - Math.max(16, valueW) - 6);
         boolean valueHovered = newInside(valueHitLeft, y, right + 4, y + row.height, mouseX, mouseY);
         float valueHover = this.animateNew(this.newHoverAnimations, "doubleValueHover#" + System.identityHashCode(doubleValue), valueHovered && !editing ? 1.0F : 0.0F, 18.0F);
         if (editing) {
            this.drawNewDoubleEditor(right, y, row.height);
         } else {
            if (valueHover > 0.01F) {
               int highlightLeft = valueHitLeft;
               shader.drawRoundedRect2((float)highlightLeft, (float)(y + (row.height - 24) / 2), (float)(right + 4 - highlightLeft), 24.0F, 6.0F, newWithAlpha(newAccentColor(), 0.08F * valueHover));
            }

            titleFont.drawString(valueText, right - valueW, textY, newColorMix(newDimTextColor(), newTextColor(), Math.max(rowHover, valueHover)));
         }

         this.newHitTargets.add(new NewHitTarget(HIT_DOUBLE, trackX - 8, y, trackX + trackW + 8, y + row.height, doubleValue, null, trackX, trackW));
         this.newHitTargets.add(new NewHitTarget(HIT_DOUBLE_VALUE, valueHitLeft, y, right + 4, y + row.height, doubleValue));
      } else if (setting instanceof StringValue) {
         StringValue stringValue = (StringValue)setting;
         if (row.panelHeader) {
            this.drawNewStringHeader(stringValue, row, left, right, y, rowHover, rowHovered, mouseX, mouseY);
            if (row.groupExpansion <= 0.001F) {
               this.drawNewSettingDivider(row, left, right, y);
            }

            return;
         }

         String[] options = stringValue.getOptions();
         if (options == null) {
            options = new String[0];
         }

         int pillH = 24;
         int pillY = y + (row.height - pillH) / 2;
         int gap = 6;
         int total = 0;
         int[] widths = new int[options.length];

         for (int i = 0; i < options.length; i++) {
            String option = SettingNameManager.displayOption(stringValue, options[i]);
            widths[i] = Math.max(34, (int)titleFont.getStringWidth(option) + 18);
            total += widths[i];
         }

         if (options.length > 1) {
            total += gap * (options.length - 1);
         }

         titleFont.drawString(label, labelX, textY, newColorMix(newTextColor(), 0xFFFFFFFF, rowHover));
         int pillX = right - total;
         for (int i = 0; i < options.length; i++) {
            String option = SettingNameManager.displayOption(stringValue, options[i]);
            boolean selected = options[i].equals(stringValue.getSelectedValue());
            boolean hovered = newInside(pillX, pillY, pillX + widths[i], pillY + pillH, mouseX, mouseY);
            String animKey = "strPill#" + System.identityHashCode(stringValue) + "#" + i;
            float hover = this.animateNew(this.newHoverAnimations, "pillHover#" + System.identityHashCode(stringValue) + "#" + i, hovered ? 1.0F : 0.0F, 18.0F);
            float selection = this.animateNew(this.newSwitchAnimations, animKey, selected ? 1.0F : 0.0F, 16.0F);
            int baseFill = newColorMix(newSurfaceColor(), newSurfaceHoverColor(), hover);
            int pillFill = newColorMix(baseFill, newAccentColor(), selection);
            int pillText = newColorMix(newDimTextColor(), newColorMix(newTextColor(), 0xFFFFFFFF, 0.65F), selection);
            shader.drawRoundedRect2((float)pillX, (float)pillY, (float)widths[i], (float)pillH, 6.0F, pillFill);
            titleFont.drawString(option, pillX + (widths[i] - (int)titleFont.getStringWidth(option)) / 2, pillY + (pillH - (int)titleFont.getFontHeight()) / 2 + 1, pillText);
            this.newHitTargets.add(new NewHitTarget(HIT_STRING, pillX, pillY, pillX + widths[i], pillY + pillH, stringValue, options[i]));
            pillX += widths[i] + gap;
         }
      } else if (setting instanceof NamedOptionSetting) {
         NamedOptionSetting namedSetting = (NamedOptionSetting)setting;
         if (row.panelHeader) {
            this.drawNewNamedHeader(namedSetting, row, left, right, y, rowHover, mouseX, mouseY);
            if (row.groupExpansion <= 0.001F) {
               this.drawNewSettingDivider(row, left, right, y);
            }

            return;
         }
      } else if (setting instanceof MultiOptionSetting || setting instanceof MultiModeSetting) {
         if (row.panelHeader) {
            this.drawNewMultiHeader(setting, row, left, right, y, rowHover, mouseX, mouseY);
            if (row.groupExpansion <= 0.001F) {
               this.drawNewSettingDivider(row, left, right, y);
            }

            return;
         }

         setting.setRenderFont(FontManager.consolas30);
         setting.render(mouseX, mouseY, left, y + 4, right - left, row.height, FontManager.consolas30, true);
         this.newHitTargets.add(new NewHitTarget(HIT_FALLBACK, left, y, right, y + row.height, setting));
      } else if (setting instanceof KeybindSetting) {
         this.drawNewKeybindRow((KeybindSetting)setting, row, left, right, y, rowHover, rowHovered, mouseX, mouseY);
      } else {
         setting.setRenderFont(FontManager.consolas30);
         setting.render(mouseX, mouseY, left, y + 4, right - left, row.height, FontManager.consolas30, true);
         this.newHitTargets.add(new NewHitTarget(HIT_FALLBACK, left, y, right, y + row.height, setting));
      }

      this.drawNewSettingDivider(row, left, right, y);
   }

   private void drawNewSettingDivider(NewSettingRow row, int left, int right, int y) {
      RoundRectShader shader = RoundRectShader.getInstance();
      if (row.depth == 0) {
         shader.drawRoundedRect2((float)left, (float)(y + row.height - 1), (float)(right - left), 1.0F, 0.0F, newLineColor());
      } else {
         int dividerLeft = left + 2;
         int dividerRight = right - 10;
         if (dividerRight > dividerLeft) {
            shader.drawRoundedRect2(
               (float)dividerLeft,
               (float)(y + row.height - 1),
               (float)(dividerRight - dividerLeft),
               1.0F,
               0.0F,
               newWithAlpha(newLineColor(), 0.70F)
            );
         }
      }
   }

   private String trimToWidth(CustomFontUtil font, String text, int maxWidth) {
      if (text == null) {
         return "";
      }

      if (maxWidth <= 0 || font.getStringWidth(text) <= (float)maxWidth) {
         return text;
      }

      String ellipsis = "...";
      int ellipsisWidth = (int)font.getStringWidth(ellipsis);
      if (maxWidth <= ellipsisWidth) {
         return "";
      }

      int end = text.length();
      while (end > 0 && (int)font.getStringWidth(text.substring(0, end)) + ellipsisWidth > maxWidth) {
         end--;
      }

      return text.substring(0, end) + ellipsis;
   }

   private void drawNewStringHeader(
      StringValue stringValue,
      NewSettingRow row,
      int left,
      int right,
      int y,
      float rowHover,
      boolean rowHovered,
      int mouseX,
      int mouseY
   ) {
      CustomFontUtil titleFont = FontManager.rubikGuiBody;
      RoundRectShader shader = RoundRectShader.getInstance();
      String label = stringValue.getDisplayName();
      int labelX = left + 2;
      int textY = y + (row.height - (int)titleFont.getFontHeight()) / 2 + 1;
      titleFont.drawString(label, labelX, textY, newColorMix(newTextColor(), 0xFFFFFFFF, rowHover));

      String selected = stringValue.getSelectedValue();
      String selectedDisplay = selected == null || selected.isEmpty() ? "None" : SettingNameManager.displayOption(stringValue, selected);
      int arrowRight = right - 6;
      int arrowCx = arrowRight - 5;
      int arrowCy = y + row.height / 2 - 1;
      int pillH = 24;
      int pillY = y + (row.height - pillH) / 2;
      int valueRight = arrowCx - 12;
      int valueMaxWidth = Math.max(40, valueRight - (labelX + (int)titleFont.getStringWidth(label) + 12) - 8);
      String valueText = this.trimToWidth(titleFont, selectedDisplay, valueMaxWidth);
      int valueW = (int)titleFont.getStringWidth(valueText);
      int pillW = Math.min(valueMaxWidth + 16, valueW + 16);
      int pillX = valueRight - pillW;
      int pillFill = newWithAlpha(newAccentColor(), 0.16F + 0.1F * rowHover);
      int pillTextColor = newColorMix(newAccentColor(), newAccentBrightColor(), rowHover);
      shader.drawRoundedRect2((float)pillX, (float)pillY, (float)pillW, (float)pillH, 6.0F, pillFill);
      titleFont.drawString(valueText, pillX + (pillW - valueW) / 2, pillY + (pillH - (int)titleFont.getFontHeight()) / 2 + 1, pillTextColor);

      int arrowColor = newColorMix(newMutedTextColor(), newAccentBrightColor(), rowHover);
      GL11.glPushMatrix();
      GL11.glTranslatef((float)arrowCx, (float)arrowCy, 0.0F);
      GL11.glRotatef(90.0F * row.groupExpansion, 0.0F, 0.0F, 1.0F);
      RenderUtil.drawLine2(-2, -3, 2, 0, 1.4F, arrowColor);
      RenderUtil.drawLine2(2, 0, -2, 3, 1.4F, arrowColor);
      GL11.glPopMatrix();

      if (stringValue.hasDescription() && newInside(labelX, y, labelX + (int)titleFont.getStringWidth(label), y + row.height, mouseX, mouseY)) {
         this.newHoverDescription = stringValue;
         this.newHoverDescriptionText = stringValue.getDescription();
      }

      this.newHitTargets.add(new NewHitTarget(HIT_STRING, left, y, right + 4, y + row.height, stringValue, "__TOGGLE__"));
   }

   private void drawNewStringOptions(StringValue stringValue, int left, int right, int y, int mouseX, int mouseY) {
      this.drawNewPillGrid(stringValue, HIT_STRING, left, right, y, mouseX, mouseY);
   }

   private boolean isNewPillSelected(Setting setting, int hitKind, String hitText, int sourceIndex) {
      if (hitKind == HIT_STRING) {
         String selected = ((StringValue)setting).getSelectedValue();
         return hitText != null && hitText.equals(selected);
      } else if (hitKind == HIT_NAMED_OPTION) {
         EnumSettingOption[] options = ((NamedOptionSetting)setting).getOptions();
         return options != null
            && sourceIndex >= 0
            && sourceIndex < options.length
            && options[sourceIndex] != null
            && options[sourceIndex].equals(((NamedOptionSetting)setting).getSelectedOption());
      } else {
         return this.isNewMultiOptionSelected(setting, sourceIndex);
      }
   }

   /**
    * Draws a wrapped option pill grid using cached geometry, one batched rounded-rect pass for all
    * pill backgrounds and one batched text pass for all labels. This keeps large expanded lists
    * (e.g. 198 blocks) to a handful of GL draw calls instead of hundreds per frame.
    */
   private void drawNewPillGrid(Setting setting, int hitKind, int left, int right, int y, int mouseX, int mouseY) {
      NewPillGrid grid = this.getNewPillGrid(setting, Math.max(120, right - left));
      if (grid.count <= 0) {
         return;
      }

      CustomFontUtil titleFont = FontManager.rubikGuiBody;
      RoundRectShader shader = RoundRectShader.getInstance();
      int chipsX = left + 2;
      int pillYBase = y + 4;
      int pillH = 24;
      int surface = newSurfaceColor();
      int surfaceHover = newSurfaceHoverColor();
      int accent = newAccentColor();
      int dimText = newDimTextColor();
      int textColor = newTextColor();
      int brightText = newColorMix(textColor, 0xFFFFFFFF, 0.65F);
      int id = System.identityHashCode(setting);
      String selectionPrefix = hitKind == HIT_STRING ? "strPill#" : (hitKind == HIT_NAMED_OPTION ? "namedPill#" : "multiPill#");
      String hoverPrefix = hitKind == HIT_STRING ? "pillHover#" : (hitKind == HIT_NAMED_OPTION ? "namedPillHover#" : "multiPillHover#");
      int stableUnselected = 0;
      int stableSelected = 0;
      int animating = 0;

      for (int i = 0; i < grid.count; i++) {
         int pillX = chipsX + grid.xs[i];
         int pillY = pillYBase + grid.ys[i];
         int pillW = grid.widths[i];
         int sourceIndex = grid.sourceIndices[i];
         boolean selected = this.isNewPillSelected(setting, hitKind, grid.hitTexts[i], sourceIndex);
         boolean hovered = newInside(pillX, pillY, pillX + pillW, pillY + pillH, mouseX, mouseY);
         float hover = this.animateNew(this.newHoverAnimations, hoverPrefix + id + "#" + sourceIndex, hovered ? 1.0F : 0.0F, 18.0F);
         float selection = this.animateNew(this.newSwitchAnimations, selectionPrefix + id + "#" + sourceIndex, selected ? 1.0F : 0.0F, 16.0F);
         grid.hoverValues[i] = hover;
         grid.selectionValues[i] = selection;
         grid.textColors[i] = newColorMix(dimText, brightText, selection);
         if (hover <= 0.001F && selection <= 0.001F) {
            stableUnselected++;
         } else if (hover <= 0.001F && selection >= 0.999F) {
            stableSelected++;
         } else {
            animating++;
         }
      }

      if (stableUnselected > 0) {
         shader.beginRoundedRectBatch(6.0F, surface);
         for (int i = 0; i < grid.count; i++) {
            if (grid.hoverValues[i] <= 0.001F && grid.selectionValues[i] <= 0.001F) {
               shader.queueRoundedRect(
                  (float)(chipsX + grid.xs[i]), (float)(pillYBase + grid.ys[i]), (float)grid.widths[i], (float)pillH
               );
            }
         }
         shader.endRoundedRectBatch();
      }

      if (stableSelected > 0) {
         shader.beginRoundedRectBatch(6.0F, accent);
         for (int i = 0; i < grid.count; i++) {
            if (grid.hoverValues[i] <= 0.001F && grid.selectionValues[i] >= 0.999F) {
               shader.queueRoundedRect(
                  (float)(chipsX + grid.xs[i]), (float)(pillYBase + grid.ys[i]), (float)grid.widths[i], (float)pillH
               );
            }
         }
         shader.endRoundedRectBatch();
      }

      if (animating > 0) {
         for (int i = 0; i < grid.count; i++) {
            float hover = grid.hoverValues[i];
            float selection = grid.selectionValues[i];
            boolean stable = (hover <= 0.001F && (selection <= 0.001F || selection >= 0.999F));
            if (!stable) {
               int pillFill = newColorMix(newColorMix(surface, surfaceHover, hover), accent, selection);
               shader.drawRoundedRect2(
                  (float)(chipsX + grid.xs[i]), (float)(pillYBase + grid.ys[i]), (float)grid.widths[i], (float)pillH, 6.0F, pillFill
               );
            }
         }
      }

      int fontHeight = (int)titleFont.getFontHeight();
      titleFont.beginStringBatch();
      for (int i = 0; i < grid.count; i++) {
         int pillX = chipsX + grid.xs[i];
         int pillY = pillYBase + grid.ys[i];
         int pillW = grid.widths[i];
         titleFont.drawStringBatch(grid.labels[i], pillX + (pillW - grid.textWidths[i]) / 2, pillY + (pillH - fontHeight) / 2 + 1, grid.textColors[i]);
         this.newHitTargets.add(new NewHitTarget(hitKind, pillX, pillY, pillX + pillW, pillY + pillH, setting, grid.hitTexts[i]));
      }
      titleFont.endStringBatch();
   }

   private void drawNewDynamicListHeader(DynamicSettingList list, NewSettingRow row, int left, int right, int y, int mouseX, int mouseY) {
      CustomFontUtil body = FontManager.rubikGuiBody;
      RoundRectShader shader = RoundRectShader.getInstance();
      String label = list.getDisplayName();
      int labelX = left + 2;
      int labelW = (int)body.getStringWidth(label);
      int textY = y + (row.height - (int)body.getFontHeight()) / 2 + 1;
      boolean rowHovered = newInside(left, y, right, y + row.height, mouseX, mouseY);
      float rowHover = this.animateNew(this.newHoverAnimations, "rowHover#" + System.identityHashCode(list), rowHovered ? 1.0F : 0.0F, 18.0F);
      if (rowHover > 0.01F) {
         shader.drawRoundedRect2((float)(left - 4), (float)(y + 2), (float)(right - left + 8), (float)(row.height - 4), 6.0F, newWithAlpha(newAccentColor(), 0.065F * rowHover));
      }

      body.drawString(label, labelX, textY, newColorMix(newTextColor(), 0xFFFFFFFF, rowHover));
      int addSize = 24;
      int addX = right - addSize;
      int addY = y + (row.height - addSize) / 2;
      boolean canAdd = list.canAddEntry();
      boolean addHovered = canAdd && newInside(addX, addY, addX + addSize, addY + addSize, mouseX, mouseY);
      float addHover = this.animateNew(this.newHoverAnimations, "dynAdd#" + System.identityHashCode(list), addHovered ? 1.0F : 0.0F, 18.0F);
      int addFill = canAdd
         ? newColorMix(newWithAlpha(newAccentColor(), 0.18F), newAccentColor(), 0.72F * addHover)
         : newWithAlpha(newSurfaceColor(), 0.45F);
      shader.drawRoundedRect2((float)addX, (float)addY, (float)addSize, (float)addSize, 6.0F, addFill);
      int plusColor = canAdd ? newColorMix(newAccentBrightColor(), 0xFFFFFFFF, 0.35F * addHover) : newWithAlpha(newMutedTextColor(), 0.5F);
      int plusCx = addX + addSize / 2;
      int plusCy = addY + addSize / 2;
      shader.drawRoundedRect2((float)(plusCx - 1), (float)(plusCy - 6), 2.0F, 12.0F, 1.0F, plusColor);
      shader.drawRoundedRect2((float)(plusCx - 6), (float)(plusCy - 1), 12.0F, 2.0F, 1.0F, plusColor);
      String countText = list.getEntryCount() + " / " + list.maxEntries;
      int countW = (int)body.getStringWidth(countText);
      body.drawString(countText, addX - 10 - countW, textY, newMutedTextColor());
      if (canAdd) {
         this.newHitTargets.add(new NewHitTarget(HIT_DYNAMIC_ADD, addX - 3, addY - 3, addX + addSize + 3, addY + addSize + 3, list));
      }

      if (list.hasDescription() && newInside(labelX, y, labelX + labelW, y + row.height, mouseX, mouseY)) {
         this.newHoverDescription = list;
         this.newHoverDescriptionText = list.getDescription();
      }
   }

   private void drawNewDynamicRemoveButton(NewSettingRow row, int right, int y, int height, int mouseX, int mouseY) {
      if (row.listOwner == null || row.entryIndex < 0) {
         return;
      }

      RoundRectShader shader = RoundRectShader.getInstance();
      int removeSize = 24;
      int removeX = right - removeSize;
      int removeY = y + (height - removeSize) / 2;
      boolean canRemove = row.listOwner.canRemoveEntry();
      boolean removeHovered = canRemove && newInside(removeX, removeY, removeX + removeSize, removeY + removeSize, mouseX, mouseY);
      float removeHover = this.animateNew(
         this.newHoverAnimations, "dynRemove#" + System.identityHashCode(row.listOwner) + "#" + row.entryIndex, removeHovered ? 1.0F : 0.0F, 18.0F
      );
      int removeFill = canRemove
         ? newColorMix(newColorMix(newSurfaceColor(), newSurfaceHoverColor(), removeHover), 0xFFB45454, 0.55F * removeHover)
         : newWithAlpha(newSurfaceColor(), 0.35F);
      shader.drawRoundedRect2((float)removeX, (float)removeY, (float)removeSize, (float)removeSize, 6.0F, removeFill);
      int minusColor = canRemove ? newColorMix(newMutedTextColor(), 0xFFFFFFFF, 0.30F + 0.70F * removeHover) : newWithAlpha(newMutedTextColor(), 0.35F);
      shader.drawRoundedRect2((float)(removeX + 6), (float)(removeY + 11), 12.0F, 2.0F, 1.0F, minusColor);
      if (canRemove) {
         this.newHitTargets.add(new NewHitTarget(HIT_DYNAMIC_REMOVE, removeX - 2, removeY - 2, removeX + removeSize + 2, removeY + removeSize + 2, row.listOwner, String.valueOf(row.entryIndex)));
      }
   }

   private String getNewTextDisplay(TextInputSetting setting, String raw) {
      String text = raw == null ? "" : raw;
      if (setting != null && setting.isHiddenInput() && text.length() > 0) {
         char[] masked = new char[text.length()];
         for (int i = 0; i < masked.length; i++) {
            masked[i] = '*';
         }

         return new String(masked);
      }

      return text;
   }

   private void drawNewTextInputRow(TextInputSetting textSetting, NewSettingRow row, int left, int right, int y, int mouseX, int mouseY) {
      CustomFontUtil body = FontManager.rubikGuiBody;
      RoundRectShader shader = RoundRectShader.getInstance();
      String label = textSetting.getDisplayName();
      int labelX = left + 2;
      int labelW = (int)body.getStringWidth(label);
      int textY = y + (row.height - (int)body.getFontHeight()) / 2 + 1;
      boolean rowHovered = newInside(left, y, right, y + row.height, mouseX, mouseY);
      float rowHover = this.animateNew(this.newHoverAnimations, "rowHover#" + System.identityHashCode(textSetting), rowHovered ? 1.0F : 0.0F, 18.0F);
      if (rowHover > 0.01F) {
         shader.drawRoundedRect2((float)(left - 4), (float)(y + 2), (float)(right - left + 8), (float)(row.height - 4), 6.0F, newWithAlpha(newAccentColor(), 0.065F * rowHover));
      }

      body.drawString(label, labelX, textY, newColorMix(newTextColor(), 0xFFFFFFFF, rowHover));
      if (row.listOwner != null) {
         this.drawNewDynamicRemoveButton(row, right, y, row.height, mouseX, mouseY);
      }

      int boxH = 24;
      int boxY = y + (row.height - boxH) / 2;
      int boxRight = row.listOwner != null ? right - 32 : right;
      int boxX = Math.max(labelX + labelW + 12, boxRight - 280);
      boxX = Math.min(boxX, boxRight - 60);
      int boxW = Math.max(40, boxRight - boxX);
      boolean editing = this.newEditingTextSetting == textSetting;
      int boxFill = editing ? newColorMix(newInputColor(), newAccentColor(), 0.07F) : newInputColor();
      shader.drawRoundedRect2((float)boxX, (float)boxY, (float)boxW, (float)boxH, 6.0F, boxFill);
      int borderColor = editing ? newAccentColor() : newColorMix(newBorderColor(), newColorMix(newBorderColor(), 0xFFFFFFFF, 0.18F), rowHover);
      shader.drawRoundedOutline2((float)boxX + 0.5F, (float)boxY + 0.5F, (float)boxW - 1.0F, (float)boxH - 1.0F, 5.5F, editing ? 1.0F : 0.8F, borderColor);

      String rawText = editing ? (this.newEditingText == null ? "" : this.newEditingText) : (textSetting.getValue() == null ? "" : textSetting.getValue());
      String text = this.getNewTextDisplay(textSetting, rawText);
      int padding = 8;
      int innerW = Math.max(8, boxW - padding * 2);
      int fontH = (int)body.getFontHeight();
      int textDrawY = boxY + (boxH - fontH) / 2 + 1;
      int caret = editing ? Math.max(0, Math.min(text.length(), this.newEditingTextCaret)) : 0;
      int anchor = editing ? Math.max(0, Math.min(text.length(), this.newEditingTextSelectionAnchor)) : 0;
      float totalWidth = body.getStringWidth(text);
      float caretPixel = editing ? body.getStringWidth(text.substring(0, caret)) : 0.0F;
      if (editing) {
         float targetScroll = this.newEditingTextScroll;
         if (caretPixel - targetScroll > (float)innerW) {
            targetScroll = caretPixel - (float)innerW;
         }

         if (caretPixel - targetScroll < 0.0F) {
            targetScroll = caretPixel;
         }

         targetScroll = Math.max(0.0F, Math.min(Math.max(0.0F, totalWidth - (float)innerW), targetScroll));
         this.newEditingTextScroll += (targetScroll - this.newEditingTextScroll) * 0.45F;
         if (Math.abs(targetScroll - this.newEditingTextScroll) < 0.3F) {
            this.newEditingTextScroll = targetScroll;
         }
      } else {
         this.newEditingTextScroll = 0.0F;
      }

      int start = 0;
      float scroll = editing ? this.newEditingTextScroll : 0.0F;
      while (start < text.length() && body.getStringWidth(text.substring(0, start + 1)) <= scroll) {
         start++;
      }

      int end = start;
      while (end < text.length() && body.getStringWidth(text.substring(start, end + 1)) <= (float)innerW) {
         end++;
      }

      int drawX = boxX + padding;
      if (editing && caret != anchor) {
         int selStart = Math.max(start, Math.min(end, Math.min(caret, anchor)));
         int selEnd = Math.max(start, Math.min(end, Math.max(caret, anchor)));
         if (selEnd > selStart) {
            float selX1 = (float)drawX + body.getStringWidth(text.substring(start, selStart));
            float selX2 = (float)drawX + body.getStringWidth(text.substring(start, selEnd));
            RenderUtil.drawRect(selX1, (float)boxY + 4.0F, selX2, (float)(boxY + boxH - 4), newWithAlpha(newAccentColor(), 0.32F));
         }
      }

      String visibleText = text.substring(start, end);
      body.drawString(visibleText, drawX, textDrawY, editing ? newTextColor() : newDimTextColor());
      if (editing && caret == anchor && (System.currentTimeMillis() - this.newEditingTextEditTime) % 1000L < 550L) {
         int caretInVisible = Math.max(start, Math.min(end, caret));
         float caretX = (float)drawX + body.getStringWidth(text.substring(start, caretInVisible));
         caretX = Math.min(caretX, (float)(boxX + boxW - padding));
         RenderUtil.drawRect(caretX, (float)boxY + 5.0F, caretX + 1.0F, (float)(boxY + boxH - 5), newTextColor());
      }

      this.newHitTargets.add(new NewHitTarget(HIT_TEXT_INPUT, boxX, boxY, boxX + boxW, boxY + boxH, textSetting, null, boxX, boxW));
   }

   private void drawNewKeybindRow(
      KeybindSetting keySetting, NewSettingRow row, int left, int right, int y, float rowHover, boolean rowHovered, int mouseX, int mouseY
   ) {
      CustomFontUtil body = FontManager.rubikGuiBody;
      RoundRectShader shader = RoundRectShader.getInstance();
      String label = keySetting.getDisplayName();
      int labelX = left + 2;
      int labelW = (int)body.getStringWidth(label);
      int textY = y + (row.height - (int)body.getFontHeight()) / 2 + 1;
      body.drawString(label, labelX, textY, newColorMix(newTextColor(), 0xFFFFFFFF, rowHover));
      if (row.listOwner != null) {
         this.drawNewDynamicRemoveButton(row, right, y, row.height, mouseX, mouseY);
      }

      boolean listening = this.newListeningKeybind == keySetting;
      String keyText = listening ? "..." : this.getNewKeybindDisplayName(keySetting);
      int keyW = Math.max(44, (int)body.getStringWidth(keyText) + 20);
      int keyBoxX = right - (row.listOwner != null ? 32 : 0) - keyW;
      int keyBoxY = y + (row.height - 24) / 2;
      boolean keyHovered = newInside(keyBoxX - 4, y, keyBoxX + keyW + 4, y + row.height, mouseX, mouseY);
      float keyHover = this.animateNew(this.newHoverAnimations, "keybindHover#" + System.identityHashCode(keySetting), keyHovered ? 1.0F : 0.0F, 18.0F);
      int boxFill = newColorMix(newInputColor(), newAccentColor(), listening ? 0.22F : 0.10F * keyHover);
      shader.drawRoundedRect2((float)keyBoxX, (float)keyBoxY, (float)keyW, 24.0F, 6.0F, boxFill);
      int borderColor = listening ? newAccentColor() : newColorMix(newBorderColor(), newAccentColor(), 0.35F * keyHover);
      shader.drawRoundedOutline2((float)keyBoxX + 0.5F, (float)keyBoxY + 0.5F, (float)keyW - 1.0F, 23.0F, 5.5F, listening ? 1.0F : 0.8F, borderColor);
      int keyTextColor = listening ? newAccentBrightColor() : newColorMix(newDimTextColor(), newTextColor(), Math.max(rowHover, keyHover));
      body.drawString(keyText, keyBoxX + (keyW - (int)body.getStringWidth(keyText)) / 2, keyBoxY + (24 - (int)body.getFontHeight()) / 2 + 1, keyTextColor);
      this.newHitTargets.add(new NewHitTarget(HIT_KEYBIND_SETTING, keyBoxX - 4, y, keyBoxX + keyW + 4, y + row.height, keySetting));
      if (keySetting.hasDescription() && newInside(labelX, y, labelX + labelW, y + row.height, mouseX, mouseY)) {
         this.newHoverDescription = keySetting;
         this.newHoverDescriptionText = keySetting.getDescription();
      }
   }

   private String getNewKeybindDisplayName(KeybindSetting setting) {
      int keyCode = setting.getKeyCode();
      if (keyCode >= 10000) {
         return "Mouse" + (keyCode - 10000);
      }

      return Keyboard.getKeyName(Math.max(keyCode, 0));
   }

   private void drawNewNamedHeader(
      NamedOptionSetting setting, NewSettingRow row, int left, int right, int y, float rowHover, int mouseX, int mouseY
   ) {
      CustomFontUtil titleFont = FontManager.rubikGuiBody;
      RoundRectShader shader = RoundRectShader.getInstance();
      String label = setting.getDisplayName();
      int labelX = left + 2;
      int textY = y + (row.height - (int)titleFont.getFontHeight()) / 2 + 1;
      titleFont.drawString(label, labelX, textY, newColorMix(newTextColor(), 0xFFFFFFFF, rowHover));

      String selectedDisplay = this.getNewNamedOptionDisplay(setting, setting.getSelectedOption());
      if (selectedDisplay == null) {
         selectedDisplay = "None";
      }

      int arrowRight = right - 6;
      int arrowCx = arrowRight - 5;
      int arrowCy = y + row.height / 2 - 1;
      int pillH = 24;
      int pillY = y + (row.height - pillH) / 2;
      int valueRight = arrowCx - 12;
      int valueMaxWidth = Math.max(40, valueRight - (labelX + (int)titleFont.getStringWidth(label) + 12) - 8);
      String valueText = this.trimToWidth(titleFont, selectedDisplay, valueMaxWidth);
      int valueW = (int)titleFont.getStringWidth(valueText);
      int pillW = Math.min(valueMaxWidth + 16, valueW + 16);
      int pillX = valueRight - pillW;
      int pillFill = newWithAlpha(newAccentColor(), 0.16F + 0.1F * rowHover);
      int pillTextColor = newColorMix(newAccentColor(), newAccentBrightColor(), rowHover);
      shader.drawRoundedRect2((float)pillX, (float)pillY, (float)pillW, (float)pillH, 6.0F, pillFill);
      titleFont.drawString(valueText, pillX + (pillW - valueW) / 2, pillY + (pillH - (int)titleFont.getFontHeight()) / 2 + 1, pillTextColor);

      int arrowColor = newColorMix(newMutedTextColor(), newAccentBrightColor(), rowHover);
      GL11.glPushMatrix();
      GL11.glTranslatef((float)arrowCx, (float)arrowCy, 0.0F);
      GL11.glRotatef(90.0F * row.groupExpansion, 0.0F, 0.0F, 1.0F);
      RenderUtil.drawLine2(-2, -3, 2, 0, 1.4F, arrowColor);
      RenderUtil.drawLine2(2, 0, -2, 3, 1.4F, arrowColor);
      GL11.glPopMatrix();

      if (setting.hasDescription() && newInside(labelX, y, labelX + (int)titleFont.getStringWidth(label), y + row.height, mouseX, mouseY)) {
         this.newHoverDescription = setting;
         this.newHoverDescriptionText = setting.getDescription();
      }

      this.newHitTargets.add(new NewHitTarget(HIT_NAMED_TOGGLE, left, y, right + 4, y + row.height, setting));
   }

   private void drawNewNamedOptions(NamedOptionSetting setting, int left, int right, int y, int mouseX, int mouseY) {
      this.drawNewPillGrid(setting, HIT_NAMED_OPTION, left, right, y, mouseX, mouseY);
   }

   private void drawNewMultiHeader(Setting setting, NewSettingRow row, int left, int right, int y, float rowHover, int mouseX, int mouseY) {
      CustomFontUtil titleFont = FontManager.rubikGuiBody;
      RoundRectShader shader = RoundRectShader.getInstance();
      String label = setting.getDisplayName();
      int labelX = left + 2;
      int textY = y + (row.height - (int)titleFont.getFontHeight()) / 2 + 1;
      titleFont.drawString(label, labelX, textY, newColorMix(newTextColor(), 0xFFFFFFFF, rowHover));

      String summary = this.getNewMultiSummary(setting);
      boolean empty = "None".equals(summary);
      int arrowRight = right - 6;
      int arrowCx = arrowRight - 5;
      int arrowCy = y + row.height / 2 - 1;
      int pillH = 24;
      int pillY = y + (row.height - pillH) / 2;
      int valueRight = arrowCx - 12;
      int valueMaxWidth = Math.max(40, valueRight - (labelX + (int)titleFont.getStringWidth(label) + 12) - 8);
      String valueText = this.trimToWidth(titleFont, summary, valueMaxWidth);
      int valueW = (int)titleFont.getStringWidth(valueText);
      int pillW = Math.min(valueMaxWidth + 16, valueW + 16);
      int pillX = valueRight - pillW;
      int pillFill = empty ? newWithAlpha(newMutedTextColor(), 0.13F + 0.07F * rowHover) : newWithAlpha(newAccentColor(), 0.16F + 0.1F * rowHover);
      int pillTextColor = empty ? newColorMix(newMutedTextColor(), newDimTextColor(), rowHover) : newColorMix(newAccentColor(), newAccentBrightColor(), rowHover);
      shader.drawRoundedRect2((float)pillX, (float)pillY, (float)pillW, (float)pillH, 6.0F, pillFill);
      titleFont.drawString(valueText, pillX + (pillW - valueW) / 2, pillY + (pillH - (int)titleFont.getFontHeight()) / 2 + 1, pillTextColor);

      int arrowColor = newColorMix(newMutedTextColor(), newAccentBrightColor(), rowHover);
      GL11.glPushMatrix();
      GL11.glTranslatef((float)arrowCx, (float)arrowCy, 0.0F);
      GL11.glRotatef(90.0F * row.groupExpansion, 0.0F, 0.0F, 1.0F);
      RenderUtil.drawLine2(-2, -3, 2, 0, 1.4F, arrowColor);
      RenderUtil.drawLine2(2, 0, -2, 3, 1.4F, arrowColor);
      GL11.glPopMatrix();

      if (setting.hasDescription() && newInside(labelX, y, labelX + (int)titleFont.getStringWidth(label), y + row.height, mouseX, mouseY)) {
         this.newHoverDescription = setting;
         this.newHoverDescriptionText = setting.getDescription();
      }

      this.newHitTargets.add(new NewHitTarget(HIT_MULTI_TOGGLE, left, y, right + 4, y + row.height, setting));
   }

   private void drawNewMultiOptions(Setting setting, int left, int right, int y, int mouseX, int mouseY) {
      this.drawNewPillGrid(setting, HIT_MULTI_OPTION, left, right, y, mouseX, mouseY);
   }

   private void drawNewConfigsPanel(int mouseX, int mouseY, int contentX, int contentRight) {
      FontManager.rubikGuiTitle.drawString("Configs", contentX, 60.0, newTextColor());
      FontManager.rubikGuiSmall.drawString("Local client configuration files", contentX, 86.0, newMutedTextColor());
      RoundRectShader.getInstance().drawRoundedRect2((float)contentX, 124.0F, (float)(contentRight - contentX), 1.0F, 0.0F, newLineColor());
      CustomFontUtil body = FontManager.rubikGuiBody;
      RoundRectShader shader = RoundRectShader.getInstance();
      int y = 142;
      int rowH = 42;

      for (Object object : ConfigManager.CONFIG_FILES) {
         JsonConfigFile configFile = (JsonConfigFile)object;
         if (y + rowH > this.getHeight() - 16) {
            break;
         }

         String path = configFile.getFilePath();
         String name = path == null ? "config" : new File(path).getName();
         shader.drawRoundedRect2((float)contentX, (float)y, (float)(contentRight - contentX), 36.0F, 8.0F, newSurfaceColor());
         body.drawString(name, contentX + 16, y + (36 - (int)body.getFontHeight()) / 2 + 1, newTextColor());
         int loadW = 60;
         int saveW = 60;
         int saveX = contentRight - 12 - saveW;
         int loadX = saveX - 8 - loadW;
         boolean loadHovered = newInside(loadX, y + 5, loadX + loadW, y + 31, mouseX, mouseY);
         boolean saveHovered = newInside(saveX, y + 5, saveX + saveW, y + 31, mouseX, mouseY);
         float loadHover = this.animateNew(this.newHoverAnimations, "cfgLoad#" + System.identityHashCode(configFile), loadHovered ? 1.0F : 0.0F, 18.0F);
         float saveHover = this.animateNew(this.newHoverAnimations, "cfgSave#" + System.identityHashCode(configFile), saveHovered ? 1.0F : 0.0F, 18.0F);
         shader.drawRoundedRect2((float)loadX, (float)y + 5.0F, (float)loadW, 26.0F, 6.0F, newColorMix(newSurfaceColor(), newSurfaceHoverColor(), loadHover));
         shader.drawRoundedRect2((float)saveX, (float)y + 5.0F, (float)saveW, 26.0F, 6.0F, newColorMix(newAccentColor(), newAccentBrightColor(), saveHover));
         FontManager.rubikGuiSmall.drawString("Load", loadX + (loadW - (int)FontManager.rubikGuiSmall.getStringWidth("Load")) / 2, y + 11, newColorMix(newTextColor(), 0xFFFFFFFF, 0.55F));
         FontManager.rubikGuiSmall.drawString("Save", saveX + (saveW - (int)FontManager.rubikGuiSmall.getStringWidth("Save")) / 2, y + 11, newColorMix(newTextColor(), 0xFFFFFFFF, 0.85F));
         this.newHitTargets.add(new NewHitTarget(HIT_CONFIG_LOAD, loadX, y + 5, loadX + loadW, y + 31, configFile));
         this.newHitTargets.add(new NewHitTarget(HIT_CONFIG_SAVE, saveX, y + 5, saveX + saveW, y + 31, configFile));
         y += rowH + 6;
      }
   }

   private void drawNewMoreMenu(int mouseX, int mouseY) {
      Module module = this.newMenuModule == null ? this.selectedModule : this.newMenuModule;
      if (module == null) {
         this.newMoreMenuOpen = false;
         return;
      }

      int width = 222;
      int rowH = 32;
      int rows = 5;
      int height = rows * rowH + 12;
      int right = this.getWidth() - 26;
      int x = Math.max(NEW_SIDEBAR_WIDTH + 10, right - width);
      int y = 102;
      this.newPopupX = x;
      this.newPopupY = y;
      this.newPopupWidth = width;
      this.newPopupHeight = height;
      this.newPopupProgress += (1.0F - this.newPopupProgress) * (float)(1.0 - Math.exp(-20.0 * (double)this.newFrameDelta));
      if (this.newPopupProgress > 0.998F) {
         this.newPopupProgress = 1.0F;
      }

      float popupEase = newEaseOutCubic(this.newPopupProgress);
      float popupScale = 0.94F + 0.06F * popupEase;
      float pivotX = (float)(x + width);
      float pivotY = 98.0F;
      GL11.glPushMatrix();
      GL11.glTranslatef(pivotX, pivotY + 8.0F * (1.0F - popupEase), 0.0F);
      GL11.glScaled((double)popupScale, (double)popupScale, 1.0);
      GL11.glTranslatef(-pivotX, -pivotY, 0.0F);
      RoundRectShader shader = RoundRectShader.getInstance();
      shader.drawRoundedRect2((float)x, (float)y, (float)width, (float)height, 10.0F, newWithAlpha(newSurfaceColor(), 0.35F + 0.61F * this.newPopupProgress));
      shader.drawRoundedOutline2((float)x, (float)y, (float)width, (float)height, 10.0F, 1.0F, newWithAlpha(newBorderColor(), this.newPopupProgress));
      CustomFontUtil body = FontManager.rubikGuiBody;
      String[] labels = new String[]{"Show in ArrayList", "Toggle Sound", "Key Hold Mode", "Load from Config", "Reset Module"};
      boolean[] values = new boolean[]{module.isShownInArrayList(), module.isToggleSoundEnabled(), module.isKeyHoldMode(), module.isLoadFromConfig(), false};
      int[] kinds = new int[]{HIT_MENU_SHOW, HIT_MENU_SOUND, HIT_MENU_HOLD, HIT_MENU_LOAD, HIT_MENU_RESET};
      int rowY = y + 6;

      for (int i = 0; i < rows; i++) {
         boolean hovered = newInside(x + 6, rowY, x + width - 6, rowY + rowH, mouseX, mouseY);
         float hover = this.animateNew(this.newHoverAnimations, "menuHover#" + i, hovered ? 1.0F : 0.0F, 18.0F);
         if (hover > 0.01F) {
            shader.drawRoundedRect2((float)(x + 6), (float)(rowY + 2), (float)(width - 12), 28.0F, 6.0F, newWithAlpha(newAccentColor(), 0.12F * hover));
         }

         int textColor = i == rows - 1
            ? newColorMix(newDisabledColor(), newColorMix(newDisabledColor(), 0xFFFFFFFF, 0.45F), hover)
            : newColorMix(newTextColor(), 0xFFFFFFFF, hover);
         body.drawString(labels[i], x + 16, rowY + (rowH - (int)body.getFontHeight()) / 2 + 1, textColor);
         if (i < rows - 1) {
            this.drawNewSwitch(x + width - 16 - 38, rowY + 6, 38, 20, values[i], hovered, "menuSwitch#" + module.getName() + "#" + i);
         }

         this.newHitTargets.add(new NewHitTarget(kinds[i], x + 6, rowY, x + width - 6, rowY + rowH, module));
         rowY += rowH;
      }

      GL11.glPopMatrix();
   }

   private void drawNewTooltip(String text, int x, int y) {
      if (text == null || text.isEmpty()) {
         return;
      }

      CustomFontUtil font = FontManager.rubikGuiSmall;
      int maxWidth = 250;
      ArrayList<String> lines = new ArrayList<>();
      String normalized = text.replace("\r\n", "\n").replace('\r', '\n');

      for (String paragraph : normalized.split("\n")) {
         String trimmed = paragraph.trim();
         if (trimmed.isEmpty()) {
            continue;
         }

         StringBuilder current = new StringBuilder();

         for (String word : trimmed.split("\\s+")) {
            if (word.isEmpty()) {
               continue;
            }

            String candidate = current.length() == 0 ? word : current + " " + word;
            if (font.getStringWidth(candidate) <= (float)maxWidth) {
               current.setLength(0);
               current.append(candidate);
               continue;
            }

            if (current.length() > 0) {
               lines.add(current.toString());
               current.setLength(0);
            }

            if (font.getStringWidth(word) > (float)maxWidth) {
               String rest = word;

               while (!rest.isEmpty()) {
                  int cut = rest.length();

                  while (cut > 1 && font.getStringWidth(rest.substring(0, cut)) > (float)maxWidth) {
                     cut--;
                  }

                  lines.add(rest.substring(0, cut));
                  rest = rest.substring(cut);
               }
            } else {
               current.append(word);
            }
         }

         if (current.length() > 0) {
            lines.add(current.toString());
         }
      }

      if (lines.isEmpty()) {
         return;
      }

      int lineHeight = (int)font.getFontHeight() + 3;
      float widest = 0.0F;

      for (Object object : lines) {
         widest = Math.max(widest, font.getStringWidth((String)object));
      }

      int boxW = (int)widest + 16;
      int boxH = lines.size() * lineHeight + 12;
      int boxX = Math.max(8, Math.min(x, this.getWidth() - boxW - 8));
      int boxY = Math.max(8, Math.min(y, this.getHeight() - boxH - 8));
      RoundRectShader.getInstance().drawRoundedRect2((float)boxX, (float)boxY, (float)boxW, (float)boxH, 6.0F, newWithAlpha(newInputColor(), 0.96F));
      RoundRectShader.getInstance().drawRoundedOutline2((float)boxX, (float)boxY, (float)boxW, (float)boxH, 6.0F, 1.0F, newBorderColor());
      int textY = boxY + 6;

      for (Object object2 : lines) {
         font.drawString((String)object2, boxX + 8, textY, newTextColor());
         textY += lineHeight;
      }
   }

   public void updatePanel() {

      while (!PENDING_SETTING_LISTENERS.isEmpty()) {
         SettingChangeListener listener = (SettingChangeListener)PENDING_SETTING_LISTENERS.poll();
         if (listener != null) {
            listener.onChanged();
         }
      }

      for (Setting setting : (Iterable<Setting>)(this.selectedModule.getSettings())) {
         setting.updateVisibility();
      }
   }

   private void handleModuleContextMenuClick(int n, int n2) {
      if (this.contextMenuModule != null) {
         if (Augustus.getInstance().isConfigEditingEnabled()) {
            if (RenderUtil.isHovered((float)this.contextMenuX, (float)this.contextMenuY, 130.0F, 19.0F, n, n2)) {
               if (!ClipboardConfigCodec.importModule(this.contextMenuModule)) {
                  ClientSounds.playSound(ClientSounds.AUGUSTUS_TEXTURE6);
                  ChatUtil.sendChat3("Failed to import " + this.contextMenuModule.getName() + " to clipboard");
               }
            } else if (RenderUtil.isHovered((float)this.contextMenuX, (float)(this.contextMenuY + 21), 130.0F, 19.0F, n, n2)) {
               if (!ClipboardConfigCodec.exportModule(this.contextMenuModule)) {
                  ClientSounds.playSound(ClientSounds.AUGUSTUS_TEXTURE6);
                  ChatUtil.sendChat3("Failed to export " + this.contextMenuModule.getName() + " to clipboard");
               }
            }

            return;
         }

         Augustus.getInstance().getClass();
      }
   }

   private void drawSettingContextMenu(int n, int n2) {
      if (!Augustus.getInstance().isConfigEditingEnabled()) {
         Augustus.getInstance().getClass();
      } else {
         RenderUtil.drawRect6(this.contextMenuX, this.contextMenuY, this.contextMenuX + 130, this.contextMenuY + 40, 40, 39, 3);
         RenderUtil.drawRectOutline((double)this.contextMenuX, (double)this.contextMenuY, (double)(this.contextMenuX + 130), (double)(this.contextMenuY + 40), 1.0F, Color.BLACK);
         int colorInt = ClientManagers.moduleManager.clickGui.textColor.getColorInt((byte)0);
         CustomFontUtil consolas30 = FontManager.consolas30;
         double d = (double)(this.contextMenuX + 2);
         double d2 = (double)(this.contextMenuY + 2);
         int hoveredColor = RenderUtil.getHoveredColor(colorInt, 0.2, n, n2, this.contextMenuX, this.contextMenuY, 130, 19);
         double d3 = d2;
         double d4 = d;
         consolas30.drawString(SettingNameManager.translate("Import Settings"), d4, d3, hoveredColor);
         consolas30 = FontManager.consolas30;
         d = (double)(this.contextMenuX + 2);
         d2 = (double)(this.contextMenuY + 2 + 19);
         int hoveredColor2 = RenderUtil.getHoveredColor(colorInt, 0.2, n, n2, this.contextMenuX, this.contextMenuY + 21, 130, 19);
         double d5 = d2;
         double d6 = d;
         consolas30.drawString(SettingNameManager.translate("Export Settings"), d6, d5, hoveredColor2);
      }
   }

   @Override
   public void keyTyped(char typedChar, int keyCode) throws IOException {
      if (ClientManagers.moduleManager.clickGui.isNewGuiMode()) {
         if (this.newListeningKeybind != null) {
            this.editingKeyTyped(typedChar, keyCode);
            ClickGuiListener.onClickGui3();
            return;
         }

         if (this.newEditingTextSetting != null) {
            this.editingTextKeyTyped(typedChar, keyCode);
            ClickGuiListener.onClickGui3();
            return;
         }

         if (this.newEditingDouble != null) {
            this.editingKeyTyped(typedChar, keyCode);
            ClickGuiListener.onClickGui3();
            return;
         }

         if (this.selectedModule != null) {
            if (this.selectedModule.isBindingKey()) {
               this.selectedModule.handleSettingsKeyTyped(typedChar, keyCode);
            }

            if (this.newActiveSetting != null) {
               this.newActiveSetting.keyTyped(typedChar, keyCode);
            }
         }

         ClickGuiListener.onClickGui3();
         return;
      }

      super.keyTyped(typedChar, keyCode);
      this.settingsPanel.keyTyped(typedChar, keyCode);
      ClickGuiListener.onClickGui3();
   }

   public void onClose() {
      this.settingsPanel.onClose();
      this.contextMenuModule = null;
      this.contextMenuCategory = null;
      this.searchField.setFocused(false);
      if (!this.searchField.getText().isEmpty()) {
         this.searchField.setText("");
         this.lastSearchText = "";
      }

      this.newMoreMenuOpen = false;
      this.newMenuModule = null;
      this.newDraggingDouble = null;
      this.cancelNewDoubleEditing();
      this.commitNewTextEditing();
      this.newListeningKeybind = null;
      this.newLastDoubleValueClick = null;
      this.newActiveSetting = null;
      this.newGroupAnimations.clear();
      this.newSliderAnimations.clear();
      this.newModuleScrollBar.resetPendingScroll();
      this.newSettingsScrollBar.resetPendingScroll();
   }

   @Override
   public void closeWindow() {
      // Hiding the window through its own title bar buttons must release the search field too,
      // otherwise it comes back focused the next time the window is opened from the dock.
      this.searchField.setFocused(false);
      this.cancelNewDoubleEditing();
      this.commitNewTextEditing();
      this.newListeningKeybind = null;
      this.newLastDoubleValueClick = null;
      super.closeWindow();
   }

   @Override
   public void mouseClickMove(int mouseX, int mouseY, int clickedMouseButton, long timeSinceLastClick) {
      super.mouseClickMove(mouseX, mouseY, clickedMouseButton, timeSinceLastClick);
      ScaledResolution sr = new ScaledResolution(mc);
      if (ClientManagers.moduleManager.clickGui.isNewGuiMode()) {
         int localX = mouseX * sr.getScaleFactor() - this.getX();
         int localY = mouseY * sr.getScaleFactor() - this.getY();
         if (this.newDraggingDouble != null) {
            this.applyNewDoubleFromMouse(this.newDraggingDouble, this.newDraggingTrackX, this.newDraggingTrackW, localX);
         }

         if (this.newActiveSetting != null) {
            this.newActiveSetting.mouseClickMove(localX, localY, clickedMouseButton, timeSinceLastClick);
         }

         return;
      }

      GL11.glPushMatrix();
      GL11.glScaled(1.0 / (double)sr.getScaleFactor(), 1.0 / (double)sr.getScaleFactor(), 1.0);
      mouseX *= sr.getScaleFactor();
      mouseY *= sr.getScaleFactor();
      GL11.glPushMatrix();
      mouseX -= this.getX();
      mouseY -= this.getY();
      GL11.glTranslatef((float)this.getX(), (float)this.getY(), 0.0F);
      GL11.glTranslatef(210.0F, 90.0F, 0.0F);
      mouseX -= 210;
      mouseY -= 95;
      if (!this.hoveringModuleContextMenu) {
         this.settingsPanel.mouseClickMove(mouseX, mouseY, clickedMouseButton, timeSinceLastClick);
      }

      GL11.glPopMatrix();
      GL11.glPopMatrix();
   }


   private int getSearchToggleX() {
      // Keep the controls clear of the window title on the left and of the close/maximise buttons on the right.
      return Math.max(84, this.getWidth() - 138 - 10 - SEARCH_WIDTH - SEARCH_GAP - SEARCH_TOGGLE_WIDTH);
   }

   private int getSearchX() {
      return this.getSearchToggleX() + SEARCH_TOGGLE_WIDTH + SEARCH_GAP;
   }

   private int getSearchY() {
      return (30 - SEARCH_HEIGHT) / 2;
   }

   private boolean isSearchFieldHit(int mouseX, int mouseY) {
      return mouseX >= this.getSearchX()
         && mouseY >= this.getSearchY()
         && mouseX < this.getSearchX() + SEARCH_WIDTH
         && mouseY < this.getSearchY() + SEARCH_HEIGHT;
   }

   private boolean isSearchToggleHit(int mouseX, int mouseY) {
      return mouseX >= this.getSearchToggleX()
         && mouseY >= this.getSearchY()
         && mouseX < this.getSearchToggleX() + SEARCH_TOGGLE_WIDTH
         && mouseY < this.getSearchY() + SEARCH_HEIGHT;
   }

   public boolean isSearchFocused() {
      return this.searchField.isFocused();
   }

   /**
    * True while the module search is in use: the search field has keyboard focus or a query is
    * still filtering the module list.
    */
   public boolean isSearchActive() {
      return this.searchField.isFocused() || !this.getSearchQuery().isEmpty();
   }

   public void unfocusSearch() {
      this.searchField.setFocused(false);
   }

   public String getSearchQuery() {
      return this.searchField.getText().trim();
   }

   private boolean isSearching() {
      return !this.getSearchQuery().isEmpty();
   }

   public void clearSearch() {
      this.searchField.setText("");
      this.lastSearchText = "";
      this.moduleScrollOffset = 0;
      this.moduleScrollBar.resetPendingScroll();
      this.newModuleScrollOffset = 0;
      this.newModuleScrollBar.resetPendingScroll();
   }

   private static boolean isSubsequence(String query, String value) {
      int index = 0;

      for (int i = 0; i < value.length() && index < query.length(); i++) {
         if (value.charAt(i) == query.charAt(index)) {
            index++;
         }
      }

      return index == query.length();
   }

   private boolean matchesSearch(Module module, String query) {
      String name = module.getName2().toLowerCase(Locale.ROOT);
      if (name.contains(query)) {
         return true;
      }

      if (module.getCategorys().name().toLowerCase(Locale.ROOT).contains(query)) {
         return true;
      }

      // Short subsequences match almost everything, only use them once the query is specific enough.
      return query.length() >= 3 && isSubsequence(query, name);
   }

   /**
    * The modules the left column currently lists. Without a query this is the selected category,
    * with a query it is every matching module of the selected category, or of all categories when
    * the global toggle is enabled.
    */
   private List<Module> getVisibleModules() {
      List<Module> modules = new ArrayList<>();
      String query = this.getSearchQuery().toLowerCase(Locale.ROOT);
      if (query.isEmpty()) {
         modules.addAll(this.selectedCategory2.getModules());
         return modules;
      }

      Iterable source = globalSearch ? ClientManagers.moduleManager.getModules() : this.selectedCategory2.getModules();
      for (Object object : source) {
         Module module = (Module)object;
         if (!module.isHiddenInGui() && this.matchesSearch(module, query)) {
            modules.add(module);
         }
      }

      return modules;
   }

   @Override
   protected boolean isHeaderWidget(int mouseX, int mouseY) {
      return this.isSearchFieldHit(mouseX, mouseY) || this.isSearchToggleHit(mouseX, mouseY);
   }

   @Override
   protected void drawHeaderWidgets(int mouseX, int mouseY) {
      ClickGui clickGui = ClientManagers.moduleManager.clickGui;
      int textColor = clickGui.textColor.getColorInt((byte)0);
      this.drawSearchToggle(mouseX, mouseY, textColor);
      String counter = this.searchField.getText().isEmpty() ? "" : String.valueOf(this.getVisibleModules().size());
      this.searchField.draw(
         this.getSearchX(),
         this.getSearchY(),
         SEARCH_WIDTH,
         SEARCH_HEIGHT,
         this.getX(),
         this.getY(),
         FontManager.consolas30,
         textColor,
         "Search modules...",
         this.isSearchFieldHit(mouseX, mouseY),
         counter
      );
   }

   /**
    * The scope toggle in front of the search field: global searches every category, otherwise only
    * the modules of the selected tab are filtered. It is a plain label that brightens on hover, like
    * the other text controls of the ClickGui.
    */
   private void drawSearchToggle(int mouseX, int mouseY, int textColor) {
      CustomFontUtil font = FontManager.consolas30;
      String label = globalSearch ? "Global" : "Category";
      int labelX = this.getSearchToggleX() + SEARCH_TOGGLE_WIDTH - 4 - (int)Math.ceil((double)font.getStringWidth(label));
      int labelY = this.getSearchY() + (SEARCH_HEIGHT - (int)font.getFontHeight()) / 2 + 1;
      int labelColor = this.isSearchToggleHit(mouseX, mouseY) ? RenderUtil.adjustColorBrightness(textColor, 0.2) : textColor;
      font.drawString(label, (double)labelX, (double)labelY, labelColor);
   }

   /**
    * Feeds the search controls. Returns true when the click was consumed, so the module list below
    * does not also react to it.
    */
   private boolean handleSearchClick(int mouseX, int mouseY, int mouseButton) {
      if (this.isSearchToggleHit(mouseX, mouseY)) {
         if (mouseButton == 0) {
            globalSearch = !globalSearch;
            this.moduleScrollOffset = 0;
            this.moduleScrollBar.resetPendingScroll();
            ClientSounds.playSound(ClientSounds.AUGUSTUS_TEXTURE);
         }

         return true;
      }

      if (this.isSearchFieldHit(mouseX, mouseY)) {
         if (!this.searchField.getText().isEmpty() && mouseX >= this.getSearchX() + SEARCH_WIDTH - 20) {
            this.clearSearch();
            this.searchField.setFocused(true);
            return true;
         }

         if (mouseButton == 0) {
            if (this.selectedModule != null) {
               // Otherwise the module would keep waiting for a bind key while the search box takes the typing.
               this.selectedModule.setBindingKey(false);
            }

            this.searchField.mouseClicked(
               this.getSearchX(), this.getSearchY(), SEARCH_WIDTH, SEARCH_HEIGHT, mouseX, mouseY, mouseButton, FontManager.consolas30
            );
         }

         return true;
      }

      if (this.searchField.isFocused()) {
         this.searchField.setFocused(false);
      }

      return false;
   }

   public void searchKeyTyped(char typedChar, int keyCode) {
      if (keyCode == 1) {
         if (!this.searchField.getText().isEmpty()) {
            this.clearSearch();
         } else {
            this.searchField.setFocused(false);
         }

         return;
      }

      if (keyCode == 28 || keyCode == 156) {
         this.searchField.setFocused(false);
         return;
      }

      String before = this.searchField.getText();
      if (!this.searchField.keyTyped(typedChar, keyCode)) {
         return;
      }

      String after = this.searchField.getText();
      if (!after.equals(before) && !after.equals(this.lastSearchText)) {
         this.lastSearchText = after;
         this.moduleScrollOffset = 0;
         this.moduleScrollBar.resetPendingScroll();
         this.newModuleScrollOffset = 0;
         this.newModuleScrollBar.resetPendingScroll();
      }
   }

   public MainClickGuiWindow(String str, int n, int n2, int n3, int n4) {
       super(str, n, n2, n3, n4);
      this.categoryTabs = new ArrayList();
      this.moduleScrollBar = new SmoothScrollBar();
      this.categoryScrollBar = new SmoothScrollBar();
      this.settingsPanel = new ModuleSettingsPanel();
      this.moduleScrollOffset = 0;
      this.categoryScrollOffset = 0;
      this.timeHelper = new TimeHelper();
      this.hoveredModule = null;
      this.contextMenuModule = null;
      this.searchField = new SearchField();
      this.lastSearchText = "";
      StringProperty stringProperty2 = (StringProperty)new StringProperty(this, "SelectedModule", "").withValueSupplier(() -> this.getSelectedModuleName());
      Consumer consumer = obj -> {
         this.setSelectedModule(ClientManagers.moduleManager.getModuleByName((String)obj));
      };
      this.selectedModule2 = (StringProperty)stringProperty2.withOnValueChanged(consumer);
      StringProperty stringProperty4 = (StringProperty)new StringProperty(this, "SelectedCategory", "").withValueSupplier(() -> this.getSelectedCategory().getCategorys().name());
      Consumer consumer2 = obj2 -> {

         for (CategoryTabButton categoryTabButton : (Iterable<CategoryTabButton>)(this.getCategoryTabs())) {
            if (categoryTabButton.getCategorys().name().equals(obj2)) {
               this.setSelectedCategory(categoryTabButton);
               break;
            }
         }
      };
      this.selectedCategory = (StringProperty)stringProperty4.withOnValueChanged(consumer2);
      this.hoveringModuleContextMenu = false;
      this.hoveringCategoryContextMenu = false;
      this.moduleFont = FontManager.consolas32;
      int n5 = 0;

      for (Categorys categorys : Categorys.values()) {
         if (!categorys.hidden) {
            CategoryTabButton categoryTabButton2 = new CategoryTabButton(220 + n5, 50, 11, 7, categorys, this.moduleFont);
            this.categoryTabs.add(categoryTabButton2);
            n5 += categoryTabButton2.getTextWidth() + 30;
         }
      }

      this.selectedCategory2 = (CategoryTabButton)this.categoryTabs.get(0);
      this.selectedModule = (Module)this.selectedCategory2.getModules().get(0);
   }

   public CustomFontUtil getModuleFont() {
      return this.moduleFont;
   }

   public void setSelectedCategory(CategoryTabButton categoryTabButton) {
      this.selectedCategory2 = categoryTabButton;
   }

   @Override
   public void mouseReleased(int mouseX, int mouseY, int state) {
      ScaledResolution sr = new ScaledResolution(mc);
      if (ClientManagers.moduleManager.clickGui.isNewGuiMode()) {
         int localX = mouseX * sr.getScaleFactor() - this.getX();
         int localY = mouseY * sr.getScaleFactor() - this.getY();
         this.newDraggingDouble = null;
         if (this.newActiveSetting != null) {
            this.newActiveSetting.mouseReleased(localX, localY, state);
            this.newActiveSetting = null;
         }

         this.newModuleScrollBar.mouseReleased(localX, localY, state);
         this.newSettingsScrollBar.mouseReleased(localX, localY, state);
         this.releaseWindowDrag();
         ClickGuiListener.onClickGui3();
         return;
      }

      super.mouseReleased(mouseX, mouseY, state);
      GL11.glPushMatrix();
      GL11.glScaled(1.0 / (double)sr.getScaleFactor(), 1.0 / (double)sr.getScaleFactor(), 1.0);
      mouseX *= sr.getScaleFactor();
      mouseY *= sr.getScaleFactor();
      GL11.glPushMatrix();
      mouseX -= this.getX();
      mouseY -= this.getY();
      this.categoryScrollBar.mouseReleased(mouseX, mouseY, state);
      this.moduleScrollBar.mouseReleased(mouseX, mouseY, state);
      GL11.glTranslatef((float)this.getX(), (float)this.getY(), 0.0F);
      GL11.glTranslatef(210.0F, 90.0F, 0.0F);
      mouseX -= 210;
      mouseY -= 95;
      this.settingsPanel.mouseReleased(mouseX, mouseY, state);
      GL11.glPopMatrix();
      GL11.glPopMatrix();
      ClickGuiListener.onClickGui3();
   }

   private void drawModuleContextMenu(int n, int n2) {
      if (!Augustus.getInstance().isConfigEditingEnabled()) {
         Augustus.getInstance().getClass();
      } else {
         RenderUtil.drawRect6(this.contextMenuX, this.contextMenuY, this.contextMenuX + 130, this.contextMenuY + 40, 40, 39, 3);
         RenderUtil.drawRectOutline((double)this.contextMenuX, (double)this.contextMenuY, (double)(this.contextMenuX + 130), (double)(this.contextMenuY + 40), 1.0F, Color.BLACK);
         int colorInt = ClientManagers.moduleManager.clickGui.textColor.getColorInt((byte)0);
         CustomFontUtil consolas30 = FontManager.consolas30;
         double d = (double)(this.contextMenuX + 2);
         double d2 = (double)(this.contextMenuY + 2);
         int hoveredColor = RenderUtil.getHoveredColor(colorInt, 0.2, n, n2, this.contextMenuX, this.contextMenuY, 130, 19);
         double d3 = d2;
         double d4 = d;
         consolas30.drawString(SettingNameManager.translate("Import Settings"), d4, d3, hoveredColor);
         consolas30 = FontManager.consolas30;
         d = (double)(this.contextMenuX + 2);
         d2 = (double)(this.contextMenuY + 2 + 19);
         int hoveredColor2 = RenderUtil.getHoveredColor(colorInt, 0.2, n, n2, this.contextMenuX, this.contextMenuY + 21, 130, 19);
         double d5 = d2;
         double d6 = d;
         consolas30.drawString(SettingNameManager.translate("Export Settings"), d6, d5, hoveredColor2);
      }
   }

   public ModuleSettingsPanel getSettingsPanel() {
      return this.settingsPanel;
   }

   public static void drawTooltip(CustomFontUtil customFontUtil, String str, int n, int n2) {
      TooltipRenderer.drawTooltip(customFontUtil, str, n, n2, Augustus.getInstance().getClickGui().getMainWindow().getWidth() - 240 - Augustus.getInstance().getClickGui().getMainWindow().cornerRadius - n);
   }

   public CategoryTabButton getSelectedCategory() {
      return this.selectedCategory2;
   }

   private NewHitTarget findNewHitTarget(int mouseX, int mouseY) {
      for (int i = this.newHitTargets.size() - 1; i >= 0; i--) {
         NewHitTarget hit = (NewHitTarget)this.newHitTargets.get(i);
         if (hit.isHovered(mouseX, mouseY)) {
            return hit;
         }
      }

      return null;
   }

   private void applyNewDoubleFromMouse(DoubleValue setting, int trackX, int trackW, int mouseX) {
      if (trackW <= 0) {
         return;
      }

      double ratio = (double)(mouseX - trackX) / (double)trackW;
      ratio = Math.max(0.0, Math.min(1.0, ratio));
      double rawValue = setting.getMinValue() + ratio * (setting.getMaxValue() - setting.getMinValue());
      double scale = Math.pow(10.0, setting.getDecimalPlaces());
      double value = Math.round(rawValue * scale) / scale;
      value = Math.max(setting.getMinValue(), Math.min(setting.getMaxValue(), value));
      if (Math.abs(value - setting.getValue()) > 1.0E-9) {
         setting.setValue(value);
         this.syncNewRangeSetting(setting);
         setting.notifyValueChanged();
         setting.notifyUserChanged();
      }
   }

   private void syncNewRangeSetting(DoubleValue changedSetting) {
      RangeSetting rangeSetting = this.newRangeSettingOwners.get(changedSetting);
      if (rangeSetting == null) {
         return;
      }

      if (changedSetting == rangeSetting.min) {
         rangeSetting.setMinValue(changedSetting.getValue());
         if (rangeSetting.getMinValue() > rangeSetting.getMaxValue()) {
            rangeSetting.setMaxValue(changedSetting.getValue());
         }
      } else if (changedSetting == rangeSetting.max) {
         rangeSetting.setMaxValue(changedSetting.getValue());
         if (rangeSetting.getMaxValue() < rangeSetting.getMinValue()) {
            rangeSetting.setMinValue(changedSetting.getValue());
         }
      }
   }

   public boolean isNewValueEditing() {
      return this.newEditingDouble != null || this.newEditingTextSetting != null || this.newListeningKeybind != null;
   }

   public void finishNewValueEditing() {
      this.commitNewDoubleEditing();
      this.commitNewTextEditing();
      this.newListeningKeybind = null;
   }

   private String formatNewDoubleForEdit(DoubleValue setting) {
      int decimalPlaces = setting.getDecimalPlaces();
      double value = setting.getValue();
      if (decimalPlaces <= 0) {
         return String.valueOf(Math.round(value));
      }

      return String.format(Locale.ROOT, "%." + decimalPlaces + "f", value).replaceAll("\\.?0+$", "");
   }

   private void positionNewDoubleCaretAt(int localX, int right) {
      String text = this.newEditingDoubleText == null ? "" : this.newEditingDoubleText;
      int boxWidth = NEW_DOUBLE_EDITOR_WIDTH;
      int padding = 8;
      int textX = right - boxWidth + padding - Math.round(this.newEditingDoubleScroll);
      double relativeX = (double)(localX - textX);
      CustomFontUtil body = FontManager.rubikGuiBody;
      int bestCaret = 0;
      double bestDistance = Math.abs(relativeX);
      for (int i = 1; i <= text.length(); i++) {
         double width = body.getStringWidth(text.substring(0, i));
         double distance = Math.abs(relativeX - width);
         if (distance < bestDistance) {
            bestDistance = distance;
            bestCaret = i;
         }
      }

      this.newEditingDoubleCaret = bestCaret;
      this.newEditingDoubleSelectionAnchor = bestCaret;
      this.newEditingDoubleEditTime = System.currentTimeMillis();
   }

   private void startEditingNewDouble(DoubleValue setting) {
      if (this.newEditingTextSetting != null) {
         this.commitNewTextEditing();
      }

      this.newEditingDouble = setting;
      this.newEditingDoubleText = this.formatNewDoubleForEdit(setting);
      this.newEditingDoubleCaret = this.newEditingDoubleText.length();
      this.newEditingDoubleSelectionAnchor = this.newEditingDoubleCaret;
      this.newEditingDoubleEditTime = System.currentTimeMillis();
      this.newEditingDoubleScroll = 0.0F;
      this.newDraggingDouble = null;
      this.newActiveSetting = null;
      this.newLastDoubleValueClick = null;
      this.searchField.setFocused(false);
      if (this.selectedModule != null) {
         this.selectedModule.setBindingKey(false);
      }

      ClientSounds.playSound(ClientSounds.AUGUSTUS_TEXTURE);
   }

   private void startEditingNewText(TextInputSetting setting, int clickX, int boxX, int boxW) {
      if (this.newEditingDouble != null) {
         this.commitNewDoubleEditing();
      }

      this.newEditingTextSetting = setting;
      this.newEditingText = setting.getValue() == null ? "" : setting.getValue();
      this.newEditingTextCaret = this.newEditingText.length();
      this.newEditingTextSelectionAnchor = this.newEditingTextCaret;
      this.newEditingTextEditTime = System.currentTimeMillis();
      this.newEditingTextScroll = 0.0F;
      this.newDraggingDouble = null;
      this.newActiveSetting = null;
      this.newLastDoubleValueClick = null;
      this.searchField.setFocused(false);
      if (this.selectedModule != null) {
         this.selectedModule.setBindingKey(false);
      }

      this.positionNewTextCaretAt(clickX, boxX, boxW);
   }

   private void cancelNewTextEditing() {
      this.newEditingTextSetting = null;
      this.newEditingText = "";
      this.newEditingTextCaret = 0;
      this.newEditingTextSelectionAnchor = 0;
      this.newEditingTextScroll = 0.0F;
   }

   private void commitNewTextEditing() {
      if (this.newEditingTextSetting == null) {
         return;
      }

      TextInputSetting setting = this.newEditingTextSetting;
      String text = this.newEditingText == null ? "" : this.newEditingText;
      String old = setting.getValue() == null ? "" : setting.getValue();
      this.cancelNewTextEditing();
      if (!text.equals(old)) {
         setting.setValue(text);
         setting.notifyValueChanged();
         setting.notifyUserChanged();
      }
   }

   private int getNewTextSelectionStart() {
      return Math.min(this.newEditingTextCaret, this.newEditingTextSelectionAnchor);
   }

   private int getNewTextSelectionEnd() {
      return Math.max(this.newEditingTextCaret, this.newEditingTextSelectionAnchor);
   }

   private boolean deleteNewTextSelection() {
      int start = this.getNewTextSelectionStart();
      int end = this.getNewTextSelectionEnd();
      if (start == end) {
         return false;
      }

      this.newEditingText = this.newEditingText.substring(0, start) + this.newEditingText.substring(end);
      this.newEditingTextCaret = start;
      this.newEditingTextSelectionAnchor = start;
      this.newEditingTextEditTime = System.currentTimeMillis();
      return true;
   }

   private void insertNewTextString(String value) {
      if (value == null || value.isEmpty()) {
         return;
      }

      this.deleteNewTextSelection();
      String cleaned = value.replace("\r", " ").replace("\n", " ");
      if (cleaned.isEmpty()) {
         return;
      }

      StringBuilder filtered = new StringBuilder();
      for (int i = 0; i < cleaned.length(); i++) {
         char c = cleaned.charAt(i);
         if (!Character.isISOControl(c) && (this.newEditingTextSetting == null || this.newEditingTextSetting.isCharAllowed(c))) {
            filtered.append(c);
         }
      }

      cleaned = filtered.toString();
      if (cleaned.isEmpty()) {
         return;
      }

      int maxLength = 256;
      int room = maxLength - this.newEditingText.length();
      if (room <= 0) {
         return;
      }

      if (cleaned.length() > room) {
         cleaned = cleaned.substring(0, room);
      }

      int pos = Math.max(0, Math.min(this.newEditingText.length(), this.newEditingTextCaret));
      this.newEditingText = this.newEditingText.substring(0, pos) + cleaned + this.newEditingText.substring(pos);
      this.newEditingTextCaret = pos + cleaned.length();
      this.newEditingTextSelectionAnchor = this.newEditingTextCaret;
      this.newEditingTextEditTime = System.currentTimeMillis();
   }

   private void positionNewTextCaretAt(int localX, int boxX, int boxW) {
      String text = this.getNewTextDisplay(this.newEditingTextSetting, this.newEditingText);
      CustomFontUtil body = FontManager.rubikGuiBody;
      int innerW = Math.max(8, boxW - 16);
      int start = 0;
      float scroll = this.newEditingTextScroll;
      while (start < text.length() && body.getStringWidth(text.substring(0, start + 1)) <= scroll) {
         start++;
      }

      float startPixel = body.getStringWidth(text.substring(0, start));
      double relativeX = (double)(localX - (boxX + 8)) + (double)startPixel;
      int bestCaret = 0;
      double bestDistance = Math.abs(relativeX);
      for (int i = 1; i <= text.length(); i++) {
         double width = body.getStringWidth(text.substring(0, i));
         double distance = Math.abs(relativeX - width);
         if (distance < bestDistance) {
            bestDistance = distance;
            bestCaret = i;
         }
      }

      this.newEditingTextCaret = bestCaret;
      boolean shift = Keyboard.isKeyDown(42) || Keyboard.isKeyDown(54);
      if (!shift) {
         this.newEditingTextSelectionAnchor = bestCaret;
      }

      this.newEditingTextEditTime = System.currentTimeMillis();
   }

   private void setNewTextClipboard(String value) {
      try {
         Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(value), null);
      } catch (Exception ignored) {
      }
   }

   private String getNewTextClipboard() {
      try {
         Object data = Toolkit.getDefaultToolkit().getSystemClipboard().getData(DataFlavor.stringFlavor);
         return data instanceof String ? (String)data : "";
      } catch (Exception e) {
         return "";
      }
   }

   private String getSelectedNewText() {
      int start = this.getNewTextSelectionStart();
      int end = this.getNewTextSelectionEnd();
      return start == end ? "" : this.newEditingText.substring(start, end);
   }

   private void editingTextKeyTyped(char typedChar, int keyCode) {
      if (this.newEditingTextSetting == null) {
         return;
      }

      boolean shift = Keyboard.isKeyDown(42) || Keyboard.isKeyDown(54);
      boolean control = KeyboardInputUtil.isCtrlDown() || Keyboard.isKeyDown(29) || Keyboard.isKeyDown(157);
      if (control && keyCode == 30) {
         this.newEditingTextSelectionAnchor = 0;
         this.newEditingTextCaret = this.newEditingText.length();
         this.newEditingTextEditTime = System.currentTimeMillis();
         return;
      }

      int start = this.getNewTextSelectionStart();
      int end = this.getNewTextSelectionEnd();
      switch (keyCode) {
         case 1:
         case 28:
         case 156:
            if (keyCode == 1) {
               this.cancelNewTextEditing();
            } else {
               this.commitNewTextEditing();
            }
            return;
         case 14:
            if (!this.deleteNewTextSelection() && this.newEditingTextCaret > 0) {
               int caret = this.newEditingTextCaret;
               this.newEditingText = this.newEditingText.substring(0, caret - 1) + this.newEditingText.substring(caret);
               this.newEditingTextCaret = caret - 1;
               this.newEditingTextSelectionAnchor = this.newEditingTextCaret;
               this.newEditingTextEditTime = System.currentTimeMillis();
            }
            return;
         case 211:
            if (!this.deleteNewTextSelection() && this.newEditingTextCaret < this.newEditingText.length()) {
               int caret = this.newEditingTextCaret;
               this.newEditingText = this.newEditingText.substring(0, caret) + this.newEditingText.substring(caret + 1);
               this.newEditingTextSelectionAnchor = caret;
               this.newEditingTextEditTime = System.currentTimeMillis();
            }
            return;
         case 199:
            this.newEditingTextCaret = 0;
            if (!shift) {
               this.newEditingTextSelectionAnchor = 0;
            }

            this.newEditingTextEditTime = System.currentTimeMillis();
            return;
         case 203:
            if (!shift && start != end) {
               this.newEditingTextCaret = start;
            } else if (control) {
               int caret = this.newEditingTextCaret;
               while (caret > 0 && Character.isWhitespace(this.newEditingText.charAt(caret - 1))) {
                  caret--;
               }

               while (caret > 0 && !Character.isWhitespace(this.newEditingText.charAt(caret - 1))) {
                  caret--;
               }

               this.newEditingTextCaret = caret;
            } else {
               this.newEditingTextCaret = Math.max(0, this.newEditingTextCaret - 1);
            }

            if (!shift) {
               this.newEditingTextSelectionAnchor = this.newEditingTextCaret;
            }

            this.newEditingTextEditTime = System.currentTimeMillis();
            return;
         case 205:
            if (!shift && start != end) {
               this.newEditingTextCaret = end;
            } else if (control) {
               int caret = this.newEditingTextCaret;
               while (caret < this.newEditingText.length() && !Character.isWhitespace(this.newEditingText.charAt(caret))) {
                  caret++;
               }

               while (caret < this.newEditingText.length() && Character.isWhitespace(this.newEditingText.charAt(caret))) {
                  caret++;
               }

               this.newEditingTextCaret = caret;
            } else {
               this.newEditingTextCaret = Math.min(this.newEditingText.length(), this.newEditingTextCaret + 1);
            }

            if (!shift) {
               this.newEditingTextSelectionAnchor = this.newEditingTextCaret;
            }

            this.newEditingTextEditTime = System.currentTimeMillis();
            return;
         case 207:
            this.newEditingTextCaret = this.newEditingText.length();
            if (!shift) {
               this.newEditingTextSelectionAnchor = this.newEditingTextCaret;
            }

            this.newEditingTextEditTime = System.currentTimeMillis();
            return;
         default:
            if (control) {
               if (keyCode == 46) {
                  String selected = this.getSelectedNewText();
                  if (!selected.isEmpty()) {
                     this.setNewTextClipboard(selected);
                  }
               } else if (keyCode == 47) {
                  this.insertNewTextString(this.getNewTextClipboard());
               } else if (keyCode == 45) {
                  String selected = this.getSelectedNewText();
                  if (!selected.isEmpty()) {
                     this.setNewTextClipboard(selected);
                     this.deleteNewTextSelection();
                  }
               }

               return;
            }

            if (!Character.isISOControl(typedChar)) {
               this.insertNewTextString(String.valueOf(typedChar));
            }
      }
   }

   private void cancelNewDoubleEditing() {
      this.newEditingDouble = null;
      this.newEditingDoubleText = "";
      this.newEditingDoubleCaret = 0;
      this.newEditingDoubleSelectionAnchor = 0;
      this.newEditingDoubleScroll = 0.0F;
   }

   private void commitNewDoubleEditing() {
      if (this.newEditingDouble == null) {
         return;
      }

      DoubleValue setting = this.newEditingDouble;
      String text = this.newEditingDoubleText == null ? "" : this.newEditingDoubleText.trim();
      Double parsed = null;
      if (!text.isEmpty() && !"-".equals(text) && !".".equals(text) && !"-.".equals(text)) {
         try {
            parsed = Double.parseDouble(text);
         } catch (NumberFormatException e) {
            parsed = null;
         }
      }

      if (parsed != null && !Double.isNaN(parsed) && !Double.isInfinite(parsed)) {
         int decimalPlaces = Math.max(0, setting.getDecimalPlaces());
         double scale = Math.pow(10.0, decimalPlaces);
         double rounded = Math.round(parsed * scale) / scale;
         rounded = Math.max(setting.getMinValue(), Math.min(setting.getMaxValue(), rounded));
         if (Math.abs(rounded - setting.getValue()) > 1.0E-9) {
            setting.setValue(rounded);
            this.syncNewRangeSetting(setting);
            setting.notifyValueChanged();
            setting.notifyUserChanged();
         }

         ClientSounds.playSound(ClientSounds.AUGUSTUS_TEXTURE);
      }

      this.cancelNewDoubleEditing();
   }

   private int getNewDoubleSelectionStart() {
      return Math.min(this.newEditingDoubleCaret, this.newEditingDoubleSelectionAnchor);
   }

   private int getNewDoubleSelectionEnd() {
      return Math.max(this.newEditingDoubleCaret, this.newEditingDoubleSelectionAnchor);
   }

   private boolean deleteNewDoubleSelection() {
      int start = this.getNewDoubleSelectionStart();
      int end = this.getNewDoubleSelectionEnd();
      if (start == end) {
         return false;
      }

      this.newEditingDoubleText = this.newEditingDoubleText.substring(0, start) + this.newEditingDoubleText.substring(end);
      this.newEditingDoubleCaret = start;
      this.newEditingDoubleSelectionAnchor = start;
      this.newEditingDoubleEditTime = System.currentTimeMillis();
      return true;
   }

   private void insertNewDoubleChar(char c) {
      if (this.newEditingDoubleText.length() >= 16) {
         this.deleteNewDoubleSelection();
      }

      int start = this.getNewDoubleSelectionStart();
      int end = this.getNewDoubleSelectionEnd();
      String candidate = this.newEditingDoubleText.substring(0, start) + c + this.newEditingDoubleText.substring(end);
      if (candidate.length() <= 16 && candidate.matches("-?\\d*\\.?\\d*")) {
         this.newEditingDoubleText = candidate;
         this.newEditingDoubleCaret = start + 1;
         this.newEditingDoubleSelectionAnchor = this.newEditingDoubleCaret;
         this.newEditingDoubleEditTime = System.currentTimeMillis();
      }
   }

   public void editingKeyTyped(char typedChar, int keyCode) {
      if (this.newListeningKeybind != null) {
         KeybindSetting setting = this.newListeningKeybind;
         setting.setKeyCode(keyCode == 1 ? -1 : keyCode);
         setting.notifyValueChanged();
         setting.notifyUserChanged();
         this.newListeningKeybind = null;
         ClientSounds.playSound(ClientSounds.AUGUSTUS_TEXTURE);
         return;
      }

      if (this.newEditingTextSetting != null) {
         this.editingTextKeyTyped(typedChar, keyCode);
         return;
      }

      if (this.newEditingDouble == null) {
         return;
      }

      boolean shift = Keyboard.isKeyDown(42) || Keyboard.isKeyDown(54);
      boolean control = KeyboardInputUtil.isCtrlDown();
      if (control && keyCode == 30) {
         this.newEditingDoubleSelectionAnchor = 0;
         this.newEditingDoubleCaret = this.newEditingDoubleText.length();
         this.newEditingDoubleEditTime = System.currentTimeMillis();
         return;
      }

      int start = this.getNewDoubleSelectionStart();
      int end = this.getNewDoubleSelectionEnd();
      switch (keyCode) {
         case 1:
            this.cancelNewDoubleEditing();
            return;
         case 28:
         case 156:
            this.commitNewDoubleEditing();
            return;
         case 14:
            if (!this.deleteNewDoubleSelection() && this.newEditingDoubleCaret > 0) {
               int caret = this.newEditingDoubleCaret;
               this.newEditingDoubleText = this.newEditingDoubleText.substring(0, caret - 1) + this.newEditingDoubleText.substring(caret);
               this.newEditingDoubleCaret = caret - 1;
               this.newEditingDoubleSelectionAnchor = this.newEditingDoubleCaret;
               this.newEditingDoubleEditTime = System.currentTimeMillis();
            }

            return;
         case 211:
            if (!this.deleteNewDoubleSelection() && this.newEditingDoubleCaret < this.newEditingDoubleText.length()) {
               int caret = this.newEditingDoubleCaret;
               this.newEditingDoubleText = this.newEditingDoubleText.substring(0, caret) + this.newEditingDoubleText.substring(caret + 1);
               this.newEditingDoubleSelectionAnchor = caret;
               this.newEditingDoubleEditTime = System.currentTimeMillis();
            }

            return;
         case 199:
            this.newEditingDoubleCaret = 0;
            if (!shift) {
               this.newEditingDoubleSelectionAnchor = 0;
            }

            this.newEditingDoubleEditTime = System.currentTimeMillis();
            return;
         case 203:
            if (!shift && start != end) {
               this.newEditingDoubleCaret = start;
            } else {
               this.newEditingDoubleCaret = Math.max(0, this.newEditingDoubleCaret - 1);
            }

            if (!shift) {
               this.newEditingDoubleSelectionAnchor = this.newEditingDoubleCaret;
            }

            this.newEditingDoubleEditTime = System.currentTimeMillis();
            return;
         case 205:
            if (!shift && start != end) {
               this.newEditingDoubleCaret = end;
            } else {
               this.newEditingDoubleCaret = Math.min(this.newEditingDoubleText.length(), this.newEditingDoubleCaret + 1);
            }

            if (!shift) {
               this.newEditingDoubleSelectionAnchor = this.newEditingDoubleCaret;
            }

            this.newEditingDoubleEditTime = System.currentTimeMillis();
            return;
         case 207:
            this.newEditingDoubleCaret = this.newEditingDoubleText.length();
            if (!shift) {
               this.newEditingDoubleSelectionAnchor = this.newEditingDoubleCaret;
            }

            this.newEditingDoubleEditTime = System.currentTimeMillis();
            return;
         default:
            if (!control && !Character.isISOControl(typedChar) && (typedChar == '-' || typedChar == '.' || typedChar >= '0' && typedChar <= '9')) {
               this.insertNewDoubleChar(typedChar);
            }
      }
   }

   private void cycleNewStringValue(StringValue setting, int direction) {
      String[] options = setting.getOptions();
      if (options == null || options.length == 0) {
         return;
      }

      int index = setting.getSelectedIndex();
      if (index < 0) {
         index = 0;
      }

      index = (index + direction) % options.length;
      if (index < 0) {
         index += options.length;
      }

      String next = options[index];
      if (!next.equals(setting.getSelectedValue())) {
         setting.notifyUserChanged();
         setting.setSelectedValue(next);
         ClientSounds.playSound(ClientSounds.AUGUSTUS_TEXTURE);
      }
   }

   private void toggleNewMaximize() {
      if (this.isFullScreen()) {
         this.setWidth(this.getWindowWidth());
         this.setHeight(this.getWindowHeight());
         this.setX(this.getWindowX());
         this.setY(this.getWindowY());
      } else {
         this.saveWindowedLayout();
         this.setWidth(mc.getFramebuffer().framebufferWidth);
         this.setHeight(mc.getFramebuffer().framebufferHeight);
         this.setX((byte)0);
         this.setY((byte)0);
      }

      this.setFullScreen(!this.isFullScreen());
      this.newModuleScrollOffset = 0;
      this.newSettingsScrollOffset = 0;
      this.newModuleScrollBar.resetPendingScroll();
      this.newSettingsScrollBar.resetPendingScroll();
      ClientSounds.playSound(ClientSounds.AUGUSTUS_TEXTURE);
   }

   private boolean handleNewClick(int localX, int localY, int button) throws IOException {
      NewHitTarget hit = this.findNewHitTarget(localX, localY);
      if (this.newEditingTextSetting != null) {
         boolean keepTextEditing = hit != null && hit.kind == HIT_TEXT_INPUT && hit.target == this.newEditingTextSetting;
         if (!keepTextEditing) {
            this.commitNewTextEditing();
         }
      }

      if (this.newEditingDouble != null) {
         boolean keepEditing = hit != null && hit.kind == HIT_DOUBLE_VALUE && hit.target == this.newEditingDouble;
         if (!keepEditing) {
            this.commitNewDoubleEditing();
         }
      }

      if (this.newListeningKeybind != null) {
         boolean keepListening = hit != null && hit.kind == HIT_KEYBIND_SETTING && hit.target == this.newListeningKeybind;
         if (!keepListening) {
            this.newListeningKeybind = null;
         }
      }

      if (hit == null || hit.kind != HIT_DOUBLE_VALUE) {
         this.newLastDoubleValueClick = null;
      }

      if (this.newMoreMenuOpen) {
         boolean popupHit = hit != null && (hit.kind == HIT_MENU_SHOW || hit.kind == HIT_MENU_SOUND || hit.kind == HIT_MENU_HOLD || hit.kind == HIT_MENU_LOAD || hit.kind == HIT_MENU_RESET);
         if (hit != null && hit.kind == HIT_MORE) {
            this.newMoreMenuOpen = false;
            return true;
         }

         if (!popupHit) {
            this.newMoreMenuOpen = false;
            return true;
         }
      }

      if (hit == null) {
         this.searchField.setFocused(false);
         this.newModuleScrollBar.mouseClicked(localX, localY, button);
         this.newSettingsScrollBar.mouseClicked(localX, localY, button);
         return false;
      }

      if (hit.kind != HIT_SEARCH && hit.kind != HIT_SEARCH_CLEAR) {
         this.searchField.setFocused(false);
      }

      switch (hit.kind) {
         case HIT_CATEGORY:
            if (button == 0) {
               CategoryTabButton tab = (CategoryTabButton)hit.target;
               boolean wasSearching = this.isSearching();
               this.searchField.setText("");
               this.lastSearchText = "";
               this.newConfigsSelected = false;
               this.selectedCategory2 = tab;
               this.newModuleScrollOffset = 0;
               this.newSettingsScrollOffset = 0;
               this.newModuleScrollBar.resetPendingScroll();
               this.newSettingsScrollBar.resetPendingScroll();
               this.newMoreMenuOpen = false;
               List<Module> modules = tab.getModules();
               Module first = null;

               for (Module candidate : modules) {
                  if (!candidate.isHiddenInGui()) {
                     first = candidate;
                     break;
                  }
               }

               if (first != null) {
                  this.selectedModule = first;
               }

               this.newPanelVersion++;
               ClientSounds.playSound(ClientSounds.AUGUSTUS_TEXTURE);
            }

            return true;
         case HIT_CONFIGS_TAB:
            if (button == 0) {
               this.searchField.setText("");
               this.lastSearchText = "";
               this.newConfigsSelected = true;
               this.newModuleScrollOffset = 0;
               this.newSettingsScrollOffset = 0;
               this.newModuleScrollBar.resetPendingScroll();
               this.newSettingsScrollBar.resetPendingScroll();
               this.newMoreMenuOpen = false;
               this.newPanelVersion++;
               ClientSounds.playSound(ClientSounds.AUGUSTUS_TEXTURE);
            }

            return true;
         case HIT_SEARCH:
            if (button == 0) {
               if (this.selectedModule != null) {
                  this.selectedModule.setBindingKey(false);
               }

               this.searchField.mouseClicked(
                  this.getNewSearchX() + 30,
                  this.getNewSearchY(),
                  this.getNewSearchWidth() - 30 - 18,
                  this.getNewSearchHeight(),
                  localX,
                  localY,
                  button,
                  FontManager.rubikGuiBody
               );
            }

            return true;
         case HIT_SEARCH_CLEAR:
            if (button == 0) {
               this.clearSearch();
               this.searchField.setFocused(true);
               ClientSounds.playSound(ClientSounds.AUGUSTUS_TEXTURE);
            }

            return true;
         case HIT_MODULE:
            Module module = (Module)hit.target;
            if (button == 0) {
               module.toggle();
               ClientSounds.playSound(ClientSounds.AUGUSTUS_TEXTURE);
            } else if (button == 1) {
               this.newConfigsSelected = false;
               if (this.selectedModule != module) {
                  this.selectedModule = module;
                  this.newSettingsScrollOffset = 0;
                  this.newSettingsScrollBar.resetPendingScroll();
                  this.newMoreMenuOpen = false;
                  this.newActiveSetting = null;
                  this.newPanelVersion++;
               }

               ClientSounds.playSound(ClientSounds.AUGUSTUS_TEXTURE);
            }

            return true;
         case HIT_MODULE_SWITCH:
            if (button == 0) {
               ((Module)hit.target).toggle();
               ClientSounds.playSound(ClientSounds.AUGUSTUS_TEXTURE);
            }

            return true;
         case HIT_KEYBIND:
            if (button == 0) {
               ((Module)hit.target).setBindingKey(true);
               ClientSounds.playSound(ClientSounds.AUGUSTUS_TEXTURE);
            }

            return true;
         case HIT_MORE:
            if (button == 0) {
               this.newMoreMenuOpen = !this.newMoreMenuOpen;
               this.newMenuModule = this.selectedModule;
               if (this.newMoreMenuOpen) {
                  this.newPopupProgress = 0.0F;
               }

               ClientSounds.playSound(ClientSounds.AUGUSTUS_TEXTURE);
            }

            return true;
         case HIT_BOOLEAN:
            if (button == 0) {
               BooleanValue booleanValue = (BooleanValue)hit.target;
               booleanValue.setValue(!booleanValue.getValue());
               ClientSounds.playSound(ClientSounds.AUGUSTUS_TEXTURE);
            }

            return true;
         case HIT_GROUP:
            if (button == 0) {
               SettingGroup group = (SettingGroup)hit.target;
               group.setExpanded(!group.isExpanded());
               ClientSounds.playSound(ClientSounds.AUGUSTUS_TEXTURE);
            }

            return true;
         case HIT_DOUBLE:
            if (button == 0) {
               DoubleValue doubleValue = (DoubleValue)hit.target;
               this.newDraggingDouble = doubleValue;
               this.newDraggingTrackX = hit.auxX;
               this.newDraggingTrackW = hit.auxW;
               this.applyNewDoubleFromMouse(doubleValue, hit.auxX, hit.auxW, localX);
               ClientSounds.playSound(ClientSounds.AUGUSTUS_TEXTURE);
            }

            return true;
         case HIT_DOUBLE_VALUE:
            if (button == 0) {
               DoubleValue doubleValue = (DoubleValue)hit.target;
               long now = System.currentTimeMillis();
               if (this.newEditingDouble == doubleValue) {
                  this.positionNewDoubleCaretAt(localX, hit.x2 - 4);
               } else if (this.newLastDoubleValueClick == doubleValue && now - this.newLastDoubleValueClickTime <= 450L) {
                  this.startEditingNewDouble(doubleValue);
               } else {
                  this.newLastDoubleValueClick = doubleValue;
                  this.newLastDoubleValueClickTime = now;
               }
            }

            return true;
         case HIT_STRING:
            if (button == 0) {
               StringValue stringValue = (StringValue)hit.target;
               if ("__TOGGLE__".equals(hit.text)) {
                  this.toggleNewStringExpanded(stringValue);
                  ClientSounds.playSound(ClientSounds.AUGUSTUS_TEXTURE);
               } else if ("__PREV__".equals(hit.text)) {
                  this.cycleNewStringValue(stringValue, -1);
               } else if ("__NEXT__".equals(hit.text)) {
                  this.cycleNewStringValue(stringValue, 1);
               } else if (!hit.text.equals(stringValue.getSelectedValue())) {
                  stringValue.notifyUserChanged();
                  stringValue.setSelectedValue(hit.text);
                  ClientSounds.playSound(ClientSounds.AUGUSTUS_TEXTURE);
               }
            }

            return true;
         case HIT_NAMED_TOGGLE:
            if (button == 0) {
               this.toggleNewNamedExpanded((NamedOptionSetting)hit.target);
               ClientSounds.playSound(ClientSounds.AUGUSTUS_TEXTURE);
            }

            return true;
         case HIT_NAMED_OPTION:
            if (button == 0) {
               NamedOptionSetting namedSetting = (NamedOptionSetting)hit.target;
               EnumSettingOption[] namedOptions = namedSetting.getOptions();
               if (namedOptions != null) {
                  for (EnumSettingOption option : namedOptions) {
                     if (option != null && option.getDisplayName() != null && option.getDisplayName().equals(hit.text)) {
                        if (!option.equals(namedSetting.getSelectedOption())) {
                           namedSetting.notifyUserChanged();
                           namedSetting.setSelectedOption(option);
                           ClientSounds.playSound(ClientSounds.AUGUSTUS_TEXTURE);
                        }
                        break;
                     }
                  }
               }
            }

            return true;
         case HIT_MULTI_TOGGLE:
            if (button == 0) {
               Setting multiSetting = (Setting)hit.target;
               this.toggleNewMultiExpanded(multiSetting);
               ClientSounds.playSound(ClientSounds.AUGUSTUS_TEXTURE);
            }

            return true;
         case HIT_MULTI_OPTION:
            if (button == 0) {
               Setting multiSetting = (Setting)hit.target;
               try {
                  int optionIndex = Integer.parseInt(hit.text);
                  this.toggleNewMultiOption(multiSetting, optionIndex);
                  ClientSounds.playSound(ClientSounds.AUGUSTUS_TEXTURE);
               } catch (NumberFormatException var11) {
               }
            }

            return true;
         case HIT_TEXT_INPUT:
            if (button == 0) {
               TextInputSetting textSetting = (TextInputSetting)hit.target;
               if (this.newEditingTextSetting != textSetting) {
                  this.startEditingNewText(textSetting, localX, hit.auxX, hit.auxW);
               } else {
                  this.positionNewTextCaretAt(localX, hit.auxX, hit.auxW);
               }
            }

            return true;
         case HIT_DYNAMIC_ADD:
            if (button == 0) {
               DynamicSettingList list = (DynamicSettingList)hit.target;
               if (list.canAddEntry()) {
                  list.addEntry();
                  list.notifyValueChanged();
                  list.notifyUserChanged();
                  ClientSounds.playSound(ClientSounds.AUGUSTUS_TEXTURE);
               }
            }

            return true;
         case HIT_DYNAMIC_REMOVE:
            if (button == 0) {
               DynamicSettingList list = (DynamicSettingList)hit.target;
               try {
                  int entryIndex = Integer.parseInt(hit.text);
                  if (list.canRemoveEntry() && entryIndex >= 0 && entryIndex < list.getEntryCount()) {
                     list.removeEntry(entryIndex);
                     list.notifyValueChanged();
                     list.notifyUserChanged();
                     ClientSounds.playSound(ClientSounds.AUGUSTUS_TEXTURE);
                  }
               } catch (NumberFormatException var12) {
               }
            }

            return true;
         case HIT_KEYBIND_SETTING:
            if (button == 0) {
               this.newListeningKeybind = (KeybindSetting)hit.target;
            } else if (button == 1) {
               KeybindSetting keybindSetting = (KeybindSetting)hit.target;
               this.newListeningKeybind = null;
               keybindSetting.setKeyCode(0);
               keybindSetting.notifyValueChanged();
               keybindSetting.notifyUserChanged();
               ClientSounds.playSound(ClientSounds.AUGUSTUS_TEXTURE);
            }

            return true;
         case HIT_FALLBACK:
            Setting fallback = (Setting)hit.target;
            this.newActiveSetting = fallback;
            fallback.mouseClicked(localX, localY, button);
            return true;
         case HIT_MENU_SHOW:
            if (this.newMenuModule != null) {
               this.newMenuModule.setShowInArrayList(!this.newMenuModule.isShownInArrayList());
               ClientSounds.playSound(ClientSounds.AUGUSTUS_TEXTURE);
            }

            return true;
         case HIT_MENU_SOUND:
            if (this.newMenuModule != null) {
               this.newMenuModule.setToggleSoundEnabled(!this.newMenuModule.isToggleSoundEnabled());
               ClientSounds.playSound(ClientSounds.AUGUSTUS_TEXTURE);
            }

            return true;
         case HIT_MENU_HOLD:
            if (this.newMenuModule != null) {
               this.newMenuModule.setKeyHoldMode(!this.newMenuModule.isKeyHoldMode());
               ClientSounds.playSound(ClientSounds.AUGUSTUS_TEXTURE);
            }

            return true;
         case HIT_MENU_LOAD:
            if (this.newMenuModule != null) {
               this.newMenuModule.setLoadFromConfig(!this.newMenuModule.isLoadFromConfig());
               ClientSounds.playSound(ClientSounds.AUGUSTUS_TEXTURE);
            }

            return true;
         case HIT_MENU_RESET:
            if (this.newMenuModule != null) {
               for (Setting setting : (Iterable<Setting>)(this.newMenuModule.getSettings())) {
                  setting.resetToDefault();
               }

               this.newMoreMenuOpen = false;
               ClientSounds.playSound(ClientSounds.AUGUSTUS_TEXTURE);
            }

            return true;
         case HIT_MINIMIZE:
            this.closeWindow();
            this.closed = true;
            ClientSounds.playSound(ClientSounds.AUGUSTUS_TEXTURE);
            return true;
         case HIT_MAXIMIZE:
            this.toggleNewMaximize();
            return true;
         case HIT_CLOSE:
            this.closeWindow();
            this.closed = true;
            ClientSounds.playSound(ClientSounds.AUGUSTUS_TEXTURE);
            return true;
         case HIT_CONFIG_LOAD:
            if (button == 0) {
               JsonConfigFile configFile = (JsonConfigFile)hit.target;
               configFile.load();
               ClientSounds.playSound(ClientSounds.AUGUSTUS_TEXTURE);
            }

            return true;
         case HIT_CONFIG_SAVE:
            if (button == 0) {
               JsonConfigFile configFile = (JsonConfigFile)hit.target;
               configFile.save();
               ClientSounds.playSound(ClientSounds.AUGUSTUS_TEXTURE);
            }

            return true;
         default:
            return false;
      }
   }

   @Override
   public void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
      if (this.isVisible()) {
         if (ClientManagers.moduleManager.clickGui.isNewGuiMode()) {
            ScaledResolution sr = new ScaledResolution(mc);
            int scaledMouseX = mouseX * sr.getScaleFactor();
            int scaledMouseY = mouseY * sr.getScaleFactor();
            int localX = scaledMouseX - this.getX();
            int localY = scaledMouseY - this.getY();
            this.dragStartMouseX = scaledMouseX;
            this.dragStartMouseY = scaledMouseY;
            this.dragStartWindowX = this.getX();
            this.dragStartWindowY = this.getRawY();
            this.draggingTitleBar = false;
            this.resizing = false;
            this.mouseDragging = false;
            if (!this.isFullScreen() && localX >= this.getWidth() - 20 && localY >= this.getHeight() - 20 && localX < this.getWidth() && localY < this.getHeight()) {
               this.resizing = true;
               return;
            }

            if (this.handleNewClick(localX, localY, mouseButton)) {
               return;
            }

            if (!this.isFullScreen() && localX >= 0 && localX < this.getWidth() && localY >= 0 && localY < NEW_TOP_HEIGHT) {
               this.draggingTitleBar = true;
            }

            return;
         }

         super.mouseClicked(mouseX, mouseY, mouseButton);
         ScaledResolution sr = new ScaledResolution(mc);
         GL11.glPushMatrix();
         GL11.glScaled(1.0 / (double)sr.getScaleFactor(), 1.0 / (double)sr.getScaleFactor(), 1.0);
         mouseX *= sr.getScaleFactor();
         mouseY *= sr.getScaleFactor();
         GL11.glPushMatrix();
         mouseX -= this.getX();
         mouseY -= this.getY();
         GL11.glTranslatef((float)this.getX(), (float)this.getY(), 0.0F);
         if (this.handleSearchClick(mouseX, mouseY, mouseButton)) {
            // The click landed in the title bar search field, nothing below should react to it.
            GL11.glPopMatrix();
            GL11.glPopMatrix();
            return;
         }

         int cornerRadius2 = this.cornerRadius;
         int n = Math.max(this.cornerRadius, 30);
         int n2 = this.getWidth() - this.cornerRadius * 2;
         int n3 = this.getHeight() - this.cornerRadius - Math.max(this.cornerRadius, 30);
         if (!this.isMouseOver(cornerRadius2, n, n2, n3, mouseX, mouseY)) {
            GL11.glPopMatrix();
            GL11.glPopMatrix();
         } else {
            if ((mouseButton == 1 || mouseButton == 0) && !this.hoveringCategoryContextMenu) {
               this.contextMenuCategory = null;
            }

            n2 = this.getWidth() - this.cornerRadius - 210;
            if (this.isMouseOver((short)210, (byte)30, n2, (byte)60, mouseX, mouseY) && !this.hoveringModuleContextMenu) {
               for (CategoryTabButton categoryTabButton : (Iterable<CategoryTabButton>)(this.categoryTabs)) {
                  int height2 = categoryTabButton.height;
                  int width2 = categoryTabButton.width;
                  int top = categoryTabButton.top;
                  if (this.isMouseOver(categoryTabButton.left, top, width2, height2, mouseX, mouseY)) {
                     if (this.selectedCategory2 == categoryTabButton && mouseButton == 1) {
                        this.contextMenuCategory = categoryTabButton;
                        this.contextMenuX = mouseX;
                        this.contextMenuY = mouseY;
                        this.contextMenuModule = null;
                     } else if (!this.hoveringCategoryContextMenu) {
                        boolean wasSearching = this.isSearching();
                        this.searchField.setText("");
                        this.lastSearchText = "";
                        int moduleScrollOffset2 = this.moduleScrollOffset;
                        this.selectedCategory2.setScrollOffset(moduleScrollOffset2);
                        this.selectedCategory2 = categoryTabButton;
                        this.moduleScrollOffset = wasSearching ? 0 : categoryTabButton.getScrollOffset();
                        this.moduleScrollBar.resetPendingScroll();
                     }
                     break;
                  }
               }
            }

            if ((mouseButton == 1 || mouseButton == 0) && !this.hoveringModuleContextMenu) {
               this.contextMenuModule = null;
            }

            if ((mouseButton == 1 || mouseButton == 0) && !this.hoveringModuleContextMenu) {
               this.contextMenuModule = null;
            }

            for (Module module : this.getVisibleModules()) {
               if (!module.isHiddenInGui()) {
                  int n9 = module.getGuiX() - 2;
                  n = module.getGuiY();
                  n3 = module.getGuiHeight() + 2;
                  if (this.isMouseOver(n9, n, (short)160, n3, mouseX, mouseY)) {
                     if (mouseButton == 1) {
                        if (this.selectedModule == module && !(module instanceof ClientAntiCheat)) {
                           this.contextMenuX = mouseX;
                           this.contextMenuY = mouseY;
                           this.contextMenuModule = module;
                           this.contextMenuCategory = null;
                        }

                        this.selectedModule = module;
                        break;
                     }

                     if (mouseButton == 0 && !this.hoveringModuleContextMenu) {
                        module.toggle();
                        break;
                     }
                  }
               }
            }

            if (this.hoveringCategoryContextMenu && mouseButton == 0) {
               this.handleCategoryContextMenuClick(mouseX, mouseY);
            }

            if (!this.hoveringModuleContextMenu) {
               this.categoryScrollBar.mouseClicked(mouseX, mouseY, mouseButton);
               this.moduleScrollBar.mouseClicked(mouseX, mouseY, mouseButton);
            } else if (mouseButton == 0) {
               this.handleModuleContextMenuClick(mouseX, mouseY);
            }

            GL11.glPushMatrix();
            GL11.glTranslatef(210.0F, 95.0F, 0.0F);
            mouseX -= 210;
            mouseY -= 95;
            n = this.getWidth() - 210 - this.cornerRadius - (this.settingsPanel.verticalScrollVisible ? 15 : 0);
            if (this.isMouseOver((byte)0, (byte)0, n, this.getHeight() - 95 - this.cornerRadius - (this.settingsPanel.horizontalScrollVisible ? 15 : 0), mouseX, mouseY) && !this.hoveringModuleContextMenu) {
               boolean flag;
               exitBlock: {
                  if (this.contextMenuSetting != null) {
                     if (this.contextMenuSetting.mouseClicked(mouseX, mouseY, mouseButton)) {
                        flag = true;
                        break exitBlock;
                     }
                  }

                  flag = false;
               }

               if (!flag) {
                  this.settingsPanel.mouseClicked(mouseX, mouseY, mouseButton);
               }
            }

            n2 = this.getWidth() - 210 - this.cornerRadius;
            n3 = this.getHeight() - 95 - this.cornerRadius;
            if (this.isMouseOver((byte)0, (byte)0, n2, n3, mouseX, mouseY) && !this.hoveringModuleContextMenu) {
               this.settingsPanel.handleScrollBarClick(mouseX, mouseY, mouseButton);
            }

            GL11.glPopMatrix();
            GL11.glPopMatrix();
            GL11.glPopMatrix();
            ClickGuiListener.onClickGui3();
         }
      }
   }

   public boolean isHoveringModuleContextMenu() {
      return this.hoveringModuleContextMenu;
   }

   private void drawCategoryContextMenu(int n, int n2) {
      if (!Augustus.getInstance().isConfigEditingEnabled()) {
         Augustus.getInstance().getClass();
      } else {
         RenderUtil.drawRect6(this.contextMenuX, this.contextMenuY, this.contextMenuX + 130, this.contextMenuY + 78, 40, 39, 39);
         RenderUtil.drawRectOutline((double)this.contextMenuX, (double)this.contextMenuY, (double)(this.contextMenuX + 130), (double)(this.contextMenuY + 78), 1.0F, Color.BLACK);
         int colorInt = ClientManagers.moduleManager.clickGui.textColor.getColorInt((byte)0);
         CustomFontUtil consolas30 = FontManager.consolas30;
         double d = (double)(this.contextMenuX + 2);
         double d2 = (double)(this.contextMenuY + 2);
         int hoveredColor = RenderUtil.getHoveredColor(colorInt, 0.2, n, n2, this.contextMenuX, this.contextMenuY, 130, 19);
         double d3 = d2;
         double d4 = d;
         consolas30.drawString(SettingNameManager.translate("Import Settings"), d4, d3, hoveredColor);
         consolas30 = FontManager.consolas30;
         d = (double)(this.contextMenuX + 2);
         d2 = (double)(this.contextMenuY + 21);
         int hoveredColor2 = RenderUtil.getHoveredColor(colorInt, 0.2, n, n2, this.contextMenuX, this.contextMenuY + 21, 130, 19);
         double d5 = d2;
         double d6 = d;
         consolas30.drawString(SettingNameManager.translate("Export Settings"), d6, d5, hoveredColor2);
         consolas30 = FontManager.consolas30;
         d = (double)(this.contextMenuX + 2);
         d2 = (double)(this.contextMenuY + 40);
         int hoveredColor3 = RenderUtil.getHoveredColor(colorInt, 0.2, n, n2, this.contextMenuX, this.contextMenuY + 40, 130, 19);
         double d7 = d2;
         double d8 = d;
         consolas30.drawString(SettingNameManager.translate("LoadFromConfig"), d8, d7, hoveredColor3);
         consolas30 = FontManager.consolas30;
         d = (double)(this.contextMenuX + 2);
         d2 = (double)(this.contextMenuY + 59);
         int hoveredColor4 = RenderUtil.getHoveredColor(colorInt, 0.2, n, n2, this.contextMenuX, this.contextMenuY + 59, 130, 19);
         double d9 = d2;
         double d10 = d;
         consolas30.drawString(SettingNameManager.translate("ShowInArrayList"), d10, d9, hoveredColor4);
      }
   }

   public Module getSelectedModule() {
      return this.selectedModule;
   }

   private String getSelectedModuleName() {
      return this.getSelectedModule().getName();
   }

   public ArrayList getCategoryTabs() {
      return this.categoryTabs;
   }

   public void setSelectedModule(Module module) {
      if (module != null) {
         this.selectedModule = module;
      }
   }

}
