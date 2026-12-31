package dev.clothaxiom;

import dev.clothaxiom.ClothMesh.V;
import java.util.List;
import net.minecraft.gizmos.*;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.AABB;
import net.minecraft.util.ARGB;

/** Uses Minecraft's public world gizmo collector, not Axiom internals or block previews. */
final class GizmoRenderer {
    private static final int[] RGB={0xFFE84035,0xFF38CD43,0xFF3679F5};
    private static final int WHITE=0xFFF5F5F5, YELLOW=0xFFFFDF57, RED=0xFFE84035;
    static Vec3 pos(V p){return new Vec3(p.x(),p.y(),p.z());}

    static void guides(List<List<V>> rows,boolean closed){guides(rows,closed,-1);}
    static void guides(List<List<V>> rows,boolean closed,int activeLine){
        // Profile curves remain visible even before a second complete line exists.
        for(int i=0;i<rows.size();i++){
            List<V> row=rows.get(i);int color=i==activeLine?0xFF56E0E8:RED;
            for(int j=1;j<row.size();j++)Gizmos.line(pos(row.get(j-1)),pos(row.get(j)),color,1.8f);
            if(closed&&row.size()>2)Gizmos.line(pos(row.getLast()),pos(row.getFirst()),color,1.8f);
        }
    }

    static void submit(List<V> anchors,List<List<V>> rows,boolean closed,int selected,int active,V camera){
        submit(anchors,rows,closed,selected,active,-1,camera);
    }
    static void submit(List<V> anchors,List<List<V>> rows,boolean closed,int selected,int active,int hoveredPoint,V camera){
        if(camera==null)return;
        guides(rows,closed);
        for(int i=0;i<anchors.size();i++){
            V center=anchors.get(i);
            double h=WorldGizmo.markerHalfExtent(center,camera);
            boolean highlighted=i==hoveredPoint||(i==selected&&active==-1);
            int outline=highlighted||i==selected?YELLOW:WHITE;
            int fill=highlighted?0xDDFFE58A:0xDDF5F5F5;
            AABB box=new AABB(center.x()-h,center.y()-h,center.z()-h,center.x()+h,center.y()+h,center.z()+h);
            Gizmos.cuboid(box,GizmoStyle.strokeAndFill(outline,1.6f,fill)).setAlwaysOnTop();
        }
        if(selected<0||selected>=anchors.size())return;
        V p=anchors.get(selected);double s=WorldGizmo.scale(p,camera);
        for(int axis=0;axis<3;axis++){
            int color=active==axis?YELLOW:RGB[axis];
            V end=p.add(WorldGizmo.DIR[axis].mul(WorldGizmo.HANDLE_END*s));
            V base=end.sub(WorldGizmo.DIR[axis].mul(WorldGizmo.HEAD_LENGTH*s));
            Gizmos.line(pos(p),pos(base),color,3.2f).setAlwaysOnTop();
            // Solid 3D arrow head (4 triangular faces). The arrow is not a placed block.
            int[] axes=WorldGizmo.PLANE_AXES[axis];
            V u=WorldGizmo.DIR[axes[0]].mul(WorldGizmo.HEAD_RADIUS*s),v=WorldGizmo.DIR[axes[1]].mul(WorldGizmo.HEAD_RADIUS*s);
            Vec3[] corners={pos(base.add(u).add(v)),pos(base.sub(u).add(v)),pos(base.sub(u).sub(v)),pos(base.add(u).sub(v))};
            Gizmos.addGizmo((primitives, alpha)->{
                int c=ARGB.multiplyAlpha(color,alpha);
                for(int i=0;i<4;i++){
                    Vec3 a=corners[i],b=corners[(i+1)%4],tip=pos(end);
                    // Both windings keep the solid arrow visible from every camera direction.
                    primitives.addTriangleFan(new Vec3[]{tip,a,b},c);
                    primitives.addTriangleFan(new Vec3[]{tip,b,a},c);
                }
                primitives.addQuad(corners[0],corners[1],corners[2],corners[3],c);
            }).setAlwaysOnTop();
        }
        for(int normal=0;normal<3;normal++){
            V[] q=WorldGizmo.planeCorners(p,normal,s);
            int color=active==3+normal?YELLOW:RGB[normal];
            int fill=(color&0xFFFFFF)|0xB0000000;
            Gizmos.addGizmo((primitives, alpha)->{
                Vec3 a=pos(q[0]),b=pos(q[1]),c=pos(q[2]),d=pos(q[3]);int f=ARGB.multiplyAlpha(fill,alpha);
                primitives.addQuad(a,b,c,d,f);primitives.addQuad(d,c,b,a,f);
            }).setAlwaysOnTop();
        }
    }
}
