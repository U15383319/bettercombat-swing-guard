package dev.cosmos.bettercombat.swingguard;

import com.mojang.authlib.GameProfile;
import dev.cosmos.bettercombat.swingguard.api.SwingGuardState;
import dev.cosmos.bettercombat.swingguard.mixin.CreateWorldInvoker;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.world.CreateWorldScreen;
import net.minecraft.client.option.Perspective;
import net.minecraft.client.util.ScreenshotRecorder;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.UUID;

public final class ClientProbe {
    private static final long START = System.nanoTime();
    private static final Path LOG = Path.of("probe.log");
    private static volatile int step, observed, gear;
    private static volatile String failure;
    private static int since, frames;
    private static String screen = "";
    private static boolean guarding, done;
    private static boolean configChecked;

    private static void showBar(boolean enabled) throws ReflectiveOperationException {
        var field = SwingGuardConfig.class.getDeclaredField("showCooldownBar");
        field.setAccessible(true);
        field.setBoolean(SwingGuard.config(), enabled);
    }

    private static synchronized void log(String text) {
        try {
            Files.writeString(LOG, (System.nanoTime() - START) / 1000000 + " " + text + "\n",
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (Exception e) { throw new RuntimeException(e); }
    }

    private static void check(boolean ok, String reason) {
        if (!ok) throw new AssertionError(reason);
    }

    public static void serverTick(ServerPlayerEntity p) {
        if (step < 2 || failure != null) return;
        try {
            if (gear == 0) {
                int x = p.getBlockX(), y = p.getBlockY() + 12, z = p.getBlockZ();
                for (int i = -7; i <= 7; i++) for (int j = -7; j <= 7; j++)
                    p.getWorld().setBlockState(new BlockPos(x + i, y, z + j), Blocks.SMOOTH_STONE.getDefaultState());
                p.requestTeleport(x + 0.5, y + 1, z + 0.5);
                p.addExperience(5);
                p.setStackInHand(Hand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
                gear = 1;
                log("equipped");
            }
            if (step == 5 && gear == 1) {
                p.setStackInHand(Hand.OFF_HAND, new ItemStack(Items.IRON_SWORD));
                gear = 2;
            }
            if (step == 9 && gear == 2) {
                p.setStackInHand(Hand.OFF_HAND, ItemStack.EMPTY);
                gear = 3;
            }
            if (step == 18 && gear == 3) {
                p.setStackInHand(Hand.MAIN_HAND, new ItemStack(Items.STICK));
                gear = 4;
            }
            SwingGuardState state = (SwingGuardState) p;
            boolean active = state.swingGuard$isGuarding();
            if (active && !guarding) {
                int n = observed + 1;
                Hand hand = state.swingGuard$getGuardingHand();
                log("guard " + n + " " + hand + " age=" + p.age + " step=" + step);
                check(hand == (n == 3 ? Hand.OFF_HAND : Hand.MAIN_HAND), "wrong hand " + n);
                if (n == 1 || n == 4) hit(p, state, n == 4);
                if (n == 5) check(step == 17, "unexpected guard during cooldown");
                if (n == 6) check(p.getMainHandStack().isOf(Items.STICK), "missing custom item");
                observed = n;
            }
            guarding = active;
        } catch (Throwable e) {
            e.printStackTrace();
            failure = e.toString();
        }
    }

    private static void hit(ServerPlayerEntity p, SwingGuardState state, boolean axe) {
        GameProfile profile = new GameProfile(UUID.randomUUID(), "Probe");
        PlayerEntity other = new PlayerEntity(p.getWorld(), p.getBlockPos(), 0, profile) {
            public boolean isCreative() { return false; }
            public boolean isSpectator() { return false; }
        };
        double yaw = Math.toRadians(p.getYaw());
        other.setPosition(p.getX() - 2 * Math.sin(yaw), p.getY(), p.getZ() + 2 * Math.cos(yaw));
        if (axe) other.setStackInHand(Hand.MAIN_HAND, new ItemStack(Items.IRON_AXE));
        float hp = p.getHealth();
        int damage = p.getMainHandStack().getDamage();
        p.damage(p.getDamageSources().playerAttack(other), 5.0F);
        int delta = p.getMainHandStack().getDamage() - damage;
        int cooldown = state.swingGuard$getCooldownTicks();
        log("hit axe=" + axe + " hp=" + p.getHealth() + " wear=" + delta + " cooldown=" + cooldown);
        check(hp == p.getHealth() && delta == 6, "frontal block");
        check(axe ? cooldown == 100 && !state.swingGuard$isGuarding() : cooldown == 0, "break");
    }

    private static void scale(MinecraftClient c, int value) {
        if (value == 3 && (c.getWindow().getFramebufferWidth() < 960 || c.getWindow().getFramebufferHeight() < 720)) {
            value = 1;
        }
        c.options.getGuiScale().setValue(value);
        c.onResolutionChanged();
        check(c.getWindow().getScaleFactor() == value, "unexpected UI scale");
    }

    private static void capture(MinecraftClient c, String name, boolean bar) throws Exception {
        try (var img = ScreenshotRecorder.takeScreenshot(c.getFramebuffer())) {
            img.writeTo(Path.of("screenshots", name + ".png"));
            var win = c.getWindow();
            double scale = win.getScaleFactor();
            int left = (win.getScaledWidth() - 48) / 2;
            int y = (int) ((win.getScaledHeight() - 23.5) * scale);
            int filled = 0;
            for (int i = 0; i < 48; i++) {
                int x = (int) ((left + i + 0.5) * scale);
                if ((img.getColor(x, y) & 0xFFFFFF) == 0x5989F6) filled++;
            }
            int cd = ((SwingGuardState) c.player).swingGuard$getCooldownTicks();
            log(name + " age=" + c.player.age + " scale=" + scale + " cd=" + cd + " fill=" + filled
                    + " size=" + img.getWidth() + "x" + img.getHeight());
            int expected = bar ? (int) Math.ceil(48 * cd / 100.0) : 0;
            check(filled == expected && (!bar || cd > 0), "HUD " + name);
        }
    }

    private static void advance(MinecraftClient c) {
        since = c.player == null ? 0 : c.player.age;
        frames = 0;
        step++;
    }

    private static void attack(MinecraftClient c, Runnable action) {
        advance(c);
        log("attack step=" + step + " age=" + c.player.age);
        action.run();
    }

    public static void frame(MinecraftClient c, Runnable action) {
        if (done) return;
        try {
            String ui = c.currentScreen == null ? "game" : c.currentScreen.getClass().getSimpleName();
            if (!screen.equals(ui)) { log(ui); screen = ui; }
            check(failure == null, failure);
            check(System.nanoTime() - START < 240_000_000_000L, "loading timeout");
            if (c.getOverlay() != null) return;
            if (step == 0 && c.currentScreen instanceof TitleScreen) {
                check(Files.isRegularFile(Path.of(".client-smoke")), "not an isolated test directory");
                c.options.pauseOnLostFocus = false;
                advance(c);
                CreateWorldScreen.create(c, c.currentScreen);
            } else if (step == 1 && c.currentScreen instanceof CreateWorldScreen create) {
                advance(c);
                ((CreateWorldInvoker) create).probeCreate();
            }
            if (step < 2 || c.player == null || c.currentScreen != null) return;
            c.player.setYaw(0);
            c.player.setPitch(5);
            int age = c.player.age - since;
            int cd = ((SwingGuardState) c.player).swingGuard$getCooldownTicks();
            check(age < 240, "step timeout, cd=" + cd);
            if (++frames < 2) return;
            switch (step) {
                case 2 -> { if (age >= 90 && gear == 1) {
                    capture(c, "00-ready", false);
                    attack(c, action);
                } }
                case 3 -> { if (age >= 3 && observed == 1) {
                    capture(c, "01-block", false);
                    advance(c);
                } }
                case 4 -> { if (age >= 22) {
                    c.options.setPerspective(Perspective.THIRD_PERSON_FRONT);
                    advance(c);
                } }
                case 5 -> { if (age >= 35 && !c.player.getOffHandStack().isEmpty()) attack(c, action); }
                case 6 -> { if (age >= 3 && observed == 2) {
                    capture(c, "02-dual-main", false);
                    advance(c);
                } }
                case 7 -> { if (age >= 12) attack(c, action); }
                case 8 -> { if (age >= 3 && observed == 3) {
                    capture(c, "03-dual-off", false);
                    c.options.setPerspective(Perspective.FIRST_PERSON);
                    advance(c);
                } }
                case 9 -> { if (age >= 40 && c.player.getOffHandStack().isEmpty()) attack(c, action); }
                case 10 -> { if (cd > 0 && age >= 4) {
                    capture(c, "04-break", true);
                    c.options.hudHidden = true;
                    advance(c);
                } }
                case 11 -> { if (age >= 5) {
                    capture(c, "05-hidden", false);
                    c.options.hudHidden = false;
                    showBar(false);
                    scale(c, 3);
                    advance(c);
                } }
                case 12 -> {
                    if (!configChecked && age >= 4) {
                        check(cd > 0, "missing cooldown while disabled");
                        capture(c, "05-config-off", false);
                        showBar(true);
                        configChecked = true;
                    } else if (configChecked && cd <= 65) {
                        check(cd > 22, "missed cooldown window");
                        attack(c, action);
                    }
                }
                case 13 -> { if (age >= 4) {
                    capture(c, "06-cooldown", true);
                    advance(c);
                } }
                case 14 -> { if (cd <= 22) {
                    capture(c, "07-ending", true);
                    scale(c, 2);
                    advance(c);
                } }
                case 15 -> { if (cd == 0) advance(c); }
                case 16 -> { if (age >= 5) {
                    capture(c, "08-clear", false);
                    check(observed == 4, "guard count");
                    attack(c, action);
                } }
                case 17 -> { if (age >= 20 && observed == 5) {
                    c.options.setPerspective(Perspective.THIRD_PERSON_BACK);
                    advance(c);
                } }
                case 18 -> { if (age >= 40 && c.player.getMainHandStack().isOf(Items.STICK)) attack(c, action); }
                case 19 -> { if (age >= 2 && observed == 6) {
                    capture(c, "09-custom", false);
                    log("PASS");
                    done = true;
                    c.scheduleStop();
                } }
            }
        } catch (Throwable e) {
            done = true;
            e.printStackTrace();
            log("FAIL step=" + step + " " + e);
            c.scheduleStop();
        }
    }
}
