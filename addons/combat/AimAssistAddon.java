package id.unicorn.addons.combat;

import id.unicorn.UnicornAddon;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * UnicornClient Aim Assist addon (ported from AimAssist.java with all external/decompiled dependencies removed).
 * Gently eases crosshair yaw/pitch toward eligible players within range and FOV while keeping native input safe.
 */
public class AimAssistAddon implements UnicornAddon {

    private static final double RANGE = 4.0;
    private static final double FOV_DEGREES = 60.0;
    private static final double SPEED_DEG_PER_SEC = 60.0;
    private static final boolean WEAPONS_ONLY = true;
    private static final boolean VERTICAL = true;
    private static final double SMOOTHING = 0.18;
    private static final int SWITCH_COOLDOWN_TICKS = 5;

    private LivingEntity currentTarget = null;
    private String status = "Waiting for input";
    private long lastFrameMs = 0L;
    private double currentSpeedDegPerSec = SPEED_DEG_PER_SEC;
    private int switchCooldownTicks = 0;

    @Override
    public String name() {
        return "Aim Assist";
    }

    @Override
    public String hudText(Minecraft mc) {
        return status;
    }

    @Override
    public void tick(Minecraft mc) {
        if (mc == null) {
            return;
        }

        LocalPlayer player = mc.player;
        Level level = mc.level;

        String pauseReason = getPauseReason(mc, player, level);
        if (pauseReason != null) {
            resetState(pauseReason);
            return;
        }

        if (switchCooldownTicks > 0) {
            switchCooldownTicks--;
        }

        LivingEntity candidate = findBestTarget(player, level);
        if (candidate != currentTarget) {
            if (currentTarget != null && candidate != null) {
                switchCooldownTicks = SWITCH_COOLDOWN_TICKS;
            }
            currentTarget = candidate;
            currentSpeedDegPerSec = SPEED_DEG_PER_SEC;
        }

        if (currentTarget == null) {
            resetState("No eligible target");
            return;
        }

        if (switchCooldownTicks > 0) {
            status = "Switching target";
            return;
        }

        long nowMs = System.nanoTime() / 1_000_000L;
        if (lastFrameMs == 0L) {
            lastFrameMs = nowMs;
        }
        double deltaSec = Math.max(0.001, Math.min(0.1, (nowMs - lastFrameMs) / 1000.0));
        lastFrameMs = nowMs;

        applyAimAssist(player, currentTarget, deltaSec);
        status = "Assisting: " + currentTarget.getName().getString();
    }

    private String getPauseReason(Minecraft mc, LocalPlayer player, Level level) {
        if (player == null || level == null || mc.gameMode == null) {
            return "Waiting for world";
        }
        if (!player.isAlive() || player.isSpectator() || player.isSleeping()) {
            return "Paused: player unavailable";
        }
        if (mc.screen != null || mc.getOverlay() != null) {
            return "Paused: menu open";
        }
        if (!mc.isWindowActive() || mc.mouseHandler == null || !mc.mouseHandler.isMouseGrabbed()) {
            return "Paused: mouse not captured";
        }
        if (mc.getCameraEntity() != player) {
            return "Paused: camera is on another entity";
        }
        if (player.isUsingItem() || (mc.options != null && mc.options.keyUse.isDown())) {
            return "Paused: using an item";
        }
        if (WEAPONS_ONLY && !hasMeleeWeapon(player)) {
            return "Waiting for a melee weapon";
        }
        return null;
    }

    private boolean hasMeleeWeapon(LocalPlayer player) {
        ItemStack stack = player.getMainHandItem();
        if (stack.isEmpty()) {
            return false;
        }
        var item = stack.getItem();
        return item instanceof AxeItem
                || item instanceof TridentItem
                || item instanceof MaceItem
                || stack.is(ItemTags.SWORDS);
    }

    private LivingEntity findBestTarget(LocalPlayer player, Level level) {
        Vec3 eyePos = player.getEyePosition();
        Vec3 lookVec = player.getLookAngle().normalize();
        double halfFov = FOV_DEGREES * 0.5;

        AABB searchBox = player.getBoundingBox().inflate(RANGE);
        List<Player> players = level.getEntitiesOfClass(
                Player.class,
                searchBox,
                p -> p != player && p.isAlive() && !p.isSpectator() && !p.isRemoved()
        );

        Player best = null;
        double bestScore = Double.MAX_VALUE;

        for (Player candidate : players) {
            AABB box = candidate.getBoundingBox();
            Vec3 aimPoint = new Vec3(
                    candidate.getX(),
                    box.minY + candidate.getBbHeight() * 0.72,
                    candidate.getZ()
            );

            double distance = eyePos.distanceTo(aimPoint);
            if (distance > RANGE || distance <= 1.0e-4) {
                continue;
            }

            Vec3 toTarget = aimPoint.subtract(eyePos).normalize();
            double dot = Math.max(-1.0, Math.min(1.0, lookVec.dot(toTarget)));
            double angleDeg = Math.toDegrees(Math.acos(dot));
            if (angleDeg > halfFov) {
                continue;
            }

            double score = distance * 0.65 + angleDeg * 0.35;
            if (score < bestScore) {
                bestScore = score;
                best = candidate;
            }
        }

        return best;
    }

    private void applyAimAssist(LocalPlayer player, LivingEntity target, double deltaSec) {
        Vec3 eyePos = player.getEyePosition();
        AABB box = target.getBoundingBox();
        Vec3 aimPoint = new Vec3(
                target.getX(),
                box.minY + target.getBbHeight() * 0.72,
                target.getZ()
        );

        double dx = aimPoint.x - eyePos.x;
        double dy = aimPoint.y - eyePos.y;
        double dz = aimPoint.z - eyePos.z;
        double horizontalDist = Math.sqrt(dx * dx + dz * dz);
        if (horizontalDist <= 1.0e-5) {
            return;
        }

        float desiredYaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
        float desiredPitch = (float) Math.toDegrees(-Math.atan2(dy, horizontalDist));

        float currentYaw = player.getYRot();
        float currentPitch = player.getXRot();

        float yawDelta = wrapDegrees(desiredYaw - currentYaw);
        float pitchDelta = desiredPitch - currentPitch;

        double distanceFactor = 1.0 - Math.min(1.0, horizontalDist / Math.max(0.1, RANGE)) * 0.3;
        double targetSpeed = SPEED_DEG_PER_SEC * distanceFactor;
        currentSpeedDegPerSec += (targetSpeed - currentSpeedDegPerSec) * SMOOTHING;

        float maxStep = (float) Math.max(0.05, Math.min(18.0, currentSpeedDegPerSec * deltaSec));

        float yawStep = Math.max(-maxStep, Math.min(maxStep, yawDelta));
        float pitchStep = VERTICAL
                ? Math.max(-maxStep, Math.min(maxStep, pitchDelta))
                : 0.0f;

        float newYaw = currentYaw + yawStep;
        float newPitch = Math.max(-90.0f, Math.min(90.0f, currentPitch + pitchStep));

        player.setYRot(newYaw);
        player.setXRot(newPitch);
        player.yRotO = newYaw;
        player.xRotO = newPitch;
    }

    private float wrapDegrees(float deg) {
        float wrapped = deg % 360.0f;
        if (wrapped >= 180.0f) {
            wrapped -= 360.0f;
        }
        if (wrapped < -180.0f) {
            wrapped += 360.0f;
        }
        return wrapped;
    }

    private void resetState(String nextStatus) {
        status = nextStatus;
        currentTarget = null;
        lastFrameMs = 0L;
        currentSpeedDegPerSec = SPEED_DEG_PER_SEC;
    }
}
