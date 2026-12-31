package dev.clothaxiom;
import dev.clothaxiom.ClothMesh.V;
import java.util.*;
import java.lang.reflect.*;

public final class CurveLinesTest {
    static void check(boolean b,String m){if(!b)throw new AssertionError(m);}
    static Field field(String name)throws Exception{Field f=ClothTool.class.getDeclaredField(name);f.setAccessible(true);return f;}
    static List<V> line(int z,double centerY){
        return List.of(new V(0.5,10.5,z+.5),new V(5.5,centerY,z+.5),new V(10.5,10.5,z+.5));
    }
    static double ymax(ClothMesh mesh){return Arrays.stream(mesh.p).mapToDouble(V::y).max().orElseThrow();}
    public static void main(String[] args)throws Exception{
        List<List<V>> profiles=List.of(line(0,10.5),line(5,20.5),line(10,10.5));
        V midpoint=LoftGeometry.bezierSurfacePoint(profiles,.5,.5);
        check(Math.abs(midpoint.y()-13.0)<1e-9,"Expected tensor Bézier center elevation: "+midpoint);
        var flat=ClothMesh.loft(profiles,1,LoftGeometry.Mode.FLAT,false);
        var cat=ClothMesh.loft(profiles,1,LoftGeometry.Mode.CATMULL_ROM,false);
        var bezier=ClothMesh.loft(profiles,1,LoftGeometry.Mode.BEZIER,false);
        check(ymax(flat)>=20.5&&ymax(cat)>=20.5,"Flat and Catmull must interpolate interior controls");
        check(ymax(bezier)<14&&ymax(bezier)>12.8,"Bezier must bend toward, not pass through, interior handle");
        check(Arrays.stream(cat.p).anyMatch(p->p.equals(profiles.get(1).get(1))),"Catmull missing interior control");
        check(!Arrays.equals(cat.p,flat.p),"Catmull must produce curved geometry distinct from flat");
        for(var m:List.of(flat,cat,bezier)){
            check(m.p.length<=3500,"Mesh budget exceeded");
            check(!Voxelizer.surface(m).isEmpty(),"No output surface");
            m.clearPins();V start=m.p[0];
            for(int i=0;i<15;i++)m.step(1.0/60,9.8,0,.97,.4,4,null);
            check(m.p[0].y()<start.y()&&m.pinnedCount()==0,"Curve cloth cannot freely fall");
        }
        var uneven=ClothMesh.loft(List.of(profiles.getFirst(),List.of(new V(.5,12.5,20.5),new V(10.5,12.5,20.5))),1,LoftGeometry.Mode.BEZIER,false);
        check(uneven.p.length>0&&Arrays.asList(uneven.p).contains(profiles.getFirst().getFirst()),"Uneven Bézier profiles invalid");
        var pinned=ClothMesh.loft(profiles,1,LoftGeometry.Mode.BEZIER,true);check(pinned.pinnedCount()>0&&pinned.pinnedCount()<pinned.p.length,"Bezier edge lock failed");

        ClothTool tool=new ClothTool(null,null);
        tool.enableLineModeByDefault();
        Method add=ClothTool.class.getDeclaredMethod("addAnchor",V.class),addLine=ClothTool.class.getDeclaredMethod("addRow"),rows=ClothTool.class.getDeclaredMethod("controlRows");
        for(var m:List.of(add,addLine,rows))m.setAccessible(true);
        for(V p:profiles.get(0))check((Boolean)add.invoke(tool,p),"First line add");
        check(field("mesh").get(tool)==null,"One line can't form surface");
        check((Boolean)addLine.invoke(tool),"Add second line");
        for(V p:profiles.get(1))add.invoke(tool,p);
        Object original=field("mesh").get(tool);
        check(original!=null,"Two complete lines should form surface");
        check((Boolean)addLine.invoke(tool)&&field("mesh").get(tool)!=null,"Empty new line should preserve prior surface");
        for(V p:profiles.get(2))add.invoke(tool,p);
        check(tool.selectLine(0),"Select older line");
        V extension=new V(14.5,11.5,.5);check((Boolean)add.invoke(tool,extension),"Append to previous line");
        @SuppressWarnings("unchecked") List<List<V>> current=(List<List<V>>)rows.invoke(tool);
        check(current.get(0).getLast().equals(extension)&&current.get(1).equals(profiles.get(1))&&current.get(2).equals(profiles.get(2)),"Line insert corrupted grouping");
        tool.chooseSurfaceMode(LoftGeometry.Mode.CATMULL_ROM);
        check(field("mesh").get(tool)!=null&&((List<?>)rows.invoke(tool)).size()==3,"Switch modes lost controls");
        tool.chooseSurfaceMode(LoftGeometry.Mode.BEZIER);
        check(field("mesh").get(tool)!=null,"Bézier UI path failed");
        check(tool.deleteSelectedPoint(),"Delete point from selected line");
        check(tool.selectLine(1)&&tool.deleteLine(),"Delete old middle line");
        @SuppressWarnings("unchecked") List<List<V>> remaining=(List<List<V>>)rows.invoke(tool);
        check(remaining.size()==2&&remaining.get(0).equals(profiles.get(0))&&remaining.get(1).equals(profiles.get(2)),"Wrong line deleted");
        check(field("mesh").get(tool)!=null,"Remaining lines should form surface");
        System.out.println("PASS: true tensor Bézier, Catmull interpolates controls, unequal profiles, free fall, edge pin, line add/select/append/delete, preview retention and mode switching");
    }
}
