package server.cat.yayayuricraft4;

import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;

public final class Yayayuricraft4 extends JavaPlugin {

    private TeamManager teamManager;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        this.teamManager = new TeamManager(this);

        // Registrar comandes /team i /color
        TeamCommands teamCommands = new TeamCommands(this, teamManager);
        if (getCommand("team") != null) getCommand("team").setExecutor(teamCommands);
        if (getCommand("color") != null) getCommand("color").setExecutor(teamCommands);

        // Registrar esdeveniments
        getServer().getPluginManager().registerEvents(new GameListeners(this, teamManager), this);

        // Actualitzar llista TAB per a tothom si el servidor es reinicia en fase final
        if (teamManager.isRevealActive()) {
            teamManager.updateAllTabLists();
        }

        // Comprovació d'inactivitat cada 24 hores (1728000 ticks = 24h)
        Bukkit.getScheduler().runTaskTimer(this, () -> {
            if (teamManager.isRevealActive()) {
                teamManager.checkInactivePlayers();
            }
        }, 100L, 1728000L);

        getLogger().info("Yayayuricraft4 (SecretTeams) activat correctament!");
    }

    @Override
    public void onDisable() {
        saveConfig();
        getLogger().info("Yayayuricraft4 deshabilitat.");
    }
}