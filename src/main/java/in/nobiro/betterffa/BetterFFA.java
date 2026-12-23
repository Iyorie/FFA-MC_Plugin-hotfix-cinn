package in.nobiro.betterffa;

import in.nobiro.betterffa.arena.ArenaManager;
import in.nobiro.betterffa.arena.ArenaScoreboardManager;
import in.nobiro.betterffa.command.FFACommand;
import in.nobiro.betterffa.command.FFATabCompleter;
import in.nobiro.betterffa.config.Config;
import in.nobiro.betterffa.data.DataManager;
import in.nobiro.betterffa.kit.KitManager;
import in.nobiro.betterffa.listener.ArenaBlockListener;
import in.nobiro.betterffa.listener.ArenaCombatListener;
import in.nobiro.betterffa.listener.ArenaInventoryListener;
import in.nobiro.betterffa.listener.KitEditorListener;
import in.nobiro.betterffa.listener.PlayerArenaListener;
import in.nobiro.betterffa.listener.WandListener;
import in.nobiro.betterffa.metrics.bstats.bukkit.Metrics;
import in.nobiro.betterffa.util.Messages;
import org.bukkit.plugin.java.JavaPlugin;

public final class BetterFFA extends JavaPlugin {
   private Config configManager;
   private ArenaManager arenaManager;
   private ArenaScoreboardManager arenaScoreboardManager;
   private KitManager kitManager;
   private DataManager dataManager;
   private KitEditorListener kitEditorListener;
   private Metrics metrics;

   public void onEnable() {
      this.configManager = new Config(this);
      Messages.init(this.configManager);
      this.arenaManager = new ArenaManager(this);
      this.arenaScoreboardManager = new ArenaScoreboardManager(this);
      this.kitManager = new KitManager();
      this.dataManager = new DataManager(this);
      this.dataManager.load();
      if (this.configManager.isMetricsEnabled()) {
         this.metrics = new Metrics(this, 29974);
      }

      this.getCommand("ffa").setExecutor(new FFACommand(this));
      this.getCommand("ffa").setTabCompleter(new FFATabCompleter(this));
      this.kitEditorListener = new KitEditorListener(this);
      this.getServer().getPluginManager().registerEvents(new WandListener(this), this);
      this.getServer().getPluginManager().registerEvents(new ArenaBlockListener(this), this);
      this.getServer().getPluginManager().registerEvents(new ArenaInventoryListener(this), this);
      this.getServer().getPluginManager().registerEvents(new ArenaCombatListener(this), this);
      this.getServer().getPluginManager().registerEvents(new PlayerArenaListener(this), this);
      this.getServer().getPluginManager().registerEvents(this.kitEditorListener, this);
      this.arenaManager.startRestoreTask();
   }

   public void onDisable() {
      if (this.arenaManager != null) {
         this.arenaManager.stopRestoreTask();
      }

      if (this.dataManager != null) {
         this.dataManager.save();
      }

   }

   public Config getConfigManager() {
      return this.configManager;
   }

   public ArenaManager getArenaManager() {
      return this.arenaManager;
   }

   public ArenaScoreboardManager getArenaScoreboardManager() {
      return this.arenaScoreboardManager;
   }

   public KitManager getKitManager() {
      return this.kitManager;
   }

   public DataManager getDataManager() {
      return this.dataManager;
   }

   public KitEditorListener getKitEditorListener() {
      return this.kitEditorListener;
   }
}
