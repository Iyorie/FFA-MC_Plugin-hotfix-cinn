package in.nobiro.betterffa.arena;

import in.nobiro.betterffa.BetterFFA;
import in.nobiro.betterffa.util.Messages;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.logging.Logger;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

public class ArenaManager {
   private final BetterFFA plugin;
   private final Map<String, Arena> arenas = new ConcurrentHashMap();
   private final Map<UUID, Arena> playerArena = new ConcurrentHashMap();
   private final Map<UUID, String> playerKitId = new ConcurrentHashMap();
   private final Map<String, Map<Long, String>> arenaOriginals = new ConcurrentHashMap();
   private final Map<String, Set<Long>> arenaPlayerPlaced = new ConcurrentHashMap();
   private final Map<String, Long> lastRestoreMillis = new ConcurrentHashMap();
   private final Map<String, Integer> lastCountdownSecondSent = new ConcurrentHashMap();
   private final Map<String, Map<UUID, Integer>> arenaKills = new ConcurrentHashMap();
   private final Map<String, Map<Long, String>> arenaBaseline = new ConcurrentHashMap();
   private ArenaRestoreTask restoreTask;
   private final Map<String, BukkitTask> restoreTasks = new ConcurrentHashMap<>();
   private final Map<String, ArenaSnapshot> snapshots = new ConcurrentHashMap();
   private final Set<String> restoring = ConcurrentHashMap.newKeySet();
   private final Set<String> capturing = ConcurrentHashMap.newKeySet();

   public ArenaManager(BetterFFA plugin) {
      this.plugin = plugin;
   }

   public Arena createArena(String id) {
      id = id.toLowerCase(Locale.ROOT).replace(" ", "_");
      if (this.arenas.containsKey(id)) {
         return null;
      } else {
         Arena a = new Arena(id);
         this.arenas.put(id, a);
         this.arenaOriginals.put(id, new ConcurrentHashMap());
         this.arenaPlayerPlaced.put(id, ConcurrentHashMap.newKeySet());
         this.arenaBaseline.put(id, new ConcurrentHashMap());
         this.lastRestoreMillis.put(id, System.currentTimeMillis());
         this.lastCountdownSecondSent.put(id, -1);
         return a;
      }
   }

   public void loadArena(Arena a) {
      if (a != null) {
         String id = a.getId();
         this.arenas.put(id, a);
         this.arenaOriginals.putIfAbsent(id, new ConcurrentHashMap());
         this.arenaPlayerPlaced.putIfAbsent(id, ConcurrentHashMap.newKeySet());
         this.arenaBaseline.putIfAbsent(id, new ConcurrentHashMap());
         this.lastRestoreMillis.putIfAbsent(id, System.currentTimeMillis());
         this.lastCountdownSecondSent.putIfAbsent(id, -1);
         if (a.isSetupComplete() && !this.snapshotFile(id).isFile()) {
            this.plugin.getLogger().warning("Arena '" + id + "' has no block snapshot. Run /ffa setup arena " + id + " snapshot on a clean map, otherwise resets only use the incomplete event journal.");
         }
      }
   }

   public Arena getArena(String id) {
      return (Arena)this.arenas.get(id == null ? null : id.toLowerCase(Locale.ROOT).replace(" ", "_"));
   }

   public void removeArena(String id) {
      String arenaId = id.toLowerCase(Locale.ROOT).replace(" ", "_");
      this.arenas.remove(arenaId);
      this.arenaOriginals.remove(arenaId);
      this.arenaPlayerPlaced.remove(arenaId);
      this.arenaBaseline.remove(arenaId);
      this.lastRestoreMillis.remove(arenaId);
      this.lastCountdownSecondSent.remove(arenaId);
      this.snapshots.remove(arenaId);
      this.snapshotFile(arenaId).delete();
      this.playerArena.entrySet().removeIf((e) -> arenaId.equals(((Arena)e.getValue()).getId()));
   }

