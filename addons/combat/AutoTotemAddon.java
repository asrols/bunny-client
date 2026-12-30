package id.unicorn.addons.combat;

import id.unicorn.UnicornAddon;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class AutoTotemAddon implements UnicornAddon {

    private static final float HEALTH_THRESHOLD = 10.0f;
    private static final boolean INCLUDE_ABSORPTION = false;
    private static final boolean HOTBAR_REFILL = false;
    private static final int HOTBAR_RESERVES = 1;
    private static final boolean OFFHAND_KEY = true;
    private static final long SWAP_COOLDOWN_MS = 50L;

    private String status = "Waiting for input";
    private boolean hadOffhandTotem = false;
    private long lastSwapMs = 0L;

    @Override
    public String name() {
        return "Auto Totem";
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
        MultiPlayerGameMode gameMode = mc.gameMode;

        if (player == null || gameMode == null) {
            status = "Waiting for world";
            hadOffhandTotem = false;
            return;
        }
        if (!player.isAlive() || player.isSpectator() || player.isSleeping()) {
            status = "Player unavailable";
            hadOffhandTotem = false;
            return;
        }
        if (mc.screen != null || mc.getOverlay() != null) {
            status = "Menu open";
            return;
        }

        ItemStack offhand = player.getOffhandItem();
        boolean hasOffhandTotem = isTotem(offhand);
        boolean totemPopped = hadOffhandTotem && !hasOffhandTotem;
        hadOffhandTotem = hasOffhandTotem;

        boolean needsTotem = needsTotem(player);

        if (hasOffhandTotem) {
            status = needsTotem ? "Offhand ready (low health)" : "Offhand ready";
            return;
        }

        int totemSlot = findTotemSlot(player);
        if (totemSlot == -1) {
            status = "No totem available";
            return;
        }

        if (!totemPopped && !needsTotem && !HOTBAR_REFILL) {
            status = "Offhand empty (safe)";
            return;
        }

        long now = System.currentTimeMillis();
        if (now - lastSwapMs < SWAP_COOLDOWN_MS) {
            return;
        }

        if (equipToOffhand(gameMode, player, totemSlot)) {
            lastSwapMs = now;
            status = totemPopped ? "Totem popped, equipping offhand" : "Equipping totem to offhand";
        } else {
            status = "Failed to equip offhand";
        }
    }

    private boolean needsTotem(LocalPlayer player) {
        float health = player.getHealth();
        float absorption = INCLUDE_ABSORPTION ? player.getAbsorptionAmount() : 0.0f;
        return health + absorption <= HEALTH_THRESHOLD;
    }

    private boolean isTotem(ItemStack stack) {
        return !stack.isEmpty() && stack.is(Items.TOTEM_OF_UNDYING);
    }

    private int findTotemSlot(LocalPlayer player) {
        Inventory inventory = player.getInventory();
        int reserved = Math.max(0, HOTBAR_RESERVES);

        for (int i = 9; i < 36; i++) {
            if (isTotem(inventory.getItem(i))) {
                return i;
            }
        }
        for (int i = 0; i < 9; i++) {
            if (i == inventory.getSelectedSlot() && reserved > 0) {
                continue;
            }
            if (isTotem(inventory.getItem(i))) {
                return i;
            }
        }
        if (reserved > 0) {
            int current = inventory.getSelectedSlot();
            if (current >= 0 && current < 9 && isTotem(inventory.getItem(current))) {
                return current;
            }
        }
        return -1;
    }

    private boolean equipToOffhand(MultiPlayerGameMode gameMode, LocalPlayer player, int sourceSlot) {
        Inventory inventory = player.getInventory();
        if (OFFHAND_KEY && sourceSlot >= 0 && sourceSlot < 9) {
            int prev = inventory.getSelectedSlot();
            if (prev != sourceSlot) {
                inventory.setSelectedSlot(sourceSlot);
            }
            if (player.connection != null) {
                player.connection.send(new ServerboundPlayerActionPacket(
                        ServerboundPlayerActionPacket.Action.SWAP_ITEM_WITH_OFFHAND,
                        player.blockPosition(),
                        player.getDirection()
                ));
            }
            if (prev != sourceSlot) {
                inventory.setSelectedSlot(prev);
            }
            return true;
        }
        int containerSlot = (sourceSlot < 9) ? (sourceSlot + 36) : sourceSlot;
        gameMode.handleInventoryMouseClick(player.inventoryMenu.containerId, containerSlot, 40, ClickType.SWAP, player);
        return true;
    }
}
