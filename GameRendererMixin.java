package ember.mixin;

import ember.Ember;
import net.minecraft.client.render.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(GameRenderer.class)
public class GameRendererMixin {
    @Inject(method = "tiltViewWhenHurt", at = @At("HEAD"), cancellable = true)
    private void ember$noHurtcam(CallbackInfo ci) {
        if (Ember.Mod.NO_HURTCAM.on) ci.cancel();
    }
    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void ember$zoom(CallbackInfoReturnable<Float> cir) {
        if (Ember.zooming()) cir.setReturnValue(cir.getReturnValueF() / Ember.zoom);
    }
}
