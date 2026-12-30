package id.unicorn.addons.combat;

import id.unicorn.UnicornAddon;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

public final class AutoClickerAddon implements UnicornAddon {

    private static final boolean DEFAULT_AUTOMATIC_MODE = false;
    private static final boolean DEFAULT_LEFT_CLICK = true;
    private static final boolean DEFAULT_RIGHT_CLICK = false;
    private static final double DEFAULT_LEFT_MAX_CPS = 10.0;
    private static final double DEFAULT_LEFT_MIN_CPS = 8.0;
    private static final double DEFAULT_RIGHT_MAX_CPS = 10.0;
    private static final double DEFAULT_RIGHT_MIN_CPS = 8.0;
    private static final boolean DEFAULT_RANDOMIZE_CPS = false;
    private static final boolean DEFAULT_ONLY_WEAPON = false;
    private static final boolean DEFAULT_WAIT_COOLDOWN = false;
    private static final boolean DEFAULT_ONLY_ENTITIES = false;
    private static final boolean DEFAULT_BREAK_BLOCKS = true;

    private static volatile AutoClickerAddon instance;

    private boolean automaticMode = DEFAULT_AUTOMATIC_MODE;
    private boolean leftClick = DEFAULT_LEFT_CLICK;
    private boolean rightClick = DEFAULT_RIGHT_CLICK;
    private double leftMaxCps = DEFAULT_LEFT_MAX_CPS;
    private double leftMinCps = DEFAULT_LEFT_MIN_CPS;
    private double rightMaxCps = DEFAULT_RIGHT_MAX_CPS;
    private double rightMinCps = DEFAULT_RIGHT_MIN_CPS;
    private boolean randomizeCps = DEFAULT_RANDOMIZE_CPS;
    private boolean onlyWeapon = DEFAULT_ONLY_WEAPON;
    private boolean waitCooldown = DEFAULT_WAIT_COOLDOWN;
    private boolean onlyEntities = DEFAULT_ONLY_ENTITIES;
    private boolean breakBlocks = DEFAULT_BREAK_BLOCKS;

    private String statusText = "Waiting for input";
    private long nextLeftClickNs = 0L;
    private long nextRightClickNs = 0L;

    public AutoClickerAddon() {
        instance = this;
    }

    public static AutoClickerAddon getInstance() {
        return instance;
    }

    public void configure(
            boolean automaticMode,
            boolean leftClick,
            boolean rightClick,
            double leftMinCps,
            double leftMaxCps,
            double rightMinCps,
            double rightMaxCps,
            boolean randomizeCps,
            boolean onlyWeapon,
            boolean waitCooldown,
            boolean onlyEntities,
            boolean breakBlocks
    ) {
        this.automaticMode = automaticMode;
        this.leftClick = leftClick;
        this.rightClick = rightClick;
        this.leftMaxCps = Math.max(1.0, leftMaxCps);
        this.leftMinCps = Math.max(1.0, Math.min(this.leftMaxCps, leftMinCps));
        this.rightMaxCps = Math.max(1.0, rightMaxCps);
        this.rightMinCps = Math.max(1.0, Math.min(this.rightMaxCps, rightMinCps));
        this.randomizeCps = randomizeCps;
        this.onlyWeapon = onlyWeapon;
        this.waitCooldown = waitCooldown;
        this.onlyEntities = onlyEntities;
        this.breakBlocks = breakBlocks;
    }

    @Override
    public String name() {
        return "AutoClicker";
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
            statusText = "Waiting for world";
            return;
        }
        if (!player.isAlive() || player.isSpectator() || player.isSleeping()) {
            statusText = "Paused: player unavailable";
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
        if (player.isUsingItem()) {
            statusText = "Using held item";
            return;
        }

        long nowNs = System.nanoTime();
        HitResult hit = mc.hitResult;

        boolean leftHeld = automaticMode || (mc.options != null && mc.options.keyAttack.isDown());
        boolean rightHeld = automaticMode || (mc.options != null && mc.options.keyUse.isDown());

        boolean didAction = false;

        if (leftClick && leftHeld && (!onlyWeapon || hasMeleeWeapon(player))) {
            if (nowNs >= nextLeftClickNs) {
                if (hit instanceof EntityHitResult entityHit) {
                    if (!waitCooldown || player.getAttackStrengthScale(0.5f) >= 0.95f) {
                        gameMode.attack(player, entityHit.getEntity());
                        player.swing(InteractionHand.MAIN_HAND);
                        player.resetAttackStrengthTicker();
                        nextLeftClickNs = nowNs + computeIntervalNs(false);
                        statusText = "Clicking entity";
                        didAction = true;
                    } else {
                        statusText = "Waiting for attack cooldown";
                    }
                } else if (!onlyEntities && hit instanceof BlockHitResult blockHit && blockHit.getType() == HitResult.Type.BLOCK) {
                    if (breakBlocks) {
                        gameMode.continueDestroyBlock(blockHit.getBlockPos(), blockHit.getDirection());
                        player.swing(InteractionHand.MAIN_HAND);
                        nextLeftClickNs = nowNs + computeIntervalNs(false);
                        statusText = "Mining";
                        didAction = true;
                    }
                }
            }
        }

        if (rightClick && rightHeld && nowNs >= nextRightClickNs) {
            if (hit instanceof BlockHitResult blockHit && blockHit.getType() == HitResult.Type.BLOCK) {
                gameMode.useItemOn(player, InteractionHand.MAIN_HAND, blockHit);
                player.swing(InteractionHand.MAIN_HAND);
                nextRightClickNs = nowNs + computeIntervalNs(true);
                statusText = "Using";
                didAction = true;
            } else {
                gameMode.useItem(player, InteractionHand.MAIN_HAND);
                nextRightClickNs = nowNs + computeIntervalNs(true);
                statusText = "Using";
                didAction = true;
            }
        }

        if (!didAction) {
            statusText = "Waiting for input";
        }
    }

    private long computeIntervalNs(boolean rightClickMode) {
        double maxCps = rightClickMode ? rightMaxCps : leftMaxCps;
        double minCps = rightClickMode ? rightMinCps : leftMinCps;
        double cps = randomizeCps
                ? ThreadLocalRandom.current().nextDouble(minCps, maxCps + 0.0001)
                : maxCps;
        return (long) (1_000_000_000.0 / cps);
    }

    private boolean hasMeleeWeapon(LocalPlayer player) {
        ItemStack held = player.getMainHandItem();
        if (held.isEmpty()) {
            return false;
        }
        var item = held.getItem();
        return held.is(ItemTags.SWORDS)
                || held.is(ItemTags.AXES)
                || item instanceof AxeItem
                || item instanceof MaceItem
                || item instanceof TridentItem
                || item == Items.TRIDENT;
    }
}
