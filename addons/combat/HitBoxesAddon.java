import id.unicorn.UnicornAddon;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

public class HitBoxesAddon implements UnicornAddon {

    private static final double EXPAND = 0.3;
    private static final boolean PLAYERS = true;
    private static final boolean MOBS = true;

    private String status = "Waiting for input";

    @Override
    public String name() {
        return "Hitbox Expander";
    }

    @Override
    public String hudText(Minecraft mc) {
        return status;
    }

    @Override
    public void tick(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) {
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
        if (!PLAYERS && !MOBS) {
            status = "No target types selected";
            return;
        }

        int expanded = 0;
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (entity == player) continue;
            if (!(entity instanceof LivingEntity)) continue;
            if (entity instanceof Player && !PLAYERS) continue;
            if (!(entity instanceof Player) && !MOBS) continue;
            if (!entity.isAlive()) continue;

            AABB box = entity.getBoundingBox();
            double minX = box.minX - EXPAND;
            double minY = box.minY - EXPAND;
            double minZ = box.minZ - EXPAND;
            double maxX = box.maxX + EXPAND;
            double maxY = box.maxY + EXPAND;
            double maxZ = box.maxZ + EXPAND;
            entity.setBoundingBox(new AABB(minX, minY, minZ, maxX, maxY, maxZ));
            expanded++;
        }

        status = expanded > 0
                ? String.format("Expanding %d entities by %.2f", expanded, EXPAND)
                : "No entities in range";
    }
}
