package dev.cosmos.bettercombat.swingguard.fabric;

import dev.cosmos.bettercombat.swingguard.SwingGuard;
import dev.cosmos.bettercombat.swingguard.network.GuardCooldownPayload;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;

public final class SwingGuardFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        PayloadTypeRegistry.playS2C().register(GuardCooldownPayload.ID, GuardCooldownPayload.CODEC);
        SwingGuard.init(FabricLoader.getInstance().getConfigDir(), (player, payload) -> {
            if (ServerPlayNetworking.canSend(player, GuardCooldownPayload.ID)) {
                ServerPlayNetworking.send(player, payload);
            }
        });
    }
}

