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

public final class AnchorMacroAddon implements UnicornAddon {

    private static final long DEFAULT_SWITCH_DELAY_MS = 0L;
    private static final long DEFAULT_CHARGE_DELAY_MS = 0L;
    private static final int DEFAULT_TOTEM_SLOT_1_TO_9 = 1;
    private static final boolean DEFAULT_AUTO_EXPLODE = false;
    private static final boolean DEFAULT_SPAM = true;

    private static volatile AnchorMacroAddon instance;

    private long switchDelayMs = DEFAULT_SWITCH_DELAY_MS;
    private long chargeDelayMs = DEFAULT_CHARGE_DELAY_MS;
    private int totemSlotOneToNine = DEFAULT_TOTEM_SLOT_1_TO_9;
    private boolean autoExplode = DEFAULT_AUTO_EXPLODE;
    private boolean spam = DEFAULT_SPAM;

    private String statusText = "Hold Use on an anchor";
    private long lastActionMs = 0L;
    private BlockPos activeAnchorPos = null;
    private boolean wasUseHeld = false;
    private int savedHotbarSlot = -1;

    public AnchorMacroAddon() {
        instance = this;
    }

    public static AnchorMacroAddon getInstance() {
        return instance;
    }

    public void configure(long switchDelayMs, long chargeDelayMs, int totemSlotOneToNine, boolean autoExplode, boolean spam) {
        this.switchDelayMs = Math.max(0L, switchDelayMs);
        this.chargeDelayMs = Math.max(0L, chargeDelayMs);
        this.totemSlotOneToNine = Math.max(1, Math.min(9, totemSlotOneToNine));
        this.autoExplode = autoExplode;
        this.spam = spam;
    }

    @Override
    public String name() {
        return "Anchor Macro";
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
            resetSlotAndState(player, "Waiting for world");
            return;
        }
        if (!player.isAlive() || player.isSpectator() || player.isSleeping()) {
            resetSlotAndState(player, "Anchor interaction suspended");
            return;
        }
        if (mc.screen != null || mc.getOverlay() != null) {
            resetSlotAndState(player, "Anchor interaction suspended");
            return;
        }
        if (!mc.isWindowActive() || mc.mouseHandler == null || !mc.mouseHandler.isMouseGrabbed()) {
            resetSlotAndState(player, "Anchor interaction suspended");
            return;
        }
        if (player.isUsingItem()) {
            resetSlotAndState(player, "Using item");
            return;
        }

        boolean useHeld = mc.options != null && mc.options.keyUse.isDown();
        boolean justPressed = useHeld && !wasUseHeld;
        wasUseHeld = useHeld;

        if (!useHeld) {
            resetSlotAndState(player, "Hold Use on an anchor");
            return;
        }
        if (!spam && !justPressed) {
            statusText = "Release and press Use again";
            return;
        }

        BlockHitResult hit = getTargetedAnchor(mc, level);
        if (hit == null) {
            statusText = "Target is not a respawn anchor";
            return;
        }

        BlockPos pos = hit.getBlockPos();
        BlockState state = level.getBlockState(pos);

        if (activeAnchorPos == null || !activeAnchorPos.equals(pos)) {
            activeAnchorPos = pos;
            lastActionMs = 0L;
            if (savedHotbarSlot < 0) {
                savedHotbarSlot = player.getInventory().getSelectedSlot();
            }
        }

        int charges = state.hasProperty(RespawnAnchorBlock.CHARGE)
                ? state.getValue(RespawnAnchorBlock.CHARGE)
                : 0;

        if (charges <= 0) {
            chargeAnchor(gameMode, player, hit);
        } else {
            handleChargedAnchor(gameMode, player, hit);
        }
    }

    private void chargeAnchor(MultiPlayerGameMode gameMode, LocalPlayer player, BlockHitResult hit) {
        long now = System.currentTimeMillis();
        if (now - lastActionMs < chargeDelayMs) {
            statusText = "Charging...";
            return;
        }

        int glowSlot = findInHotbar(player, Items.GLOWSTONE);
        if (glowSlot == -1) {
            statusText = "No glowstone in hotbar";
            return;
        }

        if (player.getInventory().getSelectedSlot() != glowSlot) {
            player.getInventory().setSelectedSlot(glowSlot);
            lastActionMs = now;
            statusText = "Switching to glowstone";
            return;
        }

        gameMode.useItemOn(player, InteractionHand.MAIN_HAND, hit);
        player.swing(InteractionHand.MAIN_HAND);
        lastActionMs = now;
        statusText = "Charging anchor";
    }

    private void handleChargedAnchor(MultiPlayerGameMode gameMode, LocalPlayer player, BlockHitResult hit) {
        long now = System.currentTimeMillis();
        if (now - lastActionMs < switchDelayMs) {
            statusText = "Anchor charged";
            return;
        }

        if (autoExplode) {
            int glowSlot = findInHotbar(player, Items.GLOWSTONE);
            if (glowSlot != -1) {
                if (player.getInventory().getSelectedSlot() != glowSlot) {
                    player.getInventory().setSelectedSlot(glowSlot);
                    lastActionMs = now;
                    statusText = "Switching to glowstone";
                    return;
                }
                gameMode.useItemOn(player, InteractionHand.MAIN_HAND, hit);
                player.swing(InteractionHand.MAIN_HAND);
                lastActionMs = now;
                statusText = "Detonating anchor";
                return;
            }
        }

        int totemSlot = Math.max(0, Math.min(8, totemSlotOneToNine - 1));
        if (player.getInventory().getSelectedSlot() != totemSlot) {
            player.getInventory().setSelectedSlot(totemSlot);
            lastActionMs = now;
            statusText = "Switching to totem slot";
        } else {
            statusText = "Anchor ready";
        }
    }

    private BlockHitResult getTargetedAnchor(Minecraft mc, Level level) {
        HitResult result = mc.hitResult;
        if (!(result instanceof BlockHitResult blockHit)) {
            return null;
        }
        if (blockHit.getType() != HitResult.Type.BLOCK || blockHit.getDirection() == Direction.DOWN) {
            return null;
        }
        BlockPos pos = blockHit.getBlockPos();
        BlockState state = level.getBlockState(pos);
        if (!state.is(Blocks.RESPAWN_ANCHOR)) {
            return null;
        }
        return blockHit;
    }

    private int findInHotbar(LocalPlayer player, Item item) {
        for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (!stack.isEmpty() && stack.is(item)) {
                return slot;
            }
        }
        return -1;
    }

    private void resetSlotAndState(LocalPlayer player, String nextStatus) {
        if (savedHotbarSlot >= 0 && savedHotbarSlot < 9 && player != null) {
            player.getInventory().setSelectedSlot(savedHotbarSlot);
        }
        savedHotbarSlot = -1;
        activeAnchorPos = null;
        lastActionMs = 0L;
        statusText = nextStatus;
    }
}