   public Collection<Arena> getArenas() {
      return Collections.unmodifiableCollection(this.arenas.values());
   }

   public Set<String> getArenaIds() {
      return new HashSet(this.arenas.keySet());
   }

   public Arena getPlayerArena(Player player) {
      return (Arena)this.playerArena.get(player.getUniqueId());
   }

   public void setPlayerArena(Player player, Arena arena) {
      if (arena == null) {
         this.playerArena.remove(player.getUniqueId());
         this.playerKitId.remove(player.getUniqueId());
         this.clearKillsForPlayer(player.getUniqueId());
      } else {
         this.playerArena.put(player.getUniqueId(), arena);
      }

   }

   private void clearKillsForPlayer(UUID playerId) {
      for(Map<UUID, Integer> map : this.arenaKills.values()) {
         map.remove(playerId);
      }

   }

   public boolean isInArena(Player player) {
      return this.playerArena.containsKey(player.getUniqueId());
   }

   public void setPlayerKit(Player player, String kitId) {
      if (player != null) {
         if (kitId != null && !kitId.isEmpty()) {
            this.playerKitId.put(player.getUniqueId(), kitId.toLowerCase(Locale.ROOT).replace(" ", "_"));
         } else {
            this.playerKitId.remove(player.getUniqueId());
         }

      }
   }

   public String getPlayerKitId(Player player) {
      return player == null ? null : (String)this.playerKitId.get(player.getUniqueId());
   }

   public void addKill(Arena arena, Player killer) {
      if (arena != null && killer != null) {
         this.arenaKills.computeIfAbsent(arena.getId(), (k) -> new ConcurrentHashMap<UUID, Integer>()).merge(killer.getUniqueId(), 1, Integer::sum);
      }
   }

   public List<Map.Entry<UUID, Integer>> getTopKillers(Arena arena, int limit) {
      if (arena != null && limit > 0) {
         Map<UUID, Integer> map = (Map)this.arenaKills.get(arena.getId());
         return map != null && !map.isEmpty() ? map.entrySet().stream().sorted((a, b) -> Integer.compare((Integer)b.getValue(), (Integer)a.getValue())).limit((long)limit).toList() : Collections.emptyList();
      } else {
         return Collections.emptyList();
      }
   }

   public void setDirty(Arena arena, int x, int y, int z, String blockData) {
      if (arena != null && blockData != null && !blockData.isEmpty()) {
         long key = pack(x, y, z);
         Map<Long, String> map = (Map)this.arenaOriginals.computeIfAbsent(arena.getId(), (k) -> new ConcurrentHashMap());
         if (map.putIfAbsent(key, blockData) == null && !blockData.startsWith("minecraft:air")) {
            ((Map)this.arenaBaseline.computeIfAbsent(arena.getId(), (k) -> new ConcurrentHashMap())).put(key, blockData);
         }

      }
   }

   public void setDirtyFromBaselineIfAbsent(Arena arena, int x, int y, int z) {
      if (arena != null) {
         long key = pack(x, y, z);
         Map<Long, String> originals = (Map)this.arenaOriginals.get(arena.getId());
         if (originals == null || !originals.containsKey(key)) {
            Map<Long, String> baseline = (Map)this.arenaBaseline.get(arena.getId());
            if (baseline != null) {
               String state = (String)baseline.get(key);
               if (state != null && !state.startsWith("minecraft:air")) {
                  ((Map)this.arenaOriginals.computeIfAbsent(arena.getId(), (k) -> new ConcurrentHashMap())).put(key, state);
               }
            }
         }
      }
   }

   public void markPlayerPlaced(Arena arena, int x, int y, int z) {
      if (arena != null) {
         ((Set)this.arenaPlayerPlaced.computeIfAbsent(arena.getId(), (k) -> ConcurrentHashMap.newKeySet())).add(pack(x, y, z));
      }
   }

