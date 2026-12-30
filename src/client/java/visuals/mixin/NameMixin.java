package visuals.mixin;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import visuals.Badge;

@Mixin(Player.class)
public class NameMixin {
    @Inject(method = "getDisplayName", at = @At("RETURN"), cancellable = true, require = 0)
    private void rotxBadge(CallbackInfoReturnable<Component> cir) {
        Player player = (Player) (Object) this;
        cir.setReturnValue(Badge.add(player.getGameProfile().name(), cir.getReturnValue()));
    }
}
