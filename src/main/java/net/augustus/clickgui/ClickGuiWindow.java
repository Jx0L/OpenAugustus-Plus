package net.augustus.clickgui;

import net.augustus.Augustus;
import net.augustus.ClientManagers;
import net.augustus.config.ClientSettingsConfigFile;
import net.augustus.font.CustomFontUtil;
import net.augustus.font.FontManager;
import net.augustus.modules.misc.ClientSettings;
import net.augustus.render.RenderUtil;
import net.augustus.settings.BlurShadowSettings;
import net.augustus.settings.property.BooleanProperty;
import net.augustus.settings.property.IntegerProperty;
import net.augustus.utils.audio.ClientSounds;
import net.augustus.utils.render.BlurShadowManager;
import net.augustus.utils.render.ColorUtil;
import net.augustus.utils.render.ShaderRenderPass;
import net.augustus.utils.shader.RoundRectShader;
import java.awt.Color;
import java.io.IOException;
import net.augustus.modules.AbstractFeature;
import net.augustus.modules.render.ClickGui;
import net.augustus.utils.interfaces.MC;
import net.minecraft.client.gui.ScaledResolution;
import org.lwjgl.opengl.GL11;

public class ClickGuiWindow extends AbstractFeature implements MC {
   private int dragStartMouseY;
   private boolean mouseDragging;
   private final int defaultWidth;
   private CustomFontUtil titleFont;
   private String title;
   private final IntegerProperty windowHeight;
   private int lastMouseY;
   private final BooleanProperty visible;
   private final IntegerProperty windowX;
   private final IntegerProperty width;
   private final IntegerProperty height;
   private final BooleanProperty fullScreen;
   private int lastMouseX;
   private final IntegerProperty x;
   private final IntegerProperty windowWidth;
   private int dragStartMouseX;
   public boolean closed;
   private final int defaultHeight;
   private boolean resizing;
   private int dragStartWindowX;
   private boolean draggingTitleBar;
   private final IntegerProperty windowY;
   private int dragStartWindowY;
   private final IntegerProperty y;
   public int cornerRadius;
   private float openProgress;
   private boolean opening;
   private boolean layoutRestorePending;
   private long lastAnimationTime = System.currentTimeMillis();
   private static long lastLayoutSaveTime;

   /**
    * Persists the window layout right away instead of waiting for a clean client shutdown. A crash
    * or a forced close used to drop the current arrangement, which then looked like the ClickGui
    * and Configs windows had reset their position on the next launch.
    */
   public static void saveLayout(boolean force) {
      long now = System.currentTimeMillis();
      if (!force && now - lastLayoutSaveTime < 1000L) {
         return;
      }

      lastLayoutSaveTime = now;

      try {
         Augustus augustus = Augustus.getInstance();
         if (augustus.getConfigManager() != null) {
            augustus.getConfigManager().clientSettingsConfig.save();
         }
      } catch (Throwable e) {
         System.err.println("[OpenAugustus] Failed to save the ClickGui window layout");
      }
   }

   /**
    * Keeps a window reachable when the framebuffer size, the GUI scale or the saved layout
    * changed. Only the part that ended up outside the screen is corrected, the size and the
    * visibility of the window are left untouched.
    */
   public void clampToScreen(int framebufferWidth, int framebufferHeight) {
      if (this.isFullScreen()) {
         return;
      }

      int width = this.getWidth() > 0 ? this.getWidth() : this.defaultWidth;
      int height = this.getHeight() > 0 ? this.getHeight() : this.defaultHeight;
      this.setWidth(width);
      this.setHeight(height);
      int clampedX;
      int clampedY;
      if (this.getX() < 0 && this.getRawY() < 0 && this.getWindowX() < 0 && this.getWindowY() < 0) {
         // A brand new settings file still holds the "unplaced" defaults (negative values derived
         // from the -1 passed to the constructor), so centre these windows once.
         clampedX = Math.max(0, framebufferWidth / 2 - width / 2);
         clampedY = Math.max(0, framebufferHeight / 2 - height / 2);
      } else {
         clampedX = Math.min(Math.max(this.getX(), 0), Math.max(0, framebufferWidth - width));
         clampedY = Math.min(Math.max(this.getRawY(), 0), Math.max(0, framebufferHeight - height));
      }

      if (clampedX != this.getX() || clampedY != this.getRawY()) {
         this.setX(clampedX);
         this.setY(clampedY);
      }

      this.saveWindowedLayout();
   }

