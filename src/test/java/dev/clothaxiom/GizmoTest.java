package dev.clothaxiom;
import dev.clothaxiom.ClothMesh.V;
import java.util.*;
import java.lang.reflect.*;

public final class GizmoTest {
    static void check(boolean b,String m){if(!b)throw new AssertionError(m);}
    static V dir(V from,V to){return to.sub(from).unit();}
    public static void main(String[] args)throws Exception{
        V p=new V(.5,12.5,.5);
        List<V> points=List.of(p,new V(12.5,12.5,.5),new V(12.5,12.5,12.5),new V(.5,12.5,12.5));
        for(int axis=0;axis<3;axis++){
            V camera=axis==2?p.add(new V(-13,8,-3)):p.add(new V(0,7,-14));
            V handle=p.add(WorldGizmo.DIR[axis].mul(3));
            V ray=dir(camera,handle);
            WorldGizmo.Pick pick=WorldGizmo.pick(points,0,camera,ray,180);
            check(pick!=null&&pick.axis()==axis&&pick.index()==0,"Need axis "+axis+", pick="+pick);
            WorldGizmo.Drag drag=WorldGizmo.begin(p,axis,camera,ray);
            check(drag!=null,"Drag missing");
            check(p.equals(drag.position(camera,ray)),"No jump on mouse-down");
            V dest=handle.add(WorldGizmo.DIR[axis].mul(2));
            V changed=drag.position(camera,dir(camera,dest));
            check(p.add(WorldGizmo.DIR[axis].mul(2)).equals(changed),"Wrong axis position: "+changed);
            check(drag.position(null,ray)==null,"Null ray handling");
        }
        V camera=p.add(new V(0,0,-14)),ray=dir(camera,p);
        WorldGizmo.Pick selected=WorldGizmo.pick(points,-1,camera,ray,180);
        check(selected!=null&&selected.index()==0&&selected.axis()==-1,"Select world point");
        check(WorldGizmo.pick(points,-1,camera,ray,1).index()==0,"Marker overlay must be selectable through terrain");
        WorldGizmo.Drag drag=WorldGizmo.begin(p,-1,camera,ray);
        V target=p.add(new V(2,1,0));
        check(target.equals(drag.position(camera,dir(camera,target))),"Free movement not camera aligned");
        check(WorldGizmo.begin(p,2,camera,ray)==null,"Parallel ray should not cause an invalid axis drag");
        ClothTool tool=new ClothTool(null,null);
        Method add=ClothTool.class.getDeclaredMethod("addAnchor",V.class);add.setAccessible(true);
        Method move=ClothTool.class.getDeclaredMethod("applyControlPosition",int.class,V.class);move.setAccessible(true);
        Field anchors=ClothTool.class.getDeclaredField("anchors");anchors.setAccessible(true);
        Field mesh=ClothTool.class.getDeclaredField("mesh");mesh.setAccessible(true);
        Field sim=ClothTool.class.getDeclaredField("simulationStarted");sim.setAccessible(true);
        for(V q:points)add.invoke(tool,q);
        Object original=mesh.get(tool);
        check((Boolean)move.invoke(tool,0,target),"Tool point move did not apply");
        check(((List<?>)anchors.get(tool)).get(0).equals(target),"Moved control mismatch");
        check(mesh.get(tool)!=null&&mesh.get(tool)!=original&&!(Boolean)sim.get(tool),"Move should rebuild static mesh");
        check(((ClothMesh)mesh.get(tool)).pinnedCount()==0,"Gizmo must not add pins");
        check(!(Boolean)move.invoke(tool,0,points.get(1)),"Duplicate point allowed");
        System.out.println("PASS: X/Y/Z axis picking and snapped dragging, center free movement, no jump, parallel/null ray, overlay picking, moved control rebuild and no pinned vertices");
    }
}
