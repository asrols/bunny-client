/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.larpclient.loader.features.combat.CriticalFactory
 */
package com.larpclient.module.modules.combat;

import com.larp.protection.SignedBody;
import com.larpclient.control.InteractionController;
import com.larpclient.control.MovementControl;
import com.larpclient.loader.CriticalJump;
import com.larpclient.loader.features.combat.CriticalFactory;
import com.larpclient.module.Category;
import com.larpclient.module.Module;
import com.larpclient.module.NetworkImpact;
import com.larpclient.module.setting.ModeSetting;
import java.util.Objects;
import java.util.Set;
import java.util.function.Supplier;

public class Criticals
extends Module {
    private final ModeSetting u = this.addSetting(new ModeSetting("Mode", "Actual jump assistance; waits for falling eligibility", "Jump", "Jump", "MiniJump"));
    private static Criticals m;
    private static final boolean b;
    private static Supplier<CriticalJump> v;

    @Override
    public Set<NetworkImpact> getNetworkImpacts() {
        return Set.of(NetworkImpact.VANILLA_INPUT, NetworkImpact.SERVER_STATE_MODIFYING);
    }

    public Criticals() {
        super("Criticals", "Helps you time jumps so your hits crit", Category.COMBAT, -1);
        m = this;
    }

    @Override
    public Set<NetworkImpact> getCurrentNetworkImpacts() {
        return Set.of(this.u.is("Jump") ? NetworkImpact.VANILLA_INPUT : NetworkImpact.SERVER_STATE_MODIFYING);
    }

    @SignedBody
    public static boolean canContinue() {
        if (!(m != null && m.isRuntimeActive() && InteractionController.allowed() && MovementControl.canCriticalJump())) {
            return false;
        }
        CriticalJump criticalJump = Criticals.u();
        return criticalJump != null && criticalJump.steady(Criticals.getMc().field_1724);
    }

    @SignedBody
    public static boolean shouldDelay() {
        if (!Criticals.canContinue() || Criticals.fallingEligible()) {
            return false;
        }
        CriticalJump criticalJump = Criticals.u();
        if (criticalJump != null && criticalJump.rising(Criticals.getMc().field_1724)) {
            return true;
        }
        return Criticals.tryJump();
    }

    @SignedBody
    public static boolean tryJump() {
        if (!Criticals.canContinue()) {
            return false;
        }
        CriticalJump criticalJump = Criticals.u();
        return criticalJump != null && criticalJump.jump(Criticals.getMc().field_1724, !Criticals.m.u.is("Jump"));
    }

    @SignedBody
    public static boolean fallingEligible() {
        if (!Criticals.canContinue()) {
            return false;
        }
        CriticalJump criticalJump = Criticals.u();
        return criticalJump != null && criticalJump.falling(Criticals.getMc().field_1724);
    }

    private static CriticalJump u() {
        return b ? (v == null ? null : v.get()) : CriticalFactory.LOCAL;
    }

    public static void useStreamedJump(Supplier<CriticalJump> supplier) {
        if (!b) {
            throw new IllegalStateException("The streamed Criticals host requires its bootstrap marker");
        }
        v = Objects.requireNonNull(supplier);
    }

    @Override
    public void onDisable() {
        InteractionController.clear();
    }

    static {
        b = Criticals.class.getResource("/larp-visuals-streamed.marker") != null;
    }
}

