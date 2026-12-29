/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.larpclient.loader.features.combat.AnchorTapFactory
 *  net.minecraft.class_2246
 *  net.minecraft.class_239
 *  net.minecraft.class_3965
 */
package com.larpclient.module.modules.combat;

import com.larpclient.control.InteractionController;
import com.larpclient.control.PlacementControl;
import com.larpclient.loader.AnchorCycle;
import com.larpclient.loader.features.combat.AnchorTapFactory;
import com.larpclient.module.Category;
import com.larpclient.module.Module;
import com.larpclient.module.NetworkImpact;
import com.larpclient.module.setting.BooleanSetting;
import com.larpclient.module.setting.ModeSetting;
import com.larpclient.module.setting.NumberSetting;
import com.larpclient.render.LarpLog;
import java.util.Objects;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.class_2246;
import net.minecraft.class_239;
import net.minecraft.class_3965;

public final class AnchorTap
extends Module {
    private static AnchorTap J;
    private final NumberSetting c = this.addSetting(new NumberSetting("Delay", "Ticks between executed anchor steps", 0.0, 0.0, 20.0, 1.0));
    private final BooleanSetting N = this.addSetting(new BooleanSetting("Safe Anchor", "Place an obsidian shield between you and the anchor before detonation", false));
    private final BooleanSetting p = this.addSetting(new BooleanSetting("Air Replace", "Replace the removed anchor once after detonation", false));
    private final NumberSetting T = this.addSetting(new NumberSetting("Range", "Reach capped by native block interaction distance", 4.1, 1.0, 6.0, 0.1));
    private final ModeSetting g = this.addSetting(new ModeSetting("Rotation", "Visible turns the real view; Crosshair waits for your aim", "Visible", "Visible", "Crosshair"));
    private final BooleanSetting R = this.addSetting(new BooleanSetting("Auto Switch", "Use hotbar items and restore the selected slot after each step", true));
    private static final boolean P;
    private static Supplier<AnchorCycle> t;
    private static Supplier<AnchorCycle> Y;
    private AnchorCycle j;
    private final View S = new View();
    private boolean k;
    private String z = "Aim at an anchor and press Use";

    public AnchorTap() {
        super("AnchorTap", "Charges and blows up an anchor when you press use", Category.COMBAT, -1);
        J = this;
    }

    /*
     * Enabled force condition propagation
     * Lifted jumps to return sites
     */
    public static boolean interceptManualUse() {
        AnchorTap anchorTap = J;
        if (anchorTap == null) return false;
        if (!anchorTap.isRuntimeActive()) return false;
        if (!InteractionController.allowed()) {
            return false;
        }
        AnchorCycle anchorCycle = anchorTap.a();
        if (anchorCycle == null) {
            return false;
        }
        if (anchorCycle.active()) {
            return true;
        }
        class_239 class_2392 = AnchorTap.mc.field_1765;
        if (!(class_2392 instanceof class_3965)) return false;
        class_3965 class_39652 = (class_3965)class_2392;
        if (!AnchorTap.mc.field_1690.field_1904.method_1434()) return false;
        if (!AnchorTap.mc.field_1687.method_8320(class_39652.method_17777()).method_27852(class_2246.field_23152)) return false;
        return true;
    }

    @Override
    public String getStatus() {
        return this.z;
    }

    @Override
    public Module.TickPhase getTickPhase() {
        return Module.TickPhase.INTENT;
    }

    @Override
    public Set<NetworkImpact> getNetworkImpacts() {
        return Set.of(NetworkImpact.SERVER_STATE_MODIFYING);
    }

    @Override
    public void onTick() {
        PlacementControl.cancel(this);
        if (!InteractionController.allowed() || !mc.method_1569()) {
            this.i("Anchor interaction suspended");
            return;
        }
        boolean bl = AnchorTap.mc.field_1690.field_1904.method_1434();
        boolean bl2 = bl && !this.k;
        this.k = bl;
        AnchorCycle anchorCycle = this.T();
        if (anchorCycle == null) {
            this.i("Waiting for the feature to load");
            return;
        }
        anchorCycle.tick(this.S, bl2);
    }

    private AnchorCycle T() {
        if (P) {
            return t == null ? null : t.get();
        }
        if (this.j == null) {
            this.j = new AnchorTapFactory();
        }
        return this.j;
    }

    private AnchorCycle a() {
        return P ? (Y == null ? null : Y.get()) : this.T();
    }

    public static void useStreamedCycle(Supplier<AnchorCycle> supplier, Supplier<AnchorCycle> supplier2) {
        if (!P) {
            throw new IllegalStateException("The streamed AnchorTap host requires its bootstrap marker");
        }
        t = Objects.requireNonNull(supplier);
        Y = Objects.requireNonNull(supplier2);
    }

    private void i(String string) {
        AnchorCycle anchorCycle = this.a();
        if (anchorCycle != null) {
            anchorCycle.clear(this.S, string);
            return;
        }
        PlacementControl.cancel(this);
        this.z = string;
    }

    @Override
    public void onEnable() {
        this.k = AnchorTap.mc.field_1724 != null && AnchorTap.mc.field_1690.field_1904.method_1434();
        this.i("Aim at an anchor and press Use");
        LarpLog.debug("AnchorTap", "Anchor use handler active", new Object[0]);
    }

    @Override
    public void onDisable() {
        this.i("Anchor intents cleared");
        this.k = false;
    }

    static {
        P = AnchorTap.class.getResource("/larp-visuals-streamed.marker") != null;
    }

    private final class View
    implements AnchorCycle.Host {
        private View() {
        }

        @Override
        public Module module() {
            return AnchorTap.this;
        }

        @Override
        public int delay() {
            return ((Double)AnchorTap.this.c.getValue()).intValue();
        }

        @Override
        public boolean safeAnchor() {
            return (Boolean)AnchorTap.this.N.getValue();
        }

        @Override
        public boolean airReplace() {
            return (Boolean)AnchorTap.this.p.getValue();
        }

        @Override
        public double range() {
            return (Double)AnchorTap.this.T.getValue();
        }

        @Override
        public boolean visible() {
            return AnchorTap.this.g.is("Visible");
        }

        @Override
        public boolean autoSwitch() {
            return (Boolean)AnchorTap.this.R.getValue();
        }

        @Override
        public void status(String string) {
            AnchorTap.this.z = string;
        }
    }
}

