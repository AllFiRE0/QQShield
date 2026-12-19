/*    */ package dev.qqshield.manager;
/*    */ 
/*    */ import dev.qqshield.QQShield;
/*    */ import java.io.File;
/*    */ import java.io.IOException;
/*    */ import java.util.Map;
/*    */ import java.util.UUID;
/*    */ import java.util.concurrent.ConcurrentHashMap;
/*    */ import org.bukkit.configuration.ConfigurationSection;
/*    */ import org.bukkit.configuration.file.YamlConfiguration;
/*    */ 
/*    */ 
/*    */ 
/*    */ 
/*    */ 
/*    */ 
/*    */ 
/*    */ 
/*    */ public class AutoSleepStore
/*    */ {
/*    */   private final QQShield plugin;
/*    */   private final File file;
/* 23 */   private final Map<UUID, Boolean> states = new ConcurrentHashMap<>();
/*    */   
/*    */   public AutoSleepStore(QQShield plugin) {
/* 26 */     this.plugin = plugin;
/* 27 */     this.file = new File(plugin.getDataFolder(), "autosleep.yml");
/* 28 */     reload();
/*    */   }
/*    */   
/*    */   public synchronized void reload() {
/* 32 */     this.states.clear();
/* 33 */     if (!this.file.isFile()) {
/*    */       return;
/*    */     }
/* 36 */     YamlConfiguration y = YamlConfiguration.loadConfiguration(this.file);
/* 37 */     ConfigurationSection sec = y.getConfigurationSection("players");
/* 38 */     if (sec == null) {
/*    */       return;
/*    */     }
/* 41 */     for (String key : sec.getKeys(false)) {
/*    */       try {
/* 43 */         this.states.put(UUID.fromString(key), Boolean.valueOf(sec.getBoolean(key)));
/* 44 */       } catch (IllegalArgumentException illegalArgumentException) {}
/*    */     } 
/*    */   }
/*    */ 
/*    */ 
/*    */ 
/*    */   
/*    */   public boolean isOn(UUID id) {
/* 52 */     Boolean b = this.states.get(id);
/* 53 */     return (b != null) ? b.booleanValue() : (this.plugin.config().vote()).autoSleepDefaultOn;
/*    */   }
/*    */   
/*    */   public synchronized void set(UUID id, boolean on) {
/* 57 */     this.states.put(id, Boolean.valueOf(on));
/* 58 */     save();
/*    */   }
/*    */   
/*    */   private void save() {
/* 62 */     YamlConfiguration y = new YamlConfiguration();
/* 63 */     for (Map.Entry<UUID, Boolean> e : this.states.entrySet()) {
/* 64 */       y.set("players." + String.valueOf(e.getKey()), e.getValue());
/*    */     }
/*    */     try {
/* 67 */       File dir = this.file.getParentFile();
/* 68 */       if (dir != null && !dir.isDirectory()) {
/* 69 */         dir.mkdirs();
/*    */       }
/* 71 */       y.save(this.file);
/* 72 */     } catch (IOException ex) {
/* 73 */       this.plugin.getLogger().warning("autosleep.yml was not saved: " + ex.getMessage());
/*    */     } 
/*    */   }
/*    */ }


/* Location:              C:\Users\LQDFIRE\Desktop\QQShield-1.0.0.jar!\dev\qqshield\manager\AutoSleepStore.class
 * Java compiler version: 21 (65.0)
 * JD-Core Version:       1.1.3
 */