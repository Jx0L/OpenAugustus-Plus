package net.augustus.ui.notifications;

import java.awt.Color;

public enum NotificationLevel {
   INFO(Color.GREEN),
   WARNING(Color.YELLOW),
   ERROR(Color.RED),
   ENABLED(new Color(0x4DAC68)),
   DISABLED(new Color(0xFC4130));

private final Color color;

   public Color getColor() {
      return this.color;
   }




   private NotificationLevel(Color color2) {
      this.color = color2;
   }


}
