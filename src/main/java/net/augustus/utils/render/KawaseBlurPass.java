package net.augustus.utils.render;

import net.augustus.utils.shader.ShaderProgram;
import net.augustus.utils.interfaces.MC;
import net.minecraft.client.shader.Framebuffer;
import org.lwjgl.opengl.GL11;

public class KawaseBlurPass implements BlurPass, MC {
   private static final Kernel[] PRESETS = {
      new Kernel(1, 1.25F), new Kernel(1, 2.25F), new Kernel(2, 2.0F), new Kernel(2, 3.0F),
      new Kernel(2, 4.25F), new Kernel(3, 2.5F), new Kernel(3, 3.25F), new Kernel(3, 4.25F),
      new Kernel(3, 5.5F), new Kernel(4, 3.25F), new Kernel(4, 4.0F), new Kernel(4, 5.0F),
      new Kernel(4, 6.0F), new Kernel(4, 7.25F), new Kernel(4, 8.25F), new Kernel(5, 4.5F),
      new Kernel(5, 5.25F), new Kernel(5, 6.25F), new Kernel(5, 7.25F), new Kernel(5, 8.5F)
   };

   private final Framebuffer pongFramebuffer;
   private final Framebuffer pingFramebuffer;
   private final ShaderProgram upsampleShader;
   private final ShaderProgram downsampleShader;

   private static final class Kernel {
      final float offset;
      final int[] border;

      Kernel(int levels, float offset) {
         this.offset = offset;
         this.border = new int[2 * levels];
         for (int i = this.border.length - 1; i > 0; i--) {
            float step = this.step(i);
            float reach = step > 1.0F ? offset : 0.5F * offset;
            this.border[i - 1] = (int)Math.ceil((this.border[i] + reach + 1.0F) / step);
         }
      }

      float step(int i) {
         return i < this.border.length / 2 ? 0.5F : 2.0F;
      }
   }

   public KawaseBlurPass(ShaderProgram upsampleShader, ShaderProgram downsampleShader) {
      this.pingFramebuffer = new ResizableFramebuffer(mc.displayWidth, mc.displayHeight, true);
      this.pongFramebuffer = new ResizableFramebuffer(mc.displayWidth, mc.displayHeight, true);
      this.upsampleShader = upsampleShader;
      this.downsampleShader = downsampleShader;
   }

   @Override
   public void applyMaskedBlur(Framebuffer source, Framebuffer destination, Framebuffer mask, int radius) {
      this.applyBlur(source, destination, mask, radius);
   }

   @Override
   public Framebuffer applyBlurToFramebuffer(Framebuffer source, int radius) {
      return this.applyBlur(source, source, null, radius);
   }

   private Framebuffer applyBlur(Framebuffer source, Framebuffer destination, Framebuffer mask, int radius) {
      Kernel kernel = PRESETS[Math.min(radius, PRESETS.length) - 1];
      Framebuffer input = source;
      float scale = 1.0F;
      boolean clip = !GL11.glIsEnabled(GL11.GL_SCISSOR_TEST);
      if (clip) {
         GL11.glPushAttrib(GL11.GL_SCISSOR_BIT);
         GL11.glEnable(GL11.GL_SCISSOR_TEST);
      }

      try {
         for (int i = 0; i < kernel.border.length; i++) {
            float step = kernel.step(i);
            scale *= step;
            if (clip) {
               int width = (int)Math.ceil(source.framebufferTextureWidth * scale) + kernel.border[i];
               int height = (int)Math.ceil(source.framebufferTextureHeight * scale) + kernel.border[i];
               GL11.glScissor(0, 0, width, height);
            }
            boolean composite = mask != null && i == kernel.border.length - 1;
            Framebuffer output = composite ? destination : ((i & 1) == 0 ? this.pingFramebuffer : this.pongFramebuffer);
            this.renderSamplePass(kernel.offset, scale, step, output, input, composite ? mask : null);
            input = output;
         }
         return input;
      } finally {
         if (clip) {
            GL11.glPopAttrib();
         }
      }
   }

   private void renderSamplePass(float offset, float scale, float step, Framebuffer output, Framebuffer input, Framebuffer mask) {
      output.bindFramebuffer(true);
      ShaderProgram shader = step > 1.0F ? this.upsampleShader : this.downsampleShader;
      shader.bind();
      shader.setUniform1f("offset", offset);
      shader.bindTextureUniform("tex", input);
      if (step > 1.0F) {
         shader.setUniform1i("masked", mask == null ? 0 : 1);
         if (mask != null) {
            shader.bindTextureUniform("mask", mask);
         }
      }

      float width = input.framebufferTextureWidth;
      float height = input.framebufferTextureHeight;
      shader.setUniform2f("resolution", width * step, height * step);
      shader.drawQuad(0.0F, scale == 1.0F ? height : height - height * scale, width * scale, 0.0F);
      shader.unbind();
   }
}
