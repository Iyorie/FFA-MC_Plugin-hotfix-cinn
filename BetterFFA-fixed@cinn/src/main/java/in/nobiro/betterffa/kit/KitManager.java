package in.nobiro.betterffa.kit;

import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class KitManager {
   private final Map<String, Kit> kits = new ConcurrentHashMap();
   private final Map<String, String> kitToArena = new ConcurrentHashMap();

   public Kit createKit(String id) {
      id = id.toLowerCase(Locale.ROOT).replace(" ", "_");
      if (this.kits.containsKey(id)) {
         return null;
      } else {
         Kit k = new Kit(id);
         this.kits.put(id, k);
         return k;
      }
   }

   public Kit getKit(String id) {
      return (Kit)this.kits.get(id == null ? null : id.toLowerCase(Locale.ROOT).replace(" ", "_"));
   }

   public void removeKit(String id) {
      id = id.toLowerCase(Locale.ROOT).replace(" ", "_");
      this.kits.remove(id);
      this.kitToArena.remove(id);
   }

   public void loadKit(Kit k) {
      if (k != null) {
         this.kits.put(k.getId(), k);
      }
   }

   public Collection<Kit> getKits() {
      return Collections.unmodifiableCollection(this.kits.values());
   }

   public Set<String> getKitIds() {
      return new HashSet(this.kits.keySet());
   }

   public void linkKitToArena(String kitId, String arenaId) {
      if (kitId != null) {
         kitId = kitId.toLowerCase(Locale.ROOT).replace(" ", "_");
         if (arenaId != null && !arenaId.isEmpty()) {
            this.kitToArena.put(kitId, arenaId.toLowerCase(Locale.ROOT).replace(" ", "_"));
         } else {
            this.kitToArena.remove(kitId);
         }

      }
   }

   public String getArenaForKit(String kitId) {
      return (String)this.kitToArena.get(kitId == null ? null : kitId.toLowerCase(Locale.ROOT).replace(" ", "_"));
   }

   public void setLink(String kitId, String arenaId) {
      this.linkKitToArena(kitId, arenaId);
   }

   public Map<String, String> getLinks() {
      return new HashMap(this.kitToArena);
   }

   public void setLinks(Map<String, String> links) {
      this.kitToArena.clear();
      if (links != null) {
         this.kitToArena.putAll(links);
      }

   }
}
