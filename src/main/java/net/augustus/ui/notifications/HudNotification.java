package net.augustus.ui.notifications;

import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import net.augustus.Augustus;
import net.augustus.ClientManagers;
import net.augustus.font.DynamicFontUtil;
import net.augustus.font.FontManager;
import net.augustus.font.UnicodeFontRenderer;
import net.augustus.modules.render.Notifications;
import net.augustus.render.RenderUtil;
import net.augustus.utils.TimeHelper;
import net.augustus.utils.interfaces.MC;
import net.augustus.utils.render.BlurShadowManager;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.ScaledResolution;
import org.lwjgl.opengl.GL11;

public class HudNotification implements MC {
   public final TimeHelper elapsedTimer;
   public final int slideOutStartMillis;
   public int stackCount;
   private static final int PADDING = 3;
   public static final int NOTIFICATION_HEIGHT = 25;
   public TimeHelper stackDecayTimer;
   private NotificationLevel level;
   private final String description;
   private final int width;
   public static final int SLIDE_ANIMATION_MILLIS = 750;
   private String title;
   private final boolean lbng;
   private final int lbngAnimationMillis;
   private final long lbngVisibleMillis;
   private boolean lbngSkipIntro;
   private float lbngKnobStart;
   private float lbngKnobTarget;
   private long lbngKnobStartMillis;
   private float lbngCurrentY;
   private float lbngStartY;
   private float lbngTargetY = Float.NaN;
   private long lbngYStartMillis;
   private static final int LBNG_WIDTH = 150;
   private static final int LBNG_HEIGHT = 30;
   private static final int LBNG_MARGIN_HORIZONTAL = 15;
   private static final int LBNG_MARGIN_VERTICAL = 5;
   private static final int LBNG_GAP = 5;
   private static final int LBNG_ICON_SIZE = 20;
   private static final int LBNG_PADDING = 5;
   private static final int LBNG_TEXT_GAP = 5;
   private static final int LBNG_Y_ANIM_MILLIS = 200;
   private static final int LBNG_KNOB_ANIM_MILLIS = 180;
   private static final float LBNG_ICON_SUPERSAMPLE = 4.0F;
   private static final float LBNG_SLIDE_DISTANCE = 15.0F;
   private static final float LBNG_HI_RES_THRESHOLD = 1.2F;
   private static final String LBNG_FONT_DEFAULT = "Default";
   private static final String LBNG_FONT_MINECRAFT = "Minecraft";
   private static final String LBNG_FONT_HEIGHT_SAMPLE = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz1234567890";
   private static String lbngFontFamily;
   private static int lbngDefaultFontFactor = -1;
   private static LbngFont lbngDefaultTitleFont;
   private static LbngFont lbngDefaultMessageFont;
   private static String lbngResolvedFontKey = "";
   private static LbngFont lbngResolvedTitleFont;
   private static LbngFont lbngResolvedMessageFont;

   public void render(int n) {
      this.render(n, true);
   }

   public void render(int n, boolean allowShadow) {
      Notifications notifications = Augustus.getInstance().getModuleManager().notifications;
      if (this.lbng) {
         this.renderLbng(n, notifications, allowShadow);
         return;
      }

      int selectedIndex = notifications.position.getSelectedIndex();
      double d = this.calculateSlideOffset();
      float f = (float)(3.0 + d - (double)this.width);
      float f2 = (float)(3 + n * 28);
      ScaledResolution sr = new ScaledResolution(mc);
      GL11.glPushMatrix();
      GL11.glTranslatef(
         selectedIndex != 1 && selectedIndex != 3 ? (float)(sr.getScaledWidth() - this.width) - f : f,
         selectedIndex < 2 ? f2 : (float)(sr.getScaledHeight() - 25) - f2,
         0.0F
      );
      RenderUtil.drawRect3(0, 0, this.width, 25, -2147483648);
      if (this.stackCount <= 0) {
         int n2 = notifications.resolveNotificationColor(this, notifications.progressColorMode.getSelectedValue());
         RenderUtil.drawRect(
            0.0, 23.0, (double)((float)this.width / 100.0F * (float)this.elapsedTimer.getTime() * (100.0F / (float)this.getTotalDuration())), 25.0, n2
         );
      }

      FontRenderer fontRendererObj = mc.fontRendererObj;
      String title2 = this.title;
      String selectedValue2 = notifications.groupColorMode.getSelectedValue();
      fontRendererObj.drawStringWithShadow(title2, 2.0F, 2.0F, notifications.resolveNotificationColor(this, selectedValue2));
      mc.fontRendererObj.drawStringWithShadow(this.description, 2.0F, (float)(4 + mc.fontRendererObj.FONT_HEIGHT), -1);
      if (this.stackCount > 0) {
         mc.fontRendererObj.drawStringWithShadow("x" + (this.stackCount + 1), (float)(this.width - 2 - mc.fontRendererObj.getStringWidth("x" + (this.stackCount + 1))), 2.0F, -1);
      }

      GL11.glPopMatrix();
   }

