/*     */ package dev.qqshield.config;
/*     */ 
/*     */ import dev.qqshield.QQShield;
/*     */ import dev.qqshield.util.Msg;
/*     */ import dev.qqshield.util.Papi;
/*     */ import dev.qqshield.util.Yml;
/*     */ import java.io.File;
/*     */ import java.io.IOException;
/*     */ import java.io.InputStream;
/*     */ import java.io.InputStreamReader;
/*     */ import java.nio.charset.StandardCharsets;
/*     */ import java.time.Duration;
/*     */ import java.util.HashMap;
/*     */ import java.util.HashSet;
/*     */ import java.util.List;
/*     */ import java.util.Map;
/*     */ import java.util.Set;
/*     */ import java.util.UUID;
/*     */ import java.util.regex.Matcher;
/*     */ import java.util.regex.Pattern;
/*     */ import net.kyori.adventure.text.Component;
/*     */ import net.kyori.adventure.title.Title;
/*     */ import org.bukkit.OfflinePlayer;
/*     */ import org.bukkit.command.CommandSender;
/*     */ import org.bukkit.configuration.Configuration;
/*     */ import org.bukkit.configuration.file.FileConfiguration;
/*     */ import org.bukkit.configuration.file.YamlConfiguration;
/*     */ import org.bukkit.entity.Player;
/*     */ import org.bukkit.plugin.Plugin;
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ public class Lang
/*     */ {
/*     */   private final QQShield plugin;
/*     */   private FileConfiguration cfg;
/*     */   private FileConfiguration defs;
/*     */   private Set<String> fileKeys;
/*  40 */   private final Map<UUID, Integer> actionbarTasks = new HashMap<>();
/*     */   
/*     */   public Lang(QQShield plugin) {
/*  43 */     this.plugin = plugin;
/*  44 */     reload();
/*     */   }
/*     */   public void reload() {
/*     */     YamlConfiguration yamlConfiguration1 = null;
/*  48 */     File file = new File(this.plugin.getDataFolder(), "lang.yml");
/*  49 */     if (!file.exists()) {
/*  50 */       this.plugin.saveResource("lang.yml", false);
/*     */     }
/*  52 */     FileConfiguration loaded = null;
/*     */     try {
/*  54 */       yamlConfiguration1 = YamlConfiguration.loadConfiguration(file);
/*  55 */     } catch (Exception ex) {
/*  56 */       this.plugin.getLogger().severe("Не удалось прочитать lang.yml: " + ex.getMessage());
/*  57 */       this.plugin.getLogger().severe("Используются встроенные переводы. Исправьте файл и выполните /qqshield reload.");
/*     */     } 
/*  59 */     YamlConfiguration yamlConfiguration2 = new YamlConfiguration(); 
/*  60 */     try { InputStream in = this.plugin.getResource("lang.yml"); 
/*  61 */       try { if (in != null) {
/*  62 */           yamlConfiguration2 = YamlConfiguration.loadConfiguration(new InputStreamReader(in, StandardCharsets.UTF_8));
/*     */         }
/*  64 */         if (in != null) in.close();  } catch (Throwable throwable) { if (in != null) try { in.close(); } catch (Throwable throwable1) { throwable.addSuppressed(throwable1); }   throw throwable; }  } catch (IOException e)
/*  65 */     { this.plugin.getLogger().warning("Не удалось прочитать встроенный lang.yml: " + e.getMessage()); }
/*  66 */     catch (Exception e)
/*  67 */     { this.plugin.getLogger().severe("Встроенный lang.yml повреждён: " + e.getMessage()); }
/*     */     
/*  69 */     if (yamlConfiguration1 == null || yamlConfiguration1.getKeys(false).isEmpty()) {
/*  70 */       this.cfg = defsLocal((FileConfiguration)yamlConfiguration2);
/*  71 */       this.defs = (FileConfiguration)yamlConfiguration2;
/*  72 */       this.fileKeys = new HashSet<>();
/*     */       return;
/*     */     } 
/*  75 */     this.fileKeys = new HashSet<>(yamlConfiguration1.getKeys(true));
/*  76 */     this.cfg = (FileConfiguration)yamlConfiguration1;
/*  77 */     this.cfg.setDefaults((Configuration)yamlConfiguration2);
/*  78 */     this.cfg.options().copyDefaults(true);
/*  79 */     for (String key : yamlConfiguration2.getKeys(true)) {
/*  80 */       if (!yamlConfiguration2.isList(key)) {
/*     */         continue;
/*     */       }
/*  83 */       if (!this.cfg.isList(key)) {
/*  84 */         this.cfg.set(key, yamlConfiguration2.getList(key));
/*     */       }
/*     */     } 
/*  87 */     int jarVer = Yml.version((FileConfiguration)yamlConfiguration2);
/*  88 */     this.defs = (FileConfiguration)yamlConfiguration2;
/*  89 */     boolean changed = (jarVer > 0 && Yml.version((FileConfiguration)yamlConfiguration1) < jarVer);
/*  90 */     if (!changed) {
/*  91 */       for (String key : yamlConfiguration2.getKeys(true)) {
/*  92 */         if (!this.fileKeys.contains(key)) {
/*  93 */           changed = true;
/*     */           break;
/*     */         } 
/*     */       } 
/*     */     }
/*  98 */     if (!changed) {
/*     */       return;
/*     */     }
/* 101 */     if (jarVer > 0) {
/* 102 */       this.cfg.set("config-version", Integer.valueOf(jarVer));
/*     */     }
/*     */     try {
/* 105 */       Yml.savePreserving(file, this.cfg);
/* 106 */     } catch (IOException e) {
/* 107 */       this.plugin.getLogger().warning("Не удалось сохранить lang.yml: " + e.getMessage());
/*     */     } 
/*     */   }
/*     */   
/*     */   private static FileConfiguration defsLocal(FileConfiguration in) {
/* 112 */     YamlConfiguration yamlConfiguration = new YamlConfiguration();
/* 113 */     for (String key : in.getKeys(true)) {
/* 114 */       yamlConfiguration.set(key, in.get(key));
/*     */     }
/* 116 */     return (FileConfiguration)yamlConfiguration;
/*     */   }
/*     */   
/*     */   public String get(String key) {
/* 120 */     if (this.fileKeys != null && this.fileKeys.contains(key)) {
/* 121 */       String str = this.cfg.getString(key);
/* 122 */       return (str == null) ? "" : str;
/*     */     } 
/* 124 */     if (this.defs != null && this.defs.isString(key)) {
/* 125 */       return this.defs.getString(key, "");
/*     */     }
/* 127 */     String v = this.cfg.getString(key);
/* 128 */     return (v == null) ? "" : v;
/*     */   }
/*     */   
/*     */   public boolean has(String key) {
/* 132 */     return (this.cfg != null && this.cfg.isString(key));
/*     */   }
/*     */   
/*     */   public List<String> stringList(String key) {
/* 136 */     return (this.cfg == null) ? List.of() : this.cfg.getStringList(key);
/*     */   }
/*     */ 
/*     */ 
/*     */   
/*     */   public String fmt(String key, String... kv) {
/* 142 */     String msg = get(key);
/* 143 */     for (int i = 0; i + 1 < kv.length; i += 2) {
/* 144 */       if (kv[i + 1] != null) {
/*     */ 
/*     */         
/* 147 */         String k = kv[i];
/* 148 */         String token = (k.startsWith("{") && k.endsWith("}")) ? k : ("{" + k + "}");
/* 149 */         msg = msg.replace(token, kv[i + 1]);
/*     */       } 
/* 151 */     }  return msg.replace("{qqshield_prefix}", get("prefix"));
/*     */   }
/*     */   
/*     */   public Component comp(String key, String... kv) {
/* 155 */     return Msg.color(fmt(key, kv));
/*     */   }
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */   
/* 163 */   private static final Pattern ACTIONBAR_PREFIX = Pattern.compile("^actionbar:(\\d+)!\\s*(.*)$", 32);
/*     */   
/* 165 */   private static final Pattern ACTIONBAR_SIMPLE = Pattern.compile("^actionbar!\\s*(.*)$", 32);
/*     */ 
/*     */   
/* 168 */   private static final Pattern BOSSBAR_PREFIX = Pattern.compile("^bossbar:(\\d+)!\\s*(.*)$", 32);
/*     */   
/* 170 */   private static final Pattern BOSSBAR_SIMPLE = Pattern.compile("^bossbar!\\s*(.*)$", 32);
/*     */ 
/*     */   
/* 173 */   private static final Pattern TITLE_PREFIX = Pattern.compile("^title:(\\d+):(\\d+):(\\d+)!\\s*(.*)$", 32);
/*     */ 
/*     */   
/* 176 */   private static final Pattern TITLE_SIMPLE_PREFIX = Pattern.compile("^title!\\s*(.*)$", 32);
/*     */   
/*     */   private static final int DEFAULT_CHANNEL_SECONDS = 5;
/*     */   
/*     */   public void send(Player p, String key, String... kv) {
/* 181 */     dispatch(p, fmt(key, kv));
/*     */   }
/*     */   
/*     */   public void send(CommandSender sender, String key, String... kv) {
/* 185 */     if (sender instanceof Player) { Player p = (Player)sender;
/* 186 */       send(p, key, kv);
/*     */       return; }
/*     */     
/* 189 */     String msg = stripPrefixes(fmt(key, kv));
/* 190 */     if (msg == null || msg.isBlank()) {
/*     */       return;
/*     */     }
/* 193 */     sender.sendMessage(Msg.color(msg));
/*     */   }
/*     */ 
/*     */   
/*     */   public void sendMsg(Player p, String key, String... kv) {
/* 198 */     dispatch(p, fmt(key, kv));
/*     */   }
/*     */   
/*     */   public void sendMsg(CommandSender sender, String key, String... kv) {
/* 202 */     if (sender instanceof Player) { Player p = (Player)sender;
/* 203 */       dispatch(p, fmt(key, kv));
/*     */       return; }
/*     */     
/* 206 */     String msg = stripPrefixes(fmt(key, kv));
/* 207 */     if (msg == null || msg.isBlank()) {
/*     */       return;
/*     */     }
/* 210 */     sender.sendMessage(Msg.color(msg));
/*     */   }
/*     */ 
/*     */   
/*     */   public void sendRaw(Player p, String text) {
/* 215 */     dispatch(p, text);
/*     */   }
/*     */   
/*     */   private void dispatch(Player p, String text) {
/* 219 */     if (text == null || text.isBlank()) {
/*     */       return;
/*     */     }
/*     */ 
/*     */ 
/*     */     
/* 225 */     text = text.replace("\\n", "\n");
/* 226 */     Matcher mb = BOSSBAR_PREFIX.matcher(text);
/* 227 */     if (mb.matches()) {
/* 228 */       this.plugin.statusBar().sendTemporaryBossbar(p, mb.group(2), parseIntSafe(mb.group(1)));
/*     */       return;
/*     */     } 
/* 231 */     Matcher mbs = BOSSBAR_SIMPLE.matcher(text);
/* 232 */     if (mbs.matches()) {
/* 233 */       this.plugin.statusBar().sendTemporaryBossbar(p, mbs.group(1), 5);
/*     */       return;
/*     */     } 
/* 236 */     Matcher mt = TITLE_PREFIX.matcher(text);
/* 237 */     if (mt.matches()) {
/* 238 */       showTitle(p, mt.group(4), parseIntSafe(mt.group(1)), parseIntSafe(mt.group(2)), 
/* 239 */           parseIntSafe(mt.group(3)));
/*     */       return;
/*     */     } 
/* 242 */     Matcher ms = TITLE_SIMPLE_PREFIX.matcher(text);
/* 243 */     if (ms.matches()) {
/* 244 */       showTitle(p, ms.group(1), 20, 40, 20);
/*     */       return;
/*     */     } 
/* 247 */     Matcher m = ACTIONBAR_PREFIX.matcher(text);
/* 248 */     if (m.matches()) {
/* 249 */       sendActionbar(p, m.group(2), parseIntSafe(m.group(1)));
/*     */       return;
/*     */     } 
/* 252 */     Matcher ms2 = ACTIONBAR_SIMPLE.matcher(text);
/* 253 */     if (ms2.matches()) {
/* 254 */       sendActionbar(p, ms2.group(1), 5);
/*     */       return;
/*     */     } 
/* 257 */     p.sendMessage(Msg.color(Papi.set((OfflinePlayer)p, text)));
/*     */   }
/*     */ 
/*     */   
/*     */   public void showTitle(Player p, String title, int fadeIn, int stay, int fadeOut) {
/* 262 */     if (p == null || title == null || title.isBlank()) {
/*     */       return;
/*     */     }
/*     */     try {
/* 266 */       String[] lines = title.split("\n", 2);
/* 267 */       Component main = Msg.color(lines[0]);
/*     */       
/* 269 */       Component sub = (lines.length > 1) ? Msg.color(lines[1]) : (Component)Component.empty();
/* 270 */       p.showTitle(Title.title(main, sub, 
/*     */             
/* 272 */             Title.Times.times(
/* 273 */               Duration.ofMillis(Math.max(0, fadeIn) * 50L), 
/* 274 */               Duration.ofMillis(Math.max(0, stay) * 50L), 
/* 275 */               Duration.ofMillis(Math.max(0, fadeOut) * 50L))));
/* 276 */     } catch (Throwable throwable) {}
/*     */   }
/*     */ 
/*     */ 
/*     */   
/*     */   public boolean hasChannelPrefix(String text) {
/* 282 */     if (text == null) {
/* 283 */       return false;
/*     */     }
/* 285 */     return (ACTIONBAR_PREFIX.matcher(text).matches() || ACTIONBAR_SIMPLE
/* 286 */       .matcher(text).matches() || BOSSBAR_PREFIX
/* 287 */       .matcher(text).matches() || BOSSBAR_SIMPLE
/* 288 */       .matcher(text).matches() || TITLE_PREFIX
/* 289 */       .matcher(text).matches() || TITLE_SIMPLE_PREFIX
/* 290 */       .matcher(text).matches());
/*     */   }
/*     */ 
/*     */   
/*     */   private static String stripPrefixes(String msg) {
/* 295 */     if (msg == null) {
/* 296 */       return null;
/*     */     }
/* 298 */     Matcher mb = BOSSBAR_PREFIX.matcher(msg);
/* 299 */     if (mb.matches()) {
/* 300 */       return mb.group(2);
/*     */     }
/* 302 */     Matcher mbs = BOSSBAR_SIMPLE.matcher(msg);
/* 303 */     if (mbs.matches()) {
/* 304 */       return mbs.group(1);
/*     */     }
/* 306 */     Matcher mt = TITLE_PREFIX.matcher(msg);
/* 307 */     if (mt.matches()) {
/* 308 */       return mt.group(4);
/*     */     }
/* 310 */     Matcher ms = TITLE_SIMPLE_PREFIX.matcher(msg);
/* 311 */     if (ms.matches()) {
/* 312 */       return ms.group(1);
/*     */     }
/* 314 */     Matcher m = ACTIONBAR_PREFIX.matcher(msg);
/* 315 */     if (m.matches()) {
/* 316 */       return m.group(2);
/*     */     }
/* 318 */     Matcher ms2 = ACTIONBAR_SIMPLE.matcher(msg);
/* 319 */     if (ms2.matches()) {
/* 320 */       return ms2.group(1);
/*     */     }
/* 322 */     return msg;
/*     */   }
/*     */   
/*     */   private static int parseIntSafe(String s) {
/*     */     try {
/* 327 */       return Integer.parseInt(s.trim());
/* 328 */     } catch (Exception e) {
/* 329 */       return 1;
/*     */     } 
/*     */   }
/*     */ 
/*     */   
/*     */   public void sendActionbar(Player p, String raw, int seconds) {
/* 335 */     if (raw == null || raw.isBlank()) {
/*     */       return;
/*     */     }
/* 338 */     UUID id = p.getUniqueId();
/* 339 */     Integer prev = this.actionbarTasks.remove(id);
/* 340 */     if (prev != null) {
/* 341 */       this.plugin.getServer().getScheduler().cancelTask(prev.intValue());
/*     */     }
/* 343 */     String resolved = Papi.set((OfflinePlayer)p, raw);
/* 344 */     if (resolved == null || resolved.isBlank()) {
/*     */       return;
/*     */     }
/* 347 */     Component comp = Msg.color(resolved);
/* 348 */     long until = System.currentTimeMillis() + Math.max(0, seconds) * 1000L;
/* 349 */     int[] tid = new int[1];
/* 350 */     tid[0] = this.plugin.getServer().getScheduler().runTaskTimer((Plugin)this.plugin, () -> {
/*     */       if (!p.isOnline() || System.currentTimeMillis() >= until) {
/*     */         this.plugin.getServer().getScheduler().cancelTask(tid[0]);
/*     */         this.actionbarTasks.remove(id);
/*     */         return;
/*     */       }
/*     */       p.sendActionBar(comp);
/*     */     }, 0L, 20L).getTaskId();
/* 358 */     this.actionbarTasks.put(id, Integer.valueOf(tid[0]));
/*     */   }
/*     */ 
/*     */   
/*     */   public void cancelAll() {
/* 363 */     for (Integer task : this.actionbarTasks.values()) {
/* 364 */       this.plugin.getServer().getScheduler().cancelTask(task.intValue());
/*     */     }
/* 366 */     this.actionbarTasks.clear();
/*     */   }
/*     */ }


/* Location:              C:\Users\LQDFIRE\Desktop\QQShield-1.0.0.jar!\dev\qqshield\config\Lang.class
 * Java compiler version: 21 (65.0)
 * JD-Core Version:       1.1.3
 */