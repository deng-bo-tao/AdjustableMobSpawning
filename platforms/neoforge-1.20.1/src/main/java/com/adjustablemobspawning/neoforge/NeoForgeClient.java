package com.adjustablemobspawning.neoforge;

import com.adjustablemobspawning.client.SpawnConfigScreen;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.fml.ModLoadingContext;

/** Registers a config screen for the Mods screen on NeoForge 47.1.x (Minecraft 1.20.1). */
final class NeoForgeClient {
    private NeoForgeClient() {
    }

    static void register() {
        ModLoadingContext.get().registerExtensionPoint(
                ConfigScreenHandler.ConfigScreenFactory.class,
                () -> new ConfigScreenHandler.ConfigScreenFactory(
                        (minecraft, parentScreen) -> new SpawnConfigScreen(parentScreen)));
    }
}
