package dev.clothaxiom;

import com.moulberry.axiom.UserAction;
import com.moulberry.axiom.render.AxiomWorldRenderContext;
import com.moulberry.axiom.restrictions.AxiomPermission;
import com.moulberry.axiom.tools.Tool;
import net.minecraft.nbt.CompoundTag;
import java.util.EnumSet;

/** Native Tool implementation using the same public class signatures demonstrated by MoreScript. */
public final class AxiomNativeTool implements Tool {
    private final ClothTool cloth;
    public AxiomNativeTool(ClothTool cloth){this.cloth=cloth;}
    @Override public String name(){return cloth.name();}
    @Override public char iconChar(){return ToolbarIcon.resolve(name(),'?');}
    @Override public String keybindId(){return null;}
    @Override public EnumSet<AxiomPermission> requiredPermissions(){return EnumSet.of(AxiomPermission.TOOL);}
    @Override public void writeSettings(CompoundTag tag){}
    @Override public void loadSettings(CompoundTag tag){}
    @Override public void reset(){cloth.reset();}
    @Override public void toolDeselected(){cloth.releaseLeftAction();}
    @Override public void displayImguiOptions(){cloth.displayImguiOptions();}
    @Override public void render(AxiomWorldRenderContext context){cloth.render(context);}
    @Override public UserAction.ActionResult callAction(UserAction action,Object data){
        boolean consumed=switch(action){
            case EXTRUDE -> cloth.extrudePoint();
            case LEFT_MOUSE -> cloth.nativeLeftClick();
            case RIGHT_MOUSE -> cloth.callUseTool();
            case DELETE -> cloth.deleteSelectedPoint();
            case REDO -> cloth.sculptHistory(true);
            case UNDO -> cloth.callDelete();
            case ENTER -> cloth.callConfirm();
            default -> false;
        };
        return consumed?UserAction.ActionResult.USED_STOP:UserAction.ActionResult.NOT_HANDLED;
    }
}
