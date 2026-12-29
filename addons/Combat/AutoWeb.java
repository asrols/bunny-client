/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.larpclient.loader.features.combat.WebFactory
 *  net.minecraft.class_1657
 *  net.minecraft.class_1792
 *  net.minecraft.class_1802
 *  net.minecraft.class_2338
 */
package com.larpclient.module.modules.combat;

import com.larpclient.control.CameraState;
import com.larpclient.control.CombatServices;
import com.larpclient.control.PlacementControl;
import com.larpclient.control.PlacementPreview;
import com.larpclient.control.RotationController;
import com.larpclient.loader.WebPlan;
import com.larpclient.loader.features.combat.WebFactory;
import com.larpclient.module.modules.combat.AutoTrap;
import com.larpclient.module.setting.BooleanSetting;
import com.larpclient.module.setting.NumberSetting;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;
import net.minecraft.class_1657;
import net.minecraft.class_1792;
import net.minecraft.class_1802;
import net.minecraft.class_2338;

public final class AutoWeb
extends PlacementControl.PlacementModule
implements PlacementPreview.Source {
    private final PlacementPreview r;
    private static AutoWeb g;
    private static final boolean u;
    private static Supplier<WebPlan> b;
    private Object h;
    private Object S;
    private int n;
    private final BooleanSetting D;
    private final BooleanSetting d;
    private final BooleanSetting N;
    private final BooleanSetting Q;
    private final BooleanSetting J;
    private final NumberSetting W;
    private final BooleanSetting M;
    private final BooleanSetting p;

    @Override
    public PlacementPreview placementPreview() {
        return this.r;
    }

    @Override
    public void onEnable() {
        super.onEnable();
        this.r.onEnable();
    }

    @Override
    public void onDisable() {
        super.onDisable();
        this.r.clear();
        this.I();
    }

    public AutoWeb() {
        super("AutoWeb", "Places cobwebs on the people you fight");
        AutoWeb autoWeb = this;
        this.r = CombatServices.placementPreview(this, setting -> autoWeb.addSetting(setting), -1.0, -1.0);
        this.D = this.flag("Legs", "Place webs at the opponent's feet", true);
        this.d = this.flag("Head", "Place webs at the opponent's head", true);
        this.N = this.flag("Surround", "Web the lower perimeter", false);
        this.Q = this.flag("Upper Surround", "Web the upper perimeter", false);
        this.J = this.flag("Web Predict", "Predict movement unless the target is already in webs", false);
        this.W = this.number("Predict Ticks", "Ticks of displacement prediction", 2.0, 0.0, 10.0, 0.5);
        this.M = this.flag("Integrate With Trap", "Choose the footprint used by the active AutoTrap", false);
        this.p = this.flag("Auto Sign", "Use ordinary hotbar signs at head positions instead of head webs", false);
        g = this;
        this.W.visibleWhen(this.J::getValue);
        this.rotation.onChange(string -> {
            PlacementControl.cancel(this);
            this.I();
        });
    }

    public static AutoWeb getInstance() {
        return g;
    }

    @Override
    protected void aim(float f, float f2) {
        if (!CameraState.canAcquire(CameraState.Owner.AUTOWEB)) {
            return;
        }
        super.aim(f, f2);
        if (RotationController.owns(RotationController.Owner.PLACEMENT)) {
            this.h = AutoWeb.mc.field_1724;
            this.S = AutoWeb.mc.field_1687;
            this.n = AutoWeb.mc.field_1724.field_6012;
            CameraState.acquire(CameraState.Owner.AUTOWEB);
        } else {
            this.I();
        }
    }

    private void I() {
        this.S = null;
        this.h = null;
        CameraState.release(CameraState.Owner.AUTOWEB);
    }

    public boolean wantsFreeView() {
        return !(!this.isRuntimeActive() || !this.rotation.is("Visible") || AutoWeb.mc.field_1724 == null || this.h != AutoWeb.mc.field_1724 || this.S != AutoWeb.mc.field_1687 || AutoWeb.mc.field_1724.field_6012 < this.n || AutoWeb.mc.field_1724.field_6012 - this.n > 1 || (Boolean)this.pauseUsing.getValue() != false && AutoWeb.mc.field_1724.method_6115() || (Boolean)this.pauseMining.getValue() != false && AutoWeb.mc.field_1690.field_1886.method_1434());
    }

    public float modelBodyYaw(float f) {
        if (!this.isRuntimeActive() || CameraState.owner() != CameraState.Owner.AUTOWEB || !RotationController.owns(RotationController.Owner.PLACEMENT)) {
            return f;
        }
        AutoWeb.mc.field_1724.method_5847(AutoWeb.mc.field_1724.method_36454());
        return AutoWeb.mc.field_1724.method_36454();
    }

    @Override
    public void onTick() {
        this.r.select(null);
        PlacementControl.cancel(this);
        boolean bl = this.ready();
        if (!(bl || this.r.enabled() && this.previewReady())) {
            return;
        }
        WebPlan webPlan = AutoWeb.H();
        if (webPlan == null) {
            this.status("Waiting for the feature to load");
            return;
        }
        class_1657 class_16572 = this.target();
        if (class_16572 == null) {
            this.status("Waiting for a target");
            return;
        }
        List<class_2338> list = webPlan.feet(class_16572, AutoWeb.mc.field_1687, (Boolean)this.J.getValue() != false ? (Double)this.W.getValue() : 0.0);
        AutoTrap autoTrap = AutoTrap.getInstance();
        if (((Boolean)this.M.getValue()).booleanValue() && autoTrap != null && autoTrap.isRuntimeActive()) {
            list = webPlan.trapFeet(list, autoTrap.positions(class_16572));
        }
        class_1792 class_17922 = (Boolean)this.p.getValue() != false ? webPlan.sign(AutoWeb.mc.field_1724) : null;
        WebPlan.Cells cells = webPlan.cells(list, (Boolean)this.D.getValue(), (Boolean)this.d.getValue(), (Boolean)this.N.getValue(), (Boolean)this.Q.getValue(), class_17922 != null);
        if (PlacementControl.slot(class_1802.field_8786, (Boolean)this.autoSwitch.getValue()) != -1) {
            for (class_2338 class_23382 : cells.webs()) {
                if (!(bl ? this.place(class_23382, class_1802.field_8786, class_16572) : this.previewPlacement(class_23382, class_1802.field_8786))) continue;
                this.r.select(class_23382);
                if (bl) {
                    this.status("Preparing web placement");
                }
                return;
            }
        }
        if (class_17922 != null) {
            for (class_2338 class_23382 : cells.signs()) {
                if (!(bl ? this.place(class_23382, class_17922, class_16572) : this.previewPlacement(class_23382, class_17922))) continue;
                this.r.select(class_23382);
                if (bl) {
                    this.status("Preparing sign placement");
                }
                return;
            }
        }
        this.status((String)(PlacementControl.slot(class_1802.field_8786, (Boolean)this.autoSwitch.getValue()) == -1 ? "Cobwebs missing from hotbar" : "No reachable empty web position: " + PlacementControl.rejection(this)));
    }

    private static WebPlan H() {
        return u ? (b == null ? null : b.get()) : WebFactory.LOCAL;
    }

    public static void useStreamedPlan(Supplier<WebPlan> supplier) {
        if (!u) {
            throw new IllegalStateException("The streamed AutoWeb host requires its bootstrap marker");
        }
        b = Objects.requireNonNull(supplier);
    }

    static {
        u = AutoWeb.class.getResource("/larp-visuals-streamed.marker") != null;
    }
}

