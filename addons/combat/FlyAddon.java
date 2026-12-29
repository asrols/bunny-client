import id.unicorn.UnicornAddon;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Abilities;

public class FlyAddon implements UnicornAddon {

    private static final double SPEED = 2.0;
    private static final double GLIDE_SPEED = 0.02;
    private static final boolean GLIDE_MODE = false;

    private String status = "Waiting for input";
    private boolean wasFlying = false;

    @Override
    public String name() {
        return "Fly";
    }

    @Override
    public String hudText(Minecraft mc) {
        return status;
    }

    @Override
    public void tick(Minecraft mc) {
        LocalPlayer player = mc.player;

        if (player == null) {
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

        Abilities abilities = player.getAbilities();

        if (GLIDE_MODE) {
            status = "Gliding at " + GLIDE_SPEED;
            return;
        }

        if (!abilities.mayfly) {
            abilities.mayfly = true;
            status = "Flight enabled";
        } else {
            status = "Flight active";
        }

        if (!abilities.flying && !player.onGround()) {
            abilities.flying = true;
            wasFlying = true;
        }
    }
}
