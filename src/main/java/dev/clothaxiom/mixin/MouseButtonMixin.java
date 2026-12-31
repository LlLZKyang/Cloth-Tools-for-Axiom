package dev.clothaxiom.mixin;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.MouseButtonInfo;
import dev.clothaxiom.AxiomInputBridge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Extra non-consuming raw press/release observation for short clicks between render frames. */
@Mixin(value=MouseHandler.class,remap=false,priority=1200)
abstract class MouseButtonMixin {
    @Inject(method="onButton",at=@At("HEAD"),require=0,remap=false)
    private void cloth$observeButton(long window, MouseButtonInfo info,int action,CallbackInfo ci){
        if(info!=null)AxiomInputBridge.observeMouseButton(info.button(),action);
    }
}
