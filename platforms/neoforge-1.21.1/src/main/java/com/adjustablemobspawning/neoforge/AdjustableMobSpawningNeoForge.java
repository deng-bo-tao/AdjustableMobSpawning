package com.adjustablemobspawning.neoforge;

import com.adjustablemobspawning.SpawnConfig;
import com.adjustablemobspawning.nativebridge.NativeBridge;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.loading.FMLPaths;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(AdjustableMobSpawningNeoForge.MOD_ID)
public final class AdjustableMobSpawningNeoForge {
    public static final String MOD_ID = "adjustablemobspawning";
    private static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public AdjustableMobSpawningNeoForge(ModContainer modContainer) {
        SpawnConfig.init(FMLPaths.CONFIGDIR.get());
        boolean loaded = NativeBridge.init(FMLPaths.CONFIGDIR.get());
        LOGGER.info("[AdjustableMobSpawning] config={} rustCoreLoaded={} ({})",
                SpawnConfig.getConfigFile(), loaded, NativeBridge.loadError());

        if (FMLEnvironment.dist.isClient()) {
            NeoForgeClient.register(modContainer);
        }
    }
}
