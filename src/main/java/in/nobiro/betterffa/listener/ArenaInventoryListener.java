package in.nobiro.betterffa.listener;

import in.nobiro.betterffa.BetterFFA;
import in.nobiro.betterffa.arena.ArenaManager;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerDropItemEvent;

public class ArenaInventoryListener implements Listener {
   private final BetterFFA plugin;

   public ArenaInventoryListener(BetterFFA plugin) {
      this.plugin = plugin;
   }

   @EventHandler(
      priority = EventPriority.HIGHEST,
      ignoreCancelled = true
   )
   public void onDrop(PlayerDropItemEvent e) {
      Player p = e.getPlayer();
      ArenaManager am = this.plugin.getArenaManager();
      if (am.isInArena(p)) {
         e.setCancelled(true);
      }
   }

   @EventHandler(
      priority = EventPriority.HIGHEST,
      ignoreCancelled = true
   )
   public void onInventoryClick(InventoryClickEvent e) {
      if (e.getWhoClicked() instanceof Player) {
         Player p = (Player)e.getWhoClicked();
         ArenaManager am = this.plugin.getArenaManager();
         if (am.isInArena(p)) {
            InventoryAction action = e.getAction();
            switch (action) {
               case DROP_ALL_CURSOR:
               case DROP_ONE_CURSOR:
               case DROP_ALL_SLOT:
               case DROP_ONE_SLOT:
                  e.setCancelled(true);
               default:
            }
         }
      }
   }
}