   public boolean isPlayerPlaced(Arena arena, int x, int y, int z) {
      if (arena == null) {
         return false;
      } else {
         Set<Long> set = (Set)this.arenaPlayerPlaced.get(arena.getId());
         return set != null && set.contains(pack(x, y, z));
      }
   }

   public void unmarkPlayerPlaced(Arena arena, int x, int y, int z) {
      if (arena != null) {
         Set<Long> set = (Set)this.arenaPlayerPlaced.get(arena.getId());
         if (set != null) {
            set.remove(pack(x, y, z));
         }

      }
   }

   public Arena getArenaAt(World world, int x, int y, int z) {
      for(Arena a : this.arenas.values()) {
         if (a.contains(world, x, y, z)) {
            return a;
         }
      }

      return null;
   }

   private long budgetNanos() {
      return (long)this.plugin.getConfigManager().getRestoreBudgetMs() * 1000000L;
   }

   private boolean shouldTeleportOnReset(Arena arena) {
      Boolean override = arena.getTeleportOnReset();
      return override != null ? override : this.plugin.getConfigManager().isResetTeleportPlayers();
   }

   private void removeCrystalsAndTntInArena(Arena arena) {
      World world = arena.getWorld();
      if (world != null) {
         Set<String> types = this.plugin.getConfigManager().getRemoveEntities();
         if (!types.isEmpty()) {
            for(Entity entity : world.getEntities()) {
               if (!(entity instanceof Player) && types.contains(entity.getType().name())) {
                  Location l = entity.getLocation();
                  if (arena.contains(world, l.getBlockX(), l.getBlockY(), l.getBlockZ())) {
                     entity.remove();
                  }
               }
            }

         }
      }
   }

   public void restoreArena(String arenaId) {
      final Arena arena = this.getArena(arenaId);
      if (arena != null && !this.restoring.contains(arena.getId()) && !this.capturing.contains(arena.getId())) {
         final World world = arena.getWorld();
         if (world != null) {
            Location arenaSpawn = arena.getSpawn();
            if (this.shouldTeleportOnReset(arena) && arenaSpawn != null && arenaSpawn.getWorld() != null) {
               for(Map.Entry<UUID, Arena> e : this.playerArena.entrySet()) {
                  if (arena.getId().equals(((Arena)e.getValue()).getId())) {
                     Player p = Bukkit.getPlayer((UUID)e.getKey());
                     if (p != null && p.isOnline()) {
                        p.teleport(arenaSpawn);
                     }
                  }
               }
            }

            this.removeCrystalsAndTntInArena(arena);
            ArenaSnapshot snapshot = this.getSnapshot(arena, world);
            if (snapshot != null) {
               this.restoreFromSnapshot(arena, world, snapshot);
               return;
            }

            final Map<Long, String> originals = (Map)this.arenaOriginals.get(arena.getId());
            if (originals != null && !originals.isEmpty()) {
               final Map<Long, String> toRestore = new HashMap(originals);
               final int count = toRestore.size();
               final List<Map.Entry<Long, String>> entries = new ArrayList(toRestore.entrySet());
               final Set<Long> chunksLoadedByUs = new HashSet();
               final Map<String, BlockData> palette = new ConcurrentHashMap();
               (new BukkitRunnable() {
                  int idx = 0;
                  final int perTick = 8000;

                  public void run() {
                     for(int processed = 0; processed < 8000 && this.idx < entries.size(); ++processed) {
                        Map.Entry<Long, String> e = (Map.Entry)entries.get(this.idx++);
                        long key = (Long)e.getKey();
                        int x = ArenaManager.unpackX(key);
                        int y = ArenaManager.unpackY(key);
                        int z = ArenaManager.unpackZ(key);
                        int cx = x >> 4;
                        int cz = z >> 4;
                        if (!world.isChunkLoaded(cx, cz)) {
                           world.getChunkAt(cx, cz).load(true);
                           chunksLoadedByUs.add((long)cx << 32 ^ (long)cz & 4294967295L);
                        }

                        try {
                           BlockData data = (BlockData)palette.computeIfAbsent((String)e.getValue(), (s) -> Bukkit.createBlockData(s));
                           world.getBlockAt(x, y, z).setBlockData(data, false);
                        } catch (Exception var11x) {
                        }
                     }

                     if (this.idx >= entries.size()) {
                        this.cancel();
                        originals.keySet().removeAll(toRestore.keySet());
                        Set<Long> placed = (Set)ArenaManager.this.arenaPlayerPlaced.get(arena.getId());
                        if (placed != null) {
                           placed.removeAll(toRestore.keySet());
                        }

                        Map<Long, String> baseline = (Map)ArenaManager.this.arenaBaseline.get(arena.getId());
                        if (baseline != null) {
                           for(Map.Entry<Long, String> entry : toRestore.entrySet()) {
                              baseline.put((Long)entry.getKey(), (String)entry.getValue());
                           }
                        }

                        for(long ck : chunksLoadedByUs) {
                           int cx = (int)(ck >> 32);
                           int cz = (int)ck;
                           world.unloadChunkRequest(cx, cz);
                        }

                        Logger var10000 = ArenaManager.this.plugin.getLogger();
                        String var10001 = arena.getId();
                        var10000.info("Restored arena '" + var10001 + "' (" + count + " changed blocks).");
                        ArenaManager.this.reapplyOriginalWhereFireSpread(world, toRestore, palette);
                     }

                  }
               }).runTaskTimer(this.plugin, 1L, 1L);
            } else {
               this.plugin.getLogger().info("Arena '" + arena.getId() + "' reset: no changes.");
            }
         }
      }
   }

