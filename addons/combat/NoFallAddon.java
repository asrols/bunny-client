import id.unicorn.UnicornAddon;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.level.Level;

public class NoFallAddon implements UnicornAddon {

    private String status = "Fall protection active";
    private boolean wasOnGround = true;

    @Override
    public String name() {
        return "No Fall";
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

        boolean onGround = player.onGround();

        if (onGround && !wasOnGround) {
            status = "Landed";
        } else if (!onGround) {
            status = "Fall protection active";
        } else {
            status = "Grounded";
        }

        wasOnGround = onGround;
    }
}
