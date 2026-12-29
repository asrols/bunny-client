/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.larpclient.loader.features.combat.ShieldFactory
 *  net.minecraft.class_1297
 *  net.minecraft.class_1657
 *  net.minecraft.class_746
 */
package com.larpclient.module.modules.combat;

import com.larpclient.control.CombatHotbarReturn;
import com.larpclient.control.CombatPortSupport;
import com.larpclient.control.InteractionController;
import com.larpclient.loader.ShieldSwap;
import com.larpclient.loader.features.combat.ShieldFactory;
import com.larpclient.module.Category;
import com.larpclient.module.Module;
import com.larpclient.module.NetworkImpact;
import com.larpclient.module.modules.combat.Mace;
import com.larpclient.module.setting.BooleanSetting;
import com.larpclient.render.LarpLog;
import java.util.Objects;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.class_1297;
import net.minecraft.class_1657;
import net.minecraft.class_746;

public final class ShieldBreaker
extends Module {
    private static ShieldBreaker p;
    private static final boolean j;
    private static Supplier<ShieldSwap> F;
    private static Supplier<ShieldSwap> L;
    private final BooleanSetting S = this.addSetting(new BooleanSetting("Swap Back", "Return to your previous hotbar slot on the tick after the hit", true));
    private final CombatHotbarReturn Q = new CombatHotbarReturn(this);
    private String C = "Ready";
    private ShieldSwap o;

    public ShieldBreaker() {
        super("Shield Breaker", "When you hit a raised shield it swaps to your best axe for the hit, then back to your slot", Category.COMBAT, -1);
        p = this;
    }

    @Override
    public String getDisplayName() {
        return "Axe Shield Breaker";
    }

    public static void beforeAttack(class_746 class_7462, class_1297 class_12972) {
        ShieldBreaker shieldBreaker = p;
        if (shieldBreaker == null || !shieldBreaker.isRuntimeActive() || InteractionController.automatedAttack() || !(class_12972 instanceof class_1657)) {
            return;
        }
        class_1657 class_16572 = (class_1657)class_12972;
        if (class_7462 != ShieldBreaker.getMc().field_1724 || shieldBreaker.Q.owned()) {
            return;
        }
        ShieldSwap shieldSwap = shieldBreaker.o();
        if (shieldSwap == null || !shieldSwap.blocks(class_7462, class_16572)) {
            return;
        }
        Mace mace = Mace.getInstance();
        if (mace != null && mace.claimsStunSlam(class_7462, (class_1297)class_16572)) {
            shieldBreaker.C = "Stun Slam by Auto Mace";
            return;
        }
        int n = shieldSwap.axe(class_7462);
        if (n < 0) {
            shieldBreaker.C = "No axe in hotbar";
            return;
        }
        if (!shieldBreaker.Q.take(class_7462, n)) {
            shieldBreaker.C = "Hotbar busy";
            return;
        }
        shieldSwap.hit(class_16572);
        shieldBreaker.C = "Shield break hit";
        LarpLog.debug("ShieldBreaker", "Hit {} through a raised shield with hotbar slot {}, shield used {} ticks, ping {} ticks", class_16572.method_5628(), n + 1, class_16572.method_6048(), CombatPortSupport.roundTripTicks(class_7462));
    }

    @Override
    public Module.TickPhase getTickPhase() {
        return Module.TickPhase.INTENT;
    }

    @Override
    public Set<NetworkImpact> getNetworkImpacts() {
        return Set.of(NetworkImpact.VANILLA_INPUT, NetworkImpact.SERVER_STATE_MODIFYING);
    }

    @Override
    public String getStatus() {
        return this.isEnabled() ? this.C : "";
    }

    @Override
    public void onEnable() {
        this.C = "Ready";
        this.D();
        LarpLog.info("ShieldBreaker", "Enabled; swap back {}", this.S.getValue());
    }

    @Override
    public void onDisable() {
        if (this.Q.owned()) {
            this.Q.drop(ShieldBreaker.getMc(), (Boolean)this.S.getValue());
        }
        this.D();
    }

    @Override
    public void onTick() {
        ShieldSwap shieldSwap = this.o();
        if (shieldSwap != null && shieldSwap.retry(ShieldBreaker.mc.field_1687)) {
            this.C = "Retrying";
        }
        if (!this.Q.owned()) {
            return;
        }
        this.Q.tick(mc, (Boolean)this.S.getValue());
        if (!this.Q.owned()) {
            this.C = "Ready";
        }
    }

    private void D() {
        ShieldSwap shieldSwap = this.T();
        if (shieldSwap != null) {
            shieldSwap.clear();
        }
    }

    private ShieldSwap o() {
        if (j) {
            return F == null ? null : F.get();
        }
        if (this.o == null) {
            this.o = new ShieldFactory();
        }
        return this.o;
    }

    private ShieldSwap T() {
        return j ? (L == null ? null : L.get()) : this.o;
    }

    public static void useStreamedSwap(Supplier<ShieldSwap> supplier, Supplier<ShieldSwap> supplier2) {
        if (!j) {
            throw new IllegalStateException("The streamed Shield Breaker host requires its bootstrap marker");
        }
        F = Objects.requireNonNull(supplier);
        L = Objects.requireNonNull(supplier2);
    }

    static {
        j = ShieldBreaker.class.getResource("/larp-visuals-streamed.marker") != null;
    }
}

