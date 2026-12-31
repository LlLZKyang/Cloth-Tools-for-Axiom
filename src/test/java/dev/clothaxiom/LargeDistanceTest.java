package dev.clothaxiom;
import dev.clothaxiom.ClothMesh.V;
import java.util.*;
import java.lang.reflect.*;

public final class LargeDistanceTest {
    static void check(boolean b,String m){if(!b)throw new AssertionError(m);}
    static List<V> rectangle(double width,double depth,double slope){
        return List.of(new V(.5,10.5,.5),new V(width+.5,10.5+slope,.5),new V(width+.5,10.5+slope,depth+.5),new V(.5,10.5,depth+.5));
    }
    public static void main(String[] args)throws Exception{
        // Test the user-facing anchor validation and actual coarse physics mesh creation.
        List<V> points=rectangle(1024,8,0);
        ClothTool cloth=new ClothTool(null,null);
        Method add=ClothTool.class.getDeclaredMethod("addAnchor",V.class);add.setAccessible(true);
        for(V p:points)check((Boolean)add.invoke(cloth,p),"Tool rejected >64 block distance");
        Field meshField=ClothTool.class.getDeclaredField("mesh");meshField.setAccessible(true);
        ClothMesh mesh=(ClothMesh)meshField.get(cloth);
        check(mesh!=null&&mesh.p.length<5000&&mesh.pinnedCount()==0,"Bounded free-falling large mesh");
        Set<Voxelizer.Cell> cells=Voxelizer.surface(mesh);
        check(cells.size()>=1024*8,"Long strip omitted blocks: "+cells.size());
        check(cells.stream().anyMatch(c->c.x()>=1024)&&cells.stream().anyMatch(c->c.x()==0),"Long output incomplete");
        // Large oblique triangles used to be rejected purely due to bounding box volume.
        ClothMesh slope=ClothMesh.polygon(rectangle(320,48,160),1,false);
        var sloped=Voxelizer.surface(slope);
        check(sloped.size()>320*48,"Sloped surface incomplete");
        // Large loft and legacy strip must accept distances and retain control vertices.
        var loft=ClothMesh.loft(List.of(points.subList(0,2),List.of(points.get(3),points.get(2))),1,false,false);
        for(V p:points)check(Arrays.asList(loft.p).contains(p),"Loft lost control");
        var strip=new ClothMesh(points.get(0),points.get(1),new V(0,0,1),4,1,false);
        check(strip.p.length<=5000&&strip.columns<=100,"Strip subdivider unbounded");
        // A near-world-sized selection is accepted, but rasterization is safely bounded.
        List<V> huge=rectangle(25_000_000,25_000_000,0);
        ClothMesh hugeMesh=ClothMesh.polygon(huge,1,false);
        check(hugeMesh.p.length<5000,"Huge control distance should use bounded mesh");
        for(V p:huge)check(Arrays.asList(hugeMesh.p).contains(p),"Huge mesh truncated control");
        boolean limited=false;
        try{Voxelizer.surface(hugeMesh);}catch(IllegalStateException e){limited=e.getMessage().contains("预算");}
        check(limited,"Extreme world surface must stop at computational budget");
        // Unbounded fallback dragging, not just point addition.
        V base=points.getFirst(),cam=base.add(new V(0,20,-20)),handle=base.add(new V(3,0,0));
        var drag=WorldGizmo.begin(base,0,cam,handle.sub(cam).unit());
        check(drag.position(cam,handle.add(new V(512,0,0)).sub(cam).unit()).equals(base.add(new V(512,0,0))),"Drag still has 64 block cap");
        check(ClothTool.validWorldCoordinate(huge.get(2))&&!ClothTool.validWorldCoordinate(new V(31_000_000,10,0)),"World coordinate validity");
        System.out.println("PASS: actual >1024-block control span; long strip "+cells.size()+" blocks; sloped surface "+sloped.size()+" blocks; huge world mesh retains controls, bounded voxel work, 512-block drag");
    }
}
