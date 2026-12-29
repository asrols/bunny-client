/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.larpclient.loader.features.combat.AutoCrystalFactory
 *  net.minecraft.class_1294
 *  net.minecraft.class_1299
 *  net.minecraft.class_1309
 *  net.minecraft.class_2338
 *  net.minecraft.class_2350
 *  net.minecraft.class_2350$class_2351
 *  net.minecraft.class_238
 *  net.minecraft.class_2382
 *  net.minecraft.class_243
 *  net.minecraft.class_2663
 *  net.minecraft.class_5134
 *  net.minecraft.class_638
 *  net.minecraft.class_746
 *  net.minecraft.class_8143
 */
package com.larpclient.module.modules.combat;

import com.larpclient.control.CameraReturn;
import com.larpclient.control.CameraState;
import com.larpclient.control.CombatServices;
import com.larpclient.control.InteractionController;
import com.larpclient.control.PlacementPreview;
import com.larpclient.loader.CrystalPlanner;
import com.larpclient.loader.features.combat.AutoCrystalFactory;
import com.larpclient.module.Category;
import com.larpclient.module.Module;
import com.larpclient.module.NetworkImpact;
import com.larpclient.module.setting.BooleanSetting;
import com.larpclient.module.setting.ModeSetting;
import com.larpclient.module.setting.NumberSetting;
import com.larpclient.module.setting.Setting;
import com.larpclient.render.LarpLog;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.class_1294;
import net.minecraft.class_1299;
import net.minecraft.class_1309;
import net.minecraft.class_2338;
import net.minecraft.class_2350;
import net.minecraft.class_238;
import net.minecraft.class_2382;
import net.minecraft.class_243;
import net.minecraft.class_2663;
import net.minecraft.class_5134;
import net.minecraft.class_638;
import net.minecraft.class_746;
import net.minecraft.class_8143;

