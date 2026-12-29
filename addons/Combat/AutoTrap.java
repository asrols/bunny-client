/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.larpclient.loader.features.combat.TrapFactory
 *  net.minecraft.class_1657
 *  net.minecraft.class_1747
 *  net.minecraft.class_1792
 *  net.minecraft.class_1802
 *  net.minecraft.class_2338
 *  net.minecraft.class_2382
 *  net.minecraft.class_243
 *  net.minecraft.class_3532
 *  net.minecraft.class_3965
 */
package com.larpclient.module.modules.combat;

import com.larpclient.control.CameraState;
import com.larpclient.control.CombatServices;
import com.larpclient.control.PlacementControl;
import com.larpclient.control.PlacementPreview;
import com.larpclient.control.RotationController;
import com.larpclient.loader.TrapPlan;
import com.larpclient.loader.features.combat.TrapFactory;
import com.larpclient.module.setting.BooleanSetting;
import com.larpclient.module.setting.ModeSetting;
import com.larpclient.module.setting.NumberSetting;
import com.larpclient.module.setting.Setting;
import com.larpclient.render.LarpLog;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;
import net.minecraft.class_1657;
import net.minecraft.class_1747;
import net.minecraft.class_1792;
import net.minecraft.class_1802;
import net.minecraft.class_2338;
import net.minecraft.class_2382;
import net.minecraft.class_243;
import net.minecraft.class_3532;
import net.minecraft.class_3965;

/*
 * Duplicate member names - consider using --renamedupmembers true
 */