   private void renderLbng(int rank, Notifications notifications, boolean allowShadow) {
      ScaledResolution sr = new ScaledResolution(mc);
      int selectedIndex = notifications.position.getSelectedIndex();
      boolean right = selectedIndex == 0 || selectedIndex == 2;
      boolean top = selectedIndex < 2;
      float scale = notifications.getLbngScale();
      float cardWidth = (float)LBNG_WIDTH * scale;
      float cardHeight = (float)LBNG_HEIGHT * scale;
      float cardGap = (float)LBNG_GAP * scale;
      float baseX = right ? (float)(sr.getScaledWidth() - LBNG_MARGIN_HORIZONTAL) - cardWidth : (float)LBNG_MARGIN_HORIZONTAL;
      float targetY = top
         ? (float)LBNG_MARGIN_VERTICAL + (float)rank * (cardHeight + cardGap)
         : (float)sr.getScaledHeight() - (float)LBNG_MARGIN_VERTICAL - cardHeight - (float)rank * (cardHeight + cardGap);
      long now = System.currentTimeMillis();
      float y = this.updateLbngY(targetY, now);
      long elapsed = this.elapsedTimer.getTime();
      int animation = Math.max(1, this.lbngAnimationMillis);
      float alpha = 1.0F;
      float slide = 0.0F;
      if (elapsed >= this.lbngVisibleMillis) {
         float progress = clamp01((float)(elapsed - this.lbngVisibleMillis) / (float)animation);
         float eased = 1.0F - (1.0F - progress) * (1.0F - progress) * (1.0F - progress);
         alpha = 1.0F - eased;
         slide = eased * LBNG_SLIDE_DISTANCE * scale;
      } else if (!this.lbngSkipIntro && elapsed < (long)animation) {
         float progress = clamp01((float)elapsed / (float)animation);
         float eased = 1.0F - (1.0F - progress) * (1.0F - progress) * (1.0F - progress);
         alpha = eased;
         slide = (1.0F - eased) * LBNG_SLIDE_DISTANCE * scale;
      }

      if (alpha <= 0.01F) {
         return;
      }

      float x = baseX + (right ? slide : -slide);
      alpha = Math.max(0.01F, Math.min(1.0F, alpha));
      resolveLbngFonts(notifications, scale, sr.getScaleFactor());
      LbngFont titleFont = lbngResolvedTitleFont;
      LbngFont messageFont = lbngResolvedMessageFont;

      int bgColor = multiplyAlpha(notifications.lbngBackground.getColorInt((byte)0), alpha);
      float baseRadius = (float)Math.max(0.0, Math.min((double)((float)LBNG_HEIGHT / 2.0F), notifications.lbngRadius.getValue()));
      float radius = baseRadius * scale;
      if (allowShadow && notifications.lbngShadow.getValue()) {
         this.queueLbngShadow(x, y, cardWidth, cardHeight, radius, alpha);
      }
      RenderUtil.drawRoundedRectAntialiased(x, y, x + cardWidth, y + cardHeight, radius, bgColor);

      int iconColor = multiplyAlpha(this.resolveLbngIconColor(notifications), alpha);
      int knobColor = multiplyAlpha(notifications.lbngKnob.getColorInt((byte)0), alpha);
      String titleText = stripFormatting(this.title);
      String messageText = stripFormatting(this.description);
      int titleColor = multiplyAlpha(notifications.lbngTitle.getColorInt((byte)0), alpha);
      int messageColor = multiplyAlpha(notifications.lbngMessage.getColorInt((byte)0), alpha);
      float textX = (float)(LBNG_PADDING + LBNG_ICON_SIZE + LBNG_TEXT_GAP);
      float maxTextWidth = (float)(LBNG_WIDTH - LBNG_PADDING * 2 - LBNG_ICON_SIZE - LBNG_TEXT_GAP);

      GL11.glPushMatrix();
      GL11.glTranslatef(x, y, 0.0F);
      GL11.glScalef(scale, scale, 1.0F);
      this.drawLbngIcon((float)LBNG_PADDING, (float)LBNG_PADDING, iconColor, knobColor, alpha, now, scale);
      this.drawLbngTextBlock(
         titleText,
         messageText,
         textX,
         (float)LBNG_PADDING,
         maxTextWidth,
         (float)LBNG_ICON_SIZE,
         titleColor,
         messageColor,
         titleFont,
         messageFont
      );

      if (this.stackCount > 0) {
         String stackText = "x" + (this.stackCount + 1);
         float stackWidth = messageFont != null
            ? messageFont.getStringWidth(stackText)
            : (float)mc.fontRendererObj.getStringWidth(stackText) * (12.0F / (float)mc.fontRendererObj.FONT_HEIGHT);
         this.drawLbngSingleLine(
            stackText,
            (float)LBNG_WIDTH - (float)LBNG_PADDING - stackWidth,
            6.0F,
            stackText.length() > 0 ? stackWidth + 2.0F : 10.0F,
            titleColor,
            false,
            titleFont,
            messageFont
         );
      }

      GL11.glPopMatrix();
   }

