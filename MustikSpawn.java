package me.mustik.spawn;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class MustikSpawn extends JavaPlugin implements Listener {

    private final Set<UUID> waiting = new HashSet<>();

    @Override
    public void onEnable() {
        saveDefaultConfig();
        getServer().getPluginManager().registerEvents(this, this);
    }

    private Location spawn() {
        return getConfig().getLocation("spawn");
    }

    private void msg(CommandSender to, String text, NamedTextColor color) {
        to.sendMessage(Component.text("[Spawn] " + text, color));
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player p)) return true;
        if (command.getName().equalsIgnoreCase("setspawn")) {
            getConfig().set("spawn", p.getLocation());
            saveConfig();
            p.getWorld().setSpawnLocation(p.getLocation());
            msg(p, "Спавн поставлен.", NamedTextColor.GREEN);
            return true;
        }
        Location target = spawn();
        if (target == null || target.getWorld() == null) {
            msg(p, "Спавн ещё не поставлен.", NamedTextColor.RED);
            return true;
        }
        if (!waiting.add(p.getUniqueId())) return true;
        int delay = Math.max(0, getConfig().getInt("delay-seconds", 3));
        Location start = p.getLocation();
        double health = p.getHealth();
        msg(p, "Телепорт через " + delay + " сек. Не двигайся.", NamedTextColor.YELLOW);
        getServer().getScheduler().runTaskLater(this, () -> {
            waiting.remove(p.getUniqueId());
            if (!p.isOnline() || p.isDead()) return;
            if (!p.getWorld().equals(start.getWorld()) || p.getLocation().distanceSquared(start) > 1
                    || p.getHealth() < health) {
                msg(p, "Телепорт отменён.", NamedTextColor.RED);
                return;
            }
            p.teleport(target);
        }, delay * 20L);
        return true;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        Location target = spawn();
        if (!e.getPlayer().hasPlayedBefore() && target != null && target.getWorld() != null) {
            e.getPlayer().teleport(target);
        }
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent e) {
        Location target = spawn();
        // кровать и якорь возрождения остаются главнее
        if (target != null && target.getWorld() != null && !e.isBedSpawn() && !e.isAnchorSpawn()) {
            e.setRespawnLocation(target);
        }
    }
}
