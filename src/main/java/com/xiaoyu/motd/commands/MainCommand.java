/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  org.bukkit.command.Command
 *  org.bukkit.command.CommandExecutor
 *  org.bukkit.command.CommandSender
 *  org.bukkit.plugin.Plugin
 *  org.jetbrains.annotations.NotNull
 */
package com.xiaoyu.motd.commands;

import com.xiaoyu.motd.XiaoyuMotd;
import com.xiaoyu.motd.skin.SkinUploader;
import com.xiaoyu.motd.utils.CacheObf;
import com.xiaoyu.motd.utils.ChatUtils;
import com.xiaoyu.motd.utils.ImageMaker;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.attribute.FileAttribute;
import java.util.List;
import java.util.stream.Collectors;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

public record MainCommand(XiaoyuMotd plugin) implements CommandExecutor
{
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String s, @NotNull String[] args) {
        if (!sender.hasPermission("xiaoyumotd.admin")) {
            return false;
        }
        if (args.length < 1) {
            ChatUtils.sendMessage(sender, "\u6b63\u786e\u547d\u4ee4: &f/xiaoyumotd <reload/upload> [image.png]");
            return false;
        }
        String subCommand = args[0].toLowerCase();
        if (subCommand.equals("reload")) {
            return this.handleReload(sender);
        }
        if (subCommand.equals("upload")) {
            if (args.length < 2) {
                ChatUtils.sendMessage(sender, "\u6b63\u786e\u547d\u4ee4: &f/xiaoyumotd upload <image.png>");
                return false;
            }
            String imageName = args[1];
            this.plugin.getServer().getScheduler().runTaskAsynchronously((Plugin)this.plugin, () -> {
                try {
                    this.processImageUpload(sender, imageName);
                }
                catch (Exception e) {
                    ChatUtils.sendMessage(sender, "\u5904\u7406\u56fe\u7247\u65f6\u53d1\u751f\u9519\u8bef: &f" + e.getMessage());
                    throw new RuntimeException();
                }
            });
            return true;
        }
        ChatUtils.sendMessage(sender, "\u6b63\u786e\u547d\u4ee4: &f/xiaoyumotd <reload/upload> [image.png]");
        return false;
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private void processImageUpload(CommandSender sender, String imageName) throws IOException, InterruptedException {
        SkinUploader.UploadSkinsResult upload;
        Path imagesDir = this.plugin.getDataFolder().toPath().resolve("images");
        Path imagePath = imagesDir.resolve(imageName);
        if (!Files.exists(imagePath, new LinkOption[0])) {
            ChatUtils.sendMessage(sender, "\u56fe\u7247\u6587\u4ef6\u4e0d\u5b58\u5728: &f" + imageName);
            return;
        }
        Path cacheDir = this.plugin.getDataFolder().toPath().resolve("cache");
        Files.createDirectories(cacheDir, new FileAttribute[0]);
        String cacheFileName = imageName.replaceFirst("\\.[^.]+$", ".cache");
        Path cacheFilePath = cacheDir.resolve(cacheFileName);
        if (Files.exists(cacheFilePath, new LinkOption[0])) {
            List<String> cachedUrls = Files.readAllLines(cacheFilePath, StandardCharsets.UTF_8).stream().map(CacheObf::deobfuscate).filter(line -> !line.isEmpty()).toList();
            ChatUtils.sendMessage(sender, "\u627e\u5230\u7f13\u5b58\u6587\u4ef6\uff0c\u5305\u542b &f" + cachedUrls.size() + "&7 \u4e2a\u5934\u9885\u8d34\u56fe\u3002");
            ChatUtils.sendMessage(sender, "\u5982\u9700\u91cd\u65b0\u4e0a\u4f20\uff0c\u8bf7\u5220\u9664\u7f13\u5b58\u6587\u4ef6: &f" + cacheFileName);
            return;
        }
        ChatUtils.sendMessage(sender, "\u5f00\u59cb\u5904\u7406\u56fe\u7247: &f" + imageName);
        Path tmpDir = this.plugin.getDataFolder().toPath().resolve("tmp");
        Files.createDirectories(tmpDir, new FileAttribute[0]);
        ImageMaker.MakeSkinsResult generated = ImageMaker.makeSkins(new ImageMaker.MakeSkinsOptions(imagePath.toString(), tmpDir.toString(), true));
        ChatUtils.sendMessage(sender, "\u6210\u529f\u751f\u6210 &f" + generated.generatedCount() + "&7 \u4e2a\u76ae\u80a4\u6587\u4ef6\u3002");
        String apiKey = this.plugin.getConfig().getString("api-key");
        if (apiKey == null || apiKey.isBlank()) {
            ChatUtils.sendMessage(sender, "\u8bf7\u5728&f config.yml &7\u4e2d\u914d\u7f6e\u5bc6\u94a5\u540e\u518d\u7ee7\u7eed\u4e0a\u4f20\u3002");
            return;
        }
        ChatUtils.sendMessage(sender, "\u6b63\u5728\u4e0a\u4f20\u76ae\u80a4\uff0c\u8fdb\u5ea6\u53ef\u5728\u63a7\u5236\u53f0\u5185\u67e5\u770b\u3002");
        Path tempResultPath = tmpDir.resolve("upload_result.txt");
        SkinUploader.ProgressCallback progressCallback = message -> this.plugin.getLogger().info(message);
        boolean[] cancelFlag = new boolean[]{false};
        this.plugin.registerUploadTask(cancelFlag);
        try {
            upload = SkinUploader.uploadSkins(new SkinUploader.UploadSkinsOptions(tmpDir.toString(), tempResultPath.toString()), apiKey, progressCallback, cancelFlag);
        }
        finally {
            this.plugin.unregisterUploadTask(cancelFlag);
        }
        if (upload.cancelled()) {
            ChatUtils.sendMessage(sender, "\u4e0a\u4f20\u4efb\u52a1\u5df2\u88ab\u53d6\u6d88\u3002");
            return;
        }
        ChatUtils.sendMessage(sender, "\u6210\u529f\u4e0a\u4f20 &f" + upload.successfulCount() + "&7/&f" + upload.submittedCount() + "&7 \u4e2a\u76ae\u80a4\u6587\u4ef6\u3002");
        if (Files.exists(tempResultPath, new LinkOption[0])) {
            List<String> urls = Files.readAllLines(tempResultPath, StandardCharsets.UTF_8);
            if (!urls.isEmpty()) {
                List obfuscatedUrls = urls.stream().map(CacheObf::obfuscate).collect(Collectors.toList());
                Files.write(cacheFilePath, obfuscatedUrls, StandardCharsets.UTF_8, new OpenOption[0]);
                ChatUtils.sendMessage(sender, "\u7f13\u5b58\u5df2\u4fdd\u5b58: &f" + cacheFileName);
            }
            this.deleteDirectory(tmpDir.toFile());
            ChatUtils.sendMessage(sender, "\u4e0a\u4f20\u7ed3\u675f\uff0c\u56fe\u7247\u5168\u90e8\u5904\u7406\u5b8c\u6210\u3002");
        }
    }

    private void deleteDirectory(File directory) {
        if (directory.exists()) {
            File[] files = directory.listFiles();
            if (files != null) {
                for (File file : files) {
                    if (file.isDirectory()) {
                        this.deleteDirectory(file);
                        continue;
                    }
                    file.delete();
                }
            }
            directory.delete();
        }
    }

    private boolean handleReload(CommandSender sender) {
        ChatUtils.sendMessage(sender, "\u6b63\u5728\u91cd\u65b0\u52a0\u8f7d\u63d2\u4ef6...");
        try {
            this.plugin.reloadConfig();
            this.plugin.reloadMotd();
            ChatUtils.sendMessage(sender, "\u63d2\u4ef6\u91cd\u65b0\u52a0\u8f7d\u6210\u529f\u3002");
            return true;
        }
        catch (Exception e) {
            ChatUtils.sendMessage(sender, "\u63d2\u4ef6\u91cd\u65b0\u52a0\u8f7d\u5931\u8d25: &f" + e.getMessage());
            return false;
        }
    }
}

