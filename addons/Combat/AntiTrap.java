/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.larpclient.loader.features.combat.AntiTrapFactory
 *  net.minecraft.class_1657
 *  net.minecraft.class_1802
 *  net.minecraft.class_2338
 *  net.minecraft.class_243
 */
package com.larpclient.module.modules.combat;

import com.larpclient.control.CameraState;
import com.larpclient.control.PlacementControl;
import com.larpclient.control.RotationController;
import com.larpclient.loader.TrapDenial;
import com.larpclient.loader.features.combat.AntiTrapFactory;
import com.larpclient.module.setting.BooleanSetting;
import com.larpclient.render.LarpLog;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;
import net.minecraft.class_1657;
import net.minecraft.class_1802;
import net.minecraft.class_2338;
import net.minecraft.class_243;

public final class AntiTrap
extends PlacementControl.PlacementModule {
    private static AntiTrap W;
    private static final boolean f;
    private static Supplier<TrapDenial> S;
    private final BooleanSetting G = this.flag("Only On Ground", "Wait while jumping or falling, since the trap cells move with you", true);
    private Object o;
    private Object B;
    private Object J;
    private Object r;
    private int p;
    private int j;
    private class_2338 T;

    public AntiTrap() {
        super("AntiTrap", "Places end crystals next to you so people can't trap you", 1);
        W = this;
        this.rotation.onChange(string -> {
            PlacementControl.cancel(this);
            this.e();
        });
    }

    public static AntiTrap getInstance() {
        return W;
    }

    private boolean K(class_2338 class_23383) {
        TrapDenial trapDenial = AntiTrap.r();
        if (trapDenial == null) {
            return false;
        }
        List<class_2338> list = trapDenial.feet((class_1657)AntiTrap.mc.field_1724);
        return trapDenial.bases(list).contains(class_23383) && trapDenial.crystalSpot(AntiTrap.mc.field_1687, class_23383) && trapDenial.covered(class_23383, trapDenial.trapCells(list)).stream().anyMatch(class_23382 -> trapDenial.open(AntiTrap.mc.field_1687, (class_2338)class_23382));
    }

    @Override
    protected void aim(float f, float f2) {
        if (!CameraState.canAcquire(CameraState.Owner.ANTITRAP)) {
            return;
        }
        super.aim(f, f2);
        if (RotationController.owns(RotationController.Owner.PLACEMENT)) {
            this.J = AntiTrap.mc.field_1724;
            this.r = AntiTrap.mc.field_1687;
            this.p = AntiTrap.mc.field_1724.field_6012;
            CameraState.acquire(CameraState.Owner.ANTITRAP);
        } else {
            this.e();
        }
    }

    private void e() {
        this.r = null;
        this.J = null;
        CameraState.release(CameraState.Owner.ANTITRAP);
    }

    public boolean wantsFreeView() {
        return !(!this.isRuntimeActive() || !this.rotation.is("Visible") || AntiTrap.mc.field_1724 == null || this.J != AntiTrap.mc.field_1724 || this.r != AntiTrap.mc.field_1687 || AntiTrap.mc.field_1724.field_6012 < this.p || AntiTrap.mc.field_1724.field_6012 - this.p > 1 || (Boolean)this.pauseUsing.getValue() != false && AntiTrap.mc.field_1724.method_6115() || (Boolean)this.pauseMining.getValue() != false && AntiTrap.mc.field_1690.field_1886.method_1434());
    }

    public float modelBodyYaw(float f) {
        if (!this.isRuntimeActive() || CameraState.owner() != CameraState.Owner.ANTITRAP || !RotationController.owns(RotationController.Owner.PLACEMENT)) {
            return f;
        }
        AntiTrap.mc.field_1724.method_5847(AntiTrap.mc.field_1724.method_36454());
        return AntiTrap.mc.field_1724.method_36454();
    }

    @Override
    public void onEnable() {
        super.onEnable();
        this.T = null;
        LarpLog.info("AntiTrap", "Trap denial active; opponents within {} blocks, only on ground={}", this.targetRange.getValue(), this.G.getValue());
    }

    @Override
    public void onDisable() {
        super.onDisable();
        this.T = null;
        this.B = null;
        this.o = null;
        this.e();
    }

    @Override
    public void onTick() {
        List<class_2338> list;
        List<class_2338> list2;
        List<class_2338> list3;
        PlacementControl.cancel(this);
        if (this.o != AntiTrap.mc.field_1687 || this.B != AntiTrap.mc.field_1724) {
            this.T = null;
            this.o = AntiTrap.mc.field_1687;
            this.B = AntiTrap.mc.field_1724;
        }
        if (!this.previewReady()) {
            return;
        }
        TrapDenial trapDenial = AntiTrap.r();
        if (trapDenial == null) {
            this.T = null;
            this.status("Waiting for the feature to load");
            return;
        }
        class_1657 class_16572 = this.target();
        if (class_16572 == null) {
            this.T = null;
            this.status("Waiting for an opponent in range");
            return;
        }
        if (((Boolean)this.G.getValue()).booleanValue() && !AntiTrap.mc.field_1724.method_24828()) {
            this.status("Waiting until you land");
            return;
        }
        if (PlacementControl.slot(class_1802.field_8301, (Boolean)this.autoSwitch.getValue()) == -1) {
            this.status("End crystals missing from hotbar");
            return;
        }
        if (this.T != null) {
            if (trapDenial.crystalSpot(AntiTrap.mc.field_1687, this.T) && AntiTrap.mc.field_1724.field_6012 - this.j < 10) {
                this.status("Waiting for crystal spawn");
                return;
            }
            if (trapDenial.crystalSpot(AntiTrap.mc.field_1687, this.T)) {
                LarpLog.info("AntiTrap", "No crystal appeared on {}; retrying", this.T.method_23854());
            }
            this.T = null;
        }
        if ((list3 = (list2 = trapDenial.trapCells(list = trapDenial.feet((class_1657)AntiTrap.mc.field_1724))).stream().filter(class_23382 -> trapDenial.open(AntiTrap.mc.field_1687, (class_2338)class_23382)).toList()).isEmpty()) {
            this.status(list2.stream().anyMatch(PlacementControl::replaceable) ? "Trap cells covered" : "Head cells and roof are already blocked");
            return;
        }
        class_243 class_2432 = AntiTrap.mc.field_1724.method_33571();
        List<class_2338> list4 = trapDenial.candidates(AntiTrap.mc.field_1687, list, list3, class_2432);
        if (list4.isEmpty()) {
            this.status(trapDenial.bases(list).stream().anyMatch(class_23382 -> trapDenial.crystalSpot(AntiTrap.mc.field_1687, (class_2338)class_23382)) ? "Crystal bases beside you cover no open trap cell" : "Stand beside obsidian or bedrock so crystals can cover your trap cells");
            return;
        }
        if (!this.ready()) {
            return;
        }
        for (class_2338 class_23383 : list4) {
            int n = trapDenial.covered(class_23383, list3).size();
            boolean bl2 = PlacementControl.requestUse(this, class_23383, class_1802.field_8301, (Double)this.range.getValue(), this.rotation.is("Visible"), (Boolean)this.autoSwitch.getValue(), () -> this.ready() && this.targetValid(class_16572) && this.K(class_23383), () -> true, bl -> {
                this.placementCompleted((boolean)bl);
                if (!bl.booleanValue()) {
                    return;
                }
                this.T = class_23383;
                this.j = AntiTrap.mc.field_1724.field_6012;
                LarpLog.info("AntiTrap", "Crystal placed on {} to cover {} open trap cells; nearest opponent {}", class_23383.method_23854(), n, class_16572.method_5477().getString());
            });
            if (!bl2) continue;
            this.status("Preparing crystal placement");
            return;
        }
        this.status("Crystal bases beside you are out of reach or hidden from view");
    }

    private static TrapDenial r() {
        return f ? (S == null ? null : S.get()) : AntiTrapFactory.LOCAL;
    }

    public static void useStreamedDenial(Supplier<TrapDenial> supplier) {
        if (!f) {
            throw new IllegalStateException("The streamed AntiTrap host requires its bootstrap marker");
        }
        S = Objects.requireNonNull(supplier);
    }

    static {
        f = AntiTrap.class.getResource("/larp-visuals-streamed.marker") != null;
    }
}

