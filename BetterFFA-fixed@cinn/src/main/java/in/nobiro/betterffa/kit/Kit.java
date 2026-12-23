package in.nobiro.betterffa.kit;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public class Kit {
   private final String id;
   private String displayName;
   private ItemStack[] contents;
   private ItemStack[] armor;
   private ItemStack offhand;

   public Kit(String id) {
      this.id = id;
      this.displayName = id;
      this.contents = new ItemStack[0];
      this.armor = new ItemStack[0];
   }

   public String getId() {
      return this.id;
   }

   public String getDisplayName() {
      return this.displayName;
   }

   public void setDisplayName(String displayName) {
      this.displayName = displayName;
   }

   public ItemStack[] getContents() {
      return this.contents == null ? new ItemStack[0] : this.contents;
   }

   public void setContents(ItemStack[] contents) {
      this.contents = contents == null ? new ItemStack[0] : contents;
   }

   public ItemStack[] getArmor() {
      return this.armor == null ? new ItemStack[0] : this.armor;
   }

   public void setArmor(ItemStack[] armor) {
      this.armor = armor == null ? new ItemStack[0] : armor;
   }

   public void setFromPlayerInventory(ItemStack[] invContents, ItemStack[] armorContents, ItemStack offhandItem) {
      this.contents = copyContents(invContents);
      this.armor = copyArmor(armorContents);
      this.offhand = copyOffhand(offhandItem);
   }

   public void applyToPlayer(Player player) {
      this.applyToPlayer(player, (ItemStack[])null);
   }

   public void applyToPlayer(Player player, ItemStack[] overrideContents) {
      player.getInventory().clear();
      ItemStack[] c = overrideContents != null ? overrideContents : this.getContents();

      for(int i = 0; i < Math.min(c.length, 36); ++i) {
         if (c[i] != null && !c[i].getType().isAir()) {
            player.getInventory().setItem(i, c[i].clone());
         }
      }

      ItemStack[] a = this.getArmor();
      if (a.length >= 4) {
         if (a[3] != null && !a[3].getType().isAir()) {
            player.getInventory().setHelmet(a[3].clone());
         }

         if (a[2] != null && !a[2].getType().isAir()) {
            player.getInventory().setChestplate(a[2].clone());
         }

         if (a[1] != null && !a[1].getType().isAir()) {
            player.getInventory().setLeggings(a[1].clone());
         }

         if (a[0] != null && !a[0].getType().isAir()) {
            player.getInventory().setBoots(a[0].clone());
         }
      }

      if (this.offhand != null && !this.offhand.getType().isAir()) {
         player.getInventory().setItemInOffHand(this.offhand.clone());
      }

      player.updateInventory();
   }

   private static ItemStack[] copyContents(ItemStack[] invContents) {
      ItemStack[] out = new ItemStack[36];
      if (invContents == null) {
         return out;
      } else {
         for(int i = 0; i < Math.min(invContents.length, 36); ++i) {
            ItemStack it = invContents[i];
            if (it != null && !it.getType().isAir()) {
               out[i] = it.clone();
            }
         }

         return out;
      }
   }

   private static ItemStack[] copyArmor(ItemStack[] armorContents) {
      ItemStack[] out = new ItemStack[4];
      if (armorContents == null) {
         return out;
      } else {
         for(int i = 0; i < Math.min(armorContents.length, 4); ++i) {
            ItemStack it = armorContents[i];
            if (it != null && !it.getType().isAir()) {
               out[i] = it.clone();
            }
         }

         return out;
      }
   }

   private static ItemStack copyOffhand(ItemStack item) {
      return item != null && !item.getType().isAir() ? item.clone() : null;
   }

   public void saveTo(ConfigurationSection section) {
      section.set("displayName", this.displayName);
      section.set("contents", serializeItemStacks(this.contents));
      section.set("armor", serializeItemStacks(this.armor));
      if (this.offhand != null && !this.offhand.getType().isAir()) {
         section.set("offhand", this.offhand.clone());
      } else {
         section.set("offhand", (Object)null);
      }

   }

   public static Kit loadFrom(String id, ConfigurationSection section) {
      Kit k = new Kit(id);
      k.displayName = section.getString("displayName", id);
      k.contents = deserializeItemStacks(section.getList("contents"));
      k.armor = deserializeItemStacks(section.getList("armor"));
      ItemStack rawOff = section.getItemStack("offhand");
      if (rawOff != null && !rawOff.getType().isAir()) {
         k.offhand = rawOff.clone();
      }

      return k;
   }

   private static Object serializeItemStacks(ItemStack[] items) {
      if (items != null && items.length != 0) {
         List<Map<String, Object>> list = new ArrayList();

         for(ItemStack stack : items) {
            if (stack != null && !stack.getType().isAir()) {
               list.add(stack.serialize());
            } else {
               list.add((Object)null);
            }
         }

         return list;
      } else {
         return null;
      }
   }

   private static ItemStack[] deserializeItemStacks(List<?> list) {
      if (list != null && !list.isEmpty()) {
         ItemStack[] out = new ItemStack[list.size()];

         for(int idx = 0; idx < list.size(); ++idx) {
            Object o = list.get(idx);
            if (o instanceof Map) {
               try {
                  out[idx] = ItemStack.deserialize((Map)o);
               } catch (Exception var5) {
                  out[idx] = null;
               }
            } else {
               out[idx] = null;
            }
         }

         return out;
      } else {
         return new ItemStack[0];
      }
   }
}
