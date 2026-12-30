package visuals.mixin;

import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SkyRenderer;
import net.minecraft.client.renderer.state.SkyRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import visuals.Visuals;

@Mixin(SkyRenderer.class)
public class SkyMixin {
    @Inject(method = "extractRenderState", at = @At("TAIL"), require = 0)
    private void rotxSky(ClientLevel level, float delta, Camera camera, SkyRenderState state, CallbackInfo ci) {
        int color = Visuals.skyColor();
        if (color == 0) return;
        state.skyColor = color;
        state.sunriseAndSunsetColor = 0;
        if (Visuals.shaderSky != 2) state.starBrightness = 1;
    }
}
