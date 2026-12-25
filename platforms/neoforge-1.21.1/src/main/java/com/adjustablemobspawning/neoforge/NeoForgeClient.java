package com.adjustablemobspawning.neoforge;

import com.adjustablemobspawning.client.SpawnConfigScreen;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

/** Registers the config screen with the Mods screen's Config button (NeoForge 21.1). */
final class NeoForgeClient {
    private NeoForgeClient() {
    }

    static void register(ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class,
                (modContainer, parentScreen) -> new SpawnConfigScreen(parentScreen));
    }
}
