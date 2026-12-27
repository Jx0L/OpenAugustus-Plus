package net.augustus.utils.render;

import net.augustus.ClientManagers;
import net.augustus.render.FramebufferStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.shader.ShaderPipeline;
import net.minecraft.client.shader.Framebuffer;
import org.lwjgl.opengl.Display;
import org.lwjgl.opengl.GL11;

public class BlurShaderRenderer {
   private final GlStateSaver glStateSaver;
   private final Minecraft mc;
   private final Framebuffer guiMaskFramebuffer;
   private final Framebuffer hudMaskFramebuffer;
   // True once something may have been drawn into the mask since its last clear.
   private boolean guiMaskDirty;
   private boolean hudMaskDirty;

   public BlurShaderRenderer() {
       super();
      this.glStateSaver = GlStateSaver.create();
      this.mc = Minecraft.getMinecraft();
      this.guiMaskFramebuffer = new ResizableFramebuffer(this.mc.displayWidth, this.mc.displayHeight, true);
      this.hudMaskFramebuffer = new ResizableFramebuffer(this.mc.displayWidth, this.mc.displayHeight, true);
   }

   public void endMaskCapture() {
      if (ShaderPipeline.shaderPackLoaded) {
         FramebufferStack.popFramebuffer();
      } else {
         this.mc.getFramebuffer().bindFramebuffer(Minecraft.isRunningOnMac);
      }
   }

   public void beginMaskCapture(boolean flag, boolean flag2) {
      if (ShaderPipeline.shaderPackLoaded) {
         FramebufferStack.pushFramebuffer();
      }

      if (flag2) {
         BlurShadowManager.bindMask(this.guiMaskFramebuffer, flag, !this.guiMaskDirty);
         this.guiMaskDirty = true;
      } else {
         BlurShadowManager.bindMask(this.hudMaskFramebuffer, flag, !this.hudMaskDirty);
         this.hudMaskDirty = true;
      }
   }

   public void renderBlurPass(boolean flag, int n) {
      if (Display.isActive()) {
         Framebuffer framebuffer = flag ? this.guiMaskFramebuffer : this.hudMaskFramebuffer;
         boolean selected = flag ? this.guiMaskDirty : this.hudMaskDirty;
         this.guiMaskDirty = false;
         this.hudMaskDirty = false;
         if (!selected) {
            GlStateManager.setActiveTexture(33984);
            GlStateManager.viewport(0, 0, this.hudMaskFramebuffer.framebufferWidth, this.hudMaskFramebuffer.framebufferHeight);
            this.mc.getFramebuffer().bindFramebuffer(Minecraft.isRunningOnMac);
            return;
         }

         BlurMode blurMode = BlurMode.fromName(ClientManagers.moduleManager.blur.modesNew.getSelectedValue());
         Framebuffer target = this.mc.getFramebuffer();
         Framebuffer source = this.mc.getWorldFramebuffer();
         GL11.glPushMatrix();
         this.glStateSaver.setCull(false);
         this.glStateSaver.setTexture2D(true);
         this.glStateSaver.setBlend(false);
         blurMode.applyMaskedBlur(source, target, framebuffer, n);

         this.glStateSaver.restoreCull();
         this.glStateSaver.restoreTexture2D();
         this.glStateSaver.restoreBlend();
         GL11.glPopMatrix();
      }
   }




}
