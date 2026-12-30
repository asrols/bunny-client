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
import net.minecraft.world.phys.Vec3;

public final class AnchorTapAddon implements UnicornAddon {

    private static final int DEFAULT_STEP_DELAY_TICKS = 0;
    private static final boolean DEFAULT_SAFE_ANCHOR = false;
    private static final boolean DEFAULT_AIR_REPLACE = false;
    private static final double DEFAULT_RANGE = 4.1;
    private static final boolean DEFAULT_AUTO_SWITCH = true;

    private static volatile AnchorTapAddon instance;

    private int stepDelayTicks = DEFAULT_STEP_DELAY_TICKS;
    private boolean safeAnchor = DEFAULT_SAFE_ANCHOR;
    private boolean airReplace = DEFAULT_AIR_REPLACE;
    private double range = DEFAULT_RANGE;
    private boolean autoSwitch = DEFAULT_AUTO_SWITCH;

    private String statusText = "Aim at an anchor and press Use";
    private boolean wasUseHeld = false;
    private int cooldownTicks = 0;
    private boolean pendingReplace = false;
    private BlockPos lastAnchorPos = null;

    public AnchorTapAddon() {
        instance = this;
    }

    public static AnchorTapAddon getInstance() {
        return instance;
    }

    public void configure(int stepDelayTicks, boolean safeAnchor, boolean airReplace, double range, boolean autoSwitch) {
        this.stepDelayTicks = Math.max(0, stepDelayTicks);
        this.safeAnchor = safeAnchor;
        this.airReplace = airReplace;
        this.range = Math.max(1.0, range);
        this.autoSwitch = autoSwitch;
    }

    @Override
    public String name() {
        return "AnchorTap";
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
            statusText = "Aim at an anchor and press Use";
            return;
        }

        if (cooldownTicks > 0) {
            statusText = "Waiting for step delay";
            return;
        }

        HitResult hit = mc.hitResult;
        if (!(hit instanceof BlockHitResult blockHit) || blockHit.getType() != HitResult.Type.BLOCK) {
            statusText = "No anchor targeted";
            return;
        }

        BlockPos pos = blockHit.getBlockPos();
        if (player.getEyePosition().distanceTo(blockHit.getLocation()) > range) {
            statusText = "Anchor out of range";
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
                pendingReplace = airReplace;
            } else {
                if (safeAnchor) {
                    placeShieldIfPossible(gameMode, player, level, pos);
                }
                executeStep(gameMode, player, blockHit, Items.GLOWSTONE, "Detonating anchor");
                pendingReplace = airReplace;
            }
            cooldownTicks = Math.max(0, stepDelayTicks);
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
                cooldownTicks = Math.max(0, stepDelayTicks);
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
        if (autoSwitch && prevSlot != obsidianSlot) {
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
            statusText = "Missing " + requiredItem.getDescription().getString();
            return;
        }
        if (prevSlot != targetSlot) {
            player.getInventory().setSelectedSlot(targetSlot);
        }
        gameMode.useItemOn(player, InteractionHand.MAIN_HAND, hit);
        player.swing(InteractionHand.MAIN_HAND);
        if (autoSwitch && prevSlot != targetSlot) {
            player.getInventory().setSelectedSlot(prevSlot);
        }
        statusText = actionStatus;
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

    private Vec3 blockCenter(BlockPos pos) {
        return new Vec3(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
    }

    private void resetCycle(String nextStatus) {
        statusText = nextStatus;
        pendingReplace = false;
        cooldownTicks = 0;
    }
}
