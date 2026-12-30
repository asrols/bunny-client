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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public class AntiTrapAddon implements UnicornAddon {

    private static final double RANGE = 4.5;
    private static final boolean ONLY_ON_GROUND = true;
    private static final long PLACE_COOLDOWN_MS = 250L;

    private String status = "Waiting for input";
    private BlockPos lastCrystalPos = null;
    private long lastPlaceMs = 0L;

    @Override
    public String name() {
        return "Anti Trap";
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
            lastCrystalPos = null;
            return;
        }
        if (!player.isAlive() || player.isSpectator()) {
            status = "Player unavailable";
            lastCrystalPos = null;
            return;
        }
        if (mc.screen != null) {
            status = "Menu open";
            return;
        }
        if (mc.mouseHandler == null || !mc.mouseHandler.isMouseGrabbed()) {
            status = "Mouse not captured";
            return;
        }
        if (ONLY_ON_GROUND && !player.onGround()) {
            status = "Waiting until you land";
            return;
        }

        int crystalSlot = findItemInHotbar(player, Items.END_CRYSTAL);
        if (crystalSlot == -1) {
            status = "End crystals missing from hotbar";
            return;
        }

        BlockPos feet = player.blockPosition();
        BlockPos basePos = feet.below();
        BlockState baseState = level.getBlockState(basePos);

        if (!baseState.is(Blocks.OBSIDIAN) && !baseState.is(Blocks.BEDROCK)) {
            status = "Stand on obsidian or bedrock";
            return;
        }

        if (player.eyePosition().distanceTo(Vec3.atCenterOf(basePos)) > RANGE) {
            status = "Out of range";
            return;
        }

        BlockPos crystalSpace = basePos.above();
        if (!level.getBlockState(crystalSpace).isAir()) {
            status = "Space above base blocked";
            return;
        }

        AABB crystalBox = new AABB(
                crystalSpace.getX(), crystalSpace.getY(), crystalSpace.getZ(),
                crystalSpace.getX() + 1.0, crystalSpace.getY() + 2.0, crystalSpace.getZ() + 1.0
        );
        if (!level.noEntityCollision(null, crystalBox)) {
            status = "Entity blocking crystal";
            return;
        }

        long now = System.currentTimeMillis();
        if (lastCrystalPos != null && lastCrystalPos.equals(crystalSpace) && (now - lastPlaceMs) < PLACE_COOLDOWN_MS) {
            status = "Waiting for crystal spawn";
            return;
        }

        int previousSlot = player.getInventory().getSelectedSlot();
        if (previousSlot != crystalSlot) {
            player.getInventory().setSelectedSlot(crystalSlot);
        }

        BlockHitResult hit = new BlockHitResult(
                Vec3.atCenterOf(basePos),
                Direction.UP,
                basePos,
                false
        );

        gameMode.useItemOn(player, InteractionHand.MAIN_HAND, hit);
        player.swing(InteractionHand.MAIN_HAND);

        if (previousSlot != crystalSlot) {
            player.getInventory().setSelectedSlot(previousSlot);
        }

        lastCrystalPos = crystalSpace;
        lastPlaceMs = now;
        status = "Placed crystal at " + crystalSpace.toShortString();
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
}
