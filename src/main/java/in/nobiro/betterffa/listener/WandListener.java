package in.nobiro.betterffa.listener;

import in.nobiro.betterffa.BetterFFA;
import in.nobiro.betterffa.util.Messages;
import in.nobiro.betterffa.wand.WandSelection;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;

public class WandListener implements Listener {
   private final BetterFFA plugin;

   public WandListener(BetterFFA plugin) {
      this.plugin = plugin;
   }

   @EventHandler
   public void onInteract(PlayerInteractEvent e) {
      if (e.getHand() == EquipmentSlot.HAND) {
         if (e.getClickedBlock() != null) {
            Player p = e.getPlayer();
            if (WandSelection.isEnabled(p.getUniqueId())) {
               if (p.getInventory().getItemInMainHand().getType() == this.plugin.getConfigManager().getWandItem()) {
                  if (p.hasPermission("betterffa.admin")) {
                     e.setCancelled(true);
                     Block block = e.getClickedBlock();
                     if (e.getAction() == Action.RIGHT_CLICK_BLOCK) {
                        WandSelection.setPos1(p.getUniqueId(), block);
                        Messages.send(p, "pos1-set");
                     } else if (e.getAction() == Action.LEFT_CLICK_BLOCK) {
                        WandSelection.setPos2(p.getUniqueId(), block);
                        Messages.send(p, "pos2-set");
                     }

                  }
               }
            }
         }
      }
   }
}
