package net.augustus.ui.config;

import net.augustus.ClientManagers;
import net.augustus.clickgui.MainClickGuiWindow;
import net.augustus.font.CustomFontUtil;
import net.augustus.render.RenderUtil;
import java.io.File;
import java.io.IOException;
import net.augustus.utils.TimeHelper;

public abstract class AbstractConfigListItem {
   private final String author;
   private final TimeHelper loadCooldownTimer;
   private int x;
   private int tooltipX;
   private int cachedNameWidth;
   private String updatedTime;
   private final TimeHelper hoverTimer;
   private final TimeHelper doubleClickTimer;
   private int lastMouseX;
   private int tooltipY;
   private int width;
   private CustomFontUtil fontRenderer;
   private int lastMouseY;
   private final boolean editable;
   private boolean rendered;
   private boolean hovered;
   private int y;
   private String updatedDate;
   private String configName = "";
   private int height;
   private String parentFolder = "";
   private int depth = 0;

   public void renderTooltip() {
      if (this.rendered && this.updatedDate != null && this.updatedTime != null && !this.updatedDate.isEmpty() && !this.updatedTime.isEmpty()) {
         float f = (float)(this.x - 5);
         float f2 = (float)this.y;
         String configName2 = this.getDisplayName();
         boolean isHovered = RenderUtil.isHovered(
            f, f2, this.fontRenderer.getStringWidth(configName2) + 10.0F, (float)(this.height + 2), this.lastMouseX, this.lastMouseY
         );
         if (isHovered) {
            if (!this.hovered) {
               this.hoverTimer.reset();
               this.tooltipX = -1337;
               this.tooltipY = -1337;
            }

            if (this.hoverTimer.reached2(500L)) {
               if (this.tooltipX == -1337 && this.tooltipY == -1337) {
                  this.tooltipX = this.lastMouseX;
                  this.tooltipY = this.lastMouseY;
               }

               String str = "Updated: " + this.updatedDate + " " + this.updatedTime + " by " + this.author;
               int tooltipY2 = this.tooltipY;
               int tooltipX2 = this.tooltipX;
               MainClickGuiWindow.drawTooltip(this.fontRenderer, str, tooltipX2, tooltipY2);
            }
         }

         this.hovered = isHovered;
      }
   }

   public CustomFontUtil getFontRenderer() {
      return this.fontRenderer;
   }

   public abstract void loadConfig();

   public void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
      if (mouseButton == 0 && this.getFontRenderer() != null) {
         if (RenderUtil.isHovered((float)(this.getX() - 5), (float)this.getY(), (float)((int)(this.getFontRenderer().getStringWidth(this.getDisplayName()) + 10.0F)), (float)(this.getHeight() + 2), mouseX, mouseY)) {
            if (!this.doubleClickTimer.reached2(500L)) {
               if (this.loadCooldownTimer.reached2(1000L)) {
                  this.loadCooldownTimer.reset();
                  this.loadConfig();
               }
            }

            this.doubleClickTimer.reset();
         }
      }
   }

   public int getY() {
      return this.y;
   }

   public int getX() {
      return this.x;
   }

   public String getConfigName() {
      return this.configName;
   }

   public String getDisplayName() {
      return this.configName;
   }

   public boolean isFolder() {
      return false;
   }

   public String getParentFolder() {
      return this.parentFolder;
   }

   public int getDepth() {
      return this.depth;
   }

   public void setTreePosition(String parentFolder, int depth) {
      this.parentFolder = parentFolder;
      this.depth = depth;
   }

   public String getSelectionKey() {
      return (this.isFolder() ? "/" : "") + (this.parentFolder.isEmpty() ? "" : this.parentFolder + File.separator) + this.configName;
   }

   public void mouseClickMove(int mouseX, int mouseY, int clickedMouseButton, long timeSinceLastClick) {
   }

   public int getWidth() {
      return this.width;
   }

   public void mouseReleased(int mouseX, int mouseY, int state) {
   }


   public int getHeight() {
      return this.height;
   }

   public AbstractConfigListItem(String str, String str2, String str3, String str4, boolean flag) {
      this.updatedDate = "";
      this.updatedTime = "";
      this.doubleClickTimer = new TimeHelper();
      this.loadCooldownTimer = new TimeHelper();
      this.hoverTimer = new TimeHelper();
      this.rendered = false;
      this.cachedNameWidth = -1;
      this.configName = str;
      this.updatedDate = str3;
      this.updatedTime = str4;
      this.author = str2;
      this.x = 0;
      this.y = 0;
      this.width = 0;
      this.height = 0;
      this.fontRenderer = null;
      this.editable = flag;
   }

   public boolean isEditable() {
      return this.editable;
   }

   public void keyTyped(char typedChar, int keyCode) throws IOException {
   }

   public void renderItem(int n, int n2, int n3, int n4, int n5, int n6, CustomFontUtil customFontUtil, boolean flag) {
      this.x = n;
      this.y = n2;
      this.lastMouseX = n5;
      this.lastMouseY = n6;
      this.width = n3;
      this.height = n4;
      this.fontRenderer = customFontUtil;
      if (this.cachedNameWidth == -1) {
         this.cachedNameWidth = (int)customFontUtil.getStringWidth(this.getDisplayName());
      }

      int n7;
      if (flag) {
         n7 = RenderUtil.getHoveredColor(ClientManagers.moduleManager.clickGui.hoverTextColor.getColorInt((byte)0), 0.2, n5, n6, n - 5, n2, this.cachedNameWidth + 10, n4 + 2);
      } else {
         n7 = ClientManagers.moduleManager.clickGui.textColor.getColorInt((byte)0);
         n7 = RenderUtil.getHoveredColor(n7, 0.2, n5, n6, n - 5, n2, this.cachedNameWidth + 10, n4 + 2);
      }

      int n8 = n7;
      double d = (double)n;
      double d2 = (double)n2;
      customFontUtil.drawString(this.getDisplayName(), d, d2, n8);
      this.rendered = true;
   }



}
