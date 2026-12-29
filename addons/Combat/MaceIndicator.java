/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext
 *  net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents
 *  net.minecraft.class_12179
 *  net.minecraft.class_12180
 *  net.minecraft.class_1297
 *  net.minecraft.class_1309
 *  net.minecraft.class_238
 *  net.minecraft.class_239$class_240
 *  net.minecraft.class_243
 *  net.minecraft.class_310
 *  net.minecraft.class_3959
 *  net.minecraft.class_3959$class_242
 *  net.minecraft.class_3959$class_3960
 *  net.minecraft.class_3965
 *  net.minecraft.class_746
 */
package com.larpclient.module.modules.combat;

import com.larpclient.module.modules.combat.Mace;
import com.larpclient.render.ColorUtil;
import com.larpclient.render.Theme;
import java.util.Optional;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.class_12179;
import net.minecraft.class_12180;
import net.minecraft.class_1297;
import net.minecraft.class_1309;
import net.minecraft.class_238;
import net.minecraft.class_239;
import net.minecraft.class_243;
import net.minecraft.class_310;
import net.minecraft.class_3959;
import net.minecraft.class_3965;
import net.minecraft.class_746;

public final class MaceIndicator {
    private static final int q = 64;
    private static final float i = 3.5f;
    private static final double P = 0.06;
    private static final double o = 0.07;
    private static final double E = 1.8;
    private static Object G;
    private static long U;
    private static double u;
    private static double r;

    public static void init() {
        WorldRenderEvents.BEFORE_DEBUG_RENDER.register(MaceIndicator::g);
    }

    private static void g(WorldRenderContext worldRenderContext) {
        Mace mace = Mace.getInstance();
        class_310 class_3102 = class_310.method_1551();
        if (mace == null || !mace.isRuntimeActive() || class_3102.field_1724 == null || class_3102.field_1687 == null || class_3102.field_1755 != null || class_3102.field_1690.field_1842) {
            return;
        }
        float f = class_3102.method_61966().method_60637(false);
        MaceIndicator.R(mace, class_3102, f);
        MaceIndicator.L(mace, class_3102.field_1724, f);
    }

    private static void R(Mace mace, class_310 class_3102, float f) {
        class_746 class_7462 = class_3102.field_1724;
        long l = class_3102.field_1687.method_75260();
        if (G != class_3102.field_1687 || U != l) {
            G = class_3102.field_1687;
            U = l;
            u = mace.ringRange(class_7462);
            r = u > 0.0 ? MaceIndicator.O(class_3102, class_7462, u) : Double.NaN;
        }
        MaceIndicator.w(class_7462, u, r, f);
    }

    private static void w(class_746 class_7462, double d, double d2, float f) {
        Mace mace = Mace.getInstance();
        if (d <= 0.0 || Double.isNaN(d2) || mace == null) {
            return;
        }
        class_243 class_2432 = class_7462.method_30950(f);
        double d3 = mace.ringRadius(d, class_2432.field_1351 + (double)class_7462.method_5751(), d2);
        if (d3 <= 0.0) {
            return;
        }
        class_243 class_2433 = new class_243(class_2432.field_1352, d2 + 0.06, class_2432.field_1350);
        int n = ColorUtil.mix(Theme.accent, -1, 0.3) | 0xFF000000;
        for (int i = 0; i < 64; ++i) {
            class_12180.method_75546((class_243)MaceIndicator.x(class_2433, i, d3), (class_243)MaceIndicator.x(class_2433, i + 1, d3), (int)n, (float)3.5f);
        }
    }

    private static double O(class_310 class_3102, class_746 class_7462, double d) {
        class_243 class_2432;
        class_243 class_2433 = class_7462.method_73189().method_1031(0.0, 0.05, 0.0);
        class_3965 class_39652 = class_3102.field_1687.method_17742(new class_3959(class_2433, class_2432 = class_7462.method_33571().method_1023(0.0, 1.8 + d, 0.0), class_3959.class_3960.field_17558, class_3959.class_242.field_1348, (class_1297)class_7462));
        return class_39652.method_17783() == class_239.class_240.field_1332 ? class_39652.method_17784().field_1351 : Double.NaN;
    }

    private static void L(Mace mace, class_746 class_7462, float f) {
        class_1309 class_13092 = mace.markedTarget();
        if (class_13092 != null) {
            MaceIndicator.r(class_7462, class_13092, f);
        }
    }

    private static void r(class_746 class_7462, class_1309 class_13092, float f) {
        class_238 class_2383 = class_13092.method_5829().method_997(class_13092.method_30950(f).method_1020(class_13092.method_73189()));
        class_243 class_2432 = class_7462.method_5836(f);
        class_243 class_2433 = class_7462.method_5828(f);
        class_243 class_2434 = class_2432.method_1019(class_2433.method_1021(class_2432.method_1022(class_2383.method_1005()) + class_2383.method_995()));
        Optional optional = class_2383.method_1014((double)class_13092.method_5871()).method_992(class_2432, class_2434);
        int n = (optional.isPresent() ? ColorUtil.mix(Theme.accent, -8327246, 0.35) : ColorUtil.mix(Theme.accent, -12672, 0.5)) | 0xFF000000;
        class_12180.method_75541((class_238)class_2383, (class_12179)class_12179.method_75536((int)n, (float)2.0f)).method_75533();
        class_243 class_2435 = optional.orElseGet(() -> MaceIndicator.J(class_2432, class_2433, class_2383.method_1005()));
        class_12180.method_75541((class_238)new class_238(class_2435, class_2435).method_1014(0.07), (class_12179)class_12179.method_75539((int)n)).method_75533();
    }

    private static class_243 J(class_243 class_2432, class_243 class_2433, class_243 class_2434) {
        return class_2432.method_1019(class_2433.method_1021(Math.max(0.0, class_2434.method_1020(class_2432).method_1026(class_2433))));
    }

    private static class_243 x(class_243 class_2432, int n, double d) {
        double d2 = Math.PI * 2 * (double)n / 64.0;
        return class_2432.method_1031(Math.cos(d2) * d, 0.0, Math.sin(d2) * d);
    }

    private MaceIndicator() {
    }

    static {
        U = Long.MIN_VALUE;
        r = Double.NaN;
    }
}

