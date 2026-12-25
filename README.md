# 可调节的生物刷新 / Adjustable Mob Spawning

<p align="center"><img src="assets/adjustablemobspawning/icon.png" alt="可调节的生物刷新 / Adjustable Mob Spawning 模组肖像" width="180"></p>

**Mod ID：** `adjustablemobspawning`  
**作者：** deng-bo-tao  
**版本：** 1.2.2  
**协议：** MIT  
**创建：** 2026-12-25  
**GitHub：** https://github.com/deng-bo-tao/AdjustableMobSpawning

原创 Minecraft 刷怪调节模组，支持 Minecraft 1.20.1 / 1.21.1 的 Fabric 与 NeoForge。可以调节自然刷怪效率、最大怪物数量、刷新范围，也可以添加或禁用指定的自定义生物；四个版本都支持通过模组菜单进行配置。

> **原创声明：** 本项目由 **deng-bo-tao** 原创开发，不是其他模组的 fork、反编译复制或重新打包移植，也不包含其他模组的代码或资源。完整的中英文声明见 [`ORIGINALITY.md`](ORIGINALITY.md)。

---

## 支持版本与产物

| 平台 | 文件（`release/`） | 测试环境 |
|---|---|---|
| Fabric 1.21.1 | `adjustablemobspawning-fabric-1.21.1-1.2.2.jar` | Fabric Loader 0.16.9；Minecraft 1.21.1 |
| Fabric 1.20.1 | `adjustablemobspawning-fabric-1.20.1-1.2.2.jar` | Fabric Loader 0.16.9；Minecraft 1.20.1 |
| NeoForge 1.21.1 | `adjustablemobspawning-neoforge-1.21.1-1.2.2.jar` | NeoForge 21.1.268；Minecraft 1.21.1 |
| NeoForge 1.20.1 | `adjustablemobspawning-neoforge-1.20.1-1.2.2.jar` | NeoForge 47.1.106（FML 47.2.2）；Minecraft 1.20.1 |

四个 jar 均内置 Windows x64 原生库；其他平台会自动回退到等价 Java 实现（见“实现说明”）。

---

## 功能

| 功能 | 配置项（JSON） | 范围/默认值 | 说明 |
|---|---|---|---|
| 总开关 | `enabled` | `true` | `false` 时所有调节不生效，完全保持原版行为 |
| 刷新效率 | `spawnRate` | 0–5，默认 `1.0` | 把每个区块 tick、每个类别的 1 次自然刷怪尝试变为 N 次。`0` = 禁止自然刷怪；`0.5` = 50% 概率 1 次；`2.0` = 2 次；`1.5` = 1 次 + 50% 概率再 1 次 |
| 最大怪物数量（每名玩家） | `maxMonstersPerPlayer` | 0–10000，默认 `70` | 只针对 `MobCategory.MONSTER`（敌对怪物）：把原版 MONSTER 的基础每区块上限（原版值 70）改成该值。原版 `SpawnState` 计算的上限是 `基础值 × spawnableChunkCount / 289`，而 `spawnableChunkCount` 随在线玩家及玩家附近的区块增加，所以**总上限按玩家数量增长**（约 `maxMonstersPerPlayer × 玩家数`，受区块重叠与加载范围影响）。设为 `70` 即原版怪物上限；设为 `0` 可阻止新的自然怪物生成 |
| 每次刷新生物数量倍率 | `spawnCountMultiplier` | 0–5，默认 `1.00` | **每次自然刷怪选中候选生物后，这一批尝试生成的群体数量倍率**（不是总数上限）。它缩放候选的 `minCount/maxCount` 及单次调用的 `maxSpawnClusterSize`；`1.00` = 原版，`0.50` = 约一半（最少 1 只），`2.00` = 约两倍，`0` = 每次不生成；对全部类别和 `extraMobs` 生效。具体生物自身的群组规则仍可能限制结果 |
| 刷新范围 | `spawnRangeBlocks` | 24–128，默认 `128` | 以玩家为基准的最大水平自然刷怪距离（格）。只缩短原版 128 格范围；最小生成距离仍为原版 24 格 |
| 禁用刷新 | `disabledMobs` | 字符串数组，默认 `[]` | 实体 ID 列表；这些生物会从自然刷怪的候选列表里被移除 |
| 添加自定义生物 | `extraMobs` | 字符串数组，默认 `[]` | 实体 ID 列表；把它们追加到对应 `MobCategory` 的自然刷怪候选列表 |
| 自定义生物权重 | `extraMobWeight` | 1–1000，默认 `10` | 添加到候选列表的**相对权重**，不是生成数量。权重越高，越容易在同类别的候选里被抽中（概率 ≈ 自身权重 ÷ 该类别总权重）；只对 `extraMobs` 生效 |
| 自定义生物群数量 | `extraMobMinCount` / `extraMobMaxCount` | 1–16，默认 `1` / `1` | 抽中某个 `extraMobs` 生物时，这一批群体数量的最小/最大值（实际再乘 `spawnCountMultiplier`，并受单次上限约束）；只对 `extraMobs` 生效，原版生物使用自己的群数量 |

