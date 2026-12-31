package dev.clothaxiom;
import dev.clothaxiom.ClothMesh.V;
import com.moulberry.axiomclientapi.service.ToolService;
import java.lang.reflect.*;
import java.util.*;
import net.minecraft.world.phys.Vec3;

public final class NativeClickTest {
    static void check(boolean b,String m){if(!b)throw new AssertionError(m);}
    static Field field(String n)throws Exception{var f=ClothTool.class.getDeclaredField(n);f.setAccessible(true);return f;}
    static V ray(V a,V b){return b.sub(a).unit();}
    static Vec3 vec(V v){return new Vec3(v.x(),v.y(),v.z());}
    public static void main(String[] args)throws Exception{
        ToolService tools=(ToolService)Proxy.newProxyInstance(ToolService.class.getClassLoader(),new Class[]{ToolService.class},
            (p,m,a)->m.getName().equals("isMouseDown")?false:null);
        ClothTool cloth=new ClothTool(tools,null);
        Method add=ClothTool.class.getDeclaredMethod("addAnchor",V.class);add.setAccessible(true);
        List<V> points=List.of(new V(0,12,0),new V(12,12,0),new V(12,12,12),new V(0,12,12));
        for(V point:points)add.invoke(cloth,point);
        V camera=new V(-8,19,-23);
        field("origin").set(cloth,camera);
        // Short press+release with no intervening call to render/frame polling.
        for(int index:new int[]{0,2,1,3,0}){
            field("direction").set(cloth,null);
            check(cloth.handleLeftAction(vec(ray(camera,points.get(index)))),"Axiom left action not handled");
            cloth.releaseLeftAction();
            check(field("selectedControl").getInt(cloth)==index,"Old control was not selected by direct click");
            check(field("controlDrag").get(cloth)==null,"Release leaked grab");
        }
        // The native event can select using a fresh pointer even with stale previous-frame ray.
        field("direction").set(cloth,ray(camera,points.get(3)));
        check(cloth.handleLeftAction(vec(ray(camera,points.get(1)))),"Fresh pointer did not select");
        check(field("selectedControl").getInt(cloth)==1,"Stale ray overrode fresh native ray");
        check(cloth.handleLeftAction(vec(ray(camera,points.get(0)))),"Duplicate dispatch not consumed");
        check(field("selectedControl").getInt(cloth)==1,"Duplicate press wrongly switched point");
        cloth.releaseLeftAction();
        // A recently highlighted marker survives a camera-grab ray change during left-down.
        V hover=ray(camera,points.get(0));
        field("hoveredControl").set(cloth,WorldGizmo.pick(points,1,camera,hover,256));
        field("hoverDirection").set(cloth,hover);
        field("hoverTime").setLong(cloth,System.nanoTime());
        check(cloth.handleLeftAction(vec(ray(camera,points.get(3)))),"Hovered clicked marker missed");
        check(field("selectedControl").getInt(cloth)==0,"Camera rotation ray stole click from highlighted marker");
        cloth.releaseLeftAction();field("hoveredControl").set(cloth,null);
        // Right selection fallback must not add a point or begin drag.
        check(cloth.selectExistingForPlacement(ray(camera,points.get(2))),"Right click fallback failed");
        check(field("selectedControl").getInt(cloth)==2&&field("controlDrag").get(cloth)==null,"Fallback must only select");
        check(((List<?>)field("anchors").get(cloth)).size()==4,"Fallback added a point");
        // Direct left event on a selected arrow then held frame moves old point 2.
        V p=points.get(2),handle=p.add(WorldGizmo.DIR[0].mul(3.7*WorldGizmo.scale(p,camera)));
        check(cloth.handleLeftAction(vec(ray(camera,handle))),"Native action on axis failed");
        field("direction").set(cloth,ray(camera,handle.add(new V(2,0,0))));
        cloth.updateControlInput(true);cloth.releaseLeftAction();
        check(((List<?>)field("anchors").get(cloth)).get(2).equals(p.add(new V(2,0,0))),"Native event drag failed");
        // Marker exactly half dimensions yet hitbox still forgiving.
        check(WorldGizmo.MARKER_HALF==.26&&WorldGizmo.HIT_EXTRA>=.28,"Marker size/hit radius");
        System.out.println("PASS: native event press/release between frames, fresh ray beats stale ray, duplicate press deduplication, right click select-only fallback, direct event axis drag, half marker size");
    }
}
