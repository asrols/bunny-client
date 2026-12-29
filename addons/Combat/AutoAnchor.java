/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.larpclient.loader.features.combat.AutoAnchorFactory
 *  net.minecraft.class_12206
 *  net.minecraft.class_1309
 *  net.minecraft.class_2338
 */
package com.larpclient.module.modules.combat;

import com.larpclient.control.CameraState;
import com.larpclient.control.CombatServices;
import com.larpclient.control.InteractionController;
import com.larpclient.control.PlacementControl;
import com.larpclient.control.PlacementPreview;
import com.larpclient.control.RotationController;
import com.larpclient.loader.AnchorPlanner;
import com.larpclient.loader.features.combat.AutoAnchorFactory;
import com.larpclient.module.Category;
import com.larpclient.module.Module;
import com.larpclient.module.NetworkImpact;
import com.larpclient.module.setting.BooleanSetting;
import com.larpclient.module.setting.ModeSetting;
import com.larpclient.module.setting.NumberSetting;
import com.larpclient.module.setting.Setting;
import com.larpclient.render.LarpLog;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.class_12206;
import net.minecraft.class_1309;
import net.minecraft.class_2338;

public final class AutoAnchor
extends Module
implements PlacementPreview.Source,
PlacementControl.AimSource {
    public static final double HIGHLIGHT_HOLD = 1.5;
    public static final double HIGHLIGHT_FADE = 0.75;
    private static AutoAnchor C;
    private final NumberSetting k = this.E("Range", "Anchor reach, capped by native block interaction distance", 4.5, 2.0, 6.0, 0.1);
    private final NumberSetting s = this.E("Delay", "Ticks between confirmed anchor steps", 0.0, 0.0, 20.0, 1.0);
    private final BooleanSetting d = this.M("Auto Switch", "Use hotbar items and restore the selected slot after each step", true);
    private final BooleanSetting v = this.M("Safe Anchor", "Place a block between you and the anchor before detonating, where it leaves you least exposed", true);
    private final ModeSetting h = this.addSetting(new ModeSetting("Shield Block", "Block placed as the shield; the blast hurts players before it breaks blocks", "Glowstone", "Glowstone", "Obsidian"));
    private final BooleanSetting L = this.M("Players", "Target other survival players", true);
    private final BooleanSetting u = this.M("Mobs", "Also target hostile mobs for combat or testing", false);
    private final NumberSetting w = this.E("Target Range", "Search distance for opponents", 8.0, 2.0, 14.0, 0.5);
    private final NumberSetting N = this.E("Min Damage", "Minimum estimated target damage in HP", 6.0, 0.0, 36.0, 0.5);
    private final BooleanSetting m = this.M("Anti Self", "Reject excessive or lethal estimated self damage", true);
    private final NumberSetting P = this.E("Max Self Damage", "Maximum estimated self damage in HP", 8.0, 0.0, 36.0, 0.5);
    private final BooleanSetting x = this.M("Pause Using Item", "Pause while eating, drinking or using an item", true);
    private final ModeSetting W = this.addSetting(new ModeSetting("Rotation", "Visible turns the player while your camera stays free; Crosshair waits for your aim", "Visible", "Visible", "Crosshair"));
    private final PlacementPreview f;
    private static final boolean l;
    private static Supplier<AnchorPlanner> M;
    private static Supplier<AnchorPlanner> c;
    private AnchorPlanner R;
    private final View o = new View();
    private String G = "";
    private String z = "Waiting for a target";
    private Object j;
    private Object K;
    private Object T;
    private Object i;
    private int O;

    public AutoAnchor() {
        super("AutoAnchor", "Places, charges and blows up respawn anchors for you", Category.COMBAT, -1);
        C = this;
        this.h.visibleWhen(this.v::getValue);
        this.P.visibleWhen(this.m::getValue);
        this.W.onChange(string -> {
            this.n("Rotation changed");
            this.n();
        });
        AutoAnchor autoAnchor = this;
        this.f = CombatServices.placementPreview(this, setting -> autoAnchor.addSetting(setting), 1.5, 0.75, true);
    }

    private NumberSetting E(String string, String string2, double d, double d2, double d3, double d4) {
        return this.addSetting(new NumberSetting(string, string2, d, d2, d3, d4));
    }

    private BooleanSetting M(String string, String string2, boolean bl) {
        return this.addSetting(new BooleanSetting(string, string2, bl));
    }

    public static AutoAnchor getInstance() {
        return C;
    }

    public List<Setting<?>> actionSettings() {
        return List.of(this.k, this.s, this.d, this.v, this.h);
    }

    public List<Setting<?>> targetSettings() {
        return List.of(this.L, this.u, this.w);
    }

    public List<Setting<?>> safetySettings() {
        return List.of(this.N, this.m, this.P, this.x);
    }

    public List<Setting<?>> aimSettings() {
        return List.of(this.W);
    }

    @Override
    public PlacementPreview placementPreview() {
        return this.f;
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
        return this.isEnabled() ? this.z : "";
    }

    @Override
    public void onEnable() {
        this.K = null;
        this.j = null;
        this.n("Waiting for a target");
        this.f.onEnable();
        LarpLog.info("AutoAnchor", "Enabled; rotation={}, range={}, safeAnchor={}, minDamage={}, maxSelf={}", this.W.getValue(), this.k.getValue(), this.v.getValue(), this.N.getValue(), (Boolean)this.m.getValue() != false ? this.P.getValue() : "off");
    }

    @Override
    public void onDisable() {
        this.n("Waiting for a target");
        this.n();
        this.f.clear();
        this.K = null;
        this.j = null;
        LarpLog.info("AutoAnchor", "Disabled; anchor intents and server waits cleared", new Object[0]);
    }

    @Override
    public void aimPlacement(float f, float f2) {
        if (!CameraState.canAcquire(CameraState.Owner.AUTOANCHOR)) {
            return;
        }
        RotationController.request(RotationController.Owner.PLACEMENT, f, f2, 1.0);
        if (RotationController.owns(RotationController.Owner.PLACEMENT)) {
            this.T = AutoAnchor.mc.field_1724;
            this.i = AutoAnchor.mc.field_1687;
            this.O = AutoAnchor.mc.field_1724.field_6012;
            CameraState.acquire(CameraState.Owner.AUTOANCHOR);
        } else {
            this.n();
        }
    }

    private void n() {
        this.i = null;
        this.T = null;
        CameraState.release(CameraState.Owner.AUTOANCHOR);
    }

    public boolean wantsFreeView() {
        return this.isRuntimeActive() && this.W.is("Visible") && AutoAnchor.mc.field_1724 != null && this.T == AutoAnchor.mc.field_1724 && this.i == AutoAnchor.mc.field_1687 && AutoAnchor.mc.field_1724.field_6012 >= this.O && AutoAnchor.mc.field_1724.field_6012 - this.O <= 1 && ((Boolean)this.x.getValue() == false || !AutoAnchor.mc.field_1724.method_6115());
    }

    public float modelBodyYaw(float f) {
        if (!this.isRuntimeActive() || CameraState.owner() != CameraState.Owner.AUTOANCHOR || !RotationController.owns(RotationController.Owner.PLACEMENT)) {
            return f;
        }
        AutoAnchor.mc.field_1724.method_5847(AutoAnchor.mc.field_1724.method_36454());
        return AutoAnchor.mc.field_1724.method_36454();
    }

    @Override
    public void onTick() {
        block8: {
            AnchorPlanner anchorPlanner;
            block6: {
                block7: {
                    this.f.select(null, null);
                    PlacementControl.cancel(this);
                    if (!this.isInGame()) {
                        this.n("Waiting for a world");
                        return;
                    }
                    if (this.j != AutoAnchor.mc.field_1724 || this.K != AutoAnchor.mc.field_1687) {
                        this.n("Waiting for a target");
                        this.j = AutoAnchor.mc.field_1724;
                        this.K = AutoAnchor.mc.field_1687;
                    }
                    try {
                        anchorPlanner = this.r();
                        if (anchorPlanner != null) break block6;
                        this.n("Waiting for the feature to load");
                        if (this.z.equals(this.G)) break block7;
                        this.G = this.z;
                    }
                    catch (Throwable throwable) {
                        if (!this.z.equals(this.G)) {
                            this.G = this.z;
                            LarpLog.debug("AutoAnchor", "Status: {}", this.z);
                        }
                        throw throwable;
                    }
                    LarpLog.debug("AutoAnchor", "Status: {}", this.z);
                }
                return;
            }
            anchorPlanner.tick(this.o);
            if (this.z.equals(this.G)) break block8;
            this.G = this.z;
            LarpLog.debug("AutoAnchor", "Status: {}", this.z);
        }
    }

    private String x() {
        if (!InteractionController.allowed() || !mc.method_1569()) {
            return "Paused: screen, focus or detached camera";
        }
        if (((Boolean)this.x.getValue()).booleanValue() && AutoAnchor.mc.field_1724.method_6115()) {
            return "Paused while using an item";
        }
        if (AutoAnchor.mc.field_1724.method_21823()) {
            return "Paused while sneaking";
        }
        if (this.H(AutoAnchor.mc.field_1724.method_24515())) {
            return "Anchors set spawn here, so they cannot explode";
        }
        if (this.W.is("Visible") && !CameraState.canAcquire(CameraState.Owner.AUTOANCHOR)) {
            return "Paused for another camera owner";
        }
        return null;
    }

    private boolean H(class_2338 class_23382) {
        return Boolean.TRUE.equals(AutoAnchor.mc.field_1687.method_75728().method_75697(class_12206.field_63757, class_23382));
    }

    private AnchorPlanner r() {
        if (l) {
            return M == null ? null : M.get();
        }
        if (this.R == null) {
            this.R = new AutoAnchorFactory();
        }
        return this.R;
    }

    private AnchorPlanner U() {
        return l ? (c == null ? null : c.get()) : this.R;
    }

    public static void useStreamedPlanner(Supplier<AnchorPlanner> supplier, Supplier<AnchorPlanner> supplier2) {
        if (!l) {
            throw new IllegalStateException("The streamed AutoAnchor host requires its bootstrap marker");
        }
        M = Objects.requireNonNull(supplier);
        c = Objects.requireNonNull(supplier2);
    }

    private void n(String string) {
        AnchorPlanner anchorPlanner = this.U();
        if (anchorPlanner != null) {
            anchorPlanner.clear(this.o, string);
            return;
        }
        PlacementControl.cancel(this);
        this.z = string;
    }

    static {
        l = AutoAnchor.class.getResource("/larp-visuals-streamed.marker") != null;
    }

    private final class View
    implements AnchorPlanner.Host {
        private View() {
        }

        @Override
        public Module module() {
            return AutoAnchor.this;
        }

        @Override
        public double range() {
            return (Double)AutoAnchor.this.k.getValue();
        }

        @Override
        public int delay() {
            return ((Double)AutoAnchor.this.s.getValue()).intValue();
        }

        @Override
        public boolean autoSwitch() {
            return (Boolean)AutoAnchor.this.d.getValue();
        }

        @Override
        public boolean safeAnchor() {
            return (Boolean)AutoAnchor.this.v.getValue();
        }

        @Override
        public boolean obsidianShield() {
            return AutoAnchor.this.h.is("Obsidian");
        }

        @Override
        public boolean players() {
            return (Boolean)AutoAnchor.this.L.getValue();
        }

        @Override
        public boolean mobs() {
            return (Boolean)AutoAnchor.this.u.getValue();
        }

        @Override
        public double targetRange() {
            return (Double)AutoAnchor.this.w.getValue();
        }

        @Override
        public double minDamage() {
            return (Double)AutoAnchor.this.N.getValue();
        }

        @Override
        public boolean antiSelf() {
            return (Boolean)AutoAnchor.this.m.getValue();
        }

        @Override
        public double maxSelf() {
            return (Double)AutoAnchor.this.P.getValue();
        }

        @Override
        public boolean visible() {
            return AutoAnchor.this.W.is("Visible");
        }

        @Override
        public String pauseReason() {
            return AutoAnchor.this.x();
        }

        @Override
        public void highlight(class_2338 class_23382, class_2338 class_23383) {
            AutoAnchor.this.f.select(class_23382, class_23383);
        }

        @Override
        public void engage(class_1309 class_13092) {
            CombatServices.engageCrystalTarget(class_13092);
        }

        @Override
        public void status(String string) {
            AutoAnchor.this.z = string;
        }
    }
}

