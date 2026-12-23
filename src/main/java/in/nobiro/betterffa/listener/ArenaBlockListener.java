package in.nobiro.betterffa.listener;

import in.nobiro.betterffa.BetterFFA;
import in.nobiro.betterffa.arena.Arena;
import in.nobiro.betterffa.arena.ArenaManager;
import in.nobiro.betterffa.config.Config;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockBurnEvent;
import org.bukkit.event.block.BlockFromToEvent;
import org.bukkit.event.block.BlockIgniteEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;

public class ArenaBlockListener implements Listener {
   private final BetterFFA plugin;

   public ArenaBlockListener(BetterFFA plugin) {
      this.plugin = plugin;
   }

   @EventHandler
   public void onBlockBreak(BlockBreakEvent e) {
      ArenaManager am = this.plugin.getArenaManager();
      Arena arena = am.getArenaAt(e.getBlock().getWorld(), e.getBlock().getX(), e.getBlock().getY(), e.getBlock().getZ());
      if (arena != null) {
         int x = e.getBlock().getX();
         int y = e.getBlock().getY();
         int z = e.getBlock().getZ();
         if (!arena.isAllowBlockBreak() && !am.isPlayerPlaced(arena, x, y, z)) {
            e.setCancelled(true);
         } else if (am.isPlayerPlaced(arena, x, y, z)) {
            am.unmarkPlayerPlaced(arena, x, y, z);
         } else {
            am.setDirty(arena, x, y, z, e.getBlock().getBlockData().getAsString(true));
         }
      }
   }

   @EventHandler
   public void onBlockPlace(BlockPlaceEvent e) {
      ArenaManager am = this.plugin.getArenaManager();
      Arena arena = am.getArenaAt(e.getBlock().getWorld(), e.getBlock().getX(), e.getBlock().getY(), e.getBlock().getZ());
      if (arena != null) {
         if (!arena.isAllowBlockPlace()) {
            e.setCancelled(true);
         } else {
            int x = e.getBlock().getX();
            int y = e.getBlock().getY();
            int z = e.getBlock().getZ();
            am.setDirty(arena, x, y, z, e.getBlockReplacedState().getBlockData().getAsString(true));
            am.markPlayerPlaced(arena, x, y, z);
            if (this.plugin.getConfigManager().getTempBlockMaterials().contains(e.getBlock().getType())) {
               this.scheduleTemporary(e.getBlock());
            }
         }
      }
   }

   @EventHandler
   public void onEntityExplode(EntityExplodeEvent e) {
      if (!e.blockList().isEmpty()) {
         ArenaManager am = this.plugin.getArenaManager();
         boolean anyArena = false;

         for(Block b : e.blockList()) {
            Arena arena = am.getArenaAt(b.getWorld(), b.getX(), b.getY(), b.getZ());
            if (arena != null) {
               anyArena = true;
               if (!arena.isArenaBreakableByExplosions()) {
                  e.setCancelled(true);
                  return;
               }
            }
         }

         if (anyArena) {
            List<BlockSnapshot> snap = new ArrayList();

            for(Block b : e.blockList()) {
               Arena arena = am.getArenaAt(b.getWorld(), b.getX(), b.getY(), b.getZ());
               if (arena != null) {
                  snap.add(new BlockSnapshot(arena, b.getX(), b.getY(), b.getZ(), b.getType() == Material.AIR ? null : b.getBlockData().getAsString(true), am.isPlayerPlaced(arena, b.getX(), b.getY(), b.getZ())));
               }
            }

            for(BlockSnapshot s : snap) {
               if (s.playerPlaced) {
                  am.unmarkPlayerPlaced(s.arena, s.x, s.y, s.z);
               } else if (s.blockData == null) {
                  am.setDirtyFromBaselineIfAbsent(s.arena, s.x, s.y, s.z);
               } else {
                  am.setDirty(s.arena, s.x, s.y, s.z, s.blockData);
               }
            }

         }
      }
   }

