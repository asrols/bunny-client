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
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

public class AnchorMacroAddon implements UnicornAddon {

    private static final int SWITCH_DELAY_MS = 0;
    private static final int CHARGE_DELAY_MS = 0;
    private static final int TOTEM_SLOT = 8;
    private static final boolean AUTO_EXPLODE = false;
    private static final boolean SPAM = true;

    private String status = "Hold Use on an anchor";
    private long lastActionMs = 0L;
    private BlockPos lastAnchorPos = null;
    private boolean wasUseDown = false;
    private int savedSlot = -1;

    @Override
    public String name() {
        return "Anchor Macro";
    }

    @Override
    public String hudText(Minecraft mc) {
        return status;
    }

    @Override
    public void tick(Minecraft mc) {
        LocalPlayer player = mc.player;
        Level level = mc.level;
        MultiPlayerGameMode gameMode = mc.gameMode;

        if (player == null || level == null || gameMode == null) {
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

        if (mc.mouseHandler == null || !mc.mouseHandler.isMouseGrabbed()) {
            status = "Mouse not captured";
            reset(player);
            return;
        }

        boolean useDown = mc.options != null && mc.options.keyUse.isDown();
        boolean justPressed = useDown && !wasUseDown;
        wasUseDown = useDown;

        if (!SPAM && !justPressed) {
            status = "Hold Use on an anchor";
            return;
        }

        if (!useDown) {
            status = "Hold Use on an anchor";
            reset(player);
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

        if (lastAnchorPos == null || !lastAnchorPos.equals(pos)) {
            lastAnchorPos = pos;
            lastActionMs = 0L;
            if (savedSlot < 0) {
                savedSlot = player.getInventory().getSelectedSlot();
            }
        }

        int charge = state.getValue(RespawnAnchorBlock.CHARGE);
        boolean charged = charge > 0;

        if (!charged) {
            handleCharge(gameMode, player, hit);
        } else {
            handleCharged(gameMode, player, hit);
        }
    }

    private void handleCharge(MultiPlayerGameMode gameMode, LocalPlayer player, BlockHitResult hit) {
        long now = System.currentTimeMillis();
        if (now - lastActionMs < CHARGE_DELAY_MS) {
            status = "Charging...";
            return;
        }

        int glowSlot = findItemInHotbar(player, Items.GLOWSTONE);
        if (glowSlot == -1) {
            status = "No glowstone in hotbar";
            return;
        }

        if (player.getInventory().getSelectedSlot() != glowSlot) {
            player.getInventory().setSelectedSlot(glowSlot);
            lastActionMs = now;
            status = "Switching to glowstone";
            return;
        }

        gameMode.useItemOn(player, InteractionHand.MAIN_HAND, hit);
        player.swing(InteractionHand.MAIN_HAND);
        lastActionMs = now;
        status = "Charging anchor";
    }

    private void handleCharged(MultiPlayerGameMode gameMode, LocalPlayer player, BlockHitResult hit) {
        long now = System.currentTimeMillis();
        if (now - lastActionMs < SWITCH_DELAY_MS) {
            status = "Anchor charged";
            return;
        }

        if (AUTO_EXPLODE) {
            int glowSlot = findItemInHotbar(player, Items.GLOWSTONE);
            if (glowSlot != -1) {
                if (player.getInventory().getSelectedSlot() != glowSlot) {
                    player.getInventory().setSelectedSlot(glowSlot);
                    lastActionMs = now;
                    status = "Switching to glowstone";
                    return;
                }
                gameMode.useItemOn(player, InteractionHand.MAIN_HAND, hit);
                player.swing(InteractionHand.MAIN_HAND);
                lastActionMs = now;
                status = "Detonating anchor";
                return;
            }
        }

        int totemSlot = Math.max(0, Math.min(8, TOTEM_SLOT - 1));
        if (player.getInventory().getSelectedSlot() != totemSlot) {
            player.getInventory().setSelectedSlot(totemSlot);
            lastActionMs = now;
            status = "Switching to totem slot";
        } else {
            status = "Anchor ready";
        }
    }

    private BlockHitResult getAnchorHit(Minecraft mc) {
        HitResult hit = mc.hitResult;
        if (!(hit instanceof BlockHitResult blockHit)) {
            return null;
        }
        if (blockHit.getType() != HitResult.Type.BLOCK) {
            return null;
        }
        if (blockHit.getDirection() == Direction.DOWN) {
            return null;
        }
        return blockHit;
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

    private void reset(LocalPlayer player) {
        if (savedSlot >= 0 && savedSlot < 9 && player != null) {
            player.getInventory().setSelectedSlot(savedSlot);
        }
        lastActionMs = 0L;
        lastAnchorPos = null;
        savedSlot = -1;
    }
}
