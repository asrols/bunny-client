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
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

public class AnchorMacroAddon implements UnicornAddon {

    private static final int CHARGE_DELAY_MS = 0;
    private static final int SWITCH_DELAY_MS = 0;
    private static final int TOTEM_SLOT = 8;
    private static final boolean AUTO_EXPLODE = false;

    private String status = "Hold Use on an anchor";
    private long lastActionMs = 0L;
    private BlockPos lastAnchorPos = null;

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

        if (player == null || level == null) {
            status = "Waiting for world";
            reset();
            return;
        }

        if (!player.isAlive() || player.isSpectator()) {
            status = "Player unavailable";
            reset();
            return;
        }

        if (mc.screen != null) {
            status = "Menu open";
            reset();
            return;
        }

        if (!mc.mouseHandler.isMouseGrabbed()) {
            status = "Mouse not captured";
            reset();
            return;
        }

        if (!mc.options.keyUse.isDown()) {
            status = "Hold Use on an anchor";
            reset();
            return;
        }

        BlockHitResult hit = getAnchorHit(mc);
        if (hit == null) {
            status = "Target is not an anchor";
            reset();
            return;
        }

        BlockPos pos = hit.getBlockPos();
        BlockState state = level.getBlockState(pos);

        if (!(state.getBlock() instanceof RespawnAnchorBlock)) {
            status = "Block is not a respawn anchor";
            reset();
            return;
        }

        int charge = state.getValue(RespawnAnchorBlock.CHARGE);
        boolean charged = charge > 0;

        if (!charged) {
            handleCharge(mc, player, pos, hit);
        } else {
            handleCharged(mc, player, pos);
        }
    }

    private void handleCharge(Minecraft mc, LocalPlayer player, BlockPos pos, BlockHitResult hit) {
        if (lastAnchorPos == null || !lastAnchorPos.equals(pos)) {
            lastAnchorPos = pos;
            lastActionMs = 0L;
        }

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

        if (player.getInventory().selected != glowSlot) {
            player.getInventory().selected = glowSlot;
            lastActionMs = now;
            status = "Switching to glowstone";
            return;
        }

        mc.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, hit);
        player.swing(InteractionHand.MAIN_HAND);
        lastActionMs = now;
        status = "Charging anchor";
    }

    private void handleCharged(Minecraft mc, LocalPlayer player, BlockPos pos) {
        if (lastAnchorPos == null || !lastAnchorPos.equals(pos)) {
            lastAnchorPos = pos;
            lastActionMs = 0L;
        }

        long now = System.currentTimeMillis();
        if (now - lastActionMs < SWITCH_DELAY_MS) {
            status = "Anchor charged";
            return;
        }

        if (AUTO_EXPLODE) {
            int glowSlot = findItemInHotbar(player, Items.GLOWSTONE);
            if (glowSlot != -1) {
                if (player.getInventory().selected != glowSlot) {
                    player.getInventory().selected = glowSlot;
                    lastActionMs = now;
                    status = "Switching to glowstone";
                    return;
                }
                BlockHitResult hit = getAnchorHit(mc);
                if (hit != null) {
                    mc.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, hit);
                    player.swing(InteractionHand.MAIN_HAND);
                    lastActionMs = now;
                    status = "Detonating anchor";
                    return;
                }
            }
        }

        int totemSlot = Math.max(0, Math.min(8, TOTEM_SLOT - 1));
        if (player.getInventory().selected != totemSlot) {
            player.getInventory().selected = totemSlot;
            lastActionMs = now;
            status = "Switching to totem slot";
        } else {
            status = "Anchor ready";
        }
    }

    private BlockHitResult getAnchorHit(Minecraft mc) {
        HitResult hit = mc.hitResult;
        if (!(hit instanceof BlockHitResult blockHit)) return null;
        if (blockHit.getType() != HitResult.Type.BLOCK) return null;
        if (blockHit.getDirection() == Direction.DOWN) return null;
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

    private void reset() {
        lastActionMs = 0L;
        lastAnchorPos = null;
    }
}
