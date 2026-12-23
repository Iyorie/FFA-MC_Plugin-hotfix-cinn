package in.nobiro.betterffa.wand;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.block.Block;

public class WandSelection {
   private static final Map<UUID, Location> pos1 = new HashMap();
   private static final Map<UUID, Location> pos2 = new HashMap();
   private static final Set<UUID> enabled = new HashSet();

   public static void enable(UUID player) {
      enabled.add(player);
   }

   public static void disable(UUID player) {
      enabled.remove(player);
   }

   public static boolean isEnabled(UUID player) {
      return enabled.contains(player);
   }

   public static void setPos1(UUID player, Block block) {
      pos1.put(player, block.getLocation());
   }

   public static void setPos2(UUID player, Block block) {
      pos2.put(player, block.getLocation());
   }

   public static Location getPos1(UUID player) {
      return (Location)pos1.get(player);
   }

   public static Location getPos2(UUID player) {
      return (Location)pos2.get(player);
   }

   public static boolean hasSelection(UUID player) {
      return pos1.containsKey(player) && pos2.containsKey(player);
   }

   public static void clear(UUID player) {
      pos1.remove(player);
      pos2.remove(player);
      enabled.remove(player);
   }

   public static int getMinX(UUID player) {
      Location a = (Location)pos1.get(player);
      Location b = (Location)pos2.get(player);
      return a != null && b != null ? Math.min(a.getBlockX(), b.getBlockX()) : 0;
   }

   public static int getMinY(UUID player) {
      Location a = (Location)pos1.get(player);
      Location b = (Location)pos2.get(player);
      return a != null && b != null ? Math.min(a.getBlockY(), b.getBlockY()) : 0;
   }

   public static int getMinZ(UUID player) {
      Location a = (Location)pos1.get(player);
      Location b = (Location)pos2.get(player);
      return a != null && b != null ? Math.min(a.getBlockZ(), b.getBlockZ()) : 0;
   }

   public static int getMaxX(UUID player) {
      Location a = (Location)pos1.get(player);
      Location b = (Location)pos2.get(player);
      return a != null && b != null ? Math.max(a.getBlockX(), b.getBlockX()) : 0;
   }

   public static int getMaxY(UUID player) {
      Location a = (Location)pos1.get(player);
      Location b = (Location)pos2.get(player);
      return a != null && b != null ? Math.max(a.getBlockY(), b.getBlockY()) : 0;
   }

   public static int getMaxZ(UUID player) {
      Location a = (Location)pos1.get(player);
      Location b = (Location)pos2.get(player);
      return a != null && b != null ? Math.max(a.getBlockZ(), b.getBlockZ()) : 0;
   }

   public static String getWorldName(UUID player) {
      Location a = (Location)pos1.get(player);
      return a != null && a.getWorld() != null ? a.getWorld().getName() : null;
   }
}
