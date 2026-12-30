package net.minecraft.client.gui;

import com.ibm.icu.text.ArabicShaping;
import com.ibm.icu.text.ArabicShapingException;
import com.ibm.icu.text.Bidi;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.List;
import java.util.Properties;
import java.util.Random;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.regex.Pattern;
import net.augustus.Augustus;
import net.augustus.ClientManagers;
import net.augustus.discord.Discord;
import net.augustus.discord.profile.Profile;
import net.augustus.font.IFontRenderer;
import net.augustus.modules.misc.IRC;
import net.augustus.utils.interfaces.MC;
import net.augustus.utils.render.NameTagBackground;
import net.augustus.utils.render.NameTagBatch;
import net.augustus.utils.render.NameTagMesh;
import net.augustus.utils.render.TextListCache;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlBlendState;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderCounters;
import net.minecraft.client.renderer.RenderDevice;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.color.CustomColors;
import net.minecraft.client.renderer.shader.ShaderPipeline;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.renderer.texture.TextureUtil;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.resources.FontUtils;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.client.resources.IResourceManagerReloadListener;
import net.minecraft.client.resources.PackIndex;
import net.minecraft.client.resources.PackValues;
import net.minecraft.client.resources.RenderResources;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.client.settings.VideoSettings;
import net.minecraft.util.ResourceLocation;
import org.apache.commons.io.IOUtils;
import org.apache.commons.lang3.StringUtils;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL11;

public class FontRenderer implements MC, IFontRenderer, IResourceManagerReloadListener {
   private static final int[] COLOR_CODE_LOOKUP = new int[128];
   private static final int[] ASCII_CHAR_LOOKUP;
   private static final String ASCII_CHARS = "ÀÁÂÈÊËÍÓÔÕÚßãõğİıŒœŞşŴŵžȇ\u0000\u0000\u0000\u0000\u0000\u0000\u0000 !\"#$%&'()*+,-./0123456789:;<=>?@ABCDEFGHIJKLMNOPQRSTUVWXYZ[\\]^_`abcdefghijklmnopqrstuvwxyz{|}~\u0000ÇüéâäàåçêëèïîìÄÅÉæÆôöòûùÿÖÜø£Ø×ƒáíóúñÑªº¿®¬½¼¡«»░▒▓│┤╡╢╖╕╣║╗╝╜╛┐└┴┬├─┼╞╟╚╔╩╦╠═╬╧╨╤╥╙╘╒╓╫╪┘┌█▄▌▐▀αβΓπΣσμτΦΘΩδ∞∅∈∩≡±≥≤⌠⌡÷≈°∙·√ⁿ²■\u0000";
   private static final ResourceLocation[] unicodePageLocations;
   private final TextureManager renderEngine;
   public int FONT_HEIGHT = 9;
   public Random fontRandom = new Random();
   private ResourceLocation locationFontTextureBase;
   private float offsetBold = 1.0F;
   private byte[] glyphWidth = new byte[65536];
   private int[] colorCode = new int[32];
   private float posX;
   private float posY;
   private boolean randomStyle;
   private boolean boldStyle;
   private boolean italicStyle;
   private boolean underlineStyle;
   private boolean strikethroughStyle;
   private final int[] charWidthInt = new int[256];
   private ResourceLocation locationFontTexture;
   private boolean unicodeFlag;
   private boolean bidiFlag;
   private float red;
   private float blue;
   private float green;
   private float alpha;
   private int textColor;
   private float[] charWidth = new float[256];
   private boolean blend = false;
   private GlBlendState oldBlendState = new GlBlendState();
   private final TextListCache listCache = new TextListCache();
   private final TextWidthCache widths = new TextWidthCache(this::measureStringWidth);
   private boolean stockAtlas;
   // Set while a string is built when its commands differ from draw to draw (obfuscated text picks random glyphs).
   private boolean listDynamic;
   private int activePage = -1;
   private WorldRenderer nameTagTarget;
   private HudGlyphAtlas hudAtlas;
   private Pattern serverIpPattern;
   private Pattern customDomainPattern;
   private Pattern altDomainPattern;
   private Pattern playerNamePattern;
   private Pattern altPlayerNamePattern;
   private String lastServerIp;
   private String lastCustomDomain;
   private String lastAltDomain;
   private String lastPlayerName;
   private String lastAltPlayerName;
   private static char[] REGEX_SPECIAL_CHARS;

   private static String replaceWithCachedPattern(String str, String str2, String str3, Supplier supplier, Supplier supplier2, Consumer<Pattern> consumer, boolean flag) {
      Pattern pattern = (Pattern)supplier.get();
      if (pattern == null || !((String)supplier2.get()).equals(str2)) {
         byte b = 82;
         if (flag) {
            String str4 = "(?:§(?:[0-9]|a|b|c|d|e|f|k|l|m|n|o|r|)|-)*";
            StringBuilder sb = new StringBuilder(str2.length() * (str4.length() + 1));

            for (int i = 0; i < str2.length(); i++) {
               char ch = str2.charAt(i);

               for (char ch2 : REGEX_SPECIAL_CHARS) {
                  if (ch2 == ch) {
                     sb.append("\\");
                     break;
                  }
               }

               sb.append(str2.charAt(i));
               if (ch == '-') {
                  sb.append('?');
               }

               sb.append(str4);
            }

            str2 = sb.substring(0, sb.length() - str4.length()).toString();
            b = 66;
         }

         consumer.accept(pattern = Pattern.compile(str2, b));
      }

      return pattern.matcher(str).replaceAll(str3);
   }

   private int getFormatCodeIndex(String str, int n) {
      char ch = Character.toLowerCase(str.charAt(n));
      return ch < COLOR_CODE_LOOKUP.length ? COLOR_CODE_LOOKUP[ch] : -1;
   }

   public String trimStringToWidth(String str, int n, boolean flag) {
      StringBuilder sb = new StringBuilder();
      float f = 0.0F;
      int n2 = flag ? str.length() - 1 : 0;
      int n3 = flag ? -1 : 1;
      boolean flag2 = false;
      boolean flag3 = false;

      for (int i = n2; i >= 0 && i < str.length() && f < (float)n; i += n3) {
         char ch = str.charAt(i);
         float charWidthFloat = this.getCharWidthFloat(ch);
         if (flag2) {
            flag2 = false;
            if (ch == 'l' || ch == 'L') {
               flag3 = true;
            } else if (ch == 'r' || ch == 'R') {
               flag3 = false;
            }
         } else if (charWidthFloat < 0.0F) {
            flag2 = true;
         } else {
            f += charWidthFloat;
            if (flag3) {
               f++;
            }
         }

         if (f > (float)n) {
            break;
         }

         if (flag) {
            sb.insert(0, ch);
         } else {
            sb.append(ch);
         }
      }

      return sb.toString();
   }

