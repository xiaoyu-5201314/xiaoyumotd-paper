/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  org.bukkit.command.Command
 *  org.bukkit.command.CommandSender
 *  org.bukkit.command.TabCompleter
 *  org.jetbrains.annotations.NotNull
 *  org.jetbrains.annotations.Nullable
 */
package com.xiaoyu.motd.commands;

import com.xiaoyu.motd.XiaoyuMotd;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public record MainCommandTabCompleter(XiaoyuMotd plugin) implements TabCompleter
{
    private static final List<String> SUB_COMMANDS = Arrays.asList("upload", "reload");
    private static final List<String> IMAGE_EXTENSIONS = Arrays.asList(".png", ".jpg", ".jpeg", ".webp");

    @Nullable
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, @NotNull String[] args) {
        List<String> completions = new ArrayList<String>();
        if (args.length == 1) {
            String input = args[0].toLowerCase();
            completions = SUB_COMMANDS.stream().filter(cmd -> cmd.startsWith(input)).collect(Collectors.toList());
        } else if (args.length == 2 && args[0].equalsIgnoreCase("upload")) {
            String input = args[1].toLowerCase();
            completions = this.getImageFiles(input);
        }
        return completions;
    }

    private List<String> getImageFiles(String input) {
        ArrayList<String> files = new ArrayList<String>();
        try {
            Path imagesDir = this.plugin.getDataFolder().toPath().resolve("images");
            if (!Files.exists(imagesDir, new LinkOption[0])) {
                return files;
            }
            File[] imageFiles = imagesDir.toFile().listFiles();
            if (imageFiles == null) {
                return files;
            }
            for (File file : imageFiles) {
                if (!file.isFile()) continue;
                String fileName = file.getName();
                String lowerFileName = fileName.toLowerCase();
                boolean isImage = IMAGE_EXTENSIONS.stream().anyMatch(lowerFileName::endsWith);
                if (!isImage || !lowerFileName.startsWith(input)) continue;
                files.add(fileName);
            }
        }
        catch (Exception exception) {
            // empty catch block
        }
        return files;
    }
}

