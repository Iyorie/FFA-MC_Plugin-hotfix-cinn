package in.nobiro.betterffa.util;

import in.nobiro.betterffa.config.Config;
import java.util.Map;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class Messages {
   private static final MiniMessage MINI = MiniMessage.miniMessage();
   private static Config config;

   public static void init(Config c) {
      config = c;
   }

   public static Component format(String messageKey, Map<String, String> placeholders) {
      String raw = config.getMessage(messageKey, placeholders);
      String var10000 = config.getMessage("prefix");
      String withPrefix = var10000 + raw;
      return MINI.deserialize(withPrefix);
   }

   public static void sendPlain(CommandSender sender, String messageKey, Map<String, String> placeholders) {
      sender.sendMessage(MINI.deserialize(config.getMessage(messageKey, placeholders)));
   }

   public static Component format(String messageKey) {
      return format(messageKey, (Map)null);
   }

   public static void send(CommandSender sender, String messageKey) {
      sender.sendMessage(format(messageKey));
   }

   public static void send(CommandSender sender, String messageKey, Map<String, String> placeholders) {
      sender.sendMessage(format(messageKey, placeholders));
   }

   public static void send(Player player, String messageKey) {
      player.sendMessage(format(messageKey));
   }

   public static void send(Player player, String messageKey, Map<String, String> placeholders) {
      player.sendMessage(format(messageKey, placeholders));
   }
}
