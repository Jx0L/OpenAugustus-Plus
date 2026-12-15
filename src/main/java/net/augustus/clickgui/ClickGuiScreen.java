package net.augustus.clickgui;

import net.augustus.ClientManagers;
import net.augustus.clickgui.components.TextFieldComponent;
import net.augustus.events.listeners.GuiScaleListener;
import net.augustus.events.listeners.RenderGuiBackgroundListener;
import net.augustus.modules.render.ClickGui;
import net.augustus.render.RenderUtil;
import net.augustus.render.WindowFadeRenderer;
import net.augustus.settings.BlurShadowSettings;
import net.augustus.ui.UiIconResources;
import net.augustus.ui.config.ConfigSystemPanel;
import net.augustus.ui.irc.IrcChatPanel;
import net.augustus.utils.audio.ClientSounds;
import net.augustus.utils.render.BlurShadowManager;
import net.augustus.utils.render.ColorUtil;
import net.augustus.utils.render.GlStateSaver;
import net.augustus.utils.render.ShaderRenderPass;
import net.augustus.utils.shader.RoundRectShader;
import java.awt.Color;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

public class ClickGuiScreen extends GuiScreen {
   private static final int DOCK_SLOT_WIDTH = 44;
   private static final int DOCK_HEIGHT = 37;
   private static final int DOCK_PADDING = 6;
   private static final int DOCK_ICON_SIZE = 36;
   private int centerX;
   private final GlStateSaver glStateSaver2;
   private final MainClickGuiWindow mainWindow;
   private int centerY;
   private int framebufferHeight;
   private ClickGuiWindow activeWindow;
   private int framebufferWidth;
   public static boolean configEditable = true;
   private final ConfigSystemPanel configPanel;
   private final IrcChatPanel ircPanel;
   public static boolean protectedConfigCreator = false;
   private final ClickGuiWindow[] dockWindows;
   private final String[] dockTitles;
   private final ResourceLocation[] dockIcons;
   private final List<ClickGuiWindow> windowOrder;
   private boolean closingScreen;
   private float screenProgress;
   private long lastScreenAnimationTime = System.currentTimeMillis();

   private boolean isMouseOver(int n, int n2, int n3, int n4, int n5, int n6) {
      return n5 >= n && n6 >= n2 && n5 < n + n3 && n6 < n2 + n4;
   }

   private boolean isOverWindow(ClickGuiWindow window, int mouseX, int mouseY) {
      return window.isVisible() && this.isMouseOver(window.getX(), window.getY(), window.getWidth(), window.getHeight(), mouseX, mouseY);
   }

   private boolean isOverOpenWindow(int mouseX, int mouseY) {
      for (ClickGuiWindow window : this.dockWindows) {
         if (this.isOverWindow(window, mouseX, mouseY)) {
            return true;
         }
      }

      return false;
   }

   private ClickGuiWindow getTopWindowAt(int mouseX, int mouseY) {
      for (int i = this.windowOrder.size() - 1; i >= 0; i--) {
         ClickGuiWindow window = this.windowOrder.get(i);
         if (this.isOverWindow(window, mouseX, mouseY)) {
            return window;
         }
      }

      return null;
   }

   private void setActiveWindow(ClickGuiWindow window) {
      this.activeWindow = window;
      if (window != null) {
         this.windowOrder.remove(window);
         this.windowOrder.add(window);
      }
   }

   private boolean isAnyVisibleWindowFullScreen() {
      for (ClickGuiWindow window : this.dockWindows) {
         if (window.isFullScreen() && window.isVisible()) {
            return true;
         }
      }

      return false;
   }

   private int getDockContentWidth() {
      return DOCK_SLOT_WIDTH * this.dockWindows.length;
   }

   private int getDockLeft() {
      return this.centerX - this.getDockContentWidth() / 2 - DOCK_PADDING;
   }

   private int getDockRight() {
      return this.centerX + this.getDockContentWidth() / 2 + DOCK_PADDING;
   }

   private int getSlotLeft(int index) {
      return index == 0 ? this.getDockLeft() : this.centerX - this.getDockContentWidth() / 2 + index * DOCK_SLOT_WIDTH;
   }