   public void updateOpenAnimation(boolean screenClosing) {
      long now = System.currentTimeMillis();
      float elapsed = (float)Math.min(50L, now - this.lastAnimationTime);
      this.lastAnimationTime = now;
      ClickGui clickGui = ClientManagers.moduleManager.clickGui;
      this.opening = this.isVisible() && !screenClosing;
      if (!clickGui.animation.getValue()) {
         this.openProgress = this.opening ? 1.0F : 0.0F;
      } else if (this.opening) {
         this.openProgress = Math.min(1.0F, this.openProgress + elapsed / (float)Math.max(1.0, clickGui.animationOpenDuration.getValue()));
      } else {
         this.openProgress = Math.max(0.0F, this.openProgress - elapsed / (float)Math.max(1.0, clickGui.animationCloseDuration.getValue()));
      }

      if (this.layoutRestorePending && !this.isVisible() && this.openProgress <= 0.0F) {
         this.restoreWindowLayout();
      }
   }

   public void restartOpenAnimation() {
      this.openProgress = 0.0F;
      this.lastAnimationTime = System.currentTimeMillis();
   }

   public boolean isRendered() {
      return this.isVisible() || this.openProgress > 0.0F;
   }

   public boolean isAnimating() {
      return this.openProgress < 1.0F;
   }

   public float getFadeAlpha() {
      return ClientManagers.moduleManager.clickGui.animationFade.getValue() ? easeFade(this.openProgress, this.opening) : 1.0F;
   }

   public static float easeFade(float progress, boolean opening) {
      if (progress >= 1.0F) {
         return 1.0F;
      }

      float inverse = 1.0F - progress;
      return opening ? 1.0F - inverse * inverse * inverse : progress;
   }

   private int getAnimationOffset() {
      if (this.openProgress >= 1.0F || ClientManagers.moduleManager == null || ClientManagers.moduleManager.clickGui == null) {
         return 0;
      }

      float inverse = 1.0F - this.openProgress;
      float remaining = this.opening ? inverse * inverse * inverse * inverse * inverse : inverse * inverse;
      return -Math.round((float)ClientManagers.moduleManager.clickGui.animationDistance.getValue() * remaining);
   }

   private void restoreWindowLayout() {
      this.layoutRestorePending = false;
      this.setFullScreen(false);
      this.setWidth(this.getWindowWidth());
      this.setHeight(this.getWindowHeight());
      this.setX(this.getWindowX());
      this.setY(this.getWindowY());
   }

   public void setHeight(int n) {
      IntegerProperty height2 = this.height;
      Integer num = n;
      height2.setValue(num);
   }

   public void setY(int n) {
      IntegerProperty integerProperty = this.y;
      Integer num = n;
      integerProperty.setValue(num);
   }

   public boolean isMouseWithinBounds(int n, int n2, int n3, int n4, int n5, int n6) {
      return n5 >= n && n6 >= n2 && n5 < n3 && n6 < n4 && this.isVisible();
   }

   public void setX(int n) {
      IntegerProperty integerProperty = this.x;
      Integer num = n;
      integerProperty.setValue(num);
   }

   public boolean isVisible() {
      return (Boolean)this.visible.getValue();
   }

   public int getWindowHeight() {
      return (Integer)this.windowHeight.getValue();
   }

   public boolean isFullScreen() {
      return (Boolean)this.fullScreen.getValue();
   }

   public int getWindowX() {
      return (Integer)this.windowX.getValue();
   }

   public void keyTyped(char typedChar, int keyCode) throws IOException {
   }