   private void reapplyOriginalWhereFireSpread(World world, Map<Long, String> toRestore, Map<String, BlockData> palette) {
      for(Map.Entry<Long, String> e : toRestore.entrySet()) {
         long key = (Long)e.getKey();
         int x = unpackX(key);
         int y = unpackY(key);
         int z = unpackZ(key);
         Block b = world.getBlockAt(x, y, z);
         Material t = b.getType();
         if (t == Material.FIRE || t == Material.SOUL_FIRE) {
            try {
               BlockData data = (BlockData)palette.computeIfAbsent((String)e.getValue(), (s) -> Bukkit.createBlockData(s));
               b.setBlockData(data, false);
            } catch (Exception var14) {
            }
         }
      }

   }

   private File snapshotFile(String arenaId) {
      return new File(new File(this.plugin.getDataFolder(), "snapshots"), arenaId + ".snap");
   }

   public boolean hasSnapshot(Arena arena) {
      return arena != null && (this.snapshots.containsKey(arena.getId()) || this.snapshotFile(arena.getId()).isFile());
   }

   private ArenaSnapshot cachedOrLoad(String arenaId) {
      ArenaSnapshot snap = (ArenaSnapshot)this.snapshots.get(arenaId);
      if (snap == null) {
         File f = this.snapshotFile(arenaId);
         if (!f.isFile()) {
            return null;
         }

         try {
            snap = ArenaSnapshot.load(f);
         } catch (IOException | RuntimeException ex) {
            this.plugin.getLogger().severe("Could not read snapshot for arena '" + arenaId + "': " + ex);
            return null;
         }

         this.snapshots.put(arenaId, snap);
      }

      return snap;
   }

   private ArenaSnapshot getSnapshot(Arena arena, World world) {
      ArenaSnapshot snap = this.cachedOrLoad(arena.getId());
      if (snap == null) {
         return null;
      }

      int minY = Math.max(arena.getMinY(), world.getMinHeight());
      int maxY = Math.min(arena.getMaxY(), world.getMaxHeight() - 1);
      if (!snap.matches(world.getName(), arena.getMinX(), minY, arena.getMinZ(), arena.getMaxX(), maxY, arena.getMaxZ())) {
         this.plugin.getLogger().warning("Snapshot for arena '" + arena.getId() + "' does not match its region. Run /ffa setup arena " + arena.getId() + " snapshot. Using the event journal for now.");
         return null;
      }

      return snap;
   }

