/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.larpclient.loader.features.combat.TotemFactory
 *  net.minecraft.class_1297
 *  net.minecraft.class_1802
 *  net.minecraft.class_310
 *  net.minecraft.class_746
 */
package com.larpclient.module.modules.combat;

import com.larpclient.control.CombatHotbarReturn;
import com.larpclient.control.InteractionController;
import com.larpclient.loader.TotemSwap;
import com.larpclient.loader.features.combat.TotemFactory;
import com.larpclient.module.Category;
import com.larpclient.module.Module;
import com.larpclient.module.NetworkImpact;
import com.larpclient.module.setting.NumberSetting;
import com.larpclient.render.LarpLog;
import java.util.Objects;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.class_1297;
import net.minecraft.class_1802;
import net.minecraft.class_310;
import net.minecraft.class_746;

public final class TotemHit
extends Module {
    private static TotemHit O;
    private static final boolean W;
    private static Supplier<TotemSwap> t;
    private final NumberSetting p = this.addSetting(new NumberSetting("Switch Delay", "Milliseconds before returning to your totem after the sword hit", 30.0, 10.0, 100.0, 1.0));
    private final CombatHotbarReturn U = new CombatHotbarReturn(this);
    private long j;
    private String o = "Ready";

    public TotemHit() {
        super("Totem Hit", "Swaps to your sword for a hit while you're holding a totem, then swaps back", Category.COMBAT, -1);
        O = this;
    }

    public static void beforeAttack(class_746 class_7462, class_1297 class_12972) {
        TotemHit totemHit = O;
        if (totemHit == null || !totemHit.isRuntimeActive() || class_12972 == null || InteractionController.automatedAttack()) {
            return;
        }
        class_310 class_3102 = TotemHit.getMc();
        if (class_7462 != class_3102.field_1724 || totemHit.U.owned() || !class_7462.method_6047().method_31574(class_1802.field_8288)) {
            return;
        }
        TotemSwap totemSwap = TotemHit.d();
        if (totemSwap == null) {
            return;
        }
        int n = totemSwap.sword(class_7462);
        if (n < 0) {
            totemHit.o = "No sword in hotbar";
            return;
        }
        if (!totemHit.U.take(class_7462, n)) {
            totemHit.o = "Hotbar busy";
            return;
        }
        totemHit.j = System.nanoTime();
        totemHit.o = "Sword hit";
        LarpLog.debug("TotemHit", "Hit {} with hotbar sword {}", class_12972.method_5628(), n + 1);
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
        return this.isEnabled() ? this.o : "";
    }

    @Override
    public void onEnable() {
        this.o = "Ready";
        LarpLog.info("TotemHit", "Enabled; switch delay {} ms", ((Double)this.p.getValue()).intValue());
    }

    @Override
    public void onDisable() {
        if (this.U.owned()) {
            this.U.drop(TotemHit.getMc(), true);
        }
    }

    @Override
    public void onTick() {
        if (!this.U.owned()) {
            return;
        }
        TotemSwap totemSwap = TotemHit.d();
        if (totemSwap != null && !totemSwap.due(this.j, System.nanoTime(), (Double)this.p.getValue())) {
            return;
        }
        this.U.drop(mc, true);
        this.o = "Ready";
    }

    private static TotemSwap d() {
        return W ? (t == null ? null : t.get()) : TotemFactory.LOCAL;
    }

    public static void useStreamedSwap(Supplier<TotemSwap> supplier) {
        if (!W) {
            throw new IllegalStateException("The streamed Totem Hit host requires its bootstrap marker");
        }
        t = Objects.requireNonNull(supplier);
    }

    static {
        W = TotemHit.class.getResource("/larp-visuals-streamed.marker") != null;
    }
}

