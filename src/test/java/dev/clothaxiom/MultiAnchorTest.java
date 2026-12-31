package dev.clothaxiom;
import dev.clothaxiom.ClothMesh.V;
import java.util.*;
import java.lang.reflect.*;

public final class MultiAnchorTest {
    static void check(boolean c,String m){if(!c)throw new AssertionError(m);}
    static void verifyPins(ClothMesh m,List<V> anchors){
        for(V a:anchors){
            boolean found=false;
            for(int i=0;i<m.p.length;i++)if(a.equals(m.p[i])&&m.isPinned(i)){found=true;break;}
            check(found,"Anchor missing: "+a);
        }
    }
    static void checkSimulation(ClothMesh m,List<V> anchors){
        verifyPins(m,anchors);
        V[] before=m.p.clone();
        for(int i=0;i<90;i++)m.step(1.0/60,9.8,0,.97,.4,6,null);
        verifyPins(m,anchors);
        boolean moved=false;
        for(int i=0;i<m.p.length;i++){
            V p=m.p[i];
            check(Double.isFinite(p.x()+p.y()+p.z()),"Nonfinite vertex");
            if(p.sub(before[i]).length()>.1)moved=true;
        }
        check(moved,"Unpinned cloth never moved");
        check(!Voxelizer.surface(m).isEmpty(),"Missing voxelized cloth");
    }
    public static void main(String[] args) throws Exception {
        List<V> chain=List.of(new V(.5,12.5,.5),new V(3.5,13.5,1.5),new V(7.5,12.5,1.5),new V(10.5,13.5,.5));
        ClothMesh strip=new ClothMesh(chain,new V(0,0,1),8,1,false);
        check(strip.pinnedCount()==4,"Four chain anchors");
        checkSimulation(strip,chain);
        List<V> polygon=List.of(new V(.5,12.5,.5),new V(10.5,12.5,.5),new V(10.5,13.5,10.5),new V(5.5,12.5,5.5),new V(.5,12.5,10.5));
        ClothMesh cloth=ClothMesh.polygon(polygon,1,false);
        check(cloth.pinnedCount()==5,"Five polygon anchors");
        checkSimulation(cloth,polygon);
        List<V> square=List.of(new V(.5,7.5,.5),new V(8.5,7.5,.5),new V(8.5,7.5,8.5),new V(.5,7.5,8.5));
        ClothMesh squareMesh=ClothMesh.polygon(square,1,true);
        check(squareMesh.pinnedCount()>4&&squareMesh.pinnedCount()<squareMesh.p.length,"Boundary pins or free center missing");
        checkSimulation(squareMesh,square);
        List<V> concaveFlat=List.of(new V(.5,7.5,.5),new V(10.5,7.5,.5),new V(10.5,7.5,10.5),new V(5.5,7.5,5.5),new V(.5,7.5,10.5));
        Set<Voxelizer.Cell> flat=Voxelizer.surface(ClothMesh.polygon(concaveFlat,1,false));
        check(flat.contains(new Voxelizer.Cell(5,7,2)),"Missing inside polygon");
        check(!flat.contains(new Voxelizer.Cell(5,7,9)),"Concave notch incorrectly filled");
        List<V> midEdge=List.of(new V(.5,7.5,.5),new V(4.5,7.5,.5),new V(8.5,7.5,.5),new V(8.5,7.5,8.5),new V(.5,7.5,8.5));
        verifyPins(ClothMesh.polygon(midEdge,1,false),midEdge);
        boolean rejected=false;
        try{ClothMesh.polygon(List.of(square.get(0),square.get(2),square.get(1),square.get(3)),1,false);}catch(IllegalArgumentException e){rejected=true;}
        check(rejected,"Self-intersection was not rejected");
        // Actual modeling tool: selecting points creates a static mesh, never starts physics.
        ClothTool tool=new ClothTool(null,null);
        Method add=ClothTool.class.getDeclaredMethod("addAnchor",V.class);add.setAccessible(true);
        Method start=ClothTool.class.getDeclaredMethod("startSimulation");start.setAccessible(true);
        Field mesh=ClothTool.class.getDeclaredField("mesh");mesh.setAccessible(true);
        Field selected=ClothTool.class.getDeclaredField("anchors");selected.setAccessible(true);
        Field running=ClothTool.class.getDeclaredField("simulationStarted");running.setAccessible(true);
        for(V a:square)check((Boolean)add.invoke(tool,a),"Control point not added");
        check(mesh.get(tool)!=null,"Static preview not created");
        check(((List<?>)selected.get(tool)).size()==4,"Four selections missing");
        check(!(Boolean)running.get(tool),"Simulation started without the button");
        check(((ClothMesh)mesh.get(tool)).pinnedCount()==0,"Modeling points must not be pinned by default");
        var same=mesh.get(tool);
        check((Boolean)start.invoke(tool)&&(Boolean)running.get(tool),"Simulation button didn't start");
        check(mesh.get(tool)==same,"Simulation button regenerated a different mesh");
        check(tool.callDelete(),"Delete didn't return to editing");
        check(!(Boolean)running.get(tool)&&((List<?>)selected.get(tool)).size()==4,"Returning to modeling discarded control points");
        check(tool.callDelete()&&((List<?>)selected.get(tool)).size()==3,"Delete didn't undo last point");
        System.out.println("PASS: static 3+ point surface, explicit simulation button, same mesh simulation, return to editing, geometry and multi-pinning");
    }
}
