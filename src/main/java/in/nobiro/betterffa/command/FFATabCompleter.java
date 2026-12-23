package in.nobiro.betterffa.command;

import in.nobiro.betterffa.BetterFFA;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class FFATabCompleter implements TabCompleter {
   private final BetterFFA plugin;
   private static final List<String> ROOT = Arrays.asList("join", "leave", "create", "setup", "delete", "kit", "link", "setspawn", "wand", "reload", "reset", "info");
   private static final List<String> CREATE_SUB = Collections.singletonList("arena");
   private static final List<String> SETUP_SUB = Collections.singletonList("arena");
   private static final List<String> DELETE_SUB = Collections.singletonList("arena");
   private static final List<String> KIT_SUB = Arrays.asList("create", "setitems", "edit", "list", "delete");
   private static final List<String> SETUP_ACTIONS = Arrays.asList("spawn", "snapshot", "reset", "break", "place", "explosions", "fluid", "fire", "teleport");
   private static final List<String> ON_OFF = Arrays.asList("on", "off");

   public FFATabCompleter(BetterFFA plugin) {
      this.plugin = plugin;
   }

   public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, @NotNull String[] args) {
      if (args.length == 0) {
         return ROOT;
      } else if (args.length == 1) {
         return this.filter(ROOT, args[0]);
      } else {
         String sub = args[0].toLowerCase();
         boolean admin = sender.hasPermission("betterffa.admin");
         switch (sub) {
            case "reset":
               if (!admin) {
                  return Collections.emptyList();
               } else if (args.length == 2) {
                  return this.filter(new ArrayList<String>(this.plugin.getArenaManager().getArenaIds()), args[1]);
               } else {
                  if (args.length == 3) {
                     return this.filter(Collections.singletonList("cancel"), args[2]);
                  }

                  return Collections.emptyList();
               }
            case "info":
               if (admin && args.length == 2) {
                  return this.filter(new ArrayList<String>(this.plugin.getArenaManager().getArenaIds()), args[1]);
               }

               return Collections.emptyList();
            case "join":
               if (args.length == 2) {
                  return this.filter(new ArrayList(this.plugin.getKitManager().getKitIds()), args[1]);
               }

               return Collections.emptyList();
            case "leave":
            case "setspawn":
            case "wand":
            case "reload":
               return Collections.emptyList();
            case "create":
               if (!admin) {
                  return Collections.emptyList();
               } else if (args.length == 2) {
                  return this.filter(CREATE_SUB, args[1]);
               } else {
                  if (args.length == 3 && "arena".equals(args[1])) {
                     return Collections.singletonList("<arena_name>");
                  }

                  return Collections.emptyList();
               }
            case "setup":
               if (!admin) {
                  return Collections.emptyList();
               } else if (args.length == 2) {
                  return this.filter(SETUP_SUB, args[1]);
               } else if (args.length == 3 && "arena".equals(args[1])) {
                  return this.filter(new ArrayList(this.plugin.getArenaManager().getArenaIds()), args[2]);
               } else if (args.length == 4 && "arena".equals(args[1])) {
                  return this.filter(SETUP_ACTIONS, args[3]);
               } else {
                  if (args.length == 5 && "arena".equals(args[1])) {
                     String action = args[3].toLowerCase();
                     if ("teleport".equals(action)) {
                        return this.filter(Arrays.asList("on", "off", "default"), args[4]);
                     }

                     if (!"spawn".equals(action) && !"snapshot".equals(action)) {
                        return this.filter(ON_OFF, args[4]);
                     }
                  }

                  if (args.length == 6 && "arena".equals(args[1])) {
                     String action = args[3].toLowerCase();
                     if ("reset".equals(action)) {
                        return Collections.singletonList("<minutes>");
                     }
                  }

                  return Collections.emptyList();
               }
            case "delete":
               if (!admin) {
                  return Collections.emptyList();
               } else if (args.length == 2) {
                  return this.filter(DELETE_SUB, args[1]);
               } else {
                  if (args.length == 3 && "arena".equals(args[1])) {
                     return this.filter(new ArrayList(this.plugin.getArenaManager().getArenaIds()), args[2]);
                  }

                  return Collections.emptyList();
               }
            case "kit":
               if (!admin && !sender.hasPermission("betterffa.kit.edit")) {
                  return Collections.emptyList();
               } else if (args.length == 2) {
                  return this.filter(KIT_SUB, args[1]);
               } else {
                  if (args.length == 3) {
                     if ("create".equals(args[1])) {
                        return Collections.singletonList("<kit_name>");
                     }

                     if ("setitems".equals(args[1]) || "edit".equals(args[1]) || "delete".equals(args[1])) {
                        return this.filter(new ArrayList(this.plugin.getKitManager().getKitIds()), args[2]);
                     }
                  }

                  return Collections.emptyList();
               }
            case "link":
               if (!admin) {
                  return Collections.emptyList();
               } else if (args.length == 2) {
                  return this.filter(new ArrayList(this.plugin.getKitManager().getKitIds()), args[1]);
               } else {
                  if (args.length == 3) {
                     return this.filter(new ArrayList(this.plugin.getArenaManager().getArenaIds()), args[2]);
                  }

                  return Collections.emptyList();
               }
            default:
               return Collections.emptyList();
         }
      }
   }

   private List<String> filter(List<String> options, String input) {
      String lower = input.toLowerCase();
      return (List)options.stream().filter((s) -> s.toLowerCase().startsWith(lower)).collect(Collectors.toList());
   }
}
