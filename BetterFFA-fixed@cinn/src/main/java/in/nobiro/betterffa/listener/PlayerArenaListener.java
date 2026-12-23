package in.nobiro.betterffa.listener;

import in.nobiro.betterffa.BetterFFA;
import in.nobiro.betterffa.arena.Arena;
import in.nobiro.betterffa.arena.ArenaManager;
import in.nobiro.betterffa.data.DataManager;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;

public class PlayerArenaListener implements Listener {
   private final BetterFFA plugin;

   public PlayerArenaListener(BetterFFA plugin) {
      this.plugin = plugin;
   }

   @EventHandler(
      priority = EventPriority.MONITOR
   )
   public void onQuit(PlayerQuitEvent e) {
      Player p = e.getPlayer();
      ArenaManager am = this.plugin.getArenaManager();
      if (am.isInArena(p)) {
         this.plugin.getDataManager().getSpawnOnNextJoin().add(p.getUniqueId());
         this.plugin.getArenaScoreboardManager().hide(p);
         this.clearKitInventory(p);
         am.setPlayerArena(p, (Arena)null);
         this.plugin.getDataManager().save();
      }

   }

   @EventHandler(
      priority = EventPriority.NORMAL
   )
   public void onJoin(PlayerJoinEvent e) {
      Player p = e.getPlayer();
      Set<UUID> spawnOnNextJoin = this.plugin.getDataManager().getSpawnOnNextJoin();
      if (spawnOnNextJoin.remove(p.getUniqueId())) {
         this.plugin.getDataManager().save();
         DataManager dm = this.plugin.getDataManager();
         Location spawn = dm.getMainSpawn();
         if (spawn != null && spawn.getWorld() != null) {
            p.teleport(spawn);
         }

      }
   }

   @EventHandler(
      priority = EventPriority.MONITOR
   )
   public void onWorldChange(PlayerChangedWorldEvent e) {
      Player p = e.getPlayer();
      ArenaManager am = this.plugin.getArenaManager();
      Arena arena = am.getPlayerArena(p);
      if (arena != null) {
         World arenaWorld = arena.getWorld();
         if (arenaWorld == null) {
            this.plugin.getArenaScoreboardManager().hide(p);
            am.setPlayerArena(p, (Arena)null);
            this.clearKitInventory(p);
         } else {
            if (!arenaWorld.getName().equals(p.getWorld().getName())) {
               this.plugin.getArenaScoreboardManager().hide(p);
               am.setPlayerArena(p, (Arena)null);
               this.clearKitInventory(p);
            }

         }
      }
   }

   private void clearKitInventory(Player p) {
      if (p != null) {
         p.getInventory().clear();
         p.getInventory().setArmorContents(new ItemStack[4]);
         p.getInventory().setItemInOffHand((ItemStack)null);
         p.updateInventory();
      }
   }
}
