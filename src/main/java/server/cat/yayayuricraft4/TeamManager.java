package server.cat.yayayuricraft4;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.GameMode;
import org.bukkit.OfflinePlayer;
import org.bukkit.Sound;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;

import java.util.*;

public class TeamManager {

    private final Yayayuricraft4 plugin;
    private final List<String> teams = Arrays.asList("VERMELL", "BLAU", "VERD", "GROC");

    public TeamManager(Yayayuricraft4 plugin) {
        this.plugin = plugin;
    }

    public boolean isRevealActive() {
        return plugin.getConfig().getBoolean("reveal-active", false);
    }

    public void setRevealActive(boolean active) {
        plugin.getConfig().set("reveal-active", active);
        plugin.saveConfig();
        if (active) {
            updateAllTabLists();
            checkInactivePlayers();
        }
    }

    // Assignació sincronitzada perquè dos jugadors que entren alhora no trenquin l'equilibri
    public synchronized String getOrAssignTeam(UUID uuid) {
        FileConfiguration config = plugin.getConfig();
        String path = "players." + uuid + ".team";
        if (config.contains(path)) {
            return config.getString(path);
        }

        // Comptar jugadors no eliminats a cada equip
        Map<String, Integer> counts = new HashMap<>();
        for (String t : teams) counts.put(t, 0);

        ConfigurationSection sec = config.getConfigurationSection("players");
        if (sec != null) {
            for (String key : sec.getKeys(false)) {
                String t = sec.getString(key + ".team");
                boolean eliminated = sec.getBoolean(key + ".eliminated", false);
                if (t != null && counts.containsKey(t) && !eliminated) {
                    counts.put(t, counts.get(t) + 1);
                }
            }
        }

        // Trobar el mínim de jugadors i triar aleatòriament entre els empatats
        int min = Collections.min(counts.values());
        List<String> candidates = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : counts.entrySet()) {
            if (entry.getValue() == min) candidates.add(entry.getKey());
        }

        String chosen = candidates.get(new Random().nextInt(candidates.size()));

        config.set("players." + uuid + ".team", chosen);
        config.set("players." + uuid + ".eliminated", false);
        config.set("players." + uuid + ".last-seen", System.currentTimeMillis());
        plugin.saveConfig();

