package in.nobiro.betterffa.arena;

import java.util.Objects;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;

public class Arena {
   private final String id;
   private String worldName;
   private int minX;
   private int minY;
   private int minZ;
   private int maxX;
   private int maxY;
   private int maxZ;
   private Location spawn;
   private boolean regionDefined;
   private boolean setupComplete;
   private boolean restorationEnabled = true;
   private int restorationIntervalMinutes = -1;
   private boolean allowBlockBreak = true;
   private boolean allowBlockPlace = true;
   private boolean arenaBreakableByExplosions = true;
   private Boolean teleportOnReset = null;
   private boolean allowFluidFlow = true;
   private boolean allowFireSpread = true;

   public Arena(String id) {
      this.id = id;
      this.regionDefined = false;
      this.setupComplete = false;
   }

   public String getId() {
      return this.id;
   }

   public String getWorldName() {
      return this.worldName;
   }

   public void setWorldName(String worldName) {
      this.worldName = worldName;
   }

   public void setBounds(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
      this.minX = Math.min(minX, maxX);
      this.minY = Math.min(minY, maxY);
      this.minZ = Math.min(minZ, maxZ);
      this.maxX = Math.max(minX, maxX);
      this.maxY = Math.max(minY, maxY);
      this.maxZ = Math.max(minZ, maxZ);
      this.regionDefined = true;
   }

   public int getMinX() {
      return this.minX;
   }

   public int getMinY() {
      return this.minY;
   }

   public int getMinZ() {
      return this.minZ;
   }

   public int getMaxX() {
      return this.maxX;
   }

   public int getMaxY() {
      return this.maxY;
   }

   public int getMaxZ() {
      return this.maxZ;
   }

   public boolean isRegionDefined() {
      return this.regionDefined && this.worldName != null;
   }

   public Location getSpawn() {
      return this.spawn;
   }

   public void setSpawn(Location spawn) {
      this.spawn = spawn != null ? spawn.clone() : null;
   }

   public boolean isSetupComplete() {
      return this.setupComplete;
   }

   public void setSetupComplete(boolean setupComplete) {
      this.setupComplete = setupComplete;
   }

   public boolean isRestorationEnabled() {
      return this.restorationEnabled;
   }

   public void setRestorationEnabled(boolean restorationEnabled) {
      this.restorationEnabled = restorationEnabled;
   }

   public int getRestorationIntervalMinutes() {
      return this.restorationIntervalMinutes;
   }

   public void setRestorationIntervalMinutes(int restorationIntervalMinutes) {
      this.restorationIntervalMinutes = restorationIntervalMinutes;
   }

   public boolean isAllowBlockBreak() {
      return this.allowBlockBreak;
   }

   public void setAllowBlockBreak(boolean allowBlockBreak) {
      this.allowBlockBreak = allowBlockBreak;
   }

   public boolean isAllowBlockPlace() {
      return this.allowBlockPlace;
   }

   public void setAllowBlockPlace(boolean allowBlockPlace) {
      this.allowBlockPlace = allowBlockPlace;
   }

   public boolean isArenaBreakableByExplosions() {
      return this.arenaBreakableByExplosions;
   }

   public void setArenaBreakableByExplosions(boolean arenaBreakableByExplosions) {
      this.arenaBreakableByExplosions = arenaBreakableByExplosions;
   }

   public Boolean getTeleportOnReset() {
      return this.teleportOnReset;
   }

   public void setTeleportOnReset(Boolean teleportOnReset) {
      this.teleportOnReset = teleportOnReset;
   }

   public boolean isAllowFluidFlow() {
      return this.allowFluidFlow;
   }

   public void setAllowFluidFlow(boolean allowFluidFlow) {
      this.allowFluidFlow = allowFluidFlow;
   }

   public boolean isAllowFireSpread() {
      return this.allowFireSpread;
   }

   public void setAllowFireSpread(boolean allowFireSpread) {
      this.allowFireSpread = allowFireSpread;
   }

   public boolean contains(World world, int x, int y, int z) {
      if (this.worldName != null && world.getName().equals(this.worldName)) {
         return x >= this.minX && x <= this.maxX && y >= this.minY && y <= this.maxY && z >= this.minZ && z <= this.maxZ;
      } else {
         return false;
      }
   }

   public World getWorld() {
      return this.worldName == null ? null : Bukkit.getWorld(this.worldName);
   }

   public void saveTo(ConfigurationSection section) {
      section.set("world", this.worldName);
      section.set("minX", this.minX);
      section.set("minY", this.minY);
      section.set("minZ", this.minZ);
      section.set("maxX", this.maxX);
      section.set("maxY", this.maxY);
      section.set("maxZ", this.maxZ);
      section.set("regionDefined", this.regionDefined);
      section.set("setupComplete", this.setupComplete);
      section.set("options.restorationEnabled", this.restorationEnabled);
      section.set("options.restorationIntervalMinutes", this.restorationIntervalMinutes);
      section.set("options.allowBlockBreak", this.allowBlockBreak);
      section.set("options.allowBlockPlace", this.allowBlockPlace);
      section.set("options.arenaBreakableByExplosions", this.arenaBreakableByExplosions);
      section.set("options.teleportOnReset", this.teleportOnReset);
      section.set("options.allowFluidFlow", this.allowFluidFlow);
      section.set("options.allowFireSpread", this.allowFireSpread);
      if (this.spawn != null) {
         section.set("spawn.world", this.spawn.getWorld().getName());
         section.set("spawn.x", this.spawn.getX());
         section.set("spawn.y", this.spawn.getY());
         section.set("spawn.z", this.spawn.getZ());
         section.set("spawn.yaw", (double)this.spawn.getYaw());
         section.set("spawn.pitch", (double)this.spawn.getPitch());
      }

   }

   public static Arena loadFrom(String id, ConfigurationSection section) {
      Arena a = new Arena(id);
      a.worldName = section.getString("world");
      a.minX = section.getInt("minX");
      a.minY = section.getInt("minY");
      a.minZ = section.getInt("minZ");
      a.maxX = section.getInt("maxX");
      a.maxY = section.getInt("maxY");
      a.maxZ = section.getInt("maxZ");
      a.regionDefined = section.getBoolean("regionDefined", a.worldName != null);
      a.setupComplete = section.getBoolean("setupComplete", false);
      a.restorationEnabled = section.getBoolean("options.restorationEnabled", true);
      a.restorationIntervalMinutes = section.getInt("options.restorationIntervalMinutes", -1);
      a.allowBlockBreak = section.getBoolean("options.allowBlockBreak", true);
      a.allowBlockPlace = section.getBoolean("options.allowBlockPlace", true);
      a.arenaBreakableByExplosions = section.getBoolean("options.arenaBreakableByExplosions", true);
      if (section.contains("options.teleportOnReset")) {
         a.teleportOnReset = section.getBoolean("options.teleportOnReset");
      }

      a.allowFluidFlow = section.getBoolean("options.allowFluidFlow", true);
      a.allowFireSpread = section.getBoolean("options.allowFireSpread", true);
      if (section.contains("spawn.world")) {
         World w = Bukkit.getWorld((String)Objects.requireNonNull(section.getString("spawn.world")));
         if (w != null) {
            a.spawn = new Location(w, section.getDouble("spawn.x"), section.getDouble("spawn.y"), section.getDouble("spawn.z"), (float)section.getDouble("spawn.yaw", (double)0.0F), (float)section.getDouble("spawn.pitch", (double)0.0F));
         }
      }

      return a;
   }
}
