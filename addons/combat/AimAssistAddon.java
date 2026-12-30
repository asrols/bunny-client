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
import net.minecraft.world.phys.Vec3;

public class AimAssistAddon implements UnicornAddon {

    private static final double RANGE = 4.5;
    private static final double FOV_DEGREES = 60.0;
    private static final float SPEED = 0.35f;
    private static final boolean WEAPONS_ONLY = true;
    private static final boolean VERTICAL = true;
    private static final double SMOOTHING = 0.15;

    private LivingEntity target = null;
    private String status = "Waiting for input";
    private float smoothYaw = 0f;
    private float smoothPitch = 0f;
    private boolean smoothInit = false;
    private long lastTickMs = 0L;
    private double currentSpeed = SPEED;
    private int targetSwitchCooldown = 0;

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
        LocalPlayer player = mc.player;
        Level level = mc.level;

        if (player == null || level == null) {
            resetState("Waiting for world");
            return;
        }

        if (!player.isAlive() || player.isSpectator()) {
            resetState("Player unavailable");
            return;
        }

        if (mc.screen != null) {
            resetState("Menu open");
            return;
        }

        if (mc.mouseHandler == null || !mc.mouseHandler.isMouseGrabbed()) {
            resetState("Mouse not captured");
            return;
        }

        if (WEAPONS_ONLY && !hasWeapon(player)) {
            resetState("Waiting for weapon");
            return;
        }

        if (player.isUsingItem()) {
            resetState("Using item");
            return;
        }

        if (targetSwitchCooldown > 0) {
            targetSwitchCooldown--;
        }

        LivingEntity newTarget = findTarget(player, level);

        if (newTarget != target) {
            if (target != null && newTarget != null) {
                targetSwitchCooldown = 5;
            }
            target = newTarget;
            smoothInit = false;
        }

        if (target == null) {
            resetState("No target");
            return;
        }

        if (targetSwitchCooldown > 0) {
            status = "Switching target";
            return;
        }

        long now = System.nanoTime() / 1_000_000L;
        if (lastTickMs == 0L) {
            lastTickMs = now;
        }
        long deltaMs = Math.max(1L, now - lastTickMs);
        lastTickMs = now;

        aimTowards(player, target, deltaMs);
        status = "Locking: " + target.getName().getString();
    }

    private void resetState(String nextStatus) {
        status = nextStatus;
        target = null;
        smoothInit = false;
        lastTickMs = 0L;
        currentSpeed = SPEED;
    }

    private boolean hasWeapon(LocalPlayer player) {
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

    private LivingEntity findTarget(LocalPlayer player, Level level) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();

        List<LivingEntity> candidates = level.getEntitiesOfClass(
                LivingEntity.class,
                player.getBoundingBox().inflate(RANGE),
                e -> e != player
                        && e.isAlive()
                        && !e.isSpectator()
                        && e instanceof Player
        );

        LivingEntity best = null;
        double bestScore = Double.MAX_VALUE;

        for (LivingEntity e : candidates) {
            Vec3 targetEye = e.getEyePosition();
            double dist = eye.distanceTo(targetEye);
            if (dist > RANGE) {
                continue;
            }

            Vec3 toTarget = targetEye.subtract(eye).normalize();
            double dot = look.dot(toTarget);
            double angle = Math.toDegrees(Math.acos(Math.max(-1.0, Math.min(1.0, dot))));
            if (angle > FOV_DEGREES / 2.0) {
                continue;
            }

            double score = dist * 0.7 + angle * 0.3;
            if (score < bestScore) {
                bestScore = score;
                best = e;
            }
        }

        return best;
    }

    private void aimTowards(LocalPlayer player, LivingEntity target, long deltaMs) {
        Vec3 eye = player.getEyePosition();
        Vec3 targetPos = target.getEyePosition();

        double dx = targetPos.x - eye.x;
        double dy = targetPos.y - eye.y;
        double dz = targetPos.z - eye.z;

        double distXZ = Math.sqrt(dx * dx + dz * dz);
        float targetYaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
        float targetPitch = (float) Math.toDegrees(-Math.atan2(dy, distXZ));

        float currentYaw = player.getYRot();
        float currentPitch = player.getXRot();

        if (!smoothInit) {
            smoothYaw = currentYaw;
            smoothPitch = currentPitch;
            smoothInit = true;
        }

        float yawDiff = wrapDegrees(targetYaw - currentYaw);
        float pitchDiff = targetPitch - currentPitch;

        double distFactor = 1.0 - (Math.min(distXZ, RANGE) / RANGE) * 0.35;
        double desiredSpeed = SPEED * distFactor;
        currentSpeed += (desiredSpeed - currentSpeed) * SMOOTHING;

        float maxStep = (float) (currentSpeed * (deltaMs / 16.666));
        maxStep = Math.max(0.05f, Math.min(maxStep, 15.0f));

        float yawStep = Math.max(-maxStep, Math.min(maxStep, yawDiff));
        float pitchStep = VERTICAL
                ? Math.max(-maxStep, Math.min(maxStep, pitchDiff))
                : 0f;

        float newYaw = currentYaw + yawStep;
        float newPitch = currentPitch + pitchStep;

        newPitch = Math.max(-90.0f, Math.min(90.0f, newPitch));

        smoothYaw = newYaw;
        smoothPitch = newPitch;

        player.setYRot(newYaw);
        player.setXRot(newPitch);
        player.yRotO = newYaw;
        player.xRotO = newPitch;
    }

    private float wrapDegrees(float degrees) {
        degrees %= 360.0f;
        if (degrees >= 180.0f) {
            degrees -= 360.0f;
        }
        if (degrees < -180.0f) {
            degrees += 360.0f;
        }
        return degrees;
    }
}