   private void queueLbngShadow(float x, float y, float width, float height, float radius, float alpha) {
      if (!ClientManagers.moduleManager.shadow.isToggled() || !BlurShadowManager.isShadersCompatible()) {
         return;
      }

      final float cardX = x;
      final float cardY = y;
      final float cardWidth = width;
      final float cardHeight = height;
      final float cardRadius = radius;
      final int maskColor = multiplyAlpha(0xFFFFFFFF, alpha);
      BlurShadowManager.enableShadowOnce();
      BlurShadowManager.submitRenderTask(
         false,
         shaderRenderPass -> RenderUtil.drawRoundedRectAntialiased(
            cardX,
            cardY,
            cardX + cardWidth,
            cardY + cardHeight,
            cardRadius,
            maskColor
         )
      );
   }

   private float updateLbngY(float targetY, long now) {
      if (Float.isNaN(this.lbngTargetY)) {
         this.lbngTargetY = targetY;
         this.lbngCurrentY = targetY;
         this.lbngStartY = targetY;
         this.lbngYStartMillis = now;
         return targetY;
      }

      if (Math.abs(targetY - this.lbngTargetY) > 0.01F) {
         this.lbngStartY = this.lbngCurrentY;
         this.lbngTargetY = targetY;
         this.lbngYStartMillis = now;
      }

      float progress = clamp01((float)(now - this.lbngYStartMillis) / (float)LBNG_Y_ANIM_MILLIS);
      float eased = progress * progress * (3.0F - 2.0F * progress);
      this.lbngCurrentY = this.lbngStartY + (this.lbngTargetY - this.lbngStartY) * eased;
      return this.lbngCurrentY;
   }

   private int resolveLbngIconColor(Notifications notifications) {
      switch (this.level) {
         case ENABLED:
         case DISABLED:
            return (this.level == NotificationLevel.ENABLED
               ? notifications.lbngEnable
               : notifications.lbngDisable).getColorInt((byte)0);
         case ERROR:
            return notifications.lbngDisable.getColorInt((byte)0);
         case INFO:
         case WARNING:
         default:
            return notifications.lbngInfo.getColorInt((byte)0);
      }
   }

