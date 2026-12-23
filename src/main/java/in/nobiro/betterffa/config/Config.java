package in.nobiro.betterffa.config;

import in.nobiro.betterffa.BetterFFA;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;

public class Config {
   private final BetterFFA plugin;
   private FileConfiguration config;
   private int restorationIntervalMinutes;
   private boolean refreshKillKit;
   private Material wandItem;
   private boolean metricsEnabled;
   private int bstatsPluginId;
   private final Map<String, String> messages = new HashMap();
   private boolean resetTeleportPlayers = true;
   private int restoreBudgetMs = 15;
   private Set<String> removeEntities = new HashSet<>();
   private boolean tempBlocksEnabled = true;
   private int tempBlockSeconds = 20;
   private Set<Material> tempBlockMaterials = new HashSet<>();

   public Config(BetterFFA plugin) {
      this.plugin = plugin;
      this.reload();
   }

   public void reload() {
      this.plugin.saveDefaultConfig();
      this.plugin.reloadConfig();
      this.config = this.plugin.getConfig();
      this.restorationIntervalMinutes = this.config.getInt("restoration-interval-minutes", 10);
      this.refreshKillKit = this.config.getBoolean("refresh-kit-on-kill", true);
      String wandName = this.config.getString("wand-item", "STICK");

      try {
         this.wandItem = Material.valueOf(wandName);
      } catch (IllegalArgumentException var4) {
         this.wandItem = Material.STICK;
      }

      this.metricsEnabled = this.config.getBoolean("metrics.enabled", true);
      this.bstatsPluginId = this.config.getInt("metrics.bstats-plugin-id", 0);
      this.resetTeleportPlayers = this.config.getBoolean("reset.teleport-players", true);
      this.restoreBudgetMs = Math.max(1, Math.min(45, this.config.getInt("reset.restore-budget-ms", 15)));
      List<String> entityNames = this.config.contains("reset.remove-entities") ? this.config.getStringList("reset.remove-entities") : Arrays.asList("END_CRYSTAL", "TNT", "ITEM", "ARROW", "SPECTRAL_ARROW", "FALLING_BLOCK", "FIREBALL", "SMALL_FIREBALL");
      Set<String> entitySet = new HashSet<>();
      for (String name : entityNames) {
         if (name != null && !name.isBlank()) {
            entitySet.add(name.trim().toUpperCase(Locale.ROOT));
         }
      }
      this.removeEntities = entitySet;
      this.tempBlocksEnabled = this.config.getBoolean("temp-blocks.enabled", true);
      this.tempBlockSeconds = Math.max(1, this.config.getInt("temp-blocks.seconds", 20));
      List<String> materialNames = this.config.contains("temp-blocks.materials") ? this.config.getStringList("temp-blocks.materials") : Arrays.asList("COBWEB", "WATER", "LAVA", "FIRE");
      Set<Material> materialSet = new HashSet<>();
      for (String name : materialNames) {
         Material m = name == null ? null : Material.matchMaterial(name.trim());
         if (m != null) {
            materialSet.add(m);
         }
      }
      this.tempBlockMaterials = materialSet;
      this.messages.clear();
      if (this.config.contains("messages")) {
         for(String key : this.config.getConfigurationSection("messages").getKeys(false)) {
            this.messages.put(key, this.config.getString("messages." + key));
         }
      }

      this.messages.putIfAbsent("reset-manual-started", "<yellow>Resetting arena <white>{arena}</white>...</yellow>");
      this.messages.putIfAbsent("reset-already-running", "<red>Arena <white>{arena}</white> is already resetting or being snapshotted.</red>");
      this.messages.putIfAbsent("reset-cancelled", "<green>Reset of arena <white>{arena}</white> cancelled.</green>");
      this.messages.putIfAbsent("reset-not-running", "<red>No reset is running for arena <white>{arena}</white>.</red>");
      this.messages.putIfAbsent("reset-not-ready", "<red>Arena <white>{arena}</white> has no region or its world is not loaded.</red>");
      this.messages.putIfAbsent("info-header", "<gold>--- Arena <white>{arena}</white> ---</gold>");
      this.messages.putIfAbsent("info-line", "<gray>{label}: <white>{value}</white></gray>");
      this.messages.putIfAbsent("setup-option-set", "<green>Arena <white>{arena}</white> option <white>{option}</white> set to <white>{value}</white>{extra}.</green>");
      this.messages.putIfAbsent("setup-snapshot-started", "<yellow>Capturing snapshot for arena <white>{arena}</white>... this may take a moment.</yellow>");
      this.messages.putIfAbsent("kit-editor-open", "<yellow>Editing your layout for kit <white>{kit}</white>. The kit was temporarily given to you. Open your inventory, rearrange items, then close it to save. You cannot drop items while editing.</yellow>");
      this.messages.putIfAbsent("kit-editor-saved", "<green>Your layout for kit <white>{kit}</white> was saved. Your previous inventory has been restored.</green>");
      this.messages.putIfAbsent("arena-kill", "<gray><white>{victim}</white> was slain by <white>{killer}</white>.</gray>");
      this.messages.putIfAbsent("arena-death", "<gray><white>{victim}</white> died.</gray>");
      this.messages.putIfAbsent("arena-reset-countdown", "<yellow>Arena resets in <white>{seconds}</white>s.</yellow>");
      this.messages.putIfAbsent("arena-reset-now", "<yellow>Arena is resetting now.</yellow>");
   }

   public boolean isResetTeleportPlayers() {
      return this.resetTeleportPlayers;
   }

   public int getRestoreBudgetMs() {
      return this.restoreBudgetMs;
   }

   public Set<String> getRemoveEntities() {
      return this.removeEntities;
   }

   public boolean isTempBlocksEnabled() {
      return this.tempBlocksEnabled;
   }

   public int getTempBlockSeconds() {
      return this.tempBlockSeconds;
   }

   public Set<Material> getTempBlockMaterials() {
      return this.tempBlockMaterials;
   }

   public int getRestorationIntervalMinutes() {
      return this.restorationIntervalMinutes;
   }

   public boolean isRefreshKillKit() {
      return this.refreshKillKit;
   }

   public Material getWandItem() {
      return this.wandItem;
   }

   public boolean isMetricsEnabled() {
      return this.metricsEnabled;
   }

   public int getBstatsPluginId() {
      return this.bstatsPluginId;
   }

   public String getMessage(String key) {
      return (String)this.messages.getOrDefault(key, "<red>Unknown message: " + key + "</red>");
   }

   public String getMessage(String key, Map<String, String> placeholders) {
      String msg = this.getMessage(key);
      if (placeholders != null) {
         for(Map.Entry<String, String> e : placeholders.entrySet()) {
            msg = msg.replace("{" + (String)e.getKey() + "}", (CharSequence)e.getValue());
         }
      }

      return msg;
   }
}
