package id.unicorn.addons.combat;

import id.unicorn.UnicornAddon;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

public final class CrystalOptimizerAddon implements UnicornAddon {

    private static volatile CrystalOptimizerAddon instance;

    private String statusText = "Ready";
    private boolean wasAttackDown = false;
    private boolean loggedFirstRemoval = false;

    public CrystalOptimizerAddon() {
        instance = this;
    }

    public static CrystalOptimizerAddon getInstance() {
        return instance;
    }

    @Override
    public String name() {
        return "Crystal Optimizer";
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
        Level level = mc.level;

        if (player == null || level == null) {
            statusText = "Waiting for world";
            wasAttackDown = false;
            return;
        }
        if (!player.isAlive() || player.isSpectator() || player.isSleeping()) {
            statusText = "Player unavailable";
            wasAttackDown = false;
            return;
        }
        if (mc.screen != null || mc.getOverlay() != null) {
            statusText = "Menu open";
            wasAttackDown = false;
            return;
        }

        boolean attackDown = mc.options != null && mc.options.keyAttack.isDown();
        boolean justPressed = attackDown && !wasAttackDown;
        wasAttackDown = attackDown;

        if (!justPressed) {
            return;
        }

        HitResult hit = mc.hitResult;
        if (!(hit instanceof EntityHitResult entityHit)) {
            return;
        }

        Entity target = entityHit.getEntity();
        if (target instanceof EndCrystal crystal && crystal.isAlive()) {
            crystal.discard();
            loggedFirstRemoval = true;
            statusText = "Removed crystal #" + crystal.getId();
        }
    }

    public static void onAttacked(Player attacker, Entity target) {
        CrystalOptimizerAddon addon = instance;
        if (addon == null || !(target instanceof EndCrystal crystal) || !crystal.isAlive()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.player != attacker || mc.level == null || crystal.level() != mc.level) {
            return;
        }
        if (mc.gameMode != null && mc.gameMode.getPlayerMode().isCreative()) {
            return;
        }
        crystal.discard();
        addon.loggedFirstRemoval = true;
        addon.statusText = "Ready";
    }

    public boolean hasLoggedFirstRemoval() {
        return loggedFirstRemoval;
    }
}
