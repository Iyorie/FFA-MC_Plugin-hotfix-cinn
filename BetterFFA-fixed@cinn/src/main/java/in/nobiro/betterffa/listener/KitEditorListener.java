package in.nobiro.betterffa.listener;

import in.nobiro.betterffa.BetterFFA;
import in.nobiro.betterffa.kit.Kit;
import in.nobiro.betterffa.util.Messages;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

public class KitEditorListener implements Listener {
   private static final int STORAGE_SLOTS = 36;
   private final BetterFFA plugin;
   private final Map<UUID, EditSession> sessions = new ConcurrentHashMap();

   public KitEditorListener(BetterFFA plugin) {
      this.plugin = plugin;
   }

   public void openEditor(Player player, Kit kit) {
      if (player != null && kit != null) {
         UUID id = player.getUniqueId();
         if (!this.sessions.containsKey(id)) {
            player.closeInventory();
            this.plugin.getServer().getScheduler().runTask(this.plugin, () -> {
               if (player.isOnline()) {
                  if (!this.sessions.containsKey(id)) {
                     PlayerInventory inv = player.getInventory();
                     EditSession session = new EditSession(kit.getId(), cloneItemArray(inv.getStorageContents()), cloneItemArray(inv.getArmorContents()), inv.getItemInOffHand() == null ? null : inv.getItemInOffHand().clone());
                     this.sessions.put(id, session);
                     inv.clear();
                     inv.setArmorContents(new ItemStack[4]);
                     inv.setItemInOffHand((ItemStack)null);
                     ItemStack[] layout = this.plugin.getDataManager().getPlayerKitContents(id, kit.getId());
                     kit.applyToPlayer(player, layout);
                     player.updateInventory();
                     Messages.send(player, "kit-editor-open", Map.of("kit", kit.getId()));
                  }
               }
            });
         }
      }
   }

   public boolean isEditing(Player player) {
      return player != null && this.sessions.containsKey(player.getUniqueId());
   }

   @EventHandler(
      priority = EventPriority.HIGHEST,
      ignoreCancelled = true
   )
   public void onClick(InventoryClickEvent e) {
      if (e.getWhoClicked() instanceof Player) {
         Player p = (Player)e.getWhoClicked();
         if (this.isEditing(p)) {
            if (e.getView().getType() != InventoryType.CRAFTING) {
               e.setCancelled(true);
            } else if (e.getClickedInventory() == null) {
               e.setCancelled(true);
            } else if (!(e.getClickedInventory() instanceof PlayerInventory)) {
               e.setCancelled(true);
            } else {
               switch (e.getSlotType()) {
                  case CONTAINER:
                  case QUICKBAR:
                     switch (e.getAction()) {
                        case MOVE_TO_OTHER_INVENTORY:
                        case COLLECT_TO_CURSOR:
                        case DROP_ALL_CURSOR:
                        case DROP_ONE_CURSOR:
                        case DROP_ALL_SLOT:
                        case DROP_ONE_SLOT:
                           e.setCancelled(true);
                           return;
                        default:
                           return;
                     }
                  default:
                     e.setCancelled(true);
               }
            }
         }
      }
   }

   @EventHandler(
      priority = EventPriority.HIGHEST,
      ignoreCancelled = true
   )
   public void onDrag(InventoryDragEvent e) {
      if (e.getWhoClicked() instanceof Player) {
         Player p = (Player)e.getWhoClicked();
         if (this.isEditing(p)) {
            e.setCancelled(true);
         }
      }
   }

   @EventHandler(
      priority = EventPriority.HIGHEST,
      ignoreCancelled = true
   )
   public void onDrop(PlayerDropItemEvent e) {
      Player p = e.getPlayer();
      if (this.isEditing(p)) {
         e.setCancelled(true);
      }
   }

   @EventHandler(
      priority = EventPriority.HIGHEST,
      ignoreCancelled = true
   )
   public void onSwapHands(PlayerSwapHandItemsEvent e) {
      if (this.isEditing(e.getPlayer())) {
         ;
      }
   }

