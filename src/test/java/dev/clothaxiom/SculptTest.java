package dev.clothaxiom;

import java.util.*;
import net.minecraft.gizmos.*;
import dev.clothaxiom.ClothMesh.V;
import com.moulberry.axiom.UserAction;
import static dev.clothaxiom.CurveLinesTest.*;

public final class SculptTest {
    static final V down=new V(0,-1,0),eye=new V(0,12,0);
    static ClothMesh flat(){
        var m=new ClothMesh(new V(-8,0,-8),new V(8,0,-8),new V(0,0,1),16,1,false);
        m.clearPins();return m;
    }
    static int index(Sculpt s,double x,double z){
        return Arrays.asList(s.base.p()).indexOf(new V(x,0,z));
    }
    static void stamp(Sculpt s,boolean invert,boolean smooth){
        s.begin(s.pick(eye,down),invert,smooth,down);s.end();
    }
    public static void main(String[] args)throws Exception{
        ClothMesh mesh=flat();
        Sculpt s=new Sculpt(mesh);
        int mid=index(s,0,0),side=index(s,2,0);
        check(s.pick(eye,down.mul(-1))==null,"behind eye");
        stamp(s,false,false);
        check(s.current.p()[mid].y()>1&&s.current.p()[side].y()<0,"ridge and valley");
        check(s.current.p().length>mesh.p.length&&s.current.p().length<=Sculpt.LIMIT,"local refinement");
        for(int i=s.current.rim().nextSetBit(0);i>=0;i=s.current.rim().nextSetBit(i+1)){
            V p=s.current.p()[i];check(Math.max(Math.abs(p.x()),Math.abs(p.z()))==8&&p.y()==0,"crack");
        }
        check(!Voxelizer.profiles(s.current).equals(Voxelizer.profiles(mesh)),"sculpted output");
        int[] calls=new int[3];
        Set<Integer> shades=new HashSet<>();
        GizmoPrimitives primitives=(GizmoPrimitives)java.lang.reflect.Proxy.newProxyInstance(
            SculptTest.class.getClassLoader(),new Class<?>[]{GizmoPrimitives.class},(proxy,method,params)->{
                switch(method.getName()){
                    case "addTriangleFan" -> {calls[0]++;shades.add((Integer)params[1]);}
                    case "addLine" -> calls[1]++;
                    case "addPoint" -> calls[2]++;
                }
                return null;
            });
        try(var scope=Gizmos.withCollector(gizmo->{gizmo.emit(primitives,1f);return GizmoCollector.IGNORED;})){
            new SculptView().draw(s.current,s.pick(eye,down),eye,5);
        }
        check(calls[0]==s.current.faces().length&&shades.size()>1&&calls[1]==48&&calls[2]==1,"shaded surface and brush ring");
        var ridge=s.current;
        s.history(false);check(s.current==s.base,"undo");
        s.history(true);check(s.current==ridge,"redo");
        s.subdivide=false;stamp(s,false,true);
        check(s.current.p()[mid].y()<ridge.p()[mid].y(),"smooth");
        s.clear();stamp(s,true,false);check(s.current.p()[mid].y()<0,"inverse");
        s.clear();s.brush=Sculpt.Brush.PINCH;stamp(s,false,false);
        check(s.current.p()[side].x()<2,"pinch");
        s.clear();s.brush=Sculpt.Brush.GRAB;
        s.begin(s.pick(eye,down),false,false,down);s.move(eye,new V(2,-12,0).unit(),null);s.end();
        check(s.current.p()[mid].x()>1,"grab");
        mesh.pin(mid,true);s=new Sculpt(mesh);stamp(s,false,false);
        check(s.current.p()[mid].equals(mesh.p[mid]),"fixed");
        s=new Sculpt(flat());
        V from=new V(-5,12,0),to=new V(5,12,0);
        s.begin(s.pick(from,down),false,false,down);s.move(to,down,s.pick(to,down));s.end();
        for(int i=-5;i<=5;i++)check(s.current.p()[index(s,i,0)].y()>1,"continuous stroke");
        check(s.undo.size()==1,"one drag one undo");
        ClothTool tool=new ClothTool(null,null);tool.enableNativeControls();
        var add=ClothTool.class.getDeclaredMethod("addAnchor",V.class);
        var row=ClothTool.class.getDeclaredMethod("addRow");add.setAccessible(true);row.setAccessible(true);
        for(int z:new int[]{-8,8}){
            if(z>0)row.invoke(tool);
            for(int x:new int[]{-8,8})add.invoke(tool,new V(x,0,z));
        }
        tool.enterSculpt();
        var nativeTool=new AxiomNativeTool(tool);
        s=(Sculpt)field("sculpt").get(tool);stamp(s,false,false);
        var painted=s.current;
        nativeTool.callAction(UserAction.UNDO,null);check(s.current==s.base,"native undo");
        nativeTool.callAction(UserAction.REDO,null);check(s.current==painted,"native redo");
        nativeTool.callAction(UserAction.ENTER,null);check(!field("painting").getBoolean(tool),"finish");
        var restore=tool.placementUndo(10);tool.reset();restore.perform();
        check(((Sculpt)field("sculpt").get(tool)).current==painted,"placement undo");
        System.out.println("PASS: sculpt picking, 4 brushes, inverse, seams, pins, continuous stroke, voxels, native undo/redo and placement restore");
    }
}