   private int getSlotRight(int index) {
      return index == this.dockWindows.length - 1 ? this.getDockRight() : this.centerX - this.getDockContentWidth() / 2 + (index + 1) * DOCK_SLOT_WIDTH;
   }

   private int getDockButtonAt(int mouseX, int mouseY) {
      for (int i = 0; i < this.dockWindows.length; i++) {
         int left = this.getSlotLeft(i);
         if (this.isMouseOver(left, 0, this.getSlotRight(i) - left, DOCK_HEIGHT + DOCK_PADDING, mouseX, mouseY)) {
            return i;
         }
      }

      return -1;
   }

   @Override
   public void handleKeyboardInput() throws IOException {
      this.mainWindow.handleKeyboardInput();
      this.configPanel.handleKeyboardInput();
      this.ircPanel.handleKeyboardInput();
      super.handleKeyboardInput();
   }

   @Override
   public void keyTyped(char typedChar, int keyCode) throws IOException {
      if (this.closingScreen) {
         if (keyCode == 1) {
            this.finishClose();
         }

         return;
      }

      if (this.ircPanel.isInputFocused()) {
         this.ircPanel.keyTyped(typedChar, keyCode);
         return;
      }

      if (this.mainWindow.isSearchFocused()) {
         // The search field owns the keyboard while it is focused, so typing never closes the GUI
         // or leaks into the setting fields. Escape clears the query first, then leaves the field.
         this.mainWindow.searchKeyTyped(typedChar, keyCode);
         return;
      }

      if ((!this.mainWindow.selectedModule.isBindingKey() || keyCode != 1) && (keyCode != 28 && keyCode != 156 && keyCode != 1 || !this.mainWindow.getSettingsPanel().isAnySettingFocused())) {
         if (keyCode == 1 && ClientManagers.moduleManager.clickGui.animation.getValue()) {
            this.closingScreen = true;
         } else {
            super.keyTyped(typedChar, keyCode);
         }
      }

      this.mainWindow.keyTyped(typedChar, keyCode);
      this.configPanel.keyTyped(typedChar, keyCode);
   }

   public ConfigSystemPanel getConfigPanel() {
      return this.configPanel;
   }

   public MainClickGuiWindow getMainWindow() {
      return this.mainWindow;
   }

   public IrcChatPanel getIrcPanel() {
      return this.ircPanel;
   }

   @Override
   public void initGui() {
      super.initGui();
      this.allowUserInput = true;
      // Only pull windows back that actually ended up outside the reachable area. Resetting every
      // window (and closing the Configs/IRC panels) as soon as one coordinate was negative threw
      // away the layout the user arranged every time the GUI was re-opened.
      int framebufferWidth = Math.max(1, this.mc.getFramebuffer().framebufferWidth);
      int framebufferHeight = Math.max(1, this.mc.getFramebuffer().framebufferHeight);
      for (ClickGuiWindow window : this.dockWindows) {
         window.clampToScreen(framebufferWidth, framebufferHeight);
      }

      for (ClickGuiWindow window : this.dockWindows) {
         window.restartOpenAnimation();
      }

      this.closingScreen = false;
      this.screenProgress = 0.0F;
      this.lastScreenAnimationTime = System.currentTimeMillis();
      this.activeWindow = null;
      GuiScreen.NO_TOGGLE_SCREENS.add(Minecraft.getMinecraft().currentScreen);
   }

