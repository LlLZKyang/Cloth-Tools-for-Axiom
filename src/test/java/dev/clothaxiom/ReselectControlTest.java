package dev.clothaxiom;
import dev.clothaxiom.ClothMesh.V;
import com.moulberry.axiomclientapi.service.ToolService;
import java.lang.reflect.*;
import java.util.*;

public final class ReselectControlTest {
    static void check(boolean b,String m){if(!b)throw new AssertionError(m);}
    static Field f(String name)throws Exception{var f=ClothTool.class.getDeclaredField(name);f.setAccessible(true);return f;}
    static V ray(V a,V b){return b.sub(a).unit();}
    static void click(ClothTool tool,V camera,V target)throws Exception{
        f("origin").set(tool,camera);f("direction").set(tool,ray(camera,target));
        tool.updateControlInput(true);tool.updateControlInput(false);
    }
    public static void main(String[] args)throws Exception{
        ToolService service=(ToolService)Proxy.newProxyInstance(ToolService.class.getClassLoader(),new Class[]{ToolService.class},
            (proxy,method,params)->{
                if(method.getName().equals("raycastBlock"))throw new AssertionError("Left overlay selection must not depend on block raycast");
                return method.getName().equals("isMouseDown")?false:null;
            });
        ClothTool t=new ClothTool(service,null);
        Method add=ClothTool.class.getDeclaredMethod("addAnchor",V.class);add.setAccessible(true);
        List<V> points=List.of(new V(0,12,0),new V(10,12,0),new V(10,12,10),new V(0,12,10));
        for(V p:points)add.invoke(t,p);
        check(f("selectedControl").getInt(t)==3,"Newest selected after creation");
        V cam=new V(-7,22,-19);
        for(int i:new int[]{0,2,1,3,0}){
            click(t,cam,points.get(i));
            check(f("selectedControl").getInt(t)==i,"Could not reselect index "+i);
        }
        // The old point must win even when lying exactly along the current point's arrow.
        V a=new V(0,12,0),b=new V(3,12,0),camera=new V(0,18,-15);
        var pick=WorldGizmo.pick(List.of(a,b),0,camera,ray(camera,b),.1);
        check(pick!=null&&pick.index()==1&&pick.axis()==-1,"Earlier point overlapped by arrow should win");
        // A hit near the visible white cube edge from several zoom levels should select.
        for(double distance:new double[]{6,20,50}){
            V camera2=a.add(new V(0,0,-distance));
            double h=WorldGizmo.markerHalfExtent(a,camera2);
            check(Math.abs(h-.26*WorldGizmo.scale(a,camera2))<1e-9,"Cube is not exactly half previous size");
            V edge=a.add(new V(h*.92,h*.92,0));
            check(WorldGizmo.pick(List.of(a),-1,camera2,ray(camera2,edge),.1).index()==0,"Cube edge missed");
        }
        // Re-select point 0 then drag its X arrow, leaving point 3 unchanged.
        V p=points.getFirst();
        V handle=p.add(WorldGizmo.DIR[0].mul(WorldGizmo.scale(p,cam)*3.7));
        f("direction").set(t,ray(cam,handle));t.updateControlInput(true);
        check(f("controlDrag").get(t)!=null,"Reselected point's arrow not draggable");
        f("direction").set(t,ray(cam,handle.add(new V(2,0,0))));t.updateControlInput(true);t.updateControlInput(false);
        List<?> actual=(List<?>)f("anchors").get(t);
        check(actual.getFirst().equals(p.add(new V(2,0,0)))&&actual.getLast().equals(points.getLast()),"Move modified wrong point");
        check(actual.size()==4,"Reselection added a point");
        check(((ClothMesh)f("mesh").get(t)).pinnedCount()==0,"Reselection must not pin cloth");
        System.out.println("PASS: repeated clicks select older points, blocked world ray ignored, overlapping marker beats arrow, cube edge picking at 3 distances, only selected old point moves");
    }
}
