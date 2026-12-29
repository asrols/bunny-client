/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.JsonObject
 *  com.larpclient.loader.features.combat.ClickerFactory
 *  net.minecraft.class_1297
 *  net.minecraft.class_239
 *  net.minecraft.class_239$class_240
 *  net.minecraft.class_3966
 *  net.minecraft.class_9334
 */
package com.larpclient.module.modules.combat;

import com.google.gson.JsonObject;
import com.larpclient.control.CameraState;
import com.larpclient.control.InteractionController;
import com.larpclient.control.MovementControl;
import com.larpclient.loader.ClickCadence;
import com.larpclient.loader.features.combat.ClickerFactory;
import com.larpclient.module.Category;
import com.larpclient.module.Module;
import com.larpclient.module.NetworkImpact;
import com.larpclient.module.modules.combat.Reach;
import com.larpclient.module.setting.BooleanSetting;
import com.larpclient.module.setting.ModeSetting;
import com.larpclient.module.setting.NumberSetting;
import com.larpclient.module.setting.Setting;
import com.larpclient.render.LarpLog;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.class_1297;
import net.minecraft.class_239;
import net.minecraft.class_3966;
import net.minecraft.class_9334;

/*
 * Duplicate member names - consider using --renamedupmembers true
 */
public final class AutoClicker
extends Module {
    private static AutoClicker J;
    private final ModeSetting z = this.addSetting(new ModeSetting("Activation", "Hold each attack/use bind, or click while the module is enabled", "Hold", "Hold", "Automatic"));
    private final BooleanSetting U = this.addSetting(new BooleanSetting("Left Click", "Repeat attacks", true));
    private final BooleanSetting L = this.addSetting(new BooleanSetting("Right Click", "Repeat item use and placement", false));
    private final NumberSetting t = this.addSetting(new NumberSetting("CPS", "Maximum left clicks per second", 10.0, 1.0, 20.0, 1.0));
    private final NumberSetting N = this.addSetting(new NumberSetting("Right CPS", "Maximum right clicks per second", 10.0, 1.0, 20.0, 1.0));
    private final BooleanSetting k = this.addSetting(new BooleanSetting("Randomize CPS", "Choose a rate within each button's range after a click", false));
    private final NumberSetting H = this.addSetting(new NumberSetting("Min CPS", "Minimum left rate, capped by CPS", 8.0, 1.0, 20.0, 1.0));
    private final NumberSetting h = this.addSetting(new NumberSetting("Min Right CPS", "Minimum right rate, capped by Right CPS", 8.0, 1.0, 20.0, 1.0));
    private final BooleanSetting x = this.addSetting(new BooleanSetting("Only Weapon", "Only click while holding a weapon", false));
    private final BooleanSetting v = this.addSetting(new BooleanSetting("Wait Cooldown", "Wait for a fully charged attack", false));
    private final BooleanSetting G = this.addSetting(new BooleanSetting("Only Entities", "Left clicks require an entity under your actual aim", false));
    private final BooleanSetting B = this.addSetting(new BooleanSetting("Break Blocks", "Keep native continuous mining while aiming at blocks", true));
    private static final boolean O;
    private static Supplier<ClickCadence> n;
    private static Supplier<ClickCadence> D;
    private ClickCadence W;
    private boolean Q;
    private String s = "Waiting for input";
    private long u;
    private int j;
    private int K;

    public AutoClicker() {
        super("AutoClicker", "Clicks attack and use for you at the speed you set", Category.COMBAT, -1);
        J = this;
        this.t.visibleWhen(this.U::getValue);
        this.N.visibleWhen(this.L::getValue);
        this.H.visibleWhen(() -> (Boolean)this.U.getValue() != false && (Boolean)this.k.getValue() != false);
        this.h.visibleWhen(() -> (Boolean)this.L.getValue() != false && (Boolean)this.k.getValue() != false);
        this.v.visibleWhen(this.U::getValue);
        this.G.visibleWhen(this.U::getValue);
        this.B.visibleWhen(() -> (Boolean)this.U.getValue() != false && (Boolean)this.G.getValue() == false);
        for (Setting<?> setting : this.getSettings()) {
            setting.onChange(object -> this.C());
        }
    }

    public static AutoClicker getInstance() {
        return J;
    }

    public static void migrate(JsonObject jsonObject) {
        if (!jsonObject.has("Right CPS") && jsonObject.has("CPS")) {
            jsonObject.add("Right CPS", jsonObject.get("CPS").deepCopy());
        }
    }

    @Override
    public Module.TickPhase getTickPhase() {
        return Module.TickPhase.INTENT;
    }

    @Override
    public Set<NetworkImpact> getNetworkImpacts() {
        return Set.of(NetworkImpact.VANILLA_INPUT);
    }

    public List<Setting<?>> inputSettings() {
        return List.of(this.z, this.U, this.L, this.x);
    }

    public List<Setting<?>> timingSettings() {
        return List.of(this.t, this.N, this.k, this.H, this.h, this.v);
    }

    public List<Setting<?>> targetSettings() {
        return List.of(this.G, this.B);
    }

    private boolean k() {
        return this.isRuntimeActive() && this.C() != null && this.isInGame() && AutoClicker.mc.field_1761 != null && AutoClicker.mc.field_1724.method_5805() && !AutoClicker.mc.field_1724.method_7325() && mc.method_1569() && AutoClicker.mc.field_1755 == null && mc.method_18506() == null && ((Boolean)this.x.getValue() == false || Reach.holdingWeapon());
    }

    public boolean controlsLeft() {
        return this.k() && (Boolean)this.U.getValue() != false && !AutoClicker.mc.field_1724.method_6047().method_57826(class_9334.field_63631);
    }

    public boolean controlsRight() {
        return this.k() && (Boolean)this.L.getValue() != false;
    }

    public boolean nativeClick() {
        return this.Q;
    }

    private boolean k(boolean bl) {
        return this.z.is("Automatic") || (bl ? AutoClicker.mc.field_1690.field_1904 : AutoClicker.mc.field_1690.field_1886).method_1434();
    }

    private boolean L() {
        return MovementControl.enabled("Aura") || CameraState.owner() != CameraState.Owner.NONE;
    }

    private boolean A(boolean bl) {
        return (bl ? this.controlsRight() : this.controlsLeft()) && this.k(bl) && InteractionController.allowed() && !this.L() && !AutoClicker.mc.field_1724.method_6115() && !AutoClicker.mc.field_1724.method_3144() && (bl || !AutoClicker.mc.field_1690.field_1904.method_1434());
    }

    public boolean keepUsing() {
        return this.controlsRight() && this.z.is("Automatic") && !this.L() && InteractionController.allowed() && AutoClicker.mc.field_1724.method_6115();
    }

    @Override
    public void onTick() {
        boolean bl;
        ClickCadence clickCadence = this.f();
        if (clickCadence == null) {
            this.C();
            this.s = "Waiting for the feature to load";
            return;
        }
        if (!this.k() || !InteractionController.allowed() || this.L()) {
            this.C();
            this.s = "Paused: camera or input unavailable";
            return;
        }
        long l = System.nanoTime();
        String string2 = this.s = AutoClicker.mc.field_1724.method_6115() ? "Using held item" : "Waiting for input";
        if (!this.A(false)) {
            clickCadence.clear(false);
        }
        if (!this.A(true)) {
            clickCadence.clear(true);
        }
        boolean bl2 = bl = this.A(true) && clickCadence.ready(true, l);
        if (bl && clickCadence.preferRight()) {
            this.h();
            return;
        }
        boolean bl3 = false;
        if (this.A(false) && clickCadence.ready(false, l)) {
            class_239 class_2392 = this.T();
            if (class_2392 instanceof class_3966) {
                class_3966 class_39662 = (class_3966)class_2392;
                if (!((Boolean)this.v.getValue()).booleanValue() || InteractionController.cooldownReady()) {
                    class_1297 class_12972 = class_39662.method_17782();
                    InteractionController.requestTracked(this, class_12972, AutoClicker.mc.field_1724.method_55755(), (Boolean)this.v.getValue(), () -> {
                        class_3966 class_39662;
                        class_239 class_2392;
                        return this.A(false) && (class_2392 = this.T()) instanceof class_3966 && (class_39662 = (class_3966)class_2392).method_17782() == class_12972;
                    }, 1, () -> this.E(false), string -> {
                        this.s = "Waiting: " + string;
                    });
                    bl3 = true;
                } else {
                    this.s = "Waiting for attack cooldown";
                }
            } else if (class_2392.method_17783() == class_239.class_240.field_1333 && !((Boolean)this.G.getValue()).booleanValue()) {
                InteractionController.requestUse(this, () -> this.U(() -> {
                    mc.method_1536();
                    this.E(false);
                }), () -> this.A(false) && (Boolean)this.G.getValue() == false && this.T().method_17783() == class_239.class_240.field_1333 && ((Boolean)this.v.getValue() == false || InteractionController.cooldownReady()));
                bl3 = true;
            }
        }
        if (bl && !bl3) {
            this.h();
        }
    }

    private void h() {
        InteractionController.requestUse(this, () -> this.U(() -> {
            mc.method_1583();
            this.E(true);
        }), () -> this.A(true));
    }

    public void continueMining(Consumer<Boolean> consumer, boolean bl) {
        if (!this.controlsLeft()) {
            consumer.accept(bl);
            return;
        }
        this.U(() -> {
            boolean bl = this.A(false) && (Boolean)this.B.getValue() != false && (Boolean)this.G.getValue() == false && AutoClicker.mc.field_1765.method_17783() == class_239.class_240.field_1332;
            consumer.accept(bl);
            if (bl) {
                this.s = "Mining";
            }
        });
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private void U(Runnable runnable) {
        class_239 class_2392 = AutoClicker.mc.field_1765;
        boolean bl = this.Q;
        AutoClicker.mc.field_1765 = this.T();
        this.Q = true;
        try {
            runnable.run();
        }
        finally {
            AutoClicker.mc.field_1765 = class_2392;
            this.Q = bl;
        }
    }

    private class_239 T() {
        return AutoClicker.mc.field_1724.method_76762(1.0f, (class_1297)AutoClicker.mc.field_1724);
    }

    private void E(boolean bl) {
        long l = System.nanoTime();
        double d = (Double)(bl ? this.N : this.t).getValue();
        double d2 = (Boolean)this.k.getValue() != false ? (Double)(bl ? this.h : this.H).getValue() : d;
        ClickCadence clickCadence = this.C();
        if (clickCadence != null) {
            clickCadence.completed(bl, l, d2, d);
        }
        if (bl) {
            ++this.K;
        } else {
            ++this.j;
        }
        String string = this.s = bl ? "Using" : "Clicking";
        if (l - this.u >= 1000000000L) {
            this.u = l;
            LarpLog.debug("AutoClicker", "Native clicks: left={}, right={}; activation={}", this.j, this.K, this.z.getValue());
        }
    }

    private void C() {
        ClickCadence clickCadence = this.C();
        if (clickCadence != null) {
            clickCadence.clear();
        }
        InteractionController.cancel(this);
    }

    private ClickCadence f() {
        return O ? (n == null ? null : n.get()) : this.o();
    }

    private ClickCadence C() {
        return O ? (D == null ? null : D.get()) : this.o();
    }

    private ClickCadence o() {
        if (this.W == null) {
            this.W = new ClickerFactory();
        }
        return this.W;
    }

    public static void useStreamedCadence(Supplier<ClickCadence> supplier, Supplier<ClickCadence> supplier2) {
        if (!O) {
            throw new IllegalStateException("The streamed AutoClicker host requires its bootstrap marker");
        }
        n = Objects.requireNonNull(supplier);
        D = Objects.requireNonNull(supplier2);
    }

    @Override
    public void onEnable() {
        this.C();
        ClickCadence clickCadence = this.C();
        if (clickCadence != null) {
            clickCadence.reset();
        }
        this.K = 0;
        this.j = 0;
        this.u = 0L;
        this.s = "Waiting for input";
        LarpLog.debug("AutoClicker", "Enabled: activation={}, left={} CPS, right={} CPS, cooldown={}", this.z.getValue(), this.t.getValue(), this.N.getValue(), this.v.getValue());
    }

    @Override
    public void onDisable() {
        this.C();
        this.s = "Waiting for input";
        LarpLog.debug("AutoClicker", "Released pending clicks and button timers", new Object[0]);
    }

    @Override
    public String getStatus() {
        return this.s;
    }

    static {
        O = AutoClicker.class.getResource("/larp-visuals-streamed.marker") != null;
    }
}

