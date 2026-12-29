/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.larpclient.loader.features.combat.HoverTotemFactory
 *  net.minecraft.class_465
 */
package com.larpclient.module.modules.combat;

import com.larpclient.control.CameraState;
import com.larpclient.loader.TotemHover;
import com.larpclient.loader.features.combat.HoverTotemFactory;
import com.larpclient.module.Category;
import com.larpclient.module.Module;
import com.larpclient.module.NetworkImpact;
import com.larpclient.module.modules.combat.AutoTotem;
import com.larpclient.module.setting.BooleanSetting;
import com.larpclient.module.setting.NumberSetting;
import com.larpclient.render.LarpLog;
import java.util.Objects;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.class_465;

public final class HoverTotem
extends Module {
    private static HoverTotem Y;
    private final BooleanSetting o = this.addSetting(new BooleanSetting("Hotbar Refill", "After filling the offhand, move hovered totems into the chosen hotbar slot", false));
    private final NumberSetting l = this.addSetting(new NumberSetting("Hotbar Slot", "Hotbar slot to refill, replacing its current item when needed", 1.0, 1.0, 9.0, 1.0));
    private static final boolean c;
    private static Supplier<TotemHover> b;

    public HoverTotem() {
        super("HoverTotem", "Moves the totem you hover over into your offhand or a hotbar slot you pick", Category.COMBAT, -1);
        this.l.visibleWhen(this.o::getValue);
        Y = this;
    }

    public static HoverTotem getInstance() {
        return Y;
    }

    @Override
    public String getDisplayName() {
        return "Hover Totem";
    }

    @Override
    public Set<NetworkImpact> getNetworkImpacts() {
        return Set.of(NetworkImpact.SERVER_STATE_MODIFYING);
    }

    @Override
    public void onEnable() {
        LarpLog.debug("HoverTotem", "Ready for native container hover swaps; AutoTotem has priority", new Object[0]);
    }

    @Override
    public void onTick() {
        class_465 class_4652;
        Object object;
        block5: {
            block4: {
                if (!this.isInGame() || HoverTotem.mc.field_1761 == null || !HoverTotem.mc.field_1724.method_5805() || HoverTotem.mc.field_1724.method_7325() || HoverTotem.mc.field_1724.method_56992() || CameraState.free() || !mc.method_1569() || !((object = HoverTotem.mc.field_1755) instanceof class_465)) break block4;
                class_4652 = (class_465)object;
                if (!AutoTotem.busy()) break block5;
            }
            return;
        }
        object = this.V();
        if (object != null) {
            object.swap(mc, class_4652, (Boolean)this.o.getValue(), ((Double)this.l.getValue()).intValue());
        }
    }

    private TotemHover V() {
        if (c) {
            return b == null ? null : b.get();
        }
        return HoverTotemFactory.LOCAL;
    }

    public static void useStreamedHover(Supplier<TotemHover> supplier) {
        if (!c) {
            throw new IllegalStateException("The streamed Hover Totem host requires its bootstrap marker");
        }
        b = Objects.requireNonNull(supplier);
    }

    static {
        c = HoverTotem.class.getResource("/larp-visuals-streamed.marker") != null;
    }
}

