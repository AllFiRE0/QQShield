/*     */ package dev.qqshield.listener;
/*     */ 
/*     */ import dev.qqshield.QQShield;
/*     */ import dev.qqshield.config.Config;
/*     */ import dev.qqshield.hook.WorldGuardHook;
/*     */ import dev.qqshield.util.Msg;
/*     */ import java.time.Duration;
/*     */ import java.util.HashMap;
/*     */ import java.util.Map;
/*     */ import java.util.UUID;
/*     */ import net.kyori.adventure.text.Component;
/*     */ import net.kyori.adventure.title.Title;
/*     */ import org.bukkit.Location;
/*     */ import org.bukkit.entity.Player;
/*     */ import org.bukkit.event.EventHandler;
/*     */ import org.bukkit.event.EventPriority;
/*     */ import org.bukkit.event.Listener;
/*     */ import org.bukkit.event.player.PlayerChangedWorldEvent;
/*     */ import org.bukkit.event.player.PlayerJoinEvent;
/*     */ import org.bukkit.event.player.PlayerMoveEvent;
/*     */ import org.bukkit.event.player.PlayerQuitEvent;
/*     */ import org.bukkit.event.player.PlayerTeleportEvent;
/*     */ 
/*     */ public class RegionFlagListener implements Listener {
/*     */   private final QQShield plugin;
/*  26 */   private final Map<UUID, Boolean> wasIn = new HashMap<>();
/*     */   
/*  28 */   private final Map<UUID, Long> entryCd = new HashMap<>();
/*  29 */   private final Map<UUID, Long> exitCd = new HashMap<>();
/*     */   
/*     */   public RegionFlagListener(QQShield plugin) {
/*  32 */     this.plugin = plugin;
/*     */   }
/*     */   
/*     */   @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
/*     */   public void onMove(PlayerMoveEvent e) {
/*  37 */     if (!WorldGuardHook.available()) {
/*     */       return;
/*     */     }
/*  40 */     Location from = e.getFrom();
/*  41 */     Location to = e.getTo();
/*  42 */     if (to == null) {
/*     */       return;
/*     */     }
/*     */     
/*  46 */     if (from.getBlockX() == to.getBlockX() && from
/*  47 */       .getBlockY() == to.getBlockY() && from
/*  48 */       .getBlockZ() == to.getBlockZ()) {
/*     */       return;
/*     */     }
/*  51 */     check(e.getPlayer(), to);
/*     */   }
/*     */   
/*     */   @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
/*     */   public void onTeleport(PlayerTeleportEvent e) {
/*  56 */     if (!WorldGuardHook.available() || e.getTo() == null) {
/*     */       return;
/*     */     }
/*  59 */     check(e.getPlayer(), e.getTo());
/*     */   }
/*     */   
/*     */   @EventHandler(priority = EventPriority.MONITOR)
/*     */   public void onWorld(PlayerChangedWorldEvent e) {
/*  64 */     if (!WorldGuardHook.available()) {
/*     */       return;
/*     */     }
/*  67 */     this.wasIn.remove(e.getPlayer().getUniqueId());
/*  68 */     check(e.getPlayer(), e.getPlayer().getLocation());
/*     */   }
/*     */   
/*     */   @EventHandler(priority = EventPriority.MONITOR)
/*     */   public void onJoin(PlayerJoinEvent e) {
/*  73 */     if (!WorldGuardHook.available()) {
/*     */       return;
/*     */     }
/*  76 */     check(e.getPlayer(), e.getPlayer().getLocation());
/*     */   }
/*     */   
/*     */   @EventHandler(priority = EventPriority.MONITOR)
/*     */   public void onQuit(PlayerQuitEvent e) {
/*  81 */     UUID id = e.getPlayer().getUniqueId();
/*  82 */     this.wasIn.remove(id);
/*  83 */     this.entryCd.remove(id);
/*  84 */     this.exitCd.remove(id);
/*     */   }
/*     */   
/*     */   private void check(Player p, Location to) {
/*  88 */     Config.PvpRegionOptions o = this.plugin.config().pvpRegion();
/*  89 */     if (o == null) {
/*     */       return;
/*     */     }
/*  92 */     boolean now = WorldGuardHook.isPvpAllowed(to, o.flag);
/*  93 */     Boolean prev = this.wasIn.get(p.getUniqueId());
/*  94 */     if (prev == null) {
/*  95 */       this.wasIn.put(p.getUniqueId(), Boolean.valueOf(now));
/*     */       return;
/*     */     } 
/*  98 */     if (now == prev.booleanValue()) {
/*     */       return;
/*     */     }
/* 101 */     this.wasIn.put(p.getUniqueId(), Boolean.valueOf(now));
/* 102 */     long nowMs = System.currentTimeMillis();
/* 103 */     UUID id = p.getUniqueId();
/* 104 */     if (now) {
/* 105 */       Long last = this.entryCd.get(id);
/* 106 */       if (last != null && nowMs - last.longValue() < o.entryCooldownTicks * 50L) {
/*     */         return;
/*     */       }
/* 109 */       this.entryCd.put(id, Long.valueOf(nowMs));
/* 110 */       send(p, o.entryMessage, o.entryChannel);
/* 111 */       this.plugin.dbg("RegionFlag: " + p.getName() + " ????? ? PvP-??????");
/*     */     } else {
/* 113 */       Long last = this.exitCd.get(id);
/* 114 */       if (last != null && nowMs - last.longValue() < o.exitCooldownTicks * 50L) {
/*     */         return;
/*     */       }
/* 117 */       this.exitCd.put(id, Long.valueOf(nowMs));
/* 118 */       send(p, o.exitMessage, o.exitChannel);
/* 119 */       this.plugin.dbg("RegionFlag: " + p.getName() + " ??????? PvP-??????");
/*     */     } 
/*     */   }
/*     */ 
/*     */   
/*     */   private void send(Player p, String message, String channel) {
/* 125 */     if (message == null || message.isBlank()) {
/*     */       return;
/*     */     }
/* 128 */     String ch = (channel == null) ? "chat" : channel.trim();
/* 129 */     if (this.plugin.lang().hasChannelPrefix(message)) {
/*     */       
/* 131 */       this.plugin.lang().sendRaw(p, message);
/*     */       return;
/*     */     } 
/* 134 */     if (ch.startsWith("actionbar:")) {
/* 135 */       String sec = ch.substring("actionbar:".length()).replace("!", "").trim();
/* 136 */       int ticks = parseIntSafe(sec, 40);
/* 137 */       this.plugin.lang().sendActionbar(p, message, Math.max(1, ticks / 20));
/*     */       return;
/*     */     } 
/* 140 */     if (ch.startsWith("title:")) {
/* 141 */       String spec = ch.substring("title:".length()).replace("!", "").trim();
/* 142 */       String[] parts = spec.split(":");
/* 143 */       int fadeIn = (parts.length > 0) ? parseIntSafe(parts[0], 20) : 20;
/* 144 */       int stay = (parts.length > 1) ? parseIntSafe(parts[1], 30) : 30;
/* 145 */       int fadeOut = (parts.length > 2) ? parseIntSafe(parts[2], 40) : 40;
/* 146 */       String[] lines = message.split("\\n", 2);
/* 147 */       Component title = Msg.color(lines[0]);
/*     */       
/* 149 */       Component sub = (lines.length > 1) ? Msg.color(lines[1]) : (Component)Component.empty();
/* 150 */       p.showTitle(Title.title(title, sub, 
/*     */             
/* 152 */             Title.Times.times(
/* 153 */               Duration.ofMillis(fadeIn * 50L), 
/* 154 */               Duration.ofMillis(stay * 50L), 
/* 155 */               Duration.ofMillis(fadeOut * 50L))));
/*     */       
/*     */       return;
/*     */     } 
/* 159 */     p.sendMessage(Msg.color(message));
/*     */   }
/*     */   
/*     */   private static int parseIntSafe(String s, int def) {
/*     */     try {
/* 164 */       return Integer.parseInt(s.trim());
/* 165 */     } catch (Exception e) {
/* 166 */       return def;
/*     */     } 
/*     */   }
/*     */ }


/* Location:              C:\Users\LQDFIRE\Desktop\QQShield-1.0.0.jar!\dev\qqshield\listener\RegionFlagListener.class
 * Java compiler version: 21 (65.0)
 * JD-Core Version:       1.1.3
 */