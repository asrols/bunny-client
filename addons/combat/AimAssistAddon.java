package id.unicorn.addons.combat;

import id.unicorn.UnicornAddon;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class AimAssistAddon implements UnicornAddon {

    private static final double DEFAULT_RANGE = 4.0;
    private static final double DEFAULT_FOV = 60.0;
    private static final double DEFAULT_SPEED_DEG_PER_SEC = 60.0;
    private static final boolean DEFAULT_WEAPONS_ONLY = true;
    private static final boolean DEFAULT_VERTICAL = true;
    private static final double SMOOTHING = 0.18;
    private static final int SWITCH_COOLDOWN_TICKS = 5;

    private static volatile AimAssistAddon instance;

    private double range = DEFAULT_RANGE;
    private double fov = DEFAULT_FOV;
    private double speedDegPerSec = DEFAULT_SPEED_DEG_PER_SEC;
    private boolean weaponsOnly = DEFAULT_WEAPONS_ONLY;
    private boolean vertical = DEFAULT_VERTICAL;

    private LivingEntity currentTarget = null;
    private String statusText = "Waiting for input";
    private String rejectionReason = "";
    private String lastLoggedStatus = "";
    private long lastLogTimeMs = 0L;
    private long lastFrameTimeMs = 0L;
    private double smoothedSpeedDegPerSec = DEFAULT_SPEED_DEG_PER_SEC;
    private int switchCooldownTicks = 0;

    public AimAssistAddon() {
        instance = this;
    }

    public static AimAssistAddon getInstance() {
        return instance;
    }

    public void configure(double range, double fov, double speedDegPerSec, boolean weaponsOnly, boolean vertical) {
        this.range = Math.max(0.5, range);
        this.fov = Math.max(1.0, Math.min(360.0, fov));
        this.speedDegPerSec = Math.max(1.0, speedDegPerSec);
        this.weaponsOnly = weaponsOnly;
        this.vertical = vertical;
        this.smoothedSpeedDegPerSec = this.speedDegPerSec;
        this.statusText = "Settings changed";
        this.rejectionReason = "";
        logStatusIfChanged();
    }

    @Override
    public String name() {
        return "Aim Assist";
    }

    @Override
    public String hudText(Minecraft mc) {
        return statusText + rejectionReason;
    }

    @Override
    public void tick(Minecraft mc) {
        if (mc == null) {
            return;
        }

        LocalPlayer player = mc.player;
        Level level = mc.level;

        String pauseReason = evaluatePauseReason(mc, player, level);
        if (pauseReason != null) {
            resetState(pauseReason);
            logStatusIfChanged();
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
            smoothedSpeedDegPerSec = speedDegPerSec;
        }

        if (currentTarget == null) {
            rejectionReason = computeNearestRejection(player, level);
            statusText = "No eligible target";
            lastFrameTimeMs = 0L;
            logStatusIfChanged();
            return;
        }

        rejectionReason = "";

        if (switchCooldownTicks > 0) {
            statusText = "Switching target";
            logStatusIfChanged();
            return;
        }

        long nowMs = System.nanoTime() / 1_000_000L;
        if (lastFrameTimeMs == 0L) {
            lastFrameTimeMs = nowMs;
        }
        double deltaSec = Math.max(0.001, Math.min(0.1, (nowMs - lastFrameTimeMs) / 1000.0));
        lastFrameTimeMs = nowMs;

        applyAimCorrection(player, currentTarget, deltaSec);
        statusText = "Assisting: " + currentTarget.getName().getString();
        logStatusIfChanged();
    }

    public static void onNativeAttack(Player attacker, Entity target) {
        AimAssistAddon addon = instance;
        if (addon == null) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc == null) {
            return;
        }
        LocalPlayer self = mc.player;
        if (self == null || attacker != self || !(target instanceof LivingEntity living)) {
            return;
        }
        if (living.isAlive() && !living.isSpectator() && living.level() == self.level()) {
            addon.currentTarget = living;
            addon.switchCooldownTicks = 0;
        }
    }

    public static void onPositionCorrection(LocalPlayer player) {
        AimAssistAddon addon = instance;
        if (addon == null) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && player == mc.player) {
            addon.resetState("Waiting for input");
        }
    }

    private String evaluatePauseReason(Minecraft mc, LocalPlayer player, Level level) {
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
        if (weaponsOnly && !hasMeleeWeapon(player)) {
            return "Waiting for a melee weapon";
        }
        return null;
    }

    private boolean hasMeleeWeapon(LocalPlayer player) {
        ItemStack held = player.getMainHandItem();
        if (held.isEmpty()) {
            return false;
        }
        var item = held.getItem();
        return held.is(ItemTags.SWORDS)
                || held.is(ItemTags.AXES)
                || item instanceof AxeItem
                || item instanceof MaceItem
                || item instanceof TridentItem
                || item == Items.TRIDENT;
    }

    private LivingEntity findBestTarget(LocalPlayer player, Level level) {
        double halfFov = fov * 0.5;
        Vec3 eyePos = player.getEyePosition();
        Vec3 lookVec = player.getLookAngle().normalize();

        AABB searchBox = player.getBoundingBox().inflate(range);
        List<Player> candidates = level.getEntitiesOfClass(
                Player.class,
                searchBox,
                p -> p != player && p.isAlive() && !p.isSpectator() && !p.isRemoved() && p.level() == level
        );

        Player best = null;
        double bestScore = Double.MAX_VALUE;

        for (Player candidate : candidates) {
            Vec3 aimPoint = getTargetAimPoint(candidate);
            double distance = eyePos.distanceTo(aimPoint);
            if (distance > range || distance <= 1.0e-4) {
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

    private String computeNearestRejection(LocalPlayer player, Level level) {
        double halfFov = fov * 0.5;
        Vec3 eyePos = player.getEyePosition();
        Vec3 lookVec = player.getLookAngle().normalize();

        List<Player> players = level.getEntitiesOfClass(
                Player.class,
                player.getBoundingBox().inflate(range * 1.5),
                p -> p != player && p.isAlive() && !p.isSpectator() && !p.isRemoved()
        );

        if (players.isEmpty()) {
            return " (no player nearby)";
        }

        Player nearest = null;
        double nearestDist = Double.MAX_VALUE;
        for (Player p : players) {
            double d = eyePos.distanceTo(getTargetAimPoint(p));
            if (d < nearestDist) {
                nearestDist = d;
                nearest = p;
            }
        }

        if (nearest == null) {
            return "";
        }
        if (nearestDist > range) {
            return String.format(" (nearest %.1fm > %.1fm)", nearestDist, range);
        }

        Vec3 toTarget = getTargetAimPoint(nearest).subtract(eyePos).normalize();
        double angleDeg = Math.toDegrees(Math.acos(Math.max(-1.0, Math.min(1.0, lookVec.dot(toTarget)))));
        if (angleDeg > halfFov) {
            return String.format(" (outside FOV %.0f deg)", angleDeg);
        }
        return "";
    }

    private Vec3 getTargetAimPoint(LivingEntity target) {
        AABB box = target.getBoundingBox();
        return new Vec3(
                target.getX(),
                box.minY + target.getBbHeight() * 0.72,
                target.getZ()
        );
    }

    private void applyAimCorrection(LocalPlayer player, LivingEntity target, double deltaSec) {
        Vec3 eyePos = player.getEyePosition();
        Vec3 aimPoint = getTargetAimPoint(target);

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

        double distFactor = 1.0 - Math.min(1.0, horizontalDist / Math.max(0.5, range)) * 0.3;
        double targetSpeed = speedDegPerSec * distFactor;
        smoothedSpeedDegPerSec += (targetSpeed - smoothedSpeedDegPerSec) * SMOOTHING;

        float maxStep = (float) Math.max(0.05, Math.min(18.0, smoothedSpeedDegPerSec * deltaSec));
        float yawStep = Math.max(-maxStep, Math.min(maxStep, yawDelta));
        float pitchStep = vertical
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
        statusText = nextStatus;
        rejectionReason = "";
        currentTarget = null;
        lastFrameTimeMs = 0L;
        smoothedSpeedDegPerSec = speedDegPerSec;
        switchCooldownTicks = 0;
    }

    private void logStatusIfChanged() {
        String combined = statusText + rejectionReason;
        long nowMs = System.nanoTime() / 1_000_000L;
        if (combined.equals(lastLoggedStatus) || (nowMs - lastLogTimeMs) < 1000L) {
            return;
        }
        lastLogTimeMs = nowMs;
        lastLoggedStatus = combined;
    }
}