   private float getCharWidthFloat(char ch) {
      if (ch == 167) {
         return -1.0F;
      } else if (ch != ' ' && ch != 160) {
         int n = ch < ASCII_CHAR_LOOKUP.length ? ASCII_CHAR_LOOKUP[ch] : -1;
         if (ch > 0 && n != -1 && !this.unicodeFlag) {
            return this.charWidth[n];
         } else if (this.glyphWidth[ch] != 0) {
            int n2 = this.glyphWidth[ch] >>> 4 & 15;
            int n3 = this.glyphWidth[ch] & 15;
            n3++;
            return (float)(n3 - n2) / 2.0F + 1.0F;
         } else {
            return 0.0F;
         }
      } else {
         return this.unicodeFlag ? 4.0F : this.charWidth[32];
      }
   }

   private InputStream getResourceInputStream(ResourceLocation location) throws IOException {
      return Minecraft.getMinecraft().getResourceManager().getResource(location).getInputStream();
   }

   private void resetStyles() {
      this.randomStyle = false;
      this.boldStyle = false;
      this.italicStyle = false;
      this.underlineStyle = false;
      this.strikethroughStyle = false;
   }

   public int drawStringWithShadowOffset(String str, float f, float f2, int n, boolean flag, float f3) {
      return this.drawStringInternal(str, f, f2, n, flag, true, true, false, f3);
   }

   private void setColor(float f, float f2, float f3, float f4) {
      GlStateManager.color(f, f2, f3, f4);
   }

   @Override
   public float getFontHeight() {
      return (float)this.FONT_HEIGHT;
   }

   public boolean getBidiFlag() {
      return this.bidiFlag;
   }

   public String filterText(String str, boolean flag) {
       if (mc.thePlayer != null) {
          if (!flag && Discord.isConnected() && Augustus.getInstance().getModuleManager().irc.isToggled()) {
             for (Profile profile : IRC.profiles) {
                String name = profile.getInGameName();
                if (name == null || name.isEmpty() || !str.contains(name)) continue;

                String tag = profile.getFormatedUserName();

                if (str.contains(tag)) continue;

                str = StringUtils.replaceOnce(str, name, tag + " " + name);
             }
          }

           if (ClientManagers.moduleManager.protector.isToggled()) {
               for (String str3 : (Iterable<String>) (Augustus.getInstance().getProtectorManager().trackedNames)) {
                   if (str.contains(str3)) {
                       String str4 = (String) Augustus.getInstance().getProtectorManager().nameMappings.get(str3);
                       if (str4 != null) {
                           str = StringUtils.replace(str, str3, str4);
                       }
                   }
               }
           }

           if (ClientManagers.moduleManager.antiStrike.isToggled() && ClientManagers.moduleManager.antiStrike.replaceServerName.getValue()) {
               boolean value = ClientManagers.moduleManager.antiStrike.useAdvancedFilter.getValue();
               if (mc.getCurrentServerData() != null && mc.getCurrentServerData().serverIP != null && !mc.getCurrentServerData().serverIP.isEmpty()) {
                   String serverIP = mc.getCurrentServerData().serverIP;
                   str = replaceWithCachedPattern(str, serverIP, "Augustus.top", () -> this.serverIpPattern, () -> this.lastServerIp, pattern -> this.serverIpPattern = pattern, value);
                   this.lastServerIp = serverIP;
               }

               if (!ClientManagers.moduleManager.antiStrike.getScoreboardTitleServerIp().isEmpty()) {
                   String str5 = ClientManagers.moduleManager.antiStrike.getScoreboardTitleServerIp();
                   str = replaceWithCachedPattern(str, str5, "Augustus.top", () -> this.customDomainPattern, () -> this.lastCustomDomain, pattern2 -> this.customDomainPattern = pattern2, value);
                   this.lastCustomDomain = str5;
               }

               if (!ClientManagers.moduleManager.antiStrike.getScoreboardLineServerIp().isEmpty()) {
                   String scoreboardLineServerIp = ClientManagers.moduleManager.antiStrike.getScoreboardLineServerIp();
                   str = replaceWithCachedPattern(str, ClientManagers.moduleManager.antiStrike.getScoreboardLineServerIp(), "Augustus.top", () -> this.altDomainPattern, () -> this.lastAltDomain, pattern3 -> this.altDomainPattern = pattern3, value);
                   this.lastAltDomain = scoreboardLineServerIp;
               }

               if (!ClientManagers.moduleManager.antiStrike.getScoreboardTitleServerName().isEmpty()) {
                   String str6 = ClientManagers.moduleManager.antiStrike.getScoreboardTitleServerName();
                   str = replaceWithCachedPattern(str, ClientManagers.moduleManager.antiStrike.getScoreboardTitleServerName(), "Augustus", () -> this.playerNamePattern, () -> this.lastPlayerName, pattern4 -> this.playerNamePattern = pattern4, value);
                   this.lastPlayerName = str6;
               }

               if (!ClientManagers.moduleManager.antiStrike.getScoreboardLineServerName().isEmpty()) {
                   String str7 = ClientManagers.moduleManager.antiStrike.getScoreboardLineServerName();
                   str = replaceWithCachedPattern(str, ClientManagers.moduleManager.antiStrike.getScoreboardLineServerName(), "Augustus", () -> this.altPlayerNamePattern, () -> this.lastAltPlayerName, pattern5 -> this.altPlayerNamePattern = pattern5, value);
                   this.lastAltPlayerName = str7;
               }
           }
       }
       return str;

   }

   public String applyTextFilters(String str) {
      return this.filterText(str, false);
   }

   @Override
   public int getStringWidth(String str) {
      return str == null ? 0 : (int)Math.round(this.getStringWidthFloat(this.applyTextFilters(str)));
   }

   public void setUnicodeFlag(boolean flag) {
      if (this.unicodeFlag != flag) {
         this.unicodeFlag = flag;
         this.widths.clear();
      }
   }

