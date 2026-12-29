import id.unicorn.UnicornAddon;
import net.minecraft.client.Minecraft;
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

public class AnchorTapAddon implements UnicornAddon {

    private static final int DELAY_TICKS = 0;
    private static final boolean SAFE_ANCHOR = false;
    private static final boolean AIR_REPLACE = false;
    private static final double RANGE = 4.1;
    private static final boolean AUTO_SWITCH = true;

    private String status = "Aim at an anchor and press Use";
    private boolean wasUseDown = false;
    private BlockPos activeAnchor = null;
    private int step = 0;
    private int delayCounter = 0;
    private int savedSlot = -1;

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
        LocalPlayer player = mc.player;
        Level level = mc.level;

        if (player == null || level == null) {
            status = "Waiting for world";
            reset(player);
            return;
        }

        if (!player.isAlive() || player.isSpectator()) {
            status = "Player unavailable";
            reset(player);
            return;
        }

        if (mc.screen != null) {
            status = "Menu open";
            reset(player);
            return;
        }

        if (!mc.mouseHandler.isMouseGrabbed()) {
            status = "Mouse not captured";
            reset(player);
            return;
        }

        boolean useDown = mc.options.keyUse.isDown();
        boolean justPressed = useDown && !wasUseDown;
        wasUseDown = useDown;

        if (activeAnchor == null) {
            if (!justPressed) {
                status = "Aim at an anchor and press Use";
                return;
            }
            BlockHitResult hit = getAnchorHit(mc);
            if (hit == null) {
                status = "Target is not an anchor";
                return;
            }
            BlockPos pos = hit.getBlockPos();
            BlockState state = level.getBlockState(pos);
            if (!(state.getBlock() instanceof RespawnAnchorBlock)) {
                status = "Block is not a respawn anchor";
                return;
            }
            if (!isWithinRange(player, pos)) {
                status = "Anchor out of range";
                return;
            }
            activeAnchor = pos;
            step = 0;
            delayCounter = DELAY_TICKS;
            savedSlot = player.getInventory().getSelectedSlot();
            status = "Anchor tap started";
            return;
        }

        if (delayCounter > 0) {
            delayCounter--;
            return;
        }

        if (level.getBlockState(activeAnchor).getBlock() != Blocks.RESPAWN_ANCHOR) {
            status = "Anchor removed";
            finish(player);
            return;
        }

        BlockState state = level.getBlockState(activeAnchor);
        int charge = state.getValue(RespawnAnchorBlock.CHARGE);

        switch (step) {
            case 0 -> {
                if (charge > 0) {
                    step = 2;
                    delayCounter = DELAY_TICKS;
                    status = "Anchor already charged";
                } else {
                    step = 1;
                    delayCounter = DELAY_TICKS;
                    status = "Charging anchor";
                }
            }
            case 1 -> {
                if (charge >= 1) {
                    step = 2;
                    delayCounter = DELAY_TICKS;
                    status = "Anchor charged";
                } else {
                    if (!chargeAnchor(mc, player, activeAnchor)) {
                        status = "No glowstone in hotbar";
                        finish(player);
                        return;
                    }
                    delayCounter = DELAY_TICKS;
                }
            }
            case 2 -> {
                if (SAFE_ANCHOR) {
                    if (!placeShield(mc, player, activeAnchor)) {
                        status = "No obsidian in hotbar";
                    }
                }
                step = 3;
                delayCounter = DELAY_TICKS;
                status = "Detonating anchor";
            }
            case 3 -> {
                BlockHitResult hit = new BlockHitResult(
                        Vec3.atCenterOf(activeAnchor),
                        Direction.UP,
                        activeAnchor,
                        false
                );
                mc.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, hit);
                player.swing(InteractionHand.MAIN_HAND);
                step = 4;
                delayCounter = DELAY_TICKS;
                status = "Anchor detonated";
            }
            case 4 -> {
                if (AIR_REPLACE) {
                    placeShield(mc, player, activeAnchor);
                }
                finish(player);
                status = "Anchor tap complete";
            }
            default -> finish(player);
        }
    }

    private boolean chargeAnchor(Minecraft mc, LocalPlayer player, BlockPos pos) {
        int glowSlot = findItemInHotbar(player, Items.GLOWSTONE);
        if (glowSlot == -1) return false;
        if (AUTO_SWITCH && player.getInventory().getSelectedSlot() != glowSlot) {
            player.getInventory().setSelectedSlot(glowSlot);
        }
        BlockHitResult hit = new BlockHitResult(
                Vec3.atCenterOf(pos),
                Direction.UP,
                pos,
                false
        );
        mc.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, hit);
        player.swing(InteractionHand.MAIN_HAND);
        return true;
    }

    private boolean placeShield(Minecraft mc, LocalPlayer player, BlockPos anchorPos) {
        int obsidianSlot = findItemInHotbar(player, Items.OBSIDIAN);
        if (obsidianSlot == -1) return false;
        if (AUTO_SWITCH && player.getInventory().getSelectedSlot() != obsidianSlot) {
            player.getInventory().setSelectedSlot(obsidianSlot);
        }
        BlockPos shieldPos = anchorPos.above();
        if (mc.level != null && mc.level.getBlockState(shieldPos).isAir()) {
            BlockHitResult hit = new BlockHitResult(
                    Vec3.atCenterOf(shieldPos),
                    Direction.UP,
                    shieldPos,
                    false
            );
            mc.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, hit);
            player.swing(InteractionHand.MAIN_HAND);
            return true;
        }
        return false;
    }

    private BlockHitResult getAnchorHit(Minecraft mc) {
        HitResult hit = mc.hitResult;
        if (!(hit instanceof BlockHitResult blockHit)) return null;
        if (blockHit.getType() != HitResult.Type.BLOCK) return null;
        if (blockHit.getDirection() == Direction.DOWN) return null;
        return blockHit;
    }

    private boolean isWithinRange(LocalPlayer player, BlockPos pos) {
        double distSq = player.getEyePosition().distanceToSqr(Vec3.atCenterOf(pos));
        return distSq <= RANGE * RANGE;
    }

    private int findItemInHotbar(LocalPlayer player, Item item) {
        for (int i = 0; i < 9; i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (!stack.isEmpty() && stack.is(item)) {
                return i;
            }
        }
        return -1;
    }

    private void finish(LocalPlayer player) {
        if (AUTO_SWITCH && savedSlot >= 0 && savedSlot < 9 && player != null) {
            player.getInventory().setSelectedSlot(savedSlot);
        }
        reset(player);
    }

    private void reset(LocalPlayer player) {
        if (AUTO_SWITCH && savedSlot >= 0 && savedSlot < 9 && player != null) {
            player.getInventory().setSelectedSlot(savedSlot);
        }
        activeAnchor = null;
        step = 0;
        delayCounter = 0;
        savedSlot = -1;
    }
}
