package dev.cosmos.bettercombat.swingguard.forge;

import dev.cosmos.bettercombat.swingguard.SwingGuard;
import dev.cosmos.bettercombat.swingguard.network.GuardCooldownPayload;
import net.bettercombat.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.bettercombat.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.PacketByteBuf;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLPaths;

@Mod(SwingGuard.MOD_ID)
public final class SwingGuardForge {
    public SwingGuardForge() {
        SwingGuard.init(FMLPaths.CONFIGDIR.get(), (player, payload) -> {
            if (ServerPlayNetworking.canSend(player, GuardCooldownPayload.ID)) {
                PacketByteBuf buffer = PacketByteBufs.create();
                payload.write(buffer);
                ServerPlayNetworking.send(player, GuardCooldownPayload.ID, buffer);
            }
        });
    }
}

