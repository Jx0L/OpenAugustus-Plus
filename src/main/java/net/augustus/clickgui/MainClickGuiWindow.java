package net.augustus.clickgui;

import net.augustus.Augustus;
import net.augustus.ClientManagers;
import net.augustus.config.ClipboardConfigCodec;
import net.augustus.events.listeners.ClickGuiListener;
import net.augustus.font.CustomFontUtil;
import net.augustus.font.FontManager;
import net.augustus.render.RenderUtil;
import net.augustus.settings.Setting;
import net.augustus.settings.SettingChangeListener;
import net.augustus.settings.SettingVisibilityRegistry;
import net.augustus.settings.property.StringProperty;
import net.augustus.ui.widgets.SmoothScrollBar;
import net.augustus.utils.ChatUtil;
import net.augustus.utils.audio.ClientSounds;
import net.augustus.utils.render.ColorUtil;
import java.awt.Color;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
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
      super.keyTyped(typedChar, keyCode);
      this.settingsPanel.keyTyped(typedChar, keyCode);
      ClickGuiListener.onClickGui3();
   }

   public void onClose() {
      this.settingsPanel.onClose();
      this.contextMenuModule = null;
      this.contextMenuCategory = null;
      this.searchField.setFocused(false);
      this.clearSearch();
   }

   @Override
   public void closeWindow() {
      // Hiding the window through its own title bar buttons must release the search field too,
      // otherwise it comes back focused (and glowing) the next time the window is opened from the dock.
      this.searchField.setFocused(false);
      super.closeWindow();
   }

   @Override
   public void mouseClickMove(int mouseX, int mouseY, int clickedMouseButton, long timeSinceLastClick) {
      super.mouseClickMove(mouseX, mouseY, clickedMouseButton, timeSinceLastClick);
      ScaledResolution sr = new ScaledResolution(mc);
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
      int accentColor = new Color(237, 66, 69).getRGB();
      int surfaceColor = RenderUtil.adjustColorBrightness(clickGui.headerColor.getColorInt((byte)0), -0.1);
      this.drawSearchToggle(mouseX, mouseY, textColor, accentColor, surfaceColor);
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
         accentColor,
         surfaceColor,
         "Search modules...",
         this.isSearchFieldHit(mouseX, mouseY),
         counter
      );
   }

   /**
    * The scope toggle in front of the search field: global searches every category, otherwise only
    * the modules of the selected tab are filtered.
    */
   private void drawSearchToggle(int mouseX, int mouseY, int textColor, int accentColor, int surfaceColor) {
      int x = this.getSearchToggleX();
      int y = this.getSearchY();
      boolean hovered = this.isSearchToggleHit(mouseX, mouseY);
      // Neutral chip in both modes; the scope is told by a small dot and the label brightness, so the
      // title bar is not dominated by a solid accent block.
      int fill = ColorUtil.applyAlphaMask(RenderUtil.adjustColorBrightness(surfaceColor, hovered ? 0.14 : 0.0), 210);
      int border = ColorUtil.applyAlphaMask(0xFFFFFF, hovered ? 52 : 24);
      SearchField.drawPillWithBorder(x, y, SEARCH_TOGGLE_WIDTH, SEARCH_HEIGHT, border, fill);

      int dotColor = globalSearch ? ColorUtil.applyAlphaMask(accentColor, hovered ? 235 : 200) : ColorUtil.applyAlphaMask(textColor, 85);
      int dotX = x + 12;
      int dotY = y + SEARCH_HEIGHT / 2 - 3;
      RenderUtil.drawRoundedRect((float)dotX, (float)dotY, (float)(dotX + 6), (float)(dotY + 6), 3.0F, 1, dotColor);

      CustomFontUtil font = FontManager.consolas30;
      String label = globalSearch ? "Global" : "Category";
      int labelColor = globalSearch ? textColor : ColorUtil.applyAlphaMask(textColor, 145);
      int labelX = x + 23;
      int labelY = y + (SEARCH_HEIGHT - (int)font.getFontHeight()) / 2 + 1;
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
      super.mouseReleased(mouseX, mouseY, state);
      ScaledResolution sr = new ScaledResolution(mc);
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

   @Override
   public void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
      if (this.isVisible()) {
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