public final class AutoTrap
extends PlacementControl.PlacementModule
implements PlacementPreview.Source {
    private final PlacementPreview H;
    private static AutoTrap R;
    private static final boolean v;
    private static Supplier<TrapPlan> S;
    private static Supplier<TrapPlan> l;
    private final ModeSetting t;
    private final ModeSetting b;
    private final BooleanSetting L;
    private final ModeSetting K;
    private final BooleanSetting T;
    private final NumberSetting C;
    private final BooleanSetting M;
    private final NumberSetting x;
    private final NumberSetting P;
    private TrapPlan D;
    private TrapPlan Y;
    private class_1657 A;
    private Object s;
    private Object o;
    private class_2338 G;
    private int w;
    private class_243 Q;

    @Override
    public PlacementPreview placementPreview() {
        return this.H;
    }

    @Override
    public void onEnable() {
        super.onEnable();
        this.o();
        this.H.onEnable();
        LarpLog.info(this.getName(), "Placement mode={}; Legit preview={} ticks, delay={} ticks, turn cap={} degrees/s; Blatant uses direct turns and one native action per tick; mouse look stays free and movement stays manual", this.t.getValue(), this.x.getValue(), this.delay.getValue(), this.P.getValue());
    }

    @Override
    public void onDisable() {
        super.onDisable();
        this.o();
        this.H.clear();
    }

    private void o() {
        CameraState.release(CameraState.Owner.AUTOTRAP);
        TrapPlan trapPlan = this.B();
        if (trapPlan != null) {
            trapPlan.clear();
        }
        this.A = null;
        this.G = null;
        this.o = null;
        this.s = null;
        this.Q = null;
    }

    @Override
    protected void aim(float f, float f2) {
        if (!CameraState.canAcquire(CameraState.Owner.AUTOTRAP)) {
            return;
        }
        if (this.blatant()) {
            super.aim(f, f2);
        } else {
            TrapPlan trapPlan = this.o();
            if (trapPlan == null) {
                CameraState.release(CameraState.Owner.AUTOTRAP);
                return;
            }
            float[] fArray = trapPlan.turn(AutoTrap.mc.field_1724.field_6012, AutoTrap.mc.field_1724.method_36454(), AutoTrap.mc.field_1724.method_36455(), f, f2, (Double)this.P.getValue());
            RotationController.request(RotationController.Owner.PLACEMENT, fArray[0], fArray[1], 1.0);
        }
        if (RotationController.owns(RotationController.Owner.PLACEMENT)) {
            CameraState.acquire(CameraState.Owner.AUTOTRAP);
        } else {
            CameraState.release(CameraState.Owner.AUTOTRAP);
        }
    }

    public AutoTrap() {
        super("AutoTrap", "Traps people with smooth Legit aim or fast Blatant aim while you still look around freely", 6);
        AutoTrap autoTrap = this;
        this.H = CombatServices.placementPreview(this, setting -> autoTrap.addSetting(setting), 0.75, 0.35);
        this.t = this.addSetting(new ModeSetting("Mode", "Legit aims smoothly; Blatant aims directly every tick. Both keep your view free", "Legit", "Legit", "Blatant"));
        this.b = this.addSetting(new ModeSetting("Blocks", "Hotbar trap building material", "Obsidian", "Obsidian", "Crying Obsidian", "Ender Chest", "Stone", "Oak Planks", "Held Block"));
        this.L = this.flag("Only Standing", "Pause self trapping while standing on the ground", true);
        this.K = this.addSetting(new ModeSetting(this, "Trap Mode", "Lower perimeter, upper perimeter or full enclosure", "Full", new String[]{"Full", "Legs", "Head"}){

            @Override
            public String getDisplayName() {
                return "Trap Pattern";
            }
        });
        this.T = this.flag("Trap Predict", "Predict opponent displacement before choosing the trap footprint", false);
        this.C = this.number("Predict Ticks", "Ticks of displacement prediction", 2.0, 0.0, 10.0, 0.5);
        this.M = this.flag("Predict Sort", "Build blocks closest to the predicted opponent first", true);
        this.x = this.number("Placement Preview", "Ticks to show the next block before placing", 6.0, 2.0, 40.0, 1.0);
        this.P = this.number("Turn Speed", "Maximum player aim turn speed in degrees per second", 180.0, 30.0, 360.0, 15.0);
        this.t.onChange(string -> {
            PlacementControl.cancel(this);
            this.o();
            this.H.clear();
        });
        this.rotation.visibleWhen(() -> !this.blatant());
        this.rotation.onChange(string -> {
            PlacementControl.cancel(this);
            this.o();
        });
        this.delay.visibleWhen(() -> !this.blatant());
        this.x.visibleWhen(() -> !this.blatant());
        this.P.visibleWhen(() -> !this.blatant() && this.rotation.is("Visible"));
        R = this;
        this.C.visibleWhen(this.T::getValue);
        this.M.visibleWhen(this.T::getValue);
        this.L.visibleWhen(() -> false);
    }

    public boolean blatant() {
        return this.t.is("Blatant");
    }

    private boolean S() {
        return this.blatant() || this.rotation.is("Visible");
    }

    public boolean wantsFreeView() {
        TrapPlan trapPlan = this.B();
        return !(!this.isRuntimeActive() || !this.S() || AutoTrap.mc.field_1724 == null || this.s != AutoTrap.mc.field_1687 || this.o != AutoTrap.mc.field_1724 || !this.targetValid(this.A) || (trapPlan == null || trapPlan.selection() == null) && this.G == null || (Boolean)this.pauseUsing.getValue() != false && AutoTrap.mc.field_1724.method_6115() || (Boolean)this.pauseMining.getValue() != false && AutoTrap.mc.field_1690.field_1886.method_1434());
    }

    public float modelBodyYaw(float f) {
        if (!this.isRuntimeActive() || CameraState.owner() != CameraState.Owner.AUTOTRAP || !RotationController.owns(RotationController.Owner.PLACEMENT)) {
            return f;
        }
        AutoTrap.mc.field_1724.method_5847(AutoTrap.mc.field_1724.method_36454());
        return AutoTrap.mc.field_1724.method_36454();
    }

    public boolean actionReady(int n, boolean bl, boolean bl2) {
        if (this.blatant()) {
            return true;
        }
        if (!bl) {
            return false;
        }
        TrapPlan trapPlan = this.o();
        return trapPlan != null && trapPlan.ready(n, ((Double)this.x.getValue()).intValue(), bl2);
    }

    public List<Setting<?>> trapSettings() {
        return List.of(this.t, this.b, this.range, this.K);
    }

    public List<Setting<?>> advancedSettings() {
        return List.of(this.targetRange, this.rotation, this.autoSwitch, this.pauseUsing, this.pauseMining, this.delay, this.x, this.P, this.T, this.C, this.M, this.L);
    }

    private boolean i(class_2338 class_23382, class_1792 class_17922) {
        return PlacementControl.placementHit(class_23382, class_17922, (Double)this.range.getValue(), this.S()) != null;
    }

    public static AutoTrap getInstance() {
        return R;
    }

    public class_1792 trapItem() {
        return switch ((String)this.b.getValue()) {
            case "Crying Obsidian" -> class_1802.field_22421;
            case "Ender Chest" -> class_1802.field_8466;
            case "Stone" -> class_1802.field_20391;
            case "Oak Planks" -> class_1802.field_8118;
            case "Held Block" -> {
                if (AutoTrap.mc.field_1724 != null && AutoTrap.mc.field_1724.method_6047().method_7909() instanceof class_1747) {
                    yield AutoTrap.mc.field_1724.method_6047().method_7909();
                }
                yield class_1802.field_8162;
            }
            default -> class_1802.field_8281;
        };
    }

    public List<class_2338> positions(class_1657 class_16572) {
        if (class_16572 == AutoTrap.mc.field_1724 && ((Boolean)this.L.getValue()).booleanValue() && class_16572.method_24828()) {
            return List.of();
        }
        TrapPlan trapPlan = this.o();
        if (trapPlan == null) {
            return List.of();
        }
        return trapPlan.positions(class_16572, AutoTrap.mc.field_1724.method_33571(), (String)this.K.getValue(), (Boolean)this.T.getValue() != false ? (Double)this.C.getValue() : 0.0, (Boolean)this.T.getValue() != false && (Boolean)this.M.getValue() != false);
    }

    private boolean E(TrapPlan trapPlan, class_1657 class_16572, class_2338 class_23382) {
        List<class_2338> list = this.positions(class_16572);
        return list.contains(class_23382) || trapPlan.openRoof(list, (String)this.K.getValue()) && trapPlan.roofSupports(list, AutoTrap.mc.field_1724.method_33571()).contains(class_23382);
    }

    @Override
    public void onTick() {
        class_2338 class_233832;
        class_2338 class_23384;
        this.H.select(null);
        PlacementControl.cancel(this);
        TrapPlan trapPlan = this.o();
        if (trapPlan == null) {
            this.o();
            this.status("Waiting for the feature to load");
            return;
        }
        if (trapPlan != this.Y) {
            if (this.Y != null) {
                this.o();
            }
            this.Y = trapPlan;
        }
        if (!this.previewReady()) {
            trapPlan.clear();
            return;
        }
        if (this.S() && CameraState.owner() != CameraState.Owner.NONE && CameraState.owner() != CameraState.Owner.AUTOTRAP) {
            trapPlan.clear();
            this.status("Waiting for camera control");
            return;
        }
        if (this.s != AutoTrap.mc.field_1687 || this.o != AutoTrap.mc.field_1724 || this.Q != null && this.Q.method_1025(AutoTrap.mc.field_1724.method_73189()) > 64.0) {
            this.o();
        }
        this.s = AutoTrap.mc.field_1687;
        this.o = AutoTrap.mc.field_1724;
        this.Q = AutoTrap.mc.field_1724.method_73189();
        if (!this.targetValid(this.A)) {
            this.A = this.target();
            trapPlan.clear();
        }
        if (this.A == null) {
            this.status("Waiting for a target");
            return;
        }
        class_1792 class_17922 = this.trapItem();
        if (class_17922 == class_1802.field_8162 || PlacementControl.slot(class_17922, (Boolean)this.autoSwitch.getValue()) == -1) {
            trapPlan.clear();
            this.status("Trap blocks missing from hotbar");
            return;
        }
        if (this.G != null) {
            if (!PlacementControl.replaceable(this.G)) {
                this.G = null;
            } else {
                if (AutoTrap.mc.field_1724.field_6012 - this.w < 10) {
                    this.H.select(this.G);
                    this.status("Waiting for world update");
                    return;
                }
                this.G = null;
                trapPlan.clearPreview();
                this.status("Block update missing; previewing a retry");
            }
        }
        List<class_2338> list = this.positions(this.A);
        ArrayList<class_2338> arrayList = new ArrayList<class_2338>(list);
        if (trapPlan.openRoof(list, (String)this.K.getValue())) {
            arrayList.addAll(trapPlan.roofSupports(list, AutoTrap.mc.field_1724.method_33571()));
        }
        if ((class_23384 = trapPlan.selection()) == null || !arrayList.contains(class_23384) || !this.i(class_23384, class_17922)) {
            class_23384 = null;
            for (class_2338 class_233832 : arrayList) {
                if (!this.i(class_233832, class_17922)) continue;
                class_23384 = class_233832;
                break;
            }
        }
        if (class_23384 == null) {
            boolean bl2;
            trapPlan.clear();
            boolean bl3 = list.stream().noneMatch(PlacementControl::replaceable);
            boolean bl4 = bl2 = !this.K.is("Legs") && list.stream().filter(PlacementControl::replaceable).allMatch(class_23382 -> class_23382.method_10264() == list.stream().mapToInt(class_2382::method_10264).max().orElse(0));
            this.status(bl3 ? "Trap enclosure filled" : (bl2 ? "Roof needs a higher view; jump or move to expose a supported face" : "Move closer or around the target to reach the remaining trap faces"));
            return;
        }
        class_2338 class_23385 = class_23384;
        class_233832 = this.A;
        trapPlan.select(class_23385, class_233832, class_17922, AutoTrap.mc.field_1724.field_6012);
        this.H.select(class_23385);
        class_3965 class_39652 = PlacementControl.placementHit(class_23385, class_17922, (Double)this.range.getValue(), this.S());
        if (class_39652 == null) {
            trapPlan.clearPreview();
            return;
        }
        boolean bl5 = PlacementControl.requestPlace(this, class_23385, class_17922, (Double)this.range.getValue(), this.S(), (Boolean)this.autoSwitch.getValue(), () -> this.O((class_1657)class_233832, class_17922, trapPlan, class_23385), () -> {
            float[] fArray = RotationController.toward(AutoTrap.mc.field_1724.method_33571(), class_39652.method_17784());
            boolean bl = Math.abs(class_3532.method_15393((float)(fArray[0] - AutoTrap.mc.field_1724.method_36454()))) < 2.0f && Math.abs(fArray[1] - AutoTrap.mc.field_1724.method_36455()) < 2.0f;
            return (!this.S() || CameraState.owner() == CameraState.Owner.AUTOTRAP) && this.actionReady(AutoTrap.mc.field_1724.field_6012, this.ready(), bl);
        }, bl -> {
            this.placementCompleted((boolean)bl);
            if (bl.booleanValue()) {
                this.G = class_23385;
                this.w = AutoTrap.mc.field_1724.field_6012;
            } else {
                trapPlan.clearPreview();
            }
        });
        if (bl5) {
            this.status("Preparing trap placement");
        }
    }

    private TrapPlan o() {
        if (v) {
            return S == null ? null : S.get();
        }
        if (this.D == null) {
            this.D = new TrapFactory();
        }
        return this.D;
    }

    private TrapPlan B() {
        return v ? (l == null ? null : l.get()) : this.D;
    }

    public static void useStreamedPlan(Supplier<TrapPlan> supplier, Supplier<TrapPlan> supplier2) {
        if (!v) {
            throw new IllegalStateException("The streamed AutoTrap host requires its bootstrap marker");
        }
        S = Objects.requireNonNull(supplier);
        l = Objects.requireNonNull(supplier2);
    }

    private /* synthetic */ boolean O(class_1657 class_16572, class_1792 class_17922, TrapPlan trapPlan, class_2338 class_23382) {
        return this.previewReady() && this.A == class_16572 && this.targetValid(class_16572) && this.trapItem() == class_17922 && this.E(trapPlan, class_16572, class_23382);
    }

    static {
        v = AutoTrap.class.getResource("/larp-visuals-streamed.marker") != null;
    }
}

