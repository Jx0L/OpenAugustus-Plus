package net.augustus.clickgui;

import java.awt.Toolkit;
import java.awt.datatransfer.Clipboard;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.StringSelection;
import java.awt.datatransfer.Transferable;
import net.augustus.font.CustomFontUtil;
import net.augustus.render.RenderUtil;
import net.augustus.utils.render.ColorUtil;
import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.GL11;

/**
 * Single line input used by the ClickGui title bar search.
 *
 * <p>It keeps its own caret, selection and horizontal scroll instead of reusing
 * {@code TextFieldComponent}: that component drives a key repeat pass from inside its render method,
 * which doubles characters while a key is held and makes typing feel laggy. Here every keystroke is
 * applied once, the caret glides back to a steady blink after each edit and the text scrolls
 * smoothly when it grows past the field width.
 */
public class SearchField {
   private static final int MAX_LENGTH = 24;
   private static final int PADDING = 10;
   private String text = "";
   private int caret;
   private int selectionAnchor;
   private boolean focused;
   private float focusProgress;
   private float scrollX;
   private long lastFrameTime = System.currentTimeMillis();
   private long lastEditTime = System.currentTimeMillis();

   public boolean isFocused() {
      return this.focused;
   }

   public void setFocused(boolean focused) {
      if (!focused) {
         this.selectionAnchor = this.caret;
      }

      this.focused = focused;
      if (focused) {
         this.lastEditTime = System.currentTimeMillis();
      }
   }

   public String getText() {
      return this.text;
   }

   public void setText(String text) {
      String filtered = text == null ? "" : text.replaceAll("[\\p{Cntrl}]", "");
      if (filtered.length() > MAX_LENGTH) {
         filtered = filtered.substring(0, MAX_LENGTH);
      }

      this.text = filtered;
      this.caret = filtered.length();
      this.selectionAnchor = this.caret;
      this.scrollX = 0.0F;
      this.lastEditTime = System.currentTimeMillis();
   }

   /**
    * Eases the focus glow and the text scroll. Called once per frame before drawing so the field
    * lights up smoothly instead of snapping between the idle and the focused look.
    */
   private void updateAnimation() {
      long now = System.currentTimeMillis();
      float delta = (float)Math.min(120L, Math.max(0L, now - this.lastFrameTime));
      this.lastFrameTime = now;
      float target = this.focused ? 1.0F : 0.0F;
      float step = Math.min(1.0F, delta / 90.0F);
      this.focusProgress += (target - this.focusProgress) * step;
      if (Math.abs(target - this.focusProgress) <= 0.01F) {
         this.focusProgress = target;
      }
   }

   public boolean keyTyped(char typedChar, int keyCode) {
      if (!this.focused) {
         return false;
      }

      boolean shift = Keyboard.isKeyDown(42) || Keyboard.isKeyDown(54);
      boolean control = Keyboard.isKeyDown(29) || Keyboard.isKeyDown(157);
      if (control) {
         switch (keyCode) {
            case 30:
               this.selectionAnchor = 0;
               this.caret = this.text.length();
               return true;
            case 45:
               this.copySelection(true);
               return true;
            case 46:
               this.copySelection(false);
               return true;
            case 47:
               this.paste();
               return true;
            default:
               break;
         }
      }

      switch (keyCode) {
         case 14:
            this.deleteSelectionOr(-1);
            return true;
         case 211:
            this.deleteSelectionOr(1);
            return true;
         case 199:
            this.moveCaretTo(0, shift);
            return true;
         case 203:
            this.moveCaret(-1, shift);
            return true;
         case 205:
            this.moveCaret(1, shift);
            return true;
         case 207:
            this.moveCaretTo(this.text.length(), shift);
            return true;
         default:
            break;
      }

      if (control || Character.isISOControl(typedChar) || typedChar < ' ') {
         return false;
      }

      this.insert(String.valueOf(typedChar));
      return true;
   }

   private void insert(String value) {
      int start = Math.min(this.caret, this.selectionAnchor);
      int end = Math.max(this.caret, this.selectionAnchor);
      String prefix = this.text.substring(0, start);
      String suffix = this.text.substring(end);
      int room = MAX_LENGTH - prefix.length() - suffix.length();
      if (room <= 0) {
         return;
      }

      String inserted = value.length() > room ? value.substring(0, room) : value;
      this.text = prefix + inserted + suffix;
      this.caret = start + inserted.length();
      this.selectionAnchor = this.caret;
      this.lastEditTime = System.currentTimeMillis();
   }

