/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.larpclient.loader.features.combat.ReachFactory
 *  net.minecraft.class_1297
 *  net.minecraft.class_1324
 *  net.minecraft.class_1799
 *  net.minecraft.class_1802
 *  net.minecraft.class_746
 *  net.minecraft.server.MinecraftServer
 */
package com.larpclient.module.modules.combat;

import com.larpclient.control.InteractionController;
import com.larpclient.loader.RangeLease;
import com.larpclient.loader.features.combat.ReachFactory;
import com.larpclient.module.Category;
import com.larpclient.module.Module;
import com.larpclient.module.NetworkImpact;
import com.larpclient.module.setting.BooleanSetting;
import com.larpclient.module.setting.ModeSetting;
import com.larpclient.module.setting.NumberSetting;
import java.util.Objects;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.class_1297;
import net.minecraft.class_1324;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_746;
import net.minecraft.server.MinecraftServer;

public class Reach
extends Module {
    private final NumberSetting O = this.addSetting(new NumberSetting("Combat", "Combat interaction range", 3.5, 3.0, 6.0, 0.1));
    private final NumberSetting l = this.addSetting(new NumberSetting("Block", "Block interaction range", 4.5, 4.5, 8.0, 0.1));
    private final ModeSetting R = this.addSetting(new ModeSetting("Mode", "Fixed or nearby-target-limited range", "Normal", "Normal", "Dynamic"));
    private final BooleanSetting f = this.addSetting(new BooleanSetting("OnlySword", "Only while holding a supported weapon (includes axes, trident and mace)", false));
    private static Reach T;
    private static final boolean w;
    private static Supplier<RangeLease> s;
    private static Supplier<RangeLease> x;
    private RangeLease u;

    @Override
    public Set<NetworkImpact> getNetworkImpacts() {
        return Set.of(NetworkImpact.SERVER_STATE_MODIFYING);
    }

    public Reach() {
        super("Reach", "Changes how far you can hit and reach blocks", Category.COMBAT, -1);
        T = this;
    }

    public static Reach getInstance() {
        return T;
    }

    public static boolean holdingWeapon() {
        class_746 class_7462 = Reach.getMc().field_1724;
        if (class_7462 == null) {
            return false;
        }
        class_1799 class_17992 = class_7462.method_6047();
        return class_17992.method_31574(class_1802.field_8091) || class_17992.method_31574(class_1802.field_8528) || class_17992.method_31574(class_1802.field_8371) || class_17992.method_31574(class_1802.field_8845) || class_17992.method_31574(class_1802.field_8802) || class_17992.method_31574(class_1802.field_22022) || class_17992.method_31574(class_1802.field_8406) || class_17992.method_31574(class_1802.field_8062) || class_17992.method_31574(class_1802.field_8475) || class_17992.method_31574(class_1802.field_8825) || class_17992.method_31574(class_1802.field_8556) || class_17992.method_31574(class_1802.field_22025) || class_17992.method_31574(class_1802.field_8547) || class_17992.method_31574(class_1802.field_49814);
    }

    private boolean E() {
        return this.isInGame();
    }

    private boolean H() {
        return this.isRuntimeActive() && this.E() && ((Boolean)this.f.getValue() == false || Reach.holdingWeapon());
    }

    @Override
    public String getStatus() {
        return this.H() ? "Configured range active" : "Waiting for player or weapon condition";
    }

    @Override
    public void onTick() {
        RangeLease rangeLease;
        RangeLease rangeLease2 = rangeLease = this.isRuntimeActive() ? this.U() : null;
        if (!this.H() || rangeLease == null) {
            this.z();
            return;
        }
        rangeLease.apply(Reach.mc.field_1724, Reach.mc.field_1687, (Double)this.O.getValue(), (Double)this.l.getValue(), this.R.is("Dynamic"), (MinecraftServer)mc.method_1576());
    }

    @Override
    public void onDisable() {
        this.z();
    }

    private void z() {
        RangeLease rangeLease = this.Q();
        if (rangeLease != null) {
            rangeLease.release();
        }
    }

    public void beforeServerAttribute(class_1324 class_13242) {
        RangeLease rangeLease = this.Q();
        if (rangeLease != null) {
            rangeLease.serverAttribute(class_13242);
        }
    }

    private RangeLease U() {
        if (w) {
            return s == null ? null : s.get();
        }
        if (this.u == null) {
            this.u = new ReachFactory();
        }
        return this.u;
    }

    private RangeLease Q() {
        return w ? (x == null ? null : x.get()) : this.u;
    }

    public static void useStreamedLease(Supplier<RangeLease> supplier, Supplier<RangeLease> supplier2) {
        if (!w) {
            throw new IllegalStateException("The streamed Reach host requires its bootstrap marker");
        }
        s = Objects.requireNonNull(supplier);
        x = Objects.requireNonNull(supplier2);
    }

    public double getCombatRange() {
        return Reach.getMc().field_1724 == null ? 3.0 : Reach.getMc().field_1724.method_55755();
    }

    public double getCombatRangeValue() {
        return this.getCombatRange();
    }

    public double getAdjustedRange() {
        return this.getCombatRange();
    }

    public double getBlockRange() {
        return Reach.getMc().field_1724 == null ? 4.5 : Reach.getMc().field_1724.method_55754();
    }

    public boolean shouldAllowAttack(class_1297 class_12972) {
        return InteractionController.eligible(class_12972, this.getCombatRange());
    }

    static {
        w = Reach.class.getResource("/larp-visuals-streamed.marker") != null;
    }
}