   public void drawWindow(int n, int n2, float f) {
      if (this.isRendered()) {
         ScaledResolution sr = new ScaledResolution(mc);
         GL11.glPushMatrix();
         GL11.glScaled(1.0 / (double)sr.getScaleFactor(), 1.0 / (double)sr.getScaleFactor(), 1.0);
         n *= sr.getScaleFactor();
         n2 *= sr.getScaleFactor();
         GL11.glPushMatrix();
         if (this.mouseDragging && !this.isFullScreen()) {
            if (this.draggingTitleBar) {
               this.setX(n - (this.dragStartMouseX - this.dragStartWindowX));
               this.setY(n2 - (this.dragStartMouseY - this.dragStartWindowY));
               this.setWindowX(this.getX());
               this.setWindowY(this.getRawY());
            }

            if (this.resizing) {
               this.setWidth(Math.max(550, n - this.getX()));
               this.setHeight(Math.max(250, n2 - this.getY()));
            }
         }

         ClickGui clickGui = ClientManagers.moduleManager.clickGui;
         n -= this.getX();
         n2 -= this.getY();
         GL11.glTranslatef((float)this.getX(), (float)this.getY(), 0.0F);
         float radius = this.frameRadius();
         // Start feeding the blur/shadow pass as soon as the window becomes visible during the
         // open animation; gating on "animation finished" made both pop in at the very end.
         // The shadow mask is drawn with the same alpha as the fade, so it fades out together
         // with the window instead of staying at full strength during the close animation.
         float fadeAlpha = this.getFadeAlpha();
         boolean fadeVisible = fadeAlpha > 0.0F;
         BlurShadowManager.enableOneShotPass(fadeVisible && clickGui.clickGui.isBlurActive(), fadeVisible && clickGui.clickGui.isShadowActive());
         int colorInt = clickGui.backgroundColor.getColorInt((byte)0);
         BlurShadowManager.submitRenderTask(false, shaderRenderPass -> this.renderBackgroundPass(colorInt, clickGui, shaderRenderPass, fadeAlpha));
         int colorInt2 = clickGui.headerColor.getColorInt((byte)0);
         if (!this.isFullScreen() && clickGui.backgroundColor.getAlpha() > 0) {
            RenderUtil.drawResizeCornerTriangle((float)(this.getWidth() - 20), (float)(this.getHeight() - 20), (float)this.getWidth(), (float)this.getHeight(), radius, (byte)1, ColorUtil.applyAlphaMask(colorInt2, 80));
         }

         if (!this.isFullScreen() && clickGui.outline.getValue() && !clickGui.isClassicStyle()) {
            RoundRectShader.getInstance().drawButtonSurface(0.0F, 0.0F, (float)this.getWidth(), (float)this.getHeight(), radius, radius, 1.0F, false, 0, 0);
         }

         this.drawHeader(radius, colorInt2);
         int colorInt3 = clickGui.textColor.getColorInt((byte)0);
         int n8 = RenderUtil.adjustColorBrightness(colorInt3, 0.1);
         int n9 = this.getWidth() - 46;
         int n11 = this.isMouseOver(n9, (byte)0, (byte)46, (byte)30, n, n2) ? n8 : colorInt3;
         n9 = this.getWidth() - 92;
         int n13 = this.isMouseOver(n9, (byte)0, (byte)45, (byte)30, n, n2) ? n8 : colorInt3;
         n9 = this.getWidth() - 138;
         int n15 = this.isMouseOver(n9, (byte)0, (byte)45, (byte)30, n, n2) ? n8 : colorInt3;
         n9 = this.getWidth() - 46;
         if (this.isMouseOver(n9, (byte)0, (byte)46, (byte)30, n, n2)) {
            RenderUtil.drawTopRightRoundedRect((float)(this.getWidth() - 46), 0.0F, (float)this.getWidth(), 30.0F, radius, 1, new Color(237, 66, 69));
         }

         int n17 = RenderUtil.adjustColorBrightness(colorInt2, (double)0.05F);
         n9 = this.getWidth() - 92;
         if (this.isMouseOver(n9, (byte)0, (byte)45, (byte)30, n, n2)) {
            RenderUtil.drawRect3(this.getWidth() - 92, 0, this.getWidth() - 92 + 45, 30, n17);
         }

         n9 = this.getWidth() - 138;
         if (this.isMouseOver(n9, (byte)0, (byte)45, (byte)30, n, n2)) {
            RenderUtil.drawRect3(this.getWidth() - 138, 0, this.getWidth() - 138 + 45, 30, n17);
         }

         RenderUtil.drawLine2(this.getWidth() - 29, 10, this.getWidth() - 19, 20, 1.0F, n11);
         RenderUtil.drawLine2(this.getWidth() - 19, 10, this.getWidth() - 29, 20, 1.0F, n11);
         RenderUtil.drawLine2(this.getWidth() - 65, 10, this.getWidth() - 75, 10, 1.0F, n13);
         RenderUtil.drawLine2(this.getWidth() - 65, 19, this.getWidth() - 75, 19, 1.0F, n13);
         RenderUtil.drawLine2(this.getWidth() - 65, 10, this.getWidth() - 65, 19, 1.0F, n13);
         RenderUtil.drawLine2(this.getWidth() - 74, 10, this.getWidth() - 74, 19, 1.0F, n13);
         RenderUtil.drawLine2(this.getWidth() - 111, 15, this.getWidth() - 121, 15, 1.0F, n15);
         double d = 8.0;
         double d2 = 10.0;
         String title2 = this.title;
         this.titleFont.drawString(title2, d2, d, colorInt3);
         this.drawHeaderWidgets(n, n2);
         this.lastMouseX = n;
         this.lastMouseY = n2;
         GL11.glPopMatrix();
         GL11.glPopMatrix();
      }
   }

