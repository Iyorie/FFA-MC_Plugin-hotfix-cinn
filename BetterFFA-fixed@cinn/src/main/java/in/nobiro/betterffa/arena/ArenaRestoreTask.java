package in.nobiro.betterffa.arena;

import in.nobiro.betterffa.BetterFFA;
import org.bukkit.scheduler.BukkitRunnable;

public class ArenaRestoreTask extends BukkitRunnable {
   private final BetterFFA plugin;

   public ArenaRestoreTask(BetterFFA plugin) {
      this.plugin = plugin;
   }

   public void run() {
      for(Arena arena : this.plugin.getArenaManager().getArenas()) {
         this.plugin.getArenaManager().maybeRestoreArena(arena);
      }

   }
}