   private void deleteSelectionOr(int direction) {
      int start = Math.min(this.caret, this.selectionAnchor);
      int end = Math.max(this.caret, this.selectionAnchor);
      if (start != end) {
         this.text = this.text.substring(0, start) + this.text.substring(end);
         this.caret = start;
      } else if (direction < 0 && this.caret > 0) {
         this.text = this.text.substring(0, this.caret - 1) + this.text.substring(this.caret);
         this.caret--;
      } else if (direction > 0 && this.caret < this.text.length()) {
         this.text = this.text.substring(0, this.caret) + this.text.substring(this.caret + 1);
      } else {
         return;
      }

      this.selectionAnchor = this.caret;
      this.lastEditTime = System.currentTimeMillis();
   }

   private void moveCaret(int delta, boolean shift) {
      if (!shift) {
         int start = Math.min(this.caret, this.selectionAnchor);
         int end = Math.max(this.caret, this.selectionAnchor);
         if (start != end) {
            this.caret = delta < 0 ? start : end;
            this.selectionAnchor = this.caret;
            this.lastEditTime = System.currentTimeMillis();
            return;
         }
      }

      this.caret = Math.max(0, Math.min(this.text.length(), this.caret + delta));
      if (!shift) {
         this.selectionAnchor = this.caret;
      }

      this.lastEditTime = System.currentTimeMillis();
   }

   private void moveCaretTo(int index, boolean shift) {
      this.caret = Math.max(0, Math.min(this.text.length(), index));
      if (!shift) {
         this.selectionAnchor = this.caret;
      }

      this.lastEditTime = System.currentTimeMillis();
   }

   private String getSelectedText() {
      int start = Math.min(this.caret, this.selectionAnchor);
      int end = Math.max(this.caret, this.selectionAnchor);
      return start == end ? "" : this.text.substring(start, end);
   }

   private void copySelection(boolean cut) {
      String selected = this.getSelectedText();
      if (selected.isEmpty()) {
         return;
      }

      try {
         Clipboard clipboard = Toolkit.getDefaultToolkit().getSystemClipboard();
         clipboard.setContents(new StringSelection(selected), null);
      } catch (Throwable e) {
         return;
      }

      if (cut) {
         this.deleteSelectionOr(0);
      }
   }

   private void paste() {
      String clipboardText;
      try {
         Clipboard clipboard = Toolkit.getDefaultToolkit().getSystemClipboard();
         Transferable contents = clipboard.getContents(null);
         if (contents == null || !contents.isDataFlavorSupported(DataFlavor.stringFlavor)) {
            return;
         }

         clipboardText = (String)contents.getTransferData(DataFlavor.stringFlavor);
      } catch (Throwable e) {
         return;
      }

      if (clipboardText != null) {
         this.insert(clipboardText.replaceAll("[\\p{Cntrl}]", ""));
      }
   }

   public void mouseClicked(int fieldX, int fieldY, int fieldWidth, int fieldHeight, int mouseX, int mouseY, int mouseButton, CustomFontUtil font) {
      if (mouseButton != 0
         || mouseX < fieldX
         || mouseY < fieldY
         || mouseX >= fieldX + fieldWidth
         || mouseY >= fieldY + fieldHeight) {
         return;
      }

      this.focused = true;
      double relative = (double)(mouseX - (fieldX + PADDING)) + (double)this.scrollX;
      int index = 0;

      while (index < this.text.length() && font.getStringWidth(this.text.substring(0, index + 1)) <= relative) {
         index++;
      }

      this.caret = index;
      this.selectionAnchor = index;
      this.lastEditTime = System.currentTimeMillis();
   }

