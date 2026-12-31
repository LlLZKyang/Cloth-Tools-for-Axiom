package dev.clothaxiom;
import dev.clothaxiom.ClothMesh.V;
import java.util.*;
import java.lang.reflect.*;
public final class LoftTest {
    static void check(boolean b,String m){if(!b)throw new AssertionError(m);}
    public static void main(String[] args)throws Exception{
        List<V> a=List.of(new V(.5,12.5,.5),new V(4.5,14.5,.5),new V(10.5,12.5,.5));
        List<V> b=List.of(new V(.5,10.5,5.5),new V(10.5,11.5,5.5));
        List<V> c=List.of(new V(.5,12.5,10.5),new V(6.5,13.5,10.5),new V(10.5,12.5,10.5));
        List<List<V>> rows=List.of(a,b,c);
        List<V> all=new ArrayList<>();rows.forEach(all::addAll);
        for(boolean smooth:new boolean[]{false,true}){
            ClothMesh m=ClothMesh.loft(rows,1,smooth,false);
            check(m.pinnedCount()==all.size(),"Control pins must match selected points");
            for(V p:all){
                boolean found=false;
                for(int i=0;i<m.p.length;i++)if(m.p[i].sub(p).length()<1e-7&&m.isPinned(i))found=true;
                check(found,"Missing pinned row control "+p);
            }
            check(m.p.length<=3200,"Mesh too dense");
            check(!Voxelizer.surface(m).isEmpty(),"Loft missing");
            V[] before=m.p.clone();
            for(int i=0;i<60;i++)m.step(1.0/60,9.8,0,.97,.4,6,null);
            boolean moving=false;
            for(int i=0;i<m.p.length;i++){
                check(Double.isFinite(m.p[i].x()+m.p[i].y()+m.p[i].z()),"Invalid simulation vertex");
                if(m.isPinned(i))check(m.p[i].equals(before[i]),"Pin drift");
                else if(m.p[i].sub(before[i]).length()>.1)moving=true;
            }
            check(moving,"Loft cloth did not move");
        }
        ClothTool tool=new ClothTool(null,null);
        Field mode=ClothTool.class.getDeclaredField("rowMode");mode.setAccessible(true);mode.set(tool,true);
        Method add=ClothTool.class.getDeclaredMethod("addAnchor",V.class);add.setAccessible(true);
        Method row=ClothTool.class.getDeclaredMethod("addRow");row.setAccessible(true);
        Method simulate=ClothTool.class.getDeclaredMethod("startSimulation");simulate.setAccessible(true);
        Field mesh=ClothTool.class.getDeclaredField("mesh");mesh.setAccessible(true);
        Field running=ClothTool.class.getDeclaredField("simulationStarted");running.setAccessible(true);
        for(V p:a)add.invoke(tool,p);
        check(mesh.get(tool)==null,"One row should not create a loft");
        check((Boolean)row.invoke(tool),"Add row failed");
        for(V p:b)add.invoke(tool,p);
        check(mesh.get(tool)!=null&&!(Boolean)running.get(tool),"Two rows should produce static mesh");
        check((Boolean)row.invoke(tool),"Third row failed");
        for(V p:c)add.invoke(tool,p);
        check(mesh.get(tool)!=null&&!(Boolean)running.get(tool),"Third row should produce static mesh");
        ClothMesh original=(ClothMesh)mesh.get(tool);
        check(original.pinnedCount()==0,"Modeling points must not pin loft");
        check((Boolean)simulate.invoke(tool)&&mesh.get(tool)==original&&(Boolean)running.get(tool),"Simulate should use same shape");
        System.out.println("PASS: multi-row flat and smooth loft, different row lengths/control counts, 8 control pins, gravity, row editing, independent simulation start");
    }
}
