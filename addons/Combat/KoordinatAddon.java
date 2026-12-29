import id.unicorn.UnicornAddon;
import net.minecraft.client.Minecraft;

public class KoordinatAddon implements UnicornAddon {
    public String name() { return "Posisi Saya"; }

    @Override
    public String hudText(Minecraft mc) {
        return "X " + mc.player.getBlockX() + " Z " + mc.player.getBlockZ();
    }
}
