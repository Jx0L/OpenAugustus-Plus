package net.augustus.modules.modes.speed;

import net.augustus.events.EventMotion;
import net.augustus.events.EventMoveEntity;
import net.augustus.events.EventMoveInput;
import net.augustus.modules.movement.Speed;
import net.augustus.utils.MoveUtil;

public class Matrix7SpeedMode extends SpeedMode {
   private static final double JUMP_MOTION = 0.419652;
   private static final double MIN_HORIZONTAL_SPEED_SQ = 0.04;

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
         mc.thePlayer.jump();
         mc.thePlayer.motionY = JUMP_MOTION;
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
}
