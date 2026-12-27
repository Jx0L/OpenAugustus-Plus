package net.augustus.font;

import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import java.awt.Font;
import java.awt.FontFormatException;
import java.io.File;
import java.io.IOException;

public class DynamicFontUtil extends CustomFontUtil {
   private File fontFile;
   private String resourcePath;
   private final Int2ObjectMap sizedFontCache;
   private final Int2ObjectMap scaledFontCache;
   private int currentFontSize;
   private Font rawFont;

   public DynamicFontUtil(String str, String str2, int n) {
       super(str, FontManager.loadFontResource(str2, n));
      this.sizedFontCache = new Int2ObjectOpenHashMap();
      this.scaledFontCache = new Int2ObjectOpenHashMap();
      this.currentFontSize = this.awtFont.getSize();
      this.resourcePath = str2;
      this.preloadFontSizes();
   }

   public DynamicFontUtil(String str, File file, int n, int n2) {
       super(str, FontManager.loadFontFile(file, n), n2);
      this.sizedFontCache = new Int2ObjectOpenHashMap();
      this.scaledFontCache = new Int2ObjectOpenHashMap();
      this.currentFontSize = this.awtFont.getSize();
      this.fontFile = file;
   }

   private void preloadFontSizes() {
      Font font = this.getRawFont();
      if (font != null) {
         for (int i = 16; i < 80; i++) {
            this.sizedFontCache.put(i, new UnicodeFontRenderer(FontManager.deriveFontSize(font, i)));
         }
      }
   }

   private Font getRawFont() {
      if (this.rawFont == null) {
         try {
            this.rawFont = this.fontFile != null ? FontManager.loadRawFontFile(this.fontFile) : FontManager.loadRawFontResource(this.resourcePath);
         } catch (FontFormatException | IOException e) {
            e.printStackTrace();
         }
      }

      return this.rawFont;
   }

   // Independent renderer for module-specific HUD text, cached per logical font size and explicit GUI scale factor.
   public UnicodeFontRenderer getSizedRenderer(int fontSize, int scaleFactor) {
      int factor = Math.max(1, scaleFactor);
      int key = fontSize * 1000 + factor;
      UnicodeFontRenderer renderer = (UnicodeFontRenderer)this.scaledFontCache.get(key);
      if (renderer != null) {
         return renderer;
      }

      Font font = this.getRawFont();
      if (font == null) {
         return null;
      }

      try {
         renderer = new UnicodeFontRenderer(FontManager.deriveFontSize(font, fontSize), (float)factor);
         this.scaledFontCache.put(key, renderer);
      } catch (Throwable throwable) {
         return null;
      }

      return renderer;
   }

   // Sizes are built lazily on the render thread (glyph pages are GL textures) and cached.
   public void setFontSize(int n) {
      if (n != this.currentFontSize) {
         UnicodeFontRenderer unicodeFontRenderer2 = (UnicodeFontRenderer)this.sizedFontCache.get(n);
         if (unicodeFontRenderer2 != null) {
            this.unicodeFontRenderer = unicodeFontRenderer2;
         } else {
            Font font = this.getRawFont() != null ? FontManager.deriveFontSize(this.rawFont, n) : null;
            if (font == null) {
               return;
            }

            if (this.scaleOverride == Integer.MAX_VALUE) {
               this.unicodeFontRenderer = new UnicodeFontRenderer(font);
            } else {
               this.unicodeFontRenderer = new UnicodeFontRenderer(font, (float)this.scaleOverride);
            }

            this.sizedFontCache.put(n, this.unicodeFontRenderer);
         }

         this.awtFont = this.unicodeFontRenderer.getAwtFont();
         String str = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqurstuvwxyz1234567890";
         this.fontHeight = (float)this.unicodeFontRenderer.getStringHeight(str);
         this.currentFontSize = this.awtFont.getSize();
      }
   }

   // Independent instance of the same font, so another module can size it without resizing this one.
   public DynamicFontUtil copy(int size) {
      if (this.fontFile != null) {
         return new DynamicFontUtil(this.getFontName(), this.fontFile, size, this.scaleOverride);
      }

      return this.scaleOverride == Integer.MAX_VALUE
         ? new DynamicFontUtil(this.getFontName(), this.resourcePath, size)
         : new DynamicFontUtil(this.getFontName(), this.resourcePath, size, this.scaleOverride);
   }

   public DynamicFontUtil(String str, String str2, int n, int n2) {
       super(str, FontManager.loadFontResource(str2, n), n2);
      this.sizedFontCache = new Int2ObjectOpenHashMap();
      this.scaledFontCache = new Int2ObjectOpenHashMap();
      this.currentFontSize = this.awtFont.getSize();
      this.resourcePath = str2;
   }

}
