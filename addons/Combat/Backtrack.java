/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.larpclient.loader.features.combat.BacktrackFactory
 *  io.netty.channel.ChannelFutureListener
 *  net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents
 *  net.minecraft.class_11980
 *  net.minecraft.class_12179
 *  net.minecraft.class_12180
 *  net.minecraft.class_1297
 *  net.minecraft.class_238
 *  net.minecraft.class_2535
 *  net.minecraft.class_2547
 *  net.minecraft.class_2596
 *  net.minecraft.class_2600
 *  net.minecraft.class_2658
 *  net.minecraft.class_2661
 *  net.minecraft.class_2670
 *  net.minecraft.class_2923
 *  net.minecraft.class_310
 *  net.minecraft.class_5890
 *  net.minecraft.class_5891
 *  net.minecraft.class_634
 *  net.minecraft.class_8042
 *  net.minecraft.class_8738
 *  net.minecraft.class_8739
 *  net.minecraft.class_9178
 */
package com.larpclient.module.modules.combat;

import com.larpclient.control.CombatServices;
import com.larpclient.loader.PacketBacktrack;
import com.larpclient.loader.features.combat.BacktrackFactory;
import com.larpclient.module.Category;
import com.larpclient.module.Module;
import com.larpclient.module.NetworkImpact;
import com.larpclient.module.setting.BooleanSetting;
import com.larpclient.module.setting.ColorSetting;
import com.larpclient.module.setting.ModeSetting;
import com.larpclient.module.setting.NumberSetting;
import com.larpclient.module.setting.Setting;
import io.netty.channel.ChannelFutureListener;
import java.util.Objects;
import java.util.Set;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.class_11980;
import net.minecraft.class_12179;
import net.minecraft.class_12180;
import net.minecraft.class_1297;
import net.minecraft.class_238;
import net.minecraft.class_2535;
import net.minecraft.class_2547;
import net.minecraft.class_2596;
import net.minecraft.class_2600;
import net.minecraft.class_2658;
import net.minecraft.class_2661;
import net.minecraft.class_2670;
import net.minecraft.class_2923;
import net.minecraft.class_310;
import net.minecraft.class_5890;
import net.minecraft.class_5891;
import net.minecraft.class_634;
import net.minecraft.class_8042;
import net.minecraft.class_8738;
import net.minecraft.class_8739;
import net.minecraft.class_9178;

