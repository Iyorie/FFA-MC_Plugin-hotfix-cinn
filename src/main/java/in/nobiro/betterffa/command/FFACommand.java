package in.nobiro.betterffa.command;

import in.nobiro.betterffa.BetterFFA;
import in.nobiro.betterffa.arena.Arena;
import in.nobiro.betterffa.arena.ArenaManager;
import in.nobiro.betterffa.kit.Kit;
import in.nobiro.betterffa.kit.KitManager;
import in.nobiro.betterffa.util.Messages;
import in.nobiro.betterffa.wand.WandSelection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.attribute.Attribute;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.jetbrains.annotations.NotNull;

public class FFACommand implements CommandExecutor {
   private final BetterFFA plugin;

   public FFACommand(BetterFFA plugin) {
      this.plugin = plugin;
   }

   public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
      if (args.length == 0) {
         this.sendUsage(sender);
         return true;
      } else {
         String sub = args[0];
         if (sub.isEmpty()) {
            this.sendUsage(sender);
            return true;
         } else {
            switch (sub.toLowerCase()) {
               case "join":
                  return this.cmdJoin(sender, args, label);
               case "leave":
                  return this.cmdLeave(sender);
               case "create":
                  return this.cmdCreate(sender, args);
               case "setup":
                  return this.cmdSetup(sender, args);
               case "delete":
                  return this.cmdDelete(sender, args);
               case "kit":
                  return this.cmdKit(sender, args);
               case "link":
                  return this.cmdLink(sender, args);
               case "setspawn":
                  return this.cmdSetspawn(sender);
               case "wand":
                  return this.cmdWand(sender);
               case "reload":
                  return this.cmdReload(sender);
               case "reset":
                  return this.cmdReset(sender, args);
               case "info":
                  return this.cmdInfo(sender, args);
               default:
                  this.sendUsage(sender);
                  return true;
            }
         }
      }
   }

   private boolean cmdJoin(CommandSender sender, String[] args, String label) {
      if (!(sender instanceof Player)) {
         Messages.send(sender, "player-only");
         return true;
      } else if (!sender.hasPermission("betterffa.join")) {
         Messages.send(sender, "no-permission");
         return true;
      } else if (args.length < 2) {
         Messages.send(sender, "usage", Map.of("usage", "/" + label + " join <kit>"));
         return true;
      } else {
         Player p = (Player)sender;
         String kitArg = args[1].toLowerCase().replace(" ", "_");
         KitManager km = this.plugin.getKitManager();
         Kit kit = km.getKit(kitArg);
         if (kit == null) {
            Messages.send(sender, "kit-not-found", Map.of("kit", kitArg));
            return true;
         } else {
            String arenaId = km.getArenaForKit(kitArg);
            if (arenaId != null && !arenaId.isEmpty()) {
               ArenaManager am = this.plugin.getArenaManager();
               if (am.isInArena(p)) {
                  Messages.send(sender, "join-already-in");
                  return true;
               } else {
                  Arena arena = am.getArena(arenaId);
                  if (arena != null && arena.isSetupComplete()) {
                     if (arena.getSpawn() == null) {
                        Messages.send(sender, "join-no-arena", Map.of("kit", kit.getDisplayName()));
                        return true;
                     } else {
                        am.setPlayerArena(p, arena);
                        am.setPlayerKit(p, kit.getId());
                        this.plugin.getArenaScoreboardManager().show(p, arena);
                        Location dest = arena.getSpawn();
                        p.teleport(dest);
                        if (p.getAttribute(Attribute.GENERIC_MAX_HEALTH) != null) {
                           p.setHealth(p.getAttribute(Attribute.GENERIC_MAX_HEALTH).getValue());
                        } else {
                           p.setHealth((double)20.0F);
                        }

                        p.setFoodLevel(20);
                        p.setSaturation(20.0F);
                        p.setExhaustion(0.0F);
                        this.plugin.getServer().getScheduler().runTask(this.plugin, () -> {
                           ItemStack[] layout = this.plugin.getDataManager().getPlayerKitContents(p.getUniqueId(), kit.getId());
                           kit.applyToPlayer(p, layout);
                        });
                        this.plugin.getServer().getScheduler().runTaskLater(this.plugin, () -> {
                           if (am.isInArena(p)) {
                              if (isInventoryMissingKit(p)) {
                                 ItemStack[] layout = this.plugin.getDataManager().getPlayerKitContents(p.getUniqueId(), kit.getId());
                                 kit.applyToPlayer(p, layout);
                              }

                           }
                        }, 10L);
                        Messages.send(sender, "join-success", Map.of("arena", arena.getId(), "kit", kit.getDisplayName()));
                        return true;
                     }
                  } else {
                     Messages.send(sender, "join-no-arena", Map.of("kit", kit.getDisplayName()));
                     return true;
                  }
               }
            } else {
               Messages.send(sender, "join-no-arena", Map.of("kit", kit.getDisplayName()));
               return true;
            }
         }
      }
   }

   private boolean cmdLeave(CommandSender sender) {
      if (!(sender instanceof Player)) {
         Messages.send(sender, "player-only");
         return true;
      } else if (!sender.hasPermission("betterffa.leave")) {
         Messages.send(sender, "no-permission");
         return true;
      } else {
         Player p = (Player)sender;
         ArenaManager am = this.plugin.getArenaManager();
         if (!am.isInArena(p)) {
            Messages.send(sender, "leave-not-in");
            return true;
         } else {
            this.plugin.getArenaScoreboardManager().hide(p);
            am.setPlayerArena(p, (Arena)null);
            p.getInventory().clear();
            p.getInventory().setArmorContents(new ItemStack[4]);
            p.getInventory().setItemInOffHand((ItemStack)null);
            p.updateInventory();
            Location spawn = this.plugin.getDataManager().getMainSpawn();
            if (spawn != null && spawn.getWorld() != null) {
               p.teleport(spawn);
            }

            Messages.send(sender, "leave-success");
            return true;
         }
      }
   }

   private boolean cmdCreate(CommandSender sender, String[] args) {
      if (!(sender instanceof Player)) {
         Messages.send(sender, "player-only");
         return true;
      } else if (!sender.hasPermission("betterffa.admin")) {
         Messages.send(sender, "no-permission");
         return true;
      } else if (args.length < 3) {
         Messages.send(sender, "usage", Map.of("usage", "/ffa create arena <name>"));
         return true;
      } else if (!args[1].equalsIgnoreCase("arena")) {
         Messages.send(sender, "usage", Map.of("usage", "/ffa create arena <name>"));
         return true;
      } else {
         String name = args[2].toLowerCase().replace(" ", "_");
         Arena a = this.plugin.getArenaManager().createArena(name);
         if (a == null) {
            Messages.send(sender, "arena-exists", Map.of("arena", name));
            return true;
         } else {
            this.plugin.getDataManager().save();
            Messages.send(sender, "arena-created", Map.of("arena", name));
            return true;
         }
      }
   }

   private boolean cmdSetup(CommandSender sender, String[] args) {
      if (!(sender instanceof Player)) {
         Messages.send(sender, "player-only");
         return true;
      } else if (!sender.hasPermission("betterffa.admin")) {
         Messages.send(sender, "no-permission");
         return true;
      } else if (args.length < 3) {
         Messages.send(sender, "usage", Map.of("usage", "/ffa setup arena <name> | /ffa setup arena <name> spawn | /ffa setup arena <name> <reset|break|place|explosions|fluid|fire|teleport> <on|off> [minutes]"));
         return true;
      } else if (!args[1].equalsIgnoreCase("arena")) {
         Messages.send(sender, "usage", Map.of("usage", "/ffa setup arena <name> | /ffa setup arena <name> spawn | /ffa setup arena <name> <reset|break|place|explosions|fluid|fire|teleport> <on|off> [minutes]"));
         return true;
      } else {
         String name = args[2].toLowerCase().replace(" ", "_");
         Arena a = this.plugin.getArenaManager().getArena(name);
         if (a == null) {
            Messages.send(sender, "arena-not-found", Map.of("arena", name));
            return true;
         } else {
            Player p = (Player)sender;
            boolean hasArg4 = args.length > 3;
            String arg4 = hasArg4 ? args[3].toLowerCase() : "";
            boolean setSpawn = "spawn".equalsIgnoreCase(arg4);
            if ("snapshot".equals(arg4)) {
               if (!a.isRegionDefined()) {
                  WandSelection.enable(p.getUniqueId());
                  Messages.send(sender, "setup-select-region", Map.of("arena", name));
                  return true;
               } else {
                  this.takeSnapshot(sender, a, name);
                  return true;
               }
            } else if (hasArg4 && !setSpawn) {
               if (args.length < 5) {
                  Messages.send(sender, "usage", Map.of("usage", "/ffa setup arena " + name + " <reset|break|place|explosions|fluid|fire|teleport> <on|off> [minutes]"));
                  return true;
               } else {
                  if ("teleport".equals(arg4) && args[4].equalsIgnoreCase("default")) {
                     a.setTeleportOnReset((Boolean)null);
                     this.plugin.getDataManager().save();
                     Messages.send(sender, "setup-option-set", Map.of("arena", name, "option", "teleport", "value", "default", "extra", ""));
                     return true;
                  }

                  Boolean onOff = parseOnOff(args[4]);
                  if (onOff == null) {
                     Messages.send(sender, "usage", Map.of("usage", "/ffa setup arena " + name + " " + arg4 + " <on|off>" + ("reset".equals(arg4) ? " [minutes]" : "")));
                     return true;
                  } else {
                     switch (arg4) {
                        case "reset":
                           a.setRestorationEnabled(onOff);
                           String extra = "";
                           if (onOff) {
                              if (args.length >= 6) {
                                 try {
                                    int minutes = Integer.parseInt(args[5]);
                                    if (minutes <= 0) {
                                       throw new NumberFormatException("minutes <= 0");
                                    }

                                    a.setRestorationIntervalMinutes(minutes);
                                    extra = " (" + minutes + "m)";
                                 } catch (NumberFormatException var14) {
                                    Messages.send(sender, "usage", Map.of("usage", "/ffa setup arena " + name + " reset on <minutes>"));
                                    return true;
                                 }
                              } else {
                                 a.setRestorationIntervalMinutes(-1);
                                 extra = " (global)";
                              }
                           }

                           this.plugin.getDataManager().save();
                           Messages.send(sender, "setup-option-set", Map.of("arena", name, "option", "reset", "value", onOff ? "on" : "off", "extra", extra));
                           return true;
                        case "break":
                           a.setAllowBlockBreak(onOff);
                           this.plugin.getDataManager().save();
                           Messages.send(sender, "setup-option-set", Map.of("arena", name, "option", "break", "value", onOff ? "on" : "off", "extra", ""));
                           return true;
                        case "place":
                           a.setAllowBlockPlace(onOff);
                           this.plugin.getDataManager().save();
                           Messages.send(sender, "setup-option-set", Map.of("arena", name, "option", "place", "value", onOff ? "on" : "off", "extra", ""));
                           return true;
                        case "explosions":
                           a.setArenaBreakableByExplosions(onOff);
                           this.plugin.getDataManager().save();
                           Messages.send(sender, "setup-option-set", Map.of("arena", name, "option", "explosions", "value", onOff ? "on" : "off", "extra", ""));
                           return true;
                        case "teleport":
                           a.setTeleportOnReset(onOff);
                           this.plugin.getDataManager().save();
                           Messages.send(sender, "setup-option-set", Map.of("arena", name, "option", "teleport", "value", onOff ? "on" : "off", "extra", ""));
                           return true;
                        case "fluid":
                           a.setAllowFluidFlow(onOff);
                           this.plugin.getDataManager().save();
                           Messages.send(sender, "setup-option-set", Map.of("arena", name, "option", "fluid", "value", onOff ? "on" : "off", "extra", ""));
                           return true;
                        case "fire":
                           a.setAllowFireSpread(onOff);
                           this.plugin.getDataManager().save();
                           Messages.send(sender, "setup-option-set", Map.of("arena", name, "option", "fire", "value", onOff ? "on" : "off", "extra", ""));
                           return true;
                        default:
                           Messages.send(sender, "usage", Map.of("usage", "/ffa setup arena " + name + " <reset|break|place|explosions|fluid|fire|teleport> <on|off> [minutes]"));
                           return true;
                     }
                  }
               }
            } else if (setSpawn) {
               if (!a.isRegionDefined()) {
                  WandSelection.enable(p.getUniqueId());
                  Messages.send(sender, "setup-select-region", Map.of("arena", name));
                  return true;
               } else {
                  if (a.getWorld() == null && p.getWorld() != null) {
                     a.setWorldName(p.getWorld().getName());
                  }

                  a.setSpawn(p.getLocation());
                  a.setSetupComplete(true);
                  this.plugin.getDataManager().save();
                  this.takeSnapshot(sender, a, name);
                  return true;
               }
            } else if (!WandSelection.hasSelection(p.getUniqueId())) {
               WandSelection.enable(p.getUniqueId());
               Messages.send(sender, "setup-select-region", Map.of("arena", name));
               return true;
            } else {
               String worldName = WandSelection.getWorldName(p.getUniqueId());
               if (worldName == null) {
                  Messages.send(sender, "setup-no-selection");
                  return true;
               } else {
                  a.setWorldName(worldName);
                  a.setBounds(WandSelection.getMinX(p.getUniqueId()), WandSelection.getMinY(p.getUniqueId()), WandSelection.getMinZ(p.getUniqueId()), WandSelection.getMaxX(p.getUniqueId()), WandSelection.getMaxY(p.getUniqueId()), WandSelection.getMaxZ(p.getUniqueId()));
                  WandSelection.clear(p.getUniqueId());
                  this.plugin.getDataManager().save();
                  Messages.send(sender, "setup-stand-spawn", Map.of("arena", name));
                  return true;
               }
            }
         }
      }
   }

   private void takeSnapshot(CommandSender sender, Arena arena, String name) {
      Messages.send(sender, "setup-snapshot-started", Map.of("arena", name));
      this.plugin.getArenaManager().captureSnapshot(arena, (ok) -> Messages.send(sender, ok ? "setup-complete" : "setup-snapshot-failed", Map.of("arena", name)));
   }

   private boolean cmdReset(CommandSender sender, String[] args) {
      if (!sender.hasPermission("betterffa.admin")) {
         Messages.send(sender, "no-permission");
         return true;
      } else if (args.length < 2) {
         Messages.send(sender, "usage", Map.of("usage", "/ffa reset <arena> [cancel]"));
         return true;
      } else {
         String name = args[1].toLowerCase().replace(" ", "_");
         ArenaManager am = this.plugin.getArenaManager();
         if (am.getArena(name) == null) {
            Messages.send(sender, "arena-not-found", Map.of("arena", name));
            return true;
         } else if (args.length >= 3 && args[2].equalsIgnoreCase("cancel")) {
            Messages.send(sender, am.cancelRestore(name) ? "reset-cancelled" : "reset-not-running", Map.of("arena", name));
            return true;
         } else {
            int result = am.resetNow(name);
            String key = result == 0 ? "reset-manual-started" : (result == 2 ? "reset-already-running" : "reset-not-ready");
            Messages.send(sender, key, Map.of("arena", name));
            return true;
         }
      }
   }

   private static String onOffText(boolean value) {
      return value ? "on" : "off";
   }

   private static String durationText(long seconds) {
      if (seconds < 60L) {
         return seconds + "s";
      } else if (seconds < 3600L) {
         return seconds / 60L + "m " + seconds % 60L + "s";
      } else {
         return seconds / 3600L + "h " + seconds % 3600L / 60L + "m";
      }
   }

   private void infoLine(CommandSender sender, String label, String value) {
      Messages.sendPlain(sender, "info-line", Map.of("label", label, "value", value));
   }

   private boolean cmdInfo(CommandSender sender, String[] args) {
      if (!sender.hasPermission("betterffa.admin")) {
         Messages.send(sender, "no-permission");
         return true;
      } else if (args.length < 2) {
         Messages.send(sender, "usage", Map.of("usage", "/ffa info <arena>"));
         return true;
      } else {
         String name = args[1].toLowerCase().replace(" ", "_");
         ArenaManager am = this.plugin.getArenaManager();
         Arena a = am.getArena(name);
         if (a == null) {
            Messages.send(sender, "arena-not-found", Map.of("arena", name));
            return true;
         } else {
            Messages.sendPlain(sender, "info-header", Map.of("arena", a.getId()));
            this.infoLine(sender, "World", a.getWorldName() == null ? "not set" : a.getWorldName());
            if (a.isRegionDefined()) {
               long size = ((long)a.getMaxX() - (long)a.getMinX() + 1L) * ((long)a.getMaxY() - (long)a.getMinY() + 1L) * ((long)a.getMaxZ() - (long)a.getMinZ() + 1L);
               this.infoLine(sender, "Region", a.getMinX() + ", " + a.getMinY() + ", " + a.getMinZ() + " to " + a.getMaxX() + ", " + a.getMaxY() + ", " + a.getMaxZ() + " (" + size + " blocks)");
            } else {
               this.infoLine(sender, "Region", "not set");
            }

            Location sp = a.getSpawn();
            this.infoLine(sender, "Spawn", sp == null ? "not set" : String.format(Locale.ROOT, "%.1f, %.1f, %.1f", sp.getX(), sp.getY(), sp.getZ()));
            this.infoLine(sender, "Setup complete", a.isSetupComplete() ? "yes" : "no");
            if (am.hasSnapshot(a)) {
               long modified = am.getSnapshotModified(a);
               String age = modified > 0L ? durationText(Math.max(0L, (System.currentTimeMillis() - modified) / 1000L)) + " ago" : "unknown age";
               this.infoLine(sender, "Snapshot", "saved, " + age + ", " + am.getSnapshotBytes(a) / 1024L + " KB");
            } else {
               this.infoLine(sender, "Snapshot", "NONE (run /ffa setup arena " + a.getId() + " snapshot)");
            }

            this.infoLine(sender, "State", am.isRestoring(a) ? "resetting" : (am.isCapturing(a) ? "taking snapshot" : "idle"));
            int interval = a.getRestorationIntervalMinutes() > 0 ? a.getRestorationIntervalMinutes() : this.plugin.getConfigManager().getRestorationIntervalMinutes();
            if (a.isRestorationEnabled() && interval > 0) {
               int next = am.getSecondsUntilReset(a);
               this.infoLine(sender, "Auto reset", "every " + interval + "m, next in " + (next < 0 ? "?" : durationText((long)next)));
            } else {
               this.infoLine(sender, "Auto reset", "off");
            }

            this.infoLine(sender, "Players inside", String.valueOf(am.countPlayers(a)));
            this.infoLine(sender, "Break / place / explosions", onOffText(a.isAllowBlockBreak()) + " / " + onOffText(a.isAllowBlockPlace()) + " / " + onOffText(a.isArenaBreakableByExplosions()));
            this.infoLine(sender, "Fluid flow / fire spread", onOffText(a.isAllowFluidFlow()) + " / " + onOffText(a.isAllowFireSpread()));
            Boolean tp = a.getTeleportOnReset();
            this.infoLine(sender, "Teleport on reset", tp == null ? "default (" + onOffText(this.plugin.getConfigManager().isResetTeleportPlayers()) + ")" : onOffText(tp));
            return true;
         }
      }
   }

   private boolean cmdDelete(CommandSender sender, String[] args) {
      if (!sender.hasPermission("betterffa.admin")) {
         Messages.send(sender, "no-permission");
         return true;
      } else if (args.length < 3) {
         Messages.send(sender, "usage", Map.of("usage", "/ffa delete arena <name>"));
         return true;
      } else if (!args[1].equalsIgnoreCase("arena")) {
         Messages.send(sender, "usage", Map.of("usage", "/ffa delete arena <name>"));
         return true;
      } else {
         String name = args[2].toLowerCase().replace(" ", "_");
         if (this.plugin.getArenaManager().getArena(name) == null) {
            Messages.send(sender, "arena-not-found", Map.of("arena", name));
            return true;
         } else {
            List<String> toUnlink = (List)this.plugin.getKitManager().getLinks().entrySet().stream().filter((e) -> name.equals(e.getValue())).map(Map.Entry::getKey).collect(Collectors.toList());
            toUnlink.forEach((kitId) -> this.plugin.getKitManager().linkKitToArena(kitId, (String)null));
            this.plugin.getArenaManager().removeArena(name);
            this.plugin.getDataManager().save();
            Messages.send(sender, "arena-deleted", Map.of("arena", name));
            return true;
         }
      }
   }

   private boolean cmdKit(CommandSender sender, String[] args) {
      if (!(sender instanceof Player)) {
         Messages.send(sender, "player-only");
         return true;
      } else if (!sender.hasPermission("betterffa.admin") && !sender.hasPermission("betterffa.kit.edit")) {
         Messages.send(sender, "no-permission");
         return true;
      } else if (args.length < 2) {
         Messages.send(sender, "usage", Map.of("usage", "/ffa kit <create|setitems|edit|list|delete> [name]"));
         return true;
      } else {
         Player p = (Player)sender;
         switch (args[1].toLowerCase()) {
            case "create":
               if (!sender.hasPermission("betterffa.admin")) {
                  Messages.send(sender, "no-permission");
                  return true;
               } else if (args.length < 3) {
                  Messages.send(sender, "usage", Map.of("usage", "/ffa kit create <name>"));
                  return true;
               } else {
                  String createName = args[2].toLowerCase().replace(" ", "_");
                  if (this.plugin.getKitManager().createKit(createName) == null) {
                     Messages.send(sender, "kit-exists", Map.of("kit", createName));
                     return true;
                  }

                  this.plugin.getDataManager().save();
                  Messages.send(sender, "kit-created", Map.of("kit", createName));
                  return true;
               }
            case "setitems":
               if (!sender.hasPermission("betterffa.admin")) {
                  Messages.send(sender, "no-permission");
                  return true;
               } else if (args.length < 3) {
                  Messages.send(sender, "usage", Map.of("usage", "/ffa kit setitems <name>"));
                  return true;
               } else {
                  String setItemsName = args[2].toLowerCase().replace(" ", "_");
                  Kit k = this.plugin.getKitManager().getKit(setItemsName);
                  if (k == null) {
                     Messages.send(sender, "kit-not-found", Map.of("kit", setItemsName));
                     return true;
                  }

                  k.setFromPlayerInventory(p.getInventory().getStorageContents(), p.getInventory().getArmorContents(), p.getInventory().getItemInOffHand());
                  this.plugin.getDataManager().save();
                  Messages.send(sender, "kit-items-set", Map.of("kit", setItemsName));
                  return true;
               }
            case "edit":
               if (args.length < 3) {
                  Messages.send(sender, "usage", Map.of("usage", "/ffa kit edit <name>"));
                  return true;
               } else {
                  String editName = args[2].toLowerCase().replace(" ", "_");
                  Kit editKit = this.plugin.getKitManager().getKit(editName);
                  if (editKit == null) {
                     Messages.send(sender, "kit-not-found", Map.of("kit", editName));
                     return true;
                  }

                  this.plugin.getKitEditorListener().openEditor(p, editKit);
                  return true;
               }
            case "list":
               StringBuilder list = new StringBuilder();

               for(String id : this.plugin.getKitManager().getKitIds()) {
                  if (list.length() > 0) {
                     list.append(", ");
                  }

                  list.append(id);
               }

               Messages.send(sender, "kits-list", Map.of("list", list.toString()));
               return true;
            case "delete":
               if (!sender.hasPermission("betterffa.admin")) {
                  Messages.send(sender, "no-permission");
                  return true;
               } else if (args.length < 3) {
                  Messages.send(sender, "usage", Map.of("usage", "/ffa kit delete <name>"));
                  return true;
               } else {
                  String delName = args[2].toLowerCase().replace(" ", "_");
                  if (this.plugin.getKitManager().getKit(delName) == null) {
                     Messages.send(sender, "kit-not-found", Map.of("kit", delName));
                     return true;
                  }

                  this.plugin.getKitManager().removeKit(delName);
                  this.plugin.getDataManager().save();
                  Messages.send(sender, "kit-deleted", Map.of("kit", delName));
                  return true;
               }
            default:
               Messages.send(sender, "usage", Map.of("usage", "/ffa kit <create|setitems|edit|list|delete> [name]"));
               return true;
         }
      }
   }

   private boolean cmdLink(CommandSender sender, String[] args) {
      if (!sender.hasPermission("betterffa.admin")) {
         Messages.send(sender, "no-permission");
         return true;
      } else if (args.length < 3) {
         Messages.send(sender, "usage", Map.of("usage", "/ffa link <kit> <arena>"));
         return true;
      } else {
         String kitId = args[1].toLowerCase().replace(" ", "_");
         String arenaId = args[2].toLowerCase().replace(" ", "_");
         if (this.plugin.getKitManager().getKit(kitId) == null) {
            Messages.send(sender, "kit-not-found", Map.of("kit", kitId));
            return true;
         } else if (this.plugin.getArenaManager().getArena(arenaId) == null) {
            Messages.send(sender, "link-arena-not-found", Map.of("arena", arenaId));
            return true;
         } else {
            this.plugin.getKitManager().linkKitToArena(kitId, arenaId);
            this.plugin.getDataManager().save();
            Messages.send(sender, "link-success", Map.of("kit", kitId, "arena", arenaId));
            return true;
         }
      }
   }

   private boolean cmdSetspawn(CommandSender sender) {
      if (!(sender instanceof Player)) {
         Messages.send(sender, "player-only");
         return true;
      } else if (!sender.hasPermission("betterffa.admin")) {
         Messages.send(sender, "no-permission");
         return true;
      } else {
         this.plugin.getDataManager().setMainSpawn(((Player)sender).getLocation());
         this.plugin.getDataManager().save();
         Messages.send(sender, "setspawn-success");
         return true;
      }
   }

   private boolean cmdWand(CommandSender sender) {
      if (!(sender instanceof Player)) {
         Messages.send(sender, "player-only");
         return true;
      } else if (!sender.hasPermission("betterffa.admin")) {
         Messages.send(sender, "no-permission");
         return true;
      } else {
         Material wand = this.plugin.getConfigManager().getWandItem();
         ((Player)sender).getInventory().addItem(new ItemStack[]{new ItemStack(wand)});
         Messages.send(sender, "wand-received");
         return true;
      }
   }

   private boolean cmdReload(CommandSender sender) {
      if (!sender.hasPermission("betterffa.admin")) {
         Messages.send(sender, "no-permission");
         return true;
      } else {
         this.plugin.getConfigManager().reload();
         Messages.init(this.plugin.getConfigManager());
         this.plugin.getArenaManager().startRestoreTask();
         sender.sendMessage("BetterFFA configuration reloaded.");
         return true;
      }
   }

   private void sendUsage(CommandSender sender) {
      Messages.send(sender, "usage", Map.of("usage", "/ffa join <kit> | leave | create arena <name> | setup arena <name> [spawn|snapshot|reset|break|place|explosions|fluid|fire|teleport] | delete arena <name> | kit create/setitems/edit/list/delete [name] | link <kit> <arena> | reset <arena> [cancel] | info <arena> | setspawn | wand | reload"));
   }

   private static Boolean parseOnOff(String raw) {
      if (raw == null) {
         return null;
      } else {
         switch (raw.toLowerCase()) {
            case "on":
            case "true":
            case "yes":
               return true;
            case "off":
            case "false":
            case "no":
               return false;
            default:
               return null;
         }
      }
   }

   private static boolean isInventoryMissingKit(Player p) {
      if (p == null) {
         return true;
      } else {
         PlayerInventory inv = p.getInventory();
         if (inv == null) {
            return true;
         } else {
            boolean anyMainOrArmor = false;

            for(ItemStack i : inv.getContents()) {
               if (i != null && !i.getType().isAir()) {
                  anyMainOrArmor = true;
                  break;
               }
            }

            if (!anyMainOrArmor) {
               for(ItemStack i : inv.getArmorContents()) {
                  if (i != null && !i.getType().isAir()) {
                     anyMainOrArmor = true;
                     break;
                  }
               }
            }

            ItemStack off = inv.getItemInOffHand();
            boolean hasOff = off != null && !off.getType().isAir();
            boolean fullyEmpty = !anyMainOrArmor && !hasOff;
            boolean offhandEmpty = !hasOff;
            return fullyEmpty || offhandEmpty;
         }
      }
   }
}
