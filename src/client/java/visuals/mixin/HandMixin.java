package visuals.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import visuals.Visuals;

@Mixin(ItemInHandRenderer.class)
public class HandMixin {
    @Inject(method = "renderArmWithItem", require = 0, at = @At(value = "INVOKE",
            target = "Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V", shift = At.Shift.AFTER, ordinal = 0))
    private void rotxMoveHand(AbstractClientPlayer player, float delta, float pitch, InteractionHand hand,
                              float swing, ItemStack stack, float equip, PoseStack pose,
                              SubmitNodeCollector collector, int light, CallbackInfo ci) {
        HumanoidArm arm = hand == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
        int side = arm == HumanoidArm.RIGHT ? 1 : -1;
        int[] v = Visuals.handValues;
        pose.translate(side * v[3] * 0.05f, v[4] * 0.05f, v[5] * 0.05f);
        // rotate around the hand itself, not around the camera
        pose.translate(side * 0.56f, -0.52f, -0.72f);
        pose.mulPose(Axis.XP.rotationDegrees(v[0] * 15));
        pose.mulPose(Axis.YP.rotationDegrees(side * v[1] * 15));
        pose.mulPose(Axis.ZP.rotationDegrees(side * v[2] * 15));
        if (hand == InteractionHand.MAIN_HAND && swing > 0) {
            float wave = (float) Math.sin(Math.sqrt(swing) * Math.PI);
            if (Visuals.swingMode == 1) {
                pose.mulPose(Axis.XP.rotationDegrees(-60 * wave));
            } else if (Visuals.swingMode == 2) {
                pose.mulPose(Axis.YP.rotationDegrees(side * 45 * wave));
                pose.mulPose(Axis.ZP.rotationDegrees(side * -40 * wave));
            } else if (Visuals.swingMode == 3) {
                pose.mulPose(Axis.YP.rotationDegrees(side * 360 * swing));
            }
        }
        pose.translate(side * -0.56f, 0.52f, 0.72f);
    }
}
