/*     */ package dev.qqshield.listener;
/*     */ import dev.qqshield.QQShield;
/*     */ import dev.qqshield.config.Config;
/*     */ import dev.qqshield.model.Phase;
/*     */ import dev.qqshield.patch.ContinuousPvp;
/*     */ import java.util.ArrayList;
/*     */ import java.util.Collection;
/*     */ import org.bukkit.entity.AreaEffectCloud;
/*     */ import org.bukkit.entity.LivingEntity;
/*     */ import org.bukkit.entity.ThrownPotion;
/*     */ import org.bukkit.entity.WindCharge;
/*     */ import org.bukkit.event.entity.AreaEffectCloudApplyEvent;
/*     */ import org.bukkit.event.entity.EntityDamageEvent;
/*     */ import org.bukkit.event.entity.PotionSplashEvent;
/*     */ import org.bukkit.potion.PotionEffect;
/*     */ import org.bukkit.potion.PotionEffectType;
/*     */ import org.bukkit.potion.PotionType;
/*     */ import org.bukkit.World;
/*     */ import org.bukkit.entity.AnimalTamer;
/*     */ import org.bukkit.entity.Entity;
/*     */ import org.bukkit.entity.Player;
/*     */ import org.bukkit.entity.Projectile;
/*     */ import org.bukkit.entity.TNTPrimed;
/*     */ import org.bukkit.entity.Tameable;
/*     */ import org.bukkit.event.EventHandler;
/*     */ import org.bukkit.event.EventPriority;
/*     */ import org.bukkit.event.Listener;
/*     */ import org.bukkit.event.entity.EntityDamageByEntityEvent;
/*     */ import org.bukkit.projectiles.ProjectileSource;
/*     */ 
/*     */ public class PvpListener implements Listener {
/*     */   private final QQShield plugin;
/*     */   
/*     */   public PvpListener(QQShield plugin) {
/*  22 */     this.plugin = plugin;
/*     */   }
/*     */ 
/*     */ 
/*     */ 
/*     */   
/*     */   @EventHandler(priority = EventPriority.LOWEST)
/*     */   public void onEntityDamageLowest(EntityDamageByEntityEvent e) {
/*     */     Player defender;
/*  31 */     if (ContinuousPvp.enabled(this.plugin))
/*  32 */       return;  Entity entity = e.getEntity(); if (entity instanceof Player) { defender = (Player)entity; } else { return; }
/*  33 */      Player attacker = attackerOf(e);
/*  34 */     if (attacker == null || attacker.getUniqueId().equals(defender.getUniqueId()))
/*     */       return; 
/*  36 */     if (isArena(attacker, defender)) {
/*  37 */       this.plugin.dbg("PvP allowed (arena region): " + attacker.getName() + " -> " + defender.getName());
/*  38 */       e.setCancelled(false);
/*     */     } 
/*     */   }
/*     */   
/*     */   @EventHandler(priority = EventPriority.MONITOR)
/*     */   public void onEntityDamageMonitor(EntityDamageByEntityEvent e) {
/*     */     Player defender;
/*  45 */     Entity entity = e.getEntity(); if (entity instanceof Player) { defender = (Player)entity; } else { return; }
/*  46 */      Player attacker = attackerOf(e);
/*  47 */     if (attacker == null || attacker.getUniqueId().equals(defender.getUniqueId()))
/*     */       return; 
/*  49 */     if (isArena(attacker, defender)) {
/*     */ 
/*     */ 
/*     */       
/*  53 */       if (ContinuousPvp.enabled(this.plugin))
/*  54 */         return;  if (e.isCancelled()) {
/*     */ 
/*     */ 
/*     */ 
/*     */         
/*  59 */         if (this.plugin.protection() != null && this.plugin
/*  60 */           .protection().isRestricted(attacker, "ATTACK_PLAYERS")) {
/*  61 */           this.plugin.dbg("PvP: удар новичка на арене оставлен заблокированным (ServerProtection).");
/*     */           return;
/*     */         } 
/*  64 */         this.plugin.dbg("PvP force-allowed (arena): " + attacker.getName() + " -> " + defender.getName());
/*  65 */         e.setCancelled(false);
/*     */       } 
/*     */       
/*     */       return;
/*     */     } 
/*     */     
/*  71 */     if (!(this.plugin.config().pvp()).blockInPve)
/*  72 */       return;  World w = defender.getWorld();
/*  73 */     if (!this.plugin.worlds().isManaged(w.getName()))
/*     */       return; 
/*  75 */     Phase ph = this.plugin.worlds().phase(w.getName());
/*  76 */     if (ph != Phase.PVE)
/*     */       return; 
/*  78 */     Config.PvpOptions opts = this.plugin.config().pvp();
/*     */     
/*  80 */     boolean bypass = (hasBypass(attacker, opts.bypassPermission, opts.bypassExactCheck) || (!opts.bypassAttackerOnly && hasBypass(defender, opts.bypassPermission, opts.bypassExactCheck)));
/*  81 */     if (bypass)
/*     */       return; 
    if (!categoryBlocked(e, opts))
      return; 
/*  83 */     if (!e.isCancelled()) {
/*  84 */       e.setCancelled(true);
/*  85 */       if ((this.plugin.config().notifyOptions()).pvpDenied) {
/*  86 */         this.plugin.lang().send(attacker, "pvp.denied", new String[0]);
/*     */       }
/*  88 */       this.plugin.dbg("PvP denied: " + attacker.getName() + " -> " + defender.getName() + " in " + w.getName() + " (PVE)");
/*     */     } 
/*     */   }
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */   
/*     */   private boolean isArena(Player attacker, Player defender) {
/* 101 */     if (this.plugin.arena() == null || this.plugin.config().arena() == null) return false; 
/* 102 */     String regAttacker = this.plugin.arena().getRegion(attacker);
/* 103 */     String regDefender = this.plugin.arena().getRegion(defender);
/* 104 */     return sameRegion(regAttacker, regDefender);
/*     */   }
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */   
/*     */   static boolean sameRegion(String regA, String regB) {
/* 114 */     return (regA != null && regA.equals(regB));
/*     */   }
/*     */   
/*     */   private static boolean hasBypass(Player p, String perm, boolean exact) {
/* 118 */     if (exact && !p.isPermissionSet(perm)) return false; 
/* 119 */     return p.hasPermission(perm);
/*     */   }
/*     */   
/*     */   private static Player attackerOf(EntityDamageByEntityEvent e) {
/* 123 */     Player viaSource = playerOf(e.getDamageSource().getCausingEntity());
/* 124 */     if (viaSource != null) return viaSource; 
/* 125 */     return playerOf(e.getDamager());
/*     */   }
/*     */   
/*     */   private static Player playerOf(Entity x) {
/* 129 */     if (x instanceof Player) return (Player)x; 
/* 130 */     if (x instanceof Projectile) { Projectile proj = (Projectile)x; ProjectileSource projectileSource = proj.getShooter(); if (projectileSource instanceof Player) return (Player)projectileSource;  }
/* 131 */      if (x instanceof Tameable) { Tameable pet = (Tameable)x; AnimalTamer animalTamer = pet.getOwner(); if (animalTamer instanceof Player) return (Player)animalTamer;  }
/* 132 */      if (x instanceof TNTPrimed) { TNTPrimed tnt = (TNTPrimed)x; Entity entity = tnt.getSource(); if (entity instanceof Player) return (Player)entity;  }
/* 133 */      return null;
/*     */   }
/*     */   // ---------------------------------------------------------------------------
  //  Дополнительные причины блокировки урона по игрокам в PVE: взрывы и зелья
  // ---------------------------------------------------------------------------
  private boolean pveActive(Player defender) {
    World w = defender.getWorld();
    return (this.plugin.worlds().isManaged(w.getName()) && this.plugin.worlds().phase(w.getName()) == Phase.PVE);
  }

  private boolean inArenaRegion(Player p) {
    return (this.plugin.arena() != null && this.plugin.config().arena() != null && this.plugin.arena().getRegion(p) != null);
  }

  private boolean bypassed(Player attacker, Player defender) {
    Config.PvpOptions o = this.plugin.config().pvp();
    if (attacker != null && hasBypass(attacker, o.bypassPermission, o.bypassExactCheck)) {
      return true;
    }
    return (!o.bypassAttackerOnly && hasBypass(defender, o.bypassPermission, o.bypassExactCheck));
  }

  /** Какой переключатель pvp.block-* отвечает за урон от игрока. */
  private static boolean categoryBlocked(EntityDamageByEntityEvent e, Config.PvpOptions o) {
    Entity d = e.getDamager();
    EntityDamageEvent.DamageCause c = e.getCause();
    if (d instanceof WindCharge) return o.blockWindCharges;
    if (d instanceof ThrownPotion) return o.blockPotions;
    if (d instanceof Projectile) return o.blockProjectiles;
    if (c == EntityDamageEvent.DamageCause.ENTITY_EXPLOSION || c == EntityDamageEvent.DamageCause.BLOCK_EXPLOSION) return o.blockExplosions;
    if (d instanceof Tameable) return o.blockPets;
    return o.blockMelee;
  }

  /** Урон НЕ от игрока (крипер, вихрь, стрелы мобов): по умолчанию разрешён, блокируется переключателями. */
  @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
  public void onMobDamage(EntityDamageEvent e) {
    if (!(e.getEntity() instanceof Player)) {
      return;
    }
    Player defender = (Player)e.getEntity();
    Config.PvpOptions o = this.plugin.config().pvp();
    if (!o.blockInPve || (!o.blockMobExplosions && !o.blockMobProjectiles)) {
      return;
    }
    Player causer = (e instanceof EntityDamageByEntityEvent) ? attackerOf((EntityDamageByEntityEvent)e) : null;
    if (causer != null) {
      return;
    }
    EntityDamageEvent.DamageCause c = e.getCause();
    boolean explosion = (c == EntityDamageEvent.DamageCause.ENTITY_EXPLOSION || c == EntityDamageEvent.DamageCause.BLOCK_EXPLOSION);
    boolean projectile = (e instanceof EntityDamageByEntityEvent && ((EntityDamageByEntityEvent)e).getDamager() instanceof Projectile);
    boolean block = projectile ? o.blockMobProjectiles : (explosion && o.blockMobExplosions);
    if (!block) {
      return;
    }
    if (!pveActive(defender) || inArenaRegion(defender) || bypassed(null, defender)) {
      return;
    }
    e.setCancelled(true);
    this.plugin.dbg("PvE: урон не от игрока по " + defender.getName() + " отменён (" + c + ")");
  }

  private static boolean harmful(Collection<PotionEffect> effects) {
    if (effects == null) {
      return false;
    }
    for (PotionEffect pe : effects) {
      PotionEffectType t = pe.getType();
      if (t.equals(PotionEffectType.POISON) || t.equals(PotionEffectType.WITHER) || t.equals(PotionEffectType.INSTANT_DAMAGE)
        || t.equals(PotionEffectType.SLOWNESS) || t.equals(PotionEffectType.WEAKNESS) || t.equals(PotionEffectType.BLINDNESS)
        || t.equals(PotionEffectType.NAUSEA) || t.equals(PotionEffectType.HUNGER) || t.equals(PotionEffectType.LEVITATION)
        || t.equals(PotionEffectType.MINING_FATIGUE) || t.equals(PotionEffectType.DARKNESS)) {
        return true;
      }
    }
    return false;
  }

  private boolean blockPotionOn(Player thrower, LivingEntity target) {
    if (!(target instanceof Player) || thrower == null) {
      return false;
    }
    Player defender = (Player)target;
    if (defender.getUniqueId().equals(thrower.getUniqueId())) {
      return false;
    }
    Config.PvpOptions o = this.plugin.config().pvp();
    if (!o.blockInPve || !o.blockPotions) {
      return false;
    }
    if (!pveActive(defender) || isArena(thrower, defender)) {
      return false;
    }
    return !bypassed(thrower, defender);
  }

  @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
  public void onPotionSplash(PotionSplashEvent e) {
    ThrownPotion potion = e.getEntity();
    if (!(potion.getShooter() instanceof Player)) {
      return;
    }
    Player thrower = (Player)potion.getShooter();
    if (!harmful(potion.getEffects())) {
      return;
    }
    for (LivingEntity le : new ArrayList<LivingEntity>(e.getAffectedEntities())) {
      if (blockPotionOn(thrower, le)) {
        e.setIntensity(le, 0.0D);
        this.plugin.dbg("PvE: зелье " + thrower.getName() + " -> " + le.getName() + " отменено");
      }
    }
  }

  @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
  public void onCloudApply(AreaEffectCloudApplyEvent e) {
    AreaEffectCloud cloud = e.getEntity();
    if (!(cloud.getSource() instanceof Player)) {
      return;
    }
    Player thrower = (Player)cloud.getSource();
    Collection<PotionEffect> effects = new ArrayList<PotionEffect>(cloud.getCustomEffects());
    PotionType base = cloud.getBasePotionType();
    if (base != null) {
      effects.addAll(base.getPotionEffects());
    }
    if (!harmful(effects)) {
      return;
    }
    e.getAffectedEntities().removeIf(le -> blockPotionOn(thrower, le));
  }
}


/* Location:              C:\Users\LQDFIRE\Desktop\QQShield-1.0.0.jar!\dev\qqshield\listener\PvpListener.class
 * Java compiler version: 21 (65.0)
 * JD-Core Version:       1.1.3
 */