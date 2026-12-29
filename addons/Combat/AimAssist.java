/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.larpclient.loader.features.combat.AimAssistFactory
 *  net.minecraft.class_1297
 *  net.minecraft.class_1657
 *  net.minecraft.class_1799
 *  net.minecraft.class_1802
 *  net.minecraft.class_310
 *  net.minecraft.class_3489
 *  net.minecraft.class_746
 */
package com.larpclient.module.modules.combat;

import com.larpclient.control.CameraState;
import com.larpclient.control.RotationController;
import com.larpclient.loader.MouseAssist;
import com.larpclient.loader.features.combat.AimAssistFactory;
import com.larpclient.module.Category;
import com.larpclient.module.Module;
import com.larpclient.module.NetworkImpact;
import com.larpclient.module.setting.BooleanSetting;
import com.larpclient.module.setting.NumberSetting;
import com.larpclient.module.setting.Setting;
import com.larpclient.render.LarpLog;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.class_1297;
import net.minecraft.class_1657;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_310;
import net.minecraft.class_3489;
import net.minecraft.class_746;

/*
 * Duplicate member names - consider using --renamedupmembers true
 */
public final class AimAssist
extends Module {
    private static AimAssist L;
    private final NumberSetting D = this.addSetting(new NumberSetting(this, "Anubis Range", "Maximum eye-to-hitbox acquisition distance", 4.0, 3.0, 6.0, 0.1){

        @Override
        public String getDisplayName() {
            return "Range";
        }
    });
    private final NumberSetting l = this.addSetting(new NumberSetting(this, "Anubis FOV", "Total acquisition width around the crosshair", 60.0, 10.0, 180.0, 5.0){

        @Override
        public String getDisplayName() {
            return "FOV";
        }
    });
    private final NumberSetting m = this.addSetting(new NumberSetting(this, "Anubis Speed", "Maximum correction in degrees per second, varied slightly for each target", 60.0, 10.0, 180.0, 5.0){

        @Override
        public String getDisplayName() {
            return "Speed";
        }
    });
    private final BooleanSetting N = this.addSetting(new BooleanSetting(this, "Anubis Weapons Only", "Require a sword, axe, spear, mace or trident", true){

        @Override
        public String getDisplayName() {
            return "Weapons Only";
        }
    });
    private final BooleanSetting g = this.addSetting(new BooleanSetting(this, "Anubis Vertical", "Also ease pitch toward the target's core", true){

        @Override
        public String getDisplayName() {
            return "Vertical";
        }
    });
    private static final boolean P;
    private static Supplier<MouseAssist> T;
    private static Supplier<MouseAssist> F;
    private MouseAssist p;
    private long W;
    private class_746 Y;
    private Object h;
    private static final String u = "No eligible target";
    private String A = "Waiting for input";
    private String z = "";
    private String S = "";

    public AimAssist() {
        super("Aim Assist", "Gently pulls your aim toward targets while you're aiming", Category.COMBAT, -1);
        L = this;
        for (Setting<?> setting : this.getSettings()) {
            setting.onChange(object -> this.N("Settings changed"));
        }
        this.C();
    }

    private void C() {
        for (Setting setting : List.of(new BooleanSetting("Require Attack", "Retired profile value", true), new BooleanSetting("Weapons Only", "Retired profile value", true), new BooleanSetting("Players Only", "Retired profile value", true), new BooleanSetting("Vertical Assistance", "Retired profile value", false), new NumberSetting("Range", "Retired profile value", 3.0, 0.5, 6.0, 0.25), new NumberSetting("Aim Cone", "Retired profile value", 60.0, 10.0, 180.0, 5.0), new NumberSetting("Correction Speed", "Retired profile value", 60.0, 5.0, 180.0, 5.0))) {
            this.addSetting(setting).visibleWhen(() -> false);
        }
    }

    private String e() {
        class_310 class_3102 = AimAssist.getMc();
        if (class_3102.field_1724 == null || class_3102.field_1687 == null || class_3102.field_1761 == null) {
            return "Waiting for world";
        }
        if (!class_3102.field_1724.method_5805() || class_3102.field_1724.method_7325() || class_3102.field_1724.method_6113()) {
            return "Paused: player unavailable";
        }
        if (class_3102.field_1755 != null || class_3102.method_18506() != null) {
            return "Paused: menu open";
        }
        if (!class_3102.method_1569() || !class_3102.field_1729.method_1613()) {
            return "Paused: mouse not captured";
        }
        if (class_3102.method_1560() != class_3102.field_1724) {
            return "Paused: camera is on another entity";
        }
        if (CameraState.owner() != CameraState.Owner.NONE) {
            return "Paused: camera held by " + AimAssist.j(CameraState.owner());
        }
        if (RotationController.hasOwner()) {
            return "Paused: rotation held by " + AimAssist.j(RotationController.owner());
        }
        if (class_3102.field_1724.method_6115() || class_3102.field_1690.field_1904.method_1434()) {
            return "Paused: using an item";
        }
        if (((Boolean)this.N.getValue()).booleanValue() && !AimAssist.h((class_1657)class_3102.field_1724)) {
            return "Waiting for a melee weapon";
        }
        return null;
    }

    private static String j(Enum<?> enum_) {
        if (enum_ == null) {
            return "another module";
        }
        String string = enum_.name().replace('_', ' ').toLowerCase(Locale.ROOT);
        return Character.toUpperCase(string.charAt(0)) + string.substring(1);
    }

    private static boolean h(class_1657 class_16572) {
        class_1799 class_17992 = class_16572.method_6047();
        return class_17992.method_31573(class_3489.field_42611) || class_17992.method_31573(class_3489.field_42612) || class_17992.method_31573(class_3489.field_63257) || class_17992.method_31574(class_1802.field_49814) || class_17992.method_31574(class_1802.field_8547);
    }

    public static void nativeAttack(class_1657 class_16572, class_1297 class_12972) {
        MouseAssist mouseAssist;
        class_1657 class_16573;
        AimAssist aimAssist = L;
        class_310 class_3102 = AimAssist.getMc();
        if (aimAssist != null && class_16572 == class_3102.field_1724 && class_12972 instanceof class_1657 && (class_16573 = (class_1657)class_12972).method_5805() && !class_16573.method_31481() && class_16573.method_73183() == class_3102.field_1687 && (mouseAssist = aimAssist.a()) != null) {
            mouseAssist.hit(class_16573, System.nanoTime() / 1000000L);
        }
    }

    public static MouseAssist.Nudge mouseNudge(class_746 class_7462, double d, double d2, double d3) {
        AimAssist aimAssist = L;
        if (aimAssist == null || !aimAssist.isRuntimeActive()) {
            return MouseAssist.Nudge.STILL;
        }
        try {
            return aimAssist.F(class_7462, d, d2, d3);
        }
        catch (RuntimeException runtimeException) {
            aimAssist.N("Paused: aim correction failed");
            LarpLog.error("AimAssist", "Mouse correction failed; disabling and retaining native input", runtimeException);
            aimAssist.disable();
            return MouseAssist.Nudge.STILL;
        }
    }

    private MouseAssist.Nudge F(class_746 class_7462, double d, double d2, double d3) {
        String string = this.e();
        if (string != null || class_7462 != AimAssist.mc.field_1724) {
            this.N(string == null ? "Waiting for input" : string);
            return MouseAssist.Nudge.STILL;
        }
        MouseAssist mouseAssist = this.Y();
        if (mouseAssist == null) {
            this.N("Waiting for the feature to load");
            return MouseAssist.Nudge.STILL;
        }
        this.U(class_7462, mouseAssist);
        MouseAssist.Nudge nudge = mouseAssist.frame(class_7462, d, d2, d3, System.nanoTime() / 1000000L, (Double)this.D.getValue(), (Double)this.l.getValue(), (Double)this.m.getValue(), (Boolean)this.g.getValue());
        this.F(mouseAssist.status());
        return nudge;
    }

    private void U(class_746 class_7462, MouseAssist mouseAssist) {
        if (this.Y == class_7462 && this.h == AimAssist.mc.field_1687) {
            return;
        }
        mouseAssist.bind(this.Y != null, AimAssist.mc.field_1687);
        this.N("Waiting for input");
        this.Y = class_7462;
        this.h = AimAssist.mc.field_1687;
    }

    private String Y() {
        MouseAssist mouseAssist = this.a();
        return mouseAssist == null ? "" : mouseAssist.nearestRejection(AimAssist.mc.field_1724, (Double)this.D.getValue(), (Double)this.l.getValue());
    }

    private void F(String string) {
        if (this.A.equals(string)) {
            return;
        }
        this.A = string;
        if (!string.equals(u)) {
            this.z = "";
        }
    }

    private void S() {
        if (this.A.equals(u)) {
            this.z = this.Y();
        }
        String string = this.A + this.z;
        long l = System.nanoTime() / 1000000L;
        if (string.equals(this.S) || l - this.W < 1000L) {
            return;
        }
        this.W = l;
        this.S = string;
        LarpLog.info("AimAssist", "{}", string);
    }

    private void N(String string) {
        MouseAssist mouseAssist = this.a();
        if (mouseAssist != null) {
            mouseAssist.reset();
        }
        this.F(string);
    }

    private MouseAssist Y() {
        return P ? (T == null ? null : T.get()) : this.I();
    }

    private MouseAssist a() {
        return P ? (F == null ? null : F.get()) : this.I();
    }

    private MouseAssist I() {
        if (this.p == null) {
            this.p = new AimAssistFactory();
        }
        return this.p;
    }

    public static void useStreamedAssist(Supplier<MouseAssist> supplier, Supplier<MouseAssist> supplier2) {
        if (!P) {
            throw new IllegalStateException("The streamed Aim Assist host requires its bootstrap marker");
        }
        T = Objects.requireNonNull(supplier);
        F = Objects.requireNonNull(supplier2);
    }

    public static void onPositionCorrection(class_746 class_7462) {
        AimAssist aimAssist = L;
        if (aimAssist != null && aimAssist.Y == class_7462) {
            aimAssist.N("Waiting for input");
        }
    }

    public static void validateInputContext() {
        AimAssist aimAssist = L;
        if (aimAssist == null) {
            return;
        }
        class_310 class_3102 = AimAssist.getMc();
        MouseAssist mouseAssist = aimAssist.a();
        if (mouseAssist != null) {
            mouseAssist.expireHit(class_3102.field_1687, System.nanoTime() / 1000000L);
        }
        if (!aimAssist.isRuntimeActive()) {
            aimAssist.N("Waiting for input");
            return;
        }
        String string = aimAssist.e();
        if (string != null || aimAssist.Y != class_3102.field_1724 || aimAssist.h != class_3102.field_1687) {
            aimAssist.N(string == null ? "Waiting for input" : string);
        }
    }

    @Override
    public void onTick() {
        AimAssist.validateInputContext();
        this.S();
    }

    @Override
    public void onEnable() {
        this.N("Waiting for input");
        this.S = "";
        LarpLog.info("AimAssist", "Aim assistance active; range={}, FOV={}, speed={}, weapons={}, vertical={}", this.D.getValue(), this.l.getValue(), this.m.getValue(), this.N.getValue(), this.g.getValue());
    }

    @Override
    public void onDisable() {
        this.N("Waiting for input");
        this.Y = null;
        this.h = null;
    }

    @Override
    public Set<NetworkImpact> getNetworkImpacts() {
        return Set.of(NetworkImpact.VANILLA_INPUT);
    }

    @Override
    public String getStatus() {
        return this.A + this.z;
    }

    static {
        P = AimAssist.class.getResource("/larp-visuals-streamed.marker") != null;
    }
}

