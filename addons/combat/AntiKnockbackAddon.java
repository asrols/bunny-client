import id.unicorn.UnicornAddon;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class AntiKnockbackAddon implements UnicornAddon {

    private static final double HORIZONTAL = 0.0;
    private static final double VERTICAL = 0.0;

    private String status = "Waiting for input";

    @Override
    public String name() {
        return "Anti Knockback";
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

        status = "Horizontal: " + HORIZONTAL + ", Vertical: " + VERTICAL;
    }
}
