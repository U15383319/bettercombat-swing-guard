package dev.cosmos.bettercombat.swingguard.neoforge;

import dev.cosmos.bettercombat.swingguard.SwingGuard;
import dev.cosmos.bettercombat.swingguard.network.GuardCooldownPayload;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

@Mod(SwingGuard.MOD_ID)
public final class SwingGuardNeoForge {
    public SwingGuardNeoForge(IEventBus modBus) {
        modBus.addListener(this::registerPayload);
        SwingGuard.init(FMLPaths.CONFIGDIR.get(), (player, payload) -> {
            if (NetworkRegistry.hasChannel(player.networkHandler, GuardCooldownPayload.ID.id())) {
                PacketDistributor.sendToPlayer(player, payload);
            }
        });
    }

    private void registerPayload(RegisterPayloadHandlersEvent event) {
        event.registrar("1").optional().playToClient(GuardCooldownPayload.ID, GuardCooldownPayload.CODEC,
                (payload, context) -> payload.applyTo(context.player()));
    }
}
