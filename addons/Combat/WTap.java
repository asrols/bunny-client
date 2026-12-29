/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.larpclient.loader.features.combat.TapFactory
 *  net.minecraft.class_10185
 *  net.minecraft.class_1297
 *  net.minecraft.class_1309
 *  net.minecraft.class_1657
 *  net.minecraft.class_1799
 *  net.minecraft.class_239
 *  net.minecraft.class_310
 *  net.minecraft.class_3489
 *  net.minecraft.class_3966
 *  net.minecraft.class_746
 */
package com.larpclient.module.modules.combat;

import com.larpclient.control.CameraState;
import com.larpclient.control.CombatServices;
import com.larpclient.control.ControlServices;
import com.larpclient.control.InteractionController;
import com.larpclient.control.MovementControl;
import com.larpclient.gui.KeystrokesHud;
import com.larpclient.loader.ForwardTap;
import com.larpclient.loader.features.combat.TapFactory;
import com.larpclient.module.Category;
import com.larpclient.module.Module;
import com.larpclient.module.NetworkImpact;
import com.larpclient.module.modules.combat.aura.Aura;
import com.larpclient.module.modules.movement.AirStuck;
import com.larpclient.module.modules.movement.Fly;
import com.larpclient.module.modules.player.MiddleClickFriend;
import com.larpclient.module.setting.BooleanSetting;
import com.larpclient.module.setting.NumberSetting;
import com.larpclient.render.LarpLog;
import java.util.Objects;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.class_10185;
import net.minecraft.class_1297;
import net.minecraft.class_1309;
import net.minecraft.class_1657;
import net.minecraft.class_1799;
import net.minecraft.class_239;
import net.minecraft.class_310;
import net.minecraft.class_3489;
import net.minecraft.class_3966;
import net.minecraft.class_746;