   /** Block state the snapshot holds for this position, or null if there is no usable snapshot there. */
   public BlockData snapshotBlockAt(Arena arena, int x, int y, int z) {
      if (arena == null) {
         return null;
      }

      ArenaSnapshot snap = this.cachedOrLoad(arena.getId());
      return snap != null && snap.getWorldName().equals(arena.getWorldName()) && snap.contains(x, y, z) ? snap.expected(x, y, z) : null;
   }

   public int resetNow(String arenaId) {
      Arena arena = this.getArena(arenaId);
      if (arena != null && arena.isRegionDefined() && arena.getWorld() != null) {
         String id = arena.getId();
         if (!this.restoring.contains(id) && !this.capturing.contains(id)) {
            this.maybeSendCountdown(arena, 0);
            this.restoreArena(id);
            this.lastRestoreMillis.put(id, System.currentTimeMillis());
            this.lastCountdownSecondSent.put(id, -1);
            return 0;
         } else {
            return 2;
         }
      } else {
         return 1;
      }
   }

   public boolean cancelRestore(String arenaId) {
      Arena arena = this.getArena(arenaId);
      if (arena == null) {
         return false;
      } else {
         BukkitTask task = (BukkitTask)this.restoreTasks.remove(arena.getId());
         if (task == null) {
            return false;
         } else {
            task.cancel();
            this.restoring.remove(arena.getId());
            return true;
         }
      }
   }

   public boolean isRestoring(Arena arena) {
      return arena != null && this.restoring.contains(arena.getId());
   }

   public boolean isCapturing(Arena arena) {
      return arena != null && this.capturing.contains(arena.getId());
   }

   public int countPlayers(Arena arena) {
      int n = 0;

      for(Arena a : this.playerArena.values()) {
         if (a.getId().equals(arena.getId())) {
            ++n;
         }
      }

      return n;
   }

   public long getSnapshotModified(Arena arena) {
      File f = this.snapshotFile(arena.getId());
      return f.isFile() ? f.lastModified() : 0L;
   }

   public long getSnapshotBytes(Arena arena) {
      File f = this.snapshotFile(arena.getId());
      return f.isFile() ? f.length() : 0L;
   }

   /** Seconds until the next automatic reset, or -1 if automatic reset is off. */
   public int getSecondsUntilReset(Arena arena) {
      if (arena != null && arena.isSetupComplete() && arena.isRestorationEnabled()) {
         int interval = arena.getRestorationIntervalMinutes();
         if (interval <= 0) {
            interval = this.plugin.getConfigManager().getRestorationIntervalMinutes();
         }

         Long last = (Long)this.lastRestoreMillis.get(arena.getId());
         if (interval > 0 && last != null) {
            long remaining = (long)interval * 60000L - (System.currentTimeMillis() - last);
            return (int)Math.max(0L, (remaining + 999L) / 1000L);
         } else {
            return -1;
         }
      } else {
         return -1;
      }
   }

   private static List<int[]> chunkColumns(int minX, int minZ, int maxX, int maxZ) {
      List<int[]> list = new ArrayList();

      for(int cx = minX >> 4; cx <= maxX >> 4; ++cx) {
         for(int cz = minZ >> 4; cz <= maxZ >> 4; ++cz) {
            list.add(new int[]{cx, cz});
         }
      }

      return list;
   }