   @EventHandler
   public void onBlockExplode(BlockExplodeEvent e) {
      if (!e.blockList().isEmpty()) {
         ArenaManager am = this.plugin.getArenaManager();
         boolean anyArena = false;

         for(Block b : e.blockList()) {
            Arena arena = am.getArenaAt(b.getWorld(), b.getX(), b.getY(), b.getZ());
            if (arena != null) {
               anyArena = true;
               if (!arena.isArenaBreakableByExplosions()) {
                  e.setCancelled(true);
                  return;
               }
            }
         }

         if (anyArena) {
            List<BlockSnapshot> snap = new ArrayList();

            for(Block b : e.blockList()) {
               Arena arena = am.getArenaAt(b.getWorld(), b.getX(), b.getY(), b.getZ());
               if (arena != null) {
                  snap.add(new BlockSnapshot(arena, b.getX(), b.getY(), b.getZ(), b.getType() == Material.AIR ? null : b.getBlockData().getAsString(true), am.isPlayerPlaced(arena, b.getX(), b.getY(), b.getZ())));
               }
            }

            for(BlockSnapshot s : snap) {
               if (s.playerPlaced) {
                  am.unmarkPlayerPlaced(s.arena, s.x, s.y, s.z);
               } else if (s.blockData == null) {
                  am.setDirtyFromBaselineIfAbsent(s.arena, s.x, s.y, s.z);
               } else {
                  am.setDirty(s.arena, s.x, s.y, s.z, s.blockData);
               }
            }

         }
      }
   }

   @EventHandler(ignoreCancelled = true)
   public void onFluidFlow(BlockFromToEvent e) {
      if (e.getBlock().isLiquid()) {
         ArenaManager am = this.plugin.getArenaManager();
         Block from = e.getBlock();
         Block to = e.getToBlock();
         Arena a1 = am.getArenaAt(from.getWorld(), from.getX(), from.getY(), from.getZ());
         Arena a2 = am.getArenaAt(to.getWorld(), to.getX(), to.getY(), to.getZ());
         if (a1 != null && !a1.isAllowFluidFlow() || a2 != null && !a2.isAllowFluidFlow()) {
            e.setCancelled(true);
         }

      }
   }

   @EventHandler(ignoreCancelled = true)
   public void onIgnite(BlockIgniteEvent e) {
      Block b = e.getBlock();
      Arena arena = this.plugin.getArenaManager().getArenaAt(b.getWorld(), b.getX(), b.getY(), b.getZ());
      if (arena != null) {
         BlockIgniteEvent.IgniteCause cause = e.getCause();
         if (!arena.isAllowFireSpread() && (cause == BlockIgniteEvent.IgniteCause.SPREAD || cause == BlockIgniteEvent.IgniteCause.LAVA)) {
            e.setCancelled(true);
         } else if (e.getPlayer() != null) {
            this.scheduleTemporary(b);
         }

      }
   }

   @EventHandler(ignoreCancelled = true)
   public void onBurn(BlockBurnEvent e) {
      Block b = e.getBlock();
      Arena arena = this.plugin.getArenaManager().getArenaAt(b.getWorld(), b.getX(), b.getY(), b.getZ());
      if (arena != null && !arena.isAllowFireSpread()) {
         e.setCancelled(true);
      }

   }

   @EventHandler(ignoreCancelled = true)
   public void onBucketEmpty(PlayerBucketEmptyEvent e) {
      Block b = e.getBlock();
      Arena arena = this.plugin.getArenaManager().getArenaAt(b.getWorld(), b.getX(), b.getY(), b.getZ());
      if (arena != null) {
         if (!arena.isAllowBlockPlace()) {
            e.setCancelled(true);
         } else {
            this.scheduleTemporary(b);
         }

      }
   }

   private void scheduleTemporary(Block block) {
      Config cfg = this.plugin.getConfigManager();
      if (cfg.isTempBlocksEnabled()) {
         final World world = block.getWorld();
         final int x = block.getX();
         final int y = block.getY();
         final int z = block.getZ();
         Bukkit.getScheduler().runTaskLater(this.plugin, () -> {
            if (world.isChunkLoaded(x >> 4, z >> 4)) {
               Block current = world.getBlockAt(x, y, z);
               if (this.plugin.getConfigManager().getTempBlockMaterials().contains(current.getType())) {
                  ArenaManager am = this.plugin.getArenaManager();
                  Arena arena = am.getArenaAt(world, x, y, z);
                  if (arena != null) {
                     BlockData target = am.snapshotBlockAt(arena, x, y, z);
                     if (target == null) {
                        target = Material.AIR.createBlockData();
                     }

                     current.setBlockData(target, true);
                  }
               }
            }
         }, (long)cfg.getTempBlockSeconds() * 20L);
      }
   }

   private static class BlockSnapshot {
      final Arena arena;
      final int x;
      final int y;
      final int z;
      final String blockData;
      final boolean playerPlaced;

      BlockSnapshot(Arena arena, int x, int y, int z, String blockData, boolean playerPlaced) {
         this.arena = arena;
         this.x = x;
         this.y = y;
         this.z = z;
         this.blockData = blockData;
         this.playerPlaced = playerPlaced;
      }
   }
}
