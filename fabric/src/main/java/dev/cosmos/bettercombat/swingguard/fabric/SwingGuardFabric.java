package dev.cosmos.bettercombat.swingguard.fabric;

import dev.cosmos.bettercombat.swingguard.SwingGuard;
import dev.cosmos.bettercombat.swingguard.network.GuardCooldownPayload;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.PacketByteBuf;

public final class SwingGuardFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        SwingGuard.init(FabricLoader.getInstance().getConfigDir(), (player, payload) -> {
            if (ServerPlayNetworking.canSend(player, GuardCooldownPayload.ID)) {
                PacketByteBuf buffer = PacketByteBufs.create();
                payload.write(buffer);
                ServerPlayNetworking.send(player, GuardCooldownPayload.ID, buffer);
            }
        });
    }
}

