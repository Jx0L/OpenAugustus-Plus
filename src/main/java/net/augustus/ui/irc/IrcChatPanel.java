package net.augustus.ui.irc;

import net.augustus.ClientManagers;
import net.augustus.clickgui.ClickGuiWindow;
import net.augustus.clickgui.components.TextFieldComponent;
import net.augustus.discord.Discord;
import net.augustus.font.CustomFontUtil;
import net.augustus.font.FontManager;
import net.augustus.modules.render.ClickGui;
import net.augustus.render.RenderUtil;
import net.augustus.settings.StringInputMode;
import net.augustus.ui.widgets.SmoothScrollBar;
import net.augustus.utils.audio.ClientSounds;
import net.augustus.utils.render.ColorUtil;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.util.EnumChatFormatting;
import org.lwjgl.opengl.GL11;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class IrcChatPanel extends ClickGuiWindow {
   private static final int PADDING = 15;
   private static final int MESSAGES_TOP = 40;
   private static final int INPUT_AREA_HEIGHT = 56;
   private static final int LINE_SPACING = 4;
   private static final int SCROLL_BAR_WIDTH = 10;
   private static final int MAX_MESSAGE_LENGTH = 256;
   private static final long STATUS_DURATION_MS = 3000L;
   private static final int MAX_MESSAGES = 100;
   private static final String COLOR_CODE_CHARS = "0123456789abcdef";
   private static final int[] COLOR_CODES = {
      0x000000, 0x0000AA, 0x00AA00, 0x00AAAA, 0xAA0000, 0xAA00AA, 0xFFAA00, 0xAAAAAA,
      0x555555, 0x5555FF, 0x55FF55, 0x55FFFF, 0xFF5555, 0xFF55FF, 0xFFFF55, 0xFFFFFF
   };

   private final CustomFontUtil messageFont;
   private final CustomFontUtil inputFont;
   private final TextFieldComponent inputField;
   private final SmoothScrollBar scrollBar;
   private final List<String> messages = new CopyOnWriteArrayList<>();
   private volatile int messagesVersion = 0;
   private int scrollOffset;
   private boolean stickToBottom;
   private List<String> wrappedLines;
   private int wrappedVersion;
   private float wrappedWidth;
   private String statusMessage;
   private long statusTime;
   private int boxLeft;
   private int boxTop;
   private int boxRight;
   private int boxBottom;
   private int sendLeft;
   private int sendRight;

   public IrcChatPanel(String title, int x, int y, int width, int height) {
      super(title, x, y, width, height);
      this.messageFont = FontManager.consolas30;
      this.inputFont = FontManager.consolas30TextField;
      this.inputField = new TextFieldComponent("", StringInputMode.DEFAULT);
      this.scrollBar = new SmoothScrollBar();
      this.scrollOffset = 0;
      this.stickToBottom = true;
      this.wrappedLines = new ArrayList<>();
      this.wrappedVersion = -1;
      this.wrappedWidth = -1.0F;
      this.closeWindow();
      Discord.getInstance().setChatListener(this::addMessage);
   }

   public void addMessage(String line) {
      this.messages.add(line);
      while (this.messages.size() > MAX_MESSAGES) {
         this.messages.remove(0);
      }

      this.messagesVersion++;
   }

   public boolean isInputFocused() {
      return this.isVisible() && this.inputField.isFocused();
   }

   public void unfocusInput() {
      this.inputField.setFocused(false);
   }

   @Override
   public void closeWindow() {
      super.closeWindow();
      if (this.inputField != null) {
         this.inputField.setFocused(false);
      }
   }

   @Override
   public void drawWindow(int mouseX, int mouseY, float partialTicks) {
      super.drawWindow(mouseX, mouseY, partialTicks);
      if (!this.isVisible()) {
         this.inputField.setFocused(false);
      }

      if (!this.isRendered()) {
         return;
      }

      ScaledResolution sr = new ScaledResolution(mc);
      GL11.glPushMatrix();
      GL11.glScaled(1.0 / (double)sr.getScaleFactor(), 1.0 / (double)sr.getScaleFactor(), 1.0);
      mouseX *= sr.getScaleFactor();
      mouseY *= sr.getScaleFactor();
      GL11.glPushMatrix();
      mouseX -= this.getX();
      mouseY -= this.getY();
      GL11.glTranslatef((float)this.getX(), (float)this.getY(), 0.0F);
      ClickGui clickGui = ClientManagers.moduleManager.clickGui;
      int headerColor = clickGui.headerColor.getColorInt((byte)0);
      int textColor = clickGui.textColor.getColorInt((byte)0);
      int inputTop = this.getHeight() - INPUT_AREA_HEIGHT;
      RenderUtil.drawRect3(0, inputTop - 1, this.getWidth(), inputTop + 1, headerColor);
      this.drawClassicOutline();
      this.drawStatus(textColor);
      GL11.glEnable(GL11.GL_SCISSOR_TEST);
      this.drawMessages(mouseX, mouseY, textColor, headerColor, inputTop);
      this.drawInput(mouseX, mouseY, textColor, headerColor, inputTop);
      GL11.glDisable(GL11.GL_SCISSOR_TEST);
      GL11.glPopMatrix();
      GL11.glPopMatrix();
   }

   private void drawStatus(int textColor) {
      String text;
      int color;
      if (this.statusMessage != null && System.currentTimeMillis() - this.statusTime < STATUS_DURATION_MS) {
         text = this.statusMessage;
         color = 0xFFED4245;
      } else {
         boolean online = Discord.getInstance().isConnectedIRCChat();
         text = online ? "Online" : "Offline";
         color = online ? 0xFF55FF55 : ColorUtil.applyAlphaMask(textColor, 140);
      }

      float x = Math.max(this.getWidth() / 2.0F - this.messageFont.getStringWidth(text) / 2.0F, 150.0F);
      if (x + this.messageFont.getStringWidth(text) < this.getWidth() - 145) {
         this.messageFont.drawString(text, (double)x, 8.0, color);
      }
   }

   private void drawMessages(int mouseX, int mouseY, int textColor, int headerColor, int inputTop) {
      int left = PADDING;
      int right = this.getWidth() - PADDING - SCROLL_BAR_WIDTH - 8;
      int top = MESSAGES_TOP;
      int bottom = inputTop - 8;
      int viewHeight = bottom - top;
      if (viewHeight <= 0) {
         return;
      }

      this.updateWrappedLines((float)(right - left));
      List<String> lines = this.wrappedLines;
      int lineHeight = (int)this.messageFont.getFontHeight() + LINE_SPACING;
      int contentHeight = lines.size() * lineHeight;
      int maxScroll = Math.max(0, contentHeight - viewHeight);
      if (this.stickToBottom) {
         this.scrollOffset = -maxScroll;
      }

      this.scrollOffset = this.scrollBar.updateScrollOffset(contentHeight, top, bottom, this.scrollOffset, 0, top, this.getWidth(), viewHeight, mouseX, mouseY);
      this.stickToBottom = this.scrollOffset <= -maxScroll;
      RenderUtil.scissorRectScaled((float)this.getX(), (float)(this.getY() + top), (float)(this.getX() + this.getWidth()), (float)(this.getY() + bottom), 1.0);
      if (lines.isEmpty()) {
         String text = Discord.getInstance().isConnectedIRCChat() ? "No messages yet" : "IRC chat is offline (enable IRC and IRC-Chat)";
         float x = this.getWidth() / 2.0F - this.messageFont.getStringWidth(text) / 2.0F;
         float y = top + viewHeight / 2.0F - this.messageFont.getFontHeight() / 2.0F;
         this.messageFont.drawString(text, (double)x, (double)y, ColorUtil.applyAlphaMask(textColor, 140));
         return;
      }

      float y = (float)(top + this.scrollOffset + Math.max(0, viewHeight - contentHeight));
      for (String line : lines) {
         if (y + (float)lineHeight >= (float)top && y <= (float)bottom) {
            this.drawColoredString(line, (float)left, y, textColor);
         }

         y += (float)lineHeight;
      }

      int barRight = this.getWidth() - PADDING;
      this.scrollBar.drawVerticalBar(barRight - SCROLL_BAR_WIDTH, top, barRight, bottom, top - this.scrollOffset, contentHeight, headerColor);
   }

   private void drawInput(int mouseX, int mouseY, int textColor, int headerColor, int inputTop) {
      if (this.inputField.getText().length() > MAX_MESSAGE_LENGTH) {
         this.inputField.setText(this.inputField.getText().substring(0, MAX_MESSAGE_LENGTH));
      }

      int fontHeight = (int)this.inputFont.getFontHeight();
      int boxHeight = fontHeight + 14;
      this.boxLeft = PADDING;
      this.boxRight = this.getWidth() - PADDING;
      this.boxTop = inputTop + (INPUT_AREA_HEIGHT - boxHeight) / 2;
      this.boxBottom = this.boxTop + boxHeight;
      boolean focused = this.inputField.isFocused();
      RenderUtil.drawRoundedRect(
         (float)this.boxLeft, (float)this.boxTop, (float)this.boxRight, (float)this.boxBottom, 6.0F, 1, ColorUtil.applyAlphaMask(headerColor, focused ? 200 : 120)
      );
      String sendText = "Send";
      int sendWidth = (int)this.inputFont.getStringWidth(sendText);
      this.sendRight = this.boxRight - 4;
      this.sendLeft = this.sendRight - sendWidth - 16;
      int textY = this.boxTop + (boxHeight - fontHeight) / 2;
      int sendColor = RenderUtil.getHoveredColor(textColor, 0.2, mouseX, mouseY, this.sendLeft, this.boxTop, this.sendRight - this.sendLeft, boxHeight);
      RenderUtil.scissorRectScaled((float)this.getX(), (float)(this.getY() + this.boxTop), (float)(this.getX() + this.getWidth()), (float)(this.getY() + this.boxBottom), 1.0);
      this.inputFont.drawString(sendText, (double)(this.sendLeft + 8), (double)textY, sendColor);
      int textLeft = this.boxLeft + 10;
      int textRight = this.sendLeft - 6;
      int innerWidth = textRight - textLeft;
      RenderUtil.scissorRectScaled((float)(this.getX() + textLeft - 2), (float)(this.getY() + this.boxTop), (float)(this.getX() + textRight), (float)(this.getY() + this.boxBottom), 1.0);
      if (this.inputField.getText().isEmpty() && !focused) {
         this.inputFont.drawString("Type a message...", (double)textLeft, (double)textY, ColorUtil.applyAlphaMask(textColor, 120));
      }

      int overflow = Math.max(0, this.inputField.getTextWidth() + 4 - innerWidth);
      this.inputField.drawTextField(textLeft - overflow, textY, innerWidth, fontHeight, this.inputFont, textColor);
   }

   private void updateWrappedLines(float maxWidth) {
      int version = this.messagesVersion;
      if (version == this.wrappedVersion && maxWidth == this.wrappedWidth) {
         return;
      }

      List<String> lines = new ArrayList<>();
      for (String message : this.messages) {
         lines.addAll(this.wrapLine(message, maxWidth));
      }

      this.wrappedLines = lines;
      this.wrappedVersion = version;
      this.wrappedWidth = maxWidth;
   }

   private List<String> wrapLine(String text, float maxWidth) {
      List<String> lines = new ArrayList<>();
      String activeColor = "";
      StringBuilder line = new StringBuilder();
      boolean lineEmpty = true;
      float lineWidth = 0.0F;

      for (String word : text.split(" ", -1)) {
         String token = lineEmpty ? word : " " + word;
         float tokenWidth = this.visibleWidth(token);
         if (!lineEmpty && lineWidth + tokenWidth > maxWidth) {
            lines.add(line.toString());
            line = new StringBuilder(activeColor);
            lineEmpty = true;
            lineWidth = 0.0F;
            token = word;
            tokenWidth = this.visibleWidth(word);
         }

         if (lineWidth + tokenWidth <= maxWidth) {
            line.append(token);
            lineEmpty = lineEmpty && this.visibleWidth(token) == 0.0F;
            lineWidth += tokenWidth;
            activeColor = updateColor(activeColor, token);
            continue;
         }

         for (int i = 0; i < token.length(); i++) {
            char ch = token.charAt(i);
            if (ch == '\u00a7' && i + 1 < token.length()) {
               String code = token.substring(i, i + 2);
               line.append(code);
               activeColor = updateColor(activeColor, code);
               i++;
               continue;
            }

            float charWidth = this.messageFont.getStringWidth(String.valueOf(ch));
            if (!lineEmpty && lineWidth + charWidth > maxWidth) {
               lines.add(line.toString());
               line = new StringBuilder(activeColor);
               lineWidth = 0.0F;
            }

            line.append(ch);
            lineEmpty = false;
            lineWidth += charWidth;
         }
      }

      lines.add(line.toString());
      return lines;
   }

   private float visibleWidth(String text) {
      String plain = EnumChatFormatting.getTextWithoutFormattingCodes(text);
      return plain.isEmpty() ? 0.0F : this.messageFont.getStringWidth(plain);
   }

   private static String updateColor(String activeColor, String text) {
      for (int i = 0; i < text.length() - 1; i++) {
         if (text.charAt(i) == '\u00a7') {
            char code = Character.toLowerCase(text.charAt(i + 1));
            if (COLOR_CODE_CHARS.indexOf(code) >= 0) {
               activeColor = "\u00a7" + code;
            } else if (code == 'r') {
               activeColor = "";
            }

            i++;
         }
      }

      return activeColor;
   }

   private void drawColoredString(String text, float x, float y, int defaultColor) {
      int color = defaultColor;
      StringBuilder segment = new StringBuilder();
      for (int i = 0; i < text.length(); i++) {
         char ch = text.charAt(i);
         if (ch == '\u00a7' && i + 1 < text.length()) {
            x = this.drawSegment(segment, x, y, color);
            char code = Character.toLowerCase(text.charAt(++i));
            int index = COLOR_CODE_CHARS.indexOf(code);
            if (index >= 0) {
               color = 0xFF000000 | COLOR_CODES[index];
            } else if (code == 'r') {
               color = defaultColor;
            }

            continue;
         }

         segment.append(ch);
      }

      this.drawSegment(segment, x, y, color);
   }

   private float drawSegment(StringBuilder segment, float x, float y, int color) {
      if (segment.length() == 0) {
         return x;
      }

      String text = segment.toString();
      segment.setLength(0);
      this.messageFont.drawString(text, (double)x, (double)y, color);
      return x + this.messageFont.getStringWidth(text);
   }

   private void sendMessage() {
      String text = this.inputField.getText().trim();
      if (text.isEmpty()) {
         return;
      }

      String error = Discord.getInstance().trySendIrcMessage(text);
      if (error != null) {
         this.statusMessage = error;
         this.statusTime = System.currentTimeMillis();
         return;
      }

      this.inputField.setText("");
      this.statusMessage = null;
      this.stickToBottom = true;
      ClientSounds.playSound(ClientSounds.AUGUSTUS_TEXTURE);
   }

   @Override
   public void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
      if (!this.isVisible()) {
         return;
      }

      super.mouseClicked(mouseX, mouseY, mouseButton);
      if (!this.isVisible()) {
         this.inputField.setFocused(false);
         return;
      }

      ScaledResolution sr = new ScaledResolution(mc);
      int x = mouseX * sr.getScaleFactor() - this.getX();
      int y = mouseY * sr.getScaleFactor() - this.getY();
      this.scrollBar.mouseClicked(x, y, mouseButton);
      boolean overBox = x >= this.boxLeft && x < this.boxRight && y >= this.boxTop && y < this.boxBottom;
      if (!overBox) {
         this.inputField.setFocused(false);
         return;
      }

      if (mouseButton == 0 && x >= this.sendLeft && x < this.sendRight) {
         this.sendMessage();
         this.inputField.setFocused(true);
         return;
      }

      if (this.inputField.isFocused()) {
         this.inputField.mouseClicked(x, y, mouseButton);
      }

      this.inputField.setFocused(true);
   }

   @Override
   public void mouseReleased(int mouseX, int mouseY, int state) {
      if (this.isVisible()) {
         super.mouseReleased(mouseX, mouseY, state);
      }

      this.scrollBar.mouseReleased(mouseX, mouseY, state);
   }

   @Override
   public void mouseClickMove(int mouseX, int mouseY, int clickedMouseButton, long timeSinceLastClick) {
      if (this.isVisible()) {
         super.mouseClickMove(mouseX, mouseY, clickedMouseButton, timeSinceLastClick);
      }
   }

   @Override
   public void keyTyped(char typedChar, int keyCode) throws IOException {
      if (!this.isInputFocused()) {
         return;
      }

      if (keyCode == 28 || keyCode == 156) {
         this.sendMessage();
         return;
      }

      this.inputField.keyTyped(typedChar, keyCode);
   }
}
