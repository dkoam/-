package com.example.nick;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

public class NickPlugin extends JavaPlugin implements Listener, TabExecutor {

    private File dataFile;
    private YamlConfiguration data;

    @Override
    public void onEnable() {
        getDataFolder().mkdirs();
        dataFile = new File(getDataFolder(), "nicknames.yml");
        data = YamlConfiguration.loadConfiguration(dataFile);

        Bukkit.getPluginManager().registerEvents(this, this);
        getCommand("nickname").setExecutor(this);
        getCommand("nickname").setTabCompleter(this);

        // 리로드 등으로 이미 접속 중인 사람들에게 적용
        for (Player p : Bukkit.getOnlinePlayers()) apply(p);
    }

    @Override
    public void onDisable() {
        save();
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        apply(e.getPlayer());
    }

    /** 닉네임을 채팅/탭리스트 이름에 적용 */
    private void apply(Player p) {
        String nick = data.getString("nicknames." + p.getUniqueId());
        if (nick == null) {
            p.setDisplayName(p.getName());
            p.setPlayerListName(p.getName());
        } else {
            String colored = ChatColor.translateAlternateColorCodes('&', nick);
            p.setDisplayName(colored + ChatColor.RESET);
            p.setPlayerListName(colored);
        }
    }

    private void save() {
        try {
            data.save(dataFile);
        } catch (IOException ex) {
            getLogger().severe("nicknames.yml 저장 실패: " + ex.getMessage());
        }
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(ChatColor.RED + "사용법: /변경 <플레이어> <바꿀닉네임>  (되돌리기: /변경 <플레이어> 초기화)");
            return true;
        }

        OfflinePlayer target = Bukkit.getPlayerExact(args[0]);
        if (target == null) target = Bukkit.getOfflinePlayerIfCached(args[0]);
        if (target == null) {
            sender.sendMessage(ChatColor.RED + "'" + args[0] + "' 플레이어를 찾을 수 없습니다.");
            return true;
        }

        UUID uuid = target.getUniqueId();
        String nick = String.join(" ", Arrays.copyOfRange(args, 1, args.length));
        String targetName = target.getName() != null ? target.getName() : args[0];

        if (nick.equalsIgnoreCase("초기화") || nick.equalsIgnoreCase("reset")) {
            data.set("nicknames." + uuid, null);
            sender.sendMessage(ChatColor.YELLOW + targetName + ChatColor.GRAY + " 님의 닉네임을 초기화했습니다.");
        } else {
            if (ChatColor.stripColor(ChatColor.translateAlternateColorCodes('&', nick)).length() > 32) {
                sender.sendMessage(ChatColor.RED + "닉네임이 너무 깁니다. (최대 32자)");
                return true;
            }
            data.set("nicknames." + uuid, nick);
            sender.sendMessage(ChatColor.YELLOW + targetName + ChatColor.GRAY + " 님의 닉네임을 "
                    + ChatColor.translateAlternateColorCodes('&', nick) + ChatColor.GRAY + " (으)로 변경했습니다.");
        }

        save();
        Player online = target.getPlayer();
        if (online != null) apply(online);
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String alias, String[] args) {
        List<String> out = new ArrayList<>();
        if (args.length == 1) {
            for (Player p : Bukkit.getOnlinePlayers()) {
                if (p.getName().toLowerCase().startsWith(args[0].toLowerCase())) out.add(p.getName());
            }
        } else if (args.length == 2 && "초기화".startsWith(args[1])) {
            out.add("초기화");
        }
        return out;
    }
}
