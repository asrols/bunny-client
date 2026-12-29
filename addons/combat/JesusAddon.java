import id.unicorn.UnicornAddon;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;

public class JesusAddon implements UnicornAddon {

    private static final double SURFACE_OFFSET = 0.01;
    private static final int SCAN_RADIUS = 1;
    private static final int SCAN_DEPTH = 2;

    private String status = "Waiting for input";
    private long lastSurfaceTick = Long.MIN_VALUE;

    @Override
    public String name() {
        return "Jesus";
    }

    @Override
    public String hudText(Minecraft mc) {
        return status;
    }

    @Override
    public void tick(Minecraft mc) {
        LocalPlayer player = mc.player;
        Level level = mc.level;

        if (player == null || level == null) {
            status = "Waiting for world";
            return;
        }
        if (!player.isAlive() || player.isSpectator()) {
            status = "Player unavailable";
            return;
        }
        if (mc.screen != null) {
            status = "Menu open";
            return;
        }
        if (mc.options.keyShift.isDown()) {
            status = "Swimming (sneak held)";
            return;
        }
        if (player.isFallFlying()) {
            status = "Fall flying";
            return;
        }
        if (player.isInWater()) {
            status = "In water";
            return;
        }

        BlockPos feet = player.blockPosition();
        BlockPos surfacePos = findWaterSurface(level, feet);
        if (surfacePos == null) {
            status = "Approach the water surface from above";
            return;
        }

        FluidState fluid = level.getFluidState(surfacePos);
        if (!fluid.is(FluidTags.WATER)) {
            status = "No water surface";
            return;
        }

        double surfaceY = surfacePos.getY() + fluid.getHeight(level, surfacePos) + SURFACE_OFFSET;
        Vec3 motion = player.getDeltaMovement();

        if (player.getY() < surfaceY) {
            player.setPos(player.getX(), surfaceY, player.getZ());
            player.setDeltaMovement(motion.x, 0.0, motion.z);
            player.setOnGround(true);
            lastSurfaceTick = level.getGameTime();
            status = "Walking on water";
        } else {
            status = "Approach the water surface from above";
        }
    }

    private BlockPos findWaterSurface(Level level, BlockPos feet) {
        for (int dx = -SCAN_RADIUS; dx <= SCAN_RADIUS; dx++) {
            for (int dz = -SCAN_RADIUS; dz <= SCAN_RADIUS; dz++) {
                for (int dy = 0; dy >= -SCAN_DEPTH; dy--) {
                    BlockPos pos = feet.offset(dx, dy, dz);
                    FluidState fluid = level.getFluidState(pos);
                    if (fluid.is(FluidTags.WATER) && fluid.isSource()) {
                        return pos;
                    }
                }
            }
        }
        return null;
    }
}