示例：把 `minecraft:zombie` 加入 `disabledMobs` 可禁止自然生成的僵尸；把 `minecraft:blaze` 加入 `extraMobs` 会让烈焰人在其所属 `MONSTER` 类别的自然刷怪候选里出现（仍会经过生物自身的生成位置规则检查）；`minecraft:zombie` 同时出现在两个列表时，以禁用为准。

JSON 文件示例：

```json
{
  "enabled": true,
  "maxMonstersPerPlayer": 70,
  "spawnRate": 1.0,
  "spawnCountMultiplier": 1.0,
  "spawnRangeBlocks": 128,
  "disabledMobs": ["minecraft:creeper"],
  "extraMobs": ["minecraft:blaze"],
  "extraMobWeight": 10,
  "extraMobMinCount": 1,
  "extraMobMaxCount": 2
}
```

文件位置：`config/adjustablemobspawning.json`（游戏目录下）。首次启动会自动生成默认文件。

---

## 模组菜单配置

四个版本都提供同一个使用原版控件的配置界面（标题“可调节的生物刷新”），不需要额外安装配置库：

- **Fabric 1.21.1 / 1.20.1**：安装 **Mod Menu**（以及它所需的 Fabric API）后，在“模组”菜单里找到“可调节的生物刷新”，点击配置按钮。Mod Menu 是可选前置（`recommends`）；没有它时模组照常工作，只是没有菜单入口。
- **NeoForge 1.21.1**：在“模组”界面点击本模组的“配置（Config）”按钮（`IConfigScreenFactory`）。
- **NeoForge 1.20.1**：在“模组”界面点击本模组的“配置（Config）”按钮（`ConfigScreenHandler` 扩展点）。

界面可以修改所有配置项：总开关、最大怪物数量（每名玩家）、刷新效率、每次刷新生物数量倍率、范围、禁用列表、添加列表、权重和群数量范围。列表用逗号分隔的实体 ID 填写，例如 `minecraft:zombie, minecraft:creeper`。保存后写回 `config/adjustablemobspawning.json`。

**每一项都有独立的“默认”（英文为 Default / Def.）按钮**：它只把当前这一项恢复为默认值，不会改动其他修改项；恢复后还需要点“保存并关闭”才写入。界面没有“一次性重置全部”的按钮。

**生效范围说明：** 在单人游戏（集成服务器）中，客户端的配置文件和服务器共用同一目录，保存后下一次刷怪判断立即使用新值，无需重启。在**专用服务器**上，刷怪逻辑读取服务器自己的 `config/adjustablemobspawning.json`；客户端菜单修改的是客户端本地文件，不会自动同步到远程服务器。请直接修改服务器上的配置文件并重启服务器（本版本未实现网络同步/热重载命令）。

界面语言：简体中文、English（`en_us.json` / `zh_cn.json`）。NeoForge 模组列表中的显示名称为“可调节的生物刷新 (Adjustable Mob Spawning)”；Fabric 端在 Mod Menu 中按语言显示中文或英文名称。

---

## 实现说明

### Rust 核心

`rust-core/` 是一个独立的 Rust crate，编译为 Windows x64 cdylib（`adjustable_mob_spawning_core.dll`，约 871 KB），通过 JNI 暴露 4 个入口：

| JNI 方法 | Rust 函数 | 用途 |
|---|---|---|
| `nativeInit()` | `ABI_VERSION = 10000` | 校验原生库 ABI |
| `nativeSpawnAttempts(rate, roll)` | `spawn_attempts` | 根据效率和随机数返回自然刷怪尝试次数（0–100） |
| `nativeScaleSpawnCount(base, multiplier)` | `scale_spawn_count` | 缩放每次刷怪批次的群体数量（min/max、max cluster）；0 返回 0，正倍率至少保留 1 |
| `nativeInRange(distanceSquared, rangeBlocks)` | `in_range` | 判断区块到玩家的距离是否在配置范围内 |

`NativeBridge` 会把 jar 内的 DLL 解压到 `config/adjustablemobspawning/native/adjustable_mob_spawning_core-1.2.2.dll` 并 `System.load`；如果不在 Windows x64、DLL 缺失或加载失败，会自动使用 Java 中的等价镜像逻辑并记录原因。实测日志显示 `rustCoreLoaded=true (loaded)`。

