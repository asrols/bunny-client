package id.unicorn.addons.combat;

import id.unicorn.BooleanSetting;
import id.unicorn.Category;
import id.unicorn.Module;
import id.unicorn.NumberSetting;
import id.unicorn.UnicornLog;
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

public final class AimAssistAddon extends Module {

    private static AimAssistAddon instance;

    private final NumberSetting rangeSetting;
    private final NumberSetting fovSetting;
    private final NumberSetting speedSetting;
    private final BooleanSetting weaponsOnlySetting;
    private final BooleanSetting verticalSetting;

    private LivingEntity currentTarget = null;
    private String statusText = "Waiting for input";
    private String rejectionReason = "";
    private String lastLoggedStatus = "";
    private long lastLogTimeMs = 0L;
    private long lastFrameTimeMs = 0L;
    private double smoothedSpeedDegPerSec = 60.0;
    private int switchCooldownTicks = 0;

    public AimAssistAddon() {
        super("Aim Assist", Category.COMBAT, null);
        describe("Gently pulls your aim toward targets while you're aiming.");

        this.rangeSetting = addSetting(new NumberSetting("Range", 4.0, 3.0, 6.0, 0.1));
        this.fovSetting = addSetting(new NumberSetting("FOV", 60.0, 10.0, 180.0, 5.0));
        this.speedSetting = addSetting(new NumberSetting("Speed", 60.0, 10.0, 180.0, 5.0));
        this.weaponsOnlySetting = addSetting(new BooleanSetting("Weapons Only", true));
        this.verticalSetting = addSetting(new BooleanSetting("Vertical", true));

        instance = this;
    }

    public static AimAssistAddon getInstance() {
        return instance;
    }

    @Override
    public void onEnable() {
        resetState("Waiting for input");
        lastLoggedStatus = "";
        UnicornLog.info(
                "AimAssist enabled; range=" + rangeSetting.get()
                        + ", FOV=" + fovSetting.get()
                        + ", speed=" + speedSetting.get()
                        + ", weapons=" + weaponsOnlySetting.get()
                        + ", vertical=" + verticalSetting.get()
        );
    }

    @Override
    public void onDisable() {
        resetState("Waiting for input");
    }

    @Override
    public String getStatus() {
        return statusText + rejectionReason;
    }

    @Override
    public void onTick() {
        Minecraft client = Minecraft.getInstance();
        LocalPlayer player = client.player;
        Level level = client.level;

        String pauseReason = evaluatePauseReason(client, player, level);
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
                switchCooldownTicks = 5;
            }
            currentTarget = candidate;
            smoothedSpeedDegPerSec = speedSetting.get();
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
        if (addon == null || !addon.isEnabled() || !addon.isInGame()) {
            return;
        }
        Minecraft client = Minecraft.getInstance();
        LocalPlayer self = client.player;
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
        Minecraft client = Minecraft.getInstance();
        if (addon != null && player == client.player) {
            addon.resetState("Waiting for input");
        }
    }

    private String evaluatePauseReason(Minecraft client, LocalPlayer player, Level level) {
        if (!isInGame() || player == null || level == null || client.gameMode == null) {
            return "Waiting for world";
        }
        if (!player.isAlive() || player.isSpectator() || player.isSleeping()) {
            return "Paused: player unavailable";
        }
        if (client.screen != null || client.getOverlay() != null) {
            return "Paused: menu open";
        }
        if (!client.isWindowActive() || client.mouseHandler == null || !client.mouseHandler.isMouseGrabbed()) {
            return "Paused: mouse not captured";
        }
        if (client.getCameraEntity() != player) {
            return "Paused: camera is on another entity";
        }
        if (player.isUsingItem() || (client.options != null && client.options.keyUse.isDown())) {
            return "Paused: using an item";
        }
        if (weaponsOnlySetting.get() && !hasMeleeWeapon(player)) {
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
        double maxRange = rangeSetting.get();
        double halfFov = fovSetting.get() * 0.5;
        Vec3 eyePos = player.getEyePosition();
        Vec3 lookVec = player.getLookAngle().normalize();

        AABB searchBox = player.getBoundingBox().inflate(maxRange);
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
            if (distance > maxRange || distance <= 1.0e-4) {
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
        double maxRange = rangeSetting.get();
        double halfFov = fovSetting.get() * 0.5;
        Vec3 eyePos = player.getEyePosition();
        Vec3 lookVec = player.getLookAngle().normalize();

        List<Player> players = level.getEntitiesOfClass(
                Player.class,
                player.getBoundingBox().inflate(maxRange * 1.5),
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
        if (nearestDist > maxRange) {
            return String.format(" (nearest %.1fm > %.1fm)", nearestDist, maxRange);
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

        double maxRange = Math.max(0.5, rangeSetting.get());
        double distFactor = 1.0 - Math.min(1.0, horizontalDist / maxRange) * 0.3;
        double targetSpeed = speedSetting.get() * distFactor;
        smoothedSpeedDegPerSec += (targetSpeed - smoothedSpeedDegPerSec) * 0.18;

        float maxStep = (float) Math.max(0.05, Math.min(18.0, smoothedSpeedDegPerSec * deltaSec));
        float yawStep = Math.max(-maxStep, Math.min(maxStep, yawDelta));
        float pitchStep = verticalSetting.get()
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
        smoothedSpeedDegPerSec = speedSetting.get();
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
        UnicornLog.info("AimAssist: " + combined);
    }
}
