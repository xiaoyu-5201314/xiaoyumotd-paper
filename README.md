# XiaoyuMotd

一个专为 Paper 1.21.3+ 打造的高性能自定义 MOTD 插件，支持通过图片生成头颅像素画并自动上传至 MineSkin。

## ✨ 功能特性

- **图片转头颅像素画**: 自动将本地图片处理并切割为多个头颅皮肤。
- **MineSkin 自动上传**: 集成 MineSkin API，一键上传生成的皮肤并获取贴图 URL。
- **高性能缓存系统**: 自动缓存已处理的图片贴图信息，避免重复上传，提升服务器加载速度。
- **现代 API 支持**: 基于 Paper 1.21.3 和 Adventure API 开发，支持最新的 Minecraft 特性。

## 🛠️ 安装与配置

1. 将 `XiaoyuMotd.jar` 放入服务器的 `plugins` 文件夹。
2. 重启服务器以生成配置文件。
3. 编辑 `plugins/XiaoyuMotd/config.yml`:
   ```yaml
   image-motd:
     # 使用的图片缓存文件名（存储在 plugins/XiaoyuMotd/cache/）
     image: MOTD.cache

   # MineSkin API Key (强烈建议配置)
   # 请前往 https://mineskin.org/ 注册并获取密钥以提高上传限制
   api-key: ""
   ```

## 🎮 命令说明

| 命令 | 说明 | 权限 |
| :--- | :--- | :--- |
| `/xiaoyumotd reload` | 重载插件配置 | `xiaoyumotd.admin` |
| `/xiaoyumotd upload <image.png>` | 处理并上传指定的图片文件 | `xiaoyumotd.admin` |

> **注意**: 待处理的图片需要放置在 `plugins/XiaoyuMotd/images/` 目录下。

## 🚀 快速上手

1. 准备一张像素图（建议尺寸符合头颅拼接比例），放入 `plugins/XiaoyuMotd/images/`。
2. 在游戏内输入 `/xiaoyumotd upload 你的图片.png`。
3. 插件会自动生成皮肤、上传并保存缓存。
4. 在配置文件中指定生成的 `.cache` 文件即可生效。

## 📝 开发环境

- **Java**: 21
- **API**: Paper-API 1.21.3
- **构建工具**: Maven
