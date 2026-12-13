package net.augustus.modules.modes.speed;

import net.augustus.events.EventMotion;
import net.augustus.events.EventMove;
import net.augustus.events.EventMoveEntity;
import net.augustus.events.EventMoveInput;
import net.augustus.modules.movement.Speed;
import net.augustus.utils.MoveUtil;

public class Matrix7SpeedMode extends SpeedMode {
   private static final double JUMP_MOTION = 0.417;
   private static final double MIN_HORIZONTAL_SPEED_SQ = 0.04;

   /** True only while the mode is performing its own auto hop, so the manual space jump can be told apart. */
   private boolean autoJumping;

   public Matrix7SpeedMode(String str, Speed speed) {
      super(str, speed);
   }

   @Override
   public void onEnable() {
   }

   @Override
   public void onDisable() {
   }

   @Override
   public void onPreUpdate() {
      if (!MoveUtil.isMoving()) {
         return;
      }

      if (mc.thePlayer.onGround) {
         this.autoJumping = true;

         try {
            mc.thePlayer.jump();
         } finally {
            this.autoJumping = false;
         }

         mc.thePlayer.motionY = JUMP_MOTION;
         mc.thePlayer.isAirBorne = true;
         MoveUtil.strafe();
      } else {
         double horizontalSpeedSq = mc.thePlayer.motionX * mc.thePlayer.motionX + mc.thePlayer.motionZ * mc.thePlayer.motionZ;
         if (horizontalSpeedSq < MIN_HORIZONTAL_SPEED_SQ) {
            MoveUtil.strafe();
         }
      }
   }

   @Override
   public void onPostUpdate() {
   }

   @Override
   public void onMotion(EventMotion event) {
   }

   @Override
   public void onMoveEntity(EventMoveEntity event) {
   }

   @Override
   public void onPreMoveInput(EventMoveInput event) {
   }

   @Override
   public void onJumpMove(EventMove event) {
      // The mode's own hop keeps its normal behaviour.
      if (this.autoJumping) {
         return;
      }

      // Only the space-driven jump is neutralised; jumps issued by other modules
      // (Step, Scaffold, LongJump, ...) keep working normally.
      if (!mc.thePlayer.jumping) {
         return;
      }

      // Manual space jump while Matrix7 is active: keep the jump height, but drop the vanilla
      // sprint jump boost (the extra 0.2 motion applied along the jump yaw), so pressing space
      // no longer stacks extra horizontal movement on top of the speed.
      event.cancel();
      if (mc.thePlayer.onGround) {
         mc.thePlayer.motionY = JUMP_MOTION;
         mc.thePlayer.isAirBorne = true;
      }
   }
}
