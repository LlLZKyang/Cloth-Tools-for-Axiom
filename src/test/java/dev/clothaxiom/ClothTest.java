package dev.clothaxiom;
import dev.clothaxiom.ClothMesh.V;
import java.util.*;

public class ClothTest {
    private static void check(boolean x,String msg){if(!x)throw new AssertionError(msg);}
    public static void main(String[] args){
        V a=new V(.5,12.5,.5),b=new V(12.5,12.5,.5);
        ClothMesh cloth=new ClothMesh(a,b,new V(0,0,1),10,1,true);
        var initial=Voxelizer.surface(cloth);
        check(initial.size()==143,"Flat sheet should be 13x11 cells, found "+initial.size());
        check(cloth.pinnedCount()==13,"Edge pins");
        V pinned=cloth.p[0];
        long t=System.nanoTime();
        for(int i=0;i<240;i++)cloth.step(1.0/60,9.8,2,.97,.4,6,(before,p)->p.y() < 3.10?new V(p.x(),3.10,p.z()):p);
        check(cloth.p[0].equals(pinned),"Pinned vertex drift");
        double minY=1000;
        for(V p:cloth.p){
            check(Double.isFinite(p.x()+p.y()+p.z()),"Non-finite particle");
            check(p.y()>=3.099,"Floor penetration");
            minY=Math.min(minY,p.y());
        }
        check(minY<10.0,"Gravity did not drape");
        var voxels=Voxelizer.surface(cloth);
        check(voxels.size()>30,"Voxelization missing");
        check(!voxels.equals(initial),"Shape unchanged");
        // Flood-fill via 26 neighbors; a connected surface must have no detached islands.
        Set<Voxelizer.Cell> unseen=new HashSet<>(voxels);
        ArrayDeque<Voxelizer.Cell> q=new ArrayDeque<>();var root=unseen.iterator().next();unseen.remove(root);q.add(root);
        while(!q.isEmpty()){
            var c=q.remove();
            for(int dx=-1;dx<=1;dx++)for(int dy=-1;dy<=1;dy++)for(int dz=-1;dz<=1;dz++){
                var n=new Voxelizer.Cell(c.x()+dx,c.y()+dy,c.z()+dz);
                if(unseen.remove(n))q.add(n);
            }
        }
        check(unseen.isEmpty(),"Detached islands: "+unseen.size());
        int i=cloth.index(5,8);V g=cloth.p[i].add(new V(0,2,0));cloth.grab(i,g);
        cloth.step(1.0/60,9.8,0,.97,.4,6,null);
        check(cloth.p[i].equals(g),"Grab target not honored");cloth.release();
        cloth.pin(i,true);V fixed=cloth.p[i];
        for(int n=0;n<20;n++)cloth.step(1.0/60,9.8,0,.97,.4,6,null);
        check(cloth.p[i].equals(fixed),"New pin drift");
        float ms=(System.nanoTime()-t)/1e6f;
        System.out.printf("PASS: pinned edge, gravity, wind, collision, drag, new pin, flat & deformed voxelization, 26-connected output; minY=%.3f, blocks=%d, elapsed=%.1f ms%n",minY,voxels.size(),ms);
    }
}
