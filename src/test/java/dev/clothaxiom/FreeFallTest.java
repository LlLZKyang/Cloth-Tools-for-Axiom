package dev.clothaxiom;
import dev.clothaxiom.ClothMesh.V;
import java.lang.reflect.*;
import java.util.*;
public final class FreeFallTest {
    static void check(boolean b,String m){if(!b)throw new AssertionError(m);}
    public static void main(String[] args)throws Exception{
        List<V> points=List.of(new V(.5,12.5,.5),new V(8.5,12.5,.5),new V(8.5,12.5,8.5),new V(.5,12.5,8.5));
        ClothTool tool=new ClothTool(null,null);
        Method add=ClothTool.class.getDeclaredMethod("addAnchor",V.class);add.setAccessible(true);
        Method start=ClothTool.class.getDeclaredMethod("startSimulation");start.setAccessible(true);
        Field mesh=ClothTool.class.getDeclaredField("mesh");mesh.setAccessible(true);
        for(V p:points)add.invoke(tool,p);
        ClothMesh cloth=(ClothMesh)mesh.get(tool);
        check(cloth.pinnedCount()==0,"Free-fall mode must have no pins");
        check((Boolean)start.invoke(tool),"Simulation start");
        V[] initial=cloth.p.clone();
        for(int i=0;i<60;i++)cloth.step(1d/60,9.8,0,.97,.4,6,null);
        for(int i=0;i<initial.length;i++){
            check(cloth.p[i].y()<initial[i].y()-1,"Every vertex, including modeling corners, must fall");
            check(Math.abs(cloth.p[i].x()-initial[i].x())<1e-5&&Math.abs(cloth.p[i].z()-initial[i].z())<1e-5,"No spurious horizontal force");
        }
        for(int k=0;k<180;k++)cloth.step(1d/60,9.8,0,.97,.4,6,(before,p)->p.y()<1.08?new V(p.x(),1.08,p.z()):p);
        for(V p:cloth.p)check(p.y()>=1.079&&p.y()<1.4,"Cloth should settle on the floor");
        cloth.pin(0,true);check(cloth.pinnedCount()==1,"Explicit pin should still work");
        cloth.clearPins();check(cloth.pinnedCount()==0,"Release all pins");
        System.out.println("PASS: all vertices including all four selected corners freely fall, settle on collision floor, optional pins can be cleared");
    }
}