public final class WTap
extends Module {
    private static WTap j;
    private final BooleanSetting u = this.addSetting(new BooleanSetting("Players Only", "Only release forward after attacking a player", true));
    private final BooleanSetting F = this.addSetting(new BooleanSetting("Weapons Only", "Require a held melee weapon", true));
    private final NumberSetting N = this.addSetting(new NumberSetting("Release Duration", "Forward release in native input ticks", 1.0, 1.0, 3.0, 1.0));
    private static final boolean v;
    private static Supplier<ForwardTap> U;
    private static Supplier<ForwardTap> m;
    private ForwardTap c;
    private class_746 L;
    private Object A;
    private String k = "Waiting for a sprint attack";

    public WTap() {
        super("W Tap", "Lets go of forward for a moment after a charged sprint hit", Category.COMBAT, -1);
        j = this;
    }

    public static void beforeAttack(class_1657 class_16572, class_1297 class_12972) {
        class_3966 class_39662;
        class_239 class_2392;
        WTap wTap = j;
        if (wTap == null || class_16572 != WTap.getMc().field_1724) {
            return;
        }
        ForwardTap forwardTap = wTap.U();
        if (forwardTap != null) {
            forwardTap.forgetAttack();
        }
        if (!wTap.isRuntimeActive() || class_16572 != WTap.getMc().field_1724 || !(class_16572 instanceof class_746)) {
            return;
        }
        class_746 class_7462 = (class_746)class_16572;
        ForwardTap forwardTap2 = wTap.m();
        if (forwardTap2 == null) {
            return;
        }
        boolean bl = !InteractionController.automatedAttack() && WTap.mc.field_1690.field_1886.method_1434() && (class_2392 = WTap.mc.field_1765) instanceof class_3966 && (class_39662 = (class_3966)class_2392).method_17782() == class_12972;
        boolean bl2 = wTap.f(class_12972);
        boolean bl3 = forwardTap2.qualifies(bl, wTap.q(class_7462), class_7462.method_5624(), WTap.mc.field_1690.field_1894.method_1434(), WTap.mc.field_1690.field_1881.method_1434(), WTap.mc.field_1690.field_1832.method_1434(), class_7462.method_7261(0.5f), bl2);
        forwardTap2.beginAttack(class_16572, class_12972, bl3);
        if (bl3) {
            wTap.L = class_7462;
            wTap.A = WTap.mc.field_1687;
        }
    }

    public static void nativeAttack(class_1657 class_16572, class_1297 class_12972) {
        ForwardTap forwardTap;
        WTap wTap = j;
        ForwardTap forwardTap2 = forwardTap = wTap == null ? null : wTap.U();
        if (forwardTap != null) {
            forwardTap.observeAttack(class_16572, class_12972);
        }
    }

    public static void afterAttack(class_1657 class_16572, class_1297 class_12972) {
        WTap wTap = j;
        if (wTap == null || class_16572 != WTap.getMc().field_1724) {
            return;
        }
        ForwardTap forwardTap = wTap.U();
        if (forwardTap != null && forwardTap.finishAttack(class_16572, class_12972) && wTap.isRuntimeActive() && class_16572 == wTap.L && wTap.q(wTap.L)) {
            forwardTap.arm(((Double)wTap.N.getValue()).intValue());
            wTap.k = "Forward release queued";
            LarpLog.debug("WTap", "Executed manual sprint attack; release queued for {} input ticks", ((Double)wTap.N.getValue()).intValue());
        }
    }

    public static class_10185 assistInput(class_746 class_7462, class_10185 class_101852) {
        WTap wTap = j;
        if (wTap == null || !wTap.isRuntimeActive()) {
            return class_101852;
        }
        ForwardTap forwardTap = wTap.m();
        if (forwardTap == null) {
            return class_101852;
        }
        if (wTap.L != class_7462 || wTap.A != WTap.getMc().field_1687 || !wTap.q(class_7462) || !class_101852.comp_3159() || class_101852.comp_3160() || class_101852.comp_3164()) {
            wTap.F("Input or movement context changed");
            return class_101852;
        }
        if (!forwardTap.poll(class_7462.field_6012, true)) {
            wTap.k = "Waiting for a sprint attack";
            return class_101852;
        }
        wTap.k = "Releasing forward";
        KeystrokesHud.assistedForwardRelease();
        class_7462.method_5728(false);
        class_10185 class_101853 = forwardTap.release(class_101852);
        class_7462.field_3913.field_55868 = forwardTap.vector(class_101853);
        return class_101853;
    }

    public static boolean suppressSprint() {
        WTap wTap = j;
        class_310 class_3102 = WTap.getMc();
        if (wTap == null || !wTap.isRuntimeActive() || class_3102.field_1724 == null) {
            return false;
        }
        if (wTap.L != class_3102.field_1724 || wTap.A != class_3102.field_1687 || !wTap.q(class_3102.field_1724)) {
            wTap.F("Sprint ownership changed");
            return false;
        }
        ForwardTap forwardTap = wTap.U();
        return forwardTap != null && forwardTap.suppressing(class_3102.field_1724.field_6012);
    }

    private boolean q(class_746 class_7462) {
        if (class_7462 == null || class_7462 != WTap.getMc().field_1724 || !MovementControl.canMove() || !InteractionController.ready() || !mc.method_1569() || CameraState.owner() != CameraState.Owner.NONE || class_7462.method_6115() || class_7462.method_5799() || class_7462.method_5771() || class_7462.method_6101() || class_7462.method_5765() || class_7462.method_31549().field_7479 || class_7462.method_6128() || class_7462.method_6113() || class_7462.method_74025() || class_7462.field_5960 || class_7462.method_18276() || class_7462.method_5715() || CombatServices.tunnelSteering()) {
            return false;
        }
        AirStuck airStuck = AirStuck.getInstance();
        Fly fly = Fly.getInstance();
        return !(airStuck != null && airStuck.shouldFreeze() || ControlServices.elytraHoldsMotion() || fly != null && fly.controlsMotion() || Aura.suppressSprint());
    }

    private boolean f(class_1297 class_12972) {
        block5: {
            block4: {
                if (!(class_12972 instanceof class_1309)) break block4;
                class_1309 class_13092 = (class_1309)class_12972;
                if (class_12972 != WTap.mc.field_1724 && class_13092.method_5805() && !class_12972.method_31481() && !class_12972.method_7325() && class_12972.method_73183() == WTap.mc.field_1687 && !class_12972.method_5767() && !WTap.mc.field_1724.method_5722(class_12972) && (!((Boolean)this.u.getValue()).booleanValue() || class_12972 instanceof class_1657) && WTap.mc.field_1724.method_6057(class_12972) && !(InteractionController.distance(class_12972) > WTap.mc.field_1724.method_55755() + 1.0E-7)) break block5;
            }
            return false;
        }
        if (((Boolean)this.F.getValue()).booleanValue() && !WTap.meleeWeapon((class_1657)WTap.mc.field_1724)) {
            return false;
        }
        MiddleClickFriend middleClickFriend = ControlServices.module(MiddleClickFriend.class);
        return !(class_12972 instanceof class_1657) || middleClickFriend == null || !middleClickFriend.isFriend(class_12972.method_5477().getString());
    }

    public static boolean meleeWeapon(class_1657 class_16572) {
        class_1799 class_17992 = class_16572.method_6047();
        return !class_17992.method_7960() && (class_17992.method_31573(class_3489.field_42611) || class_17992.method_31573(class_3489.field_42612) || class_17992.method_31573(class_3489.field_63258));
    }

    private void F(String string) {
        ForwardTap forwardTap = this.U();
        if (forwardTap != null) {
            if (forwardTap.pending()) {
                LarpLog.debug("WTap", "Release cancelled: {}; native input resumes", string);
            }
            forwardTap.clear();
        }
        this.k = "Waiting for a sprint attack";
    }

    private ForwardTap m() {
        return v ? (U == null ? null : U.get()) : this.j();
    }

    private ForwardTap U() {
        return v ? (m == null ? null : m.get()) : this.j();
    }

    private ForwardTap j() {
        if (this.c == null) {
            this.c = new TapFactory();
        }
        return this.c;
    }

    public static void useStreamedTap(Supplier<ForwardTap> supplier, Supplier<ForwardTap> supplier2) {
        if (!v) {
            throw new IllegalStateException("The streamed W Tap host requires its bootstrap marker");
        }
        U = Objects.requireNonNull(supplier);
        m = Objects.requireNonNull(supplier2);
    }

    public static void onPositionCorrection(class_746 class_7462) {
        WTap wTap = j;
        if (wTap != null && wTap.L == class_7462) {
            wTap.F("Position correction");
        }
    }

    @Override
    public void onEnable() {
        this.F("Activated");
    }

    @Override
    public void onDisable() {
        this.F("Disabled or disconnected");
        this.L = null;
        this.A = null;
    }

    public static void validateInputContext() {
        WTap wTap = j;
        if (wTap == null) {
            return;
        }
        if (!wTap.isRuntimeActive()) {
            wTap.F("Runtime unavailable");
            return;
        }
        if (!(wTap.L == null || wTap.L == WTap.getMc().field_1724 && wTap.A == WTap.mc.field_1687 && wTap.q(WTap.mc.field_1724))) {
            wTap.F("Context unavailable");
        }
    }

    @Override
    public void onTick() {
        WTap.validateInputContext();
    }

    @Override
    public Set<NetworkImpact> getNetworkImpacts() {
        return Set.of(NetworkImpact.VANILLA_INPUT);
    }

    @Override
    public String getStatus() {
        return this.k;
    }

    static {
        v = WTap.class.getResource("/larp-visuals-streamed.marker") != null;
    }
}

