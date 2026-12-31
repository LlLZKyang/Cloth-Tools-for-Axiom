package dev.clothaxiom;

import dev.clothaxiom.ClothMesh.V;
import com.moulberry.axiomclientapi.service.ToolService;
import java.lang.reflect.*;
import java.util.*;

public final class LeftMouseTest {
    static void check(boolean b,String m){if(!b)throw new AssertionError(m);}
    static Field field(String n)throws Exception{var f=ClothTool.class.getDeclaredField(n);f.setAccessible(true);return f;}
    static V ray(V a,V b){return b.sub(a).unit();}
    public static void main(String[] args)throws Exception{
        ToolService tools=(ToolService)Proxy.newProxyInstance(ToolService.class.getClassLoader(),new Class[]{ToolService.class},
            (p,m,a)->m.getName().equals("isMouseDown")?false:null);
        ClothTool tool=new ClothTool(tools,null);
        V p=new V(.5,12.5,.5),camera=new V(-3,20,-16);
        Method add=ClothTool.class.getDeclaredMethod("addAnchor",V.class);add.setAccessible(true);
        for(V point:List.of(p,p.add(new V(9,0,0)),p.add(new V(0,0,9))))add.invoke(tool,point);
        field("selectedControl").set(tool,0);
        field("origin").set(tool,camera);
        V handle=p.add(WorldGizmo.DIR[0].mul(3.6*WorldGizmo.scale(p,camera)));
        field("direction").set(tool,ray(camera,handle));
        tool.updateControlInput(false);
        check(field("controlDrag").get(tool)==null,"Hover must not select or drag");
        tool.updateControlInput(true);
        check(field("controlDrag").get(tool)!=null,"Left press did not begin drag");
        field("direction").set(tool,ray(camera,handle.add(new V(2,0,0))));
        tool.updateControlInput(true);
        List<?> pts=(List<?>)field("anchors").get(tool);
        check(pts.getFirst().equals(p.add(new V(2,0,0))),"Held left didn't move point");
        check(pts.size()==3,"Left drag must not add points");
        tool.updateControlInput(false);
        check(field("controlDrag").get(tool)==null,"Release did not terminate drag");
        field("direction").set(tool,null);tool.updateControlInput(true);
        check(field("controlDrag").get(tool)==null,"GUI press initiated drag");
        field("direction").set(tool,ray(camera,handle));tool.updateControlInput(true);
        check(field("controlDrag").get(tool)==null,"Held GUI press wrongly began world drag");
        tool.updateControlInput(false);
        field("direction").set(tool,ray(camera,(V)pts.getFirst()));tool.updateControlInput(true);
        check(field("controlDrag").get(tool)!=null,"New left press should be able to select");
        field("direction").set(tool,null);tool.updateControlInput(true);
        check(field("controlDrag").get(tool)==null,"GUI hover should terminate drag");
        tool.updateControlInput(false);
        check(ClothTool.LEFT_MOUSE==0&&ClothTool.RIGHT_MOUSE==1,"Wrong mouse button semantics");
        System.out.println("PASS: left press selects and moves, held drag does not place, release ends move, GUI press and hover are safe");
    }
}
