package net.augustus.ui.config;

import java.io.File;
import java.util.function.Predicate;

public class FolderListItem extends AbstractConfigListItem {
   private final Runnable toggleAction;
   private final Predicate<String> expandedCheck;

   public FolderListItem(String name, Runnable toggleAction, Predicate<String> expandedCheck) {
      super(name, "", "", "", false);
      this.toggleAction = toggleAction;
      this.expandedCheck = expandedCheck;
   }

   public String getFolderPath() {
      return this.getParentFolder().isEmpty() ? this.getConfigName() : this.getParentFolder() + File.separator + this.getConfigName();
   }

   public boolean isExpanded() {
      return this.expandedCheck.test(this.getFolderPath());
   }

   @Override
   public void loadConfig() {
      this.toggleAction.run();
   }

   @Override
   public boolean isFolder() {
      return true;
   }

   @Override
   public String getDisplayName() {
      return (this.isExpanded() ? "[-] " : "[+] ") + this.getConfigName();
   }
}
