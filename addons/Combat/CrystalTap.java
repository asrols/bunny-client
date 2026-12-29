/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.larpclient.loader.features.combat.CrystalTapFactory
 *  net.minecraft.class_1268
 *  net.minecraft.class_1269
 *  net.minecraft.class_1297
 *  net.minecraft.class_1802
 *  net.minecraft.class_2246
 *  net.minecraft.class_2338
 *  net.minecraft.class_2680
 *  net.minecraft.class_3965
 *  net.minecraft.class_638
 *  net.minecraft.class_746
 */
package com.larpclient.module.modules.combat;

import com.larpclient.control.InteractionController;
import com.larpclient.loader.CrystalTaps;
import com.larpclient.loader.features.combat.CrystalTapFactory;
import com.larpclient.module.Category;
import com.larpclient.module.Module;
import com.larpclient.module.NetworkImpact;
import com.larpclient.module.setting.BooleanSetting;
import com.larpclient.module.setting.NumberSetting;
import com.larpclient.render.LarpLog;
import java.util.Objects;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.class_1268;
import net.minecraft.class_1269;
import net.minecraft.class_1297;
import net.minecraft.class_1802;
import net.minecraft.class_2246;
import net.minecraft.class_2338;
import net.minecraft.class_2680;
import net.minecraft.class_3965;
import net.minecraft.class_638;
import net.minecraft.class_746;

/*
 * Duplicate member names - consider using --renamedupmembers true
 */