public final class AutoCrystal
extends Module
implements PlacementPreview.Source {
    private final PlacementPreview K;
    private class_746 F;
    private class_638 AH;
    private final NumberSetting h = this.a("Range", "Maximum crystal interaction distance", 4.5, 2.0, 6.0, 0.5);
    private final NumberSetting d = this.a("Target Range", "Search distance for opponents", 10.0, 2.0, 16.0, 1.0);
    private final NumberSetting W = this.a("Break Delay", "Ticks between executed attacks", 2.0, 0.0, 10.0, 1.0);
    private final NumberSetting r = this.a("Place Delay", "Ticks between placement attempts", 2.0, 0.0, 10.0, 1.0);
    private final NumberSetting AD = this.a("Min Damage", "Minimum estimated target damage in HP; a hit that kills or pops always qualifies", 4.0, 0.0, 20.0, 0.5);
    private final NumberSetting i = this.a("Face Place Health", "Once a target's health and absorption fall to this, crystals down to 1.5 HP qualify; 0 turns it off", 8.0, 0.0, 36.0, 0.5);
    private final NumberSetting AB = this.a("Predict Ticks", "Score new crystals and obsidian against where a moving target will be after this many ticks", 2.0, 0.0, 10.0, 1.0);
    private final NumberSetting O = this.a("Max Self Damage", "Maximum estimated self damage in HP", 6.0, 0.0, 36.0, 0.5);
    private final BooleanSetting N = this.g("Anti Self", "Reject excessive or lethal estimated self damage", true);
    private final BooleanSetting AE = this.g("Players", "Target other survival players", true);
    private final BooleanSetting A = this.g("Mobs", "Also target hostile mobs for combat or testing", false);
    private final BooleanSetting u = this.g("Auto Switch", "Use hotbar crystals and restore the selected slot", true);
    private final BooleanSetting n = this.g("Pause Using Item", "Pause while eating, drinking or using an item", true);
    private final BooleanSetting AO = this.g("Place", "Place crystals on existing obsidian or bedrock", true);
    private final BooleanSetting U = this.g("Place Obsidian", "Place an obsidian base first when no existing base is good enough", true);
    private final ModeSetting An = this.addSetting(new ModeSetting("Obsidian Mode", "Best places obsidian when no base qualifies, or when a new one kills or adds Obsidian Gain; Lethal only where its crystal kills or pops; Damage only when no existing base qualifies", "Best", "Best", "Lethal", "Damage"));
    private final NumberSetting G = this.a("Obsidian Gain", "Extra target damage in HP a new obsidian base must add over the best existing base", 3.0, 0.0, 20.0, 0.5);
    private final NumberSetting L = this.a("Obsidian Delay", "Ticks after placing obsidian before the crystal goes on it", 1.0, 0.0, 10.0, 1.0);
    private final BooleanSetting Y = this.g("Break", "Attack crystals that can damage a target", true);
    private final BooleanSetting Ay = this.g("D-Tap", "Time crystals to the target's hit windows: one right after a hit, the next on the tick that window ends", false);
    private final BooleanSetting k = this.g("Launch Hit", "Hit a grounded target with your held item so it flies up over the obsidian, then blow the crystal under it at the top of the flight", true);
    private final BooleanSetting f = this.g("Ping Compensation", "Send the window-end crystal early by your ping so it lands as the window ends", true);
    private final NumberSetting D = this.a("Window Offset", "Extra ticks to wait after a window ends; raise it if second crystals deal almost nothing, lower it if they land late", 0.0, -3.0, 3.0, 1.0);
    private final BooleanSetting A1 = this.g("Chain Crystals", "Keep crystaling after the hit: blow crystals that keep the target in the air, wait for a falling target, and retry refused crystals sooner, instead of waiting for your attack charge", true);
    private final BooleanSetting T = this.g("Lift Crystals", "Spend an extra crystal inside a window when its push keeps the target high enough for a stronger window-end crystal", true);
    private final ModeSetting x = this.addSetting(new ModeSetting("Rotation", "Visible turns the player while your camera stays free; Crosshair waits for your aim", "Visible", "Visible", "Crosshair"));
    private final NumberSetting A0 = this.a("Turn Speed", "Maximum visible turn in degrees per tick; 180 leaves it to the Kill Aura Sloth engine", 180.0, 5.0, 180.0, 5.0);
    private final NumberSetting M = this.a("Aim Hold", "Consecutive aligned ticks before acting", 1.0, 1.0, 5.0, 1.0);
    private final NumberSetting p = this.a("Place Range", "Placement reach, capped by Range and native block reach", 4.5, 2.0, 6.0, 0.5);
    private final NumberSetting t = this.a("Break Range", "Attack reach, capped by Range and native entity reach", 3.0, 2.0, 6.0, 0.5);
    private final NumberSetting Av = this.a("Scan Interval", "Ticks to retain a valid selected action before rescoring", 2.0, 1.0, 10.0, 1.0);
    private final NumberSetting Ai = this.a("Response Timeout", "Ticks to wait for server crystal spawn or removal before retrying", 10.0, 2.0, 40.0, 1.0);
    private final BooleanSetting P = this.g("Pause Weakness", "Pause placement too when weakness prevents crystal attacks", true);
    private final BooleanSetting H = this.g("Pause On Kill", "Stop placing and breaking after a nearby opponent dies, so explosions spare their drops", false);
    private final NumberSetting S = this.a("Kill Pause", "Seconds to stay paused after a kill", 10.0, 1.0, 60.0, 1.0);
    private final BooleanSetting Q = this.g("Work with Crystal", "Start while holding an end crystal", true);
    private final BooleanSetting s = this.g("Work with Sword", "Start while holding a sword", true);
    private final BooleanSetting A6 = this.g("Work with Totem", "Start while holding a totem", true);
    private final BooleanSetting v = this.g("Work with Fist", "Start with an empty main hand", true);
    private final NumberSetting Ac = this.L("Switch Delay Min", 1.0);
    private final NumberSetting J = this.L("Switch Delay Max", 50.0);
    private final NumberSetting z = this.L("Place Delay Min", 50.0);
    private final NumberSetting b = this.L("Place Delay Max", 100.0);
    private final NumberSetting j = this.L("Break Delay Min", 50.0);
    private final NumberSetting AS = this.L("Break Delay Max", 100.0);
    private final BooleanSetting C = this.g("Swap Back", "Restore your starting slot after releasing use", true);
    private final NumberSetting Ak = this.L("Swap Back Delay Min", 50.0);
    private final NumberSetting Ae = this.L("Swap Back Delay Max", 100.0);
    private static final double[][] w = new double[][]{{0.5, 0.5}, {0.15, 0.15}, {0.15, 0.85}, {0.85, 0.15}, {0.85, 0.85}};
    private static final class_2350[] g = new class_2350[]{class_2350.field_11036, class_2350.field_11043, class_2350.field_11035, class_2350.field_11039, class_2350.field_11034, class_2350.field_11033};
    public static final double FACE_PLACE_DAMAGE = 1.5;
    public static final double HIGHLIGHT_HOLD = 1.5;
    public static final double HIGHLIGHT_FADE = 0.75;
    public static final int LAUNCH_FIRST = 2;
    public static final int LAUNCH_LAST = 9;
    private static final double AY = 40.0;
    private static final boolean l = AutoCrystal.class.getResource("/larp-visuals-streamed.marker") != null;
    private static Supplier<CrystalPlanner> c;
    private static Supplier<CrystalPlanner> AQ;
    private CrystalPlanner B;
    private final View m = new View();
    private String R = "";
    private static AutoCrystal AZ;
    private String o = "Waiting for a target";

    @Override
    public PlacementPreview placementPreview() {
        return this.K;
    }

    public CameraReturn returnTurn() {
        CrystalPlanner crystalPlanner = this.H();
        return crystalPlanner == null ? null : crystalPlanner.returnTurn();
    }

    public double returnSpeed() {
        return Math.min(40.0, (Double)this.A0.getValue());
    }

    public static AutoCrystal getInstance() {
        return AZ;
    }

    public List<Setting<?>> actionSettings() {
        return List.of(this.AO, this.Y, this.h, this.p, this.t, this.r, this.W, this.Ai, this.Av, this.u);
    }

    public List<Setting<?>> supportSettings() {
        return List.of(this.U, this.An, this.G, this.L);
    }

    public List<Setting<?>> dTapSettings() {
        return List.of(this.k, this.Ay, this.A1, this.T, this.f, this.D);
    }

    public List<Setting<?>> targetSettings() {
        return List.of(this.AE, this.A, this.d, this.AB);
    }

    public List<Setting<?>> aimSettings() {
        return List.of(this.x, this.A0, this.M);
    }

    public List<Setting<?>> safetySettings() {
        return List.of(this.AD, this.i, this.N, this.O, this.n, this.P, this.H, this.S);
    }

    public AutoCrystal() {
        super("AutoCrystal", "Places and breaks end crystals for you", Category.COMBAT, -1);
        AZ = this;
        this.A0.visibleWhen(() -> this.x.is("Visible"));
        this.p.visibleWhen(this.AO::getValue);
        this.r.visibleWhen(this.AO::getValue);
        this.U.visibleWhen(this.AO::getValue);
        this.An.visibleWhen(() -> (Boolean)this.AO.getValue() != false && (Boolean)this.U.getValue() != false);
        this.G.visibleWhen(() -> (Boolean)this.AO.getValue() != false && (Boolean)this.U.getValue() != false && this.An.is("Best"));
        this.L.visibleWhen(() -> (Boolean)this.AO.getValue() != false && (Boolean)this.U.getValue() != false);
        this.t.visibleWhen(this.Y::getValue);
        this.W.visibleWhen(this.Y::getValue);
        this.O.visibleWhen(this.N::getValue);
        this.S.visibleWhen(this.H::getValue);
        for (Setting setting2 : List.of(this.f, this.D, this.A1)) {
            setting2.visibleWhen(this.Ay::getValue);
        }
        this.T.visibleWhen(() -> (Boolean)this.Ay.getValue() != false && (Boolean)this.A1.getValue() != false);
        for (BooleanSetting booleanSetting : List.of(this.Ay, this.A1, this.T)) {
            booleanSetting.onChange(bl -> {
                CrystalPlanner crystalPlanner = this.H();
                if (crystalPlanner != null) {
                    crystalPlanner.dTapChanged(this.m);
                } else {
                    InteractionController.cancel(this);
                }
            });
        }
        this.k.onChange(bl -> {
            CrystalPlanner crystalPlanner = this.H();
            if (crystalPlanner != null) {
                crystalPlanner.launchHitChanged(this.m);
            } else {
                InteractionController.cancel(this);
            }
        });
        this.H.onChange(bl -> {
            CrystalPlanner crystalPlanner = this.H();
            if (!bl.booleanValue() && crystalPlanner != null) {
                crystalPlanner.killPauseOff();
            }
        });
        this.x.onChange(string -> {
            CrystalPlanner crystalPlanner = this.H();
            if (crystalPlanner != null) {
                crystalPlanner.rotationChanged(this.m);
            } else {
                InteractionController.cancel(this);
                CameraState.release(CameraState.Owner.AUTOCRYSTAL);
            }
        });
        for (Setting setting2 : List.of(this.Q, this.s, this.A6, this.v, this.Ac, this.J, this.z, this.b, this.j, this.AS, this.C, this.Ak, this.Ae)) {
            setting2.visibleWhen(() -> false);
        }
        AutoCrystal autoCrystal = this;
        this.K = CombatServices.placementPreview(this, setting -> autoCrystal.addSetting(setting), 1.5, 0.75, true);
    }

    private NumberSetting a(String string, String string2, double d, double d2, double d3, double d4) {
        return this.addSetting(new NumberSetting(string, string2, d, d2, d3, d4));
    }

    private BooleanSetting g(String string, String string2, boolean bl) {
        return this.addSetting(new BooleanSetting(string, string2, bl));
    }

    private NumberSetting L(String string, double d) {
        return this.a(string, "Random delay endpoint in milliseconds; reversed endpoints are ordered automatically", d, 0.0, 500.0, 1.0);
    }

    public static long sampleDelay(double d, double d2, double d3) {
        long l = Math.round(Math.min(d, d2));
        long l2 = Math.round(Math.max(d, d2));
        return l + Math.min(l2 - l, (long)(Math.clamp(d3, 0.0, 1.0) * (double)(l2 - l + 1L)));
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
        this.f();
        this.K.onEnable();
        Object[] objectArray = new Object[9];
        objectArray[0] = this.x.getValue();
        objectArray[1] = ((Double)this.A0.getValue()).intValue();
        objectArray[2] = this.d.getValue();
        objectArray[3] = this.p.getValue();
        objectArray[4] = this.t.getValue();
        objectArray[5] = this.AD.getValue();
        objectArray[6] = (Boolean)this.U.getValue() != false ? this.An.getValue() : "off";
        Object object = objectArray[7] = (Boolean)this.k.getValue() != false ? "on" : "off";
        objectArray[8] = ((Boolean)this.Ay.getValue()).booleanValue() ? "on, chain " + (((Boolean)this.A1.getValue()).booleanValue() ? (((Boolean)this.T.getValue()).booleanValue() ? "with lifts" : "without lifts") : "off") + ", ping compensation " + ((Boolean)this.f.getValue() != false ? "on" : "off") + ", offset " + ((Double)this.D.getValue()).intValue() : "off";
        LarpLog.info("AutoCrystal", "Enabled; rotation {} at up to {} degrees a tick, target range {}, place/break range {}/{}, min damage {}, obsidian {}, launch hit {}, D-Tap {}", objectArray);
    }

    @Override
    public void onDisable() {
        this.f();
        LarpLog.info("AutoCrystal", "Autonomous actions cancelled; target and server-response waits cleared", new Object[0]);
    }

    private void f() {
        CrystalPlanner crystalPlanner = this.H();
        if (crystalPlanner != null) {
            crystalPlanner.reset(this.m);
        } else {
            InteractionController.cancel(this);
            CameraState.release(CameraState.Owner.AUTOCRYSTAL);
        }
        this.K.clear();
        this.F = null;
        this.AH = null;
        this.o = "Waiting for a target";
    }

    private boolean m() {
        return !(!this.isRuntimeActive() || !this.isInGame() || !InteractionController.allowed() || !mc.method_1569() || !this.t() || (Boolean)this.n.getValue() != false && AutoCrystal.mc.field_1724.method_6115() || (Boolean)this.P.getValue() != false && this.S());
    }

    private boolean t() {
        CameraState.Owner owner = CameraState.owner();
        return this.x.is("Visible") ? CameraState.canAcquire(CameraState.Owner.AUTOCRYSTAL) : owner == CameraState.Owner.NONE;
    }

    public boolean wantsFreeView() {
        if (!this.isRuntimeActive() || !this.x.is("Visible") || AutoCrystal.mc.field_1724 == null || ((Boolean)this.n.getValue()).booleanValue() && AutoCrystal.mc.field_1724.method_6115()) {
            return false;
        }
        CrystalPlanner crystalPlanner = this.H();
        return crystalPlanner != null && crystalPlanner.holdsView(this.m, AutoCrystal.mc.field_1724, AutoCrystal.mc.field_1687);
    }

    public float modelBodyYaw(float f) {
        if (!this.isRuntimeActive() || CameraState.owner() != CameraState.Owner.AUTOCRYSTAL) {
            return f;
        }
        AutoCrystal.mc.field_1724.method_5847(AutoCrystal.mc.field_1724.method_36454());
        return AutoCrystal.mc.field_1724.method_36454();
    }

    public static class_238 crystalBox(class_2338 class_23382) {
        return class_1299.field_6110.method_18386().method_30757(class_243.method_24955((class_2382)class_23382.method_10084()));
    }

    public static List<class_243> aimPoints(class_2338 class_23382, class_243 class_2432) {
        ArrayList<class_243> arrayList = new ArrayList<class_243>(15);
        class_243 class_2433 = class_243.method_24953((class_2382)class_23382);
        for (class_2350 class_23502 : g) {
            int n;
            int n2;
            int n3 = class_23502.method_10148();
            if ((class_2432.field_1352 - class_2433.field_1352 - (double)n3 * 0.5) * (double)n3 + (class_2432.field_1351 - class_2433.field_1351 - (double)(n2 = class_23502.method_10164()) * 0.5) * (double)n2 + (class_2432.field_1350 - class_2433.field_1350 - (double)(n = class_23502.method_10165()) * 0.5) * (double)n <= 0.0) continue;
            for (double[] dArray : w) {
                double d = dArray[0];
                double d2 = dArray[1];
                arrayList.add(switch (class_23502.method_10166()) {
                    default -> throw new MatchException(null, null);
                    case class_2350.class_2351.field_11052 -> new class_243((double)class_23382.method_10263() + d, (double)(class_23382.method_10264() + (n2 > 0 ? 1 : 0)), (double)class_23382.method_10260() + d2);
                    case class_2350.class_2351.field_11048 -> new class_243((double)(class_23382.method_10263() + (n3 > 0 ? 1 : 0)), (double)class_23382.method_10264() + d, (double)class_23382.method_10260() + d2);
                    case class_2350.class_2351.field_11051 -> new class_243((double)class_23382.method_10263() + d, (double)class_23382.method_10264() + d2, (double)(class_23382.method_10260() + (n > 0 ? 1 : 0)));
                });
            }
        }
        return arrayList;
    }

    @Override
    public void onTick() {
        String string;
        CrystalPlanner crystalPlanner;
        this.K.select(null, null);
        if (!this.isInGame()) {
            this.f();
            return;
        }
        if (this.F != AutoCrystal.mc.field_1724 || this.AH != AutoCrystal.mc.field_1687) {
            this.f();
            this.F = AutoCrystal.mc.field_1724;
            this.AH = AutoCrystal.mc.field_1687;
        }
        if ((crystalPlanner = this.J()) == null) {
            InteractionController.cancel(this);
            CameraState.release(CameraState.Owner.AUTOCRYSTAL);
            this.o = "Waiting for the feature to load";
        } else {
            crystalPlanner.tick(this.m);
        }
        String string2 = string = this.o.contains(":") ? this.o.substring(0, this.o.indexOf(58)) : this.o;
        if (!string.equals(this.R)) {
            this.R = string;
            LarpLog.debug("AutoCrystal", "Status: {}", this.o);
        }
    }

    public void onEntityEvent(class_2663 class_26632) {
        if (!(class_26632.method_11470() == 3 && ((Boolean)this.H.getValue()).booleanValue() && this.isRuntimeActive() && this.isInGame())) {
            return;
        }
        CrystalPlanner crystalPlanner = this.H();
        if (crystalPlanner != null) {
            crystalPlanner.entityEvent(this.m, class_26632);
        }
    }

    public void onDamage(class_8143 class_81432) {
        if (!(((Boolean)this.Ay.getValue()).booleanValue() && this.isRuntimeActive() && this.isInGame())) {
            return;
        }
        CrystalPlanner crystalPlanner = this.H();
        if (crystalPlanner != null) {
            crystalPlanner.damage(class_81432, AutoCrystal.mc.field_1687.method_75260());
        }
    }

    private boolean S() {
        return AutoCrystal.mc.field_1724.method_6059(class_1294.field_5911) && AutoCrystal.mc.field_1724.method_45325(class_5134.field_23721) <= 0.0;
    }

    public void prepareMovement() {
        if (!this.isRuntimeActive() || !this.isInGame()) {
            return;
        }
        CrystalPlanner crystalPlanner = this.H();
        if (crystalPlanner != null) {
            crystalPlanner.prepare(this.m);
        }
    }

    private CrystalPlanner J() {
        if (l) {
            return c == null ? null : c.get();
        }
        if (this.B == null) {
            this.B = new AutoCrystalFactory();
        }
        return this.B;
    }

    private CrystalPlanner H() {
        return l ? (AQ == null ? null : AQ.get()) : this.J();
    }

    public static void useStreamedPlanner(Supplier<CrystalPlanner> supplier, Supplier<CrystalPlanner> supplier2) {
        if (!l) {
            throw new IllegalStateException("The streamed AutoCrystal host requires its bootstrap marker");
        }
        c = Objects.requireNonNull(supplier);
        AQ = Objects.requireNonNull(supplier2);
    }

    private final class View
    implements CrystalPlanner.Host {
        private View() {
        }

        @Override
        public Module module() {
            return AutoCrystal.this;
        }

        @Override
        public boolean ready() {
            return AutoCrystal.this.m();
        }

        @Override
        public boolean weaknessBlocksAttack() {
            return AutoCrystal.this.S();
        }

        @Override
        public double range() {
            return (Double)AutoCrystal.this.h.getValue();
        }

        @Override
        public double targetRange() {
            return (Double)AutoCrystal.this.d.getValue();
        }

        @Override
        public int breakDelay() {
            return ((Double)AutoCrystal.this.W.getValue()).intValue();
        }

        @Override
        public int placeDelay() {
            return ((Double)AutoCrystal.this.r.getValue()).intValue();
        }

        @Override
        public double minDamage() {
            return (Double)AutoCrystal.this.AD.getValue();
        }

        @Override
        public double facePlaceHealth() {
            return (Double)AutoCrystal.this.i.getValue();
        }

        @Override
        public int predictTicks() {
            return ((Double)AutoCrystal.this.AB.getValue()).intValue();
        }

        @Override
        public double maxSelf() {
            return (Double)AutoCrystal.this.O.getValue();
        }

        @Override
        public boolean antiSelf() {
            return (Boolean)AutoCrystal.this.N.getValue();
        }

        @Override
        public boolean players() {
            return (Boolean)AutoCrystal.this.AE.getValue();
        }

        @Override
        public boolean mobs() {
            return (Boolean)AutoCrystal.this.A.getValue();
        }

        @Override
        public boolean autoSwitch() {
            return (Boolean)AutoCrystal.this.u.getValue();
        }

        @Override
        public boolean place() {
            return (Boolean)AutoCrystal.this.AO.getValue();
        }

        @Override
        public boolean placeObsidian() {
            return (Boolean)AutoCrystal.this.U.getValue();
        }

        @Override
        public String obsidianMode() {
            return (String)AutoCrystal.this.An.getValue();
        }

        @Override
        public double obsidianGain() {
            return (Double)AutoCrystal.this.G.getValue();
        }

        @Override
        public int obsidianDelay() {
            return ((Double)AutoCrystal.this.L.getValue()).intValue();
        }

        @Override
        public boolean breakCrystals() {
            return (Boolean)AutoCrystal.this.Y.getValue();
        }

        @Override
        public boolean dTap() {
            return (Boolean)AutoCrystal.this.Ay.getValue();
        }

        @Override
        public boolean chainCrystals() {
            return (Boolean)AutoCrystal.this.A1.getValue();
        }

        @Override
        public boolean liftCrystals() {
            return (Boolean)AutoCrystal.this.T.getValue();
        }

        @Override
        public boolean launchHit() {
            return (Boolean)AutoCrystal.this.k.getValue();
        }

        @Override
        public boolean pingCompensation() {
            return (Boolean)AutoCrystal.this.f.getValue();
        }

        @Override
        public int windowOffset() {
            return ((Double)AutoCrystal.this.D.getValue()).intValue();
        }

        @Override
        public boolean visible() {
            return AutoCrystal.this.x.is("Visible");
        }

        @Override
        public double turnSpeed() {
            return (Double)AutoCrystal.this.A0.getValue();
        }

        @Override
        public int aimHold() {
            return ((Double)AutoCrystal.this.M.getValue()).intValue();
        }

        @Override
        public double placeRange() {
            return (Double)AutoCrystal.this.p.getValue();
        }

        @Override
        public double breakRange() {
            return (Double)AutoCrystal.this.t.getValue();
        }

        @Override
        public double scanInterval() {
            return (Double)AutoCrystal.this.Av.getValue();
        }

        @Override
        public double responseTimeout() {
            return (Double)AutoCrystal.this.Ai.getValue();
        }

        @Override
        public double killPause() {
            return (Double)AutoCrystal.this.S.getValue();
        }

        @Override
        public void highlight(class_2338 class_23382) {
            AutoCrystal.this.K.select(class_23382, null);
        }

        @Override
        public void engage(class_1309 class_13092) {
            CombatServices.engageCrystalTarget(class_13092);
        }

        @Override
        public void status(String string) {
            AutoCrystal.this.o = string;
        }
    }
}

