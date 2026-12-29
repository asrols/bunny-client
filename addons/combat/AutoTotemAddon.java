import id.unicorn.UnicornAddon;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class AutoTotemAddon implements UnicornAddon {

    private static final int HEALTH_THRESHOLD = 10;
    private static final boolean INCLUDE_ABSORPTION = false;
    private static final boolean HOTBAR_REFILL = false;
    private static final int HOTBAR_RESERVES = 1;
    private static final boolean OFFHAND_KEY = true;

    private String status = "Waiting for input";
    private int lastOffhandCount = -1;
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
        LocalPlayer player = mc.player;

        if (player == null) {
            status = "Waiting for world";
            return;
        }

        if (!player.isAlive() || player.isSpectator()) {
            status = "Player unavailable";
            return;
        }

        if (mc.screen != null) {
            status = "Menu open";
            return;
        }

        boolean needsTotem = needsTotem(player);
        boolean hasOffhandTotem = isTotem(player.getOffhandItem());

        if (hasOffhandTotem && !needsTotem) {
            status = "Offhand ready";
            return;
        }

        if (hasOffhandTotem) {
            status = "Offhand ready (low health)";
            return;
        }

        int totemSlot = findTotemSlot(player);
        if (totemSlot == -1) {
            status = "No totem available";
            return;
        }

        if (!needsTotem && !HOTBAR_REFILL) {
            status = "Offhand empty (safe)";
            return;
        }

        if (OFFHAND_KEY) {
            equipViaSwapKey(mc, player, totemSlot);
        } else {
            equipViaHotbarSwap(player, totemSlot);
        }
    }

    private boolean needsTotem(LocalPlayer player) {
        float health = player.getHealth();
        float absorption = INCLUDE_ABSORPTION ? player.getAbsorptionAmount() : 0f;
        return health + absorption <= HEALTH_THRESHOLD;
    }

    private boolean isTotem(ItemStack stack) {
        return !stack.isEmpty() && stack.is(Items.TOTEM_OF_UNDYING);
    }

    private int findTotemSlot(LocalPlayer player) {
        for (int i = 0; i < 9; i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (isTotem(stack)) {
                return i;
            }
        }
        return -1;
    }

    private void equipViaSwapKey(Minecraft mc, LocalPlayer player, int totemSlot) {
        long now = System.currentTimeMillis();
        if (now - lastSwapMs < 50) {
            return;
        }
        lastSwapMs = now;

        int previousSlot = player.getInventory().getSelectedSlot();
        player.getInventory().setSelectedSlot(totemSlot);
        mc.gameMode.useItem(player, InteractionHand.MAIN_HAND);
        player.getInventory().setSelectedSlot(previousSlot);

        status = "Equipping totem";
    }

    private void equipViaHotbarSwap(LocalPlayer player, int totemSlot) {
        long now = System.currentTimeMillis();
        if (now - lastSwapMs < 50) {
            return;
        }
        lastSwapMs = now;

        int previousSlot = player.getInventory().getSelectedSlot();
        player.getInventory().setSelectedSlot(totemSlot);

        status = "Switching to totem slot";
    }
}