   /** Captures the current region as the arena's reset state. Takes several ticks; done runs on the main thread. */
   public void captureSnapshot(final Arena arena, final Consumer<Boolean> done) {
      if (arena != null && arena.isRegionDefined()) {
         final String id = arena.getId();
         final World world = arena.getWorld();
         if (world == null) {
            done.accept(false);
         } else if (!this.restoring.contains(id) && this.capturing.add(id)) {
            final int minY = Math.max(arena.getMinY(), world.getMinHeight());
            final int maxY = Math.min(arena.getMaxY(), world.getMaxHeight() - 1);
            final ArenaSnapshot snap;
            try {
               snap = new ArenaSnapshot(world.getName(), arena.getMinX(), minY, arena.getMinZ(), arena.getMaxX(), maxY, arena.getMaxZ());
            } catch (IllegalArgumentException ex) {
               this.capturing.remove(id);
               this.plugin.getLogger().warning("Arena '" + id + "' region is empty or larger than " + ArenaSnapshot.MAX_CELLS + " blocks, cannot snapshot.");
               done.accept(false);
               return;
            }

            final List<int[]> chunks = chunkColumns(arena.getMinX(), arena.getMinZ(), arena.getMaxX(), arena.getMaxZ());
            (new BukkitRunnable() {
               int next = 0;

               public void run() {
                  try {
                     long deadline = System.nanoTime() + ArenaManager.this.budgetNanos();

                     while(this.next < chunks.size()) {
                        int[] c = (int[])chunks.get(this.next++);
                        ArenaManager.this.captureChunk(world, snap, c[0], c[1]);
                        if (System.nanoTime() >= deadline) {
                           break;
                        }
                     }

                     if (this.next < chunks.size()) {
                        return;
                     }

                     this.cancel();
                     final File file = ArenaManager.this.snapshotFile(id);
                     Bukkit.getScheduler().runTaskAsynchronously(ArenaManager.this.plugin, () -> {
                        boolean ok = true;

                        try {
                           snap.save(file);
                        } catch (IOException | RuntimeException ex) {
                           ok = false;
                           ArenaManager.this.plugin.getLogger().severe("Could not write snapshot for arena '" + id + "': " + ex);
                        }

                        final boolean saved = ok;
                        Bukkit.getScheduler().runTask(ArenaManager.this.plugin, () -> {
                           ArenaManager.this.capturing.remove(id);
                           if (saved) {
                              ArenaManager.this.snapshots.put(id, snap);
                              ArenaManager.this.clearJournal(id);
                              ArenaManager.this.lastRestoreMillis.put(id, System.currentTimeMillis());
                              ArenaManager.this.lastCountdownSecondSent.put(id, -1);
                              ArenaManager.this.plugin.getLogger().info("Saved block snapshot for arena '" + id + "'.");
                           }

                           done.accept(saved);
                        });
                     });
                  } catch (Exception ex) {
                     this.cancel();
                     ArenaManager.this.capturing.remove(id);
                     ArenaManager.this.plugin.getLogger().severe("Snapshot of arena '" + id + "' failed: " + ex);
                     done.accept(false);
                  }

               }
            }).runTaskTimer(this.plugin, 1L, 1L);
         } else {
            done.accept(false);
         }
      } else {
         done.accept(false);
      }
   }

   private void captureChunk(World world, ArenaSnapshot snap, int cx, int cz) {
      boolean wasLoaded = world.isChunkLoaded(cx, cz);
      if (!wasLoaded) {
         world.getChunkAt(cx, cz);
      }

      int x0 = Math.max(snap.getMinX(), cx << 4);
      int x1 = Math.min(snap.getMaxX(), (cx << 4) + 15);
      int z0 = Math.max(snap.getMinZ(), cz << 4);
      int z1 = Math.min(snap.getMaxZ(), (cz << 4) + 15);

      for(int y = snap.getMinY(); y <= snap.getMaxY(); ++y) {
         for(int z = z0; z <= z1; ++z) {
            for(int x = x0; x <= x1; ++x) {
               int p = snap.intern(world.getBlockAt(x, y, z).getBlockData());
               if (p < 0) {
                  throw new IllegalStateException("more than 65535 distinct block states in region");
               }

               snap.setCell(x, y, z, p);
            }
         }
      }

      if (!wasLoaded) {
         world.unloadChunkRequest(cx, cz);
      }

   }