### Java 接入（Mixin）

| Mixin | 目标 | 作用 |
|---|---|---|
| `NaturalSpawnerMixin` | `NaturalSpawner.spawnCategoryForChunk` | `@Redirect` 其内部的 `spawnCategoryForPosition` 调用，按配置的尝试次数重复执行（效率）。不再与 Carpet 在 `spawnForChunk → spawnCategoryForChunk` 上的重定向冲突；注入使用 `require=0` 以便在极端冲突时只跳过该项而不崩服 |
| `NaturalSpawnerMixin` | `NaturalSpawner.mobsAt` | `@Inject(RETURN)` 过滤 `disabledMobs`、追加 `extraMobs` 的 `SpawnerData`（禁用/添加自定义生物） |
| `NaturalSpawnerMixin` | `NaturalSpawner.getRandomSpawnMobAt` / `canSpawnMobAt` | 选中候选后按 `spawnCountMultiplier` 生成缩放后的 `SpawnerData`；`canSpawnMobAt` 放行这些缩放副本，后续生成位置/规则检查仍照常执行（每次刷新数量） |
| `MobCategoryMixin` | `MobCategory.getMaxInstancesPerChunk` | 在 HEAD（priority 2000）为 MONSTER 返回 `maxMonstersPerPlayer`（最大怪物数量，按玩家数缩放）；其他类别不做处理，因此 Carpet 的 mobcap 规则在非 MONSTER 类别上仍可生效 |
| `MobMixin` | `Mob.getMaxSpawnClusterSize` | 按 `spawnCountMultiplier` 缩放单次刷怪调用的总数上限（原版默认 4），让放大的群数量真正生效 |
| `ChunkMapMixin` | `ChunkMap.playerIsCloseEnoughForSpawning` | 范围小于 128 时，把超出范围的“足够近”结果改为 false（范围） |

`extraMobs` 的 `SpawnerData` 按配置快照缓存，确保随机抽取和后面的 `canSpawnMobAt` 成员检查使用同一实例；配置保存后第一次刷怪判断会重建缓存。缩放后的群体 `SpawnerData` 也按配置快照缓存，并通过身份集合在 `canSpawnMobAt` 中识别。

NeoForge 1.20.1 在运行时使用 SRG 方法名，因此该构建带有手写的 `adjustablemobspawning.refmap.json`（映射到 `m_21608_`、`m_183751_`、`m_47029_`、`m_47045_`、`m_220443_`、`m_220429_`、`m_220436_`、`m_5792_`）。Fabric 两个版本使用 Loom 生成的 named→intermediary refmap；NeoForge 1.21.1 运行时即 Mojmap，不需要 refmap。

### 行为边界

- “禁用/添加”作用于 **自然刷怪**（`NaturalSpawner` 的候选和尝试流程），不影响刷怪笼、刷怪蛋、`/summon`、袭击、结构生成等非自然刷怪。
- 刷新范围只支持比原版 128 格小（最小有效范围 24–128）；不会把自然刷怪扩展到 128 格以外。
- 添加的自定义生物会被放进其 `MobCategory` 的候选列表，因而可能出现在本来不会自然生成它的群系/维度；它仍需通过自身 `SpawnPlacements`/碰撞/群系等检查；群系没有该类别候选时也可能生成。
- 刷新效率控制的是尝试次数；每次刷新数量由 `spawnCountMultiplier` 单独控制。效率 > 1 会在同一区块 tick 内多次尝试，可能超过原版单次尝试上限，请按需组合设置。
- 与 Carpet 共存时：效率倍率在内层重定向后与 Carpet 的 `spawnMultipleTimes` 叠加，不再互相取消；`maxMonstersPerPlayer` 在 MONSTER 上限入口优先接管（Carpet 的 `mobcapExponent` 对 MONSTER 不再生效），其他类别的 Carpet 上限规则照常。
- `maxMonstersPerPlayer` 只统计/限制 `MobCategory.MONSTER`（原版定义的敌对怪物），不影响动物、鱼类等类别；它沿用原版 `SpawnState` 的计数方式，因此强制持久化（persistence required）的怪物与原版一样不计入上限。要恢复原版怪物上限请设为 `70`；设为 `0` 则禁止新的自然怪物生成。实际总上限按玩家数量和玩家附近的 `spawnableChunkCount` 增长，多玩家相距很远时接近各自上限之和。
- `spawnCountMultiplier=0` 会让每次刷怪批次的群数量为 0（不会生成自然生物）；`maxMonstersPerPlayer=0` 也会禁止新的自然敌对怪物。`enabled=false` 则是完全保持原版。

---

## 验证记录

