import id.unicorn.UnicornAddon;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import java.util.List;

public class EspAddon implements UnicornAddon {

    private static final double RANGE = 128.0;
    private static final int MAX_ENTITIES = 128;
    private static final boolean SHOW_PLAYERS = true;
    private static final boolean SHOW_MOBS = true;
    private static final boolean SHOW_ANIMALS = false;

    private String status = "Waiting for input";

    @Override
    public String name() {
        return "ESP";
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

        List<LivingEntity> entities = level.getEntitiesOfClass(
                LivingEntity.class,
                player.getBoundingBox().inflate(RANGE),
                e -> e != player && e.isAlive()
        );

        int count = 0;
        for (LivingEntity e : entities) {
            if (count >= MAX_ENTITIES) break;
            if (shouldShow(e)) {
                count++;
            }
        }

        status = "Entities in range: " + count;
    }

    private boolean shouldShow(LivingEntity entity) {
        if (entity instanceof Player) return SHOW_PLAYERS;
        if (entity instanceof net.minecraft.world.entity.monster.Enemy) return SHOW_MOBS;
        if (SHOW_ANIMALS && entity instanceof net.minecraft.world.entity.animal.Animal) return true;
        return false;
    }

    public static boolean isEntityVisible(LivingEntity entity) {
        if (entity == null) return false;
        if (entity instanceof Player && !SHOW_PLAYERS) return false;
        if (entity instanceof net.minecraft.world.entity.monster.Enemy && !SHOW_MOBS) return false;
        if (SHOW_ANIMALS && entity instanceof net.minecraft.world.entity.animal.Animal) return true;
        return false;
    }
}