   private void drawLbngIcon(float iconX, float iconY, int iconColor, int knobColor, float alpha, long now, float scale) {
      float supersample = LBNG_ICON_SUPERSAMPLE * Math.max(1.0F, scale);
      float hiSize = (float)LBNG_ICON_SIZE * supersample;
      GL11.glPushMatrix();
      GL11.glTranslatef(iconX, iconY, 0.0F);
      GL11.glScalef(1.0F / supersample, 1.0F / supersample, 1.0F);
      RenderUtil.drawRoundedRectAntialiased(0.0F, 0.0F, hiSize, hiSize, hiSize * 0.2F, iconColor);
      this.drawLbngIconGlyph(hiSize, knobColor, alpha, now);
      GL11.glPopMatrix();
   }

   private void drawLbngIconGlyph(float size, int knobColor, float alpha, long now) {
      float centerX = size / 2.0F;
      float centerY = size / 2.0F;
      if (this.level == NotificationLevel.ENABLED || this.level == NotificationLevel.DISABLED) {
         float halfThickness = size * 0.027F;
         RenderUtil.drawRoundedRectAntialiased(size * 0.275F, centerY - halfThickness, size * 0.725F, centerY + halfThickness, halfThickness, knobColor);
         float knobRadius = size * 0.125F;
         float knobProgress = this.getLbngKnobProgress(now);
         float knobCenterX = (0.38F + 0.24F * knobProgress) * size;
         RenderUtil.drawRoundedRectAntialiased(knobCenterX - knobRadius, centerY - knobRadius, knobCenterX + knobRadius, centerY + knobRadius, knobRadius, knobColor);
         return;
      }

      if (this.level == NotificationLevel.ERROR) {
         this.drawLbngRotatedBar(centerX, centerY, size * 0.4F, size * 0.065F, 45.0F, knobColor);
         this.drawLbngRotatedBar(centerX, centerY, size * 0.4F, size * 0.065F, -45.0F, knobColor);
         return;
      }

      if (this.level == NotificationLevel.WARNING) {
         float barRadius = size * 0.045F;
         RenderUtil.drawRoundedRectAntialiased(size * 0.455F, size * 0.25F, size * 0.545F, size * 0.6F, barRadius, knobColor);
         RenderUtil.drawRoundedRectAntialiased(size * 0.455F, size * 0.675F, size * 0.545F, size * 0.7625F, barRadius, knobColor);
         return;
      }

      float infoRadius = size * 0.0375F;
      RenderUtil.drawRoundedRectAntialiased(size * 0.4625F, size * 0.25F, size * 0.5375F, size * 0.325F, infoRadius, knobColor);
      RenderUtil.drawRoundedRectAntialiased(size * 0.4625F, size * 0.4125F, size * 0.5375F, size * 0.75F, infoRadius, knobColor);
   }

   private void drawLbngRotatedBar(float centerX, float centerY, float length, float thickness, float angle, int color) {
      GL11.glPushMatrix();
      GL11.glTranslatef(centerX, centerY, 0.0F);
      GL11.glRotatef(angle, 0.0F, 0.0F, 1.0F);
      float halfLength = length / 2.0F;
      float halfThickness = thickness / 2.0F;
      RenderUtil.drawRoundedRectAntialiased(-halfLength, -halfThickness, halfLength, halfThickness, halfThickness, color);
      GL11.glPopMatrix();
   }