   private void renderStringAtPos(String str, WorldRenderer worldRenderer, boolean shadow, boolean keepColorCodes) {
      boolean strip = !keepColorCodes && ClientManagers.moduleManager.antiStrike.isToggled()
         && ClientManagers.moduleManager.antiStrike.removeColorCodes.getValue() && Minecraft.getMinecraft().thePlayer != null;
      float baseRed = this.red;
      float baseGreen = this.green;
      float baseBlue = this.blue;

      try {
         for (int i = 0; i < str.length(); i++) {
            char ch = str.charAt(i);
            if (ch != '§' || i + 1 == str.length()) {
               this.renderGlyph(ch, worldRenderer, shadow);
               continue;
            }

            int code = this.getFormatCodeIndex(str, ++i);
            if (code < 16) {
               this.resetStyles();
               int index = (code < 0 ? 15 : code) + (shadow ? 16 : 0);
               this.textColor = this.colorCode[index];
               if (VideoSettings.current().ofCustomColors) {
                  this.textColor = CustomColors.getTextColor(index, this.textColor);
               }

               if (!strip) {
                  this.red = (float)(this.textColor >> 16) / 255.0F;
                  this.green = (float)(this.textColor >> 8 & 255) / 255.0F;
                  this.blue = (float)(this.textColor & 255) / 255.0F;
               }
            } else if (code == 16) {
               this.randomStyle = !strip;
            } else if (code == 17) {
               this.boldStyle = !strip;
            } else if (code == 18) {
               this.strikethroughStyle = !strip;
            } else if (code == 19) {
               this.underlineStyle = !strip;
            } else if (code == 20) {
               this.italicStyle = !strip;
            } else if (code == 21) {
               this.resetStyles();
               this.red = baseRed;
               this.green = baseGreen;
               this.blue = baseBlue;
            }
         }
      } finally {
         this.finishUnicodeRun();
      }
   }

   private void renderGlyph(char ch, WorldRenderer worldRenderer, boolean shadow) {
      int index = ch < ASCII_CHAR_LOOKUP.length ? ASCII_CHAR_LOOKUP[ch] : -1;
      if (this.randomStyle && index != -1) {
         this.listDynamic = true;
         int width = this.getCharWidth(ch);
         do {
            index = this.fontRandom.nextInt(ASCII_CHARS.length());
            ch = ASCII_CHARS.charAt(index);
         } while (width != this.getCharWidth(ch));
      }

      float offset = index != -1 && !this.unicodeFlag ? this.offsetBold : 0.5F;
      boolean shifted = shadow && (ch == 0 || index == -1 || this.unicodeFlag);
      if (shifted) {
         this.posX -= offset;
         this.posY -= offset;
      }

      float advance = this.renderChar(ch, this.italicStyle, worldRenderer, index);
      if (shifted) {
         this.posX += offset;
         this.posY += offset;
      }

      if (this.boldStyle) {
         this.posX += offset;
         if (shifted) {
            this.posX -= offset;
            this.posY -= offset;
         }

         this.renderChar(ch, this.italicStyle, worldRenderer, index);
         this.posX -= offset;
         if (shifted) {
            this.posX += offset;
            this.posY += offset;
         }

         advance += offset;
      }

      if (this.strikethroughStyle || this.underlineStyle) {
         this.finishUnicodeRun();
         GlStateManager.disableTexture2D();
         this.setColor(this.red, this.green, this.blue, this.alpha);
         GL11.glBegin(GL11.GL_QUADS);
         if (this.strikethroughStyle) {
            line(this.posX, this.posX + advance, this.posY + this.FONT_HEIGHT / 2);
         }
         if (this.underlineStyle) {
            line(this.posX - 1.0F, this.posX + advance, this.posY + this.FONT_HEIGHT);
         }
         GL11.glEnd();
         GlStateManager.enableTexture2D();
      }

      this.posX += advance;
   }

   private static void line(float left, float right, float y) {
      GL11.glVertex2d(left, y);
      GL11.glVertex2d(right, y);
      GL11.glVertex2d(right, y - 1.0F);
      GL11.glVertex2d(left, y - 1.0F);
   }

   private void readFontTexture() {
      BufferedImage image;
      try {
         image = TextureUtil.readBufferedImage(this.getResourceInputStream(this.locationFontTexture));
      } catch (IOException e) {
         throw new RuntimeException(e);
      }

      Properties properties = FontUtils.readFontProperties(this.locationFontTexture);
      this.blend = FontUtils.readBoolean(properties, "blend", false);
      int width = image.getWidth();
      int height = image.getHeight();
      this.stockAtlas = width == 128 && height == 128 && properties.isEmpty()
         && this.locationFontTexture.equals(new ResourceLocation("textures/font/ascii.png"))
         && RenderResources.isFromDefaultResourcePack(this.locationFontTexture)
         && RenderResources.isFromDefaultResourcePack(new ResourceLocation("font/glyph_sizes.bin"))
         && PackIndex.current().find(new String[]{"textures/font/unicode_page_", "mcpatcher/font/unicode_page_"}, new String[]{".png"}).length == 0;
      int n = width / 16;
      int n2 = height / 16;
      float f = (float)width / 128.0F;
      float f2 = PackValues.clamp(f, 1.0F, 2.0F);
      this.offsetBold = 1.0F / f2;
      float f3 = FontUtils.readFloat(properties, "offsetBold", -1.0F);
      if (f3 >= 0.0F) {
         this.offsetBold = f3;
      }

      int[] ints = new int[width * height];
      image.getRGB(0, 0, width, height, ints, 0, width);

      for (int i = 0; i < 256; i++) {
         int n3 = i % 16;
         int n4 = i / 16;
         int n5 = 0;

         for (n5 = n - 1; n5 >= 0; n5--) {
            int n6 = n3 * n + n5;
            boolean flag = true;

            for (int j = 0; j < n2 && flag; j++) {
               if ((ints[n6 + ((n4 * n2 + j) * width)] >> 24 & 0xFF) > 16) {
                  flag = false;
               }
            }

            if (!flag) {
               break;
            }
         }

         if (i == 65) {
            i = i;
         }

         if (i == 32) {
            if (n <= 8) {
               n5 = (int)(2.0F * f);
            } else {
               n5 = (int)(1.5F * f);
            }
         }

         this.charWidth[i] = (float)(n5 + 1) / f + 1.0F;
      }

      FontUtils.readCustomCharWidths(properties, this.charWidth);

      for (int k = 0; k < this.charWidthInt.length; k++) {
         this.charWidthInt[k] = Math.round(this.charWidth[k]);
      }
   }

