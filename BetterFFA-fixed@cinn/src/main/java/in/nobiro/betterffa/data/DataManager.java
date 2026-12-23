package in.nobiro.betterffa.data;

import in.nobiro.betterffa.BetterFFA;
import in.nobiro.betterffa.arena.Arena;
import in.nobiro.betterffa.arena.ArenaManager;
import in.nobiro.betterffa.kit.Kit;
import in.nobiro.betterffa.kit.KitManager;
import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Level;
import java.util.stream.Collectors;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;

public class DataManager {
   private final BetterFFA plugin;
   private Location mainSpawn;
   private final Set<UUID> spawnOnNextJoin = new HashSet();
   private final Map<UUID, Map<String, ItemStack[]>> playerKitLayouts = new HashMap();

   public DataManager(BetterFFA plugin) {
      this.plugin = plugin;
   }

   public Location getMainSpawn() {
      return this.mainSpawn;
   }

   public void setMainSpawn(Location loc) {
      this.mainSpawn = loc != null ? loc.clone() : null;
   }

   public Set<UUID> getSpawnOnNextJoin() {
      return this.spawnOnNextJoin;
   }

   public ItemStack[] getPlayerKitContents(UUID playerId, String kitId) {
      if (playerId != null && kitId != null) {
         Map<String, ItemStack[]> kits = (Map)this.playerKitLayouts.get(playerId);
         if (kits == null) {
            return null;
         } else {
            ItemStack[] arr = (ItemStack[])kits.get(kitId.toLowerCase(Locale.ROOT).replace(" ", "_"));
            if (arr == null) {
               return null;
            } else {
               ItemStack[] clone = new ItemStack[arr.length];

               for(int i = 0; i < arr.length; ++i) {
                  ItemStack it = arr[i];
                  clone[i] = it != null && !it.getType().isAir() ? it.clone() : null;
               }

               return clone;
            }
         }
      } else {
         return null;
      }
   }

   public void setPlayerKitContents(UUID playerId, String kitId, ItemStack[] contents) {
      if (playerId != null && kitId != null) {
         String key = kitId.toLowerCase(Locale.ROOT).replace(" ", "_");
         Map<String, ItemStack[]> kits = (Map)this.playerKitLayouts.computeIfAbsent(playerId, (id) -> new HashMap());
         if (contents == null) {
            kits.remove(key);
            if (kits.isEmpty()) {
               this.playerKitLayouts.remove(playerId);
            }

         } else {
            ItemStack[] copy = new ItemStack[Math.min(36, contents.length)];

            for(int i = 0; i < copy.length; ++i) {
               ItemStack it = contents[i];
               copy[i] = it != null && !it.getType().isAir() ? it.clone() : null;
            }

            kits.put(key, copy);
         }
      }
   }

