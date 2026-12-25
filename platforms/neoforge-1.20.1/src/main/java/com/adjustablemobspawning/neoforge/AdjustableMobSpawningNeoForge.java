package com.adjustablemobspawning.neoforge;

import com.adjustablemobspawning.SpawnConfig;
import com.adjustablemobspawning.nativebridge.NativeBridge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLPaths;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(AdjustableMobSpawningNeoForge.MOD_ID)
public final class AdjustableMobSpawningNeoForge {
    public static final String MOD_ID = "adjustablemobspawning";
    private static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public AdjustableMobSpawningNeoForge() {
        SpawnConfig.init(FMLPaths.CONFIGDIR.get());
        boolean loaded = NativeBridge.init(FMLPaths.CONFIGDIR.get());
        LOGGER.info("[AdjustableMobSpawning] config={} rustCoreLoaded={} ({})",
                SpawnConfig.getConfigFile(), loaded, NativeBridge.loadError());

        if (FMLEnvironment.dist.isClient()) {
            NeoForgeClient.register();
        }
    }
}
