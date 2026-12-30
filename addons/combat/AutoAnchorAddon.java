package id.unicorn.addons.combat;

import id.unicorn.UnicornAddon;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * UnicornClient AutoAnchor addon (ported from AutoAnchor.java with all external/decompiled dependencies removed).
 * Places, charges, and detonates respawn anchors near eligible targets with basic safety and range checks.
 */
public class AutoAnchorAddon implements UnicornAddon {

    private static final double RANGE = 4.5;
    private static final int DELAY_TICKS = 0;
    private static final boolean AUTO_SWITCH = true;
    private static final boolean SAFE_ANCHOR = true;
    private static final boolean SHIELD_OBSIDIAN = false;
    private static final boolean TARGET_PLAYERS = true;
    private static final boolean TARGET_MOBS = false;
    private static final double TARGET_RANGE = 8.0;
    private static final boolean PAUSE_USING_ITEM = true;

    private String status = "Waiting for a target";
    private int tickCooldown = 0;
    private BlockPos activeAnchor = null;

    @Override
    public String name() {
        return "AutoAnchor";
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
        MultiPlayerGameMode gameMode = mc.gameMode;

        if (player == null || level == null || gameMode == null) {
            status = "Waiting for a world";
            activeAnchor = null;
            return;
        }
        if (!player.isAlive() || player.isSpectator() || player.isSleeping()) {
            status = "Paused: player unavailable";
            activeAnchor = null;
            return;
        }
        if (mc.screen != null || mc.getOverlay() != null) {
            status = "Paused: menu open";
            return;
        }
        if (!mc.isWindowActive() || mc.mouseHandler == null || !mc.mouseHandler.isMouseGrabbed()) {
            status = "Paused: mouse not captured";
            return;
        }
        if (PAUSE_USING_ITEM && player.isUsingItem()) {
            status = "Paused while using an item";
            return;
        }
        if (player.isShiftKeyDown()) {
            status = "Paused while sneaking";
            return;
        }

        if (tickCooldown > 0) {
            tickCooldown--;
            return;
        }

        net.minecraft.world.entity.LivingEntity target = findTarget(player, level);
        if (target == null) {
            status = "Waiting for a target";
            activeAnchor = null;
            return;
        }

        BlockPos anchorPos = findBestAnchorPos(player, level, target);
        if (anchorPos == null) {
            status = "No valid anchor spot";
            return;
        }

        BlockState state = level.getBlockState(anchorPos);
        if (!state.is(Blocks.RESPAWN_ANCHOR)) {
            if (placeItemAt(gameMode, player, anchorPos, Items.RESPAWN_ANCHOR)) {
                activeAnchor = anchorPos;
                tickCooldown = Math.max(0, DELAY_TICKS);
                status = "Placed anchor at " + anchorPos.toShortString();
            } else {
                status = "Missing respawn anchor in hotbar";
            }
            return;
        }

        int charges = state.hasProperty(RespawnAnchorBlock.CHARGE)
                ? state.getValue(RespawnAnchorBlock.CHARGE)
                : 0;

        if (charges <= 0) {
            if (useItemOnBlock(gameMode, player, anchorPos, Items.GLOWSTONE)) {
                tickCooldown = Math.max(0, DELAY_TICKS);
                status = "Charging anchor";
            } else {
                status = "Missing glowstone in hotbar";
            }
            return;
        }

        if (SAFE_ANCHOR) {
            placeShieldIfNeeded(gameMode, player, level, anchorPos);
        }

        if (useItemOnBlock(gameMode, player, anchorPos, Items.GLOWSTONE)) {
            tickCooldown = Math.max(0, DELAY_TICKS);
            activeAnchor = null;
            status = "Detonated anchor";
        } else {
            status = "Missing glowstone in hotbar";
        }
    }

    private net.minecraft.world.entity.LivingEntity findTarget(LocalPlayer player, Level level) {
        AABB box = player.getBoundingBox().inflate(TARGET_RANGE);
        List<net.minecraft.world.entity.LivingEntity> candidates = level.getEntitiesOfClass(
                net.minecraft.world.entity.LivingEntity.class,
                box,
                e -> {
                    if (e == player || !e.isAlive() || e.isSpectator() || e.isRemoved()) {
                        return false;
                    }
                    if (e instanceof Player) {
                        return TARGET_PLAYERS;
                    }
                    return TARGET_MOBS && e instanceof net.minecraft.world.entity.monster.Enemy;
                }
        );

        return candidates.stream()
                .min(Comparator.comparingDouble(player::distanceToSqr))
                .orElse(null);
    }

    private BlockPos findBestAnchorPos(LocalPlayer player, Level level, net.minecraft.world.entity.LivingEntity target) {
        BlockPos base = target.blockPosition();
        BlockPos[] candidates = new BlockPos[] {
                base.north(), base.south(), base.east(), base.west(), base.above(2)
        };

        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;
        Vec3 eye = player.getEyePosition();

        for (BlockPos pos : candidates) {
            double dist = eye.distanceTo(Vec3.atCenterOf(pos));
            if (dist > RANGE) {
                continue;
            }
            BlockState state = level.getBlockState(pos);
            if (state.is(Blocks.RESPAWN_ANCHOR) || state.canBeReplaced()) {
                if (dist < bestDist) {
                    bestDist = dist;
                    best = pos;
                }
            }
        }
        return best;
    }

    private void placeShieldIfNeeded(MultiPlayerGameMode gameMode, LocalPlayer player, Level level, BlockPos anchorPos) {
        BlockPos shieldPos = anchorPos.relative(player.getDirection().getOpposite());
        if (!level.getBlockState(shieldPos).canBeReplaced()) {
            return;
        }
        Item shieldItem = SHIELD_OBSIDIAN ? Items.OBSIDIAN : Items.GLOWSTONE;
        placeItemAt(gameMode, player, shieldPos, shieldItem);
    }

    private boolean placeItemAt(MultiPlayerGameMode gameMode, LocalPlayer player, BlockPos pos, Item item) {
        return useItemOnBlock(gameMode, player, pos, item);
    }

    private boolean useItemOnBlock(MultiPlayerGameMode gameMode, LocalPlayer player, BlockPos pos, Item item) {
        int slot = findHotbarSlot(player, item);
        if (slot == -1) {
            return false;
        }
        int prevSlot = player.getInventory().getSelectedSlot();
        if (prevSlot != slot) {
            player.getInventory().setSelectedSlot(slot);
        }
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        gameMode.useItemOn(player, InteractionHand.MAIN_HAND, hit);
        player.swing(InteractionHand.MAIN_HAND);
        if (AUTO_SWITCH && prevSlot != slot) {
            player.getInventory().setSelectedSlot(prevSlot);
        }
        return true;
    }

    private int findHotbarSlot(LocalPlayer player, Item item) {
        for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (!stack.isEmpty() && stack.is(item)) {
                return slot;
            }
        }
        return -1;
    }
}