   private int sizeStringToWidth(String str, int n) {
      int length = str.length();
      float f = 0.0F;
      int n2 = 0;
      int n3 = -1;

      for (boolean i = false; n2 < length; n2++) {
         char ch = str.charAt(n2);
         switch (ch) {
            case '\n':
               n2--;
               break;
            case ' ':
               n3 = n2;
            default:
               f += (float)this.getCharWidth(ch);
               if (i) {
                  f++;
               }
               break;
            case '§':
               if (n2 < length - 1) {
                  char ch2 = str.charAt(++n2);
                  if (ch2 == 'l' || ch2 == 'L') {
                     i = true;
                  } else if (ch2 == 'r' || ch2 == 'R' || isFormatColor(ch2)) {
                     i = false;
                  }
               }
         }

         if (ch == '\n') {
            n3 = ++n2;
            break;
         }

         if (Math.round(f) > n) {
            break;
         }
      }

      return n2 != length && n3 != -1 && n3 < n2 ? n3 : n2;
   }

   public int renderString(String str, float f, float f2, int n, boolean flag) {
      return this.drawStringInternal(str, f, f2, n, true, true, true, flag, 1.0F);
   }

   private void enableAlpha() {
      GlStateManager.enableAlpha();
   }

   public int drawString(String str, int n, int n2, int n3) {
      return this.drawStringInternal(str, (float)n, (float)n2, n3, false, true, true, false, 1.0F);
   }

   private void readGlyphSizes() {
      InputStream in = null;

      try {
         in = this.getResourceInputStream(new ResourceLocation("font/glyph_sizes.bin"));
         in.read(this.glyphWidth);
      } catch (IOException e) {
         throw new RuntimeException(e);
      } finally {
         IOUtils.closeQuietly(in);
      }
   }

   public int getColorCode(char ch) {
      int n = "0123456789abcdef".indexOf(ch);
      if (n >= 0 && n < this.colorCode.length) {
         int n2 = this.colorCode[n];
         if (VideoSettings.current().ofCustomColors) {
            n2 = CustomColors.getTextColor(n, n2);
         }

         return n2;
      } else {
         return 16777215;
      }
   }

   public static String getFormatFromString(String str) {
      StringBuilder sb = new StringBuilder();
      int n = -1;
      int length = str.length();

      while ((n = str.indexOf(167, n + 1)) != -1) {
         if (n < length - 1) {
            char ch = str.charAt(n + 1);
            if (isFormatColor(ch)) {
               sb = new StringBuilder("§" + ch);
            } else if (isFormatSpecial(ch)) {
               sb.append("§").append(ch);
            }
         }
      }

      return sb.toString();
   }

   static {
      Arrays.fill(COLOR_CODE_LOOKUP, -1);
      String str = "0123456789abcdefklmnor";
      int n = 0;

      while (n < str.length()) {
         char ch = str.charAt(n);
         COLOR_CODE_LOOKUP[ch] = n;
         COLOR_CODE_LOOKUP[Character.toLowerCase(ch)] = n++;
      }

      int max = 0;
      for (int i = 0; i < ASCII_CHARS.length(); i++) {
         max = Math.max(max, ASCII_CHARS.charAt(i));
      }

      ASCII_CHAR_LOOKUP = new int[max + 1];
      Arrays.fill(ASCII_CHAR_LOOKUP, -1);
      for (int i = 0; i < ASCII_CHARS.length(); i++) {
         char ch = ASCII_CHARS.charAt(i);
         if (ASCII_CHAR_LOOKUP[ch] == -1) {
            ASCII_CHAR_LOOKUP[ch] = i;
         }
      }

      unicodePageLocations = new ResourceLocation[256];
      REGEX_SPECIAL_CHARS = new char[]{'\\', '^', '$', '.', '|', '?', '*', '+', '(', ')', '[', ']', '{', '}'};
   }

   private static boolean isFormatColor(char ch) {
      return ch >= '0' && ch <= '9' || ch >= 'a' && ch <= 'f' || ch >= 'A' && ch <= 'F';
   }

   public int drawStringInt(String str, int n, int n2, int n3, boolean flag) {
      return this.drawStringInternal(str, (float)n, (float)n2, n3, flag, true, true, false, 1.0F);
   }

   public void releaseTextCache() {
      try {
         this.listCache.clear();
      } finally {
         this.widths.clear();
         if (this.hudAtlas != null) {
            this.hudAtlas.release();
            this.hudAtlas = null;
         }
         NameTagBatch.release(this);
         NameTagBackground.clear();
      }
   }

   @Override
   public void onResourceManagerReload(IResourceManager resourceManager) {
      this.releaseTextCache();
      this.locationFontTexture = FontUtils.getHdFontLocation(this.locationFontTextureBase);

      for (int i = 0; i < unicodePageLocations.length; i++) {
         unicodePageLocations[i] = null;
      }

      this.readFontTexture();
      this.readGlyphSizes();
   }

   private void renderSplitString(String str, int n, int n2, int n3, boolean flag) {
      for (String str2 : (Iterable<String>)(this.listFormattedStringToWidth(str, n3))) {
         this.renderStringAligned(str2, n, n2, n3, this.textColor, flag);
         n2 += this.FONT_HEIGHT;
      }
   }

   private String wrapFormattedStringToWidth(String str, int n) {
      if (str.length() <= 1) {
         return str;
      } else {
         int n2 = this.sizeStringToWidth(str, n);
         if (str.length() <= n2) {
            return str;
         } else {
            String str2 = str.substring(0, n2);
            char ch = str.charAt(n2);
            boolean flag = ch == ' ' || ch == '\n';
            String str3 = getFormatFromString(str2) + str.substring(n2 + (flag ? 1 : 0));
            return str2 + "\n" + this.wrapFormattedStringToWidth(str3, n);
         }
      }
   }

   private int renderStringAligned(String str, int n, int n2, int n3, int n4, boolean flag) {
      if (this.bidiFlag) {
         n = n + n3 - this.getStringWidth(this.bidiReorder(str));
      }

      str = this.applyTextFilters(str);
      this.bindTexture(this.locationFontTexture);
      Tessellator instance = Tessellator.getInstance();
      WorldRenderer worldRenderer = instance.getWorldRenderer();
      worldRenderer.begin(7, DefaultVertexFormats.POSITION_TEX_COLOR);
      int n5 = flag ? this.renderStringShadow(str, (float)n, (float)n2, n4, worldRenderer, false) : this.renderStringForeground(str, (float)n, (float)n2, n4, worldRenderer, false);
      instance.draw();
      return n5;
   }

