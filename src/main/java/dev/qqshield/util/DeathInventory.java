/*
 * Decompiled with CFR 0.152.
 */
package dev.qqshield.util;

import dev.qqshield.QQShield;
import dev.qqshield.util.RuleLookup;
import org.bukkit.GameMode;
import org.bukkit.GameRule;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.inventory.ItemStack;

public final class DeathInventory {
    private DeathInventory() {
    }

    public static void apply(QQShield plugin, PlayerDeathEvent e, Mode mode) {
        Player p = e.getEntity();
        if (mode == Mode.KEEP) {
            e.getDrops().clear();
            e.setKeepInventory(true);
            return;
        }
        e.setKeepInventory(false);
        if (!DeathInventory.gameruleKeeps(p.getWorld()) || p.getGameMode() == GameMode.SPECTATOR) {
            return;
        }
        for (ItemStack item : p.getInventory().getContents()) {
            if (item == null || item.getType().isAir()) continue;
            e.getDrops().add(item.clone());
        }
        p.getInventory().clear();
    }

    public static boolean gameruleKeeps(World world) {
        if (world == null) {
            return false;
        }
        GameRule<Boolean> rule = RuleLookup.keepInventory();
        if (rule == null) {
            return false;
        }
        try {
            Boolean value = (Boolean)world.getGameRuleValue(rule);
            return value != null && value != false;
        }
        catch (Throwable ignored) {
            return false;
        }
    }

    public static enum Mode {
        KEEP,
        DROP;

    }
}
