package me.yourname.pvptoggle;

import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.HashMap;
import java.util.HashSet;
import java.util.UUID;

public class PvPTogglePlugin extends JavaPlugin implements Listener {

    private final HashSet<UUID> pvpEnabled = new HashSet<>();
    private final HashMap<UUID, Long> lastHitTime = new HashMap<>();

    private static final long COMBAT_COOLDOWN_MS = 60_000;

    @Override
    public void onEnable() {
        getServer().getPluginManager().registerEvents(this, this);
        getLogger().info("PvPToggle enabled!");
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Only players can use this command.");
            return true;
        }

        UUID uuid = player.getUniqueId();

        if (pvpEnabled.contains(uuid)) {
            long now = System.currentTimeMillis();
            long lastHit = lastHitTime.getOrDefault(uuid, 0L);
            long timePassed = now - lastHit;

            if (timePassed < COMBAT_COOLDOWN_MS) {
                long secondsLeft = (COMBAT_COOLDOWN_MS - timePassed) / 1000;
                player.sendMessage(ChatColor.RED + "You can't turn PvP off for " + secondsLeft + " more seconds!");
                return true;
            }

            pvpEnabled.remove(uuid);
            player.sendMessage(ChatColor.GREEN + "PvP disabled. You are now protected.");
        } else {
            pvpEnabled.add(uuid);
            player.sendMessage(ChatColor.RED + "PvP enabled. You can now fight other PvP players.");
        }

        return true;
    }

    @EventHandler
    public void onPlayerDamage(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player victim)) return;

        Player attacker = null;

        if (event.getDamager() instanceof Player player) {
            attacker = player;
        }

        if (event.getDamager() instanceof Projectile projectile) {
            if (projectile.getShooter() instanceof Player shooter) {
                attacker = shooter;
            }
        }

        if (attacker == null) return;

        UUID attackerId = attacker.getUniqueId();
        UUID victimId = victim.getUniqueId();

        boolean attackerPvP = pvpEnabled.contains(attackerId);
        boolean victimPvP = pvpEnabled.contains(victimId);

        if (!attackerPvP || !victimPvP) {
            event.setCancelled(true);
            attacker.sendMessage(ChatColor.RED + "Both players must have PvP enabled to fight.");
            return;
        }

        long now = System.currentTimeMillis();
        lastHitTime.put(attackerId, now);
        lastHitTime.put(victimId, now);
    }
}