   @Override
   public void drawScreen(int mouseX, int mouseY, float partialTicks) {
      this.updateScreenAnimation();
      if (this.closingScreen && this.screenProgress <= 0.0F) {
         this.finishClose();
         return;
      }

      this.glStateSaver2.setAlpha(false);
      TextFieldComponent.anyFieldFocused = false;
      BlurShadowManager.disableGuiLayer();
      ScaledResolution sr = new ScaledResolution(this.mc);
      boolean anyVisible = false;
      for (ClickGuiWindow window : this.dockWindows) {
         window.updateOpenAnimation(this.closingScreen);
         anyVisible |= window.isRendered();
      }

      if (anyVisible) {
         RenderGuiBackgroundListener.onRenderGuiBackground2(this);
      }

      int n = mouseX;
      int n2 = mouseY;
      int scaledMouseX = mouseX * sr.getScaleFactor();
      int scaledMouseY = mouseY * sr.getScaleFactor();
      this.framebufferWidth = this.mc.getFramebuffer().framebufferWidth;
      this.framebufferHeight = this.mc.getFramebuffer().framebufferHeight;
      this.centerX = (int)((float)this.framebufferWidth / 2.0F);
      this.centerY = (int)((float)this.framebufferHeight / 2.0F);
      if (!this.isAnyVisibleWindowFullScreen()) {
         float dockAlpha = ClientManagers.moduleManager.clickGui.animationFade.getValue() ? ClickGuiWindow.easeFade(this.screenProgress, !this.closingScreen) : 1.0F;
         WindowFadeRenderer.render(
            dockAlpha,
            this.getDockLeft(),
            0,
            this.getDockRight() - this.getDockLeft(),
            DOCK_HEIGHT + DOCK_PADDING + 2,
            () -> this.drawDock(sr, scaledMouseX, scaledMouseY)
         );
      }

      if (this.activeWindow != null && this.activeWindow.isFullScreen() && this.activeWindow.isVisible()) {
         this.drawAnimatedWindow(this.activeWindow, n, n2, partialTicks);
      } else {
         for (ClickGuiWindow window : new ArrayList<>(this.windowOrder)) {
            this.drawAnimatedWindow(window, n, n2, partialTicks);
         }
      }

      BlurShadowManager.enableGuiLayer();
      this.glStateSaver2.restoreAlpha();
      super.drawScreen(n, n2, partialTicks);
   }

   private void drawDock(ScaledResolution sr, int mouseX, int mouseY) {
      GlStateManager.pushMatrix();
      GlStateManager.scale(1.0 / (double)sr.getScaleFactor(), 1.0 / (double)sr.getScaleFactor(), 1.0);
      int hovered = this.closingScreen || this.isOverOpenWindow(mouseX, mouseY) ? -1 : this.getDockButtonAt(mouseX, mouseY);
      if (ClientManagers.moduleManager.clickGui.isClassicStyle()) {
         this.drawClassicDock(DOCK_PADDING, hovered);
      } else {
         this.drawModernDock(hovered);
      }

      for (int i = 0; i < this.dockWindows.length; i++) {
         int iconX = (this.getSlotLeft(i) + this.getSlotRight(i) - DOCK_ICON_SIZE) / 2;
         UiIconResources.drawIcon(this.dockIcons[i], iconX, (DOCK_HEIGHT + DOCK_PADDING - DOCK_ICON_SIZE) / 2, DOCK_ICON_SIZE, DOCK_ICON_SIZE, 1.0);
      }

      GlStateManager.popMatrix();
   }

   private void updateScreenAnimation() {
      long now = System.currentTimeMillis();
      float elapsed = (float)Math.min(50L, now - this.lastScreenAnimationTime);
      this.lastScreenAnimationTime = now;
      ClickGui clickGui = ClientManagers.moduleManager.clickGui;
      if (!clickGui.animation.getValue()) {
         this.screenProgress = this.closingScreen ? 0.0F : 1.0F;
      } else if (this.closingScreen) {
         this.screenProgress = Math.max(0.0F, this.screenProgress - elapsed / (float)Math.max(1.0, clickGui.animationCloseDuration.getValue()));
      } else {
         this.screenProgress = Math.min(1.0F, this.screenProgress + elapsed / (float)Math.max(1.0, clickGui.animationOpenDuration.getValue()));
      }
   }

   private void finishClose() {
      this.closingScreen = false;
      this.mc.displayGuiScreen(this.parentScreen);
      if (this.mc.currentScreen == null) {
         this.mc.setIngameFocus();
      }
   }

   private void drawAnimatedWindow(ClickGuiWindow window, int mouseX, int mouseY, float partialTicks) {
      if (!window.isRendered() || !window.isAnimating()) {
         window.drawWindow(mouseX, mouseY, partialTicks);
         return;
      }

      WindowFadeRenderer.render(
         window.getFadeAlpha(), window.getX(), window.getY(), window.getWidth(), window.getHeight(), () -> window.drawWindow(mouseX, mouseY, partialTicks)
      );
   }

