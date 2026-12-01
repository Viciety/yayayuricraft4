package server.cat.yayayuricraft4;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Sound;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class TeamCommands implements CommandExecutor {

    private final Yayayuricraft4 plugin;
    private final TeamManager teamManager;

    public TeamCommands(Yayayuricraft4 plugin, TeamManager teamManager) {
        this.plugin = plugin;
        this.teamManager = teamManager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {

        // /team iniciar
        if (args.length > 0 && args[0].equalsIgnoreCase("iniciar")) {

            if (sender instanceof Player && !sender.isOp()) {
                sender.sendMessage(ChatColor.RED + "No tens permís per iniciar la fase final.");
                return true;
            }

            if (teamManager.isRevealActive()) {
                sender.sendMessage(ChatColor.YELLOW + "La fase final ja està activa!");
                return true;
            }

            teamManager.setRevealActive(true);

            for (Player p : Bukkit.getOnlinePlayers()) {
                p.sendTitle(ChatColor.DARK_RED + "" + ChatColor.BOLD + "FASE FINAL ACTIVADA",
                        ChatColor.GOLD + "Equips revelats! Mode Hardcore actiu.", 15, 90, 20);
                p.playSound(p.getLocation(), Sound.ENTITY_WITHER_SPAWN, 1.0f, 1.0f);
            }

            Bukkit.broadcastMessage(ChatColor.RED + "========================================");
            Bukkit.broadcastMessage(ChatColor.GOLD + " LA FASE FINAL HA COMENÇAT!");
            Bukkit.broadcastMessage(ChatColor.WHITE + " Els equips s'han revelat a la llista TAB.");
            Bukkit.broadcastMessage(ChatColor.WHITE + " Si mors a partir d'ara, quedaràs ELIMINAT.");
            Bukkit.broadcastMessage(ChatColor.RED + "========================================");

            return true;
        }

        // /team revertir
        if (args.length > 0 && args[0].equalsIgnoreCase("revertir")) {

            if (sender instanceof Player && !sender.isOp()) {
                sender.sendMessage(ChatColor.RED + "No tens permís per revertir la fase final.");
                return true;
            }

            if (!teamManager.isRevealActive()) {
                sender.sendMessage(ChatColor.YELLOW + "La fase final no està activa.");
                return true;
            }

            teamManager.revertReveal();

            Bukkit.broadcastMessage(ChatColor.GREEN + "========================================");
            Bukkit.broadcastMessage(ChatColor.GOLD + " LA FASE FINAL HA ESTAT REVERTIDA!");
            Bukkit.broadcastMessage(ChatColor.WHITE + " Els equips tornen a ser secrets.");
            Bukkit.broadcastMessage(ChatColor.WHITE + " Tots els jugadors eliminats han estat recuperats.");
            Bukkit.broadcastMessage(ChatColor.GREEN + "========================================");

            return true;
        }

        // Només els jugadors poden consultar els equips
        if (!(sender instanceof Player)) {
            sender.sendMessage("Aquesta comanda només la poden usar jugadors.");
            return true;
        }

        Player player = (Player) sender;
        String myTeam = teamManager.getOrAssignTeam(player.getUniqueId());
        ChatColor myColor = teamManager.getTeamColor(myTeam);

        // Abans de la revelació
        if (!teamManager.isRevealActive()) {
            if (args.length > 0) {
                player.sendMessage(ChatColor.RED + "Encara no es pot consultar l'equip dels altres jugadors.");
                return true;
            }

            player.sendMessage(ChatColor.GRAY + "El teu equip secret és: " + myColor + ChatColor.BOLD + myTeam);
            return true;
        }

        // Després de la revelació
        if (args.length > 0) {
            Player target = Bukkit.getPlayer(args[0]);

            if (target == null) {
                player.sendMessage(ChatColor.RED + "Aquest jugador no està connectat.");
                return true;
            }

            String targetTeam = teamManager.getOrAssignTeam(target.getUniqueId());
            ChatColor targetColor = teamManager.getTeamColor(targetTeam);

            String status = teamManager.isEliminated(target.getUniqueId())
                    ? ChatColor.DARK_GRAY + " (Eliminat)" : "";

            player.sendMessage(ChatColor.GRAY + "L'equip de "
                    + ChatColor.WHITE + target.getName()
                    + ChatColor.GRAY + " és: "
                    + targetColor + ChatColor.BOLD + targetTeam + status);

        } else {
            player.sendMessage(ChatColor.GRAY + "El teu equip és: " + myColor + ChatColor.BOLD + myTeam);
        }

        return true;
    }
}