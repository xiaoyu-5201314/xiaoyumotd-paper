package com.xiaoyu.motd.utils;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class ChatUtils {
    private static final String prefix = "&8[&fXiaoyuMotd&8]&7 ";

    public static void sendMessage(CommandSender sender, String message) {
        String fullMessage = prefix + message;
        sender.sendMessage(fullMessage.replace("&", "§"));
    }

    public static void sendMessage(Player sender, String message) {
        String fullMessage = prefix + message;
        sender.sendMessage(fullMessage.replace("&", "§"));
    }
}

