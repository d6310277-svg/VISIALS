package visuals.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import visuals.Visuals;

@Mixin(ItemInHandRenderer.class)
public class HandMixin {
    @Inject(method = "renderHandsWithItems", at = @At("HEAD"), require = 0)
    private void rotxMoveHand(float delta, PoseStack pose, SubmitNodeCollector collector,
                              LocalPlayer player, int light, CallbackInfo ci) {
        float[] o = Visuals.HAND_OFFSETS[Visuals.hand];
        pose.translate(o[0], o[1], o[2]);
    }
}
