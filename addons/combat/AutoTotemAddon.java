package id.unicorn.addons.combat;

import id.unicorn.UnicornAddon;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class AutoTotemAddon implements UnicornAddon {

    private static final float DEFAULT_HEALTH_THRESHOLD = 10.0f;
    private static final boolean DEFAULT_INCLUDE_ABSORPTION = false;
    private static final boolean DEFAULT_HOTBAR_REFILL = false;
    private static final int DEFAULT_HOTBAR_RESERVES = 1;
    private static final boolean DEFAULT_OFFHAND_KEY = true;
    private static final long DEFAULT_SWAP_COOLDOWN_MS = 50L;

    private static volatile AutoTotemAddon instance;

    private float healthThreshold = DEFAULT_HEALTH_THRESHOLD;
    private boolean includeAbsorption = DEFAULT_INCLUDE_ABSORPTION;
    private boolean hotbarRefill = DEFAULT_HOTBAR_REFILL;
    private int hotbarReserves = DEFAULT_HOTBAR_RESERVES;
    private boolean offhandKey = DEFAULT_OFFHAND_KEY;
    private long swapCooldownMs = DEFAULT_SWAP_COOLDOWN_MS;

    private String statusText = "Waiting for input";
    private boolean hadOffhandTotem = false;
    private long lastSwapMs = 0L;

    public AutoTotemAddon() {
        instance = this;
    }

    public static AutoTotemAddon getInstance() {
        return instance;
    }

    public void configure(
            float healthThreshold,
            boolean includeAbsorption,
            boolean hotbarRefill,
            int hotbarReserves,
            boolean offhandKey,
            long swapCooldownMs
    ) {
        this.healthThreshold = Math.max(0.0f, healthThreshold);
        this.includeAbsorption = includeAbsorption;
        this.hotbarRefill = hotbarRefill;
        this.hotbarReserves = Math.max(0, hotbarReserves);
        this.offhandKey = offhandKey;
        this.swapCooldownMs = Math.max(0L, swapCooldownMs);
    }

    @Override
    public String name() {
        return "Auto Totem";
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
        MultiPlayerGameMode gameMode = mc.gameMode;

        if (player == null || gameMode == null) {
            statusText = "Waiting for world";
            hadOffhandTotem = false;
            return;
        }
        if (!player.isAlive() || player.isSpectator() || player.isSleeping()) {
            statusText = "Player unavailable";
            hadOffhandTotem = false;
            return;
        }
        if (mc.screen != null || mc.getOverlay() != null) {
            statusText = "Menu open";
            return;
        }

        ItemStack offhand = player.getOffhandItem();
        boolean hasOffhandTotem = isTotem(offhand);
        boolean totemPopped = hadOffhandTotem && !hasOffhandTotem;
        hadOffhandTotem = hasOffhandTotem;

        boolean needsTotem = needsTotem(player);

        if (hasOffhandTotem) {
            statusText = needsTotem ? "Offhand ready (low health)" : "Offhand ready";
            return;
        }

        int totemSlot = findTotemSlot(player);
        if (totemSlot == -1) {
            statusText = "No totem available";
            return;
        }

        if (!totemPopped && !needsTotem && !hotbarRefill) {
            statusText = "Offhand empty (safe)";
            return;
        }

        long now = System.currentTimeMillis();
        if (now - lastSwapMs < swapCooldownMs) {
            return;
        }

        if (equipToOffhand(gameMode, player, totemSlot)) {
            lastSwapMs = now;
            statusText = totemPopped ? "Totem popped, equipping offhand" : "Equipping totem to offhand";
        } else {
            statusText = "Failed to equip offhand";
        }
    }

    public static void onEntityEvent(Entity entity, byte eventId) {
        AutoTotemAddon addon = instance;
        if (addon == null) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && entity == mc.player && eventId == 35) {
            addon.hadOffhandTotem = false;
            addon.lastSwapMs = 0L;
        }
    }

    private boolean needsTotem(LocalPlayer player) {
        float health = player.getHealth();
        float absorption = includeAbsorption ? player.getAbsorptionAmount() : 0.0f;
        return health + absorption <= healthThreshold;
    }

    private boolean isTotem(ItemStack stack) {
        return !stack.isEmpty() && stack.is(Items.TOTEM_OF_UNDYING);
    }

    private int findTotemSlot(LocalPlayer player) {
        Inventory inventory = player.getInventory();
        int reserved = Math.max(0, hotbarReserves);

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
        if (offhandKey && sourceSlot >= 0 && sourceSlot < 9) {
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
