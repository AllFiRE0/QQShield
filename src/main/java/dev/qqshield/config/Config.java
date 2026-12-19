/*      */ package dev.qqshield.config;
/*      */ 
/*      */ import dev.qqshield.QQShield;
/*      */ import dev.qqshield.util.Colors;
/*      */ import dev.qqshield.util.Yml;
/*      */ import java.io.File;
/*      */ import java.io.InputStream;
/*      */ import java.nio.charset.StandardCharsets;
/*      */ import java.nio.file.Files;
/*      */ import java.util.ArrayList;
/*      */ import java.util.Arrays;
/*      */ import java.util.HashMap;
/*      */ import java.util.HashSet;
/*      */ import java.util.LinkedHashMap;
/*      */ import java.util.List;
/*      */ import java.util.Locale;
/*      */ import java.util.Map;
/*      */ import java.util.Set;
/*      */ import java.util.regex.Pattern;
/*      */ import org.bukkit.GameMode;
/*      */ import org.bukkit.boss.BarColor;
/*      */ import org.bukkit.boss.BarStyle;
/*      */ import org.bukkit.configuration.ConfigurationSection;
/*      */ import org.bukkit.configuration.file.FileConfiguration;
/*      */ import org.bukkit.event.entity.EntityDamageEvent;
/*      */ 
/*      */ 
/*      */ public class Config
/*      */ {
/*      */   private final QQShield plugin;
/*      */   private FileConfiguration cfg;
/*      */   private String commandName;
/*   33 */   private List<String> commandAliases = new ArrayList<>();
/*      */   
/*   35 */   private final Map<String, List<String>> subAliases = new HashMap<>();
/*   36 */   private int checkTicks = 20;
/*      */   
/*      */   private boolean debug;
/*      */   
/*      */   private boolean timeTwoUnits = true;
/*   41 */   private final Map<String, WorldSettings> worlds = new HashMap<>();
/*      */   
/*      */   private PvpOptions pvp;
/*      */   private KeepInvOptions keepInv;
/*      */   private SleepOptions sleep;
/*      */   private VoteOptions vote;
/*      */   private StatusBarOptions statusBar;
/*      */   private NotifyOptions notifyOptions;
/*      */   private EffectsOptions effectsOptions;
/*      */   private OnlineOptions onlineOptions;
/*      */   private AlertOptions alertOptions;
/*      */   private ProtectionOptions protectionOptions;
/*      */   private MinepacksOptions minepacksOptions;
/*      */   private PvpRegionOptions pvpRegionOptions;
/*      */   private ArenaOptions arenaOptions;
/*      */   private HelpOptions helpOptions;
/*      */   private TimersOptions timersOptions;
/*      */   
/*      */   public Config(QQShield plugin) {
/*   60 */     this.plugin = plugin;
/*   61 */     reload();
/*      */   }
/*      */   
/*      */   public void reload() {
/*   65 */     Yml.upgrade(this.plugin, "config.yml", new File(this.plugin.getDataFolder(), "config.yml"));
/*   66 */     this.plugin.reloadConfig();
/*   67 */     this.cfg = this.plugin.getConfig();
/*   68 */     this.helpOptions = null;
/*   69 */     addMissingSections();
/*   70 */     addMissingTopKeys("sleep", SLEEP_NEW_KEYS, "  ", "в секцию sleep добавлен ключ block-day-skip.");
    addMissingTopKeys("pvp", PVP_NEW_KEYS, "  ", "в секцию pvp добавлены переключатели block-* (источники урона в PVE).");
/*      */     
/*   72 */     addMissingVoteOptions();
/*   73 */     addMissingNestedOptions("vote", "damage", DAMAGE_NEW_KEYS);
/*   74 */     addMissingNestedOptions("vote", "complete", COMPLETE_NEW_KEYS);
/*   75 */     addMissingNestedSection("vote", "auto-sleep", AUTOSLEEP_NEW_KEYS, "  ", "    ", "в секцию vote.auto-sleep добавлены ключи автопропуска ночи.");
/*      */     
/*   77 */     addMissingTopKeys("arena", ARENA_NEW_KEYS, "  ", "в секцию arena добавлен ключ match.");
/*      */     
/*   79 */     addMissingNestedOptions("arena", "finish", FINISH_NEW_KEYS);
/*   80 */     if (this.cfg.getKeys(false).isEmpty()) {
/*   81 */       this.plugin.getLogger().severe("config.yml не прочитался — восстанавливаем из jar.");
/*   82 */       this.plugin.saveResource("config.yml", true);
/*   83 */       this.plugin.reloadConfig();
/*   84 */       this.cfg = this.plugin.getConfig();
/*      */     } 
/*      */     
/*   87 */     this.commandName = this.cfg.getString("command.name", "qqshield");
/*   88 */     this.commandAliases = new ArrayList<>(this.cfg.getStringList("command.aliases"));
/*   89 */     this.subAliases.clear();
/*   90 */     ConfigurationSection cmds = this.cfg.getConfigurationSection("commands");
/*   91 */     if (cmds != null) {
/*   92 */       for (String key : cmds.getKeys(false)) {
/*   93 */         List<String> a = cmds.getStringList(key + ".aliases");
/*   94 */         if (a == null || a.isEmpty()) {
/*   95 */           a = List.of(key);
/*      */         }
/*   97 */         this.subAliases.put(key.toLowerCase(Locale.ROOT), a);
/*      */       } 
/*      */     }
/*      */     
/*  101 */     this.checkTicks = Math.max(1, this.cfg.getInt("check-ticks", 20));
/*  102 */     this.debug = this.cfg.getBoolean("debug.enabled", false);
/*  103 */     this.timeTwoUnits = !"ONE".equalsIgnoreCase(this.cfg.getString("time-format.units", "TWO"));
/*      */     
/*  105 */     this.worlds.clear();
/*  106 */     ConfigurationSection ws = this.cfg.getConfigurationSection("worlds");
/*  107 */     if (ws != null) {
/*  108 */       for (String key : ws.getKeys(false)) {
/*  109 */         ConfigurationSection s = ws.getConfigurationSection(key);
/*  110 */         if (s == null) {
/*      */           continue;
/*      */         }
/*  113 */         this.worlds.put(key.toLowerCase(Locale.ROOT), WorldSettings.from(key, s));
/*      */       } 
/*      */     }
/*      */     
/*  117 */     this.pvp = new PvpOptions(this.cfg.getConfigurationSection("pvp"));
/*  118 */     this.keepInv = new KeepInvOptions(this.cfg.getConfigurationSection("keep-inventory"));
/*  119 */     this.sleep = new SleepOptions(this.cfg.getConfigurationSection("sleep"));
/*  120 */     this.vote = new VoteOptions(this.plugin, this.cfg, this.cfg.getConfigurationSection("vote"));
/*  121 */     this.statusBar = new StatusBarOptions(this.cfg.getConfigurationSection("status-bar"));
/*  122 */     this.notifyOptions = new NotifyOptions(this.cfg.getConfigurationSection("notify"));
/*  123 */     this.effectsOptions = new EffectsOptions(this.cfg.getConfigurationSection("effects"));
/*  124 */     this.onlineOptions = new OnlineOptions(this.cfg.getConfigurationSection("online-check"));
/*  125 */     this.alertOptions = new AlertOptions(this.cfg.getConfigurationSection("alert"));
/*  126 */     this.protectionOptions = new ProtectionOptions(this.cfg.getConfigurationSection("ServerProtection"));
/*  127 */     this.minepacksOptions = new MinepacksOptions(this.cfg.getConfigurationSection("hooks.minepacks"));
/*  128 */     this.pvpRegionOptions = new PvpRegionOptions(this.cfg.getConfigurationSection("pvp-regions"));
/*  129 */     this.arenaOptions = new ArenaOptions(this.cfg.getConfigurationSection("arena"));
/*  130 */     this.timersOptions = new TimersOptions(this.cfg.getConfigurationSection("timers"));
/*      */   }
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */   
/*  137 */   private static final String[] ADDED_SECTIONS = new String[] { "hooks", "ServerProtection", "pvp-regions", "arena", "timers" };
/*      */ 
/*      */   
/*  140 */   private static final String[][] VOTE_NEW_KEYS = new String[][] { { "ignore-ops", "true", "  # Операторы (OP) не участвуют в голосовании: не считаются в %, не голосуют." }, { "afk-timeout-seconds", "180", "  # Встроенный детектор AFK: секунд без активности (0 = только EssentialsX/CMI)." }, { "afk-purge-votes", "true", "  # Снимать ли уже поданный голос, когда игрок ушёл в AFK." } };
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */   
/*  147 */   private static final String[][] DAMAGE_NEW_KEYS = new String[][] { { "mob-damage-resets-vote", "false", "    # Сбрасывает ли голос урон ОТ МОБОВ (не от игрока)." }, { "reset-causes", "[]", "    # Причины урона, ОТМЕНЯЮЩИЕ голос (пусто = PvP всегда,\n    # мобы — по mob-damage-resets-vote, окружение — всегда).\n    # Допустимо: LAVA, SUFFOCATION, DROWNING, WITHER, FIRE, POISON,\n    # ENTITY_ATTACK, PROJECTILE... и источники PLAYER / MOB." } };
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */   
/*  158 */   private static final String[][] COMPLETE_NEW_KEYS = new String[][] { { "abort-on-mob-damage", "false", "    # Прервать ли пропуск из-за урона ОТ МОБОВ (не от игрока)." } };
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */   
/*  164 */   private static final String[][] PVP_NEW_KEYS = new String[][] { { "block-melee", "true", "  # --- Что именно блокируется в PVE-фазу (работает при block-in-pve: true) ---\n  # Урон ОТ ИГРОКА по другому игроку, по источникам. true — блокируется, false — разрешён.\n  # Удар игрока: рука, меч, копьё, булава и т.д." }, { "block-projectiles", "true", "  # Стрелы, трезубец и прочие снаряды, выпущенные игроком." }, { "block-wind-charges", "true", "  # Ветровой заряд, брошенный игроком." }, { "block-pets", "true", "  # Питомцы игрока (волки и т.п.)." }, { "block-explosions", "true", "  # Взрывы, вызванные игроком: TNT, кристалл края, кровать/якорь и т.п." }, { "block-potions", "true", "  # Вредные эффекты зелий и туч игрока: яд, иссушение, мгновенный урон, слабость и т.п.\n  # Полезные зелья (лечение, регенерация, скорость) не блокируются." }, { "block-mob-explosions", "false", "  # Урон НЕ от игрока (обычное поведение мобов). По умолчанию РАЗРЕШЁН (false).\n  # Взрыв крипера и прочие взрывы без игрока." }, { "block-mob-projectiles", "false", "  # Стрелы скелетов, заряды вихря (breeze), огненные шары и т.п. от мобов." } };
  private static final String[][] SLEEP_NEW_KEYS = new String[][] { { "block-day-skip", "true", "  # Запретить пропуск ДНЯ сном: в ванили днём можно лечь спать в грозу, и сон\n  # перематывает время до утра. true - днём (PVE) сон не пропускает время\n  # (кровать отменяется, gamerule playersSleepingPercentage=101).\n  # Право qqshield.bypass.sleep освобождает игрока от запрета." } };
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */   
/*  173 */   private static final String[][] AUTOSLEEP_NEW_KEYS = new String[][] { { "enabled", "true", "    # Включён ли автопропуск ночи на сервере." }, { "permission", "qqshield.autosleep", "    # Право, дающее доступ к автопропуску (/sleep auto)." }, { "default-state", "'ON'", "    # Состояние по умолчанию для игрока с правом:\n    # 'ON' — голосует автоматически, 'OFF' — только после /sleep auto on." } };
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */   
/*  184 */   static final String[][] ARENA_NEW_KEYS = new String[][] { { "match", "true", "  # МАСТЕР-ВЫКЛЮЧАТЕЛЬ системы арены.\n  # false — только зона PvP: урон в регионе разрешён, а ВСЁ остальное\n  #         выключено (матчи и раунды, отсчёты, боссбар/экшнбар, сообщения,\n  #         тег боя, блокировка команд, дроп инвентаря, респавн на арене,\n  #         награды, телепорты при завершении)." } };
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */   
/*  194 */   static final String[][] FINISH_NEW_KEYS = new String[][] { { "teleport", "true", "    # Переключатель телепорта при завершении арены.\n    # false — НИКТО никуда не телепортируется: не выполняются ни режим mode,\n    #         ни команды finish.commands (часто это телепорт), ни страховочный\n    #         вынос за пределы региона. stop-commands и награды выполняются." } };
/*      */   
/*      */   public static final String UNIT_DAY = "day";
/*      */   
/*      */   public static final String UNIT_HOUR = "hour";
/*      */   
/*      */   public static final String UNIT_MINUTE = "minute";
/*      */   public static final String UNIT_SECOND = "second";
/*      */   
/*      */   private void addMissingNestedOptions(String parent, String child, String[][] entries) {
/*      */     try {
/*  205 */       File file = new File(this.plugin.getDataFolder(), "config.yml");
/*  206 */       if (!file.exists()) {
/*      */         return;
/*      */       }
/*  209 */       String disk = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
/*      */       
/*  211 */       String out = appendMissingNested(disk, parent, child, entries);
/*  212 */       if (out == null || out.equals(disk)) {
/*      */         return;
/*      */       }
/*  215 */       Files.write(file.toPath(), out.getBytes(StandardCharsets.UTF_8), new java.nio.file.OpenOption[0]);
/*  216 */       this.plugin.reloadConfig();
/*  217 */       this.cfg = this.plugin.getConfig();
/*  218 */       this.plugin.getLogger().info("config.yml: в секцию " + parent + "." + child + " добавлены новые ключи.");
/*      */     }
/*  220 */     catch (Throwable t) {
/*  221 */       this.plugin.getLogger().warning("config.yml: не удалось дописать новые ключи " + parent + "." + child + ": " + t
/*  222 */           .getMessage());
/*      */     } 
/*      */   }
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */   
/*      */   static String appendMissingNested(String disk, String parent, String child, String[][] entries) {
/*  232 */     int[] pb = sectionBounds(disk, parent);
/*  233 */     if (pb == null) {
/*  234 */       return null;
/*      */     }
/*  236 */     String parentText = disk.substring(pb[0], pb[1]);
/*  237 */     String[] lines = parentText.split("\n", -1);
/*  238 */     int header = -1;
/*  239 */     int indent = 0;
/*  240 */     for (int i = 0; i < lines.length; i++) {
/*  241 */       String l = lines[i].replace("\r", "");
/*  242 */       String t = l.trim();
/*  243 */       if (t.equals(child + ":") || t.startsWith(child + ":")) {
/*  244 */         int ind = l.length() - l.stripLeading().length();
/*  245 */         if (ind > 0) {
/*  246 */           header = i;
/*  247 */           indent = ind;
/*      */           break;
/*      */         } 
/*      */       } 
/*      */     } 
/*  252 */     if (header < 0) {
/*  253 */       return null;
/*      */     }
/*      */     
/*  256 */     int end = lines.length;
/*  257 */     int lastContent = header;
/*  258 */     for (int j = header + 1; j < lines.length; j++) {
/*  259 */       String l = lines[j].replace("\r", "");
/*  260 */       String t = l.trim();
/*  261 */       if (!t.isEmpty() && !t.startsWith("#")) {
/*      */ 
/*      */         
/*  264 */         int ind = l.length() - l.stripLeading().length();
/*  265 */         if (ind <= indent) {
/*  266 */           end = j;
/*      */           break;
/*      */         } 
/*  269 */         lastContent = j;
/*      */       } 
/*  271 */     }  String sub = String.join("\n", Arrays.<CharSequence>copyOfRange((CharSequence[])lines, header, end));
/*  272 */     StringBuilder block = new StringBuilder();
/*  273 */     for (String[] kv : entries) {
/*  274 */       if (!hasKey(sub, kv[0])) {
/*      */ 
/*      */         
/*  277 */         block.append(kv[2]).append('\n');
/*  278 */         block.append("    ").append(kv[0]).append(": ").append(kv[1]).append('\n');
/*      */       } 
/*  280 */     }  if (block.length() == 0) {
/*  281 */       return null;
/*      */     }
/*  283 */     StringBuilder rebuilt = new StringBuilder();
/*  284 */     for (int k = 0; k < lines.length; k++) {
/*  285 */       if (k > 0) {
/*  286 */         rebuilt.append('\n');
/*      */       }
/*  288 */       rebuilt.append(lines[k]);
/*  289 */       if (k == lastContent) {
/*      */         
/*  291 */         rebuilt.append('\n').append(matchLineEnds(disk, block.toString().stripTrailing()));
/*      */ 
/*      */         
/*  294 */         if (lastContent + 1 < lines.length && disk.contains("\r\n")) {
/*  295 */           rebuilt.append('\r');
/*      */         }
/*      */       } 
/*      */     } 
/*  299 */     return disk.substring(0, pb[0]) + disk.substring(0, pb[0]) + String.valueOf(rebuilt);
/*      */   }
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */   
/*      */   static String appendMissingNestedSection(String disk, String parent, String child, String[][] entries, String childIndent, String keyIndent) {
/*  308 */     int[] pb = sectionBounds(disk, parent);
/*  309 */     if (pb == null) {
/*  310 */       return null;
/*      */     }
/*  312 */     String parentText = disk.substring(pb[0], pb[1]);
/*  313 */     if (hasKey(parentText, child)) {
/*  314 */       return appendMissingNested(disk, parent, child, entries);
/*      */     }
/*  316 */     StringBuilder block = new StringBuilder();
/*  317 */     block.append(childIndent).append(child).append(":\n");
/*  318 */     for (String[] kv : entries) {
/*  319 */       block.append(kv[2]).append('\n');
/*  320 */       block.append(keyIndent).append(kv[0]).append(": ").append(kv[1]).append('\n');
/*      */     } 
/*  322 */     String blockText = matchLineEnds(disk, block.toString());
/*  323 */     String[] lines = parentText.split("\n", -1);
/*  324 */     int last = -1;
/*  325 */     for (int i = 0; i < lines.length; i++) {
/*  326 */       String t = lines[i].trim();
/*  327 */       if (!t.isEmpty() && !t.startsWith("#")) {
/*  328 */         last = i;
/*      */       }
/*      */     } 
/*  331 */     if (last < 0) {
/*  332 */       return null;
/*      */     }
/*  334 */     StringBuilder rebuilt = new StringBuilder(); int j;
/*  335 */     for (j = 0; j <= last; j++) {
/*  336 */       if (j > 0) {
/*  337 */         rebuilt.append('\n');
/*      */       }
/*  339 */       rebuilt.append(lines[j]);
/*      */     } 
/*  341 */     rebuilt.append('\n').append(blockText);
/*  342 */     for (j = last + 1; j < lines.length; j++) {
/*  343 */       if (j > last + 1) {
/*  344 */         rebuilt.append('\n');
/*      */       }
/*  346 */       rebuilt.append(lines[j]);
/*      */     } 
/*  348 */     return disk.substring(0, pb[0]) + disk.substring(0, pb[0]) + String.valueOf(rebuilt);
/*      */   }
/*      */ 
/*      */ 
/*      */   
/*      */   private void addMissingNestedSection(String parent, String child, String[][] entries, String childIndent, String keyIndent, String log) {
/*      */     try {
/*  355 */       File file = new File(this.plugin.getDataFolder(), "config.yml");
/*  356 */       if (!file.exists()) {
/*      */         return;
/*      */       }
/*  359 */       String disk = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
/*      */       
/*  361 */       String out = appendMissingNestedSection(disk, parent, child, entries, childIndent, keyIndent);
/*  362 */       if (out == null || out.equals(disk)) {
/*      */         return;
/*      */       }
/*  365 */       Files.write(file.toPath(), out.getBytes(StandardCharsets.UTF_8), new java.nio.file.OpenOption[0]);
/*  366 */       this.plugin.reloadConfig();
/*  367 */       this.cfg = this.plugin.getConfig();
/*  368 */       this.plugin.getLogger().info("config.yml: " + log);
/*  369 */     } catch (Throwable t) {
/*  370 */       this.plugin.getLogger().warning("config.yml: не удалось дописать новые ключи " + parent + "." + child + ": " + t
/*  371 */           .getMessage());
/*      */     } 
/*      */   }
/*      */ 
/*      */   
/*      */   private void addMissingTopKeys(String section, String[][] entries, String indent, String log) {
/*      */     try {
/*  378 */       File file = new File(this.plugin.getDataFolder(), "config.yml");
/*  379 */       if (!file.exists()) {
/*      */         return;
/*      */       }
/*  382 */       String disk = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
/*      */       
/*  384 */       String out = appendTopKeys(disk, section, entries, indent);
/*  385 */       if (out == null) {
/*      */         return;
/*      */       }
/*  388 */       Files.write(file.toPath(), out.getBytes(StandardCharsets.UTF_8), new java.nio.file.OpenOption[0]);
/*  389 */       this.plugin.reloadConfig();
/*  390 */       this.cfg = this.plugin.getConfig();
/*  391 */       this.plugin.getLogger().info("config.yml: " + log);
/*  392 */     } catch (Throwable t) {
/*  393 */       this.plugin.getLogger().warning("config.yml: не удалось дописать новые ключи " + section + ": " + t
/*  394 */           .getMessage());
/*      */     } 
/*      */   }
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */   
/*      */   static String appendTopKeys(String disk, String section, String[][] entries, String indent) {
/*  404 */     int[] bounds = sectionBounds(disk, section);
/*  405 */     if (bounds == null) {
/*  406 */       return null;
/*      */     }
/*  408 */     String text = disk.substring(bounds[0], bounds[1]);
/*  409 */     StringBuilder block = new StringBuilder();
/*  410 */     for (String[] kv : entries) {
/*  411 */       if (!hasKey(text, kv[0])) {
/*      */ 
/*      */         
/*  414 */         block.append(kv[2]).append('\n');
/*  415 */         block.append(indent).append(kv[0]).append(": ").append(kv[1]).append('\n');
/*      */       } 
/*  417 */     }  if (block.length() == 0) {
/*  418 */       return null;
/*      */     }
/*  420 */     String blockText = matchLineEnds(disk, block.toString());
/*  421 */     String[] lines = text.split("\n", -1);
/*  422 */     int last = -1;
/*  423 */     for (int i = 0; i < lines.length; i++) {
/*  424 */       String t = lines[i].trim();
/*  425 */       if (!t.isEmpty() && !t.startsWith("#")) {
/*  426 */         last = i;
/*      */       }
/*      */     } 
/*  429 */     StringBuilder rebuilt = new StringBuilder(); int j;
/*  430 */     for (j = 0; j <= last; j++) {
/*  431 */       if (j > 0) {
/*  432 */         rebuilt.append('\n');
/*      */       }
/*  434 */       rebuilt.append(lines[j]);
/*      */     } 
/*  436 */     rebuilt.append('\n').append(blockText);
/*  437 */     for (j = last + 1; j < lines.length; j++) {
/*  438 */       if (j > last + 1) {
/*  439 */         rebuilt.append('\n');
/*      */       }
/*  441 */       rebuilt.append(lines[j]);
/*      */     } 
/*  443 */     return disk.substring(0, bounds[0]) + disk.substring(0, bounds[0]) + String.valueOf(rebuilt);
/*      */   }
/*      */ 
/*      */   
/*      */   private void addMissingVoteOptions() {
/*  448 */     addMissingTopKeys("vote", VOTE_NEW_KEYS, "  ", "в секцию vote добавлены новые ключи (ignore-ops / afk-*).");
/*      */   }
/*      */ 
/*      */ 
/*      */   
/*      */   private static boolean hasKey(String section, String key) {
/*  454 */     return Pattern.compile("(?m)^\\s*" + Pattern.quote(key) + "\\s*:")
/*  455 */       .matcher(section).find();
/*      */   }
/*      */ 
/*      */   
/*      */   private static int[] sectionBounds(String text, String name) {
/*  460 */     String[] lines = text.split("\n", -1);
/*  461 */     int offset = 0;
/*  462 */     int start = -1;
/*  463 */     int end = -1;
/*  464 */     for (int i = 0; i < lines.length; i++) {
/*  465 */       String raw = lines[i];
/*      */ 
/*      */ 
/*      */       
/*  469 */       String line = raw.endsWith("\r") ? raw.substring(0, raw.length() - 1) : raw;
/*  470 */       if (start < 0) {
/*  471 */         if (line.matches("^" + Pattern.quote(name) + "\\s*:.*")) {
/*  472 */           start = offset;
/*      */         }
/*  474 */       } else if (!line.trim().isEmpty() && !line.trim().startsWith("#") && 
/*  475 */         !line.startsWith(" ") && !line.startsWith("\t")) {
/*  476 */         end = offset;
/*      */         break;
/*      */       } 
/*  479 */       offset += raw.length() + 1;
/*      */     } 
/*  481 */     if (start < 0) {
/*  482 */       return null;
/*      */     }
/*  484 */     if (end < 0) {
/*  485 */       end = text.length();
/*      */     }
/*  487 */     return new int[] { start, end };
/*      */   }
/*      */ 
/*      */   
/*      */   private static String matchLineEnds(String disk, String block) {
/*  492 */     if (!disk.contains("\r\n")) {
/*  493 */       return block;
/*      */     }
/*  495 */     return block.replace("\r\n", "\n").replace("\n", "\r\n");
/*      */   }
/*      */   private void addMissingSections() {
/*      */     try {
/*      */       String jar;
/*  500 */       File file = new File(this.plugin.getDataFolder(), "config.yml");
/*  501 */       if (!file.exists()) {
/*      */         return;
/*      */       }
/*      */       
/*  505 */       InputStream in = this.plugin.getResource("config.yml"); 
/*  506 */       try { if (in == null)
/*      */         
/*      */         { 
/*      */           
/*  510 */           if (in != null) in.close();  return; }  jar = new String(in.readAllBytes(), StandardCharsets.UTF_8); if (in != null) in.close();  } catch (Throwable throwable) { if (in != null)
/*  511 */           try { in.close(); } catch (Throwable throwable1) { throwable.addSuppressed(throwable1); }   throw throwable; }  String disk = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
/*      */       
/*  513 */       StringBuilder add = new StringBuilder();
/*  514 */       for (String sec : ADDED_SECTIONS) {
/*      */         
/*  516 */         if (!Pattern.compile("(?m)^" + Pattern.quote(sec) + "\\s*:").matcher(disk).find()) {
/*      */ 
/*      */           
/*  519 */           int from = jar.indexOf("#@@ " + sec);
/*  520 */           if (from >= 0)
/*      */           
/*      */           { 
/*  523 */             int to = jar.indexOf("#@@ ", from + 4);
/*  524 */             String block = ((to < 0) ? jar.substring(from) : jar.substring(from, to)).stripTrailing();
/*  525 */             add.append("\n\n").append(block).append('\n'); } 
/*      */         } 
/*  527 */       }  if (add.length() == 0) {
/*      */         return;
/*      */       }
/*  530 */       String out = disk.stripTrailing() + disk.stripTrailing();
/*  531 */       Files.write(file.toPath(), out.getBytes(StandardCharsets.UTF_8), new java.nio.file.OpenOption[0]);
/*  532 */       this.plugin.reloadConfig();
/*  533 */       this.cfg = this.plugin.getConfig();
/*  534 */       this.plugin.getLogger().info("config.yml: добавлены новые разделы (hooks / ServerProtection).");
/*  535 */     } catch (Throwable t) {
/*  536 */       this.plugin.getLogger().warning("config.yml: не удалось добавить новые разделы: " + t.getMessage());
/*      */     } 
/*      */   }
/*      */ 
/*      */ 
/*      */   
/*      */   public String commandName() {
/*  543 */     return this.commandName;
/*      */   }
/*      */   
/*      */   public List<String> aliases() {
/*  547 */     return this.commandAliases;
/*      */   }
/*      */ 
/*      */   
/*      */   public List<String> subAliases(String sub) {
/*  552 */     return this.subAliases.getOrDefault(sub.toLowerCase(Locale.ROOT), List.of(sub));
/*      */   }
/*      */   
/*      */   public String subPrimary(String sub) {
/*  556 */     List<String> a = this.subAliases.getOrDefault(sub.toLowerCase(Locale.ROOT), List.of(sub));
/*  557 */     return a.isEmpty() ? sub : a.get(0);
/*      */   }
/*      */   
/*      */   public int checkTicks() {
/*  561 */     return this.checkTicks;
/*      */   }
/*      */   
/*      */   public boolean debug() {
/*  565 */     return this.debug;
/*      */   }
/*      */   
/*      */   public boolean timeTwoUnits() {
/*  569 */     return this.timeTwoUnits;
/*      */   }
/*      */ 
/*      */ 
/*      */ 
/*      */   
/*      */   public WorldSettings world(String name) {
/*  576 */     return (name == null) ? null : this.worlds.get(name.toLowerCase(Locale.ROOT));
/*      */   }
/*      */   
/*      */   public boolean isManaged(String name) {
/*  580 */     return (world(name) != null && (world(name)).enabled);
/*      */   }
/*      */   
/*      */   public Map<String, WorldSettings> worlds() {
/*  584 */     return this.worlds;
/*      */   }
/*      */ 
/*      */ 
/*      */   
/*      */   public ProtectionOptions protection() {
/*  590 */     return this.protectionOptions;
/*      */   }
/*      */   
/*      */   public PvpRegionOptions pvpRegion() {
/*  594 */     return this.pvpRegionOptions;
/*      */   }
/*      */   
/*      */   public ArenaOptions arena() {
/*  598 */     return this.arenaOptions;
/*      */   }
/*      */ 
/*      */   
/*      */   public HelpOptions help() {
/*  603 */     if (this.helpOptions == null) {
/*  604 */       this.helpOptions = new HelpOptions(this.cfg.getConfigurationSection("help"));
/*      */     }
/*  606 */     return this.helpOptions;
/*      */   }
/*      */ 
/*      */   
/*      */   public TimersOptions timers() {
/*  611 */     return this.timersOptions;
/*      */   }
/*      */   
/*      */   public MinepacksOptions minepacks() {
/*  615 */     return this.minepacksOptions;
/*      */   }
/*      */   
/*      */   public PvpOptions pvp() {
/*  619 */     return this.pvp;
/*      */   }
/*      */   
/*      */   public KeepInvOptions keepInv() {
/*  623 */     return this.keepInv;
/*      */   }
/*      */   
/*      */   public SleepOptions sleep() {
/*  627 */     return this.sleep;
/*      */   }
/*      */   
/*      */   public VoteOptions vote() {
/*  631 */     return this.vote;
/*      */   }
/*      */   
/*      */   public StatusBarOptions statusBar() {
/*  635 */     return this.statusBar;
/*      */   }
/*      */   
/*      */   public NotifyOptions notifyOptions() {
/*  639 */     return this.notifyOptions;
/*      */   }
/*      */   
/*      */   public EffectsOptions effects() {
/*  643 */     return this.effectsOptions;
/*      */   }
/*      */   
/*      */   public OnlineOptions online() {
/*  647 */     return this.onlineOptions;
/*      */   }
/*      */   
/*      */   public AlertOptions alert() {
/*  651 */     return this.alertOptions;
/*      */   }
/*      */ 
/*      */   
/*      */   public static class WorldSettings
/*      */   {
/*      */     public final String name;
/*      */     
/*      */     public final boolean enabled;
/*      */     
/*      */     public final boolean timeEnabled;
/*      */     public final long pveTick;
/*      */     public final long pvpTick;
/*      */     
/*      */     WorldSettings(String name, boolean enabled, boolean timeEnabled, long pveTick, long pvpTick) {
/*  666 */       this.name = name;
/*  667 */       this.enabled = enabled;
/*  668 */       this.timeEnabled = timeEnabled;
/*  669 */       this.pveTick = pveTick;
/*  670 */       this.pvpTick = pvpTick;
/*      */     }
/*      */     
/*      */     static WorldSettings from(String key, ConfigurationSection s) {
/*  674 */       boolean enabled = s.getBoolean("enabled", true);
/*  675 */       boolean timeEnabled = s.getBoolean("time-enabled", true);
/*  676 */       long pve = parseTick(s.get("pve-start-tick"), 1000L);
/*  677 */       long pvp = parseTick(s.get("pvp-start-tick"), 13000L);
/*  678 */       return new WorldSettings(key, enabled, timeEnabled, pve, pvp);
/*      */     }
/*      */ 
/*      */     
/*      */     static long parseTick(Object raw, long def) {
/*  683 */       if (raw == null) {
/*  684 */         return def;
/*      */       }
/*  686 */       if (raw instanceof Number) { Number n = (Number)raw;
/*  687 */         return Math.floorMod(n.longValue(), 24000L); }
/*      */       
/*  689 */       String s = String.valueOf(raw).trim();
/*  690 */       if (s.isEmpty() || "null".equalsIgnoreCase(s)) {
/*  691 */         return def;
/*      */       }
/*  693 */       if (s.contains(":")) {
/*  694 */         String[] p = s.split(":");
/*      */         try {
/*  696 */           long h = Long.parseLong(p[0].trim());
/*  697 */           long mm = (p.length > 1) ? Long.parseLong(p[1].trim()) : 0L;
/*  698 */           long tick = (h * 60L + mm) * 1000L / 60L;
/*  699 */           return Math.floorMod(tick, 24000L);
/*  700 */         } catch (NumberFormatException e) {
/*  701 */           return def;
/*      */         } 
/*      */       } 
/*      */       try {
/*  705 */         return Math.floorMod(Long.parseLong(s), 24000L);
/*  706 */       } catch (NumberFormatException e) {
/*  707 */         return def;
/*      */       } 
/*      */     }
/*      */   }
/*      */ 
/*      */   
/*      */   public static class PvpOptions
/*      */   {
/*      */     public final boolean blockInPve;
/*      */     
/*      */     public final String bypassPermission;
/*      */     
/*      */     public final boolean enforceWorldFlag;
/*      */     public final boolean bypassExactCheck;
/*      */     public final boolean bypassAttackerOnly;
    public final boolean blockMelee;
    public final boolean blockProjectiles;
    public final boolean blockWindCharges;
    public final boolean blockPets;
    public final boolean blockExplosions;
    public final boolean blockPotions;
    public final boolean blockMobExplosions;
    public final boolean blockMobProjectiles;
/*      */     
/*      */     PvpOptions(ConfigurationSection s) {
/*  724 */       this.bypassExactCheck = (s == null || s.getBoolean("bypass-exact-check", true));
/*  725 */       this.bypassAttackerOnly = (s == null || s.getBoolean("bypass-attacker-only", true));
/*  726 */       this.enforceWorldFlag = (s == null || s.getBoolean("enforce-world-flag", true));
/*  727 */       this.blockInPve = (s == null || s.getBoolean("block-in-pve", true));
      this.blockMelee = (s == null || s.getBoolean("block-melee", true));
      this.blockProjectiles = (s == null || s.getBoolean("block-projectiles", true));
      this.blockWindCharges = (s == null || s.getBoolean("block-wind-charges", true));
      this.blockPets = (s == null || s.getBoolean("block-pets", true));
      this.blockExplosions = (s == null || s.getBoolean("block-explosions", true));
      this.blockPotions = (s == null || s.getBoolean("block-potions", true));
      this.blockMobExplosions = (s != null && s.getBoolean("block-mob-explosions", false));
      this.blockMobProjectiles = (s != null && s.getBoolean("block-mob-projectiles", false));
/*  728 */       this
/*  729 */         .bypassPermission = (s == null) ? "qqshield.bypass.pvp" : s.getString("bypass-permission", "qqshield.bypass.pvp");
/*      */     }
/*      */   }
/*      */   
/*      */   public static class KeepInvOptions
/*      */   {
/*      */     public final String method;
/*      */     public final boolean eventKeepInPve;
/*      */     public final boolean eventKeepLevel;
/*      */     public final boolean gamerulePveValue;
/*      */     public final boolean gamerulePvpValue;
/*      */     
/*      */     KeepInvOptions(ConfigurationSection s) {
/*  742 */       String m = (s == null) ? "EVENT" : s.getString("method", "EVENT").toUpperCase(Locale.ROOT);
/*  743 */       this.method = "GAMERULE".equals(m) ? "GAMERULE" : "EVENT";
/*  744 */       ConfigurationSection ev = (s == null) ? null : s.getConfigurationSection("event");
/*  745 */       this.eventKeepInPve = (ev == null || ev.getBoolean("keep-in-pve", true));
/*  746 */       this.eventKeepLevel = (ev != null && ev.getBoolean("keep-level", true));
/*  747 */       ConfigurationSection gr = (s == null) ? null : s.getConfigurationSection("gamerule");
/*  748 */       this.gamerulePveValue = (gr == null || gr.getBoolean("pve-value", true));
/*  749 */       this.gamerulePvpValue = (gr != null && gr.getBoolean("pvp-value", false));
/*      */     }
/*      */   }
/*      */ 
/*      */   
/*      */   public static class SleepOptions
/*      */   {
/*      */     public final boolean blockBedEnter;
/*      */     public final boolean blockNightSkip;
/*      */     public final boolean blockDaySkip;
/*      */     
/*      */     SleepOptions(ConfigurationSection s) {
/*  761 */       this.blockDaySkip = (s == null || s.getBoolean("block-day-skip", true));
/*  762 */       this.blockBedEnter = (s != null && s.getBoolean("block-bed-enter", false));
/*  763 */       this.blockNightSkip = (s == null || s.getBoolean("block-night-skip", true));
/*      */     }
/*      */   }
/*      */ 
/*      */   
/*      */   public static class VoteOptions
/*      */   {
/*      */     public final boolean enabled;
/*      */     
/*      */     public final Double percent;
/*      */     
/*      */     public final boolean autoStartAtNight;
/*      */     
/*      */     public final long durationSeconds;
/*      */     
/*      */     public final long cooldownSeconds;
/*      */     
/*      */     public final int minPlayers;
/*      */     
/*      */     public final String playerScope;
/*      */     
/*      */     public final boolean voteFromAnyWorld;
/*      */     
/*      */     public final boolean onlyManagedWorlds;
/*      */     
/*      */     public final boolean autoVoteOnBed;
/*      */     
/*      */     public final boolean gsitHook;
/*      */     
/*      */     public final String bypassPermission;
/*      */     
/*      */     public final String ignoreBypassPermission;
/*      */     
/*      */     public final String includePermission;
/*      */     
/*      */     public final Set<GameMode> ignoredGameModes;
/*      */     
/*      */     public final boolean ignoreVanished;
/*      */     
/*      */     public final boolean ignoreAfk;
/*      */     
/*      */     public final boolean ignoreOps;
/*      */     
/*      */     public final int afkTimeoutSeconds;
/*      */     
/*      */     public final boolean afkPurgeVotes;
/*      */     
/*      */     public final boolean autoSleepEnabled;
/*      */     
/*      */     public final String autoSleepPermission;
/*      */     
/*      */     public final boolean autoSleepDefaultOn;
/*      */     public final Config.ExcludedNotifyOptions excludedNotify;
/*      */     public final Config.DamageOptions damage;
/*      */     public final Config.CompleteOptions complete;
/*      */     public final Config.VoteBossbar bossbar;
/*      */     
/*      */     VoteOptions(QQShield plugin, FileConfiguration cfg, ConfigurationSection s) {
/*      */       Set<GameMode> gm;
/*  822 */       this.enabled = (s == null || s.getBoolean("enabled", true));
/*  823 */       if (s == null) {
/*  824 */         this.percent = null;
/*  825 */         this.autoStartAtNight = true;
/*  826 */         this.durationSeconds = -1L;
/*  827 */         this.cooldownSeconds = 0L;
/*  828 */         this.minPlayers = 0;
/*  829 */         this.playerScope = "ALL";
/*  830 */         this.voteFromAnyWorld = true;
/*  831 */         this.onlyManagedWorlds = true;
/*  832 */         this.autoVoteOnBed = true;
/*  833 */         this.gsitHook = true;
/*  834 */         this.bypassPermission = "qqshield.bypass.vote";
/*  835 */         this.ignoreBypassPermission = "qqshield.vote.ignore.bypass";
/*  836 */         this.includePermission = "qqshield.vote.include";
/*  837 */         this.ignoredGameModes = Config.defaultIgnoredGameModes();
/*  838 */         this.ignoreVanished = true;
/*  839 */         this.ignoreAfk = true;
/*  840 */         this.ignoreOps = true;
/*  841 */         this.afkTimeoutSeconds = 180;
/*  842 */         this.afkPurgeVotes = true;
/*  843 */         this.autoSleepEnabled = true;
/*  844 */         this.autoSleepPermission = "qqshield.autosleep";
/*  845 */         this.autoSleepDefaultOn = true;
/*  846 */         this.excludedNotify = new Config.ExcludedNotifyOptions(null);
/*  847 */         this.damage = new Config.DamageOptions(plugin, null);
/*  848 */         this.complete = new Config.CompleteOptions(null);
/*  849 */         this.bossbar = new Config.VoteBossbar(null);
/*      */         return;
/*      */       } 
/*  852 */       this.percent = Config.parsePercent(cfg.get("vote.percent"));
/*  853 */       this.autoStartAtNight = s.getBoolean("auto-start-at-night", true);
/*  854 */       this.durationSeconds = s.getLong("duration-seconds", -1L);
/*  855 */       this.cooldownSeconds = Math.max(0L, s.getLong("cooldown-seconds", 0L));
/*  856 */       this.minPlayers = Math.max(0, s.getInt("min-players", 0));
/*  857 */       String ps = s.getString("player-scope", "ALL").toUpperCase(Locale.ROOT);
/*  858 */       this.playerScope = "MANAGED".equals(ps) ? "MANAGED" : "ALL";
/*  859 */       this.voteFromAnyWorld = s.getBoolean("vote-from-any-world", true);
/*  860 */       this.onlyManagedWorlds = s.getBoolean("only-managed-worlds", true);
/*  861 */       this.autoVoteOnBed = s.getBoolean("auto-vote-on-bed", true);
/*  862 */       this.gsitHook = s.getBoolean("gsit-hook", true);
/*  863 */       this.bypassPermission = s.getString("bypass-permission", "qqshield.bypass.vote");
/*  864 */       this.ignoreBypassPermission = s.getString("ignore-bypass-permission", "qqshield.vote.ignore.bypass");
/*  865 */       this.includePermission = s.getString("include-permission", "qqshield.vote.include");
/*      */       
/*  867 */       if (s.contains("ignore-gamemodes") && !s.getStringList("ignore-gamemodes").isEmpty()) {
/*  868 */         gm = new HashSet<>();
/*  869 */         for (String g : s.getStringList("ignore-gamemodes")) {
/*      */           try {
/*  871 */             gm.add(GameMode.valueOf(g.trim().toUpperCase(Locale.ROOT)));
/*  872 */           } catch (IllegalArgumentException illegalArgumentException) {}
/*      */         } 
/*      */       } else {
/*      */         
/*  876 */         gm = Config.defaultIgnoredGameModes();
/*      */       } 
/*  878 */       this.ignoredGameModes = gm;
/*  879 */       this.ignoreVanished = s.getBoolean("ignore-vanished", true);
/*  880 */       this.ignoreAfk = s.getBoolean("ignore-afk", true);
/*  881 */       this.ignoreOps = s.getBoolean("ignore-ops", true);
/*  882 */       this.afkTimeoutSeconds = Math.max(0, s.getInt("afk-timeout-seconds", 180));
/*  883 */       this.afkPurgeVotes = s.getBoolean("afk-purge-votes", true);
/*  884 */       ConfigurationSection as = s.getConfigurationSection("auto-sleep");
/*  885 */       this.autoSleepEnabled = (as == null || as.getBoolean("enabled", true));
/*  886 */       this
/*  887 */         .autoSleepPermission = (as == null) ? "qqshield.autosleep" : as.getString("permission", "qqshield.autosleep");
/*      */       
/*  889 */       String autoDefault = (as == null) ? "ON" : as.getString("default-state", "ON").trim();
/*  890 */       this
/*  891 */         .autoSleepDefaultOn = (!autoDefault.equalsIgnoreCase("OFF") && !autoDefault.equalsIgnoreCase("false") && !autoDefault.equalsIgnoreCase("no") && !autoDefault.equals("0"));
/*  892 */       this.excludedNotify = new Config.ExcludedNotifyOptions(s.getConfigurationSection("excluded-notify"));
/*  893 */       this.damage = new Config.DamageOptions(plugin, s.getConfigurationSection("damage"));
/*  894 */       this.complete = new Config.CompleteOptions(s.getConfigurationSection("complete"));
/*  895 */       this.bossbar = new Config.VoteBossbar(s.getConfigurationSection("bossbar"));
/*      */     }
/*      */ 
/*      */     
/*      */     public boolean disabled() {
/*  900 */       return (!this.enabled || this.percent == null || this.percent.doubleValue() <= 0.0D);
/*      */     }
/*      */   }
/*      */ 
/*      */   
/*      */   public static class ExcludedNotifyOptions
/*      */   {
/*      */     public final boolean enabled;
/*      */     
/*      */     public final boolean repeat;
/*      */     
/*      */     public final List<String> reasons;
/*      */ 
/*      */     
/*      */     ExcludedNotifyOptions(ConfigurationSection s) {
/*  915 */       this.enabled = (s == null || s.getBoolean("enabled", true));
/*  916 */       this.repeat = (s != null && s.getBoolean("repeat", false));
/*  917 */       this.reasons = (s == null) ? List.of() : s.getStringList("reasons");
/*      */     }
/*      */ 
/*      */     
/*      */     public boolean shouldNotify(String reason) {
/*  922 */       if (!this.enabled || reason == null) {
/*  923 */         return false;
/*      */       }
/*  925 */       if (this.reasons.isEmpty()) {
/*  926 */         return false;
/*      */       }
/*  928 */       for (String r : this.reasons) {
/*  929 */         if (r != null && r.equalsIgnoreCase(reason.trim())) {
/*  930 */           return true;
/*      */         }
/*      */       } 
/*  933 */       return false;
/*      */     }
/*      */   }
/*      */ 
/*      */   
/*      */   static Set<GameMode> defaultIgnoredGameModes() {
/*  939 */     Set<GameMode> s = new HashSet<>();
/*  940 */     s.add(GameMode.ADVENTURE);
/*  941 */     s.add(GameMode.CREATIVE);
/*  942 */     s.add(GameMode.SPECTATOR);
/*  943 */     return s;
/*      */   }
/*      */ 
/*      */   
/*      */   static Double parsePercent(Object raw) {
/*  948 */     if (raw == null) {
/*  949 */       return null;
/*      */     }
/*  951 */     if (raw instanceof Number) { Number n = (Number)raw;
/*  952 */       double d = n.doubleValue();
/*  953 */       return (d <= 0.0D) ? null : Double.valueOf(Math.min(100.0D, d)); }
/*      */     
/*  955 */     String s = String.valueOf(raw).trim();
/*  956 */     if (s.isEmpty() || "null".equalsIgnoreCase(s)) {
/*  957 */       return null;
/*      */     }
/*      */     try {
/*  960 */       double d = Double.parseDouble(s.replace(',', '.'));
/*  961 */       return (d <= 0.0D) ? null : Double.valueOf(Math.min(100.0D, d));
/*  962 */     } catch (NumberFormatException e) {
/*  963 */       return null;
/*      */     } 
/*      */   }
/*      */ 
/*      */   
/*      */   public static class DamageOptions
/*      */   {
/*      */     public static final String MODE_OFF = "OFF";
/*      */     
/*      */     public static final String MODE_ALWAYS = "ALWAYS";
/*      */     
/*      */     public static final String MODE_DELAY = "DELAY";
/*      */     
/*      */     public final String mode;
/*      */     
/*      */     public final long delaySeconds;
/*      */     
/*      */     public final double minDamage;
/*      */     
/*      */     public final boolean cooldownBossbar;
/*      */     
/*      */     public final Set<EntityDamageEvent.DamageCause> ignoreCauses;
/*      */     
/*      */     public final Set<EntityDamageEvent.DamageCause> resetCauses;
/*      */     
/*      */     public final Set<String> resetSources;
/*      */     
/*      */     public final boolean onlyManagedWorlds;
/*      */     public final boolean mobDamageResetsVote;
/*      */     
/*      */     DamageOptions(QQShield plugin, ConfigurationSection s) {
/*  994 */       String raw = (s == null) ? "DELAY" : s.getString("mode", "DELAY");
/*  995 */       String m = (raw == null) ? "DELAY" : raw.trim().toUpperCase(Locale.ROOT);
/*  996 */       if ("OFF".equals(m) || "NONE".equals(m) || "DISABLED".equals(m)) {
/*  997 */         this.mode = "OFF";
/*  998 */       } else if ("ALWAYS".equals(m)) {
/*  999 */         this.mode = "ALWAYS";
/* 1000 */       } else if ("DELAY".equals(m)) {
/* 1001 */         this.mode = "DELAY";
/*      */       } else {
/* 1003 */         this.mode = "DELAY";
/* 1004 */         if (plugin != null) {
/* 1005 */           plugin.getLogger().warning("vote.damage.mode: неизвестное значение '" + raw + "' — использовано DELAY. Допустимо: OFF, ALWAYS, DELAY.");
/*      */         }
/*      */       } 
/*      */ 
/*      */       
/* 1010 */       this.delaySeconds = Math.max(0L, (s != null && s.contains("delay-seconds")) ? 
/* 1011 */           s.getLong("delay-seconds", 5L) : 5L);
/* 1012 */       this.minDamage = Math.max(0.0D, (s != null) ? s.getDouble("min-damage", 0.0D) : 0.0D);
/* 1013 */       this.cooldownBossbar = (s == null || s.getBoolean("cooldown-bossbar", true));
/* 1014 */       this.onlyManagedWorlds = (s == null || s.getBoolean("only-in-managed-worlds", true));
/* 1015 */       this.mobDamageResetsVote = (s != null && s.getBoolean("mob-damage-resets-vote", false));
/* 1016 */       this.ignoreCauses = new HashSet<>();
/* 1017 */       this.resetCauses = new HashSet<>();
/* 1018 */       this.resetSources = new HashSet<>();
/* 1019 */       if (s != null) {
/* 1020 */         for (String cause : s.getStringList("ignore-causes")) {
/* 1021 */           if (cause == null || cause.trim().isEmpty()) {
/*      */             continue;
/*      */           }
/*      */           try {
/* 1025 */             this.ignoreCauses.add(EntityDamageEvent.DamageCause.valueOf(cause
/* 1026 */                   .trim().toUpperCase(Locale.ROOT)));
/* 1027 */           } catch (IllegalArgumentException ignored) {
/* 1028 */             if (plugin != null) {
/* 1029 */               plugin.getLogger().warning("vote.damage.ignore-causes: неизвестная причина урона '" + cause + "' — пропущена (см. EntityDamageEvent.DamageCause).");
/*      */             }
/*      */           } 
/*      */         } 
/*      */         
/* 1034 */         for (String cause : s.getStringList("reset-causes")) {
/* 1035 */           if (cause == null) {
/*      */             continue;
/*      */           }
/* 1038 */           String c = cause.trim().toUpperCase(Locale.ROOT);
/* 1039 */           if (c.isEmpty()) {
/*      */             continue;
/*      */           }
/*      */           
/* 1043 */           if ("PLAYER".equals(c) || "MOB".equals(c)) {
/* 1044 */             this.resetSources.add(c);
/*      */             continue;
/*      */           } 
/*      */           try {
/* 1048 */             this.resetCauses.add(EntityDamageEvent.DamageCause.valueOf(c));
/* 1049 */           } catch (IllegalArgumentException ignored) {
/* 1050 */             if (plugin != null) {
/* 1051 */               plugin.getLogger().warning("vote.damage.reset-causes: неизвестная причина урона '" + cause + "' — пропущена (допустимо: PLAYER, MOB или причина из EntityDamageEvent.DamageCause).");
/*      */             }
/*      */           } 
/*      */         } 
/*      */       } 
/*      */     }
/*      */ 
/*      */ 
/*      */ 
/*      */     
/*      */     public boolean off() {
/* 1062 */       return "OFF".equals(this.mode);
/*      */     }
/*      */   }
/*      */ 
/*      */   
/*      */   public static class CompleteOptions
/*      */   {
/*      */     public final double skipSeconds;
/*      */     
/*      */     public final long targetTick;
/*      */     public final boolean abortOnDamage;
/*      */     public final boolean abortOnMobDamage;
/*      */     
/*      */     CompleteOptions(ConfigurationSection s) {
/* 1076 */       this.skipSeconds = Math.max(0.0D, (s == null) ? 20.0D : s.getDouble("skip-seconds", 20.0D));
/* 1077 */       long def = (s == null) ? -1L : s.getLong("target-tick", -1L);
/* 1078 */       this.targetTick = (def < 0L) ? -1L : Math.floorMod(def, 24000L);
/* 1079 */       this.abortOnDamage = (s == null || s.getBoolean("abort-on-damage", true));
/* 1080 */       this.abortOnMobDamage = (s != null && s.getBoolean("abort-on-mob-damage", false));
/*      */     }
/*      */   }
/*      */ 
/*      */   
/*      */   public static class VoteBossbar
/*      */   {
/*      */     public final boolean enabled;
/*      */     public final int updateTicks;
/*      */     public final BarStyle style;
/*      */     public final String showTo;
/*      */     public final BarColor colorEmpty;
/*      */     public final BarColor colorMid;
/*      */     public final BarColor colorFull;
/*      */     public final int colorMidBelow;
/*      */     public final int colorFullBelow;
/*      */     public final List<Config.TextStage> texts;
/*      */     public final String skippingText;
/*      */     public final BarColor skippingColor;
/*      */     
/*      */     VoteBossbar(ConfigurationSection s) {
/*      */       BarStyle st;
/* 1102 */       if (s == null) {
/* 1103 */         this.enabled = true;
/* 1104 */         this.updateTicks = 10;
/* 1105 */         this.style = BarStyle.SEGMENTED_10;
/* 1106 */         this.showTo = "ALL";
/* 1107 */         this.colorEmpty = BarColor.YELLOW;
/* 1108 */         this.colorMid = BarColor.PURPLE;
/* 1109 */         this.colorFull = BarColor.GREEN;
/* 1110 */         this.colorMidBelow = 50;
/* 1111 */         this.colorFullBelow = 90;
/* 1112 */         this.texts = new ArrayList<>(List.of(new Config.TextStage(0, 39, "&eНочь! Голосуйте за пропуск: &7{votes}&8/&f{needed}"), new Config.TextStage(40, 79, "&6Ночь! Уже &f{votes}&6/&f{needed} &8({percent}%)"), new Config.TextStage(80, 100, "&aПочти! &f{votes}&a/&f{needed} &8({percent}%)")));
/*      */ 
/*      */ 
/*      */         
/* 1116 */         this.skippingText = "&bНочь пропускается...";
/* 1117 */         this.skippingColor = BarColor.BLUE;
/*      */         return;
/*      */       } 
/* 1120 */       this.enabled = s.getBoolean("enabled", true);
/* 1121 */       this.updateTicks = Math.max(1, s.getInt("update-ticks", 10));
/*      */       
/*      */       try {
/* 1124 */         st = BarStyle.valueOf(s.getString("style", "SEGMENTED_10"));
/* 1125 */       } catch (IllegalArgumentException e) {
/* 1126 */         st = BarStyle.SEGMENTED_10;
/*      */       } 
/* 1128 */       this.style = st;
/* 1129 */       String st2 = s.getString("show-to", "ALL").toUpperCase(Locale.ROOT);
/* 1130 */       this.showTo = "MANAGED".equals(st2) ? "MANAGED" : "ALL";
/* 1131 */       this.colorEmpty = Colors.bar(s.getString("color-empty", "YELLOW"), BarColor.YELLOW);
/* 1132 */       this.colorMid = Colors.bar(s.getString("color-mid", "PURPLE"), BarColor.PURPLE);
/* 1133 */       this.colorFull = Colors.bar(s.getString("color-full", "GREEN"), BarColor.GREEN);
/* 1134 */       this.skippingColor = Colors.bar(s.getString("color-skipping", "BLUE"), BarColor.BLUE);
/* 1135 */       this.colorMidBelow = Math.max(0, Math.min(100, s.getInt("color-mid-below", 50)));
/* 1136 */       this.colorFullBelow = Math.max(this.colorMidBelow, Math.min(100, s.getInt("color-full-below", 90)));
/* 1137 */       this.texts = new ArrayList<>();
/* 1138 */       ConfigurationSection ts = s.getConfigurationSection("texts");
/* 1139 */       if (ts != null) {
/* 1140 */         for (String range : ts.getKeys(false)) {
/* 1141 */           String text = ts.getString(range);
/* 1142 */           if (text == null) {
/*      */             continue;
/*      */           }
/* 1145 */           String[] p = range.split("-");
/*      */           try {
/* 1147 */             int lo = Integer.parseInt(p[0].trim());
/* 1148 */             int hi = (p.length > 1) ? Integer.parseInt(p[1].trim()) : lo;
/* 1149 */             this.texts.add(new Config.TextStage(lo, hi, text));
/* 1150 */           } catch (NumberFormatException numberFormatException) {}
/*      */         } 
/*      */       }
/*      */       
/* 1154 */       if (this.texts.isEmpty()) {
/* 1155 */         this.texts.add(new Config.TextStage(0, 100, "&eНочь! Голосуйте за пропуск: &7{votes}&8/&f{needed}"));
/*      */       }
/* 1157 */       this.skippingText = s.getString("skipping-text", "&bНочь пропускается...");
/*      */     }
/*      */   }
/*      */   
/*      */   public static class TextStage
/*      */   {
/*      */     public final int lo;
/*      */     public final int hi;
/*      */     public final String text;
/*      */     
/*      */     TextStage(int lo, int hi, String text) {
/* 1168 */       this.lo = lo;
/* 1169 */       this.hi = hi;
/* 1170 */       this.text = text;
/*      */     }
/*      */   }
/*      */   
/*      */   public static class StatusBarOptions
/*      */   {
/*      */     public final boolean enabled;
/*      */     public final String mode;
/*      */     public final long countdownEverySeconds;
/*      */     public final long countdownShowSeconds;
/*      */     public final int updateTicks;
/*      */     public final BarStyle style;
/*      */     public final BarColor pveColor;
/*      */     public final BarColor pvpColor;
/*      */     public final BarColor countdownColor;
/*      */     public final double pveFill;
/*      */     public final double pvpFill;
/*      */     public final String pveText;
/*      */     public final String pvpText;
/*      */     public final String countdownText;
/*      */     
/*      */     StatusBarOptions(ConfigurationSection s) {
/*      */       BarStyle st;
/* 1193 */       if (s == null) {
/* 1194 */         this.enabled = false;
/* 1195 */         this.mode = "COUNTDOWN";
/* 1196 */         this.countdownEverySeconds = 300L;
/* 1197 */         this.countdownShowSeconds = 10L;
/* 1198 */         this.updateTicks = 10;
/* 1199 */         this.style = BarStyle.SEGMENTED_10;
/* 1200 */         this.pveColor = BarColor.GREEN;
/* 1201 */         this.pvpColor = BarColor.RED;
/* 1202 */         this.countdownColor = BarColor.YELLOW;
/* 1203 */         this.pveFill = 0.0D;
/* 1204 */         this.pvpFill = 1.0D;
/* 1205 */         this.pveText = "&aДень (PVE) — PVP выключено, инвентарь сохраняется";
/* 1206 */         this.pvpText = "&cНочь (PVP) — PVP включено, инвентарь теряется";
/* 1207 */         this.countdownText = "&eДо смены режима: {time} ({next-phase})";
/*      */         return;
/*      */       } 
/* 1210 */       this.enabled = s.getBoolean("enabled", false);
/* 1211 */       String m = s.getString("mode", "COUNTDOWN").toUpperCase(Locale.ROOT);
/* 1212 */       this.mode = ("ALWAYS".equals(m) || "PVP_ONLY".equals(m) || "COUNTDOWN".equals(m)) ? m : "OFF";
/* 1213 */       this.countdownEverySeconds = Math.max(1L, s.getLong("countdown.every-seconds", 300L));
/* 1214 */       this.countdownShowSeconds = Math.max(1L, s.getLong("countdown.show-seconds", 10L));
/* 1215 */       this.updateTicks = Math.max(1, s.getInt("update-ticks", 10));
/*      */       
/*      */       try {
/* 1218 */         st = BarStyle.valueOf(s.getString("style", "SEGMENTED_10"));
/* 1219 */       } catch (IllegalArgumentException e) {
/* 1220 */         st = BarStyle.SEGMENTED_10;
/*      */       } 
/* 1222 */       this.style = st;
/* 1223 */       this.pveColor = Colors.bar(s.getString("colors.pve", "GREEN"), BarColor.GREEN);
/* 1224 */       this.pvpColor = Colors.bar(s.getString("colors.pvp", "RED"), BarColor.RED);
/* 1225 */       this.countdownColor = Colors.bar(s.getString("colors.countdown", "YELLOW"), BarColor.YELLOW);
/* 1226 */       this.pveFill = clampFill(s.getDouble("fill.pve", 0.0D));
/* 1227 */       this.pvpFill = clampFill(s.getDouble("fill.pvp", 1.0D));
/* 1228 */       this.pveText = s.getString("texts.pve", "&aДень (PVE) — PVP выключено, инвентарь сохраняется");
/* 1229 */       this.pvpText = s.getString("texts.pvp", "&cНочь (PVP) — PVP включено, инвентарь теряется");
/* 1230 */       this.countdownText = s.getString("texts.countdown", "&eДо смены режима: {time} ({next-phase})");
/*      */     }
/*      */     
/*      */     private static double clampFill(double v) {
/* 1234 */       return Math.max(0.0D, Math.min(1.0D, v));
/*      */     }
/*      */   }
/*      */   
/*      */   public static class NotifyOptions
/*      */   {
/*      */     public final boolean phaseChange;
/*      */     public final boolean voteStart;
/*      */     public final boolean voteExpired;
/*      */     public final boolean nightSkipped;
/*      */     public final boolean voteReached;
/*      */     public final boolean voteDamage;
/*      */     public final boolean voteRestored;
/*      */     public final boolean voteAborted;
/*      */     public final boolean pvpDenied;
/*      */     
/*      */     NotifyOptions(ConfigurationSection s) {
/* 1251 */       if (s == null) {
/* 1252 */         this.phaseChange = true;
/* 1253 */         this.voteStart = true;
/* 1254 */         this.voteExpired = true;
/* 1255 */         this.nightSkipped = true;
/* 1256 */         this.voteReached = true;
/* 1257 */         this.voteDamage = true;
/* 1258 */         this.voteRestored = true;
/* 1259 */         this.voteAborted = true;
/* 1260 */         this.pvpDenied = true;
/*      */         return;
/*      */       } 
/* 1263 */       this.phaseChange = s.getBoolean("phase-change", true);
/* 1264 */       this.voteStart = s.getBoolean("vote-start", true);
/* 1265 */       this.voteExpired = s.getBoolean("vote-expired", true);
/* 1266 */       this.nightSkipped = s.getBoolean("night-skipped", true);
/* 1267 */       this.voteReached = s.getBoolean("vote-reached", true);
/* 1268 */       this.voteDamage = s.getBoolean("vote-damage", true);
/* 1269 */       this.voteRestored = s.getBoolean("vote-restored", true);
/* 1270 */       this.voteAborted = s.getBoolean("vote-aborted", true);
/* 1271 */       this.pvpDenied = s.getBoolean("pvp-denied", true);
/*      */     }
/*      */   }
/*      */ 
/*      */   
/*      */   public static class EffectsOptions
/*      */   {
/*      */     public final boolean enabled;
/*      */     
/*      */     public final boolean applyOnSkip;
/*      */     
/*      */     public final boolean applyOnMorning;
/*      */     
/*      */     public final boolean ignoreOps;
/*      */     
/*      */     public final String bypassPermission;
/*      */     
/*      */     public final String scope;
/*      */     
/*      */     public final int maxPositiveLevel;
/*      */     public final int maxNegativeLevel;
/*      */     public final int negativeResetTo;
/*      */     public final Map<Integer, List<String>> positive;
/*      */     public final Map<Integer, List<String>> negative;
/*      */     
/*      */     EffectsOptions(ConfigurationSection s) {
/* 1297 */       if (s == null) {
/* 1298 */         this.enabled = true;
/* 1299 */         this.applyOnSkip = true;
/* 1300 */         this.applyOnMorning = true;
/* 1301 */         this.ignoreOps = true;
/* 1302 */         this.bypassPermission = "qqshield.effects.bypass";
/* 1303 */         this.scope = "ALL";
/* 1304 */         this.maxPositiveLevel = 4;
/* 1305 */         this.maxNegativeLevel = 4;
/* 1306 */         this.negativeResetTo = 1;
/* 1307 */         this.positive = Map.of();
/* 1308 */         this.negative = Map.of();
/*      */         return;
/*      */       } 
/* 1311 */       this.enabled = s.getBoolean("enabled", true);
/* 1312 */       this.applyOnSkip = s.getBoolean("apply-on-skip", true);
/* 1313 */       this.applyOnMorning = s.getBoolean("apply-on-morning", true);
/* 1314 */       this.ignoreOps = s.getBoolean("ignore-ops", true);
/* 1315 */       this.bypassPermission = s.getString("bypass-permission", "qqshield.effects.bypass");
/* 1316 */       String sc = s.getString("count-scope", "ALL");
/* 1317 */       this.scope = "MANAGED".equalsIgnoreCase(sc) ? "MANAGED" : "ALL";
/* 1318 */       this.maxPositiveLevel = Math.max(1, s.getInt("max-positive-level", 4));
/* 1319 */       this.maxNegativeLevel = Math.max(1, s.getInt("max-negative-level", 4));
/* 1320 */       this.negativeResetTo = Math.max(0, s.getInt("negative-reset-to", 1));
/* 1321 */       this.positive = readLevels(s.getConfigurationSection("positive"));
/* 1322 */       this.negative = readLevels(s.getConfigurationSection("negative"));
/*      */     }
/*      */     
/*      */     private static Map<Integer, List<String>> readLevels(ConfigurationSection s) {
/* 1326 */       Map<Integer, List<String>> map = new HashMap<>();
/* 1327 */       if (s == null) {
/* 1328 */         return map;
/*      */       }
/* 1330 */       for (String k : s.getKeys(false)) {
/*      */         try {
/* 1332 */           map.put(Integer.valueOf(Integer.parseInt(k.trim())), new ArrayList<>(s.getStringList(k)));
/* 1333 */         } catch (NumberFormatException numberFormatException) {}
/*      */       } 
/*      */       
/* 1336 */       return map;
/*      */     }
/*      */   }
/*      */ 
/*      */ 
/*      */   
/*      */   public static class OnlineOptions
/*      */   {
/*      */     public final boolean enabled;
/*      */     
/*      */     public final String defaultState;
/*      */ 
/*      */     
/*      */     OnlineOptions(ConfigurationSection s) {
/* 1350 */       this.enabled = (s != null && s.getBoolean("enabled", false));
/* 1351 */       String d = (s == null) ? "PVE" : s.getString("default-state", "PVE");
/* 1352 */       this.defaultState = "PVP".equalsIgnoreCase(d) ? "PVP" : "PVE";
/*      */     }
/*      */   }
/*      */ 
/*      */   
/*      */   public static class AlertOptions
/*      */   {
/*      */     public final long seconds;
/*      */     
/*      */     AlertOptions(ConfigurationSection s) {
/* 1362 */       this.seconds = Math.max(0L, (s != null) ? s.getLong("seconds", 30L) : 30L);
/*      */     }
/*      */   }
/*      */ 
/*      */   
/*      */   public static class MinepacksOptions
/*      */   {
/*      */     public final boolean enabled;
/*      */     public final boolean keepInPve;
/*      */     public final boolean keepInPvp;
/*      */     public final String keepPermission;
/*      */     
/*      */     MinepacksOptions(ConfigurationSection s) {
/* 1375 */       this.enabled = (s == null || s.getBoolean("enabled", true));
/* 1376 */       this.keepInPve = (s == null || s.getBoolean("keep-backpack-in-pve", true));
/* 1377 */       this.keepInPvp = (s != null && s.getBoolean("keep-backpack-in-pvp", false));
/* 1378 */       this
/* 1379 */         .keepPermission = (s == null) ? "backpack.keepOnDeath" : s.getString("permission", "backpack.keepOnDeath");
/*      */     }
/*      */   }
/*      */   
/*      */   public static class ProtectionOptions
/*      */   {
/*      */     public final boolean enabled;
/*      */     public final String permission;
/*      */     public final boolean exactPermission;
/*      */     public final long requiredSeconds;
/*      */     public final boolean adventureMode;
/* 1390 */     public final Set<String> restrict = new HashSet<>();
/*      */     
/*      */     public final boolean countWhileAfk;
/*      */     public final boolean useVanillaStatistic;
/*      */     public final boolean barEnabled;
/*      */     public final String barTitle;
/*      */     public final BarColor barColor;
/*      */     public final BarStyle barStyle;
/*      */     public final List<String> startCommands;
/*      */     public final List<String> commands;
/*      */     public final GameMode afterMode;
/*      */     
/*      */     ProtectionOptions(ConfigurationSection s) {
/* 1403 */       this.enabled = (s != null && s.getBoolean("Enabled", false));
/*      */       
/* 1405 */       String perm = (s == null) ? "qqshield.protection.bypass" : s.getString("Permission", "qqshield.protection.bypass");
/* 1406 */       this.permission = (perm == null) ? "" : perm.trim();
/* 1407 */       this.exactPermission = (s == null || s.getBoolean("ExactPermissionCheck", true));
/* 1408 */       double minutes = (s == null) ? 30.0D : s.getDouble("RequiredMinutes", 30.0D);
/* 1409 */       this.requiredSeconds = Math.max(1L, Math.round(minutes * 60.0D));
/* 1410 */       this.adventureMode = ((s != null && "ADVENTURE".equalsIgnoreCase(s.getString("Mode", "ADVENTURE"))) || s == null);
/*      */ 
/*      */       
/* 1413 */       List<String> r = (s == null) ? List.of("BREAK", "PLACE", "ATTACK_PLAYERS", "BUCKETS", "IGNITE") : s.getStringList("Restrict");
/* 1414 */       for (String x : r) {
/* 1415 */         if (x != null && !x.isBlank()) {
/* 1416 */           this.restrict.add(x.trim().toUpperCase(Locale.ROOT));
/*      */         }
/*      */       } 
/* 1419 */       this.countWhileAfk = (s != null && s.getBoolean("CountWhileAfk", false));
/* 1420 */       this.useVanillaStatistic = (s == null || s.getBoolean("UseVanillaStatistic", true));
/* 1421 */       ConfigurationSection bb = (s == null) ? null : s.getConfigurationSection("BossBar");
/* 1422 */       this.barEnabled = (bb == null || bb.getBoolean("Enabled", true));
/* 1423 */       this
/* 1424 */         .barTitle = (bb == null) ? "<red>Защита новичка</red> <gray>•</gray> <white>{time}</white>" : bb.getString("Title", "<red>Защита новичка</red> <gray>•</gray> <white>{time}</white>");
/* 1425 */       this.barColor = Colors.bar((bb == null) ? "YELLOW" : bb.getString("Color", "YELLOW"), BarColor.YELLOW);
/* 1426 */       BarStyle st = BarStyle.SOLID;
/* 1427 */       if (bb != null) {
/*      */         try {
/* 1429 */           st = BarStyle.valueOf(bb.getString("Style", "SOLID").trim().toUpperCase(Locale.ROOT));
/* 1430 */         } catch (IllegalArgumentException illegalArgumentException) {}
/*      */       }
/*      */ 
/*      */       
/* 1434 */       this.barStyle = st;
/* 1435 */       this.startCommands = (s == null) ? List.of() : new ArrayList<>(s.getStringList("StartCommands"));
/*      */       
/* 1437 */       List<String> end = (s == null) ? new ArrayList<>() : new ArrayList<>(s.getStringList("EndCommands"));
/* 1438 */       if (end.isEmpty() && s != null) {
/* 1439 */         end = new ArrayList<>(s.getStringList("Commands"));
/*      */       }
/* 1441 */       this.commands = end;
/* 1442 */       GameMode after = GameMode.SURVIVAL;
/* 1443 */       if (s != null) {
/*      */         try {
/* 1445 */           after = GameMode.valueOf(s.getString("GameModeAfter", "SURVIVAL")
/* 1446 */               .trim().toUpperCase(Locale.ROOT));
/* 1447 */         } catch (IllegalArgumentException illegalArgumentException) {}
/*      */       }
/*      */ 
/*      */       
/* 1451 */       this.afterMode = after;
/*      */     }
/*      */   }
/*      */   
/*      */   public static class PvpRegionOptions
/*      */   {
/*      */     public final String flag;
/*      */     public final String entryMessage;
/*      */     public final String entryChannel;
/*      */     public final long entryCooldownTicks;
/*      */     public final String exitMessage;
/*      */     public final String exitChannel;
/*      */     public final long exitCooldownTicks;
/*      */     
/*      */     PvpRegionOptions(ConfigurationSection s) {
/* 1466 */       this.flag = (s == null) ? "pvp-phase" : s.getString("flag", "pvp-phase");
/* 1467 */       ConfigurationSection e = (s == null) ? null : s.getConfigurationSection("entry");
/* 1468 */       this.entryMessage = (e == null) ? "" : e.getString("message", "");
/* 1469 */       this.entryChannel = (e == null) ? "chat" : e.getString("channel", "chat");
/* 1470 */       this.entryCooldownTicks = Math.max(0L, (e == null) ? 60L : e.getLong("cooldown-ticks", 60L));
/* 1471 */       ConfigurationSection x = (s == null) ? null : s.getConfigurationSection("exit");
/* 1472 */       this.exitMessage = (x == null) ? "" : x.getString("message", "");
/* 1473 */       this.exitChannel = (x == null) ? "chat" : x.getString("channel", "chat");
/* 1474 */       this.exitCooldownTicks = Math.max(0L, (x == null) ? 60L : x.getLong("cooldown-ticks", 60L));
/*      */     }
/*      */   }
/*      */ 
/*      */   
/*      */   public static class ArenaOptions
/*      */   {
/*      */     public final boolean enabled;
/*      */     
/*      */     public final boolean match;
/*      */     
/*      */     public final List<String> regions;
/*      */     
/*      */     public final long timerStart;
/*      */     
/*      */     public final long timerStop;
/*      */     
/*      */     public final List<String> startCommands;
/*      */     
/*      */     public final List<String> stopCommands;
/*      */     public final boolean inventoryDrop;
/*      */     public final boolean respawnInArena;
/*      */     public final Map<String, String> sounds;
/*      */     public final int minPlayers;
/*      */     public final int maxPlayers;
/*      */     public final Map<String, int[]> playerLimits;
/*      */     public final long reentryCooldownSeconds;
/*      */     public final long notifyCooldownSeconds;
/*      */     public final String safeWorld;
/*      */     public final double safeX;
/*      */     public final double safeY;
/*      */     public final double safeZ;
/*      */     public final boolean safeZoneSet;
/*      */     public final Config.ArenaFinishOptions finish;
/*      */     public final Config.ArenaPushOutOptions pushOut;
/*      */     public final Config.ArenaMessages messages;
/*      */     public final Config.ArenaCombat combat;
/*      */     public final Config.ArenaRounds rounds;
/*      */     public final Config.ArenaVisual visual;
/*      */     
/*      */     ArenaOptions(ConfigurationSection s) {
/* 1515 */       this.enabled = (s != null && s.getBoolean("Enabled", false));
/*      */       
/* 1517 */       this.match = (s == null || s.getBoolean("match", true));
/* 1518 */       this.regions = (s == null) ? List.of() : s.getStringList("regions");
/* 1519 */       this.timerStart = (s == null) ? 3L : s.getLong("timer-start", 3L);
/* 1520 */       this.timerStop = (s == null) ? 3L : s.getLong("timer-stop", 3L);
/* 1521 */       this.startCommands = (s == null) ? List.of() : s.getStringList("start-commands");
/* 1522 */       this.stopCommands = (s == null) ? List.of() : s.getStringList("stop-commands");
/* 1523 */       this.inventoryDrop = (s != null && s.getBoolean("InventoryDrop", s.getBoolean("inventory-drop", false)));
/* 1524 */       this.respawnInArena = (s == null || s.getBoolean("respawn-in-arena", true));
/* 1525 */       Map<String, String> snd = new HashMap<>();
/* 1526 */       ConfigurationSection so = (s == null) ? null : s.getConfigurationSection("sounds");
/* 1527 */       if (so != null) {
/* 1528 */         for (String key : so.getKeys(false)) {
/* 1529 */           String v = so.getString(key, "");
/* 1530 */           if (v != null && !v.isBlank()) {
/* 1531 */             snd.put(key.toLowerCase(Locale.ROOT), v.trim());
/*      */           }
/*      */         } 
/*      */       }
/* 1535 */       this.sounds = snd;
/*      */       
/* 1537 */       Config.ArenaPlayersOptions players = new Config.ArenaPlayersOptions((s == null) ? null : s.getConfigurationSection("players"));
/* 1538 */       this.minPlayers = players.min;
/* 1539 */       this.maxPlayers = players.max;
/* 1540 */       this.playerLimits = players.overrides;
/* 1541 */       this.reentryCooldownSeconds = Math.max(0L, players.reentryCooldownSeconds);
/* 1542 */       this.notifyCooldownSeconds = Math.max(0L, players.notifyCooldownSeconds);
/*      */       
/* 1544 */       ConfigurationSection sz = (s == null) ? null : s.getConfigurationSection("safe-zone");
/* 1545 */       this.safeWorld = (sz == null) ? "" : sz.getString("world", "");
/* 1546 */       this.safeX = (sz == null) ? 0.0D : sz.getDouble("x", 0.0D);
/* 1547 */       this.safeY = (sz == null) ? 0.0D : sz.getDouble("y", 0.0D);
/* 1548 */       this.safeZ = (sz == null) ? 0.0D : sz.getDouble("z", 0.0D);
/* 1549 */       this.safeZoneSet = (sz != null && (this.safeX != 0.0D || this.safeY != 0.0D || this.safeZ != 0.0D));
/*      */       
/* 1551 */       this.finish = new Config.ArenaFinishOptions((s == null) ? null : s.getConfigurationSection("finish"));
/* 1552 */       this.pushOut = new Config.ArenaPushOutOptions((s == null) ? null : s.getConfigurationSection("push-out"));
/* 1553 */       this.messages = new Config.ArenaMessages((s == null) ? null : s.getConfigurationSection("messages"));
/* 1554 */       this.combat = new Config.ArenaCombat((s == null) ? null : s.getConfigurationSection("combat"));
/* 1555 */       this.rounds = new Config.ArenaRounds((s == null) ? null : s.getConfigurationSection("rounds"));
/* 1556 */       this.visual = new Config.ArenaVisual((s == null) ? null : s.getConfigurationSection("visual"));
/*      */     }
/*      */   }
/*      */   
/*      */   private static int[] parseLimits(String raw) {
/*      */     try {
/*      */       int min, max;
/* 1563 */       String v = raw.trim();
/*      */ 
/*      */       
/* 1566 */       if (v.contains("/")) {
/* 1567 */         String[] parts = v.split("/");
/* 1568 */         min = Math.max(0, Integer.parseInt(parts[0].trim()));
/* 1569 */         max = Math.max(0, Integer.parseInt(parts[1].trim()));
/*      */       } else {
/* 1571 */         min = 0;
/* 1572 */         max = Math.max(0, Integer.parseInt(v));
/*      */       } 
/* 1574 */       if (max > 0 && min > max) {
/* 1575 */         max = min;
/*      */       }
/* 1577 */       return new int[] { min, max };
/* 1578 */     } catch (Exception e) {
/* 1579 */       return null;
/*      */     } 
/*      */   }
/*      */   
/*      */   public static class HelpOptions
/*      */   {
/*      */     public final boolean enabled;
/*      */     public final List<Config.HelpEntry> entries;
/*      */     
/*      */     HelpOptions(ConfigurationSection s) {
/* 1589 */       this.enabled = (s == null || s.getBoolean("enabled", true));
/* 1590 */       List<Config.HelpEntry> list = new ArrayList<>();
/* 1591 */       if (s != null) {
/* 1592 */         for (Map<?, ?> raw : (Iterable<Map<?, ?>>)s.getMapList("entries")) {
/* 1593 */           Config.HelpEntry e = new Config.HelpEntry(raw);
/* 1594 */           if (e != null) {
/* 1595 */             list.add(e);
/*      */           }
/*      */         } 
/*      */       }
/* 1599 */       this.entries = list;
/*      */     }
/*      */   }
/*      */   
/*      */   public static class HelpEntry
/*      */   {
/*      */     public final String command;
/*      */     public final String description;
/*      */     public final List<String> arguments;
/*      */     public final List<String> descriptions;
/*      */     
/*      */     HelpEntry(Map<?, ?> raw) {
/* 1611 */       if (raw == null) {
/* 1612 */         this.command = "";
/* 1613 */         this.description = "";
/* 1614 */         this.arguments = List.of();
/* 1615 */         this.descriptions = List.of();
/*      */         return;
/*      */       } 
/* 1618 */       this.command = str(raw.get("command"));
/* 1619 */       this.description = str(raw.get("description"));
/* 1620 */       List<String> args = new ArrayList<>();
/* 1621 */       Object a = raw.get("arguments");
/* 1622 */       if (a instanceof List) { List<?> list = (List)a;
/* 1623 */         for (Object o : list) {
/* 1624 */           if (o != null) {
/* 1625 */             args.add(String.valueOf(o));
/*      */           }
/*      */         }  }
/*      */       
/* 1629 */       this.arguments = args;
/* 1630 */       List<String> desc = new ArrayList<>();
/* 1631 */       Object d = raw.get("descriptions");
/* 1632 */       if (d instanceof List) { List<?> list = (List)d;
/* 1633 */         for (Object o : list) {
/* 1634 */           desc.add((o == null) ? "" : String.valueOf(o));
/*      */         } }
/*      */       
/* 1637 */       this.descriptions = desc;
/*      */     }
/*      */     
/*      */     private static String str(Object o) {
/* 1641 */       return (o == null) ? "" : String.valueOf(o);
/*      */     }
/*      */ 
/*      */     
/*      */     public String describe(int index) {
/* 1646 */       if (index < 0 || index >= this.descriptions.size()) {
/* 1647 */         return "";
/*      */       }
/* 1649 */       return this.descriptions.get(index);
/*      */     }
/*      */   }
/*      */ 
/*      */   
/*      */   public static class ArenaPlayersOptions
/*      */   {
/*      */     public final int min;
/*      */     public final int max;
/*      */     public final Map<String, int[]> overrides;
/*      */     public final long reentryCooldownSeconds;
/*      */     public final long notifyCooldownSeconds;
/*      */     
/*      */     ArenaPlayersOptions(ConfigurationSection s) {
/* 1663 */       this.min = Math.max(0, (s == null) ? 2 : s.getInt("min", 2));
/* 1664 */       int m = Math.max(0, (s == null) ? 2 : s.getInt("max", 2));
/* 1665 */       this.max = (this.min > 0 && m > 0 && m < this.min) ? this.min : m;
/* 1666 */       this.reentryCooldownSeconds = (s == null) ? 15L : Math.max(0L, s.getLong("reentry-cooldown-seconds", 15L));
/* 1667 */       this.notifyCooldownSeconds = (s == null) ? 5L : Math.max(0L, s.getLong("notify-cooldown-seconds", 5L));
/* 1668 */       Map<String, int[]> ov = (Map)new HashMap<>();
/* 1669 */       ConfigurationSection o = (s == null) ? null : s.getConfigurationSection("overrides");
/* 1670 */       if (o != null) {
/* 1671 */         for (String key : o.getKeys(false)) {
/* 1672 */           int[] pair = Config.parseLimits(o.getString(key, ""));
/* 1673 */           if (pair != null) {
/* 1674 */             ov.put(key.toLowerCase(Locale.ROOT), pair);
/*      */           }
/*      */         } 
/*      */       }
/* 1678 */       this.overrides = ov;
/*      */     }
/*      */   }
/*      */ 
/*      */   
/*      */   public static class ArenaFinishOptions
/*      */   {
/*      */     public final String mode;
/*      */     
/*      */     public final boolean teleport;
/*      */     
/*      */     public final int randomRadius;
/*      */     public final int randomMinY;
/*      */     public final int randomMaxY;
/*      */     public final List<String> commands;
/*      */     public final List<String> winnerRewards;
/*      */     public final List<String> loserRewards;
/*      */     public final boolean rewardsEnabled;
/*      */     
/*      */     ArenaFinishOptions(ConfigurationSection s) {
/* 1698 */       String rawMode = (s == null) ? "COMMANDS" : s.getString("mode", "COMMANDS");
/* 1699 */       if (rawMode == null || rawMode.isBlank()) {
/* 1700 */         rawMode = "COMMANDS";
/*      */       }
/* 1702 */       this.mode = rawMode.trim().toUpperCase(Locale.ROOT);
/*      */       
/* 1704 */       this.teleport = (s == null || s.getBoolean("teleport", true));
/* 1705 */       this.randomRadius = (s == null) ? 40 : Math.max(0, s.getInt("random-radius", 40));
/* 1706 */       this.randomMinY = (s == null) ? 60 : s.getInt("random-min-y", 60);
/* 1707 */       this.randomMaxY = (s == null) ? 100 : Math.max((s == null) ? 100 : s.getInt("random-min-y", 60), s
/* 1708 */           .getInt("random-max-y", 100));
/* 1709 */       this
/* 1710 */         .commands = (s == null) ? List.of("asConsole! cmi spawn %player_name% -s") : s.getStringList("commands");
/* 1711 */       ConfigurationSection rw = (s == null) ? null : s.getConfigurationSection("rewards");
/* 1712 */       this.winnerRewards = (rw == null) ? List.of() : rw.getStringList("winner");
/* 1713 */       this.loserRewards = (rw == null) ? List.of() : rw.getStringList("losers");
/* 1714 */       this.rewardsEnabled = (s == null || s.getBoolean("rewards-enabled", true));
/*      */     }
/*      */   }
/*      */ 
/*      */   
/*      */   public static class ArenaPushOutOptions
/*      */   {
/*      */     public final boolean enabled;
/*      */     
/*      */     public final String mode;
/*      */     public final String destination;
/*      */     public final int padding;
/*      */     public final boolean teleport;
/*      */     public final int maxRadius;
/*      */     
/*      */     ArenaPushOutOptions(ConfigurationSection s) {
/* 1730 */       this.enabled = (s != null && s.getBoolean("enabled", false));
/* 1731 */       this.mode = (s == null) ? "ELYTRA" : s.getString("mode", "ELYTRA").trim().toUpperCase(Locale.ROOT);
/* 1732 */       this
/* 1733 */         .destination = (s == null) ? "NEAREST" : s.getString("destination", "NEAREST").trim().toUpperCase(Locale.ROOT);
/* 1734 */       this.padding = (s == null) ? 2 : Math.max(0, s.getInt("padding", 2));
/* 1735 */       this.teleport = (s == null || s.getBoolean("teleport", true));
/* 1736 */       this.maxRadius = (s == null) ? 32 : Math.max(4, s.getInt("max-radius", 32));
/*      */     }
/*      */   }
/*      */   
/*      */   public static class ArenaVisual
/*      */   {
/*      */     public final boolean bossbar;
/*      */     public final String bossbarTitle;
/*      */     public final BarColor bossbarColorStart;
/*      */     public final BarColor bossbarColorActive;
/*      */     public final BarColor bossbarColorStop;
/*      */     public final boolean actionbar;
/*      */     public final String actionbarText;
/*      */     public final boolean hitParticles;
/*      */     public final String hitParticle;
/*      */     
/*      */     ArenaVisual(ConfigurationSection s) {
/* 1753 */       this.bossbar = (s == null || s.getBoolean("bossbar", true));
/* 1754 */       this
/* 1755 */         .bossbarTitle = (s == null) ? "&fРаунд &e{round}&7/&e{total}&7 • &f{time}" : s.getString("bossbar-title", "&fРаунд &e{round}&7/&e{total}&7 • &f{time}");
/* 1756 */       this.bossbarColorStart = color(s, "bossbar-color-start", BarColor.YELLOW);
/* 1757 */       this.bossbarColorActive = color(s, "bossbar-color-active", BarColor.GREEN);
/* 1758 */       this.bossbarColorStop = color(s, "bossbar-color-stop", BarColor.RED);
/* 1759 */       this.actionbar = (s == null || s.getBoolean("actionbar", true));
/* 1760 */       this
/* 1761 */         .actionbarText = (s == null) ? "&fУбийств: &e{kills} &8• &f{state}" : s.getString("actionbar-text", "&fУбийств: &e{kills} &8• &f{state}");
/* 1762 */       this.hitParticles = (s == null || s.getBoolean("hit-particles", true));
/* 1763 */       this.hitParticle = (s == null) ? "DAMAGE_INDICATOR" : s.getString("hit-particle", "DAMAGE_INDICATOR");
/*      */     }
/*      */     
/*      */     private static BarColor color(ConfigurationSection s, String key, BarColor def) {
/* 1767 */       if (s == null) {
/* 1768 */         return def;
/*      */       }
/* 1770 */       String v = s.getString(key, "");
/* 1771 */       if (v == null || v.isBlank()) {
/* 1772 */         return def;
/*      */       }
/*      */       try {
/* 1775 */         return BarColor.valueOf(v.trim().toUpperCase(Locale.ROOT));
/* 1776 */       } catch (IllegalArgumentException ignored) {
/* 1777 */         return def;
/*      */       } 
/*      */     } }
/*      */   public static class ArenaMessages { public final String entry; public final String exit; public final String combatStart; public final String combatEnd; public final String blockExit; public final String kill;
/*      */     public final String logoutWarn;
/*      */     public final String logoutPunish;
/*      */     public final String tagDisplay;
/*      */     public final String countdown;
/*      */     
/*      */     ArenaMessages(ConfigurationSection s) {
/* 1787 */       this.entry = (s == null) ? "" : s.getString("entry", "");
/* 1788 */       this.exit = (s == null) ? "" : s.getString("exit", "");
/* 1789 */       this.combatStart = (s == null) ? "" : s.getString("combat-start", "");
/* 1790 */       this.combatEnd = (s == null) ? "" : s.getString("combat-end", "");
/* 1791 */       this.blockExit = (s == null) ? "" : s.getString("combat-block-exit", "");
/* 1792 */       this.kill = (s == null) ? "" : s.getString("combat-kill", "");
/* 1793 */       this.logoutWarn = (s == null) ? "" : s.getString("logout-warn", "");
/* 1794 */       this.logoutPunish = (s == null) ? "" : s.getString("logout-punish", "");
/* 1795 */       this.tagDisplay = (s == null) ? "" : s.getString("tag-display", "");
/* 1796 */       this.countdown = (s == null) ? "" : s.getString("countdown", "");
/* 1797 */       this.nextRound = (s == null) ? "" : s.getString("next-round", "");
/* 1798 */       this.roundStart = (s == null) ? "" : s.getString("round-start", "");
/* 1799 */       this.roundEnd = (s == null) ? "" : s.getString("round-end", "");
/* 1800 */       this.winner = (s == null) ? "" : s.getString("winner", "");
/* 1801 */       this.tag = (s == null) ? "" : s.getString("tag", "");
/* 1802 */       this.killFeed = (s == null) ? "" : s.getString("kill-feed", "");
/* 1803 */       this.waiting = (s == null) ? "" : s.getString("waiting", "");
/* 1804 */       this.full = (s == null) ? "" : s.getString("full", "");
/* 1805 */       this.pushedOut = (s == null) ? "" : s.getString("pushed-out", "");
/* 1806 */       this.reentry = (s == null) ? "" : s.getString("reentry", "");
/* 1807 */       this.blockedCommand = (s == null) ? "" : s.getString("blocked-command", "");
/*      */     }
/*      */     public final String nextRound; public final String roundStart; public final String roundEnd; public final String winner; public final String tag; public final String killFeed; public final String waiting; public final String full; public final String pushedOut; public final String reentry;
/*      */     public final String blockedCommand; }
/*      */   
/*      */   public static class ArenaCombat { public final long tagSeconds;
/*      */     public final boolean tagBoth;
/*      */     public final String onExit;
/*      */     public final String teleportBackTo;
/*      */     public final boolean blockMoveExit;
/*      */     public final boolean blockTeleportExit;
/*      */     public final boolean logoutEnabled;
/*      */     public final int logoutAttempts;
/*      */     public final boolean dropItems;
/*      */     public final boolean killOnPunish;
/*      */     public final List<String> blockedCommands;
/*      */     public final List<String> whitelist;
/*      */     
/*      */     ArenaCombat(ConfigurationSection s) {
/* 1826 */       this.tagSeconds = (s == null) ? 15L : s.getLong("tag-seconds", 15L);
/* 1827 */       this.tagBoth = (s == null || s.getBoolean("tag-both", true));
/* 1828 */       this.onExit = (s == null) ? "KILL" : s.getString("on-exit", "KILL").toUpperCase(Locale.ROOT);
/* 1829 */       this.teleportBackTo = (s == null) ? "" : s.getString("teleport-back-to", "");
/* 1830 */       this.blockMoveExit = (s == null || s.getBoolean("block-move-exit", true));
/* 1831 */       this.blockTeleportExit = (s == null || s.getBoolean("block-teleport-exit", true));
/* 1832 */       ConfigurationSection lo = (s == null) ? null : s.getConfigurationSection("logout");
/* 1833 */       this.logoutEnabled = (lo == null || lo.getBoolean("enabled", true));
/* 1834 */       this.logoutAttempts = (lo == null) ? 5 : lo.getInt("attempts", 5);
/* 1835 */       this.dropItems = (lo == null || lo.getBoolean("drop-items", true));
/* 1836 */       this.killOnPunish = (lo == null || lo.getBoolean("kill-on-punish", true));
/* 1837 */       this.blockedCommands = (s == null) ? List.of() : s.getStringList("blocked-commands");
/* 1838 */       this.whitelist = (s == null) ? List.of() : s.getStringList("blocked-commands-whitelist");
/*      */     } }
/*      */ 
/*      */ 
/*      */   
/*      */   public static class ArenaRounds
/*      */   {
/*      */     public final boolean enabled;
/*      */     public final int count;
/*      */     public final List<Integer> normalRounds;
/*      */     public final int bonusRound;
/*      */     public final List<String> bonusCommands;
/*      */     public final List<String> bonusEffects;
/*      */     public final int finalRound;
/*      */     public final String onFinish;
/*      */     public final String spawnWorld;
/*      */     public final double spawnX;
/*      */     public final double spawnY;
/*      */     public final double spawnZ;
/*      */     public final String finishMessage;
/*      */     public final String roundStartSubtitle;
/*      */     public final long roundDelaySeconds;
/*      */     public final long roundDurationSeconds;
/*      */     public final String winnerMode;
/*      */     public final List<String> rewards;
/*      */     public final Map<Integer, List<String>> rewardsByRound;
/*      */     public final boolean rewardsEnabled;
/*      */     public final int rewardMinPresencePercent;
/*      */     
/*      */     ArenaRounds(ConfigurationSection s) {
/* 1868 */       this.enabled = (s != null && s.getBoolean("enabled", false));
/* 1869 */       this.count = (s == null) ? 5 : s.getInt("count", 5);
/* 1870 */       this.normalRounds = (s == null) ? List.of(Integer.valueOf(1), Integer.valueOf(2), Integer.valueOf(3)) : s.getIntegerList("normal-rounds");
/* 1871 */       this.bonusRound = (s == null) ? 4 : s.getInt("bonus-round", 4);
/* 1872 */       this.bonusCommands = (s == null) ? List.of() : s.getStringList("bonus-commands");
/* 1873 */       this.bonusEffects = (s == null) ? List.of() : s.getStringList("bonus-effects");
/* 1874 */       this.finalRound = (s == null) ? 5 : s.getInt("final-round", 5);
/* 1875 */       this.onFinish = (s == null) ? "TELEPORT_SPAWN" : s.getString("on-finish", "TELEPORT_SPAWN").toUpperCase(Locale.ROOT);
/* 1876 */       this.spawnWorld = (s == null) ? "world" : s.getString("spawn-world", "world");
/* 1877 */       this.spawnX = (s == null) ? 0.0D : s.getDouble("spawn-x", 0.0D);
/* 1878 */       this.spawnY = (s == null) ? 100.0D : s.getDouble("spawn-y", 100.0D);
/* 1879 */       this.spawnZ = (s == null) ? 0.0D : s.getDouble("spawn-z", 0.0D);
/* 1880 */       this.finishMessage = (s == null) ? "" : s.getString("finish-message", "");
/* 1881 */       this.roundStartSubtitle = (s == null) ? "" : s.getString("round-start-subtitle", "");
/* 1882 */       this.roundDelaySeconds = (s == null) ? 5L : s.getLong("round-delay-seconds", 5L);
/* 1883 */       this.roundDurationSeconds = (s == null) ? 120L : s.getLong("round-duration-seconds", 120L);
/* 1884 */       this.winnerMode = (s == null) ? "KILLS" : s.getString("winner-mode", "KILLS").toUpperCase(Locale.ROOT);
/* 1885 */       this.rewards = (s == null) ? List.of() : s.getStringList("rewards");
/* 1886 */       this.rewardsEnabled = (s == null || s.getBoolean("rewards-enabled", true));
/* 1887 */       this
/* 1888 */         .rewardMinPresencePercent = (s == null) ? 70 : Math.max(0, Math.min(100, s.getInt("reward-min-presence-percent", 70)));
/* 1889 */       Map<Integer, List<String>> byRound = new LinkedHashMap<>();
/* 1890 */       ConfigurationSection rb = (s == null) ? null : s.getConfigurationSection("rewards-by-round");
/* 1891 */       if (rb != null) {
/* 1892 */         for (String key : rb.getKeys(false)) {
/*      */           try {
/* 1894 */             byRound.put(Integer.valueOf(Integer.parseInt(key.trim())), rb.getStringList(key));
/* 1895 */           } catch (NumberFormatException numberFormatException) {}
/*      */         } 
/*      */       }
/*      */       
/* 1899 */       this.rewardsByRound = byRound;
/*      */     }
/*      */ 
/*      */     
/*      */     public List<String> rewardsFor(int round) {
/* 1904 */       List<String> list = this.rewardsByRound.get(Integer.valueOf(round));
/* 1905 */       if (list != null && !list.isEmpty()) {
/* 1906 */         return list;
/*      */       }
/* 1908 */       return this.rewards;
/*      */     }
/*      */   }
/*      */   
/*      */   public record AutoRule(String condition, List<String> units, boolean total) {
/*      */     public boolean matches(long days, long hours, long minutes) {
/*      */       switch (this.condition) { case "days":
/*      */           return (days > 0L);
/*      */         case "hours": return (hours > 0L);
/*      */         case "minutes": return (minutes > 0L);
/*      */         case "always": return true; }
/*      */        return false;
/*      */     }
/*      */   }
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */   
/*      */   public static class TimersOptions
/*      */   {
/*      */     public final Map<String, String> units;
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */     
/*      */     public final String separator;
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */     
/*      */     public final List<Config.AutoRule> rules;
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */     
/*      */     public final String textNotRunning;
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */     
/*      */     public TimersOptions(ConfigurationSection s) {
/*      */       Map<String, String> unitMap = new LinkedHashMap<>();
/*      */       unitMap.put("day", "д");
/*      */       unitMap.put("hour", "ч");
/*      */       unitMap.put("minute", "м");
/*      */       unitMap.put("second", "с");
/*      */       this.units = unitMap;
/*      */       this.rules = new ArrayList<>();
/*      */       String sep = " ";
/*      */       String tnr = "";
/*      */       if (s != null) {
/*      */         ConfigurationSection fmt = s.getConfigurationSection("format");
/*      */         ConfigurationSection f = fmt == null ? s : fmt;
/*      */         ConfigurationSection u = f.getConfigurationSection("units");
/*      */         if (u == null && fmt != null) {
/*      */           u = s.getConfigurationSection("units");
/*      */         }
/*      */         if (u != null) {
/*      */           for (String key : u.getKeys(false)) {
/*      */             String val = u.getString(key, "");
/*      */             if (val == null) val = "";
/*      */             this.units.put(key.toLowerCase(Locale.ROOT), val);
/*      */           }
/*      */         }
/*      */         String sepValue = f.getString("separator");
/*      */         if (sepValue == null) sepValue = s.getString("separator", " ");
/*      */         sep = sepValue == null ? " " : sepValue;
/*      */         String tnrValue = f.getString("text-not-running");
/*      */         if (tnrValue == null) tnrValue = s.getString("text-not-running", "");
/*      */         tnr = tnrValue == null ? "" : tnrValue;
/*      */         List<Map<?, ?>> ruleList = f.getMapList("rules");
/*      */         if (ruleList.isEmpty() && fmt != null) {
/*      */           ruleList = s.getMapList("rules");
/*      */         }
/*      */         for (Map<?, ?> o : ruleList) {
/*      */           Object rawIf = o.get("if");
/*      */           if (rawIf == null) continue;
/*      */           String condition = String.valueOf(rawIf).trim().toLowerCase(Locale.ROOT);
/*      */           Object rawShow = o.get("show");
/*      */           List<String> show = new ArrayList<>();
/*      */           if (rawShow instanceof List<?>) {
/*      */             for (Object part : (List<?>)rawShow) {
/*      */               if (part != null) show.add(String.valueOf(part).trim().toLowerCase(Locale.ROOT));
/*      */             }
/*      */           } else if (rawShow != null) {
/*      */             for (String part : String.valueOf(rawShow).split("[,;\\s]+")) {
/*      */               if (!part.isBlank()) show.add(part.trim().toLowerCase(Locale.ROOT));
/*      */             }
/*      */           }
/*      */           if (show.isEmpty()) continue;
/*      */           Object rawTotal = o.get("total");
/*      */           boolean total = !(rawTotal instanceof Boolean) || ((Boolean)rawTotal).booleanValue();
/*      */           this.rules.add(new AutoRule(condition, show, total));
/*      */         }
/*      */       }
/*      */       this.separator = sep;
/*      */       this.textNotRunning = tnr;
/*      */       if (this.rules.isEmpty()) addDefaultRules();
/*      */     }
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */ 
/*      */     
/*      */     private void addDefaultRules() {
/* 2028 */       this.rules.add(new Config.AutoRule("days", List.of("hour", "minute", "second"), true));
/* 2029 */       this.rules.add(new Config.AutoRule("hours", List.of("hour", "minute", "second"), true));
/* 2030 */       this.rules.add(new Config.AutoRule("minutes", List.of("minute", "second"), true));
/* 2031 */       this.rules.add(new Config.AutoRule("always", List.of("second"), true));
/*      */     }
/*      */ 
/*      */     
/*      */     public String unit(String name) {
/* 2036 */       String s = this.units.get(name);
/* 2037 */       return (s == null) ? "" : s;
/*      */     }
/*      */   }
/*      */ }


/* Location:              C:\Users\LQDFIRE\Desktop\QQShield-1.0.0.jar!\dev\qqshield\config\Config.class
 * Java compiler version: 21 (65.0)
 * JD-Core Version:       1.1.3
 */