   private void drawLbngTextBlock(
      String titleText,
      String messageText,
      float textX,
      float areaY,
      float maxWidth,
      float areaHeight,
      int titleColor,
      int messageColor,
      LbngFont titleFont,
      LbngFont messageFont
   ) {
      if (titleFont != null && messageFont != null) {
         String trimmedTitle = trimToWidth(titleFont, titleText, maxWidth);
         String trimmedMessage = trimToWidth(messageFont, messageText, maxWidth);
         warmUpLbngFont(titleFont, trimmedTitle);
         warmUpLbngFont(messageFont, trimmedMessage);
         float titleHeight = titleFont.getFontHeight();
         float messageHeight = messageFont.getFontHeight();
         float gap = 1.5F;
         float totalHeight = titleHeight + gap + messageHeight;
         float startY = areaY + Math.max(0.0F, (areaHeight - totalHeight) / 2.0F);
         titleFont.drawString(trimmedTitle, textX, startY, titleColor);
         messageFont.drawString(trimmedMessage, textX, startY + titleHeight + gap, messageColor);
         return;
      }

      FontRenderer fontRendererObj = mc.fontRendererObj;
      float titleScale = 7.0F / (float)fontRendererObj.FONT_HEIGHT;
      float messageScale = 6.0F / (float)fontRendererObj.FONT_HEIGHT;
      String trimmedTitle = fontRendererObj.trimStringToWidth(titleText, Math.max(1, (int)(maxWidth / titleScale)));
      String trimmedMessage = fontRendererObj.trimStringToWidth(messageText, Math.max(1, (int)(maxWidth / messageScale)));
      float titleHeight = (float)fontRendererObj.FONT_HEIGHT * titleScale;
      float messageHeight = (float)fontRendererObj.FONT_HEIGHT * messageScale;
      float gap = 1.5F;
      float totalHeight = titleHeight + gap + messageHeight;
      float startY = areaY + Math.max(0.0F, (areaHeight - totalHeight) / 2.0F);
      GL11.glPushMatrix();
      GL11.glTranslatef(textX, startY, 0.0F);
      GL11.glScalef(titleScale, titleScale, 1.0F);
      fontRendererObj.drawString(trimmedTitle, 0, 0, titleColor);
      GL11.glPopMatrix();
      GL11.glPushMatrix();
      GL11.glTranslatef(textX, startY + titleHeight + gap, 0.0F);
      GL11.glScalef(messageScale, messageScale, 1.0F);
      fontRendererObj.drawString(trimmedMessage, 0, 0, messageColor);
      GL11.glPopMatrix();
   }

   private void drawLbngSingleLine(
      String text,
      float x,
      float y,
      float maxWidth,
      int color,
      boolean bold,
      LbngFont titleFont,
      LbngFont messageFont
   ) {
      if (text == null || text.isEmpty()) {
         return;
      }

      if (bold && titleFont != null) {
         String trimmed = trimToWidth(titleFont, text, maxWidth);
         warmUpLbngFont(titleFont, trimmed);
         titleFont.drawString(trimmed, x, y, color);
      } else if (!bold && messageFont != null) {
         String trimmed = trimToWidth(messageFont, text, maxWidth);
         warmUpLbngFont(messageFont, trimmed);
         messageFont.drawString(trimmed, x, y, color);
      } else {
         FontRenderer fontRendererObj = mc.fontRendererObj;
         float scale = (bold ? 7.0F : 6.0F) / (float)fontRendererObj.FONT_HEIGHT;
         String trimmed = fontRendererObj.trimStringToWidth(text, Math.max(1, (int)(maxWidth / scale)));
         GL11.glPushMatrix();
         GL11.glTranslatef(x, y, 0.0F);
         GL11.glScalef(scale, scale, 1.0F);
         fontRendererObj.drawString(trimmed, 0, 0, color);
         GL11.glPopMatrix();
      }
   }

   private static final class LbngFont {
      private final UnicodeFontRenderer renderer;
      private final float height;

      private LbngFont(UnicodeFontRenderer renderer) {
         this.renderer = renderer;
         this.height = (float)renderer.getStringHeight(LBNG_FONT_HEIGHT_SAMPLE);
      }

      private float getStringWidth(String text) {
         return (float)this.renderer.getStringWidth(text);
      }

      private float getFontHeight() {
         return this.height;
      }

      private void drawString(String text, float x, float y, int color) {
         this.renderer.drawString(text, x, y, color);
      }

      private void loadGlyphs() {
         this.renderer.loadGlyphs();
      }
   }

   public static void ensureLbngFonts() {
      if (lbngFontFamily != null) {
         return;
      }

      try {
         String[] preferred = new String[]{"Microsoft YaHei", "Microsoft YaHei UI", "Segoe UI", "SansSerif"};
         Set<String> available = new HashSet<>(
            Arrays.asList(GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames())
         );
         String family = "SansSerif";
         for (String candidate : preferred) {
            if (available.contains(candidate)) {
               family = candidate;
               break;
            }
         }

         lbngFontFamily = family;
      } catch (Throwable throwable) {
         lbngFontFamily = "SansSerif";
      }
   }