   public void load() {
      File folder = this.plugin.getDataFolder();
      if (!folder.exists()) {
         folder.mkdirs();
      }

      File dataFile = new File(folder, "data.yml");
      File arenasFile = new File(folder, "arenas.yml");
      File kitsFile = new File(folder, "kits.yml");
      YamlConfiguration dataYml = dataFile.exists() ? YamlConfiguration.loadConfiguration(dataFile) : new YamlConfiguration();
      if (dataYml.contains("spawn.world")) {
         World w = Bukkit.getWorld(dataYml.getString("spawn.world"));
         if (w != null) {
            this.mainSpawn = new Location(w, dataYml.getDouble("spawn.x"), dataYml.getDouble("spawn.y"), dataYml.getDouble("spawn.z"), (float)dataYml.getDouble("spawn.yaw", (double)0.0F), (float)dataYml.getDouble("spawn.pitch", (double)0.0F));
         }
      }

      YamlConfiguration arenasYml = arenasFile.exists() ? YamlConfiguration.loadConfiguration(arenasFile) : dataYml;
      ArenaManager am = this.plugin.getArenaManager();
      ConfigurationSection arenasSec = arenasYml.getConfigurationSection("arenas");
      if (arenasSec != null) {
         for(String id : arenasSec.getKeys(false)) {
            Arena a = Arena.loadFrom(id, arenasSec.getConfigurationSection(id));
            if (a != null) {
               am.loadArena(a);
            }
         }
      }

      YamlConfiguration kitsYml = kitsFile.exists() ? YamlConfiguration.loadConfiguration(kitsFile) : dataYml;
      KitManager km = this.plugin.getKitManager();
      ConfigurationSection kitsSec = kitsYml.getConfigurationSection("kits");
      if (kitsSec != null) {
         for(String id : kitsSec.getKeys(false)) {
            Kit k = Kit.loadFrom(id, kitsSec.getConfigurationSection(id));
            if (k != null) {
               km.loadKit(k);
            }
         }
      }

      if (kitsYml.contains("links")) {
         Map<String, String> links = new HashMap();
         ConfigurationSection linksSec = kitsYml.getConfigurationSection("links");
         if (linksSec != null) {
            for(String kitId : linksSec.getKeys(false)) {
               links.put(kitId, linksSec.getString(kitId));
            }
         }

         km.setLinks(links);
      }

      this.spawnOnNextJoin.clear();
      if (dataYml.contains("spawn-on-next-join")) {
         for(String s : dataYml.getStringList("spawn-on-next-join")) {
            try {
               this.spawnOnNextJoin.add(UUID.fromString(s));
            } catch (IllegalArgumentException var25) {
            }
         }
      }

      this.playerKitLayouts.clear();
      ConfigurationSection pkSec = dataYml.getConfigurationSection("player-kits");
      if (pkSec != null) {
         for(String uuidKey : pkSec.getKeys(false)) {
            try {
               UUID uuid = UUID.fromString(uuidKey);
               ConfigurationSection pkKitsSec = pkSec.getConfigurationSection(uuidKey);
               if (pkKitsSec != null) {
                  Map<String, ItemStack[]> kitMap = new HashMap();

                  for(String kitId : pkKitsSec.getKeys(false)) {
                     List<?> list = pkKitsSec.getList(kitId + ".contents");
                     if (list != null && !list.isEmpty()) {
                        ItemStack[] arr = new ItemStack[Math.min(36, list.size())];

                        for(int i = 0; i < arr.length; ++i) {
                           Object o = list.get(i);
                           if (o instanceof ItemStack) {
                              ItemStack it = (ItemStack)o;
                              arr[i] = it.getType().isAir() ? null : it.clone();
                           } else {
                              arr[i] = null;
                           }
                        }

                        kitMap.put(kitId.toLowerCase(Locale.ROOT).replace(" ", "_"), arr);
                     }
                  }

                  if (!kitMap.isEmpty()) {
                     this.playerKitLayouts.put(uuid, kitMap);
                  }
               }
            } catch (IllegalArgumentException var26) {
            }
         }
      }

   }

   public void save() {
      File folder = this.plugin.getDataFolder();
      if (!folder.exists()) {
         folder.mkdirs();
      }

      YamlConfiguration dataYml = new YamlConfiguration();
      YamlConfiguration arenasYml = new YamlConfiguration();
      YamlConfiguration kitsYml = new YamlConfiguration();
      if (this.mainSpawn != null && this.mainSpawn.getWorld() != null) {
         dataYml.set("spawn.world", this.mainSpawn.getWorld().getName());
         dataYml.set("spawn.x", this.mainSpawn.getX());
         dataYml.set("spawn.y", this.mainSpawn.getY());
         dataYml.set("spawn.z", this.mainSpawn.getZ());
         dataYml.set("spawn.yaw", (double)this.mainSpawn.getYaw());
         dataYml.set("spawn.pitch", (double)this.mainSpawn.getPitch());
      }

      ArenaManager am = this.plugin.getArenaManager();

      for(Arena a : am.getArenas()) {
         a.saveTo(arenasYml.createSection("arenas." + a.getId()));
      }

      KitManager km = this.plugin.getKitManager();

      for(Kit k : km.getKits()) {
         k.saveTo(kitsYml.createSection("kits." + k.getId()));
      }

      for(Map.Entry<String, String> e : km.getLinks().entrySet()) {
         kitsYml.set("links." + (String)e.getKey(), e.getValue());
      }

      dataYml.set("spawn-on-next-join", this.spawnOnNextJoin.stream().map(UUID::toString).collect(Collectors.toList()));

      for(Map.Entry<UUID, Map<String, ItemStack[]>> e : this.playerKitLayouts.entrySet()) {
         String uuidKey = ((UUID)e.getKey()).toString();

         for(Map.Entry<String, ItemStack[]> kitEntry : ((Map)e.getValue()).entrySet()) {
            dataYml.set("player-kits." + uuidKey + "." + (String)kitEntry.getKey() + ".contents", kitEntry.getValue());
         }
      }

      try {
         dataYml.save(new File(folder, "data.yml"));
      } catch (IOException ex) {
         this.plugin.getLogger().log(Level.SEVERE, "Failed to save data.yml", ex);
      }

      try {
         arenasYml.save(new File(folder, "arenas.yml"));
      } catch (IOException ex) {
         this.plugin.getLogger().log(Level.SEVERE, "Failed to save arenas.yml", ex);
      }

      try {
         kitsYml.save(new File(folder, "kits.yml"));
      } catch (IOException ex) {
         this.plugin.getLogger().log(Level.SEVERE, "Failed to save kits.yml", ex);
      }

   }
}
