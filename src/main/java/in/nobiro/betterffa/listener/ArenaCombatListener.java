package in.nobiro.betterffa.listener;

import in.nobiro.betterffa.BetterFFA;
import in.nobiro.betterffa.arena.Arena;
import in.nobiro.betterffa.arena.ArenaManager;
import in.nobiro.betterffa.kit.Kit;
import in.nobiro.betterffa.util.Messages;
import java.util.Map;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

public class ArenaCombatListener implements Listener {
   private final BetterFFA plugin;

   public ArenaCombatListener(BetterFFA plugin) {
      this.plugin = plugin;
   }

   @EventHandler(
      priority = EventPriority.HIGHEST
   )
   public void onDeath(PlayerDeathEvent e) {
      Player p = e.getEntity();
      ArenaManager am = this.plugin.getArenaManager();
      Arena arena = am.getPlayerArena(p);
      if (arena != null) {
         e.getDrops().clear();
         e.setDroppedExp(0);
         e.deathMessage((Component)null);
         e.setKeepInventory(true);
         e.setKeepLevel(true);
         Player killer = p.getKiller();
         if (killer != null && !killer.getUniqueId().equals(p.getUniqueId())) {
            am.addKill(arena, killer);
            this.plugin.getArenaScoreboardManager().updateArena(arena);
            this.sendToArena(arena, "arena-kill", Map.of("killer", killer.getName(), "victim", p.getName()));
            if (this.plugin.getConfigManager().isRefreshKillKit()) {
               String killerKitId = am.getPlayerKitId(killer);
               Kit killerKit = this.plugin.getKitManager().getKit(killerKitId);
               if (killerKit != null) {
                  this.plugin.getServer().getScheduler().runTask(this.plugin, () -> {
                     ItemStack[] layout = this.plugin.getDataManager().getPlayerKitContents(killer.getUniqueId(), killerKit.getId());
                     killerKit.applyToPlayer(killer, layout);
                  });
               }
            }
         } else {
            this.sendToArena(arena, "arena-death", Map.of("victim", p.getName()));
         }

         this.plugin.getServer().getScheduler().runTask(this.plugin, () -> {
            try {
               p.spigot().respawn();
            } catch (Throwable var4) {
            }

            this.handleArenaRespawn(p, arena);
         });
      }
   }

   @EventHandler(
      priority = EventPriority.HIGHEST
   )
   public void onRespawn(PlayerRespawnEvent e) {
      Player p = e.getPlayer();
      ArenaManager am = this.plugin.getArenaManager();
      Arena arena = am.getPlayerArena(p);
      if (arena != null) {
         if (arena.getSpawn() != null) {
            e.setRespawnLocation(arena.getSpawn());
         }

         this.plugin.getServer().getScheduler().runTask(this.plugin, () -> this.handleArenaRespawn(p, arena));
      }
   }

   private void handleArenaRespawn(Player p, Arena arena) {
      if (p != null && p.isOnline()) {
         if (arena != null) {
            Location spawn = arena.getSpawn();
            if (spawn != null && spawn.getWorld() != null) {
               p.teleport(spawn);
            }

            p.setFireTicks(0);
            p.setFallDistance(0.0F);
            p.setFoodLevel(20);
            p.setSaturation(20.0F);
            p.setExhaustion(0.0F);
            p.setNoDamageTicks(20);
            double max = (double)20.0F;
            if (p.getAttribute(Attribute.GENERIC_MAX_HEALTH) != null) {
               max = p.getAttribute(Attribute.GENERIC_MAX_HEALTH).getValue();
            }

            p.setHealth(Math.max((double)1.0F, max));
            ArenaManager am = this.plugin.getArenaManager();
            String kitId = am.getPlayerKitId(p);
            Kit kit = this.plugin.getKitManager().getKit(kitId);
            if (kit != null) {
               this.plugin.getServer().getScheduler().runTask(this.plugin, () -> {
                  ItemStack[] layout = this.plugin.getDataManager().getPlayerKitContents(p.getUniqueId(), kit.getId());
                  kit.applyToPlayer(p, layout);
               });
               this.plugin.getServer().getScheduler().runTaskLater(this.plugin, () -> {
                  if (am.isInArena(p)) {
                     if (shouldReapplyKit(p)) {
                        ItemStack[] layout = this.plugin.getDataManager().getPlayerKitContents(p.getUniqueId(), kit.getId());
                        kit.applyToPlayer(p, layout);
                     }

                  }
               }, 10L);
            }
         }
      }
   }

   private static boolean shouldReapplyKit(Player p) {
      if (p == null) {
         return true;
      } else {
         PlayerInventory inv = p.getInventory();
         if (inv == null) {
            return true;
         } else {
            boolean anyMainOrArmor = false;

            for(ItemStack i : inv.getContents()) {
               if (i != null && !i.getType().isAir()) {
                  anyMainOrArmor = true;
                  break;
               }
            }

            if (!anyMainOrArmor) {
               for(ItemStack i : inv.getArmorContents()) {
                  if (i != null && !i.getType().isAir()) {
                     anyMainOrArmor = true;
                     break;
                  }
               }
            }

            ItemStack off = inv.getItemInOffHand();
            boolean hasOff = off != null && !off.getType().isAir();
            boolean fullyEmpty = !anyMainOrArmor && !hasOff;
            return fullyEmpty;
         }
      }
   }

   private void sendToArena(Arena arena, String messageKey, Map<String, String> placeholders) {
      if (arena != null) {
         for(Player online : this.plugin.getServer().getOnlinePlayers()) {
            Arena a = this.plugin.getArenaManager().getPlayerArena(online);
            if (a != null && a.getId().equals(arena.getId())) {
               online.sendMessage(Messages.format(messageKey, placeholders));
            }
         }

      }
   }
}