   private static void ensureDefaultLbngFonts(int scaleFactor) {
      if (lbngDefaultFontFactor == scaleFactor && lbngDefaultTitleFont != null && lbngDefaultMessageFont != null) {
         return;
      }

      ensureLbngFonts();
      try {
         Font titleBase = new Font(lbngFontFamily, Font.BOLD, 14);
         Font messageBase = new Font(lbngFontFamily, Font.PLAIN, 12);
         LbngFont titleFont = new LbngFont(new UnicodeFontRenderer(titleBase, (float)scaleFactor));
         LbngFont messageFont = new LbngFont(new UnicodeFontRenderer(messageBase, (float)scaleFactor));
         warmUpLbngFont(titleFont, "EnabledDisabled开启关闭");
         warmUpLbngFont(messageFont, "EnabledDisabled开启关闭");
         lbngDefaultTitleFont = titleFont;
         lbngDefaultMessageFont = messageFont;
         lbngDefaultFontFactor = scaleFactor;
      } catch (Throwable throwable) {
         lbngDefaultTitleFont = null;
         lbngDefaultMessageFont = null;
         lbngDefaultFontFactor = -1;
      }
   }

   private static void resolveLbngFonts(Notifications notifications, float scale, int guiScale) {
      String selected = notifications != null && notifications.lbngFont != null
         ? notifications.lbngFont.getSelectedValue()
         : LBNG_FONT_DEFAULT;
      if (selected == null || selected.isEmpty()) {
         selected = LBNG_FONT_DEFAULT;
      }

      int multiplier = scale > LBNG_HI_RES_THRESHOLD ? 2 : 1;
      int scaleFactor = Math.max(1, guiScale * multiplier);
      String key = selected + "|" + scaleFactor;
      if (key.equals(lbngResolvedFontKey)) {
         return;
      }

      lbngResolvedFontKey = key;
      lbngResolvedTitleFont = null;
      lbngResolvedMessageFont = null;
      if (LBNG_FONT_MINECRAFT.equals(selected)) {
         return;
      }

      if (LBNG_FONT_DEFAULT.equals(selected)) {
         ensureDefaultLbngFonts(scaleFactor);
         lbngResolvedTitleFont = lbngDefaultTitleFont;
         lbngResolvedMessageFont = lbngDefaultMessageFont;
         return;
      }

      DynamicFontUtil dynamicFont = FontManager.getDynamicFont(selected);
      if (dynamicFont != null) {
         try {
            UnicodeFontRenderer titleRenderer = dynamicFont.getSizedRenderer(14, scaleFactor);
            UnicodeFontRenderer messageRenderer = dynamicFont.getSizedRenderer(12, scaleFactor);
            if (titleRenderer != null && messageRenderer != null) {
               lbngResolvedTitleFont = new LbngFont(titleRenderer);
               lbngResolvedMessageFont = new LbngFont(messageRenderer);
            }
         } catch (Throwable ignored) {
         }
      }

      if (lbngResolvedTitleFont == null || lbngResolvedMessageFont == null) {
         ensureDefaultLbngFonts(scaleFactor);
         lbngResolvedTitleFont = lbngDefaultTitleFont;
         lbngResolvedMessageFont = lbngDefaultMessageFont;
      }
   }

   private static void warmUpLbngFont(LbngFont font, String text) {
      if (font == null || text == null || text.isEmpty()) {
         return;
      }

      try {
         font.getStringWidth(text);
         font.loadGlyphs();
      } catch (Throwable ignored) {
      }
   }

   private static String trimToWidth(LbngFont font, String text, float maxWidth) {
      if (text == null || text.isEmpty()) {
         return "";
      }

      if (font.getStringWidth(text) <= maxWidth) {
         return text;
      }

      String ellipsis = "...";
      float ellipsisWidth = font.getStringWidth(ellipsis);
      StringBuilder builder = new StringBuilder();
      float width = 0.0F;
      for (int i = 0; i < text.length(); i++) {
         String ch = String.valueOf(text.charAt(i));
         float charWidth = font.getStringWidth(ch);
         if (width + charWidth + ellipsisWidth > maxWidth) {
            break;
         }

         builder.append(ch);
         width += charWidth;
      }

      return builder.append(ellipsis).toString();
   }

