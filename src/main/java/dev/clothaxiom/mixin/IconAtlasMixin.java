package dev.clothaxiom.mixin;

import com.moulberry.axiom.editor.EditorUI;
import dev.clothaxiom.ToolbarIcon;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Observe initialization of the public icon-font field; do not replace the atlas or another mod's glyphs. */
@Mixin(value=EditorUI.class, remap=false)
abstract class IconAtlasMixin {
    @Inject(method="initFonts",at=@At("HEAD"),require=0,remap=false)
    private static void cloth$onAtlasReset(String languageCode, CallbackInfo ci){
        ToolbarIcon.invalidate();
    }

    @Inject(method="initFonts",at=@At(value="FIELD",target="Lcom/moulberry/axiom/editor/EditorUI;icons:Limgui/moulberry92/ImFont;",opcode=179,shift=At.Shift.AFTER),require=0,remap=false)
    private static void cloth$appendGlyph(String languageCode, CallbackInfo ci){
        ToolbarIcon.mergeIntoNativeIconFont();
    }
}