   private float renderDefaultChar(int n, boolean flag, WorldRenderer worldRenderer) {
      this.finishUnicodeRun();
      int n2 = n % 16 * 8;
      int n3 = n / 16 * 8;
      int n4 = flag ? 1 : 0;
      float f = this.charWidth[n];
      float f2 = 7.99F;
      worldRenderer.pos((double)(this.posX + (float)n4), (double)this.posY, 0.0)
         .tex((double)((float)n2 / 128.0F), (double)((float)n3 / 128.0F))
         .color(this.red, this.green, this.blue, this.alpha)
         .endVertex();
      worldRenderer.pos((double)(this.posX - (float)n4), (double)(this.posY + 7.99F), 0.0)
         .tex((double)((float)n2 / 128.0F), (double)(((float)n3 + 7.99F) / 128.0F))
         .color(this.red, this.green, this.blue, this.alpha)
         .endVertex();
      worldRenderer.pos((double)(this.posX + f2 - 1.0F - (float)n4), (double)(this.posY + 7.99F), 0.0)
         .tex((double)(((float)n2 + f2 - 1.0F) / 128.0F), (double)(((float)n3 + 7.99F) / 128.0F))
         .color(this.red, this.green, this.blue, this.alpha)
         .endVertex();
      worldRenderer.pos((double)(this.posX + f2 - 1.0F + (float)n4), (double)this.posY, 0.0)
         .tex((double)(((float)n2 + f2 - 1.0F) / 128.0F), (double)((float)n3 / 128.0F))
         .color(this.red, this.green, this.blue, this.alpha)
         .endVertex();
      return f;
   }

   public int drawStringWithShadow(String str, float f, float f2, int n) {
      return this.drawStringInternal(str, f, f2, n, true, true, true, false, 1.0F);
   }

   public int drawString(String str, float f, float f2, int n, boolean flag) {
      return this.drawStringInternal(str, f, f2, n, flag, true, true, false, 1.0F);
   }

   private int getCharWidth(char ch) {
      return Math.round(this.getCharWidthFloat(ch));
   }

   private void bindTexture(ResourceLocation location) {
      this.renderEngine.bindTexture(location);
   }

   public int drawStringUnfiltered(String str, float f, float f2, int n) {
      return this.drawStringInternal(str, f, f2, n, false, true, true, true, 1.0F);
   }

   private int renderStringForeground(String str, float f, float f2, int n, WorldRenderer worldRenderer, boolean flag) {
      if (str == null) {
         return 0;
      } else {
         if (this.bidiFlag) {
            str = this.bidiReorder(str);
         }

         if ((n & -67108864) == 0) {
            n |= -16777216;
         }

         this.red = (float)(n >> 16 & 0xFF) / 255.0F;
         this.green = (float)(n >> 8 & 0xFF) / 255.0F;
         this.blue = (float)(n & 0xFF) / 255.0F;
         this.alpha = (float)(n >> 24 & 0xFF) / 255.0F;
         this.posX = f;
         this.posY = f2;
         this.renderStringAtPos(str, worldRenderer, false, flag);
         return (int)this.posX;
      }
   }

   private void finishUnicodeRun() {
      if (this.activePage != -1) {
         GL11.glEnd();
         this.activePage = -1;
         this.bindTexture(this.locationFontTexture);
      }
   }

   private float renderUnicodeChar(char ch, boolean italic) {
      int glyph = this.glyphWidth[ch] & 255;
      if (glyph == 0) {
         return 0.0F;
      }

      int page = ch >>> 8;
      boolean triangles = this.nameTagTarget == null && VideoSettings.isQuadsToTriangles();
      if (this.nameTagTarget == null && this.activePage != page) {
         this.finishUnicodeRun();
         this.loadGlyphTexture(page);
         GL11.glBegin(triangles ? GL11.GL_TRIANGLES : GL11.GL_QUADS);
         this.activePage = page;
      }

      int left = glyph >>> 4;
      float width = (glyph & 15) + 1 - left;
      float u = (ch & 15) * 16 + left;
      float v = ch & 240;
      float span = width - 0.02F;
      float slant = italic ? 1.0F : 0.0F;
      float right = this.posX + span / 2.0F;
      float bottom = this.posY + 7.99F;
      if (this.nameTagTarget != null) {
         this.nameTagVertex(right + slant, this.posY, page, u + span, v);
         this.nameTagVertex(this.posX + slant, this.posY, page, u, v);
         this.nameTagVertex(this.posX - slant, bottom, page, u, v + 15.98F);
         this.nameTagVertex(right - slant, bottom, page, u + span, v + 15.98F);
         return width / 2.0F + 1.0F;
      }
      this.setColor(this.red, this.green, this.blue, this.alpha);

      // Keep the strip's top-right to bottom-left diagonal and final texture coordinate.
      unicodeVertex(right + slant, this.posY, u + span, v);
      unicodeVertex(this.posX + slant, this.posY, u, v);
      unicodeVertex(this.posX - slant, bottom, u, v + 15.98F);
      if (triangles) {
         unicodeVertex(right + slant, this.posY, u + span, v);
         unicodeVertex(this.posX - slant, bottom, u, v + 15.98F);
      }
      unicodeVertex(right - slant, bottom, u + span, v + 15.98F);
      return width / 2.0F + 1.0F;
   }

   private static void unicodeVertex(float x, float y, float u, float v) {
      GL11.glTexCoord2f(u / 256.0F, v / 256.0F);
      GL11.glVertex3f(x, y, 0.0F);
   }

   public int drawStringFiltered(String str, float f, float f2, int n, boolean flag, boolean flag2, boolean flag3) {
      return this.drawStringInternal(str, f, f2, n, flag, flag2, true, flag3, 1.0F);
   }

   public void setBidiFlag(boolean flag) {
      this.bidiFlag = flag;
   }

   static boolean canBatchHudText(String text) {
      return canBatchHudText(text, false);
   }

   static boolean canBatchHudText(String text, boolean pages) {
      if (text == null || text.length() > (pages ? 512 : 128)) return false;
      for (int i = 0; i < text.length(); i++) {
         char ch = text.charAt(i);
         if (ch == '§') {
            if (++i == text.length() || "0123456789abcdeflor".indexOf(Character.toLowerCase(text.charAt(i))) < 0) return false;
         } else if (ch < ' ' || (ch >= ASCII_CHAR_LOOKUP.length || ASCII_CHAR_LOOKUP[ch] < 0)
            && (!pages || Character.isISOControl(ch) || Character.isSurrogate(ch))) {
            return false;
         }
      }
      return true;
   }

   private static boolean unshifted(WorldRenderer buffer) {
      return buffer.getXOffset() == 0 && buffer.getYOffset() == 0 && buffer.getZOffset() == 0;
   }