public final class CrystalTap
extends Module {
    private static CrystalTap w;
    private final NumberSetting G = this.addSetting(new NumberSetting("Delay", "Extra ticks to wait once the crystal appears; 0 hits it on the first tick it exists", 0.0, 0.0, 10.0, 1.0));
    private final NumberSetting d = this.addSetting(new NumberSetting("Random Delay", "Adds up to this many more ticks at random to each hit", 0.0, 0.0, 5.0, 1.0));
    private final NumberSetting Y = this.addSetting(new NumberSetting("Hit Window", "Ticks your crosshair has to reach a new crystal before it is left alone", 8.0, 1.0, 40.0, 1.0));
    private final NumberSetting L = this.addSetting(new NumberSetting("Range", "Hit reach in blocks, capped by your real reach", 3.0, 1.0, 6.0, 0.1));
    private final BooleanSetting D = this.addSetting(new BooleanSetting("Anti Suicide", "Leave a crystal alone when its blast would kill you", true));
    private static final boolean b;
    private static Supplier<CrystalTaps> F;
    private static Supplier<CrystalTaps> J;
    private CrystalTaps O;
    private final View W = new View();
    private class_746 M;
    private class_638 T;
    private class_2338 m;
    private String h = "Place a crystal";
    private String S = "";

    public CrystalTap() {
        super("Crystal Tap", "Hits your crystal the moment it shows up", Category.COMBAT, -1);
        w = this;
    }

    @Override
    public String getStatus() {
        return this.isEnabled() ? this.h : "";
    }

    @Override
    public Module.TickPhase getTickPhase() {
        return Module.TickPhase.INTENT;
    }

    @Override
    public Set<NetworkImpact> getNetworkImpacts() {
        return Set.of(NetworkImpact.VANILLA_INPUT, NetworkImpact.SERVER_STATE_MODIFYING);
    }

    public static void useStarting(class_746 class_7462, class_1268 class_12682, class_3965 class_39652) {
        CrystalTap crystalTap = w;
        if (crystalTap == null) {
            return;
        }
        crystalTap.m = null;
        if (!crystalTap.isRuntimeActive() || class_7462 != CrystalTap.mc.field_1724 || InteractionController.automatedInteraction() || !class_7462.method_5998(class_12682).method_31574(class_1802.field_8301)) {
            return;
        }
        class_2680 class_26802 = CrystalTap.mc.field_1687.method_8320(class_39652.method_17777());
        if (class_26802.method_27852(class_2246.field_10540) || class_26802.method_27852(class_2246.field_9987)) {
            crystalTap.m = class_39652.method_17777().method_10062();
        }
    }

    public static void useFinished(class_1269 class_12692) {
        CrystalTap crystalTap = w;
        if (crystalTap == null || crystalTap.m == null) {
            return;
        }
        class_2338 class_23382 = crystalTap.m;
        crystalTap.m = null;
        if (!crystalTap.isRuntimeActive() || !class_12692.method_23665()) {
            return;
        }
        CrystalTaps crystalTaps = crystalTap.X();
        if (crystalTaps == null) {
            return;
        }
        crystalTaps.placed(class_23382, CrystalTap.mc.field_1724.field_6012, ((Double)crystalTap.G.getValue()).intValue(), ((Double)crystalTap.d.getValue()).intValue());
        crystalTap.l("Waiting for the crystal");
    }

    public static boolean interceptManualUse() {
        CrystalTap crystalTap = w;
        if (crystalTap == null || !crystalTap.isRuntimeActive()) {
            return false;
        }
        CrystalTaps crystalTaps = crystalTap.J();
        return crystalTaps != null && !crystalTaps.isEmpty() && crystalTap.M == CrystalTap.mc.field_1724 && crystalTap.T == CrystalTap.mc.field_1687 && crystalTaps.next(crystalTap.W, CrystalTap.mc.field_1724) != null;
    }

    @Override
    public void onTick() {
        CrystalTaps crystalTaps;
        if (!this.isInGame()) {
            this.J();
            return;
        }
        if (this.M != CrystalTap.mc.field_1724 || this.T != CrystalTap.mc.field_1687) {
            this.J();
            this.M = CrystalTap.mc.field_1724;
            this.T = CrystalTap.mc.field_1687;
        }
        if ((crystalTaps = this.X()) == null) {
            this.J();
            this.l("Waiting for the feature to load");
            return;
        }
        boolean bl = CrystalTap.mc.field_1761.method_2923();
        CrystalTaps.Tap tap = crystalTaps.isEmpty() ? null : crystalTaps.next(this.W, CrystalTap.mc.field_1724);
        crystalTaps.mined(bl);
        if (tap == null) {
            if (crystalTaps.isEmpty()) {
                this.l("Place a crystal");
            }
            return;
        }
        double d = InteractionController.effectiveRange((Double)this.L.getValue());
        InteractionController.requestTracked(this, (class_1297)tap.crystal(), d, false, () -> crystalTaps.rejection(this.W, CrystalTap.mc.field_1724, tap.crystal()) == null, 1, () -> this.z(crystalTaps, tap), string -> this.l("Waiting: " + string));
    }

    private void z(CrystalTaps crystalTaps, CrystalTaps.Tap tap) {
        long l = crystalTaps.finish(tap.base(), CrystalTap.mc.field_1724.field_6012);
        this.l("Hit");
        LarpLog.debug("CrystalTap", "Hit crystal {} on {}, {} ticks after placing it", tap.crystal().method_5628(), tap.base().method_23854(), l);
    }

    private CrystalTaps X() {
        if (b) {
            return F == null ? null : F.get();
        }
        if (this.O == null) {
            this.O = new CrystalTapFactory();
        }
        return this.O;
    }

    private CrystalTaps J() {
        return b ? (J == null ? null : J.get()) : this.O;
    }

    public static void useStreamedTaps(Supplier<CrystalTaps> supplier, Supplier<CrystalTaps> supplier2) {
        if (!b) {
            throw new IllegalStateException("The streamed Crystal Tap host requires its bootstrap marker");
        }
        F = Objects.requireNonNull(supplier);
        J = Objects.requireNonNull(supplier2);
    }

    private void l(String string) {
        this.h = string;
        if (string.equals(this.S)) {
            return;
        }
        this.S = string;
        LarpLog.debug("CrystalTap", "Status: {}", string);
    }

    private void J() {
        CrystalTaps crystalTaps = this.J();
        if (crystalTaps != null) {
            crystalTaps.clear();
        }
        InteractionController.cancel(this);
        this.m = null;
        this.M = null;
        this.T = null;
        this.h = "Place a crystal";
    }

    @Override
    public void onEnable() {
        this.J();
        LarpLog.info("CrystalTap", "Enabled; hits your own placed crystals with the native attack on your real look", new Object[0]);
    }

    @Override
    public void onDisable() {
        this.J();
        LarpLog.debug("CrystalTap", "Disabled; tracked placements cleared", new Object[0]);
    }

    static {
        b = CrystalTap.class.getResource("/larp-visuals-streamed.marker") != null;
    }

    private final class View
    implements CrystalTaps.Host {
        private View() {
        }

        @Override
        public int hitWindow() {
            return ((Double)CrystalTap.this.Y.getValue()).intValue();
        }

        @Override
        public double range() {
            return (Double)CrystalTap.this.L.getValue();
        }

        @Override
        public boolean antiSuicide() {
            return (Boolean)CrystalTap.this.D.getValue();
        }

        @Override
        public void show(String string) {
            CrystalTap.this.l(string);
        }
    }
}