- Rust 单元测试：4/4 通过（`cargo test`）。
- JNI harness：`loaded=true`，测试了 attempts、spawn-count scaling、range 边界（输出见 `docs/test-evidence/jni-harness.txt`）。
- 四个专用服务器均使用最终 jar 启动成功（`Done (...)`），四个 Mixin 全部应用，`rustCoreLoaded=true (loaded)`：
  - Fabric 1.20.1、Fabric 1.21.1
  - NeoForge 1.20.1、NeoForge 1.21.1
  - 日志在 `docs/test-evidence/`；摘要与限制见 `docs/测试记录.md`。
- **1.2.2 Carpet 兼容修复：** 旧版在同时安装 Carpet 时，双方都 `@Redirect` 了 `spawnForChunk → spawnCategoryForChunk`，Mixin 冲突跳过后触发 required 注入失败。1.2.2 已将刷新效率重定向移到 `spawnCategoryForChunk → spawnCategoryForPosition`，并把最大怪物数量改为 HEAD 优先接管；四个纯服务端回归通过。完整 Carpet+Connector 客户端环境未能在隔离服复现（Carpet 自身在纯服务端先报自己的 Mixin 错误），请在原整合包内确认修复效果。
- **未完成的部分：** 没有玩家在线时的“刷怪数量/范围”实际对照基准，也没有自动化点击配置界面；验证覆盖了服务端启动、Mixin 应用、Rust 核心加载和 JNI 函数级结果，以及 Rust 单测和代码路径编译。

---

## 从源码构建

### Rust 核心

```powershell
$env:CARGO_TARGET_DIR = 'E:\mc\adjustablemobspawning_target'  # 用 ASCII 路径，避免 MinGW 输出中文路径问题
cargo test
cargo build --release --manifest-path rust-core\Cargo.toml
# 把 target\release\adjustable_mob_spawning_core.dll 复制到
# common\src\main\resources\native\windows-x86_64\adjustable_mob_spawning_core.dll
```

### Fabric 1.21.1 / 1.20.1

每个目录是独立的 Fabric Loom 工程（Loom 1.11.8，Gradle 8.14，官方 Mojang mappings）：

```powershell
cd platforms\fabric-1.21.1   # 或 platforms\fabric-1.20.1
gradle --no-daemon build
# 产物：build\libs\adjustablemobspawning-fabric-<mc>-1.2.2.jar
```

Mod Menu / Fabric API 通过 Maven 作为仅编译期依赖引入，不会打进成品 jar；`fabric.mod.json` 中 Mod Menu 仅为 `recommends`。源码通过 `srcDir` 引用 `common/src/main/java` 和 `common/src/main/resources`。

### NeoForge 1.21.1 / 1.20.1

使用 `tools/build_neoforge.py` 直接 `javac` 编译并打包（与当前机器的 JDK 21、本地 NeoForge 运行库、1.20.1 的 SRG refmap 配套）：

```powershell
python tools\build_neoforge.py 1.21.1
python tools\build_neoforge.py 1.20.1
```

脚本会从 `E:\mc` 下读取 JDK、NeoForge/FML 库、1.20.1/1.21.1 的命名 Minecraft jar 与 Rust DLL；换机器时需要按脚本顶部常量调整路径。成品输出到 `release/`。`platforms/neoforge-1.20.1/src/main/resources/adjustablemobspawning.refmap.json` 是手工维护的 SRG 映射，升级 NeoForge 47.x 时需核对目标方法。

---

## 目录结构

```
adjustablemobspawning/
├─ common/src/main/java/...        共享的配置、Rust 桥、Mixin、配置界面
├─ common/src/main/resources/      assets 语言文件与内置 DLL
├─ rust-core/                      Rust crate（cdylib + rlib）与单元测试
├─ platforms/
│  ├─ fabric-1.21.1/               Fabric Loom 工程
│  ├─ fabric-1.20.1/               Fabric Loom 工程
│  ├─ neoforge-1.21.1/             NeoForge 工程（javac 脚本构建）
│  └─ neoforge-1.20.1/             NeoForge 工程 + SRG refmap
├─ tools/build_neoforge.py         NeoForge 直接构建脚本
├─ release/                        四个最终 jar
├─ docs/                           测试记录、证据日志
├─ ORIGINALITY.md                  原创声明（中英文）
├─ CHANGELOG.md
├─ LICENSE                         MIT
└─ README.md
```

---

## 原创与许可

本项目由 **deng-bo-tao** 原创开发，完整声明见 [`ORIGINALITY.md`](ORIGINALITY.md)。项目以 MIT 协议发布，见 [`LICENSE`](LICENSE)。Minecraft、NeoForge、Fabric、Mod Menu 等属于各自权利人；本项目不是任何其他模组的 fork、反编译复制或重新打包。