   final class HudBatch implements AutoCloseable {
      private final boolean vanilla;
      private final boolean pages;
      private WorldRenderer target;

      HudBatch() {
         this(false);
      }

      HudBatch(boolean vanilla) {
         this.vanilla = vanilla;
         this.pages = vanilla && !ShaderPipeline.shaderPackLoaded && nameTagAtlas() != null
            && GL.getCapabilities().OpenGL30 && GlStateManager.getActiveTextureUnit() == OpenGlHelper.defaultTexUnit
            && unshifted(Tessellator.getInstance().getWorldRenderer());
      }

      void draw(String text, int x, int y, int color, boolean shadow, boolean filter) {
         if (filter) text = filterText(text, false);
         if (RenderCounters.ENABLED && this.vanilla) RenderCounters.hudRows++;
         int layers = shadow ? TextListCache.FLAG_SHADOW : 0;
         if (ShaderPipeline.shaderPackLoaded || nameTagAtlas() == null || !canBatchHudText(text, this.pages)) {
            this.fallback(text, x, y, color, layers);
            return;
         }

         int flags = listFlags(layers, false) | (this.pages ? TextListCache.FLAG_HUD_ATLAS : 0);
         TextListCache.Entry row = listCache.get(text, x, y, color, flags, 1.0F, System.nanoTime());
         int[] vertices = row.hudVertices;
         if (this.pages && vertices == null) {
            vertices = this.buildRow(text, x, y, color, shadow);
            if (vertices == null) {
               this.fallback(text, x, y, color, layers);
               return;
            }
         }

         if (this.target == null) {
            enableAlpha();
            GlStateManager.getBlendState(oldBlendState);
            GlStateManager.enableBlend();
            GlStateManager.blendFunc(770, 771);
            if (!this.pages) bindTexture(locationFontTexture);
            this.target = Tessellator.getInstance().getWorldRenderer();
            this.target.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
         }
         int first = this.target.getVertexCount();
         if (vertices != null) {
            this.target.addVertexData(vertices);
         } else {
            this.renderRow(text, x, y, color, shadow, this.target);
         }
         if (row.hudVertices == null) listCache.captureHudRow(row, this.target, first);
      }

      private void fallback(String text, int x, int y, int color, int layers) {
         if (RenderCounters.ENABLED && this.vanilla) RenderCounters.hudFallbacks++;
         close();
         drawPreparedString(text, x, y, color, layers, false, 1.0F);
      }

      private void renderRow(String text, int x, int y, int color, boolean shadow, WorldRenderer output) {
         resetStyles();
         if (shadow) renderStringShadow(text, x + 1, y + 1, color, output, false);
         renderStringForeground(text, x, y, color, output, false);
      }

      private int[] buildRow(String text, int x, int y, int color, boolean shadow) {
         if (hudAtlas == null) hudAtlas = new HudGlyphAtlas();
         WorldRenderer output = hudAtlas.scratch;
         output.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
         nameTagTarget = output;
         try {
            this.renderRow(text, x, y, color, shadow, output);
            return hudAtlas.pack(FontRenderer.this, output.getVertexState().getRawBuffer());
         } finally {
            nameTagTarget = null;
            output.finishDrawing();
            output.reset();
         }
      }

      @Override
      public void close() {
         if (this.target != null) {
            try {
               if (this.pages) hudAtlas.bind();
               Tessellator.getInstance().draw();
               if (RenderCounters.ENABLED && this.vanilla) RenderCounters.hudDraws++;
            } finally {
               this.target = null;
               if (this.pages) bindTexture(locationFontTexture);
               GlStateManager.setBlendState(oldBlendState);
            }
         }
      }
   }

   public int drawStringInternal(String str, float f, float f2, int n, boolean flag, boolean flag2, boolean flag3, boolean flag4, float f3) {
      String text = flag2 ? this.filterText(str, !flag3) : str;
      return this.drawPreparedString(text, f, f2, n, flag ? TextListCache.FLAG_SHADOW : 0, flag4, f3);
   }

   public void drawNameLayer(String text, float x, float y, int color) {
      this.drawPreparedString(text, x, y, color, 0, false, 1.0F);
   }

   public ResourceLocation nameTagAtlas() {
      return this.stockAtlas && getClass() == FontRenderer.class && this.activePage == -1
         && (this.listFlags(0, false) & (TextListCache.FLAG_UNICODE | TextListCache.FLAG_BIDI | TextListCache.FLAG_STRIP_COLORS)) == 0
         ? this.locationFontTexture : null;
   }

   private void nameTagVertex(float x, float y, int page, float u, float v) {
      this.nameTagTarget.pos(x, y, page + 1).tex(u / 256.0F, v / 256.0F).color(this.red, this.green, this.blue, this.alpha).endVertex();
   }

   public void bindNameTagPage(int page) {
      this.bindTexture(page == 0 ? this.locationFontTexture : this.getUnicodePageLocation(page - 1));
   }

   public int[] buildNameTag(String text, int x, WorldRenderer target) {
      if (this.nameTagAtlas() == null || ShaderPipeline.shaderPackLoaded || !NameTagMesh.accepts(text, true)) {
         return null;
      }
      this.resetStyles();
      target.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
      this.nameTagTarget = target;
      try {
         this.renderStringForeground(text, x, 0, 0x20FFFFFF, target, false);
         return target.getVertexState().getRawBuffer();
      } finally {
         this.nameTagTarget = null;
         target.finishDrawing();
         target.reset();
      }
   }

   /** Both adjacent layers share the same filtered text, transform and atlas. */
   public void drawNameTag(String text, int x, int y) {
      this.drawPreparedString(text, x, y, 0x20FFFFFF, TextListCache.FLAG_NAME_TAG, false, 1.0F);
   }