public final class Backtrack
extends Module {
    private static Backtrack h;
    private final ModeSetting m = this.addSetting(new ModeSetting("Version", "Packet delay algorithm", "New", "Old", "New"));
    private final NumberSetting H = this.addSetting(new NumberSetting("Range Min", "Lower bound of the box distance to the target", 1.0, 0.0, 10.0, 0.1));
    private final NumberSetting u = this.addSetting(new NumberSetting("Range Max", "Upper bound of the box distance to the target", 3.0, 0.0, 10.0, 0.1));
    private final NumberSetting n = this.addSetting(new NumberSetting("Delay Min", "Shortest hold window in milliseconds", 280.0, 0.0, 2000.0, 1.0));
    private final NumberSetting F = this.addSetting(new NumberSetting("Delay Max", "Longest hold window in milliseconds", 480.0, 0.0, 2000.0, 1.0));
    private final NumberSetting g = this.addSetting(new NumberSetting("Next Backtrack Delay Min", "Shortest wait before the next window in milliseconds", 0.0, 0.0, 2000.0, 1.0));
    private final NumberSetting W = this.addSetting(new NumberSetting("Next Backtrack Delay Max", "Longest wait before the next window in milliseconds", 10.0, 0.0, 2000.0, 1.0));
    private final NumberSetting d = this.addSetting(new NumberSetting("Tracking Buffer", "Keep windows available after the target leaves range, in milliseconds", 500.0, 0.0, 2000.0, 1.0));
    private final NumberSetting p = this.addSetting(new NumberSetting("Chance", "Chance that an attack allows windows, in percent", 50.0, 0.0, 100.0, 1.0));
    private final BooleanSetting L = this.addSetting(new BooleanSetting("Pause On Hurt Time", "Skip windows while the target is hurt", false));
    private final NumberSetting D = this.addSetting(new NumberSetting("Hurt Time", "Target hurt time that pauses windows", 3.0, 0.0, 10.0, 1.0));
    private final ModeSetting N = this.addSetting(new ModeSetting("Target Mode", "Use the attacked entity or the nearest one in range", "Attack", "Attack", "Range"));
    private final NumberSetting b = this.addSetting(new NumberSetting("Time Since Last Attack", "How long an attack keeps windows available, in milliseconds", 1000.0, 0.0, 5000.0, 1.0));
    private final BooleanSetting R = this.addSetting(new BooleanSetting("Release Out Of Reach", "Release held packets as soon as the target's server position is too far to hit", true));
    private final NumberSetting c = this.addSetting(new NumberSetting("Release Distance", "Server position distance from your eyes that releases held packets. Vanilla ignores hits past 6", 6.0, 1.0, 10.0, 0.1));
    final ModeSetting esp = this.addSetting(new ModeSetting("ESP", "Draw the target's server position", "Box", "Box", "Wireframe", "Fill", "None"));
    final ColorSetting color = this.addSetting(new ColorSetting("Color", "Server position box color", -1));
    final ColorSetting gradient = this.addSetting(new ColorSetting("Gradient", "Second ESP color, blended toward the top", -6862849));
    final BooleanSetting ghostModel = this.addSetting(new BooleanSetting("Ghost Model", "Draw a hologram of the target at its server position", true));
    final BooleanSetting tether = this.addSetting(new BooleanSetting("Tether", "Link the displayed target to its server position", true));
    final BooleanSetting bloom = this.addSetting(new BooleanSetting("Bloom", "Glow pass for the ESP", true));
    private final BooleanSetting o = this.addSetting(new BooleanSetting("Through Walls", "Keep a faint outline visible behind blocks", true));
    private final NumberSetting i = this.addSetting(new NumberSetting("New Range Min", "Lower bound of the distance to the target player", 0.0, 0.0, 10.0, 0.01));
    private final NumberSetting S = this.addSetting(new NumberSetting("New Range Max", "Upper bound of the distance to the target player", 10.0, 0.0, 10.0, 0.01));
    private final NumberSetting T = this.addSetting(new NumberSetting("New Delay", "How long each held update waits, in milliseconds", 15000.0, 0.0, 15000.0, 1.0));
    private final BooleanSetting r = this.addSetting(new BooleanSetting("Only Attack", "Release held updates when the target moves closer", true));
    final PacketBacktrack.Settings settings = new PacketBacktrack.Settings(this, this.m, this.H, this.u, this.n, this.F, this.g, this.W, this.d, this.p, this.L, this.D, this.N, this.b, this.R, this.c, this.i, this.S, this.T, this.r);
    private static final boolean G;
    private static Supplier<PacketBacktrack> A;
    private static Supplier<PacketBacktrack> B;
    PacketBacktrack localBacktrack;
    private PacketBacktrack C;
    private volatile int U;

    public Backtrack() {
        super("Backtrack", "Keeps players at an older position for a moment so you can still hit them", Category.COMBAT, -1);
        h = this;
        if (!G) {
            this.localBacktrack = new BacktrackFactory();
        }
        this.H.rangeWith(this.u).label("Range");
        this.n.rangeWith(this.F).label("Delay");
        this.g.rangeWith(this.W).label("Next Backtrack Delay");
        this.i.rangeWith(this.S).label("New Range");
        this.d.decimalUnit("ms");
        this.p.decimalUnit("%");
        this.D.decimalUnit("");
        this.b.decimalUnit("ms").label("Last Attack Time To Work");
        this.T.decimalUnit("ms");
        for (Setting setting : new Setting[]{this.H, this.u, this.n, this.F, this.g, this.W, this.d, this.p, this.L, this.N, this.b}) {
            setting.visibleWhen(() -> this.m.is("Old"));
        }
        this.D.visibleWhen(() -> this.m.is("Old") && (Boolean)this.L.getValue() != false);
        this.c.visibleWhen(this.R::getValue);
        for (Setting setting : new Setting[]{this.color, this.gradient, this.ghostModel, this.tether, this.bloom, this.o}) {
            setting.visibleWhen(() -> !this.esp.is("None"));
        }
        for (Setting setting : new Setting[]{this.i, this.S, this.T, this.r}) {
            setting.visibleWhen(() -> this.m.is("New"));
        }
        WorldRenderEvents.BEFORE_DEBUG_RENDER.register(worldRenderContext -> this.h());
    }

    @Override
    public Set<NetworkImpact> getNetworkImpacts() {
        return Set.of(NetworkImpact.SERVER_STATE_MODIFYING);
    }

    @Override
    public String getStatus() {
        class_1297 class_12972;
        if (!this.isRuntimeActive()) {
            return "Inactive";
        }
        PacketBacktrack packetBacktrack = this.F();
        class_1297 class_12973 = class_12972 = packetBacktrack == null ? null : packetBacktrack.target();
        if (class_12972 == null) {
            return "Waiting for target";
        }
        int n = packetBacktrack.held();
        return "Tracking " + class_12972.method_5477().getString() + (String)(n > 0 ? " \u00b7 " + n + " held" : "");
    }

    @Override
    public void onEnable() {
        PacketBacktrack packetBacktrack = this.F();
        if (packetBacktrack != null) {
            packetBacktrack.enable(this.settings);
        }
        this.C = packetBacktrack;
        CombatServices.backtrackEspClear(this);
        this.V();
    }

    @Override
    public void onDisable() {
        this.U = 0;
        PacketBacktrack packetBacktrack = this.F();
        if (packetBacktrack != null) {
            packetBacktrack.disable(this.settings);
        }
        CombatServices.backtrackEspClear(this);
    }

    private void V() {
        PacketBacktrack packetBacktrack = this.F();
        this.U = !this.isRuntimeActive() || packetBacktrack == null ? 0 : packetBacktrack.routing(this.settings);
    }

    public static void routeOffThread(class_2596<?> class_25962, class_2547 class_25472) {
        Backtrack backtrack = h;
        if (backtrack == null || backtrack.U == 0 || !(class_25472 instanceof class_634)) {
            return;
        }
        class_634 class_6342 = (class_634)class_25472;
        class_310 class_3102 = Backtrack.getMc();
        if (class_3102 == null || class_3102.method_18854()) {
            return;
        }
        if (!(backtrack.U != 1 ? class_25962 instanceof class_2661 : Backtrack.offThread(class_25962))) {
            return;
        }
        class_2600.method_11074(class_25962, (class_2547)class_6342, (class_11980)class_3102.method_74186());
    }

    static boolean offThread(class_2596<?> class_25962) {
        return class_25962 instanceof class_2670 || class_25962 instanceof class_2661 || class_25962 instanceof class_2658 || class_25962 instanceof class_8739 || class_25962 instanceof class_8738 || class_25962 instanceof class_9178 || class_25962 instanceof class_5891 || class_25962 instanceof class_5890 || class_25962 instanceof class_2923;
    }

    public static boolean holdingIncoming() {
        Backtrack backtrack = h;
        PacketBacktrack packetBacktrack = backtrack == null ? null : backtrack.F();
        return packetBacktrack != null && packetBacktrack.holding();
    }

    public static boolean replaying() {
        Backtrack backtrack = h;
        PacketBacktrack packetBacktrack = backtrack == null ? null : backtrack.F();
        return packetBacktrack != null && packetBacktrack.replaying();
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public static boolean intercept(class_2596<?> class_25962, class_2547 class_25472, Runnable runnable) {
        Backtrack backtrack = h;
        class_310 class_3102 = Backtrack.getMc();
        if (backtrack == null || Backtrack.replaying() || !class_3102.method_18854() || class_25962 instanceof class_8042 || !(class_25472 instanceof class_634) || class_25472 != class_3102.method_1562() || !backtrack.isRuntimeActive()) {
            return false;
        }
        try {
            PacketBacktrack packetBacktrack = backtrack.H();
            boolean bl = packetBacktrack != null && packetBacktrack.receive(backtrack.settings, class_25962, runnable);
            return bl;
        }
        finally {
            backtrack.V();
        }
    }

    public static boolean holdOutgoing(class_2535 class_25352, class_2596<?> class_25962, ChannelFutureListener channelFutureListener, boolean bl) {
        Backtrack backtrack = h;
        class_310 class_3102 = Backtrack.getMc();
        if (backtrack == null || Backtrack.replaying() || class_3102 == null || !class_3102.method_18854() || !backtrack.isRuntimeActive() || class_3102.field_1724 == null || class_3102.field_1687 == null || class_3102.method_1562() == null || class_3102.method_1542() || class_25352 != class_3102.method_1562().method_48296()) {
            return false;
        }
        PacketBacktrack packetBacktrack = backtrack.H();
        return packetBacktrack != null && packetBacktrack.holdOutgoing(backtrack.settings, class_25352, class_25962, channelFutureListener, bl);
    }

    public static boolean bypassesOutgoing() {
        Backtrack backtrack = h;
        PacketBacktrack packetBacktrack = backtrack == null ? null : backtrack.F();
        return packetBacktrack != null && packetBacktrack.releasingPongs();
    }

    public static void attacked(class_1297 class_12972) {
        Backtrack backtrack = h;
        if (backtrack == null || class_12972 == null || !backtrack.isRuntimeActive() || !backtrack.isInGame()) {
            return;
        }
        try {
            PacketBacktrack packetBacktrack = backtrack.H();
            if (packetBacktrack != null) {
                packetBacktrack.attacked(backtrack.settings, class_12972);
            }
        }
        finally {
            backtrack.V();
        }
    }

    @Override
    public void onTick() {
        try {
            PacketBacktrack packetBacktrack = this.H();
            if (packetBacktrack != null) {
                packetBacktrack.tick(this.settings);
            }
        }
        finally {
            this.V();
        }
    }

    private PacketBacktrack H() {
        PacketBacktrack packetBacktrack;
        if (!G) {
            return this.T();
        }
        PacketBacktrack packetBacktrack2 = packetBacktrack = A == null ? null : A.get();
        if (packetBacktrack != null && packetBacktrack != this.C) {
            this.C = packetBacktrack;
            packetBacktrack.enable(this.settings);
        }
        return packetBacktrack;
    }

    private PacketBacktrack F() {
        return G ? (B == null ? null : B.get()) : this.T();
    }

    private PacketBacktrack T() {
        if (this.localBacktrack == null) {
            this.localBacktrack = new BacktrackFactory();
        }
        return this.localBacktrack;
    }

    public static void useStreamedBacktrack(Supplier<PacketBacktrack> supplier, Supplier<PacketBacktrack> supplier2) {
        if (!G) {
            throw new IllegalStateException("The streamed Backtrack host requires its bootstrap marker");
        }
        A = Objects.requireNonNull(supplier);
        B = Objects.requireNonNull(supplier2);
    }

    private void h() {
        class_238 class_2383;
        class_1297 class_12972;
        PacketBacktrack packetBacktrack = this.F();
        class_1297 class_12973 = class_12972 = packetBacktrack == null ? null : packetBacktrack.target();
        if (!this.isRuntimeActive() || !this.isInGame() || class_12972 == null || this.esp.is("None")) {
            return;
        }
        boolean bl = CombatServices.backtrackLuminous();
        class_238 class_2384 = bl ? CombatServices.backtrackGhost(this, class_12972) : null;
        class_238 class_2385 = class_2383 = class_2384 != null ? class_2384 : packetBacktrack.serverBox(this.settings);
        if (class_2383 == null) {
            return;
        }
        int n = (Integer)this.color.getValue() & 0xFFFFFF;
        if (!bl) {
            int n2 = this.esp.is("Fill") ? 0 : 0xE1000000 | n;
            int n3 = this.esp.is("Wireframe") ? 0 : 0x2D000000 | n;
            class_12180.method_75541((class_238)class_2383, (class_12179)class_12179.method_75537((int)n2, (float)1.0f, (int)n3)).method_75533();
        } else if (((Boolean)this.o.getValue()).booleanValue()) {
            int n4 = this.esp.is("Fill") ? 0 : 0x46000000 | n;
            int n5 = this.esp.is("Fill") ? 0x1E000000 | n : 0;
            class_12180.method_75541((class_238)class_2383, (class_12179)class_12179.method_75537((int)n4, (float)1.0f, (int)n5)).method_75533();
        }
    }

    static {
        G = Backtrack.class.getResource("/larp-visuals-streamed.marker") != null;
    }
}

