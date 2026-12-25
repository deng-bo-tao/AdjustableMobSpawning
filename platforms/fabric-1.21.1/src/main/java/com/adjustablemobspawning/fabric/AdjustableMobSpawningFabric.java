package com.adjustablemobspawning.fabric;

import com.adjustablemobspawning.SpawnConfig;
import com.adjustablemobspawning.nativebridge.NativeBridge;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class AdjustableMobSpawningFabric implements ModInitializer {
    public static final String MOD_ID = "adjustablemobspawning";
    private static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        SpawnConfig.init(FabricLoader.getInstance().getConfigDir());
        boolean loaded = NativeBridge.init(FabricLoader.getInstance().getConfigDir());
        LOGGER.info("[AdjustableMobSpawning] config={} rustCoreLoaded={} ({})",
                SpawnConfig.getConfigFile(), loaded, NativeBridge.loadError());
    }
}
