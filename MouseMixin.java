package ember.mixin;

import ember.Ember;
import net.minecraft.client.Mouse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Mouse.class)
public class MouseMixin {
    @Inject(method = "onMouseScroll", at = @At("HEAD"), cancellable = true)
    private void ember$scrollZoom(long window, double horizontal, double vertical, CallbackInfo ci) {
        if (Ember.zooming() && vertical != 0) {
            Ember.zoom = Math.max(1.5f, Math.min(20f, Ember.zoom * (vertical > 0 ? 1.2f : 1 / 1.2f)));
            ci.cancel();
        }
    }
}
