package dev.clothaxiom;
import dev.clothaxiom.ClothMesh.V;
import com.moulberry.axiom.UserAction;
import com.moulberry.axiomclientapi.service.ToolService;
import java.lang.reflect.*;
import java.util.*;
import net.minecraft.world.phys.Vec3;

public final class NativeGizmoListTest {
    static void check(boolean condition,String message){if(!condition)throw new AssertionError(message);}
    public static void main(String[] args)throws Exception{
        List<V> pts=List.of(new V(.5,12.13,.5),new V(8.5,12.13,.5),new V(8.5,12.13,8.5),new V(.5,12.13,8.5));
        AxiomNativeControls controls=new AxiomNativeControls();
        controls.initialize(pts,3);
        check(controls.size()==4&&controls.active()==3,"Native list registration");
        for(int i:new int[]{0,2,1,3,0}){
            controls.select(i);
            check(controls.active()==i,"Native selection of older point "+i);
            check(controls.position(i).sub(pts.get(i)).length()<1e-9,"Native position mismatch");
        }
        V moved=pts.getFirst().add(new V(2,0,0));
        controls.restore(0,moved);
        check(controls.position(0).sub(moved).length()<1e-9&&controls.position(3).sub(pts.getLast()).length()<1e-9,"Native gizmo movement changed wrong point");
        // Inspect the actual exposed Gizmo fields, not any internal code.
        Field f=AxiomNativeControls.class.getDeclaredField("list");f.setAccessible(true);
        var nativeList=(com.moulberry.axiom.tools.modelling.GizmoList)f.get(controls);
        for(var gizmo:nativeList.getGizmos()){
            check(gizmo.translationSnapping==1&&!gizmo.enableScale&&!gizmo.enableRotation,"Native controls config");
            check(gizmo.minVisualScale<=5f,"Native visual minimum");
        }
        check(nativeList.getGizmos().getFirst().enableAxes&&nativeList.getGizmos().stream().skip(1).noneMatch(g->g.enableAxes),"Only the current native control should show arrows");
        controls.reset();check(controls.size()==0,"Native clear");
        ToolService service=(ToolService)Proxy.newProxyInstance(ToolService.class.getClassLoader(),new Class[]{ToolService.class},
            (p,m,a)->m.getName().equals("isMouseDown")?false:null);
        // The Tool is registered via AxiomNativeTool, with the modeled dispatch directly on UserAction.LEFT_MOUSE.
        ClothTool cloth=new ClothTool(service,null);
        AxiomNativeTool nativeTool=new AxiomNativeTool(cloth);
        check(nativeTool.name().equals(ToolbarIcon.TOOL_NAME),"Native name");
        check(nativeTool.callAction(UserAction.LEFT_MOUSE,null)==UserAction.ActionResult.NOT_HANDLED,"Empty tool should not consume camera click");
        check(nativeTool.callAction(UserAction.COPY,null)==UserAction.ActionResult.NOT_HANDLED,"Unrelated action must be left alone");
        // Verify the cloth mesh follows actual native target coordinates with no pinned vertices.
        Method add=ClothTool.class.getDeclaredMethod("addAnchor",V.class);add.setAccessible(true);
        for(V point:pts)add.invoke(cloth,point);
        var integration=new AxiomNativeControls();integration.initialize(pts,0);
        Field nativeField=ClothTool.class.getDeclaredField("nativeControls");nativeField.setAccessible(true);
        nativeField.set(cloth,integration);
        Field meshField=ClothTool.class.getDeclaredField("mesh");meshField.setAccessible(true);
        Object initialMesh=meshField.get(cloth);
        integration.restore(0,moved);cloth.syncNativePositions();
        Field pointsField=ClothTool.class.getDeclaredField("anchors");pointsField.setAccessible(true);
        check(((List<?>)pointsField.get(cloth)).getFirst().equals(moved),"Native target didn't update cloth geometry");
        check(meshField.get(cloth)!=null&&meshField.get(cloth)!=initialMesh&&((ClothMesh)meshField.get(cloth)).pinnedCount()==0,"Native movement didn't rebuild unpinned mesh");
        System.out.println("PASS: actual Axiom 6.1.5 GizmoList add/select any old point, movement, native settings/clear and native tool action dispatch");
    }
}
