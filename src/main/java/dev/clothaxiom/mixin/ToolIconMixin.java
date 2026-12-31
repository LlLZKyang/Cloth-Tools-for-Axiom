package dev.clothaxiom.mixin;

import com.moulberry.axiom.editor.windows.ToolsWindow;
import com.moulberry.axiom.tools.Tool;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.clothaxiom.ToolbarIcon;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Optional renderer hook: preserve native behavior for every other tool. */
@Mixin(value=ToolsWindow.class, remap=false)
abstract class ToolIconMixin {
    @WrapOperation(method="render",at=@At(value="INVOKE",target="Lcom/moulberry/axiom/tools/Tool;iconChar()C"),require=0,remap=false)
    private static char cloth$onlyOurIcon(Tool tool, Operation<Character> original){
        char previous=original.call(tool);
        return ToolbarIcon.resolve(tool.name(),previous);
    }
}
