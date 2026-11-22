package dev.cosmos.bettercombat.swingguard.forge;

import dev.cosmos.bettercombat.swingguard.GuardCooldownHud;
import dev.cosmos.bettercombat.swingguard.SwingGuard;
import dev.cosmos.bettercombat.swingguard.network.GuardCooldownPayload;
import net.bettercombat.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = SwingGuard.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class SwingGuardForgeClient {
    private SwingGuardForgeClient() {
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(SwingGuardForgeClient::registerClientHooks);
    }

    private static void registerClientHooks() {
        ClientPlayNetworking.registerGlobalReceiver(GuardCooldownPayload.ID, (client, handler, buffer, responseSender) -> {
            GuardCooldownPayload payload = GuardCooldownPayload.read(buffer);
            client.execute(() -> {
                if (client.getNetworkHandler() == handler && client.player != null) {
                    payload.applyTo(client.player);
                }
            });
        });
        MinecraftForge.EVENT_BUS.addListener(SwingGuardForgeClient::onRenderHud);
    }

    private static void onRenderHud(RenderGameOverlayEvent.Post event) {
        if (event.getType() == RenderGameOverlayEvent.ElementType.ALL) {
            GuardCooldownHud.render(event.getMatrixStack());
        }
    }
}
