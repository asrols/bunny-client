/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.larpclient.loader.features.combat.SpinFactory
 *  net.minecraft.class_408
 *  net.minecraft.class_437
 */
package com.larpclient.module.modules.combat;

import com.larpclient.loader.ModelSpin;
import com.larpclient.loader.features.combat.SpinFactory;
import com.larpclient.module.Category;
import com.larpclient.module.Module;
import com.larpclient.module.setting.ModeSetting;
import com.larpclient.module.setting.NumberSetting;
import com.larpclient.render.LarpLog;
import java.util.Objects;
import java.util.function.Supplier;
import net.minecraft.class_408;
import net.minecraft.class_437;

/*
 * Duplicate member names - consider using --renamedupmembers true
 */
public final class SpinBot
extends Module {
    private static SpinBot r;
    private static final boolean B;
    private static Supplier<ModelSpin> h;
    private final NumberSetting u = this.addSetting(new NumberSetting("Speed", "Model spin speed in degrees per second", 360.0, 15.0, 1440.0, 15.0));
    private final ModeSetting b = this.addSetting(new ModeSetting("Direction", "Model spin direction", "Clockwise", "Clockwise", "Counterclockwise"));
    private ModelSpin P;
    private ModelSpin H;

    public SpinBot() {
        super("Spin Bot", "Spins your player model on your screen only. Where you actually face and move doesn't change", Category.COMBAT, -1);
        r = this;
    }

    public static SpinBot getInstance() {
        return r;
    }

    @Override
    public void onEnable() {
        SpinBot.getMc();
        this.H = this.Z();
        if (this.H != null) {
            this.H.start(this.Z());
        }
        LarpLog.info(this.getName(), "Enabled: client-side model spin at {} degrees/s, {}", this.u.getValue(), this.b.getValue());
    }

    @Override
    public void onDisable() {
        this.H = null;
        LarpLog.debug(this.getName(), "Disabled: native model facing restored", new Object[0]);
    }

    @Override
    public void onTick() {
        ModelSpin modelSpin = this.Z();
        if (modelSpin == null) {
            return;
        }
        if (modelSpin != this.H) {
            this.H = modelSpin;
            modelSpin.start(this.Z());
        }
        modelSpin.tick(((Double)this.u.getValue()).floatValue(), this.b.is("Clockwise"));
    }

    private float Z() {
        return SpinBot.mc.field_1724 == null ? 0.0f : SpinBot.mc.field_1724.field_6283;
    }

    public float renderBodyYaw(float f, float f2) {
        ModelSpin modelSpin = this.M();
        return modelSpin == null ? f : modelSpin.bodyYaw(f2);
    }

    public float renderHeadYaw(float f) {
        return this.M() == null ? f : 0.0f;
    }

    private ModelSpin M() {
        if (!this.isRuntimeActive() || mc == null || SpinBot.mc.field_1724 == null) {
            return null;
        }
        if (SpinBot.mc.field_1690 == null || SpinBot.mc.field_1690.method_31044().method_31034()) {
            return null;
        }
        class_437 class_4372 = SpinBot.mc.field_1755;
        if (class_4372 != null && !(class_4372 instanceof class_408)) {
            return null;
        }
        ModelSpin modelSpin = this.Z();
        return modelSpin != null && modelSpin == this.H ? modelSpin : null;
    }

    private ModelSpin Z() {
        if (B) {
            return h == null ? null : h.get();
        }
        if (this.P == null) {
            this.P = new SpinFactory();
        }
        return this.P;
    }

    public static void useStreamedSpin(Supplier<ModelSpin> supplier) {
        if (!B) {
            throw new IllegalStateException("The streamed Spin Bot host requires its bootstrap marker");
        }
        h = Objects.requireNonNull(supplier);
    }

    static {
        B = SpinBot.class.getResource("/larp-visuals-streamed.marker") != null;
    }
}

