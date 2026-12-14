package dev.cosmos.bettercombat.swingguard.logic;

import dev.cosmos.bettercombat.swingguard.api.SwingGuardState;
import net.bettercombat.api.AttackHand;
import net.bettercombat.api.CombatFlags;
import net.bettercombat.logic.AnimatedHand;
import net.bettercombat.logic.PlayerAttackHelper;
import net.bettercombat.network.Packets;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.math.MathHelper;

public final class GuardController {
    private static final int MAX_GUARD_TICKS = 200;
    private static final float LENGTH_TOLERANCE_TICKS = 2.0F;
    private static final float COOLDOWN_TOLERANCE = 0.20F;

    private GuardController() {
    }

    public static void acceptAttackAnimation(ServerPlayerEntity player, Packets.AttackAnimation packet) {
        SwingGuardState state = (SwingGuardState) player;

        if (Packets.AttackAnimation.StopSymbol.equals(packet.animationName())) {
            state.swingGuard$end();
            return;
        }

        if (!player.isAlive()
                || player.isSpectator()
                || CombatFlags.isAttackDisabled(player)
                || state.swingGuard$getCooldownTicks() > 0) {
            state.swingGuard$end();
            return;
        }

        float serverLength = PlayerAttackHelper.getAttackCooldownTicksCapped(player);
        if (!Float.isFinite(serverLength) || serverLength <= 0.0F) {
            state.swingGuard$end();
            return;
        }

        float allowedLengthDifference = Math.max(LENGTH_TOLERANCE_TICKS, serverLength * 0.35F);
        if (!Float.isFinite(packet.length())
                || Math.abs(packet.length() - serverLength) > allowedLengthDifference) {
            state.swingGuard$end();
            return;
        }

        AttackHand attack = matchAttack(player, packet);
        if (attack == null) {
            state.swingGuard$end();
            return;
        }

        float minimumCooldown = (float) Math.max(0.0D, 1.0D - attack.upswingRate() - COOLDOWN_TOLERANCE);
        if (player.getAttackCooldownProgress(0.5F) < minimumCooldown) {
            state.swingGuard$end();
            return;
        }

        int durationTicks = MathHelper.clamp(Math.round(serverLength), 1, MAX_GUARD_TICKS);
        state.swingGuard$begin(
                durationTicks,
                attack.isOffHand() ? Hand.OFF_HAND : Hand.MAIN_HAND,
                attack.itemStack(),
                player.getWorld().getTime()
        );
    }

    private static AttackHand matchAttack(ServerPlayerEntity player, Packets.AttackAnimation packet) {
        // The combo index arrives later with the hit request. Walk one filtered combo for this hand.
        int first = packet.animatedHand().isOffHand() ? 1 : 0;
        int step = PlayerAttackHelper.isDualWielding(player) ? 2 : 1;
        for (int index = 0, total = 1; index < total; index++) {
            AttackHand candidate = PlayerAttackHelper.getCurrentAttack(player, first + index * step);
            if (candidate == null || candidate.itemStack().isEmpty()
                    || AnimatedHand.from(candidate.isOffHand(), candidate.attributes().isTwoHanded()) != packet.animatedHand()) {
                return null;
            }

            // Better Combat sends the effective rate as a float, even when two rates round to the same tick.
            if (candidate.attack().animation().equals(packet.animationName())
                    && (float) candidate.upswingRate() == packet.upswing()) {
                return candidate;
            }
            total = candidate.combo().total();
        }
        return null;
    }
}
