# XiaoyuMotd 🎨

一个专为 **Minecraft 1.21.9+ (Paper 1.21.3+)** 打造的高性能自定义 MOTD 插件。该插件利用最新的 Adventure API，通过玩家头颅（Player Heads）拼接技术，在服务器列表中实现精美的图片展示。

---

## ✨ 核心特性

- **🖼️ 图片转头颅像素画**: 自动将本地图片切割为 8x8 像素块，并将其转换为 64x64 标准皮肤格式。
- **☁️ MineSkin 自动集成**: 深度集成 [MineSkin API](https://mineskin.org/)，一键上传并获取贴图 URL，无需手动操作。
- **⚡ 高性能缓存系统**: 
    - 自动缓存已处理的贴图 URL。
    - 支持数据混淆存储，保护贴图隐私。
    - 极大减少重复上传带来的延迟。
- **🚀 现代技术栈**: 
    - 基于 **Java 21** 开发。
    - 完美适配 **Paper 1.21.3+** 协议（支持 1.21.9+）。
    - 使用 **Adventure ObjectComponent** API 实现。

---

## 🛠️ 安装与配置

1. 下载 `XiaoyuMotd.jar` 并放入 `plugins` 文件夹。
2. 启动服务器以生成默认配置。
3. 编辑 `plugins/XiaoyuMotd/config.yml`:

```yaml
image-motd:
  # 使用的图片缓存文件名（存储在 plugins/XiaoyuMotd/cache/ 目录下）
  image: MOTD.cache

# MineSkin API Key (强烈建议配置)
# 请前往 https://mineskin.org/ 注册并获取密钥，以解除上传频率限制
api-key: "你的_API_KEY"
```

---

## 🎮 命令与权限

| 命令 | 说明 | 权限节点 |
| :--- | :--- | :--- |
| `/xiaoyumotd reload` | 重新加载插件配置文件及 MOTD 缓存 | `xiaoyumotd.admin` |
| `/xiaoyumotd upload <文件名>` | 处理并上传指定的图片（需放在 images 目录） | `xiaoyumotd.admin` |

> **提示**: 待处理的图片需预先放入 `/plugins/XiaoyuMotd/images/` 文件夹。

---

## � 快速上手

1. **准备图片**: 准备一张适合拼接的像素图，放入 `plugins/XiaoyuMotd/images/`。
2. **执行上传**: 在游戏内或后台输入 `/xiaoyumotd upload myimage.png`。
3. **等待完成**: 插件会自动进行切割、上传并保存至 `cache` 目录。
4. **生效配置**: 在 `config.yml` 中将 `image` 项改为 `myimage.cache` 并执行 `/xiaoyumotd reload`。

---

## � 开发信息

- **开发语言**: Java 21
- **核心依赖**: Paper-API 1.21.3-R0.1-SNAPSHOT, Adventure API
- **作者**: xiaoyu

---

## 📜 参考与致谢

该插件的实现思路及技术方案参考了 [PuddingKC 的教程](https://www.puddingkc.com/pages/f7a588/)。感谢其在 Minecraft MOTD 创新展示方面的探索与分享。

---

## ⚠️ 注意事项

- 图片大小直接影响 MOTD 的加载速度和协议包大小（最大支持 32,000 字符）。
- 建议使用较小的像素图以获得最佳用户体验。