   public ClickGuiWindow(String str, int n, int n2, int n3, int n4) {
       super(ClientSettingsConfigFile.abstractFeature, str);
      this.lastMouseX = 0;
      this.lastMouseY = 0;
      this.dragStartMouseX = 0;
      this.dragStartMouseY = 0;
      this.dragStartWindowX = 0;
      this.dragStartWindowY = 0;
      this.x = new IntegerProperty(this, "X", 0);
      this.y = new IntegerProperty(this, "Y", 0);
      this.width = new IntegerProperty(this, "Width", 0);
      this.height = new IntegerProperty(this, "Height", 0);
      this.windowWidth = new IntegerProperty(this, "WindowWidth", 0);
      this.windowHeight = new IntegerProperty(this, "WindowHeight", 0);
      this.windowX = new IntegerProperty(this, "WindowX", 0);
      this.windowY = new IntegerProperty(this, "WindowY", 0);
      this.visible = new BooleanProperty(this, "Visible", false);
      this.fullScreen = new BooleanProperty(this, "FullScreen", false);
      this.mouseDragging = false;
      this.draggingTitleBar = false;
      this.resizing = false;
      this.closed = false;
      this.title = str;
      this.setWindowWidth(n3);
      this.setWindowHeight(n4);
      this.defaultWidth = n3;
      this.defaultHeight = n4;
      this.setWidth(this.getWindowWidth());
      this.setHeight(this.getWindowHeight());
      this.cornerRadius = 10;
      this.setWindowX((int)((float)n - (float)n3 / 2.0F));
      this.setWindowY((int)((float)n2 - (float)n4 / 2.0F));
      this.setX(this.getWindowX());
      this.setY(this.getWindowY());
      this.setFullScreen(false);
      this.titleFont = FontManager.esp32;
      this.openWindow();
   }

   public void setWidth(int n) {
      IntegerProperty width2 = this.width;
      Integer num = n;
      width2.setValue(num);
   }

   public int getY() {
      return this.getRawY() + this.getAnimationOffset();
   }

   public int getRawY() {
      return (Integer)this.y.getValue();
   }

   public void setWindowWidth(int n) {
      IntegerProperty windowWidth2 = this.windowWidth;
      Integer num = n;
      windowWidth2.setValue(num);
   }

   public int getWindowWidth() {
      return (Integer)this.windowWidth.getValue();
   }

   public int getHeight() {
      return (Integer)this.height.getValue();
   }

   public int getX() {
      return (Integer)this.x.getValue();
   }

   private void saveWindowedLayout() {
      if (!this.isFullScreen()) {
         this.setWindowWidth(this.getWidth());
         this.setWindowHeight(this.getHeight());
         this.setWindowX(this.getX());
         this.setWindowY(this.getRawY());
      }
   }

   public void closeWindow() {
      this.saveWindowedLayout();
      this.setVisible(false);
      this.layoutRestorePending = true;
      if (this.openProgress <= 0.0F) {
         this.restoreWindowLayout();
      }
   }

   public boolean isMouseOver(int n, int n2, int n3, int n4, int n5, int n6) {
      return n5 >= n && n6 >= n2 && n5 < n + n3 && n6 < n2 + n4 && this.isVisible();
   }

   private void renderBackgroundPass(int color, ClickGui clickGui, ShaderRenderPass pass, float alphaScale) {
      int passColor = pass == ShaderRenderPass.SHADOW ? clickGui.clickGui.resolveShadowColor(ColorUtil.resolvePassColor(pass, color)) : color;
      // The shadow shader derives its opacity from the mask alpha, so scaling the alpha of the
      // submitted mask makes the shadow fade along with the open/close animation.
      passColor = ColorUtil.scaleAlpha(passColor, alphaScale);
      RenderUtil.drawRoundedRect(0.0F, 0.0F, (float)this.getWidth(), (float)this.getHeight(), this.frameRadius(), (byte)1, passColor);
   }

