package dev.cosmos.bettercombat.swingguard.network;

import dev.cosmos.bettercombat.swingguard.SwingGuard;
import dev.cosmos.bettercombat.swingguard.api.SwingGuardState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record GuardCooldownPayload(int remainingTicks, int durationTicks) implements CustomPayload {
    public static final Id<GuardCooldownPayload> ID = new Id<>(Identifier.of(SwingGuard.MOD_ID, "guard_cooldown_state"));
    public static final PacketCodec<RegistryByteBuf, GuardCooldownPayload> CODEC = PacketCodec.tuple(
            PacketCodecs.VAR_INT, GuardCooldownPayload::remainingTicks,
            PacketCodecs.VAR_INT, GuardCooldownPayload::durationTicks,
            GuardCooldownPayload::new);

    @Override
    public Id<GuardCooldownPayload> getId() {
        return ID;
    }

    public void applyTo(PlayerEntity player) {
        ((SwingGuardState) player).swingGuard$setCooldown(remainingTicks, durationTicks);
    }
}
