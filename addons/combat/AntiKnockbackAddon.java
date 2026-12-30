package id.unicorn.addons.combat;

import id.unicorn.UnicornAddon;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

public final class AntiKnockbackAddon implements UnicornAddon {

    private static final double DEFAULT_HORIZONTAL = 0.0;
    private static final double DEFAULT_VERTICAL = 0.0;

    private static volatile AntiKnockbackAddon instance;

    private double horizontal = DEFAULT_HORIZONTAL;
    private double vertical = DEFAULT_VERTICAL;

    private String statusText = "Waiting for input";
    private Vec3 lastDeltaMovement = Vec3.ZERO;
    private boolean hadVelocity = false;

    public AntiKnockbackAddon() {
        instance = this;
    }

    public static AntiKnockbackAddon getInstance() {
        return instance;
    }

    public void configure(double horizontal, double vertical) {
        this.horizontal = clampFactor(horizontal);
        this.vertical = clampFactor(vertical);
    }

    @Override
    public String name() {
        return "Anti Knockback";
    }

    @Override
    public String hudText(Minecraft mc) {
        return statusText;
    }

    @Override
    public void tick(Minecraft mc) {
        if (mc == null) {
            return;
        }

        LocalPlayer player = mc.player;
        if (player == null) {
            reset("Waiting for world");
            return;
        }
        if (!player.isAlive() || player.isSpectator() || player.isSleeping()) {
            reset("Player unavailable");
            return;
        }
        if (mc.screen != null || mc.getOverlay() != null) {
            reset("Menu open");
            return;
        }

        Vec3 currentDelta = player.getDeltaMovement();
        if (player.hurtTime > 0 && hadVelocity) {
            double scaledX = currentDelta.x * horizontal;
            double scaledY = currentDelta.y * vertical;
            double scaledZ = currentDelta.z * horizontal;
            player.setDeltaMovement(scaledX, scaledY, scaledZ);
            currentDelta = player.getDeltaMovement();
        }

        lastDeltaMovement = currentDelta;
        hadVelocity = true;
        statusText = String.format("KB H:%.2f V:%.2f (%.2f)", horizontal, vertical, lastDeltaMovement.lengthSqr());
    }

    private void reset(String nextStatus) {
        statusText = nextStatus;
        lastDeltaMovement = Vec3.ZERO;
        hadVelocity = false;
    }

    private double clampFactor(double value) {
        if (Double.isNaN(value) || Double.isInfinite(value)) {
            return 0.0;
        }
        return Math.max(0.0, Math.min(1.0, value));
    }
}
