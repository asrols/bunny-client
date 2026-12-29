/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.larpclient.loader.features.gameplay.TriggerFactory
 *  net.minecraft.class_1297
 */
package com.larpclient.module.modules.combat;

import com.larpclient.control.InteractionController;
import com.larpclient.gui.KeystrokesHud;
import com.larpclient.loader.TriggerAim;
import com.larpclient.loader.features.gameplay.TriggerFactory;
import com.larpclient.module.Category;
import com.larpclient.module.Module;
import com.larpclient.module.NetworkImpact;
import com.larpclient.module.setting.BooleanSetting;
import com.larpclient.module.setting.NumberSetting;
import com.larpclient.render.LarpLog;
import java.util.Objects;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.class_1297;

public class TriggerBot
extends Module {
    private final NumberSetting R = this.addSetting(new NumberSetting("Delay", "Attack delay (ticks)", 0.0, 0.0, 10.0, 1.0));
    private final BooleanSetting i = this.addSetting(new BooleanSetting("Players Only", "Only attack players", false));
    private final BooleanSetting t = this.addSetting(new BooleanSetting("Smart Delay", "Wait for attack cooldown", true));
    private static final boolean Y = TriggerBot.class.getResource("/larp-visuals-streamed.marker") != null;
    private static Supplier<TriggerAim> x;
    private TriggerAim O;
    private class_1297 d;
    private String U = "Waiting for a target";
    private long H;

    @Override
    public Module.TickPhase getTickPhase() {
        return Module.TickPhase.INTENT;
    }

    @Override
    public Set<NetworkImpact> getNetworkImpacts() {
        return Set.of(NetworkImpact.VANILLA_INPUT);
    }

    @Override
    public void onDisable() {
        this.N("Waiting for a target");
        LarpLog.debug("TriggerBot", "Released target and queued attack", new Object[0]);
    }

    private void N(String string) {
        this.d = null;
        TriggerAim triggerAim = this.A();
        if (triggerAim != null) {
            triggerAim.clear();
        }
        InteractionController.cancel(this);
        this.V(string);
    }

    public TriggerBot() {
        super("TriggerBot", "Attacks whatever you're aiming at", Category.COMBAT, -1);
    }

    @Override
    public void onTick() {
        if (!this.V()) {
            this.N("Paused: input unavailable");
            return;
        }
        TriggerAim triggerAim = this.A();
        if (triggerAim == null) {
            this.N("Waiting for the feature to load");
            return;
        }
        class_1297 class_12972 = triggerAim.target(TriggerBot.mc.field_1724, TriggerBot.mc.field_1687, (Boolean)this.i.getValue());
        if (class_12972 == null) {
            this.N("Waiting for a target");
            return;
        }
        String string2 = InteractionController.rejection(class_12972, TriggerBot.mc.field_1724.method_55755(), TriggerBot.mc.field_1724.method_5720());
        if (string2 != null) {
            this.N("Waiting: " + string2);
            return;
        }
        this.d = class_12972;
        if (!triggerAim.ready(class_12972, TriggerBot.mc.field_1687.method_75260(), ((Double)this.R.getValue()).intValue())) {
            this.V("Waiting for delay");
            return;
        }
        if (((Boolean)this.t.getValue()).booleanValue() && !InteractionController.cooldownReady()) {
            this.V("Waiting for attack cooldown");
            return;
        }
        this.V("Ready");
        InteractionController.requestTracked(this, class_12972, TriggerBot.mc.field_1724.method_55755(), (Boolean)this.t.getValue(), () -> this.V() && this.d == class_12972 && triggerAim.valid(class_12972, TriggerBot.mc.field_1724, TriggerBot.mc.field_1687, (Boolean)this.i.getValue()), 1, () -> {
            triggerAim.completed(class_12972, TriggerBot.mc.field_1687.method_75260());
            KeystrokesHud.assistedAttack();
            this.V("Attacked " + class_12972.method_5477().getString());
        }, string -> this.V("Waiting: " + string));
    }

    private boolean V() {
        return this.isInGame() && InteractionController.allowed() && mc.method_1569() && mc.method_18506() == null && !TriggerBot.mc.field_1724.method_6115() && !TriggerBot.mc.field_1690.field_1904.method_1434();
    }

    private TriggerAim A() {
        if (Y) {
            return x == null ? null : x.get();
        }
        if (this.O == null) {
            this.O = new TriggerFactory();
        }
        return this.O;
    }

    public static void useStreamedAim(Supplier<TriggerAim> supplier) {
        if (!Y) {
            throw new IllegalStateException("The streamed TriggerBot host requires its bootstrap marker");
        }
        x = Objects.requireNonNull(supplier);
    }

    private void V(String string) {
        if (this.U.equals(string)) {
            return;
        }
        this.U = string;
        long l = System.nanoTime() / 1000000L;
        if (l - this.H >= 1000L) {
            this.H = l;
            LarpLog.debug("TriggerBot", "{}", string);
        }
    }

    @Override
    public void onEnable() {
        this.N("Waiting for a target");
        LarpLog.debug("TriggerBot", "Fresh body-ray trigger active; delay={}, cooldown={}, players={}", this.R.getValue(), this.t.getValue(), this.i.getValue());
    }

    @Override
    public String getStatus() {
        return this.U;
    }
}

