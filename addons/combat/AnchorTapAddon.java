package id.unicorn.addons.combat;

import id.unicorn.UnicornAddon;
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
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * UnicornClient AnchorTap addon (ported from AnchorTap.java with all external/decompiled dependencies removed).
 * Charges and detonates a targeted Respawn Anchor on Use press, with optional obsidian shield and auto-switch.
 */
public class AnchorTapAddon implements UnicornAddon {

    private static final int STEP_DELAY_TICKS = 0;
    private static final boolean SAFE_ANCHOR = false;
    private static final boolean AIR_REPLACE = false;
    private static final double RANGE = 4.1;
    private static final boolean AUTO_SWITCH = true;

    private String status = "Aim at an anchor and press Use";
    private boolean wasUseHeld = false;
    private int cooldownTicks = 0;
    private boolean pendingReplace = false;
    private BlockPos lastAnchorPos = null;

    @Override
    public String name() {
        return "AnchorTap";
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
            resetCycle("Waiting for world");
            return;
        }
        if (!player.isAlive() || player.isSpectator() || player.isSleeping()) {
            resetCycle("Anchor interaction suspended");
            return;
        }
        if (mc.screen != null || mc.getOverlay() != null) {
            resetCycle("Anchor interaction suspended");
            return;
        }
        if (!mc.isWindowActive() || mc.mouseHandler == null || !mc.mouseHandler.isMouseGrabbed()) {
            resetCycle("Anchor interaction suspended");
            return;
        }

        if (cooldownTicks > 0) {
            cooldownTicks--;
        }

        boolean useHeld = mc.options != null && mc.options.keyUse.isDown();
        boolean justPressed = useHeld && !wasUseHeld;
        wasUseHeld = useHeld;

        if (!justPressed && !pendingReplace) {
            status = "Aim at an anchor and press Use";
            return;
        }

        if (cooldownTicks > 0) {
            status = "Waiting for step delay";
            return;
        }

        HitResult hit = mc.hitResult;
        if (!(hit instanceof BlockHitResult blockHit) || blockHit.getType() != HitResult.Type.BLOCK) {
            status = "No anchor targeted";
            return;
        }

        BlockPos pos = blockHit.getBlockPos();
        if (player.getEyePosition().distanceTo(blockHit.getLocation()) > RANGE) {
            status = "Anchor out of range";
            return;
        }

        BlockState state = level.getBlockState(pos);
        if (state.is(Blocks.RESPAWN_ANCHOR)) {
            lastAnchorPos = pos;
            int charges = state.hasProperty(RespawnAnchorBlock.CHARGE)
                    ? state.getValue(RespawnAnchorBlock.CHARGE)
                    : 0;

            if (charges <= 0) {
                executeStep(gameMode, player, blockHit, Items.GLOWSTONE, "Charging anchor");
                pendingReplace = AIR_REPLACE;
            } else {
                if (SAFE_ANCHOR) {
                    placeShieldIfPossible(gameMode, player, level, pos);
                }
                executeStep(gameMode, player, blockHit, Items.GLOWSTONE, "Detonating anchor");
                pendingReplace = AIR_REPLACE;
            }
            cooldownTicks = Math.max(0, STEP_DELAY_TICKS);
            return;
        }

        if (pendingReplace && lastAnchorPos != null && state.isAir()) {
            int anchorSlot = findHotbarSlot(player, Items.RESPAWN_ANCHOR);
            if (anchorSlot != -1) {
                BlockHitResult replaceHit = new BlockHitResult(
                        blockHit.getLocation(),
                        Direction.UP,
                        lastAnchorPos,
                        false
                );
                executeStep(gameMode, player, replaceHit, Items.RESPAWN_ANCHOR, "Replacing anchor");
                pendingReplace = false;
                cooldownTicks = Math.max(0, STEP_DELAY_TICKS);
            }
        }
    }

    private void placeShieldIfPossible(MultiPlayerGameMode gameMode, LocalPlayer player, Level level, BlockPos anchorPos) {
        BlockPos shieldPos = anchorPos.relative(player.getDirection().getOpposite());
        if (!level.getBlockState(shieldPos).isAir()) {
            return;
        }
        int obsidianSlot = findHotbarSlot(player, Items.OBSIDIAN);
        if (obsidianSlot == -1) {
            return;
        }
        int prevSlot = player.getInventory().getSelectedSlot();
        if (prevSlot != obsidianSlot) {
            player.getInventory().setSelectedSlot(obsidianSlot);
        }
        BlockHitResult shieldHit = new BlockHitResult(
                blockCenter(shieldPos),
                Direction.UP,
                shieldPos,
                false
        );
        gameMode.useItemOn(player, InteractionHand.MAIN_HAND, shieldHit);
        player.swing(InteractionHand.MAIN_HAND);
        if (AUTO_SWITCH && prevSlot != obsidianSlot) {
            player.getInventory().setSelectedSlot(prevSlot);
        }
    }

    private void executeStep(
            MultiPlayerGameMode gameMode,
            LocalPlayer player,
            BlockHitResult hit,
            Item requiredItem,
            String actionStatus
    ) {
        int prevSlot = player.getInventory().getSelectedSlot();
        int targetSlot = findHotbarSlot(player, requiredItem);
        if (targetSlot == -1) {
            status = "Missing " + requiredItem.getDescription().getString();
            return;
        }
        if (prevSlot != targetSlot) {
            player.getInventory().setSelectedSlot(targetSlot);
        }
        gameMode.useItemOn(player, InteractionHand.MAIN_HAND, hit);
        player.swing(InteractionHand.MAIN_HAND);
        if (AUTO_SWITCH && prevSlot != targetSlot) {
            player.getInventory().setSelectedSlot(prevSlot);
        }
        status = actionStatus;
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

    private net.minecraft.world.phys.Vec3 blockCenter(BlockPos pos) {
        return new net.minecraft.world.phys.Vec3(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
    }

    private void resetCycle(String nextStatus) {
        status = nextStatus;
        pendingReplace = false;
        cooldownTicks = 0;
    }
}
