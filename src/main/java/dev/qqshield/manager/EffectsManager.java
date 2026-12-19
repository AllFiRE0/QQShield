/*     */ package dev.qqshield.manager;
/*     */ 
/*     */ import dev.qqshield.QQShield;
/*     */ import dev.qqshield.config.Config;
/*     */ import java.io.File;
/*     */ import java.io.IOException;
/*     */ import java.nio.charset.StandardCharsets;
/*     */ import java.nio.file.Files;
/*     */ import java.util.HashMap;
/*     */ import java.util.List;
/*     */ import java.util.Locale;
/*     */ import java.util.Map;
/*     */ import java.util.Set;
/*     */ import java.util.UUID;
/*     */ import org.bukkit.Bukkit;
/*     */ import org.bukkit.configuration.ConfigurationSection;
/*     */ import org.bukkit.configuration.file.YamlConfiguration;
/*     */ import org.bukkit.entity.Player;
/*     */ import org.bukkit.potion.PotionEffect;
/*     */ import org.bukkit.potion.PotionEffectType;
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ public class EffectsManager
/*     */ {
/*     */   private final QQShield plugin;
/*  29 */   private final Map<UUID, int[]> streaks = (Map)new HashMap<>();
/*     */   private boolean dirty = false;
/*     */   
/*     */   public EffectsManager(QQShield plugin) {
/*  33 */     this.plugin = plugin;
/*  34 */     load();
/*     */   }
/*     */   
/*     */   public void reload() {
/*  38 */     saveNow();
/*  39 */     this.streaks.clear();
/*  40 */     load();
/*     */   }
/*     */   
/*     */   public void shutdown() {
/*  44 */     saveNow();
/*     */   }
/*     */   
/*     */   private Config.EffectsOptions opt() {
/*  48 */     return this.plugin.config().effects();
/*     */   }
/*     */   
/*     */   private boolean inScope(Player p) {
/*  52 */     return "MANAGED".equals((opt()).scope) ? this.plugin.worlds().isManaged(p.getWorld().getName()) : true;
/*     */   }
/*     */ 
/*     */   
/*     */   public void onSkipCompleted(Set<UUID> voters) {
/*  57 */     if (!(opt()).enabled || !(opt()).applyOnSkip) {
/*     */       return;
/*     */     }
/*  60 */     for (Player p : Bukkit.getOnlinePlayers()) {
/*  61 */       if (this.plugin.voteExcluded(p) || this.plugin.effectsExcluded(p)) {
/*     */         continue;
/*     */       }
/*  64 */       if (!inScope(p)) {
/*     */         continue;
/*     */       }
/*  67 */       int[] s = streak(p.getUniqueId());
/*  68 */       if (voters.contains(p.getUniqueId())) {
/*  69 */         s[0] = Math.min(s[0] + 1, (opt()).maxPositiveLevel);
/*  70 */         s[1] = (opt()).negativeResetTo;
/*  71 */         applyLevel(p, true, s[0]);
/*     */       } else {
/*  73 */         s[0] = 0;
/*  74 */         s[1] = Math.min(s[1] + 1, (opt()).maxNegativeLevel);
/*  75 */         if (s[1] >= 1) {
/*  76 */           applyLevel(p, false, s[1]);
/*     */         }
/*     */       } 
/*  79 */       this.dirty = true;
/*     */     } 
/*  81 */     saveNow();
/*     */   }
/*     */ 
/*     */   
/*     */   public void onMorning(Set<UUID> voters) {
/*  86 */     if (!(opt()).enabled || !(opt()).applyOnMorning) {
/*     */       return;
/*     */     }
/*  89 */     for (Player p : Bukkit.getOnlinePlayers()) {
/*  90 */       if (this.plugin.voteExcluded(p) || this.plugin.effectsExcluded(p)) {
/*     */         continue;
/*     */       }
/*  93 */       if (!inScope(p)) {
/*     */         continue;
/*     */       }
/*  96 */       int[] s = streak(p.getUniqueId());
/*  97 */       if (!voters.contains(p.getUniqueId())) {
/*  98 */         s[0] = 0;
/*  99 */         s[1] = Math.min(s[1] + 1, (opt()).maxNegativeLevel);
/* 100 */         if (s[1] >= 1) {
/* 101 */           applyLevel(p, false, s[1]);
/*     */         }
/* 103 */         this.dirty = true;
/*     */       } 
/*     */     } 
/* 106 */     saveNow();
/*     */   }
/*     */   
/*     */   private void applyLevel(Player p, boolean positive, int level) {
/* 110 */     List<String> list = (positive ? (opt()).positive : (opt()).negative).get(Integer.valueOf(Math.max(1, level)));
/* 111 */     if (list == null || list.isEmpty()) {
/*     */       return;
/*     */     }
/* 114 */     for (String line : list) {
/* 115 */       int amplifier, seconds; if (line == null || line.isBlank()) {
/*     */         continue;
/*     */       }
/* 118 */       String[] parts = line.trim().split("\\s+");
/* 119 */       if (parts.length < 3) {
/*     */         continue;
/*     */       }
/* 122 */       PotionEffectType type = PotionEffectType.getByName(parts[0].toUpperCase(Locale.ROOT));
/* 123 */       if (type == null) {
/* 124 */         this.plugin.getLogger().warning("Эффекты: неизвестный эффект '" + parts[0] + "' (уровень " + level + ").");
/*     */         
/*     */         continue;
/*     */       } 
/*     */       
/*     */       try {
/* 130 */         amplifier = Math.max(0, Integer.parseInt(parts[1]) - 1);
/* 131 */         seconds = Math.max(1, Integer.parseInt(parts[2]));
/* 132 */       } catch (NumberFormatException e) {
/*     */         continue;
/*     */       } 
/* 135 */       p.addPotionEffect(new PotionEffect(type, seconds * 20, amplifier, false, false, true));
/*     */     } 
/*     */   }
/*     */   
/*     */   private int[] streak(UUID id) {
/* 140 */     return this.streaks.computeIfAbsent(id, k -> new int[] { 0, 0 });
/*     */   }
/*     */ 
/*     */ 
/*     */   
/*     */   private File file() {
/* 146 */     return new File(this.plugin.getDataFolder(), "data.yml");
/*     */   }
/*     */   
/*     */   private void load() {
/* 150 */     File f = file();
/* 151 */     if (!f.exists()) {
/*     */       return;
/*     */     }
/*     */     
/*     */     try {
/* 156 */       YamlConfiguration y = YamlConfiguration.loadConfiguration(f);
/* 157 */       ConfigurationSection sec = y.getConfigurationSection("streaks");
/* 158 */       if (sec == null) {
/*     */         return;
/*     */       }
/* 161 */       for (String k : sec.getKeys(false)) {
/*     */         try {
/* 163 */           this.streaks.put(UUID.fromString(k), new int[] { sec
/* 164 */                 .getInt(k + ".vote", 0), sec.getInt(k + ".miss", 0) });
/* 165 */         } catch (IllegalArgumentException illegalArgumentException) {}
/*     */       }
/*     */     
/* 168 */     } catch (Exception ex) {
/* 169 */       this.plugin.getLogger().warning("Не удалось прочитать data.yml: " + ex.getMessage());
/*     */     } 
/*     */   }
/*     */   
/*     */   private void saveNow() {
/* 174 */     if (!this.dirty) {
/*     */       return;
/*     */     }
/* 177 */     YamlConfiguration y = new YamlConfiguration();
/*     */     
/* 179 */     for (Map.Entry<UUID, int[]> e : this.streaks.entrySet()) {
/* 180 */       y.set("streaks." + String.valueOf(e.getKey()) + ".vote", Integer.valueOf(((int[])e.getValue())[0]));
/* 181 */       y.set("streaks." + String.valueOf(e.getKey()) + ".miss", Integer.valueOf(((int[])e.getValue())[1]));
/*     */     } 
/*     */     try {
/* 184 */       Files.write(file().toPath(), y.saveToString().getBytes(StandardCharsets.UTF_8), new java.nio.file.OpenOption[0]);
/* 185 */     } catch (IOException ex) {
/* 186 */       this.plugin.getLogger().warning("Не удалось сохранить data.yml: " + ex.getMessage());
/*     */     } 
/* 188 */     this.dirty = false;
/*     */   }
/*     */ }


/* Location:              C:\Users\LQDFIRE\Desktop\QQShield-1.0.0.jar!\dev\qqshield\manager\EffectsManager.class
 * Java compiler version: 21 (65.0)
 * JD-Core Version:       1.1.3
 */