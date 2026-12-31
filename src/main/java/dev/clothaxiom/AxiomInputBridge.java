package dev.clothaxiom;

import com.moulberry.axiom.editor.EditorUI;
import com.moulberry.axiom.tools.ToolManager;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import com.mojang.blaze3d.platform.InputConstants;
import org.lwjgl.sdl.SDLMouse;
import imgui.moulberry92.ImGui;

/** Version-specific, narrowly scoped Axiom editor input bridge. */
public final class AxiomInputBridge {
    private static volatile ClothTool tool;
    private static volatile boolean rawLeftDown,nativeAdapter;
    private AxiomInputBridge(){}
    public static void register(ClothTool value,boolean directNative){tool=value;nativeAdapter=directNative;}
    public static boolean isOurActiveTool(){
        if(tool==null)return false;
        try{
            var current=ToolManager.getCurrentTool();
            return EditorUI.isEnabled()&&current!=null&&ToolbarIcon.TOOL_NAME.equals(current.name());
        }catch(RuntimeException|LinkageError e){return false;}
    }
    public static Vec3 mouseRay(boolean requireWorldHover){
        try{
            if(!isOurActiveTool()||(requireWorldHover&&!EditorUI.isMainFrameHovered()))return null;
            return EditorUI.getMouseLookVector();
        }catch(RuntimeException|LinkageError e){return null;}
    }
    public static boolean leftPressedInWorld(){
        if(nativeAdapter||!isOurActiveTool())return false;
        ClothTool current=tool;
        boolean hit=current!=null&&current.handleLeftAction(mouseRay(false));
        if(hit)rawLeftDown=true;
        return hit;
    }
    public static void observeMouseButton(int button,int action){
        if(nativeAdapter||button!=InputConstants.MOUSE_BUTTON_LEFT)return;
        var current=tool;
        if(current==null)return;
        if(action==InputConstants.RELEASE){rawLeftDown=false;current.releaseLeftAction();return;}
        if(action!=InputConstants.PRESS||!isOurActiveTool())return;
        rawLeftDown=true;
        Vec3 ray=mouseRay(true);
        if(ray!=null)current.handleLeftAction(ray);
    }
    static boolean physicalLeftDown(Minecraft client){
        try{
            if(client==null||client.getWindow()==null||!client.getWindow().isFocused()){rawLeftDown=false;return false;}
            // Minecraft 26.3 migrated from GLFW to SDL; its raw mouse button IDs are 1/2/3.
            if(client.isSameThread()){
                rawLeftDown=(SDLMouse.SDL_GetMouseState(null,null)&SDLMouse.SDL_BUTTON_LMASK)!=0;
                return rawLeftDown;
            }
            if(EditorUI.isImGuiContextActive())return ImGui.isMouseDown(0)||rawLeftDown;
            return rawLeftDown;
        }catch(RuntimeException|LinkageError e){return rawLeftDown;}
    }
}
