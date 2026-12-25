# Changelog

## 1.2.2 — 2026-12-25

- **Fixed a crash when Carpet is installed** (`@Redirect conflict` / `InjectionError` in `NaturalSpawnerMixin`). Carpet redirects the same `spawnForChunk → spawnCategoryForChunk` call to implement its spawn-tries multiplier; two competing redirectors on that call site caused Mixin to skip ours and fail the required-injection check.
- Spawn-rate multiplier now redirects the inner `spawnCategoryForChunk → spawnCategoryForPosition` call, so it no longer competes with Carpet; Carpet's spawn tries and our `spawnRate` compose. The redirect is also `require = 0` as a last-resort guard against future redirect conflicts.
- Maximum-monster override now applies at `MobCategory.getMaxInstancesPerChunk` HEAD with priority 2000, so it still takes effect when Carpet's own HEAD mixin is present. Non-MONSTER categories are left alone for Carpet's mobcap rules.
- Updated the NeoForge 1.20.1 SRG refmap for the nested redirect target; rebuilt and re-tested all four platform jars.

## 1.2.1 — 2026-12-25

- Added the author-provided **mod portrait** as the mod icon: shown in Fabric Mod Menu / NeoForge mods screen, bundled as `icon.png` in all four jars, and shown at the top of the README and originality statement.
- Updated mod descriptions on all loaders to reflect the current settings (spawn efficiency, mobs per spawn batch, maximum monsters, spawn range, custom mob lists); removed outdated “mob cap” wording.
- Rebuilt the four platform jars and re-ran the dedicated-server smoke tests.

## 1.2.0 — 2026-12-25

- **Clarified and corrected spawn-count control:** the old `mobCapMultiplier` (which only scaled the vanilla per-chunk cap) is replaced by `spawnCountMultiplier` (0–5, default 1.00), a true **mobs-per-spawn-batch multiplier**. It scales each selected candidate's group size (`minCount`/`maxCount`) and `Mob.getMaxSpawnClusterSize()` so a natural spawn batch actually produces more/fewer mobs. `maxMonstersPerPlayer` continues to control the separate per-player monster cap.
- **Per-item default buttons:** every configurable row now has its own “默认 / Default” button that resets only that item; the global “Reset defaults” button was removed. Changes are written by “Save & Close”.
- Label changes: “Mob count cap multiplier” became “Mobs per spawn batch multiplier”; updated Chinese/English translations and README, including explanations of weight, min group size and max group size.
- Old config files containing `mobCapMultiplier` are accepted; the key is ignored and `spawnCountMultiplier` defaults to 1.00.

## 1.1.0 — 2026-12-25

- Added `maxMonstersPerPlayer` (integer, 0–10000, default 70) for `MobCategory.MONSTER`. It replaces the vanilla per-player base monster cap while keeping the vanilla player-scaled cap formula (`base × spawnableChunkCount / 289`), so the total monster limit grows with the number of online players. `mobCapMultiplier` still scales all categories afterwards.
- The mod-menu screen, JSON config, en_us/zh_cn translations and documentation include the new setting.
- First public GitHub release: source plus four jars — Fabric 1.21.1, Fabric 1.20.1, NeoForge 1.21.1, NeoForge 1.20.1.
- Re-verified all four builds on dedicated servers: server reached `Done`, all three mixins applied and the native core loaded.

## 1.0.0 — 2026-12-25

- Initial release of **可调节的生物刷新 / Adjustable Mob Spawning**, an original mod for Minecraft 1.20.1 and 1.21.1 on Fabric and NeoForge.
- Native decision core (cdylib + JNI): spawn attempt multiplier, mob cap scaling and spawn range test; Java fallback for other platforms.
- Mixin hooks into `NaturalSpawner`, `MobCategory` and `ChunkMap` for natural-spawn rate, cap, range and mob candidate lists.
- Configurable `disabledMobs` list and `extraMobs` list (weight and min/max group size).
- Built-in mod-menu configuration screens: Fabric Mod Menu entrypoint, NeoForge 21.1 `IConfigScreenFactory`, NeoForge 47.1 `ConfigScreenHandler` extension point; bilingual en_us/zh_cn UI.
- Four artifacts: Fabric 1.20.1/1.21.1 and NeoForge 1.20.1/1.21.1.
