package dev.cosmos.bettercombat.swingguard.fabric;

import dev.cosmos.bettercombat.swingguard.GuardCooldownHud;
import dev.cosmos.bettercombat.swingguard.network.GuardCooldownPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;

public final class SwingGuardFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(GuardCooldownPayload.ID, (client, handler, buffer, responseSender) -> {
            GuardCooldownPayload payload = GuardCooldownPayload.read(buffer);
            client.execute(() -> {
                if (client.getNetworkHandler() == handler && client.player != null) {
                    payload.applyTo(client.player);
                }
            });
        });
        HudRenderCallback.EVENT.register((context, tickDelta) -> GuardCooldownHud.render(context));
    }
}