   @Override
   public void mouseClickMove(int mouseX, int mouseY, int clickedMouseButton, long timeSinceLastClick) {
      this.mainWindow.mouseClickMove(mouseX, mouseY, clickedMouseButton, timeSinceLastClick);
      this.configPanel.mouseClickMove(mouseX, mouseY, clickedMouseButton, timeSinceLastClick);
      this.ircPanel.mouseClickMove(mouseX, mouseY, clickedMouseButton, timeSinceLastClick);
      super.mouseClickMove(mouseX, mouseY, clickedMouseButton, timeSinceLastClick);
   }

   private void drawModernDock(int hovered) {
      int face = 0xFF000000 | ClientManagers.moduleManager.clickGui.headerColor.getColorInt((byte)0);
      int hover = new Color(237, 66, 69).getRGB();
      float left = (float)this.getDockLeft();
      float width = (float)(this.getDockRight() - this.getDockLeft());
      float height = (float)(DOCK_HEIGHT + DOCK_PADDING * 2);
      float radius = this.mainWindow.frameRadius();
      RoundRectShader.getInstance().drawButtonSurface(left, (float)(-DOCK_PADDING), width, height, 0.0F, radius, 1.0F, true, face, face);
      if (hovered >= 0) {
         GL11.glEnable(GL11.GL_SCISSOR_TEST);
         RenderUtil.scissorRectScaled((float)this.getSlotLeft(hovered), 0.0F, (float)this.getSlotRight(hovered), height, 1.0);
         RoundRectShader.getInstance().drawButtonSurface(left, (float)(-DOCK_PADDING), width, height, 0.0F, radius, 1.0F, false, hover, hover);
         GL11.glDisable(GL11.GL_SCISSOR_TEST);
      }
   }

   private void drawClassicDock(int n, int hovered) {
      ClickGui clickGui = ClientManagers.moduleManager.clickGui;
      int alpha = MathHelper.clamp_int((int)clickGui.alpha.getValue(), 0, 255);
      // Keep the dock's blur/shadow alive while the open/close animation is running instead of
      // only showing it once the screen has fully settled. Skip the first frame where the dock
      // itself is still fully transparent so no floating shadow appears. The shadow mask alpha
      // follows the dock fade so the shadow disappears together with the closing animation.
      float fadeAlpha = !clickGui.animationFade.getValue() || this.screenProgress >= 1.0F ? 1.0F : ClickGuiWindow.easeFade(this.screenProgress, !this.closingScreen);
      boolean fadeVisible = fadeAlpha > 0.0F;
      BlurShadowManager.enableOneShotPass(fadeVisible && clickGui.clickGui.isBlurActive(), fadeVisible && clickGui.clickGui.isShadowActive());
      BlurShadowManager.submitRenderTask(false, shaderRenderPass -> this.renderDockBackgroundPass(n, shaderRenderPass, fadeAlpha));
      if (hovered >= 0) {
         boolean first = hovered == 0;
         boolean last = hovered == this.dockWindows.length - 1;
         RenderUtil.drawRoundedRect2(
            (float)this.getSlotLeft(hovered), 0.0F, (float)this.getSlotRight(hovered), (float)(DOCK_HEIGHT + n), (float)n, 1, false, false, first, last, new Color(237, 66, 69, alpha)
         );
      }

      if (clickGui.outline.getValue()) {
         RenderUtil.drawRoundedRectOutline2(
            (float)this.getDockLeft(), (float)(-n), (float)this.getDockRight(), (float)(DOCK_HEIGHT + n), (float)n, 1, 1, new Color(40, 39, 39, alpha)
         );
      }
   }

   private void renderDockBackgroundPass(int n, ShaderRenderPass shaderRenderPass, float alphaScale) {
      if (shaderRenderPass == ShaderRenderPass.SHADOW) {
         int shadowColor = ColorUtil.scaleAlpha(ClientManagers.moduleManager.clickGui.clickGui.resolveShadowColor(Color.black.getRGB()), alphaScale);
         RenderUtil.drawRoundedRect((float)this.getDockLeft(), (float)(-n), (float)this.getDockRight(), (float)(DOCK_HEIGHT + n), (float)n, 1, shadowColor);
      } else {
         RenderUtil.drawRoundedRect2(
            (float)this.getDockLeft(), (float)(-n), (float)this.getDockRight(), (float)(DOCK_HEIGHT + n), (float)n, 1, new Color(40, 39, 39)
         );
      }
   }