   /**
    * Subclasses can paint their own controls into the title bar. The coordinates are window local
    * framebuffer pixels, the same space the separators and the title are drawn in.
    */
   protected void drawHeaderWidgets(int mouseX, int mouseY) {
   }

   /**
    * Returns true when a title bar point belongs to a window control. Dragging the window must not
    * start there, otherwise clicking a control would move the whole window.
    */
   protected boolean isHeaderWidget(int mouseX, int mouseY) {
      return false;
   }

   private void drawHeader(float radius, int color) {
      if (ClientManagers.moduleManager.clickGui.isClassicStyle()) {
         RenderUtil.drawTopRoundedRect(0.0F, 0.0F, (float)this.getWidth(), 30.0F, radius, (byte)1, color);
         return;
      }

      GL11.glEnable(GL11.GL_SCISSOR_TEST);
      RenderUtil.scissorRectScaled((float)this.getX(), (float)this.getY(), (float)(this.getX() + this.getWidth()), (float)(this.getY() + this.getHeight()), 1.0);
      RoundRectShader.getInstance().drawButtonSurface(0.0F, 0.0F, (float)this.getWidth(), 30.0F, radius, 0.0F, 1.0F, true, color, color);
      GL11.glDisable(GL11.GL_SCISSOR_TEST);
   }

   // Classic draws its outline from the subclasses, after their separators, as Augustus did.
   protected void drawClassicOutline() {
      ClickGui clickGui = ClientManagers.moduleManager.clickGui;
      if (!this.isFullScreen() && clickGui.outline.getValue() && clickGui.isClassicStyle()) {
         RenderUtil.drawRoundedRectOutline(0.0F, 0.0F, (float)this.getWidth(), (float)this.getHeight(), (float)this.cornerRadius, 1, 1, clickGui.outlineColor.getColorInt((byte)0));
      }
   }

   float frameRadius() {
      if (this.isFullScreen()) {
         return 0.0F;
      }

      if (ClientManagers.moduleManager.clickGui.isClassicStyle()) {
         return (float)this.cornerRadius;
      }

      // RoundFactor is in GUI pixels and the ClickGui draws in screen pixels; never rounder than the 30 px header.
      ClientSettings settings = ClientManagers.moduleManager.clientSettings;
      return settings.roundedButtons.getValue() ? Math.min((float)settings.roundFactor.getValue() * (float)new ScaledResolution(mc).getScaleFactor(), 15.0F) : 0.0F;
   }

   public void setWindowY(int n) {
      IntegerProperty windowY2 = this.windowY;
      Integer num = n;
      windowY2.setValue(num);
   }

   public void setWindowX(int n) {
      IntegerProperty windowX2 = this.windowX;
      Integer num = n;
      windowX2.setValue(num);
   }

   public void setWindowHeight(int n) {
      IntegerProperty windowHeight2 = this.windowHeight;
      Integer num = n;
      windowHeight2.setValue(num);
   }

   public int getWindowY() {
      return (Integer)this.windowY.getValue();
   }

   public void setVisible(boolean flag) {
      if (flag && this.layoutRestorePending) {
         if (this.openProgress > 0.0F) {
            this.layoutRestorePending = false;
         } else {
            this.restoreWindowLayout();
         }
      }

      BooleanProperty visible2 = this.visible;
      Boolean bool = flag;
      visible2.setValue(bool);
   }

   public void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
      ScaledResolution sr = new ScaledResolution(mc);
      this.dragStartMouseX = mouseX * sr.getScaleFactor();
      this.dragStartMouseY = mouseY * sr.getScaleFactor();
      int x2 = this.getX();
      int y2 = this.getY();
      int n = this.getWidth() - 138;
      int dragStartMouseY2 = this.dragStartMouseY;
      this.draggingTitleBar = this.isMouseOver(x2, y2, n, (byte)30, this.dragStartMouseX, dragStartMouseY2)
         && !this.isHeaderWidget(this.dragStartMouseX - this.getX(), this.dragStartMouseY - this.getY());
      x2 = this.getX() + this.getWidth() - 15;
      y2 = this.getY() + this.getHeight() - 15;
      int dragStartMouseY3 = this.dragStartMouseY;
      this.resizing = this.isMouseOver(x2, y2, (byte)15, (byte)15, this.dragStartMouseX, dragStartMouseY3);
      this.dragStartWindowX = this.getX();
      this.dragStartWindowY = this.getRawY();
      GL11.glPushMatrix();
      GL11.glScaled(1.0 / (double)sr.getScaleFactor(), 1.0 / (double)sr.getScaleFactor(), 1.0);
      mouseX *= sr.getScaleFactor();
      mouseY *= sr.getScaleFactor();
      GL11.glPushMatrix();
      mouseX -= this.getX();
      mouseY -= this.getY();
      GL11.glTranslatef((float)this.getX(), (float)this.getY(), 0.0F);
      int n7 = this.getWidth() - 46;
      if (this.isMouseOver(n7, (byte)0, (byte)46, (byte)30, mouseX, mouseY)) {
         RenderUtil.drawTopRightRoundedRect((float)(this.getWidth() - 46), 0.0F, (float)this.getWidth(), 30.0F, (float)this.cornerRadius, 1, new Color(232, 17, 35));
         this.closeWindow();
         this.closed = true;
         ClientSounds.playSound(ClientSounds.AUGUSTUS_TEXTURE);
      }

