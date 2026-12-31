package dev.clothaxiom;
import dev.clothaxiom.ClothMesh.V;
import java.util.*;
import net.minecraft.gizmos.*;
import net.minecraft.world.phys.Vec3;

public final class PlaneGizmoTest {
    static void check(boolean b,String m){if(!b)throw new AssertionError(m);}
    static V ray(V from,V to){return to.sub(from).unit();}
    public static void main(String[] args){
        V p=new V(10.5,20.5,30.5),camera=p.add(new V(-12,13,-16));
        for(int n=0;n<3;n++){
            V cam=p.add(WorldGizmo.DIR[n].mul(-16)).add(WorldGizmo.DIR[WorldGizmo.PLANE_AXES[n][0]].mul(-5)).add(WorldGizmo.DIR[WorldGizmo.PLANE_AXES[n][1]].mul(6));
            double scale=WorldGizmo.scale(p,cam);
            V[] corners=WorldGizmo.planeCorners(p,n,scale);
            V target=corners[0].add(corners[2]).mul(.5);
            var picked=WorldGizmo.pick(List.of(p),0,cam,ray(cam,target),180);
            check(picked!=null&&picked.axis()==3+n,"Plane pick "+n+" -> "+picked);
            var drag=WorldGizmo.begin(p,3+n,cam,ray(cam,target));
            check(drag!=null&&p.equals(drag.position(cam,ray(cam,target))),"No jump");
            V delta=WorldGizmo.DIR[WorldGizmo.PLANE_AXES[n][0]].mul(3).add(WorldGizmo.DIR[WorldGizmo.PLANE_AXES[n][1]].mul(-2));
            V moved=drag.position(cam,ray(cam,target.add(delta)));
            check(p.add(delta).equals(moved),"Constrained plane drag "+n+": "+moved);
            check(moved.sub(p).dot(WorldGizmo.DIR[n])==0,"Locked normal moved");
            check(drag.position(cam,WorldGizmo.DIR[WorldGizmo.PLANE_AXES[n][0]])==null,"Parallel ray handling");
        }
        SimpleGizmoCollector collector=new SimpleGizmoCollector();
        List<V> points=List.of(p,p.add(new V(6,0,0)),p.add(new V(0,0,6)));
        try(var scope=Gizmos.withCollector(collector)){
            GizmoRenderer.submit(points,List.of(points),true,0,-2,camera);
        }
        var shapes=collector.drainGizmos();
        check(shapes.size()==15,"Expected 3 guides, 3 points, 3 shafts, 3 solid heads, 3 planes; got "+shapes.size());
        check(shapes.stream().filter(SimpleGizmoCollector.GizmoInstance::isAlwaysOnTop).count()==12,"All control markers and selected gizmo overlay semantics");
        Counter c=new Counter();
        for(var shape:shapes)shape.gizmo().emit(c,1);
        check(shapes.stream().filter(g->g.gizmo() instanceof CuboidGizmo).count()==3,"Three genuine cube markers");
        check(c.points==0&&c.lines>=6&&c.triangles==24&&c.quads>=9,"Actual emitted shape counts: "+c.points+","+c.lines+","+c.triangles+","+c.quads);
        // Check distant and nearby handles are both picked using the same scale as drawing.
        for(double d:new double[]{5,25,60}){
            V cam=p.add(new V(0,d,-d));double s=WorldGizmo.scale(p,cam);
            V target=p.add(WorldGizmo.DIR[0].mul(3.5*s));
            var pick=WorldGizmo.pick(List.of(p),0,cam,ray(cam,target),180);
            check(pick!=null&&pick.axis()==0,"Distance-scaled arrow pick");
        }
        System.out.println("PASS: all 3 planar handles, locked third coordinate, distance-scaled axes, actual vanilla gizmo primitives with large cube markers");
    }
    static final class Counter implements GizmoPrimitives {
        int lines,triangles,quads,points;
        public void addPoint(Vec3 v,int color,float size){points++;}
        public void addLine(Vec3 a,Vec3 b,int color,float width){lines++;}
        public void addTriangleFan(Vec3[] v,int color){check(v.length==3,"Non-triangle arrow");triangles++;}
        public void addQuad(Vec3 a,Vec3 b,Vec3 c,Vec3 d,int color){quads++;}
        public void addText(Vec3 p,String t,TextGizmo.Style s){}
    }
}
