/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.larpclient.loader.features.combat.CrystalOptimizerFactory
 *  net.minecraft.class_1297
 *  net.minecraft.class_1511
 *  net.minecraft.class_1657
 *  net.minecraft.class_1799
 *  net.minecraft.class_1890
 *  net.minecraft.class_1893
 *  net.minecraft.class_310
 *  net.minecraft.class_5134
 *  net.minecraft.class_6880
 *  net.minecraft.class_7924
 */
package com.larpclient.module.modules.combat;

import com.larpclient.loader.CrystalRemoval;
import com.larpclient.loader.features.combat.CrystalOptimizerFactory;
import com.larpclient.module.Category;
import com.larpclient.module.Module;
import com.larpclient.render.LarpLog;
import java.util.Objects;
import java.util.function.Supplier;
import net.minecraft.class_1297;
import net.minecraft.class_1511;
import net.minecraft.class_1657;
import net.minecraft.class_1799;
import net.minecraft.class_1890;
import net.minecraft.class_1893;
import net.minecraft.class_310;
import net.minecraft.class_5134;
import net.minecraft.class_6880;
import net.minecraft.class_7924;

public final class CrystalOptimizer
extends Module {
    private static CrystalOptimizer g;
    private static final boolean J;
    private static Supplier<CrystalRemoval> n;
    private String p = "Ready";
    private boolean Y;

    public CrystalOptimizer() {
        super("Crystal Optimizer", "Removes crystals on your end as soon as you break them so you can place the next one faster", Category.COMBAT, -1);
        g = this;
    }

    public static boolean breaks(double d, int n) {
        return d > 0.0 || n > 0;
    }

    public static boolean canBreak(class_1657 class_16572) {
        class_1799 class_17992 = class_16572.method_59958();
        int n = class_16572.method_73183().method_30349().method_30530(class_7924.field_41265).method_46746(class_1893.field_9118).map(class_68832 -> class_1890.method_8225((class_6880)class_68832, (class_1799)class_17992)).orElse(0);
        return CrystalOptimizer.breaks(class_16572.method_45325(class_5134.field_23721), n);
    }

    public static void attacked(class_1657 class_16572, class_1297 class_12972) {
        CrystalOptimizer crystalOptimizer = g;
        if (crystalOptimizer == null || !crystalOptimizer.isRuntimeActive() || !(class_12972 instanceof class_1511)) {
            return;
        }
        class_1511 class_15112 = (class_1511)class_12972;
        class_310 class_3102 = CrystalOptimizer.getMc();
        if (class_16572 != class_3102.field_1724 || class_3102.field_1687 == null || class_3102.field_1761 == null || class_3102.field_1761.method_2928() || class_15112.method_73183() != class_3102.field_1687 || class_15112.method_31481() || class_15112.method_5655()) {
            return;
        }
        CrystalRemoval crystalRemoval = CrystalOptimizer.o();
        if (crystalRemoval == null) {
            return;
        }
        if (!crystalRemoval.removeHit(class_16572, class_15112, class_3102.field_1687)) {
            crystalOptimizer.p = "Your hit deals no damage";
            return;
        }
        crystalOptimizer.p = "Ready";
        if (!crystalOptimizer.Y) {
            LarpLog.debug("CrystalOptimizer", "First crystal {} removed locally after the attack packet", class_15112.method_5628());
            crystalOptimizer.Y = true;
        }
    }

    private static CrystalRemoval o() {
        if (J) {
            return n == null ? null : n.get();
        }
        return CrystalOptimizerFactory.LOCAL;
    }

    public static void useStreamedRemoval(Supplier<CrystalRemoval> supplier) {
        if (!J) {
            throw new IllegalStateException("The streamed Crystal Optimizer host requires its bootstrap marker");
        }
        n = Objects.requireNonNull(supplier);
    }

    @Override
    public String getStatus() {
        return this.isEnabled() ? this.p : "";
    }

    @Override
    public void onEnable() {
        this.p = "Ready";
        this.Y = false;
        LarpLog.info("CrystalOptimizer", "Enabled; crystals you break are removed client-side after the native attack", new Object[0]);
    }

    static {
        J = CrystalOptimizer.class.getResource("/larp-visuals-streamed.marker") != null;
    }
}