   /**
    * Draws the pill, the text, the selection highlight, the caret and the trailing counter/clear
    * glyph. {@code originX}/{@code originY} are the window position, needed to place the scissor box
    * in framebuffer coordinates because the text has to be clipped at the field edges.
    */
   public void draw(
      int x,
      int y,
      int width,
      int height,
      int originX,
      int originY,
      CustomFontUtil font,
      int textColor,
      int accentColor,
      int surfaceColor,
      String placeholder,
      boolean hovered,
      String counter
   ) {
      this.updateAnimation();
      float radius = (float)height / 2.0F;
      float focus = this.focusProgress;
      if (focus > 0.01F) {
         RenderUtil.drawRoundedRect(
            (float)(x - 2),
            (float)(y - 2),
            (float)(x + width + 2),
            (float)(y + height + 2),
            radius + 2.0F,
            1,
            ColorUtil.applyAlphaMask(accentColor, (int)(46.0F * focus))
         );
      }

      int fill = RenderUtil.adjustColorBrightness(surfaceColor, hovered || focus > 0.5F ? 0.08 : 0.0);
      RenderUtil.drawRoundedRect((float)x, (float)y, (float)(x + width), (float)(y + height), radius, 1, ColorUtil.applyAlphaMask(fill, 210));
      int outlineColor = focus > 0.01F ? accentColor : 0xFFFFFF;
      RenderUtil.drawRoundedRectOutline(
         (float)x, (float)y, (float)(x + width), (float)(y + height), radius, 1, 1, ColorUtil.applyAlphaMask(outlineColor, (int)(30.0F + 175.0F * focus))
      );

      boolean hasCounter = counter != null && !counter.isEmpty();
      int rightPadding = hasCounter ? 52 : 12;
      int textArea = Math.max(12, width - PADDING - rightPadding);
      double caretPixel = font.getStringWidth(this.text.substring(0, Math.max(0, Math.min(this.caret, this.text.length()))));
      double targetScroll = this.scrollX;
      if (caretPixel - targetScroll > (double)textArea) {
         targetScroll = caretPixel - (double)textArea;
      }

      if (caretPixel - targetScroll < 0.0) {
         targetScroll = caretPixel;
      }

      targetScroll = Math.max(0.0, targetScroll);
      this.scrollX += (float)((targetScroll - (double)this.scrollX) * 0.45);
      if (Math.abs(targetScroll - (double)this.scrollX) < 0.3) {
         this.scrollX = (float)targetScroll;
      }

      double textX = (double)(x + PADDING) - (double)this.scrollX;
      double textY = (double)y + ((double)height - (double)font.getFontHeight()) / 2.0 + 1.0;
      GL11.glEnable(GL11.GL_SCISSOR_TEST);
      RenderUtil.scissorRectScaled(
         (float)(originX + x + PADDING - 3),
         (float)(originY + y),
         (float)(originX + x + width - rightPadding + 3),
         (float)(originY + y + height),
         1.0
      );
      int selectionStart = Math.min(this.caret, this.selectionAnchor);
      int selectionEnd = Math.max(this.caret, this.selectionAnchor);
      if (this.focused && selectionStart != selectionEnd) {
         double selStart = textX + font.getStringWidth(this.text.substring(0, selectionStart));
         double selEnd = textX + font.getStringWidth(this.text.substring(0, selectionEnd));
         RenderUtil.drawRect(
            selStart, textY - 1.0, selEnd, textY + (double)font.getFontHeight() - 1.0, ColorUtil.applyAlphaMask(accentColor, 72)
         );
      }

      if (this.text.isEmpty()) {
         if (!this.focused) {
            font.drawString(placeholder, textX, textY, ColorUtil.applyAlphaMask(textColor, 95));
         }
      } else {
         font.drawString(this.text, textX, textY, textColor);
      }

      if (this.focused) {
         long sinceEdit = System.currentTimeMillis() - this.lastEditTime;
         float caretAlpha;
         if (sinceEdit < 500L) {
            caretAlpha = 1.0F;
         } else {
            // Smooth pulse instead of the usual on/off blink, it reads much calmer while typing.
            caretAlpha = 0.3F + 0.7F * (0.5F + 0.5F * (float)Math.cos((double)(sinceEdit - 500L) / 420.0 * Math.PI));
         }

         double caretX = textX + caretPixel;
         RenderUtil.drawRect(
            caretX, textY - 1.0, caretX + 1.2, textY + (double)font.getFontHeight() - 1.0, ColorUtil.applyAlphaMask(textColor, (int)(255.0F * caretAlpha))
         );
      }

      GL11.glDisable(GL11.GL_SCISSOR_TEST);
      if (hasCounter) {
         double counterWidth = font.getStringWidth(counter);
         font.drawString(counter, (double)(x + width) - 22.0 - counterWidth, textY, ColorUtil.applyAlphaMask(textColor, 120));
      }

      if (!this.text.isEmpty()) {
         int clearX = x + width - 15;
         int clearY = y + height / 2 - 4;
         int clearColor = hovered ? textColor : ColorUtil.applyAlphaMask(textColor, 140);
         RenderUtil.drawLine2(clearX, clearY, clearX + 7, clearY + 7, 1.0F, clearColor);
         RenderUtil.drawLine2(clearX + 7, clearY, clearX, clearY + 7, 1.0F, clearColor);
      }
   }
}