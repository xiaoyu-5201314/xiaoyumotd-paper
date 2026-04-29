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
import java.nio.file.Path;
import java.nio.file.attribute.FileAttribute;
import java.util.List;
import java.util.stream.Collectors;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;

public record MainCommand(XiaoyuMotd plugin) implements CommandExecutor
{
    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String s, @NotNull String[] args) {
        if (!sender.hasPermission("xiaoyumotd.admin")) {
            return false;
        }
        if (args.length < 1) {
            ChatUtils.sendMessage(sender, "正确命令: &f/xiaoyumotd <reload/upload> [image.png]");
            return false;
        }
        String subCommand = args[0].toLowerCase();
        if (subCommand.equals("reload")) {
            return this.handleReload(sender);
        }
        if (subCommand.equals("upload")) {
            if (args.length < 2) {
                ChatUtils.sendMessage(sender, "正确命令: &f/xiaoyumotd upload <image.png>");
                return false;
            }
            String imageName = args[1];
            this.plugin.getServer().getScheduler().runTaskAsynchronously(this.plugin, () -> {
                try {
                    this.processImageUpload(sender, imageName);
                }
                catch (Exception e) {
                    ChatUtils.sendMessage(sender, "处理图片时发生错误: &f" + e.getMessage());
                    throw new RuntimeException(e);
                }
            });
            return true;
        }
        ChatUtils.sendMessage(sender, "正确命令: &f/xiaoyumotd <reload/upload> [image.png]");
        return false;
    }

    private void processImageUpload(CommandSender sender, String imageName) throws IOException, InterruptedException {
        SkinUploader.UploadSkinsResult upload;
        Path imagesDir = this.plugin.getDataFolder().toPath().resolve("images");
        Path imagePath = imagesDir.resolve(imageName);
        if (!Files.exists(imagePath, new LinkOption[0])) {
            ChatUtils.sendMessage(sender, "图片文件不存在: &f" + imageName);
            return;
        }
        Path cacheDir = this.plugin.getDataFolder().toPath().resolve("cache");
        Files.createDirectories(cacheDir, new FileAttribute[0]);
        String cacheFileName = imageName.replaceFirst("\\.[^.]+$", ".cache");
        Path cacheFilePath = cacheDir.resolve(cacheFileName);
        if (Files.exists(cacheFilePath, new LinkOption[0])) {
            List<String> cachedUrls = Files.readAllLines(cacheFilePath, StandardCharsets.UTF_8).stream().map(CacheObf::deobfuscate).filter(line -> !line.isEmpty()).toList();
            ChatUtils.sendMessage(sender, "找到缓存文件，包含 &f" + cachedUrls.size() + "&7 个头颅贴图。");
            ChatUtils.sendMessage(sender, "如需重新上传，请删除缓存文件: &f" + cacheFileName);
            return;
        }
        ChatUtils.sendMessage(sender, "开始处理图片: &f" + imageName);
        Path tmpDir = this.plugin.getDataFolder().toPath().resolve("tmp");
        Files.createDirectories(tmpDir, new FileAttribute[0]);
        ImageMaker.MakeSkinsResult generated = ImageMaker.makeSkins(new ImageMaker.MakeSkinsOptions(imagePath.toString(), tmpDir.toString(), true));
        ChatUtils.sendMessage(sender, "成功生成 &f" + generated.generatedCount() + "&7 个皮肤文件。");
        String apiKey = this.plugin.getConfig().getString("api-key");
        if (apiKey == null || apiKey.isBlank()) {
            ChatUtils.sendMessage(sender, "请在&f config.yml &7中配置密钥后再继续上传。");
            return;
        }
        ChatUtils.sendMessage(sender, "正在上传皮肤，进度可在控制台内查看。");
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
            ChatUtils.sendMessage(sender, "上传任务已被取消。");
            return;
        }
        ChatUtils.sendMessage(sender, "成功上传 &f" + upload.successfulCount() + "&7/&f" + upload.submittedCount() + "&7 个皮肤文件。");
        if (Files.exists(tempResultPath, new LinkOption[0])) {
            List<String> urls = Files.readAllLines(tempResultPath, StandardCharsets.UTF_8);
            if (!urls.isEmpty()) {
                List<String> obfuscatedUrls = urls.stream().map(CacheObf::obfuscate).collect(Collectors.toList());
                Files.write(cacheFilePath, obfuscatedUrls, StandardCharsets.UTF_8);
                ChatUtils.sendMessage(sender, "缓存已保存: &f" + cacheFileName);
            }
            this.deleteDirectory(tmpDir.toFile());
            ChatUtils.sendMessage(sender, "上传结束，图片全部处理完成。");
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
        ChatUtils.sendMessage(sender, "正在重新加载插件...");
        try {
            this.plugin.reloadConfig();
            this.plugin.reloadMotd();
            ChatUtils.sendMessage(sender, "插件重新加载成功。");
            return true;
        }
        catch (Exception e) {
            ChatUtils.sendMessage(sender, "插件重新加载失败: &f" + e.getMessage());
            return false;
        }
    }
}

