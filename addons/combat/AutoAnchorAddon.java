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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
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

public final class AutoAnchorAddon implements UnicornAddon {

    private static final double DEFAULT_RANGE = 4.5;
    private static final int DEFAULT_DELAY_TICKS = 0;
    private static final boolean DEFAULT_AUTO_SWITCH = true;
    private static final boolean DEFAULT_SAFE_ANCHOR = true;
    private static final boolean DEFAULT_SHIELD_OBSIDIAN = false;
    private static final boolean DEFAULT_TARGET_PLAYERS = true;
    private static final boolean DEFAULT_TARGET_MOBS = false;
    private static final double DEFAULT_TARGET_RANGE = 8.0;
    private static final boolean DEFAULT_PAUSE_USING_ITEM = true;

    private static volatile AutoAnchorAddon instance;

    private double range = DEFAULT_RANGE;
    private int delayTicks = DEFAULT_DELAY_TICKS;
    private boolean autoSwitch = DEFAULT_AUTO_SWITCH;
    private boolean safeAnchor = DEFAULT_SAFE_ANCHOR;
    private boolean shieldObsidian = DEFAULT_SHIELD_OBSIDIAN;
    private boolean targetPlayers = DEFAULT_TARGET_PLAYERS;
    private boolean targetMobs = DEFAULT_TARGET_MOBS;
    private double targetRange = DEFAULT_TARGET_RANGE;
    private boolean pauseUsingItem = DEFAULT_PAUSE_USING_ITEM;

    private String statusText = "Waiting for a target";
    private int tickCooldown = 0;
    private BlockPos activeAnchor = null;

    public AutoAnchorAddon() {
        instance = this;
    }

    public static AutoAnchorAddon getInstance() {
        return instance;
    }

    public void configure(
            double range,
            int delayTicks,
            boolean autoSwitch,
            boolean safeAnchor,
            boolean shieldObsidian,
            boolean targetPlayers,
            boolean targetMobs,
            double targetRange,
            boolean pauseUsingItem
    ) {
        this.range = Math.max(2.0, range);
        this.delayTicks = Math.max(0, delayTicks);
        this.autoSwitch = autoSwitch;
        this.safeAnchor = safeAnchor;
        this.shieldObsidian = shieldObsidian;
        this.targetPlayers = targetPlayers;
        this.targetMobs = targetMobs;
        this.targetRange = Math.max(2.0, targetRange);
        this.pauseUsingItem = pauseUsingItem;
    }

    @Override
    public String name() {
        return "AutoAnchor";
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
            statusText = "Waiting for a world";
            activeAnchor = null;
            return;
        }
        if (!player.isAlive() || player.isSpectator() || player.isSleeping()) {
            statusText = "Paused: player unavailable";
            activeAnchor = null;
            return;
        }
        if (mc.screen != null || mc.getOverlay() != null) {
            statusText = "Paused: menu open";
            return;
        }
        if (!mc.isWindowActive() || mc.mouseHandler == null || !mc.mouseHandler.isMouseGrabbed()) {
            statusText = "Paused: mouse not captured";
            return;
        }
        if (pauseUsingItem && player.isUsingItem()) {
            statusText = "Paused while using an item";
            return;
        }
        if (player.isShiftKeyDown()) {
            statusText = "Paused while sneaking";
            return;
        }

        if (tickCooldown > 0) {
            tickCooldown--;
            return;
        }

        LivingEntity target = findTarget(player, level);
        if (target == null) {
            statusText = "Waiting for a target";
            activeAnchor = null;
            return;
        }

        BlockPos anchorPos = findBestAnchorPos(player, level, target);
        if (anchorPos == null) {
            statusText = "No valid anchor spot";
            return;
        }

        BlockState state = level.getBlockState(anchorPos);
        if (!state.is(Blocks.RESPAWN_ANCHOR)) {
            if (placeItemAt(gameMode, player, anchorPos, Items.RESPAWN_ANCHOR)) {
                activeAnchor = anchorPos;
                tickCooldown = delayTicks;
                statusText = "Placed anchor at " + anchorPos.toShortString();
            } else {
                statusText = "Missing respawn anchor in hotbar";
            }
            return;
        }

        int charges = state.hasProperty(RespawnAnchorBlock.CHARGE)
                ? state.getValue(RespawnAnchorBlock.CHARGE)
                : 0;

        if (charges <= 0) {
            if (useItemOnBlock(gameMode, player, anchorPos, Items.GLOWSTONE)) {
                tickCooldown = delayTicks;
                statusText = "Charging anchor";
            } else {
                statusText = "Missing glowstone in hotbar";
            }
            return;
        }

        if (safeAnchor) {
            placeShieldIfNeeded(gameMode, player, level, anchorPos);
        }

        if (useItemOnBlock(gameMode, player, anchorPos, Items.GLOWSTONE)) {
            tickCooldown = delayTicks;
            activeAnchor = null;
            statusText = "Detonated anchor";
        } else {
            statusText = "Missing glowstone in hotbar";
        }
    }

    private LivingEntity findTarget(LocalPlayer player, Level level) {
        AABB box = player.getBoundingBox().inflate(targetRange);
        List<LivingEntity> candidates = level.getEntitiesOfClass(
                LivingEntity.class,
                box,
                e -> {
                    if (e == player || !e.isAlive() || e.isSpectator() || e.isRemoved()) {
                        return false;
                    }
                    if (e instanceof Player) {
                        return targetPlayers;
                    }
                    return targetMobs && e instanceof Enemy;
                }
        );

        return candidates.stream()
                .min(Comparator.comparingDouble(player::distanceToSqr))
                .orElse(null);
    }

    private BlockPos findBestAnchorPos(LocalPlayer player, Level level, LivingEntity target) {
        BlockPos base = target.blockPosition();
        BlockPos[] candidates = new BlockPos[] {
                base.north(), base.south(), base.east(), base.west(), base.above(2)
        };

        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;
        Vec3 eye = player.getEyePosition();

        for (BlockPos pos : candidates) {
            double dist = eye.distanceTo(Vec3.atCenterOf(pos));
            if (dist > range) {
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
        Item shieldItem = shieldObsidian ? Items.OBSIDIAN : Items.GLOWSTONE;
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
        if (autoSwitch && prevSlot != slot) {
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