   private int restoreChunk(World world, ArenaSnapshot snap, int cx, int cz) {
      boolean wasLoaded = world.isChunkLoaded(cx, cz);
      if (!wasLoaded) {
         world.getChunkAt(cx, cz);
      }

      int changed = 0;
      int x0 = Math.max(snap.getMinX(), cx << 4);
      int x1 = Math.min(snap.getMaxX(), (cx << 4) + 15);
      int z0 = Math.max(snap.getMinZ(), cz << 4);
      int z1 = Math.min(snap.getMaxZ(), (cz << 4) + 15);

      for(int y = snap.getMinY(); y <= snap.getMaxY(); ++y) {
         for(int z = z0; z <= z1; ++z) {
            for(int x = x0; x <= x1; ++x) {
               Block block = world.getBlockAt(x, y, z);
               BlockData expected = snap.expected(x, y, z);
               if (!block.getBlockData().equals(expected)) {
                  block.setBlockData(expected, false);
                  ++changed;
               }
            }
         }
      }

      if (!wasLoaded) {
         world.unloadChunkRequest(cx, cz);
      }

      return changed;
   }

   private void clearJournal(String arenaId) {
      Map<Long, String> o = (Map)this.arenaOriginals.get(arenaId);
      if (o != null) {
         o.clear();
      }

      Set<Long> p = (Set)this.arenaPlayerPlaced.get(arenaId);
      if (p != null) {
         p.clear();
      }

      Map<Long, String> b = (Map)this.arenaBaseline.get(arenaId);
      if (b != null) {
         b.clear();
      }

   }

   private void restoreFromSnapshot(final Arena arena, final World world, final ArenaSnapshot snap) {
      final String id = arena.getId();
      if (this.restoring.add(id)) {
         final List<int[]> chunks = chunkColumns(snap.getMinX(), snap.getMinZ(), snap.getMaxX(), snap.getMaxZ());
         BukkitTask task = (new BukkitRunnable() {
            int next = 0;
            int changed = 0;
            final long startedAt = System.currentTimeMillis();

            public void run() {
               try {
                  long deadline = System.nanoTime() + ArenaManager.this.budgetNanos();

                  while(this.next < chunks.size()) {
                     int[] c = (int[])chunks.get(this.next++);
                     this.changed += ArenaManager.this.restoreChunk(world, snap, c[0], c[1]);
                     if (System.nanoTime() >= deadline) {
                        break;
                     }
                  }

                  if (this.next < chunks.size()) {
                     return;
                  }

                  this.cancel();
                  ArenaManager.this.restoreTasks.remove(id);
                  ArenaManager.this.removeCrystalsAndTntInArena(arena);
                  ArenaManager.this.clearJournal(id);
                  ArenaManager.this.lastRestoreMillis.put(id, System.currentTimeMillis());
                  ArenaManager.this.restoring.remove(id);
                  ArenaManager.this.plugin.getLogger().info("Restored arena '" + id + "' from snapshot (" + this.changed + " blocks differed, " + (System.currentTimeMillis() - this.startedAt) + " ms).");
               } catch (Exception ex) {
                  this.cancel();
                  ArenaManager.this.restoreTasks.remove(id);
                  ArenaManager.this.restoring.remove(id);
                  ArenaManager.this.plugin.getLogger().severe("Restore of arena '" + id + "' failed: " + ex);
               }

            }
         }).runTaskTimer(this.plugin, 1L, 1L);
         this.restoreTasks.put(id, task);
      }
   }

