/*     */ package dev.qqshield.commands;
/*     */ 
/*     */ import dev.qqshield.QQShield;
/*     */ import dev.qqshield.config.Config;
/*     */ import dev.qqshield.hook.WorldGuardHook;
/*     */ import dev.qqshield.manager.TimerManager;
/*     */ import dev.qqshield.manager.VoteManager;
/*     */ import dev.qqshield.model.Phase;
/*     */ import dev.qqshield.util.Msg;
/*     */ import dev.qqshield.util.Papi;
/*     */ import java.util.ArrayList;
/*     */ import java.util.Arrays;
/*     */ import java.util.List;
/*     */ import java.util.Locale;
/*     */ import java.util.UUID;
/*     */ import org.bukkit.Bukkit;
/*     */ import org.bukkit.World;
/*     */ import org.bukkit.command.Command;
/*     */ import org.bukkit.command.CommandMap;
/*     */ import org.bukkit.command.CommandSender;
/*     */ import org.bukkit.entity.Player;
/*     */ 
/*     */ public final class CommandManager
/*     */ {
/*     */   public static void register(QQShield plugin) {
/*  26 */     CommandMap map = Bukkit.getCommandMap();
/*  27 */     String name = plugin.config().commandName().toLowerCase(Locale.ROOT);
/*  28 */     map.register(plugin.getDescription().getName().toLowerCase(Locale.ROOT), new ShieldCommand(plugin, name, plugin
/*  29 */           .config().aliases(), false));
/*  30 */     List<String> va = plugin.config().subAliases("vote");
/*  31 */     if (!va.isEmpty()) {
/*  32 */       String vname = ((String)va.get(0)).toLowerCase(Locale.ROOT);
/*  33 */       List<String> others = new ArrayList<>(va.subList(1, va.size()));
/*  34 */       map.register(plugin.getDescription().getName().toLowerCase(Locale.ROOT), new ShieldCommand(plugin, vname, others, true));
/*     */     } 
/*     */   }
/*     */ 
/*     */   
/*     */   static boolean executeMain(QQShield plugin, CommandSender sender, String label, String[] args) {
/*  40 */     if (!has(sender, "qqshield.use")) {
/*  41 */       noPerm(plugin, sender);
/*  42 */       return true;
/*     */     } 
/*  44 */     if (args.length == 0) {
/*  45 */       return help(plugin, sender, label);
/*     */     }
/*  47 */     String sub = args[0].toLowerCase(Locale.ROOT);
/*  48 */     if (isSub(plugin, "help", sub)) {
/*  49 */       return help(plugin, sender, label);
/*     */     }
/*  51 */     if (isSub(plugin, "vote", sub)) {
/*  52 */       return executeVote(plugin, sender, label, shift(args));
/*     */     }
/*  54 */     if (isSub(plugin, "info", sub)) {
/*  55 */       return info(plugin, sender, shift(args));
/*     */     }
/*  57 */     if (isSub(plugin, "mode", sub)) {
/*  58 */       return mode(plugin, sender, shift(args));
/*     */     }
/*  60 */     if (isSub(plugin, "reload", sub)) {
/*  61 */       return reload(plugin, sender);
/*     */     }
/*  63 */     if (isSub(plugin, "diag", sub)) {
/*  64 */       return diag(plugin, sender, shift(args));
/*     */     }
/*  66 */     if (isSub(plugin, "arena", sub)) {
/*  67 */       return arena(plugin, sender, shift(args));
/*     */     }
/*  69 */     if (isSub(plugin, "protection", sub)) {
/*  70 */       return protection(plugin, sender, shift(args));
/*     */     }
/*  72 */     if (isSub(plugin, "timer", sub)) {
/*  73 */       return timer(plugin, sender, shift(args));
/*     */     }
/*  75 */     plugin.lang().sendMsg(sender, "command.unknown", new String[] { "{sub}", sub, "{alias}", label });
/*  76 */     return true;
/*     */   }
/*     */   private static boolean diag(QQShield plugin, CommandSender sender, String[] args) {
/*     */     String world;
/*  80 */     if (!has(sender, "qqshield.mode")) {
/*  81 */       noPerm(plugin, sender);
/*  82 */       return true;
/*     */     } 
/*  84 */     if (args.length >= 1 && "vote".equalsIgnoreCase(args[0])) {
/*  85 */       sender.sendMessage(Msg.color("<gold>QQShield diag</gold> <gray>голосование</gray>"));
/*  86 */       for (String line : plugin.votes().diag()) {
/*  87 */         sender.sendMessage(Msg.color("<gray> ▸ " + line.replace("<", "‹").replace(">", "›") + "</gray>"));
/*     */       }
/*  89 */       return true;
/*     */     } 
/*     */     
/*  92 */     if (args.length >= 1)
/*  93 */     { world = args[0]; }
/*  94 */     else if (sender instanceof Player) { Player p = (Player)sender;
/*  95 */       world = p.getWorld().getName(); }
/*     */     else
/*  97 */     { world = plugin.worlds().primaryManagedWorld(); }
/*     */     
/*  99 */     sender.sendMessage(Msg.color("<gold>QQShield diag</gold> <gray>мир:</gray> <white>" + world + "</white>"));
/* 100 */     for (String line : plugin.worlds().diag(world)) {
/* 101 */       sender.sendMessage(Msg.color("<gray> ▸ " + line.replace("<", "‹").replace(">", "›") + "</gray>"));
/*     */     }
/* 103 */     sender.sendMessage(Msg.color("<gray> ▸ pvp.block-in-pve=" + (plugin.config().pvp()).blockInPve + ", enforce-world-flag=" + 
/* 104 */           (plugin.config().pvp()).enforceWorldFlag + ", online-check=" + 
/* 105 */           (plugin.config().online()).enabled + "</gray>"));
/* 106 */     sender.sendMessage(Msg.color("<gray> ▸ голосование: " + plugin.votes().stateName() + ", нужно " + plugin
/* 107 */           .votes().needed() + ", голосов " + plugin
/* 108 */           .votes().votes() + ", учитывается " + plugin
/* 109 */           .votes().scopePlayers() + "</gray>"));
/* 110 */     sender.sendMessage(Msg.color("<gray> ▸ PlaceholderAPI: " + Papi.isEnabled() + ", ServerProtection: " + 
/* 111 */           (plugin.config().protection()).enabled + ", Minepacks: " + (
/* 112 */           (Bukkit.getPluginManager().getPlugin("Minepacks") != null) ? 1 : 0) + "</gray>"));
/*     */     
/* 114 */     return true;
/*     */   }
/*     */   
/*     */   private static boolean protection(QQShield plugin, CommandSender sender, String[] args) {
/* 118 */     if (!has(sender, "qqshield.protection.admin")) {
/* 119 */       noPerm(plugin, sender);
/* 120 */       return true;
/*     */     } 
/* 122 */     if (args.length < 2) {
/* 123 */       plugin.lang().send(sender, "protection.admin.usage", new String[0]);
/* 124 */       return true;
/*     */     } 
/* 126 */     Player target = Bukkit.getPlayerExact(args[1]);
/* 127 */     if (target == null) {
/* 128 */       plugin.lang().send(sender, "protection.admin.no-player", new String[] { "{player}", args[1] });
/* 129 */       return true;
/*     */     } 
/* 131 */     switch (args[0].toLowerCase(Locale.ROOT)) {
/*     */       case "status":
/* 133 */         plugin.lang().send(sender, "protection.admin.status", new String[] { "{player}", target.getName(), "{info}", plugin
/* 134 */               .protection().adminStatus(target) });
/* 135 */         return true;
/*     */       case "reset":
/* 137 */         plugin.protection().adminReset(target);
/* 138 */         plugin.lang().send(sender, "protection.admin.reset", new String[] { "{player}", target.getName() });
/* 139 */         return true;
/*     */       case "finish":
/* 141 */         plugin.protection().adminFinish(target);
/* 142 */         plugin.lang().send(sender, "protection.admin.finished", new String[] { "{player}", target.getName() });
/* 143 */         return true;
/*     */     } 
/* 145 */     plugin.lang().send(sender, "protection.admin.usage", new String[0]);
/* 146 */     return true;
/*     */   }
/*     */ 
/*     */   
/*     */   private static boolean help(QQShield plugin, CommandSender sender, String label) {
/* 151 */     plugin.lang().send(sender, "help.text", new String[] { "{ver}", plugin
/* 152 */           .getDescription().getVersion(), "{alias}", label, "{vote}", plugin
/*     */           
/* 154 */           .config().subPrimary("vote") });
/* 155 */     Config.HelpOptions h = plugin.config().help();
/* 156 */     if (h != null && h.enabled) {
/* 157 */       for (Config.HelpEntry e : h.entries) {
/* 158 */         if (e == null || e.command.isBlank()) {
/*     */           continue;
/*     */         }
/* 161 */         sender.sendMessage(Msg.color(renderEntry(label, e)));
/*     */       } 
/*     */     }
/* 164 */     return true;
/*     */   }
/*     */ 
/*     */   
/*     */   private static String renderEntry(String label, Config.HelpEntry e) {
/* 169 */     StringBuilder sb = new StringBuilder();
/* 170 */     sb.append("<dark_gray> ▸</dark_gray> <green>/").append(label);
/* 171 */     if (!e.command.isBlank()) {
/* 172 */       sb.append(' ').append(e.command);
/*     */     }
/* 174 */     sb.append("</green>");
/* 175 */     StringBuilder suggestion = new StringBuilder("/" + label);
/* 176 */     if (!e.command.isBlank()) {
/* 177 */       suggestion.append(' ').append(e.command);
/*     */     }
/* 179 */     for (int i = 0; i < e.arguments.size(); i++) {
/* 180 */       String arg = e.arguments.get(i);
/* 181 */       if (!arg.isBlank()) {
/*     */ 
/*     */         
/* 184 */         String desc = e.describe(i);
/* 185 */         if (desc.isBlank()) {
/* 186 */           desc = "&7Нажми, чтобы подставить в чат";
/*     */         }
/* 188 */         suggestion.append(' ').append(stripBrackets(arg));
/* 189 */         sb.append(' ')
/* 190 */           .append("<click:suggest_command:'").append(suggestion).append(' ').append("'>")
/* 191 */           .append("<hover:show_text:'").append(desc).append("'>")
/* 192 */           .append("<color:#8BE9FD>").append(escapeTag(arg)).append("</color>")
/* 193 */           .append("</hover></click>");
/*     */       } 
/* 195 */     }  if (!e.description.isBlank()) {
/* 196 */       sb.append(" <dark_gray>—</dark_gray> <gray>")
/* 197 */         .append(escapeTag(e.description)).append("</gray>");
/*     */     }
/* 199 */     return sb.toString();
/*     */   }
/*     */ 
/*     */   
/*     */   private static String stripBrackets(String raw) {
/* 204 */     return raw.replace("<", "").replace(">", "").trim();
/*     */   }
/*     */ 
/*     */   
/*     */   private static String escapeTag(String raw) {
/* 209 */     return raw.replace("<", "\\<").replace(">", "\\>");
/*     */   }
/*     */   
/*     */   private static boolean isSub(QQShield plugin, String sub, String token) {
/* 213 */     return plugin.config().subAliases(sub).contains(token);
/*     */   }
/*     */   static boolean executeVote(QQShield plugin, CommandSender sender, String label, String[] args) {
/*     */     Player p, p2;
/* 217 */     if (!has(sender, "qqshield.vote")) {
/* 218 */       noPerm(plugin, sender);
/* 219 */       return true;
/*     */     } 
/* 221 */     if (args.length == 0) {
/* 222 */       if (sender instanceof Player) { Player player = (Player)sender;
/* 223 */         plugin.votes().addVote(player);
/* 224 */         return true; }
/*     */       
/* 226 */       return voteInfo(plugin, sender);
/*     */     } 
/* 228 */     String a = args[0].toLowerCase(Locale.ROOT);
/* 229 */     switch (a) {
/*     */       case "on":
/*     */       case "vote":
/*     */       case "yes":
/*     */       case "add":
/* 234 */         if (sender instanceof Player) { p = (Player)sender; }
/* 235 */         else { plugin.lang().send(sender, "command.only-players", new String[0]);
/* 236 */           return true; }
/*     */         
/* 238 */         plugin.votes().addVote(p);
/* 239 */         return true;
/*     */       case "off":
/*     */       case "cancel":
/*     */       case "no":
/*     */       case "remove":
/* 244 */         if (sender instanceof Player) { p2 = (Player)sender; }
/* 245 */         else { plugin.lang().send(sender, "command.only-players", new String[0]);
/* 246 */           return true; }
/*     */         
/* 248 */         plugin.votes().removeVote(p2);
/* 249 */         return true;
/*     */       case "auto":
/* 251 */         return executeAuto(plugin, sender, label, args);
/*     */       case "start":
/* 253 */         if (!has(sender, "qqshield.mode")) {
/* 254 */           noPerm(plugin, sender);
/* 255 */           return true;
/*     */         } 
/* 257 */         if (plugin.votes().state() == VoteManager.State.ACTIVE || plugin
/* 258 */           .votes().state() == VoteManager.State.SKIPPING) {
/* 259 */           plugin.lang().send(sender, "vote.not-active", new String[0]);
/* 260 */           return true;
/*     */         } 
/* 262 */         plugin.votes().start();
/* 263 */         return true;
/*     */       case "stop":
/* 265 */         if (!has(sender, "qqshield.mode")) {
/* 266 */           noPerm(plugin, sender);
/* 267 */           return true;
/*     */         } 
/* 269 */         plugin.votes().stopAdmin();
/* 270 */         plugin.lang().send(sender, "vote.stopped", new String[0]);
/* 271 */         return true;
/*     */       case "help":
/* 273 */         plugin.lang().send(sender, "vote.help", new String[] { "{alias}", label });
/* 274 */         return true;
/*     */       case "info":
/* 276 */         return voteInfo(plugin, sender);
/*     */     } 
/* 278 */     plugin.lang().sendMsg(sender, "vote.unknown", new String[] { "{arg}", a, "{alias}", label });
/* 279 */     return true;
/*     */   }
/*     */ 
/*     */   
/*     */   private static boolean executeAuto(QQShield plugin, CommandSender sender, String label, String[] args) {
/*     */     Player p;
/* 285 */     if (sender instanceof Player) { p = (Player)sender; }
/* 286 */     else { plugin.lang().send(sender, "command.only-players", new String[0]);
/* 287 */       return true; }
/*     */     
/* 289 */     if (!(plugin.config().vote()).autoSleepEnabled) {
/* 290 */       plugin.lang().send(sender, "vote.auto-disabled", new String[0]);
/* 291 */       return true;
/*     */     } 
/* 293 */     if (!p.hasPermission((plugin.config().vote()).autoSleepPermission)) {
/* 294 */       noPerm(plugin, sender);
/* 295 */       return true;
/*     */     } 
/* 297 */     boolean current = plugin.votes().autoSleep().isOn(p.getUniqueId());
/* 298 */     boolean want = !current;
/* 299 */     if (args.length >= 2) {
/* 300 */       String v = args[1].toLowerCase(Locale.ROOT);
/* 301 */       switch (v) {
/*     */         case "on":
/*     */         case "enable":
/*     */         case "true":
/*     */         case "yes":
/*     */         case "1":
/* 307 */           want = true;
/*     */           break;
/*     */         case "off":
/*     */         case "disable":
/*     */         case "false":
/*     */         case "no":
/*     */         case "0":
/* 314 */           want = false;
/*     */           break;
/*     */         default:
/* 317 */           plugin.lang().sendMsg(sender, "vote.unknown", new String[] { "{arg}", "auto " + v, "{alias}", label });
/* 318 */           return true;
/*     */       } 
/*     */     } 
/* 321 */     plugin.lang().send(p, want ? "vote.auto-on" : "vote.auto-off", new String[0]);
/* 322 */     plugin.votes().setAutoSleep(p, want);
/* 323 */     return true;
/*     */   }
/*     */   
/*     */   private static boolean voteInfo(QQShield plugin, CommandSender sender) {
/* 327 */     int online = plugin.votes().scopePlayers();
/* 328 */     int votes = plugin.votes().votes();
/* 329 */     int needed = plugin.votes().needed();
/* 330 */     plugin.lang().send(sender, "vote.info", new String[] { "{state}", plugin
/* 331 */           .votes().stateName(), "{online}", 
/* 332 */           String.valueOf(online), "{votes}", 
/* 333 */           String.valueOf(votes), "{needed}", 
/* 334 */           String.valueOf(needed), "{percent}", 
/* 335 */           String.format(Locale.ROOT, "%.1f", new Object[] { Double.valueOf(plugin.votes().percent()) }) });
/* 336 */     return true;
/*     */   }
/*     */   private static boolean info(QQShield plugin, CommandSender sender, String[] args) {
/*     */     String world;
/* 340 */     if (!has(sender, "qqshield.info")) {
/* 341 */       noPerm(plugin, sender);
/* 342 */       return true;
/*     */     } 
/*     */     
/* 345 */     if (args.length >= 1)
/* 346 */     { world = args[0]; }
/* 347 */     else if (sender instanceof Player) { Player p = (Player)sender;
/* 348 */       world = p.getWorld().getName(); }
/*     */     else
/* 350 */     { plugin.lang().send(sender, "info.usage", new String[] { "{command}", plugin.config().commandName() });
/* 351 */       return true; }
/*     */     
/* 353 */     Config.WorldSettings ws = plugin.config().world(world);
/* 354 */     if (ws == null || !plugin.worlds().isManaged(ws.name)) {
/* 355 */       plugin.lang().send(sender, "info.not-managed", new String[] { "{world}", world });
/* 356 */       return true;
/*     */     } 
/* 358 */     Phase ph = plugin.worlds().phase(ws.name);
/* 359 */     long next = plugin.worlds().nextChangeSeconds(ws.name);
/* 360 */     plugin.lang().send(sender, "info.header", new String[] { "{world}", ws.name });
/* 361 */     plugin.lang().send(sender, "info.phase", new String[] { "{phase}", phaseName(plugin, ph) });
/* 362 */     plugin.lang().send(sender, "info.forced", new String[] { "{forced}", modeName(plugin, plugin.worlds().forced(ws.name)) });
/* 363 */     plugin.lang().send(sender, "info.next-change", new String[] { "{time}", 
/* 364 */           (next >= 0L) ? plugin.timeFmt().format(next) : plugin.lang().get("info.na") });
/* 365 */     plugin.lang().send(sender, "info.enabled", new String[] { "{state}", boolName(plugin, ws.timeEnabled) });
/* 366 */     return true;
/*     */   }
/*     */   
/*     */   private static boolean mode(QQShield plugin, CommandSender sender, String[] args) {
/* 370 */     if (!has(sender, "qqshield.mode")) {
/* 371 */       noPerm(plugin, sender);
/* 372 */       return true;
/*     */     } 
/* 374 */     if (args.length < 2) {
/* 375 */       plugin.lang().send(sender, "mode.usage", new String[] { "{command}", plugin.config().commandName() });
/* 376 */       return true;
/*     */     } 
/* 378 */     String world = args[0];
/* 379 */     String m = args[1].toLowerCase(Locale.ROOT);
/* 380 */     if (!m.equals("pvp") && !m.equals("pve") && !m.equals("auto")) {
/* 381 */       plugin.lang().send(sender, "mode.unknown", new String[] { "{mode}", args[1] });
/* 382 */       return true;
/*     */     } 
/* 384 */     if (!plugin.worlds().isManaged(world)) {
/* 385 */       plugin.lang().send(sender, "info.not-managed", new String[] { "{world}", world });
/* 386 */       return true;
/*     */     } 
/* 388 */     plugin.worlds().force(world, m);
/* 389 */     plugin.lang().send(sender, "mode.set", new String[] { "{world}", world, "{mode}", modeName(plugin, m) });
/* 390 */     return true;
/*     */   }
/*     */   
/*     */   private static boolean reload(QQShield plugin, CommandSender sender) {
/* 394 */     if (!has(sender, "qqshield.reload")) {
/* 395 */       noPerm(plugin, sender);
/* 396 */       return true;
/*     */     } 
/* 398 */     plugin.reloadAll();
/* 399 */     plugin.lang().send(sender, "reload.done", new String[0]);
/* 400 */     return true;
/*     */   }
/*     */   
/*     */   private static boolean has(CommandSender sender, String perm) {
/* 404 */     return (sender.hasPermission("qqshield.admin") || sender.hasPermission(perm));
/*     */   }
/*     */   
/*     */   private static void noPerm(QQShield plugin, CommandSender sender) {
/* 408 */     plugin.lang().sendMsg(sender, "command.no-permission", new String[0]);
/*     */   }
/*     */   
/*     */   static String phaseName(QQShield plugin, Phase ph) {
/* 412 */     if (ph == null) {
/* 413 */       return plugin.lang().get("info.na");
/*     */     }
/* 415 */     return plugin.lang().get("phase-name." + ph.name().toLowerCase());
/*     */   }
/*     */   
/*     */   static String modeName(QQShield plugin, String mode) {
/* 419 */     return plugin.lang().get("mode-name." + mode.toLowerCase(Locale.ROOT));
/*     */   }
/*     */   
/*     */   static String boolName(QQShield plugin, boolean v) {
/* 423 */     String s = plugin.lang().get(v ? "info.true" : "info.false");
/* 424 */     if (s.isEmpty()) {
/* 425 */       s = plugin.lang().get(v ? "info.yes" : "info.no");
/*     */     }
/* 427 */     return s;
/*     */   }
/*     */   
/*     */   private static String[] shift(String[] args) {
/* 431 */     return (args.length <= 1) ? new String[0] : Arrays.<String>copyOfRange(args, 1, args.length);
/*     */   }
/*     */   
/*     */   public static class ShieldCommand
/*     */     extends Command {
/*     */     private final QQShield plugin;
/*     */     private final boolean vote;
/*     */     
/*     */     public ShieldCommand(QQShield plugin, String name, List<String> aliases, boolean vote) {
/* 440 */       super(name, "", "/" + name + " help", aliases);
/* 441 */       this.plugin = plugin;
/* 442 */       this.vote = vote;
/*     */     }
/*     */ 
/*     */     
/*     */     public boolean execute(CommandSender sender, String commandLabel, String[] args) {
/* 447 */       return this.vote ? 
/* 448 */         CommandManager.executeVote(this.plugin, sender, CommandManager.computeLabel(commandLabel), args) : 
/* 449 */         CommandManager.executeMain(this.plugin, sender, CommandManager.computeLabel(commandLabel), args);
/*     */     }
/*     */ 
/*     */ 
/*     */     
/*     */     public List<String> tabComplete(CommandSender sender, String alias, String[] args) throws IllegalArgumentException {
/* 455 */       if (this.vote) {
/* 456 */         List<String> acts = new ArrayList<>();
/* 457 */         if (CommandManager.has(sender, "qqshield.vote")) {
/* 458 */           acts.add("on");
/* 459 */           acts.add("off");
/* 460 */           acts.add("info");
/* 461 */           if ((this.plugin.config().vote()).autoSleepEnabled && sender
/* 462 */             .hasPermission((this.plugin.config().vote()).autoSleepPermission)) {
/* 463 */             acts.add("auto");
/*     */           }
/*     */         } 
/* 466 */         if (CommandManager.has(sender, "qqshield.mode")) {
/* 467 */           acts.add("start");
/* 468 */           acts.add("stop");
/*     */         } 
/* 470 */         acts.add("help");
/* 471 */         if (args.length <= 1) {
/* 472 */           return filter(acts, (args.length == 1) ? args[0] : "");
/*     */         }
/* 474 */         if (args.length == 2 && "auto".equalsIgnoreCase(args[0]) && acts.contains("auto")) {
/* 475 */           return filter(List.of("on", "off"), args[1]);
/*     */         }
/* 477 */         return List.of();
/*     */       } 
/* 479 */       List<String> out = new ArrayList<>();
/* 480 */       if (args.length <= 1) {
/* 481 */         if (CommandManager.has(sender, "qqshield.use")) {
/* 482 */           out.addAll(this.plugin.config().subAliases("help"));
/* 483 */           out.addAll(this.plugin.config().subAliases("vote"));
/*     */         } 
/* 485 */         if (CommandManager.has(sender, "qqshield.info")) {
/* 486 */           out.addAll(this.plugin.config().subAliases("info"));
/*     */         }
/* 488 */         if (CommandManager.has(sender, "qqshield.mode")) {
/* 489 */           out.addAll(this.plugin.config().subAliases("mode"));
/* 490 */           out.add("diag");
/*     */         } 
/* 492 */         if (CommandManager.has(sender, "qqshield.arena.admin")) {
/* 493 */           out.add("arena");
/*     */         }
/* 495 */         if (CommandManager.has(sender, "qqshield.timer.admin")) {
/* 496 */           out.addAll(this.plugin.config().subAliases("timer"));
/*     */         }
/* 498 */         if (CommandManager.has(sender, "qqshield.protection.admin")) {
/* 499 */           out.add("protection");
/*     */         }
/* 501 */         if (CommandManager.has(sender, "qqshield.reload")) {
/* 502 */           out.addAll(this.plugin.config().subAliases("reload"));
/*     */         }
/* 504 */         return filter(out, (args.length == 1) ? args[0] : "");
/*     */       } 
/* 506 */       String sub = args[0].toLowerCase(Locale.ROOT);
/* 507 */       if ((CommandManager.isSub(this.plugin, "info", sub) || CommandManager.isSub(this.plugin, "mode", sub)) && args.length == 2) {
/* 508 */         for (World w : Bukkit.getWorlds()) {
/* 509 */           out.add(w.getName());
/*     */         }
/* 511 */         return filter(out, args[1]);
/*     */       } 
/* 513 */       if ("arena".equals(sub) && CommandManager.has(sender, "qqshield.arena.admin")) {
/* 514 */         if (args.length == 2) {
/* 515 */           return filter(List.of("start", "stop", "finish", "reset", "next", "status", "debug"), args[1]);
/*     */         }
/* 517 */         return List.of();
/*     */       } 
/* 519 */       if ("protection".equals(sub) && CommandManager.has(sender, "qqshield.protection.admin")) {
/* 520 */         if (args.length == 2) {
/* 521 */           return filter(List.of("status", "reset", "finish"), args[1]);
/*     */         }
/* 523 */         if (args.length == 3) {
/* 524 */           for (Player online : Bukkit.getOnlinePlayers()) {
/* 525 */             out.add(online.getName());
/*     */           }
/* 527 */           return filter(out, args[2]);
/*     */         } 
/*     */       } 
/* 530 */       if ("diag".equals(sub) && args.length == 2) {
/* 531 */         out.add("vote");
/* 532 */         for (World w : Bukkit.getWorlds()) {
/* 533 */           out.add(w.getName());
/*     */         }
/* 535 */         return filter(out, args[1]);
/*     */       } 
/* 537 */       if (CommandManager.isSub(this.plugin, "mode", sub) && args.length == 3) {
/* 538 */         out.add("pvp");
/* 539 */         out.add("pve");
/* 540 */         out.add("auto");
/* 541 */         return filter(out, args[2]);
/*     */       } 
/* 543 */       if (CommandManager.isSub(this.plugin, "timer", sub) && CommandManager.has(sender, "qqshield.timer.admin")) {
/* 544 */         if (args.length == 2) {
/* 545 */           return filter(List.of("start", "stop", "resume", "remove", "list"), args[1]);
/*     */         }
/* 547 */         if (args.length == 3) {
/* 548 */           out.addAll(this.plugin.timers().names());
/* 549 */           return filter(out, args[2]);
/*     */         } 
/* 551 */         if (args.length == 4) {
/* 552 */           out.addAll(List.of("60", "300", "600", "3600", "30m", "10m", "1h", "6h", "12h", "1d"));
/* 553 */           return filter(out, args[3]);
/*     */         } 
/* 555 */         if (args.length == 5) {
/* 556 */           out.add("all");
/* 557 */           for (Player online : Bukkit.getOnlinePlayers()) {
/* 558 */             out.add(online.getName());
/*     */           }
/* 560 */           return filter(out, args[4]);
/*     */         } 
/*     */       } 
/* 563 */       return out;
/*     */     }
/*     */     
/*     */     private static List<String> filter(List<String> in, String prefix) {
/* 567 */       String pr = prefix.toLowerCase(Locale.ROOT);
/* 568 */       List<String> out = new ArrayList<>();
/* 569 */       for (String s : in) {
/* 570 */         if (s.toLowerCase(Locale.ROOT).startsWith(pr)) {
/* 571 */           out.add(s);
/*     */         }
/*     */       } 
/* 574 */       return out;
/*     */     }
/*     */   }
/*     */   
/*     */   private static String computeLabel(String label) {
/* 579 */     return (label == null) ? "qqshield" : label.toLowerCase(Locale.ROOT);
/*     */   }
/*     */   private static boolean arena(QQShield plugin, CommandSender sender, String[] args) {
/*     */     Player p;
/* 583 */     if (!has(sender, "qqshield.arena.admin")) {
/* 584 */       noPerm(plugin, sender);
/* 585 */       return true;
/*     */     } 
/* 587 */     if (args.length == 0) {
/* 588 */       sender.sendMessage(Msg.color("&cИспользование: /qqshield arena <start|stop|finish|reset|next|status|debug>"));
/* 589 */       return true;
/*     */     } 
/*     */     
/* 592 */     if (args[0].equalsIgnoreCase("debug")) {
/* 593 */       Config.ArenaOptions arena = plugin.config().arena();
/* 594 */       sender.sendMessage(Msg.color("&6QQShield arena debug"));
/* 595 */       sender.sendMessage(Msg.color(" &eАрена включена: &f" + ((arena != null && arena.enabled) ? 1 : 0)));
/* 596 */       sender.sendMessage(Msg.color(" &eРегионы из конфига: &f" + String.valueOf((arena == null) ? "нет" : arena.regions)));
/* 597 */       sender.sendMessage(Msg.color(" &eWorldGuard доступен: &f" + 
/* 598 */             WorldGuardHook.available()));
/* 599 */       sender.sendMessage(Msg.color(" &eФаза: &f" + plugin.arena().phaseName() + " &7(осталось &f" + plugin
/* 600 */             .arena().timeLeftSeconds() + "&7с), участников: &f" + plugin
/* 601 */             .arena().participantCount()));
/* 602 */       if (sender instanceof Player) { Player player = (Player)sender;
/* 603 */         sender.sendMessage(Msg.color(" &eТвоя позиция: &f" + player.getLocation().getBlockX() + ", " + player
/* 604 */               .getLocation().getBlockY() + ", " + player.getLocation().getBlockZ() + " &7(мир " + player
/* 605 */               .getWorld().getName() + ")"));
/* 606 */         String reg = plugin.arena().getRegion(player);
/* 607 */         sender.sendMessage(Msg.color(" &eПлагин видит регион: &f" + ((reg == null) ? "&cНЕТ" : reg)));
/* 608 */         sender.sendMessage(Msg.color(" &eВсе регионы в этой точке: &f" + 
/* 609 */               String.valueOf(WorldGuardHook.getAllRegions(player.getLocation()))));
/* 610 */         sender.sendMessage(Msg.color(" &eТы участник арены: &f" + plugin.arena().isParticipant(player))); }
/*     */       
/* 612 */       return true;
/*     */     } 
/*     */     
/* 615 */     String action = args[0].toLowerCase(Locale.ROOT);
/* 616 */     switch (action) {
/*     */       case "start":
/* 618 */         if (plugin.arena().isRoundActive()) {
/* 619 */           sender.sendMessage(Msg.color("&cРаунды уже идут!"));
/* 620 */           return true;
/*     */         } 
/* 622 */         p = null;
/* 623 */         for (Player pl : Bukkit.getOnlinePlayers()) {
/* 624 */           if (plugin.arena().getRegion(pl) != null) { p = pl; break; }
/*     */         
/* 626 */         }  if (p != null) {
/* 627 */           plugin.arena().startRound(p);
/* 628 */           sender.sendMessage(Msg.color("&aРаунды запущены!"));
/*     */         } else {
/* 630 */           sender.sendMessage(Msg.color("&cНет игроков на арене."));
/*     */         } 
/* 632 */         return true;
/*     */       case "stop":
/* 634 */         plugin.arena().stopArena();
/* 635 */         sender.sendMessage(Msg.color("&cАрена остановлена."));
/* 636 */         return true;
/*     */       case "finish":
/* 638 */         plugin.arena().stopArena();
/* 639 */         sender.sendMessage(Msg.color("&cАрена завершена."));
/* 640 */         return true;
/*     */       case "reset":
/* 642 */         plugin.arena().resetArena();
/* 643 */         sender.sendMessage(Msg.color("&cАрена сброшена."));
/* 644 */         return true;
/*     */       case "next":
/* 646 */         plugin.arena().nextRound();
/* 647 */         sender.sendMessage(Msg.color("&eСледующий раунд."));
/* 648 */         return true;
/*     */       case "status":
/* 650 */         sender.sendMessage(Msg.color("&6Статус арены:"));
/* 651 */         sender.sendMessage(Msg.color(" &eАктивна: &f" + plugin.arena().isRoundActive()));
/* 652 */         sender.sendMessage(Msg.color(" &eФаза: &f" + plugin.arena().phaseName() + " &7(осталось &f" + plugin
/* 653 */               .arena().timeLeftSeconds() + "&7с)"));
/* 654 */         sender.sendMessage(Msg.color(" &eУчастников: &f" + plugin.arena().participantCount()));
/* 655 */         sender.sendMessage(Msg.color(" &eРаунд: &f" + plugin.arena().getRound() + "/" + plugin.arena().getMaxRound()));
/* 656 */         return true;
/*     */     } 
/* 658 */     sender.sendMessage(Msg.color("&cНеизвестное действие."));
/* 659 */     return true;
/*     */   } private static boolean timer(QQShield plugin, CommandSender sender, String[] args) {
/*     */     List<TimerManager.Timer> all;
/*     */     String name;
/*     */     long now, duration;
/*     */     UUID owner;
/*     */     String ownerName;
/*     */     UUID uUID1;
/*     */     TimerManager.Timer t;
/*     */     boolean ok;
/*     */     String str1;
/*     */     TimerManager.Timer timer1;
/* 671 */     if (!has(sender, "qqshield.timer.admin")) {
/* 672 */       noPerm(plugin, sender);
/* 673 */       return true;
/*     */     } 
/* 675 */     if (args.length == 0) {
/* 676 */       plugin.lang().sendMsg(sender, "timer.usage", new String[0]);
/* 677 */       return true;
/*     */     } 
/* 679 */     String action = args[0].toLowerCase(Locale.ROOT);
/* 680 */     switch (action) {
/*     */       case "list":
/*     */       case "ls":
/* 683 */         all = plugin.timers().all();
/* 684 */         if (all.isEmpty()) {
/* 685 */           plugin.lang().sendMsg(sender, "timer.list-empty", new String[0]);
/* 686 */           return true;
/*     */         } 
/* 688 */         plugin.lang().sendMsg(sender, "timer.list-header", new String[0]);
/* 689 */         now = System.currentTimeMillis();
/* 690 */         for (TimerManager.Timer timer : all) {
/* 691 */           plugin.lang().sendMsg(sender, "timer.list-entry", new String[] { "{name}", timer.name, "{owner}", (
/*     */                 
/* 693 */                 timer.ownerName == null || timer.ownerName.isBlank()) ? "все" : timer.ownerName, "{time}", plugin
/* 694 */                 .timeFmt().format(timer.remaining(now) / 1000.0D), "{state}", 
/* 695 */                 (timer.state == TimerManager.State.STOPPED) ? 
/* 696 */                 plugin.lang().get("timer.state-stopped") : plugin.lang().get("timer.state-running") });
/*     */         } 
/* 698 */         return true;
/*     */       
/*     */       case "start":
/* 701 */         if (args.length < 3) {
/* 702 */           plugin.lang().sendMsg(sender, "timer.usage", new String[0]);
/* 703 */           return true;
/*     */         } 
/* 705 */         name = args[1];
/* 706 */         duration = TimerManager.parseDuration(args[2]);
/* 707 */         if (duration <= 0L) {
/* 708 */           plugin.lang().sendMsg(sender, "timer.invalid-duration", new String[] { "{value}", args[2] });
/* 709 */           return true;
/*     */         } 
/* 711 */         uUID1 = null;
/* 712 */         str1 = "";
/* 713 */         if (args.length > 3) {
/* 714 */           String target = args[3];
/* 715 */           if (!isGlobalTarget(target)) {
/* 716 */             Player tp = Bukkit.getPlayerExact(target);
/* 717 */             if (tp == null) {
/* 718 */               plugin.lang().sendMsg(sender, "timer.no-player", new String[] { "{player}", target });
/* 719 */               return true;
/*     */             } 
/* 721 */             uUID1 = tp.getUniqueId();
/* 722 */             str1 = tp.getName();
/*     */           } 
/*     */         } 
/*     */         
/* 726 */         timer1 = plugin.timers().start(name, duration, uUID1, str1);
/* 727 */         plugin.lang().sendMsg(sender, "timer.started", new String[] { "{name}", timer1.name, "{owner}", 
/*     */               
/* 729 */               str1.isEmpty() ? "все" : str1, "{duration}", plugin
/* 730 */               .timeFmt().format(duration / 1000.0D) });
/* 731 */         return true;
/*     */       
/*     */       case "stop":
/* 734 */         if (args.length < 2) {
/* 735 */           plugin.lang().sendMsg(sender, "timer.usage", new String[0]);
/* 736 */           return true;
/*     */         } 
/* 738 */         name = args[1];
/* 739 */         owner = null;
/* 740 */         ownerName = "";
/* 741 */         if (args.length > 2 && !isGlobalTarget(args[2])) {
/* 742 */           Player tp = Bukkit.getPlayerExact(args[2]);
/* 743 */           if (tp == null) {
/* 744 */             plugin.lang().sendMsg(sender, "timer.no-player", new String[] { "{player}", args[2] });
/* 745 */             return true;
/*     */           } 
/* 747 */           owner = tp.getUniqueId();
/* 748 */           ownerName = tp.getName();
/*     */         } 
/* 750 */         t = plugin.timers().stop(name, owner);
/* 751 */         if (t == null) {
/* 752 */           plugin.lang().sendMsg(sender, "timer.not-found", new String[] { "{name}", name });
/* 753 */           return true;
/*     */         } 
/* 755 */         plugin.lang().sendMsg(sender, "timer.stopped", new String[] { "{name}", t.name, "{owner}", 
/*     */               
/* 757 */               ownerName.isEmpty() ? "все" : ownerName });
/* 758 */         return true;
/*     */       
/*     */       case "resume":
/* 761 */         if (args.length < 2) {
/* 762 */           plugin.lang().sendMsg(sender, "timer.usage", new String[0]);
/* 763 */           return true;
/*     */         } 
/* 765 */         name = args[1];
/* 766 */         owner = null;
/* 767 */         ownerName = "";
/* 768 */         if (args.length > 2 && !isGlobalTarget(args[2])) {
/* 769 */           Player tp = Bukkit.getPlayerExact(args[2]);
/* 770 */           if (tp == null) {
/* 771 */             plugin.lang().sendMsg(sender, "timer.no-player", new String[] { "{player}", args[2] });
/* 772 */             return true;
/*     */           } 
/* 774 */           owner = tp.getUniqueId();
/* 775 */           ownerName = tp.getName();
/*     */         } 
/* 777 */         t = plugin.timers().resume(name, owner);
/* 778 */         if (t == null) {
/* 779 */           plugin.lang().sendMsg(sender, "timer.not-found", new String[] { "{name}", name });
/* 780 */           return true;
/*     */         } 
/* 782 */         plugin.lang().sendMsg(sender, "timer.resumed", new String[] { "{name}", t.name, "{owner}", 
/*     */               
/* 784 */               ownerName.isEmpty() ? "все" : ownerName });
/* 785 */         return true;
/*     */       
/*     */       case "remove":
/*     */       case "delete":
/*     */       case "del":
/* 790 */         if (args.length < 2) {
/* 791 */           plugin.lang().sendMsg(sender, "timer.usage", new String[0]);
/* 792 */           return true;
/*     */         } 
/* 794 */         name = args[1];
/* 795 */         owner = null;
/* 796 */         ownerName = "";
/* 797 */         if (args.length > 2 && !isGlobalTarget(args[2])) {
/* 798 */           Player tp = Bukkit.getPlayerExact(args[2]);
/* 799 */           if (tp == null) {
/* 800 */             plugin.lang().sendMsg(sender, "timer.no-player", new String[] { "{player}", args[2] });
/* 801 */             return true;
/*     */           } 
/* 803 */           owner = tp.getUniqueId();
/* 804 */           ownerName = tp.getName();
/*     */         } 
/* 806 */         ok = plugin.timers().remove(name, owner);
/* 807 */         if (!ok) {
/* 808 */           plugin.lang().sendMsg(sender, "timer.not-found", new String[] { "{name}", name });
/* 809 */           return true;
/*     */         } 
/* 811 */         plugin.lang().sendMsg(sender, "timer.removed", new String[] { "{name}", name, "{owner}", 
/*     */               
/* 813 */               ownerName.isEmpty() ? "все" : ownerName });
/* 814 */         return true;
/*     */     } 
/*     */     
/* 817 */     plugin.lang().sendMsg(sender, "timer.usage", new String[0]);
/* 818 */     return true;
/*     */   }
/*     */ 
/*     */ 
/*     */   
/*     */   private static boolean isGlobalTarget(String target) {
/* 824 */     if (target == null) {
/* 825 */       return true;
/*     */     }
/* 827 */     String t = target.trim().toLowerCase(Locale.ROOT);
/* 828 */     return (t.isEmpty() || "all".equals(t) || "*".equals(t) || "-".equals(t) || "все".equals(t));
/*     */   }
/*     */ }


/* Location:              C:\Users\LQDFIRE\Desktop\QQShield-1.0.0.jar!\dev\qqshield\commands\CommandManager.class
 * Java compiler version: 21 (65.0)
 * JD-Core Version:       1.1.3
 */