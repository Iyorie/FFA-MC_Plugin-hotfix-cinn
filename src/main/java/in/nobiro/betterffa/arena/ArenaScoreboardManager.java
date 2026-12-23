package in.nobiro.betterffa.arena;

import in.nobiro.betterffa.BetterFFA;
import in.nobiro.betterffa.kit.Kit;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.RenderType;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

public class ArenaScoreboardManager {
   private static final MiniMessage MINI = MiniMessage.miniMessage();
   private static final String OBJECTIVE_NAME = "ffa_arena";
   private static final int MAX_TOP = 5;
   private static final String ENTRY_KIT = "§0§k";
   private static final String ENTRY_HEADER = "§0§t";
   private static final String[] ENTRY_TOP = new String[]{"§0§1", "§0§2", "§0§3", "§0§4", "§0§5"};
   private static final String TEAM_KIT = "sb_kit";
   private static final String TEAM_HEADER = "sb_head";
   private static final String[] TEAM_TOP = new String[]{"sb_1", "sb_2", "sb_3", "sb_4", "sb_5"};
   private final BetterFFA plugin;

   public ArenaScoreboardManager(BetterFFA plugin) {
      this.plugin = plugin;
   }

   public void show(Player player, Arena arena) {
      if (player != null && arena != null) {
         this.plugin.getServer().getScheduler().runTaskLater(this.plugin, () -> this.doShow(player, arena), 3L);
      }
   }

   private void doShow(Player player, Arena arena) {
      if (player.isOnline() && this.plugin.getArenaManager().getPlayerArena(player) != null) {
         Scoreboard board = Bukkit.getScoreboardManager().getNewScoreboard();
         Objective obj = board.registerNewObjective("ffa_arena", Criteria.DUMMY, LegacyComponentSerializer.legacySection().serialize(MINI.deserialize("<gold>FFA</gold>")), RenderType.INTEGER);
         obj.setDisplaySlot(DisplaySlot.SIDEBAR);
         obj.getScore("§0§k").setScore(10);
         obj.getScore("§0§t").setScore(9);

         for(int i = 0; i < 5; ++i) {
            obj.getScore(ENTRY_TOP[i]).setScore(8 - i);
         }

         this.registerTeams(board);
         player.setScoreboard(board);
         this.update(player, arena);
      }
   }

   private void registerTeams(Scoreboard board) {
      board.registerNewTeam("sb_kit").addEntry("§0§k");
      board.registerNewTeam("sb_head").addEntry("§0§t");

      for(int i = 0; i < 5; ++i) {
         board.registerNewTeam(TEAM_TOP[i]).addEntry(ENTRY_TOP[i]);
      }

   }

   public void update(Player player, Arena arena) {
      if (player != null && arena != null) {
         Scoreboard board = player.getScoreboard();
         if (board != null && board.getObjective("ffa_arena") != null) {
            String kitId = this.plugin.getArenaManager().getPlayerKitId(player);
            String kitName = "-";
            if (kitId != null) {
               Kit k = this.plugin.getKitManager().getKit(kitId);
               kitName = k != null ? k.getDisplayName() : kitId;
            }

            Component kitPrefix = MINI.deserialize("<gray>Kit: </gray>");
            Component kitSuffix = Component.text(truncate(kitName, 16));
            Team kitTeam = board.getTeam("sb_kit");
            if (kitTeam != null) {
               kitTeam.prefix(kitPrefix);
               kitTeam.suffix(kitSuffix);
            }

            Component headerPrefix = MINI.deserialize("<yellow>Top 5 </yellow><gray>(kills)</gray>");
            Team headerTeam = board.getTeam("sb_head");
            if (headerTeam != null) {
               headerTeam.prefix(headerPrefix);
               headerTeam.suffix(Component.empty());
            }

            List<Map.Entry<UUID, Integer>> top = this.plugin.getArenaManager().getTopKillers(arena, 5);

            for(int i = 0; i < 5; ++i) {
               Team t = board.getTeam(TEAM_TOP[i]);
               if (t != null) {
                  if (i < top.size()) {
                     Map.Entry<UUID, Integer> e = (Map.Entry)top.get(i);
                     String name = Bukkit.getOfflinePlayer((UUID)e.getKey()).getName();
                     if (name == null) {
                        name = "?";
                     }

                     int kills = (Integer)e.getValue();
                     t.prefix(((TextComponent)Component.text("#" + (i + 1) + " ").color(NamedTextColor.GRAY)).append(Component.text(truncate(name, 12)).color(NamedTextColor.WHITE)));
                     t.suffix(Component.text(" ").append(Component.text(kills).color(NamedTextColor.GREEN)));
                  } else {
                     t.prefix(Component.empty());
                     t.suffix(Component.empty());
                  }
               }
            }

         }
      }
   }

   public void updateArena(Arena arena) {
      if (arena != null) {
         for(Player online : Bukkit.getOnlinePlayers()) {
            if (arena.equals(this.plugin.getArenaManager().getPlayerArena(online))) {
               this.update(online, arena);
            }
         }

      }
   }

   public void hide(Player player) {
      if (player != null) {
         player.setScoreboard(Bukkit.getScoreboardManager().getMainScoreboard());
      }
   }

   private static String truncate(String s, int maxLen) {
      if (s == null) {
         return "";
      } else {
         return s.length() <= maxLen ? s : s.substring(0, maxLen);
      }
   }
}
