package dev.clothaxiom.mixin;
import com.moulberry.axiom.UserAction;
import com.moulberry.axiom.tools.ToolManager;
import dev.clothaxiom.AxiomInputBridge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Axiom dispatches real left click actions here; CustomTool.callUseTool handles placement, not left click. */
@Mixin(value=ToolManager.class,remap=false,priority=1500)
abstract class ToolActionMixin {
    @Inject(method="callAction",at=@At("HEAD"),cancellable=true,require=0,remap=false)
    private static void cloth$leftAction(UserAction action,Object data,CallbackInfoReturnable<UserAction.ActionResult> ci){
        if(action==UserAction.LEFT_MOUSE&&AxiomInputBridge.leftPressedInWorld())ci.setReturnValue(UserAction.ActionResult.USED_STOP);
    }
}