   @EventHandler(
      priority = EventPriority.HIGHEST,
      ignoreCancelled = true
   )
   public void onInteract(PlayerInteractEvent e) {
      if (this.isEditing(e.getPlayer())) {
         e.setCancelled(true);
      }
   }

   @EventHandler(
      priority = EventPriority.MONITOR
   )
   public void onQuit(PlayerQuitEvent e) {
      Player p = e.getPlayer();
      EditSession s = (EditSession)this.sessions.remove(p.getUniqueId());
      if (s != null) {
         restoreInventory(p, s);
      }
   }

   @EventHandler(
      priority = EventPriority.HIGHEST
   )
   public void onDeath(PlayerDeathEvent e) {
      Player p = e.getEntity();
      EditSession s = (EditSession)this.sessions.remove(p.getUniqueId());
      if (s != null) {
         e.getDrops().clear();
         e.setDroppedExp(0);
         e.setKeepInventory(true);
         e.setKeepLevel(true);
         this.plugin.getServer().getScheduler().runTask(this.plugin, () -> restoreInventory(p, s));
      }
   }

   @EventHandler(
      priority = EventPriority.MONITOR
   )
   public void onClose(InventoryCloseEvent e) {
      if (e.getPlayer() instanceof Player) {
         Player p = (Player)e.getPlayer();
         EditSession session = (EditSession)this.sessions.get(p.getUniqueId());
         if (session != null) {
            try {
               String kitId = session.kitId;
               Kit kit = this.plugin.getKitManager().getKit(kitId);
               if (kit != null) {
                  ItemStack[] newContents = cloneItemArray(p.getInventory().getStorageContents());
                  this.plugin.getDataManager().setPlayerKitContents(p.getUniqueId(), kit.getId(), newContents);
                  this.plugin.getDataManager().save();
                  Messages.send(p, "kit-editor-saved", Map.of("kit", kit.getId()));
               }
            } finally {
               this.sessions.remove(p.getUniqueId());
               restoreInventory(p, session);
            }

         }
      }
   }

   private static void restoreInventory(Player p, EditSession s) {
      if (p != null && s != null) {
         PlayerInventory inv = p.getInventory();
         inv.setStorageContents(cloneItemArray(s.oldStorage));
         inv.setArmorContents(cloneItemArray(s.oldArmor));
         inv.setItemInOffHand(s.oldOffhand == null ? null : s.oldOffhand.clone());
         p.setItemOnCursor((ItemStack)null);
         p.updateInventory();
      }
   }

   private static ItemStack[] cloneItemArray(ItemStack[] arr) {
      if (arr == null) {
         return new ItemStack[0];
      } else {
         ItemStack[] out = new ItemStack[arr.length];

         for(int i = 0; i < arr.length; ++i) {
            ItemStack it = arr[i];
            out[i] = it != null && !it.getType().isAir() ? it.clone() : null;
         }

         return out;
      }
   }

   private static boolean hasSameItemsIgnoringSlots(ItemStack[] base, ItemStack[] edited) {
      return true;
   }

   private static List<String> normalize(ItemStack[] arr) {
      return arr == null ? List.of() : (List)Arrays.stream(arr).filter((it) -> it != null && !it.getType().isAir()).map((it) -> {
         String var10000 = it.serialize().toString();
         return var10000 + "#amt=" + it.getAmount();
      }).sorted().collect(Collectors.toList());
   }

   private static final class EditSession {
      final String kitId;
      final ItemStack[] oldStorage;
      final ItemStack[] oldArmor;
      final ItemStack oldOffhand;

      EditSession(String kitId, ItemStack[] oldStorage, ItemStack[] oldArmor, ItemStack oldOffhand) {
         this.kitId = kitId;
         this.oldStorage = oldStorage;
         this.oldArmor = oldArmor;
         this.oldOffhand = oldOffhand;
      }
   }
}
