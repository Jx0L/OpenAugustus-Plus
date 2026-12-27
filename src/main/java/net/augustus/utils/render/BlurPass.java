package net.augustus.utils.render;

import net.minecraft.client.shader.Framebuffer;

public interface BlurPass {
   void applyMaskedBlur(Framebuffer source, Framebuffer destination, Framebuffer mask, int n);

   default void applyMaskedBlur(Framebuffer framebuffer, Framebuffer framebuffer2, int n) {
      this.applyMaskedBlur(framebuffer, framebuffer, framebuffer2, n);
   }

   Framebuffer applyBlurToFramebuffer(Framebuffer framebuffer, int n);
}