   private int drawPreparedString(String str, float x, float y, int color, int layers, boolean keepColorCodes, float shadowOffset) {
      this.enableAlpha();
      // Glyph textures are alpha atlases. HUD code such as the F3 debug background
      // rectangles can leave blending disabled, so always set the blend state here.
      GlStateManager.getBlendState(this.oldBlendState);
      try {
         GlStateManager.enableBlend();
         GlStateManager.blendFunc(770, 771);
         this.resetStyles();
         this.bindTexture(this.locationFontTexture);

         TextListCache.Entry cached = null;
         if (str != null && !ShaderPipeline.shaderPackLoaded) {
            int flags = this.listFlags(layers, keepColorCodes);
            if (layers == TextListCache.FLAG_SHADOW && this.stockAtlas && getClass() == FontRenderer.class
               && !this.unicodeFlag && !this.bidiFlag
               && x == (int)x && y == (int)y && shadowOffset == 1.0F && NameTagMesh.accepts(str)) {
               flags |= TextListCache.FLAG_LOCAL_TEXT;
            }
            cached = this.listCache.get(str, x, y, color, flags, shadowOffset, System.nanoTime());
            if (cached.list != 0 || cached.mesh != null) {
               return this.replay(cached, layers, x, y);
            }
         }

         this.listDynamic = false;
         Tessellator instance = Tessellator.getInstance();
         WorldRenderer worldRenderer = instance.getWorldRenderer();
         worldRenderer.begin(7, DefaultVertexFormats.POSITION_TEX_COLOR);
         boolean bufferName = false;
         int recordList = 0;
         int result;
         boolean complete = false;
         try {
            // The first draw loads glyph textures; transient text never needs a list.
            if (cached != null && cached.requests > 1 && !cached.dynamic) {
               bufferName = this.listCache.beginName(cached);
               if (!bufferName) {
                  recordList = GL11.glGenLists(1);
               }
               if (recordList != 0) {
                  GL11.glNewList(recordList, GL11.GL_COMPILE_AND_EXECUTE);
                  GlStateManager.resetColor();
               }
            }

            if (layers == TextListCache.FLAG_SHADOW) {
               result = this.renderStringShadow(str, x + shadowOffset, y + shadowOffset, color, worldRenderer, keepColorCodes);
               result = Math.max(result, this.renderStringForeground(str, x, y, color, worldRenderer, keepColorCodes));
            } else {
               result = this.renderStringForeground(str, x, y, color, worldRenderer, keepColorCodes);
            }

            if (bufferName) {
               this.listCache.captureLayer(worldRenderer);
            }
            int layerVertices = cached != null && cached.reusableName && !worldRenderer.isMultiTexture() ? worldRenderer.getVertexCount() : 0;
            instance.draw();
            if (layers == TextListCache.FLAG_NAME_TAG) {
               GlStateManager.enableDepth();
               GlStateManager.depthMask(true);
               worldRenderer.begin(7, DefaultVertexFormats.POSITION_TEX_COLOR);
               if (layerVertices != 0) {
                  NameTagMesh.reuseOpaqueLayer(worldRenderer, layerVertices);
                  this.alpha = 1.0F;
               } else {
                  this.resetStyles();
                  result = this.renderStringForeground(str, x, y, -1, worldRenderer, false);
               }
               if (bufferName) {
                  this.listCache.captureLayer(worldRenderer);
               }
               instance.draw();
            }
            complete = true;
         } finally {
            if (recordList != 0) {
               GL11.glEndList();
               if (!complete || this.listDynamic) {
                  GL11.glDeleteLists(recordList, 1);
               }
            }

            if (worldRenderer.isDrawing()) {
               worldRenderer.finishDrawing();
               worldRenderer.reset();
            }
         }

         if (cached != null) {
            if (this.listDynamic) {
               cached.dynamic = true;
            } else if (recordList != 0 || bufferName && this.listCache.finishName(cached)) {
               cached.originX = x;
               cached.originY = y;
               cached.list = recordList;
               this.saveState(cached, result);
            }
         }
         return result;
      } finally {
         GlStateManager.setBlendState(this.oldBlendState);
      }
   }

   private int replay(TextListCache.Entry cached, int layers, float x, float y) {
      float dx = cached.local ? x - cached.originX : 0.0F;
      float dy = cached.local ? y - cached.originY : 0.0F;
      boolean move = dx != 0 || dy != 0;
      GL11.glPushAttrib(GL11.GL_CURRENT_BIT);
      if (move) {
         GlStateManager.pushMatrix();
      }
      try {
         if (move) {
            GlStateManager.translate(dx, dy, 0.0F);
         }
         if (cached.mesh != null) {
            cached.mesh.draw();
         } else {
            GL11.glCallList(cached.list);
         }
      } finally {
         if (move) {
            GlStateManager.popMatrix();
         }
         GL11.glPopAttrib();
         GlStateManager.resetColor();
      }
      if (cached.list != 0 && layers == TextListCache.FLAG_NAME_TAG) {
         // List replay bypasses the state manager's mirror of the second layer.
         GlStateManager.enableDepth();
         GlStateManager.depthMask(true);
      }
      this.posX = cached.posX + dx;
      this.posY = cached.posY + dy;
      this.red = cached.red;
      this.green = cached.green;
      this.blue = cached.blue;
      this.alpha = cached.alpha;
      this.textColor = cached.textColor;
      this.randomStyle = cached.randomStyle;
      this.boldStyle = cached.boldStyle;
      this.italicStyle = cached.italicStyle;
      this.underlineStyle = cached.underlineStyle;
      this.strikethroughStyle = cached.strikethroughStyle;
      return cached.result + (int)dx;
   }

   private void saveState(TextListCache.Entry cached, int result) {
      cached.result = result;
      cached.posX = this.posX;
      cached.posY = this.posY;
      cached.red = this.red;
      cached.green = this.green;
      cached.blue = this.blue;
      cached.alpha = this.alpha;
      cached.textColor = this.textColor;
      cached.randomStyle = this.randomStyle;
      cached.boldStyle = this.boldStyle;
      cached.italicStyle = this.italicStyle;
      cached.underlineStyle = this.underlineStyle;
      cached.strikethroughStyle = this.strikethroughStyle;
   }

   /** Everything besides the arguments of a draw that decides its GL commands. */
   private int listFlags(int flags, boolean keepColorCodes) {
      if (!keepColorCodes
         && ClientManagers.moduleManager.antiStrike.isToggled()
         && ClientManagers.moduleManager.antiStrike.removeColorCodes.getValue()
         && Minecraft.getMinecraft().thePlayer != null) {
         flags |= TextListCache.FLAG_STRIP_COLORS;
      }

      if (this.unicodeFlag) {
         flags |= TextListCache.FLAG_UNICODE;
      }

      if (this.bidiFlag) {
         flags |= TextListCache.FLAG_BIDI;
      }

      if (VideoSettings.current().ofCustomColors) {
         flags |= TextListCache.FLAG_CUSTOM_COLORS;
      }

      return flags;
   }

   public boolean getUnicodeFlag() {
      return this.unicodeFlag;
   }

   public int drawStringNoColorFilter(String str, int n, int n2, int n3) {
      return this.drawStringInternal(str, (float)n, (float)n2, n3, false, true, true, true, 1.0F);
   }

