package dev.cosmos.bettercombat.swingguard.network;

import dev.cosmos.bettercombat.swingguard.SwingGuard;
import dev.cosmos.bettercombat.swingguard.api.SwingGuardState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.util.Identifier;

public record GuardCooldownPayload(int remainingTicks, int durationTicks) {
    public static final Identifier ID = new Identifier(SwingGuard.MOD_ID, "guard_cooldown_state");

    public static GuardCooldownPayload read(PacketByteBuf buffer) {
        return new GuardCooldownPayload(buffer.readVarInt(), buffer.readVarInt());
    }

    public void write(PacketByteBuf buffer) {
        buffer.writeVarInt(remainingTicks);
        buffer.writeVarInt(durationTicks);
    }

    public void applyTo(PlayerEntity player) {
        ((SwingGuardState) player).swingGuard$setCooldown(remainingTicks, durationTicks);
    }
}
