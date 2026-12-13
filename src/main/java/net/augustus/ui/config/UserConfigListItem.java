package net.augustus.ui.config;



import net.augustus.Augustus;
import net.augustus.config.ConfigManager;
import net.augustus.config.ModuleConfigStorage;
public class UserConfigListItem extends AbstractConfigListItem {
   private boolean localFileExists;
   private final String subDirectory;

   public UserConfigListItem(String str, String str2, String str3, String str4, boolean flag, boolean flag3) {
      this(str, str2, str3, str4, flag, flag3, "configs");
   }

   public UserConfigListItem(String str, String str2, String str3, String str4, boolean flag, boolean flag3, String subDirectory) {
       super(str, str2, str3, str4, flag3);
      this.localFileExists = flag;
      this.subDirectory = subDirectory;
   }

   @Override
   public void loadConfig() {
      Augustus.getInstance().getConfigManager().snapshotAll();
      if (this.localFileExists) {
         Augustus.getInstance().getConfigManager().moduleConfigStorage.loadConfig(this.getConfigName(), this.subDirectory);
      } else {
      }
   }

   public boolean isLocalFileExists() {
      return this.localFileExists;
   }

   public String getSubDirectory() {
      return this.subDirectory;
   }

}