   private static boolean isFormatSpecial(char ch) {
      return ch >= 'k' && ch <= 'o' || ch >= 'K' && ch <= 'O' || ch == 'r' || ch == 'R';
   }

   public double getStringWidthFloat(String str) {
      if (str == null) {
         return 0.0;
      }

      return RenderDevice.isMinecraftThread() ? this.widths.get(str) : this.measureStringWidth(str);
   }

   private double measureStringWidth(String str) {
      float f = 0.0F;
      boolean flag = false;

      for (int i = 0; i < str.length(); i++) {
         char ch = str.charAt(i);
         float charWidthFloat = this.getCharWidthFloat(ch);
         if (charWidthFloat < 0.0F && i < str.length() - 1) {
            ch = str.charAt(++i);
            if (ch == 'l' || ch == 'L') {
               flag = true;
            } else if (ch == 'r' || ch == 'R') {
               flag = false;
            }

            charWidthFloat = 0.0F;
         }

         f += charWidthFloat;
         if (flag && charWidthFloat > 0.0F) {
            f += this.unicodeFlag ? 0.5F : this.offsetBold;
         }
      }

      return (double)f;
   }

   private int renderStringShadow(String str, float f, float f2, int n, WorldRenderer worldRenderer, boolean flag) {
      if (str == null) {
         return 0;
      } else {
         if (this.bidiFlag) {
            str = this.bidiReorder(str);
         }

         if ((n & -67108864) == 0) {
            n |= -16777216;
         }

         n = (n & 16579836) >> 2 | n & 0xFF000000;
         this.red = (float)(n >> 16 & 0xFF) / 255.0F;
         this.green = (float)(n >> 8 & 0xFF) / 255.0F;
         this.blue = (float)(n & 0xFF) / 255.0F;
         this.alpha = (float)(n >> 24 & 0xFF) / 255.0F;
         this.setColor(this.red, this.green, this.blue, this.alpha);
         this.posX = f;
         this.posY = f2;
         this.renderStringAtPos(str, worldRenderer, true, flag);
         return (int)this.posX;
      }
   }

   public int drawStringWithOptions(String str, float f, float f2, int n, boolean flag, boolean flag2) {
      return this.drawStringInternal(str, f, f2, n, flag, true, true, flag2, 1.0F);
   }

   private ResourceLocation getUnicodePageLocation(int n) {
      if (unicodePageLocations[n] == null) {
         unicodePageLocations[n] = new ResourceLocation(String.format("textures/font/unicode_page_%02x.png", n));
         unicodePageLocations[n] = FontUtils.getHdFontLocation(unicodePageLocations[n]);
      }

      return unicodePageLocations[n];
   }

   @Override
   public int drawString2(String str, float f, float f2, int n) {
      return this.drawStringInternal(str, f, f2, n, false, true, true, false, 1.0F);
   }

   public void drawSplitString(String str, int n, int n2, int n3, int n4) {
      if (this.blend) {
         GlStateManager.getBlendState(this.oldBlendState);
         GlStateManager.enableBlend();
         GlStateManager.blendFunc(770, 771);
      }

      this.resetStyles();
      this.textColor = n4;
      str = this.trimStringNewline(str);
      this.renderSplitString(str, n, n2, n3, false);
      if (this.blend) {
         GlStateManager.setBlendState(this.oldBlendState);
      }
   }

   public FontRenderer(GameSettings gameSettings, ResourceLocation location, TextureManager textureManager, boolean flag) {
      this.locationFontTextureBase = location;
      this.locationFontTexture = location;
      this.renderEngine = textureManager;
      this.unicodeFlag = flag;
      this.locationFontTexture = FontUtils.getHdFontLocation(this.locationFontTextureBase);
      this.bindTexture(this.locationFontTexture);

      for (int i = 0; i < 32; i++) {
         int n = (i >> 3 & 1) * 85;
         int n2 = (i >> 2 & 1) * 170 + n;
         int n3 = (i >> 1 & 1) * 170 + n;
         int n4 = (i >> 0 & 1) * 170 + n;
         if (i == 6) {
            n2 += 85;
         }

         if (gameSettings.anaglyph) {
            int n5 = (n2 * 30 + n3 * 59 + n4 * 11) / 100;
            int n6 = (n2 * 30 + n3 * 70) / 100;
            int n7 = (n2 * 30 + n4 * 70) / 100;
            n2 = n5;
            n3 = n6;
            n4 = n7;
         }

         if (i >= 16) {
            n2 /= 4;
            n3 /= 4;
            n4 /= 4;
         }

         this.colorCode[i] = (n2 & 0xFF) << 16 | (n3 & 0xFF) << 8 | n4 & 0xFF;
      }

      this.readGlyphSizes();
   }

   public List listFormattedStringToWidth(String str, int n) {
      return Arrays.asList(this.wrapFormattedStringToWidth(str, n).split("\n"));
   }

   public void clearFilterPatterns() {
      this.widths.clear();
      this.serverIpPattern = null;
      this.customDomainPattern = null;
      this.altDomainPattern = null;
      this.playerNamePattern = null;
      this.altPlayerNamePattern = null;
   }

   public int drawStringExtended(String str, float f, float f2, int n, boolean flag, boolean flag2, boolean flag3, boolean flag4) {
      return this.drawStringInternal(str, f, f2, n, flag, flag2, flag3, flag4, 1.0F);
   }

   private String trimStringNewline(String str) {
      while (str != null && str.endsWith("\n")) {
         str = str.substring(0, str.length() - 1);
      }

      return str;
   }

   public String trimStringToWidth(String str, int n) {
      return this.trimStringToWidth(str, n, false);
   }

   public int splitStringWidth(String str, int n) {
      return this.FONT_HEIGHT * this.listFormattedStringToWidth(str, n).size();
   }

   private float renderChar(char ch, boolean flag, WorldRenderer worldRenderer, int n) {
      if (ch != ' ' && ch != 160) {
         return n != -1 && !this.unicodeFlag ? this.renderDefaultChar(n, flag, worldRenderer) : this.renderUnicodeChar(ch, flag);
      } else {
         return !this.unicodeFlag ? this.charWidth[ch] : 4.0F;
      }
   }

   private String bidiReorder(String str) {
      try {
         Bidi bidi = new Bidi(new ArabicShaping(8).shape(str), 127);
         bidi.setReorderingMode(0);
         return bidi.writeReordered(2);
      } catch (ArabicShapingException e) {
         return str;
      }
   }

   private void loadGlyphTexture(int n) {
      this.bindTexture(this.getUnicodePageLocation(n));
   }

}