      n7 = this.getWidth() - 92;
      if (this.isMouseOver(n7, (byte)0, (byte)45, (byte)30, mouseX, mouseY)) {
         RenderUtil.drawRect6(this.getWidth() - 92, 0, this.getWidth() - 92 + 45, 30, 229, 229, 229);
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
         ClientSounds.playSound(ClientSounds.AUGUSTUS_TEXTURE);
      } else {
         n7 = this.getWidth() - 138;
         if (this.isMouseOver(n7, (byte)0, (byte)45, (byte)30, mouseX, mouseY)) {
            RenderUtil.drawRect6(this.getWidth() - 138, 0, this.getWidth() - 138 + 45, 30, 229, 229, 229);
            this.closeWindow();
            ClientSounds.playSound(ClientSounds.AUGUSTUS_TEXTURE);
         }
      }

      GL11.glPopMatrix();
      GL11.glPopMatrix();
   }

   public void handleKeyboardInput() throws IOException {
   }

   public void mouseClickMove(int mouseX, int mouseY, int clickedMouseButton, long timeSinceLastClick) {
      this.mouseDragging = true;
   }

   public void setFullScreen(boolean flag) {
      BooleanProperty fullScreen2 = this.fullScreen;
      Boolean bool = flag;
      fullScreen2.setValue(bool);
   }

   public int getWidth() {
      return (Integer)this.width.getValue();
   }

   public void resetWindow(String str) {
      this.setX((byte)0);
      this.setY((byte)0);
      this.setWidth((byte)0);
      this.setHeight((byte)0);
      this.mouseDragging = false;
      this.draggingTitleBar = false;
      this.resizing = false;
      this.setFullScreen(false);
      this.layoutRestorePending = false;
      this.setVisible(false);
      this.closed = false;
      this.title = str;
      float framebufferWidth = (float)mc.getFramebuffer().framebufferWidth;
      float framebufferHeight = (float)mc.getFramebuffer().framebufferHeight;
      int n = (int)(framebufferWidth / 2.0F);
      int n2 = (int)(framebufferHeight / 2.0F);
      this.setWindowWidth(this.defaultWidth);
      this.setWindowHeight(this.defaultHeight);
      this.setWidth(this.defaultWidth);
      this.setHeight(this.defaultHeight);
      this.cornerRadius = 10;
      this.setWindowX((int)((float)n - (float)this.getWidth() / 2.0F));
      this.setWindowY((int)((float)n2 - (float)this.getHeight() / 2.0F));
      this.setX(this.getWindowX());
      this.setY(this.getWindowY());
      this.setFullScreen(false);
      this.titleFont = FontManager.esp32;
      this.openWindow();
   }

   public void mouseReleased(int mouseX, int mouseY, int state) {
      boolean layoutChanged = this.draggingTitleBar && this.mouseDragging || this.resizing;
      this.mouseDragging = false;
      this.draggingTitleBar = false;
      if (this.resizing) {
         this.setWindowWidth(this.getWidth());
         this.setWindowHeight(this.getHeight());
      }

      this.resizing = false;
      if (layoutChanged) {
         saveLayout(false);
      }
   }

   public void openWindow() {
      this.setVisible(true);
   }

   public void toggleWindow(String str) {
      // Re-opening a window from the dock used to call resetWindow(), which moved it back to the
      // centre with the default size. Simply show it again at the layout it was closed with.
      this.closed = false;
      this.setVisible(!this.isVisible());
   }




}
