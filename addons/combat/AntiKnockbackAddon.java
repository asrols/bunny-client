package id.unicorn.addons.combat;

import id.unicorn.UnicornAddon;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

public class AntiKnockbackAddon implements UnicornAddon {

    private static final double HORIZONTAL = 0.0;
    private static final double VERTICAL = 0.0;

    private String status = "Waiting for input";
    private Vec3 lastDeltaMovement = Vec3.ZERO;
    private boolean hadVelocity = false;

    @Override
    public String name() {
        return "Anti Knockback";
    }

    @Override
    public String hudText(Minecraft mc) {
        return status;
    }

    @Override
    public void tick(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (player == null) {
            reset("Waiting for world");
            return;
        }
        if (!player.isAlive() || player.isSpectator()) {
            reset("Player unavailable");
            return;
        }
        if (mc.screen != null) {
            reset("Menu open");
            return;
        }

        Vec3 currentDelta = player.getDeltaMovement();
        if (player.hurtTime > 0 && hadVelocity) {
            double scaledX = currentDelta.x * clampFactor(HORIZONTAL);
            double scaledY = currentDelta.y * clampFactor(VERTICAL);
            double scaledZ = currentDelta.z * clampFactor(HORIZONTAL);
            player.setDeltaMovement(scaledX, scaledY, scaledZ);
            currentDelta = player.getDeltaMovement();
        }

        lastDeltaMovement = currentDelta;
        hadVelocity = true;
        status = String.format("KB H:%.2f V:%.2f (%.2f)", HORIZONTAL, VERTICAL, lastDeltaMovement.lengthSqr());
    }

    private void reset(String nextStatus) {
        status = nextStatus;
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