   public void maybeRestoreArena(Arena arena) {
      if (arena != null && !this.restoring.contains(arena.getId()) && !this.capturing.contains(arena.getId())) {
         if (arena.isSetupComplete()) {
            if (arena.isRestorationEnabled()) {
               int intervalMinutes = arena.getRestorationIntervalMinutes();
               if (intervalMinutes <= 0) {
                  intervalMinutes = this.plugin.getConfigManager().getRestorationIntervalMinutes();
               }

               if (intervalMinutes > 0) {
                  long now = System.currentTimeMillis();
                  Long last = (Long)this.lastRestoreMillis.putIfAbsent(arena.getId(), now);
                  if (last != null) {
                     int secondsRemaining = (int)Math.max(0L, ((long)intervalMinutes * 60000L - (now - last) + 999L) / 1000L);
                     this.maybeSendCountdown(arena, secondsRemaining);
                     if (now - last >= (long)intervalMinutes * 60000L) {
                        this.maybeSendCountdown(arena, 0);
                        this.plugin.getLogger().info("Resetting arena '" + arena.getId() + "' now.");
                        this.restoreArena(arena.getId());
                        this.lastRestoreMillis.put(arena.getId(), now);
                        this.lastCountdownSecondSent.put(arena.getId(), -1);
                     }

                  }
               }
            }
         }
      }
   }

   public void startRestoreTask() {
      if (this.restoreTask != null) {
         this.restoreTask.cancel();
      }

      this.restoreTask = new ArenaRestoreTask(this.plugin);
      this.restoreTask.runTaskTimer(this.plugin, 20L, 20L);
   }

   public void stopRestoreTask() {
      if (this.restoreTask != null) {
         this.restoreTask.cancel();
         this.restoreTask = null;
      }

   }

   public static long pack(int x, int y, int z) {
      return (long)(x & 67108863) << 38 | (long)(z & 67108863) << 12 | (long)(y & 4095);
   }

   public static int unpackX(long packed) {
      int x = (int)(packed >> 38 & 67108863L);
      return x >= 33554432 ? x - 67108864 : x;
   }

   public static int unpackY(long packed) {
      int y = (int)(packed & 4095L);
      return y >= 2048 ? y - 4096 : y;
   }

   public static int unpackZ(long packed) {
      int z = (int)(packed >> 12 & 67108863L);
      return z >= 33554432 ? z - 67108864 : z;
   }

   private void maybeSendCountdown(Arena arena, int secondsRemaining) {
      if (arena != null) {
         boolean hasPlayers = false;

         for(Player online : this.plugin.getServer().getOnlinePlayers()) {
            Arena a = this.getPlayerArena(online);
            if (a != null && a.getId().equals(arena.getId())) {
               hasPlayers = true;
               break;
            }
         }

         if (hasPlayers) {
            boolean milestone = secondsRemaining == 60 || secondsRemaining == 30 || secondsRemaining == 10 || secondsRemaining == 5 || secondsRemaining == 4 || secondsRemaining == 3 || secondsRemaining == 2 || secondsRemaining == 1 || secondsRemaining == 0;
            if (milestone) {
               int lastSent = (Integer)this.lastCountdownSecondSent.getOrDefault(arena.getId(), -1);
               if (lastSent != secondsRemaining) {
                  this.lastCountdownSecondSent.put(arena.getId(), secondsRemaining);
                  String key = secondsRemaining == 0 ? "arena-reset-now" : "arena-reset-countdown";
                  Map<String, String> ph = secondsRemaining == 0 ? Map.of("arena", arena.getId()) : Map.of("arena", arena.getId(), "seconds", String.valueOf(secondsRemaining));

                  for(Player online : this.plugin.getServer().getOnlinePlayers()) {
                     Arena a = this.getPlayerArena(online);
                     if (a != null && a.getId().equals(arena.getId())) {
                        online.sendMessage(Messages.format(key, ph));
                     }
                  }

               }
            }
         }
      }
   }
}
