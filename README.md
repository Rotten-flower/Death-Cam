## 制作说明

在该模组开发过程中广泛使用了人工智能。不同的模组组合和环境仍可能出现问题。如果你不相信AI辅助项目，下载使用前请三思。

## AI disclosure

AI was used extensively during the development of this mod. Issues may still occur with different mod combinations and environments. If you do not trust AI-assisted projects, please think carefully before downloading and using it.

# Death Cam

在死亡后跟随击杀者。

Follow your killer after death.

## 功能与操作

- 死亡后自动接管死亡界面，不需要打开菜单。
- 按 F5（或你设置的切换视角键）切换环绕、击杀者第一人称、肩后和死亡地点视角。
- 按空格键立即重生，按住鼠标左键拖动旋转镜头。
- 重生前，倒地的玩家身体会留在死亡地点。
- 找不到击杀者时留在死亡地点；硬核模式或开启立即重生时不接管死亡界面。

## Controls

- The death camera opens automatically after death.
- Press the perspective key (F5 by default) to switch between orbit, killer's eyes, over the shoulder, and death location views.
- Press Space to respawn immediately. Hold left mouse and drag to rotate the camera.
- Your body stays at the death location until you respawn.
- Hardcore mode and immediate respawn rules are not overridden.

## 配置

客户端配置位于 `config/deathcam-client.toml`。Forge 版也可以通过 Configured 调整。

- `enabled`：是否开启死亡镜头。
- `watchSeconds`：观看时长，1 到 10 秒。
- `startView`：起始视角，可选 Orbit、Eyes、Shoulder、Victim。
- `showBody`：是否显示倒地的玩家身体。
- `impactEffects`：是否在致命一击时播放画面和声音反馈。
- `showDetails`：是否显示死因、观战目标和重生倒计时。
- `showControls`：是否显示按键提示。

## Configuration

Client settings are stored in `config/deathcam-client.toml`. On Forge, you can also edit them with Configured.

- `enabled`: enable the death camera.
- `watchSeconds`: watch time from 1 to 10 seconds.
- `startView`: Orbit, Eyes, Shoulder, or Victim.
- `showBody`: keep your body visible at the death location.
- `impactEffects`: camera and sound feedback on the final hit.
- `showDetails`: show the cause of death, spectating target, and respawn timer.
- `showControls`: show control hints.

## 兼容

客户端和服务端都应安装对应平台的版本。Fabric 版需要 Fabric API，已内置 Forge Config API Port。Configured 和 YSM 均为可选联动。与 Kill Replay 同时安装时，回放优先；关闭回放后由 Death Cam 接管。

## Compatibility

Install the matching build on both the client and the server. The Fabric build requires Fabric API and includes Forge Config API Port. Configured and YSM are optional. When Kill Replay is also installed, replays take priority; turning replays off lets Death Cam take over.

## 构建

Forge 和 Fabric 使用 JDK 17，NeoForge 使用 JDK 21。按平台选择构建命令，JAR 输出到 `build/libs/`。

## Build

Use JDK 17 for Forge and Fabric, or JDK 21 for NeoForge. Run the matching command in the project root. The JAR is written to `build/libs/`.

| Platform | Command |
| --- | --- |
| Forge | `./gradlew build` |
| Fabric | `./gradlew -Pplatform=fabric build` |
| NeoForge | `./gradlew -Pplatform=neoforge build` |

## 许可证

本项目使用 MIT 许可证开源，完整文本见 [LICENSE](LICENSE)。

## License

This project is open source under the MIT License. See [LICENSE](LICENSE) for the full text.

## 反馈

遇到问题可在评论区或 QQ 群反馈，并尽量提供 Minecraft 版本、模组版本、加载器和日志，方便排查。

欢迎提出改进建议，反馈将用于后续更新。

QQ 交流群：1095622706
支持作者：[爱发电](https://afdian.com/a/lbcm233)

## Feedback

If you encounter any issues, please leave a comment or join our QQ group. Include your Minecraft version, mod version, mod loader, and logs whenever possible to help us investigate.

Suggestions are also welcome! Your feedback will help guide improvements in future updates.

QQ group: 1095622706
Support the author: [Afdian](https://afdian.com/a/lbcm233)
