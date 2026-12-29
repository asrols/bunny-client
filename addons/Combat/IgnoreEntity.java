/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.larpclient.loader.features.combat.IgnoreFactory
 *  net.minecraft.class_1297
 *  net.minecraft.class_310
 */
package com.larpclient.module.modules.combat;

import com.larpclient.loader.PlacementPick;
import com.larpclient.loader.features.combat.IgnoreFactory;
import com.larpclient.module.Category;
import com.larpclient.module.Module;
import com.larpclient.module.NetworkImpact;
import com.larpclient.render.LarpLog;
import java.util.Objects;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.class_1297;
import net.minecraft.class_310;

public final class IgnoreEntity
extends Module {
    private static IgnoreEntity m;
    private static final boolean R;
    private static Supplier<PlacementPick> w;

    public IgnoreEntity() {
        super("IgnoreEntity", "Lets you place blocks, crystals and fluids through entities", Category.COMBAT, -1);
        m = this;
    }

    public static boolean ignores(class_1297 class_12972) {
        class_310 class_3102 = class_310.method_1551();
        if (m == null || !m.isRuntimeActive() || class_12972 == null || class_3102.field_1724 == null || class_3102.field_1687 == null || !class_3102.field_1690.field_1904.method_1434()) {
            return false;
        }
        PlacementPick placementPick = IgnoreEntity.t();
        return placementPick != null && placementPick.placing(class_3102.field_1724);
    }

    private static PlacementPick t() {
        return R ? (w == null ? null : w.get()) : IgnoreFactory.LOCAL;
    }

    public static void useStreamedPick(Supplier<PlacementPick> supplier) {
        if (!R) {
            throw new IllegalStateException("The streamed IgnoreEntity host requires its bootstrap marker");
        }
        w = Objects.requireNonNull(supplier);
    }

    @Override
    public void onEnable() {
        LarpLog.debug("IgnoreEntity", "Placement entity pick filter active", new Object[0]);
    }

    @Override
    public void onDisable() {
        LarpLog.debug("IgnoreEntity", "Placement entity pick filter released", new Object[0]);
    }

    @Override
    public Set<NetworkImpact> getNetworkImpacts() {
        return Set.of(NetworkImpact.VANILLA_INPUT);
    }

    static {
        R = IgnoreEntity.class.getResource("/larp-visuals-streamed.marker") != null;
    }
}

