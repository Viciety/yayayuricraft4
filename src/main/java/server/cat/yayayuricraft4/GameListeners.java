package server.cat.yayayuricraft4;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public class GameListeners implements Listener {

    private final Yayayuricraft4 plugin;
    private final TeamManager teamManager;

    public GameListeners(Yayayuricraft4 plugin, TeamManager teamManager) {
        this.plugin = plugin;
        this.teamManager = teamManager;
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        // Recuperar jugadors eliminats durant una fase final revertida
        String restorePath = "players." + player.getUniqueId() + ".restore-survival-on-join";

        if (plugin.getConfig().getBoolean(restorePath, false)) {
            player.setGameMode(GameMode.SURVIVAL);
            plugin.getConfig().set(restorePath, false);
            plugin.saveConfig();
        }
        String team = teamManager.getOrAssignTeam(player.getUniqueId());
        ChatColor color = teamManager.getTeamColor(team);

        // Guardar última connexió
        plugin.getConfig().set("players." + player.getUniqueId() + ".last-seen", System.currentTimeMillis());
        plugin.saveConfig();

        // Si ja estava eliminat (per mort o inactivitat), forçar mode espectador
        if (teamManager.isRevealActive() && teamManager.isEliminated(player.getUniqueId())) {
            player.setGameMode(GameMode.SPECTATOR);
            teamManager.updatePlayerTab(player);
            player.sendMessage(ChatColor.RED + "Estàs eliminat de la fase final. Estàs en mode espectador.");
            return;
        }

        teamManager.updatePlayerTab(player);

        // Títol a la pantalla (amb 1 segon de retard perquè carregui el món)
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (player.isOnline()) {
                player.sendTitle(
                        ChatColor.WHITE + "Estàs a l'equip " + color + ChatColor.BOLD + team,
                        ChatColor.GRAY + "Guarda bé aquesta informació, la teva vida depèn d'això.",
                        10, 80, 20
                );
            }
        }, 20L);
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        plugin.getConfig().set("players." + event.getPlayer().getUniqueId() + ".last-seen", System.currentTimeMillis());
        plugin.saveConfig();
    }

    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent event) {
        if (!teamManager.isRevealActive()) return; // Abans de la fase final, mort normal

        Player victim = event.getEntity();
        if (teamManager.isEliminated(victim.getUniqueId())) return;

        // Executar eliminació just després de la mort
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            teamManager.eliminatePlayer(victim.getUniqueId(), "Has mort durant la fase final.");
        }, 5L);
    }
}