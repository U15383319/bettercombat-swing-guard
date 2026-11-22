package dev.cosmos.bettercombat.swingguard.fabric;

import dev.cosmos.bettercombat.swingguard.network.GuardCooldownPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public final class SwingGuardFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(GuardCooldownPayload.ID,
                (payload, context) -> payload.applyTo(context.player()));
    }
}
