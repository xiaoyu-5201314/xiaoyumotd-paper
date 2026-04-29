/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.kyori.adventure.text.Component
 *  net.kyori.adventure.text.ObjectComponent
 *  net.kyori.adventure.text.TextComponent
 *  net.kyori.adventure.text.format.NamedTextColor
 *  net.kyori.adventure.text.format.ShadowColor
 *  net.kyori.adventure.text.format.TextColor
 *  net.kyori.adventure.text.object.ObjectContents
 *  net.kyori.adventure.text.object.PlayerHeadObjectContents
 *  net.kyori.adventure.text.serializer.gson.GsonComponentSerializer
 *  net.kyori.adventure.util.ARGBLike
 *  org.bukkit.command.CommandExecutor
 *  org.bukkit.command.TabCompleter
 *  org.bukkit.plugin.java.JavaPlugin
 */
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
        Objects.requireNonNull(this.getCommand("xiaoyumotd")).setExecutor((CommandExecutor)mainCommand);
        Objects.requireNonNull(this.getCommand("xiaoyumotd")).setTabCompleter((TabCompleter)tabCompleter);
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
                this.getLogger().warning("\u672a\u627e\u5230\u9ed8\u8ba4\u8d44\u6e90\u6587\u4ef6: " + resourcePath);
                return;
            }
            Files.copy(inputStream, targetPath, new CopyOption[0]);
            this.getLogger().info("\u521b\u5efa\u9ed8\u8ba4\u6587\u4ef6: " + String.valueOf(targetPath.getFileName()));
            inputStream.close();
        }
        catch (IOException e) {
            this.getLogger().warning("\u521b\u5efa\u9ed8\u8ba4\u6587\u4ef6\u5931\u8d25 " + resourcePath + " \u9519\u8bef: " + e.getMessage());
        }
    }

    public void onDisable() {
        if (!this.activeUploadTasks.isEmpty()) {
            this.getLogger().info("\u6b63\u5728\u53d6\u6d88 " + this.activeUploadTasks.size() + " \u4e2a\u56fe\u7247\u4e0a\u4f20\u4efb\u52a1\u3002");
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
            this.getLogger().warning("\u672a\u52a0\u8f7d\u7f13\u5b58\uff0c\u8bf7\u5148\u4f7f\u7528\u63d2\u4ef6\u547d\u4ee4\u521b\u5efa\u56fe\u7247\u7f13\u5b58\u3002");
            return;
        }
        List<String> unsignedTextureValues = textureSources.stream().map(this::toUnsignedTextureValue).toList();
        Component motd = this.buildUnsignedHeadMotd(unsignedTextureValues).color((TextColor)NamedTextColor.WHITE).shadowColor((ARGBLike)ShadowColor.shadowColor((int)-1));
        this.getServer().motd(motd);
    }

    private List<String> loadTextureSources(Path cacheFilePath) {
        if (!Files.exists(cacheFilePath, new LinkOption[0])) {
            this.getLogger().warning("\u672a\u627e\u5230\u7f13\u5b58\u6587\u4ef6: " + String.valueOf(cacheFilePath.getFileName()));
            return List.of();
        }
        try {
            boolean isObfuscated;
            List<String> lines = Files.readAllLines(cacheFilePath, StandardCharsets.UTF_8);
            boolean bl = isObfuscated = !lines.isEmpty() && CacheObf.isObfuscated(lines.getFirst());
            if (isObfuscated) {
                return lines.stream().map(CacheObf::deobfuscate).map(String::trim).filter(line -> !line.isEmpty()).toList();
            }
            return lines.stream().map(String::trim).filter(line -> !line.isEmpty()).toList();
        }
        catch (IOException ex) {
            this.getLogger().log(Level.SEVERE, "\u7f13\u5b58\u6587\u4ef6\u8bfb\u53d6\u5931\u8d25: " + String.valueOf(cacheFilePath), ex);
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
                if (((String)GsonComponentSerializer.gson().serialize(withNewline)).length() > 32000) break;
                motd = withNewline;
            }
            for (int col = 0; col < 33 && addedHeads < totalHeads; ++addedHeads, ++col) {
                String textureValue = unsignedTextureValues.get(addedHeads);
                ObjectComponent head = Component.object((ObjectContents)ObjectContents.playerHead().profileProperty(PlayerHeadObjectContents.property((String)"textures", (String)textureValue)).hat(true).build());
                Component candidate = motd.append((Component)head);
                if (((String)GsonComponentSerializer.gson().serialize(candidate)).length() > 32000) {
                    row = actualRows;
                    break;
                }
                motd = candidate;
            }
            if (addedHeads >= totalHeads) break;
        }
        this.getLogger().info("\u56fe\u7247\u52a0\u8f7d\u6210\u529f: " + addedHeads + "/" + totalHeads + " \u5934\u9885 " + actualRows + " \u884c\u3002");
        return motd;
    }
}