   @Override
   public void actionPerformed(GuiButton button) throws IOException {
      super.actionPerformed(button);
      if (button.id == 1) {
         GuiScaleListener.onGuiScale2();
      }
   }

   @Override
   public void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
      if (this.closingScreen) {
         return;
      }

      super.mouseClicked(mouseX, mouseY, mouseButton);
      int n = mouseX;
      int n2 = mouseY;
      ScaledResolution sr = new ScaledResolution(this.mc);
      mouseX *= sr.getScaleFactor();
      mouseY *= sr.getScaleFactor();
      ClickGuiWindow hoveredWindow = this.getTopWindowAt(mouseX, mouseY);
      if (hoveredWindow != null && hoveredWindow != this.mainWindow) {
         this.mainWindow.unfocusSearch();
      }

      if (hoveredWindow != null) {
         this.setActiveWindow(hoveredWindow);
      }

      if (this.activeWindow == null || !this.activeWindow.isVisible()) {
         List<ClickGuiWindow> visible = new ArrayList<>();
         for (ClickGuiWindow window : this.windowOrder) {
            if (window.isVisible()) {
               visible.add(window);
            }
         }

         if (visible.size() == 1 || this.activeWindow != null && !visible.isEmpty()) {
            this.setActiveWindow(visible.get(visible.size() - 1));
         }
      }

      if (this.activeWindow != this.ircPanel) {
         this.ircPanel.unfocusInput();
      }

      if (this.activeWindow != null) {
         this.activeWindow.mouseClicked(n, n2, mouseButton);
      }

      if (mouseButton == 0 && !this.isAnyVisibleWindowFullScreen()) {
         int index = this.getDockButtonAt(mouseX, mouseY);
         if (index >= 0 && !this.isOverOpenWindow(mouseX, mouseY)) {
            ClickGuiWindow window = this.dockWindows[index];
            window.toggleWindow(this.dockTitles[index]);
            this.setActiveWindow(window);
            ClientSounds.playSound(ClientSounds.AUGUSTUS_TEXTURE);
         }
      }
   }

   @Override
   public void updateScreen() {
      super.updateScreen();
      this.mainWindow.updatePanel();
   }

   public ClickGuiScreen() {
       super();
      this.mainWindow = new MainClickGuiWindow("ClickGui", -1, -1, 1154, 680);
      this.configPanel = (new ConfigSystemPanel("Configs", -1, -1, 872, 380)).initPanel();
      this.ircPanel = new IrcChatPanel("IRC Chat", -1, -1, 760, 460);
      this.dockWindows = new ClickGuiWindow[]{this.mainWindow, this.configPanel, this.ircPanel};
      this.dockTitles = new String[]{"ClickGui", "Configs", "IRC Chat"};
      this.dockIcons = new ResourceLocation[]{UiIconResources.AUGUSTUS_TEXTURE3, UiIconResources.AUGUSTUS_TEXTURE4, UiIconResources.IRC_CHAT_TEXTURE};
      this.windowOrder = new ArrayList<>();
      this.windowOrder.add(this.ircPanel);
      this.windowOrder.add(this.configPanel);
      this.windowOrder.add(this.mainWindow);
      this.glStateSaver2 = GlStateSaver.create();
      this.activeWindow = null;
      this.framebufferWidth = 0;
      this.framebufferHeight = 0;
      this.centerX = 0;
      this.centerY = 0;
   }

   public void setMc(Minecraft mc2) {
      this.mc = mc2;
   }

   @Override
   public void mouseReleased(int mouseX, int mouseY, int state) {
      this.mainWindow.mouseReleased(mouseX, mouseY, state);
      this.configPanel.mouseReleased(mouseX, mouseY, state);
      this.ircPanel.mouseReleased(mouseX, mouseY, state);
      super.mouseReleased(mouseX, mouseY, state);
   }

   @Override
   public void onGuiClosed() {
      this.mainWindow.onClose();
      this.ircPanel.unfocusInput();
      // The window layout used to be written only on a clean client shutdown, so a crash or a
      // force close made the windows come back at the last saved (sometimes default) position.
      ClickGuiWindow.saveLayout(true);
      super.onGuiClosed();
   }

}
