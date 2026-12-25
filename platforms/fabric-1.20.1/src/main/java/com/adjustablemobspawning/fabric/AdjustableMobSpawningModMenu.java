package com.adjustablemobspawning.fabric;

import com.adjustablemobspawning.client.SpawnConfigScreen;
import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

/** Fabric Mod Menu entrypoint: Mods -> Adjustable Mob Spawning -> Configure. */
public final class AdjustableMobSpawningModMenu implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return SpawnConfigScreen::new;
    }
}