        return chosen;
    }

    public boolean isEliminated(UUID uuid) {
        return plugin.getConfig().getBoolean("players." + uuid + ".eliminated", false);
    }

    public void eliminatePlayer(UUID uuid, String reason) {
        if (isEliminated(uuid)) return;

        String team = getOrAssignTeam(uuid);
        plugin.getConfig().set("players." + uuid + ".eliminated", true);
        plugin.saveConfig();

        Player online = Bukkit.getPlayer(uuid);
        if (online != null && online.isOnline()) {
            online.setGameMode(GameMode.SPECTATOR);
            online.sendTitle(ChatColor.RED + "ELIMINAT", ChatColor.GRAY + reason, 10, 70, 20);
        }

        updateAllTabLists();
        checkTeamAndWinStatus(team);
    }

    public void checkTeamAndWinStatus(String affectedTeam) {
        if (!isRevealActive()) return;

        ConfigurationSection sec = plugin.getConfig().getConfigurationSection("players");
        if (sec == null) return;

        Map<String, Integer> aliveByTeam = new HashMap<>();
        for (String t : teams) aliveByTeam.put(t, 0);

        for (String key : sec.getKeys(false)) {
            String t = sec.getString(key + ".team");
            boolean elim = sec.getBoolean(key + ".eliminated", false);
            if (t != null && aliveByTeam.containsKey(t) && !elim) {
                aliveByTeam.put(t, aliveByTeam.get(t) + 1);
            }
        }

        // Comprovar si l'equip afectat s'ha quedat a 0
        if (aliveByTeam.getOrDefault(affectedTeam, 0) == 0) {
            ChatColor c = getTeamColor(affectedTeam);
            for (Player p : Bukkit.getOnlinePlayers()) {
                p.sendTitle(c + "" + ChatColor.BOLD + "EQUIP " + affectedTeam + " ELIMINAT",
                        ChatColor.GRAY + "No queda cap supervivent d'aquest equip.", 10, 80, 20);
                p.playSound(p.getLocation(), Sound.ENTITY_ENDER_DRAGON_GROWL, 1.0f, 0.8f);
            }
        }

        // Comprovar si només queda 1 equip amb supervivents
        List<String> survivingTeams = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : aliveByTeam.entrySet()) {
            if (entry.getValue() > 0) survivingTeams.add(entry.getKey());
        }

        if (survivingTeams.size() == 1) {
            String winner = survivingTeams.get(0);
            ChatColor c = getTeamColor(winner);
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                for (Player p : Bukkit.getOnlinePlayers()) {
                    p.sendTitle(c + "" + ChatColor.BOLD + "HA GUANYAT L'EQUIP " + winner + "!",
                            ChatColor.GOLD + "Enhorabona als supervivents!", 15, 120, 30);
                    p.playSound(p.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.0f);
                }
            }, 90L); // Surt just després de l'avís d'eliminació de l'últim equip rival
        }
    }

    public void checkInactivePlayers() {
        ConfigurationSection sec = plugin.getConfig().getConfigurationSection("players");
        if (sec == null) return;

        int maxDays = plugin.getConfig().getInt("inactivity-days", 5);
        long maxMillis = maxDays * 24L * 60L * 60L * 1000L;
        long now = System.currentTimeMillis();

        for (String key : sec.getKeys(false)) {
            UUID uuid = UUID.fromString(key);
            if (isEliminated(uuid)) continue;

            Player online = Bukkit.getPlayer(uuid);
            if (online != null && online.isOnline()) continue;

            long lastSeen = sec.getLong(key + ".last-seen", now);
            if ((now - lastSeen) > maxMillis) {
                OfflinePlayer off = Bukkit.getOfflinePlayer(uuid);
                String name = off.getName() != null ? off.getName() : key;
                Bukkit.broadcastMessage(ChatColor.DARK_GRAY + name + " ha estat eliminat per inactivitat (" + maxDays + " dies).");
                eliminatePlayer(uuid, "Eliminat per inactivitat.");
            }
        }
    }

    public void updateAllTabLists() {
        for (Player p : Bukkit.getOnlinePlayers()) {
            updatePlayerTab(p);
        }
    }

    public void updatePlayerTab(Player p) {
        if (!isRevealActive()) {
            p.setPlayerListName(p.getName());
            return;
        }
        String team = getOrAssignTeam(p.getUniqueId());
        ChatColor color = getTeamColor(team);
        if (isEliminated(p.getUniqueId())) {
            p.setPlayerListName(ChatColor.DARK_GRAY + "" + ChatColor.STRIKETHROUGH + p.getName());
        } else {
            p.setPlayerListName(color + "[" + team + "] " + p.getName());
        }
    }

    public ChatColor getTeamColor(String teamName) {
        switch (teamName) {
            case "VERMELL": return ChatColor.RED;
            case "BLAU": return ChatColor.BLUE;
            case "VERD": return ChatColor.GREEN;
            case "GROC": return ChatColor.YELLOW;
            default: return ChatColor.WHITE;
        }
    }

    public void revertReveal() {
        FileConfiguration config = plugin.getConfig();

        // Desactivar la fase final
        config.set("reveal-active", false);

        ConfigurationSection sec = config.getConfigurationSection("players");

        if (sec != null) {
            for (String key : sec.getKeys(false)) {
                UUID uuid = UUID.fromString(key);

                // Recuperar tots els jugadors eliminats
                if (sec.getBoolean(key + ".eliminated", false)) {
                    Player online = Bukkit.getPlayer(uuid);

                    if (online != null && online.isOnline()) {
                        online.setGameMode(GameMode.SURVIVAL);
                    } else {
                        // Recuperar-los quan tornin a entrar
                        config.set("players." + key + ".restore-survival-on-join", true);
                    }

                    config.set("players." + key + ".eliminated", false);
                }
            }
        }

        plugin.saveConfig();

        // Tornar a amagar els equips a TAB
        updateAllTabLists();
    }
}