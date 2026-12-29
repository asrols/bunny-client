/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.class_10017
 *  net.minecraft.class_10055
 *  net.minecraft.class_12075
 *  net.minecraft.class_1297
 *  net.minecraft.class_238
 *  net.minecraft.class_243
 *  net.minecraft.class_310
 */
package com.larpclient.module.modules.combat;

import com.larpclient.loader.PacketBacktrack;
import com.larpclient.module.modules.combat.Backtrack;
import com.larpclient.render.ColorUtil;
import com.larpclient.render.EffectCurve;
import com.larpclient.render.ModelVisualRenderer;
import com.larpclient.render.ParticleEmitter;
import com.larpclient.render.ParticleEngine;
import com.larpclient.render.Render3D;
import com.larpclient.render.RenderProfiler;
import com.larpclient.render.TrailGeometry;
import com.larpclient.render.VisualClock;
import com.larpclient.render.effect.WorldVisualEffect;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.class_10017;
import net.minecraft.class_10055;
import net.minecraft.class_12075;
import net.minecraft.class_1297;
import net.minecraft.class_238;
import net.minecraft.class_243;
import net.minecraft.class_310;

public final class BacktrackEsp
implements WorldVisualEffect {
    private static final Map<Backtrack, BacktrackEsp> p = new WeakHashMap<Backtrack, BacktrackEsp>();
    private static final double H = 0.55;
    private static final int[][] T = new int[][]{{0, 1}, {2, 3}, {4, 5}, {6, 7}, {0, 2}, {1, 3}, {4, 6}, {5, 7}, {0, 4}, {1, 5}, {2, 6}, {3, 7}};
    private final Backtrack O;
    private final TrailGeometry.Path F = new TrailGeometry.Path(25);
    private boolean P;
    private boolean Y;
    private Object E;
    private int h = -1;
    private int n;
    private int y;
    private class_243 t;
    private double A;
    private double Q;
    private double w;
    private double v;
    private double G;
    private double a = -1.0;
    private class_10017 s;
    private class_243 X;
    private double d;
    private double m;
    private double j = -10.0;

    private BacktrackEsp(Backtrack backtrack) {
        this.O = backtrack;
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public static BacktrackEsp of(Backtrack backtrack) {
        Map<Backtrack, BacktrackEsp> map = p;
        synchronized (map) {
            return p.computeIfAbsent(backtrack, BacktrackEsp::new);
        }
    }

    public boolean active() {
        return this.O.isRuntimeActive();
    }

    public void markRelease(class_238 class_2383) {
        this.X = new class_243((class_2383.field_1323 + class_2383.field_1320) / 2.0, class_2383.field_1322, (class_2383.field_1321 + class_2383.field_1324) / 2.0);
        this.d = Math.max(class_2383.method_17939(), class_2383.method_17941()) / 2.0;
        this.m = class_2383.method_17940();
        this.j = VisualClock.time();
    }

    public class_238 ghostBox(class_1297 class_12972) {
        return this.t != null && this.h == class_12972.method_5628() ? new class_238(this.t.field_1352 - this.A, this.t.field_1351, this.t.field_1350 - this.Q, this.t.field_1352 + this.A, this.t.field_1351 + this.w, this.t.field_1350 + this.Q) : null;
    }

    private class_238 s() {
        PacketBacktrack packetBacktrack = this.O.localBacktrack;
        return packetBacktrack == null ? null : packetBacktrack.serverBox(this.O.settings);
    }

    private class_1297 X() {
        PacketBacktrack packetBacktrack = this.O.localBacktrack;
        return packetBacktrack == null ? null : packetBacktrack.target();
    }

    private int B() {
        PacketBacktrack packetBacktrack = this.O.localBacktrack;
        return packetBacktrack == null ? 0 : packetBacktrack.held();
    }

    @Override
    public String effectName() {
        return "Backtrack";
    }

    @Override
    public void tick(class_310 class_3102) {
    }

    @Override
    public boolean glowing() {
        return this.P && this.Y;
    }

    @Override
    public void clear() {
        this.P = false;
        this.X = null;
        this.t = null;
        this.s = null;
        this.E = null;
        this.h = -1;
        this.v = 0.0;
        this.G = 0.0;
        this.a = -1.0;
        this.j = -10.0;
        this.F.clear();
    }

    @Override
    public void prepare(float f, class_12075 class_120752) {
        class_243 class_2432;
        class_10017 class_100172;
        class_310 class_3102 = class_310.method_1551();
        this.P = false;
        this.s = null;
        this.F.clear();
        if (class_3102 == null || class_3102.field_1724 == null || class_3102.field_1687 == null || this.O.esp.is("None")) {
            this.clear();
            return;
        }
        double d = VisualClock.time();
        double d2 = VisualClock.delta();
        this.Y = (Boolean)this.O.bloom.getValue();
        this.n = (Integer)this.O.color.getValue();
        this.y = (Integer)this.O.gradient.getValue();
        this.a = this.X != null && d - this.j < 0.55 ? Math.max(0.0, d - this.j) / 0.55 : -1.0;
        class_238 class_2383 = this.s();
        if (class_2383 == null) {
            this.t = null;
            this.h = -1;
            this.G = 0.0;
            this.P = this.a >= 0.0;
            return;
        }
        class_1297 class_12972 = this.X();
        class_243 class_2433 = new class_243((class_2383.field_1323 + class_2383.field_1320) / 2.0, class_2383.field_1322, (class_2383.field_1321 + class_2383.field_1324) / 2.0);
        boolean bl = this.t != null && this.h == class_12972.method_5628() && this.E == class_3102.field_1687 && this.t.method_1025(class_2433) < 16.0;
        this.t = bl ? this.t.method_35590(class_2433, 1.0 - Math.exp(-d2 * 24.0)) : class_2433;
        this.h = class_12972.method_5628();
        this.E = class_3102.field_1687;
        this.A = class_2383.method_17939() / 2.0;
        this.Q = class_2383.method_17941() / 2.0;
        this.w = class_2383.method_17940();
        this.G += ((double)(this.B() > 0 ? 1 : 0) - this.G) * (1.0 - Math.exp(-d2 * 10.0));
        class_243 class_2434 = class_12972.method_30950(f);
        this.v = EffectCurve.smooth((class_2434.method_1022(this.t) - 0.05) / 0.45);
        if (((Boolean)this.O.ghostModel.getValue()).booleanValue() && this.v > 0.01) {
            class_100172 = ModelVisualRenderer.snapshot(class_12972, f);
            class_100172.field_53325 = this.t.field_1352;
            class_100172.field_53326 = this.t.field_1351;
            class_100172.field_53327 = this.t.field_1350;
            class_100172.field_53337 = null;
            if (class_100172 instanceof class_10055) {
                class_2432 = (class_10055)class_100172;
                class_2432.field_53525 = null;
            }
            class_100172.field_60160 = null;
            class_100172.field_53335 = false;
            class_100172.field_61823.clear();
            class_100172.field_61821 = 0;
            this.s = class_100172;
        }
        if (((Boolean)this.O.tether.getValue()).booleanValue() && this.v > 0.01) {
            class_100172 = class_2434.method_1031(0.0, this.w * 0.55, 0.0);
            class_2432 = this.t.method_1031(0.0, this.w * 0.55, 0.0);
            double d3 = Math.min(0.3, class_100172.method_1022(class_2432) * 0.12);
            for (int i = 0; i <= 24; ++i) {
                double d4 = (double)i / 24.0;
                double d5 = Math.pow(0.5 + 0.5 * Math.cos((d4 * 2.5 - d * 1.6) * Math.PI * 2.0), 6.0);
                double d6 = EffectCurve.smooth(d4 / 0.12) * EffectCurve.smooth((1.0 - d4) / 0.12);
                this.F.add(class_100172.method_35590(class_2432, d4).method_1031(0.0, Math.sin(Math.PI * d4) * d3, 0.0), 0.03 * (1.0 + 0.7 * d5) * (0.35 + 0.65 * d6), ColorUtil.fade(ColorUtil.mix(this.n, this.y, d4), this.v * (0.3 + 0.7 * d5)));
            }
            this.F.join(class_120752.field_63078);
        }
        this.P = true;
    }

    @Override
    public void render(Render3D render3D, boolean bl) {
        if (!this.P || bl && !this.Y) {
            return;
        }
        long l = RenderProfiler.begin();
        double d = VisualClock.time();
        if (this.t != null) {
            double d2 = 0.65 + 0.35 * this.G;
            class_238 class_2383 = new class_238(this.t.field_1352 - this.A, this.t.field_1351, this.t.field_1350 - this.Q, this.t.field_1352 + this.A, this.t.field_1351 + this.w, this.t.field_1350 + this.Q).method_1014(0.03);
            if (this.s != null) {
                render3D.model(this.s, ModelVisualRenderer.Material.HOLOGRAM, ColorUtil.mix(this.n, this.y, 0.4), 0.55 * this.v * (bl ? 0.5 : 1.0));
            }
            render3D.blend(ParticleEmitter.Blend.ADDITIVE);
            if (!this.O.esp.is("Fill")) {
                this.J(render3D, class_2383, d, d2);
            }
            if (!this.O.esp.is("Wireframe")) {
                this.X(render3D, class_2383, d, d2);
            }
            this.b(render3D, class_2383, d, d2);
            this.v(render3D, class_2383, d, d2, bl);
            if (this.F.size() > 1) {
                render3D.joinedRibbon(this.F, true);
            }
            render3D.blend(ParticleEmitter.Blend.ALPHA);
            if (!bl && !this.O.esp.is("Wireframe")) {
                this.o(render3D, class_2383, d2);
            }
        }
        if (this.a >= 0.0) {
            render3D.blend(ParticleEmitter.Blend.ADDITIVE);
            this.p(render3D, this.a);
            render3D.blend(ParticleEmitter.Blend.ALPHA);
        }
        RenderProfiler.end("Backtrack ESP", l);
    }

    private static class_243 W(class_238 class_2383, int n) {
        return new class_243((n & 1) == 0 ? class_2383.field_1323 : class_2383.field_1320, (n & 2) == 0 ? class_2383.field_1322 : class_2383.field_1325, (n & 4) == 0 ? class_2383.field_1321 : class_2383.field_1324);
    }

    private void J(Render3D render3D, class_238 class_2383, double d, double d2) {
        class_243 class_2432 = class_2383.method_1005();
        for (int[] nArray : T) {
            class_243 class_2433 = BacktrackEsp.W(class_2383, nArray[0]);
            class_243 class_2434 = BacktrackEsp.W(class_2383, nArray[1]);
            for (int i = 0; i < 6; ++i) {
                class_243 class_2435 = class_2433.method_35590(class_2434, (double)i / 6.0);
                class_243 class_2436 = class_2433.method_35590(class_2434, (double)(i + 1) / 6.0);
                render3D.layeredRibbon(class_2435.field_1352, class_2435.field_1351, class_2435.field_1350, class_2436.field_1352, class_2436.field_1351, class_2436.field_1350, 0.045, 0.045, this.Q(class_2383, class_2432, class_2435, d, d2), this.Q(class_2383, class_2432, class_2436, d, d2));
            }
        }
    }

    private int Q(class_238 class_2383, class_243 class_2432, class_243 class_2433, double d, double d2) {
        double d3 = Math.clamp((class_2433.field_1351 - class_2383.field_1322) / Math.max(1.0E-6, class_2383.method_17940()), 0.0, 1.0);
        double d4 = Math.atan2(class_2433.field_1350 - class_2432.field_1350, class_2433.field_1352 - class_2432.field_1352);
        double d5 = Math.pow(0.5 + 0.5 * Math.cos(d4 * 2.0 + d3 * 4.0 - d * 3.2), 10.0);
        int n = ColorUtil.mix(this.n, this.y, d3);
        return ColorUtil.fade(ColorUtil.mix(n, n | 0xFFFFFF, d5 * 0.6), d2 * (0.6 + 0.4 * d5));
    }

    private void X(Render3D render3D, class_238 class_2383, double d, double d2) {
        double d3 = d * 1.6;
        double d4 = 0.5 - 0.5 * Math.cos(d3);
        double d5 = Math.sin(d3);
        for (int i = 0; i < 3; ++i) {
            double d6 = Math.clamp(d4 - Math.signum(d5) * (double)i * 0.07, 0.0, 1.0);
            double d7 = i == 0 ? 0.85 : 0.4 / (double)i * Math.abs(d5);
            int n = ColorUtil.fade(ColorUtil.mix(this.n, this.y, d6), d7 * d2);
            double d8 = class_2383.field_1322 + class_2383.method_17940() * d6;
            double d9 = i == 0 ? 0.04 : 0.025;
            render3D.layeredRibbon(class_2383.field_1323, d8, class_2383.field_1321, class_2383.field_1320, d8, class_2383.field_1321, d9, d9, n, n);
            render3D.layeredRibbon(class_2383.field_1320, d8, class_2383.field_1321, class_2383.field_1320, d8, class_2383.field_1324, d9, d9, n, n);
            render3D.layeredRibbon(class_2383.field_1320, d8, class_2383.field_1324, class_2383.field_1323, d8, class_2383.field_1324, d9, d9, n, n);
            render3D.layeredRibbon(class_2383.field_1323, d8, class_2383.field_1324, class_2383.field_1323, d8, class_2383.field_1321, d9, d9, n, n);
        }
    }

    private void b(Render3D render3D, class_238 class_2383, double d, double d2) {
        class_243 class_2432 = class_2383.method_1005();
        double d3 = Math.max(class_2383.method_17939(), class_2383.method_17941()) * 0.75;
        double d4 = class_2383.field_1322 + 0.02;
        double d5 = d / 1.3 - Math.floor(d / 1.3);
        render3D.softRing(class_2432.field_1352, d4, class_2432.field_1350, d3 * (1.0 + 0.04 * Math.sin(d * 3.0)), 0.14, ColorUtil.fade(this.y, 0.7 * d2));
        render3D.softRing(class_2432.field_1352, d4, class_2432.field_1350, d3 * (1.0 + d5 * 1.1), 0.1, ColorUtil.fade(this.n, 0.5 * d2 * (1.0 - d5) * (1.0 - d5)));
    }

    private void v(Render3D render3D, class_238 class_2383, double d, double d2, boolean bl) {
        for (int i = 0; i < 8; ++i) {
            class_243 class_2432 = BacktrackEsp.W(class_2383, i);
            double d3 = 0.5 + 0.5 * Math.sin(d * 4.5 + (double)i * 1.9);
            int n = ColorUtil.mix((i & 2) == 0 ? this.n : this.y, -1, 0.45);
            render3D.particle(class_2432.field_1352, class_2432.field_1351, class_2432.field_1350, bl ? 0.22 : 0.16, 0.0, ColorUtil.fade(n, (bl ? 0.35 : 0.2) * d2), ParticleEngine.Style.Glow, 0.0, 0.0, 0.0);
            if (bl) continue;
            render3D.sprite(class_2432.field_1352, class_2432.field_1351, class_2432.field_1350, 0.05 + 0.035 * d3, d * 0.8 + (double)i, ColorUtil.fade(n, d2 * (0.55 + 0.45 * d3)));
        }
    }

    private void o(Render3D render3D, class_238 class_2383, double d) {
        double[][] dArrayArray;
        double d2 = this.O.esp.is("Fill") ? 1.8 : 1.0;
        int n = ColorUtil.fade(this.n, 0.16 * d2 * d);
        int n2 = ColorUtil.fade(this.y, 0.035 * d2 * d);
        for (double[] dArray : dArrayArray = new double[][]{{class_2383.field_1323, class_2383.field_1321, class_2383.field_1320, class_2383.field_1321}, {class_2383.field_1320, class_2383.field_1321, class_2383.field_1320, class_2383.field_1324}, {class_2383.field_1320, class_2383.field_1324, class_2383.field_1323, class_2383.field_1324}, {class_2383.field_1323, class_2383.field_1324, class_2383.field_1323, class_2383.field_1321}}) {
            render3D.vertex(dArray[0], class_2383.field_1322, dArray[1], n);
            render3D.vertex(dArray[2], class_2383.field_1322, dArray[3], n);
            render3D.vertex(dArray[2], class_2383.field_1325, dArray[3], n2);
            render3D.vertex(dArray[0], class_2383.field_1325, dArray[1], n2);
        }
        render3D.vertex(class_2383.field_1323, class_2383.field_1325, class_2383.field_1321, n2);
        render3D.vertex(class_2383.field_1320, class_2383.field_1325, class_2383.field_1321, n2);
        render3D.vertex(class_2383.field_1320, class_2383.field_1325, class_2383.field_1324, n2);
        render3D.vertex(class_2383.field_1323, class_2383.field_1325, class_2383.field_1324, n2);
    }

    private void p(Render3D render3D, double d) {
        double d2 = 1.0 - Math.pow(1.0 - d, 3.0);
        double d3 = Math.pow(1.0 - d, 1.5);
        class_243 class_2432 = this.X;
        double d4 = this.d * 1.5 * (1.0 + d2 * 2.2);
        double d5 = class_2432.field_1351 + 0.03;
        render3D.softRing(class_2432.field_1352, d5, class_2432.field_1350, d4, 0.05 + 0.22 * (1.0 - d), ColorUtil.fade(this.n, 0.9 * d3));
        render3D.softRing(class_2432.field_1352, d5, class_2432.field_1350, d4 * 0.7, 0.12, ColorUtil.fade(this.y, 0.6 * d3));
        class_238 class_2383 = new class_238(class_2432.field_1352 - this.d, class_2432.field_1351, class_2432.field_1350 - this.d, class_2432.field_1352 + this.d, class_2432.field_1351 + this.m, class_2432.field_1350 + this.d).method_1014(0.35 * d2);
        int n = ColorUtil.fade(ColorUtil.mix(this.n, this.y, 0.5), d3 * d3);
        int[][] nArray = T;
        int n2 = nArray.length;
        for (int i = 0; i < n2; ++i) {
            int[] nArray2 = nArray[i];
            class_243 class_2433 = BacktrackEsp.W(class_2383, nArray2[0]);
            class_243 class_2434 = BacktrackEsp.W(class_2383, nArray2[1]);
            render3D.layeredRibbon(class_2433.field_1352, class_2433.field_1351, class_2433.field_1350, class_2434.field_1352, class_2434.field_1351, class_2434.field_1350, 0.05, 0.05, n, n);
        }
        int n3 = ColorUtil.fade(ColorUtil.mix(this.y, -1, 0.5), d3);
        for (n2 = 0; n2 < 12; ++n2) {
            double d6 = (double)n2 * Math.PI / 6.0 + d;
            double d7 = Math.cos(d6);
            double d8 = Math.sin(d6);
            render3D.particle(class_2432.field_1352 + d7 * d4, d5 + 0.1 + (double)(n2 % 2) * d2 * 0.4, class_2432.field_1350 + d8 * d4, 0.02 + 0.06 * (1.0 - d), d6, n3, ParticleEngine.Style.Spark, d7, 0.0, d8);
        }
    }
}