   private static String stripFormatting(String text) {
      if (text == null) {
         return "";
      }

      StringBuilder builder = new StringBuilder();
      for (int i = 0; i < text.length(); i++) {
         char ch = text.charAt(i);
         if (ch == 167 && i + 1 < text.length()) {
            i++;
         } else {
            builder.append(ch);
         }
      }

      return builder.toString();
   }

   private static int multiplyAlpha(int argb, float factor) {
      int alpha = (int)((float)(argb >>> 24 & 255) * clamp01(factor));
      return argb & 16777215 | alpha << 24;
   }

   private static float clamp01(float value) {
      return Math.max(0.0F, Math.min(1.0F, value));
   }

   public String getTitle() {
      return this.title;
   }

   public int getTotalDuration() {
      if (this.lbng) {
         return (int)Math.max(1L, this.lbngVisibleMillis + (long)this.lbngAnimationMillis);
      }

      return 750 + this.slideOutStartMillis;
   }

   public int getLbngAnimationMillis() {
      return this.lbngAnimationMillis;
   }

   public boolean isExpired() {
      if (this.lbng) {
         return this.elapsedTimer.reached2(this.lbngVisibleMillis + (long)this.lbngAnimationMillis);
      }

      return this.elapsedTimer.reached2((long)this.getTotalDuration());
   }

   private float getLbngKnobProgress(long now) {
      float progress = clamp01((float)(now - this.lbngKnobStartMillis) / (float)LBNG_KNOB_ANIM_MILLIS);
      float eased = progress * progress * (3.0F - 2.0F * progress);
      return this.lbngKnobStart + (this.lbngKnobTarget - this.lbngKnobStart) * eased;
   }

   public boolean isLbngToggleNotification() {
      return this.lbng && (this.level == NotificationLevel.ENABLED || this.level == NotificationLevel.DISABLED);
   }

   public void updateLbngToggle(String title, NotificationLevel level) {
      long now = System.currentTimeMillis();
      this.lbngKnobStart = this.getLbngKnobProgress(now);
      this.lbngKnobTarget = level == NotificationLevel.ENABLED ? 1.0F : 0.0F;
      this.lbngKnobStartMillis = now;
      this.title = title;
      this.level = level;
      this.lbngSkipIntro = true;
      this.elapsedTimer.reset();
   }

   public NotificationLevel getLevel() {
      return this.level;
   }

   public HudNotification(String str, String str2, NotificationLevel notificationLevel) {
       super();
      Notifications notifications = Augustus.getInstance().getModuleManager().notifications;
      this.title = str;
      this.description = str2;
      this.level = notificationLevel;
      this.lbng = notifications != null && notifications.isLbngMode();
      this.width = Math.max(mc.fontRendererObj.getStringWidth(str), mc.fontRendererObj.getStringWidth(str2)) + 3;
      float duration = notifications != null ? (float)notifications.showDuration.getValue() : 2.5F;
      this.slideOutStartMillis = 750 + (int)(duration * 1000.0F);
      this.elapsedTimer = new TimeHelper();
      int animation = 160;
      if (notifications != null) {
         double speed = Math.max(1.0, notifications.speed.getValue());
         animation = (int)Math.max(60.0, Math.min(600.0, 160.0 * 5.0 / speed));
      }

      this.lbngAnimationMillis = animation;
      this.lbngVisibleMillis = Math.max(0L, (long)(duration * 1000.0F));
      this.lbngKnobStart = notificationLevel == NotificationLevel.ENABLED ? 1.0F : 0.0F;
      this.lbngKnobTarget = this.lbngKnobStart;
      this.lbngKnobStartMillis = System.currentTimeMillis();
   }

   private double calculateSlideOffset() {
      long time = this.elapsedTimer.getTime();
      double value = Augustus.getInstance().getModuleManager().notifications.speed.getValue();
      double d;
      if (time < 750L) {
         d = Math.tanh((double)time / 750.0 * value) * (double)this.width;
      } else if (time > (long)this.slideOutStartMillis) {
         d = Math.tanh(value - (double)(time - (long)this.slideOutStartMillis) / 750.0 * value) * (double)this.width;
      } else {
         d = (double)this.width;
      }

      return d;
   }

   public String getDescription() {
      return this.description;
   }

   public void incrementStack() {
      this.stackDecayTimer = new TimeHelper();
      this.stackCount++;
   }
}