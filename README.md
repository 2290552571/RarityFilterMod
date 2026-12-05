# 神化品质筛选 Rarity Filter for Apotheosis

在精致存储（Refined Storage）的网格界面左侧增加一个品质筛选按钮，按神化（Apotheosis）的品质过滤装备、宝石与材料。

## 依赖（必须安装）

| 模组 | 版本 |
|---|---|
| Minecraft | 1.20.1 |
| Forge | 47.x |
| Apotheosis | 7.4.x |
| Placebo | 8.6.x |
| Refined Storage | 1.12.x |

本模组不包含上述模组的任何代码或资源，仅通过公开 API 与运行时兼容层协作。

## 使用

1. 打开任意精致存储网格（方块网格 / 无线终端 / 便携网格 / 合成终端）。
2. 左侧按钮列最下方会多出一个按钮，图标为当前品质对应的神化材料物品。
3. 左键：全部 → 普通 → 罕见 → 稀有 → 史诗 → 神话 → 远古 → 全部
4. Shift + 左键：反向循环
5. 与搜索框、过滤槽、可合成过滤、排序功能叠加生效。

品质列表由神化的数据包动态读取，不写死等级名称。

## 配置

`config/rarityfilter-client.toml`

```toml
[grid]
    # 是否启用网格品质筛选（关闭后本模组完全不介入网格行为）
    enableGridFilter = true
```

## 兼容性说明

- 通过 Mixin 在运行时接驳精致存储的网格过滤链（`GridViewImpl`）与界面初始化（`GridScreen`），
  **不修改、不覆盖任何前置模组的文件**。
- 关闭 `enableGridFilter` 后，Mixin 不做任何改动，行为与原版一致。
- 仅客户端功能，服务端无需安装（`displayTest = IGNORE_ALL_VERSION`）。

## 许可证

MIT，见 `LICENSE`。

## 构建

### 首次构建前准备

编译期依赖不随仓库分发（它们属于各自模组作者的版权物），需要自行放入 `libs/` 目录：

| 文件 | 用途 |
|---|---|
| `Apotheosis-1.20.1-7.4.8.jar` | 品质数据与词缀 API |
| `Placebo-1.20.1-8.6.3.jar` | 神化的前置库（DynamicHolder） |
| `refinedstorage-1.12.4.jar` | 网格界面与过滤链 |
| `rs_integration-1.5.3.jar` | 仅编译期使用，用于适配 Unified Grid 视图 |

以上文件均不参与打包，最终 jar 内不包含任何第三方代码。

### 构建命令

```
gradlew build
```

产物：`build/libs/神化品质筛选 Rarity Filter for Apotheosis-<version>.jar`
