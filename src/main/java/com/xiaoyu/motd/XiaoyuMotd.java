package com.xiaoyu.motd;

import com.xiaoyu.motd.commands.MainCommand;
import com.xiaoyu.motd.commands.MainCommandTabCompleter;
import com.xiaoyu.motd.utils.CacheObf;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.CopyOption;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.attribute.FileAttribute;
import java.util.Base64;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.logging.Level;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.ObjectComponent;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.ShadowColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.object.ObjectContents;
import net.kyori.adventure.text.object.PlayerHeadObjectContents;
import net.kyori.adventure.text.serializer.gson.GsonComponentSerializer;
import net.kyori.adventure.util.ARGBLike;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.TabCompleter;
import org.bukkit.plugin.java.JavaPlugin;

public class XiaoyuMotd
extends JavaPlugin {
    private static final int MAX_MOTD_JSON_CHARS = 32000;
    private static final int HEADS_PER_ROW = 33;
    private static final int ROW_COUNT = 2;
    private final List<boolean[]> activeUploadTasks = new CopyOnWriteArrayList<boolean[]>();

    public void onEnable() {
        this.saveDefaultConfig();
        MainCommand mainCommand = new MainCommand(this);
        MainCommandTabCompleter tabCompleter = new MainCommandTabCompleter(this);
        Objects.requireNonNull(this.getCommand("xiaoyumotd")).setExecutor(mainCommand);
        Objects.requireNonNull(this.getCommand("xiaoyumotd")).setTabCompleter(tabCompleter);
        try {
            Path imagesDir = this.getDataFolder().toPath().resolve("images");
            Path cacheDir = this.getDataFolder().toPath().resolve("cache");
            Files.createDirectories(imagesDir, new FileAttribute[0]);
            Files.createDirectories(cacheDir, new FileAttribute[0]);
            this.copyDefaultFile("MOTD.png", imagesDir.resolve("MOTD.png"));
            this.copyDefaultFile("MOTD.cache", cacheDir.resolve("MOTD.cache"));
        }
        catch (IOException e) {
            this.getLogger().severe("创建文件夹失败: " + e.getMessage());
        }
        this.loadMotd();
        this.getLogger().info("Author: xiaoyu");
    }

    private void copyDefaultFile(String resourcePath, Path targetPath) {
        try {
            if (Files.exists(targetPath, new LinkOption[0])) {
                return;
            }
            InputStream inputStream = this.getResource(resourcePath);
            if (inputStream == null) {
                this.getLogger().warning("未找到默认资源文件: " + resourcePath);
                return;
            }
            Files.copy(inputStream, targetPath, new CopyOption[0]);
            this.getLogger().info("创建默认文件: " + targetPath.getFileName());
            inputStream.close();
        }
        catch (IOException e) {
            this.getLogger().warning("创建默认文件失败 " + resourcePath + " 错误: " + e.getMessage());
        }
    }

    public void onDisable() {
        if (!this.activeUploadTasks.isEmpty()) {
            this.getLogger().info("正在取消 " + this.activeUploadTasks.size() + " 个图片上传任务。");
            for (boolean[] cancelFlag : this.activeUploadTasks) {
                cancelFlag[0] = true;
            }
            try {
                Thread.sleep(1000L);
            }
            catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            this.activeUploadTasks.clear();
        }
    }

    public void registerUploadTask(boolean[] cancelFlag) {
        this.activeUploadTasks.add(cancelFlag);
    }

    public void unregisterUploadTask(boolean[] cancelFlag) {
        this.activeUploadTasks.remove(cancelFlag);
    }

    public void reloadMotd() {
        this.loadMotd();
    }

    private void loadMotd() {
        String imageFileTxt = this.getConfig().getString("image-motd.image");
        if (imageFileTxt == null || imageFileTxt.isBlank()) {
            return;
        }
        Path cacheFilePath = this.getDataFolder().toPath().resolve("cache").resolve(imageFileTxt);
        List<String> textureSources = this.loadTextureSources(cacheFilePath);
        if (textureSources.isEmpty()) {
            this.getLogger().warning("未加载缓存，请先使用插件命令创建图片缓存。");
            return;
        }
        List<String> unsignedTextureValues = textureSources.stream().map(this::toUnsignedTextureValue).toList();
        Component motd = this.buildUnsignedHeadMotd(unsignedTextureValues).color(NamedTextColor.WHITE).shadowColor(ShadowColor.shadowColor(-1));
        this.getServer().motd(motd);
    }

    private List<String> loadTextureSources(Path cacheFilePath) {
        if (!Files.exists(cacheFilePath, new LinkOption[0])) {
            this.getLogger().warning("未找到缓存文件: " + cacheFilePath.getFileName());
            return List.of();
        }
        try {
            List<String> lines = Files.readAllLines(cacheFilePath, StandardCharsets.UTF_8);
            boolean isObfuscated = !lines.isEmpty() && CacheObf.isObfuscated(lines.getFirst());
            if (isObfuscated) {
                return lines.stream().map(CacheObf::deobfuscate).map(String::trim).filter(line -> !line.isEmpty()).toList();
            }
            return lines.stream().map(String::trim).filter(line -> !line.isEmpty()).toList();
        }
        catch (IOException ex) {
            this.getLogger().log(Level.SEVERE, "缓存文件读取失败: " + cacheFilePath, ex);
            return List.of();
        }
    }

    private String toUnsignedTextureValue(String textureSource) {
        String json = "{\"textures\":{\"SKIN\":{\"url\":\"" + textureSource + "\"}}}";
        return Base64.getEncoder().encodeToString(json.getBytes(StandardCharsets.UTF_8));
    }

    private Component buildUnsignedHeadMotd(List<String> unsignedTextureValues) {
        if (unsignedTextureValues.isEmpty()) {
            return Component.empty();
        }
        Component motd = Component.empty();
        int totalHeads = unsignedTextureValues.size();
        int addedHeads = 0;
        int actualRows = (int)Math.ceil((double)totalHeads / 33.0);
        actualRows = Math.min(actualRows, 2);
        for (int row = 0; row < actualRows; ++row) {
            if (row > 0) {
                Component withNewline = motd.appendNewline();
                if (GsonComponentSerializer.gson().serialize(withNewline).length() > 32000) break;
                motd = withNewline;
            }
            for (int col = 0; col < 33 && addedHeads < totalHeads; ++addedHeads, ++col) {
                String textureValue = unsignedTextureValues.get(addedHeads);
                ObjectComponent head = Component.object(ObjectContents.playerHead().profileProperty(PlayerHeadObjectContents.property("textures", textureValue)).hat(true).build());
                Component candidate = motd.append(head);
                if (GsonComponentSerializer.gson().serialize(candidate).length() > 32000) {
                    row = actualRows;
                    break;
                }
                motd = candidate;
            }
            if (addedHeads >= totalHeads) break;
        }
        this.getLogger().info("图片加载成功: " + addedHeads + "/" + totalHeads + " 头颅 " + actualRows + " 行。");
        return motd;
    }
}

