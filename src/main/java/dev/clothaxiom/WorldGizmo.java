package dev.clothaxiom;
import dev.clothaxiom.ClothMesh.V;
import java.util.*;

/** Shared geometry for world-space rendering, picking, and snapped movement. */
final class WorldGizmo {
    static final V[] DIR={new V(1,0,0),new V(0,1,0),new V(0,0,1)};
    static final double HANDLE_START=.85,HANDLE_END=4.75,HEAD_LENGTH=.95,HEAD_RADIUS=.34;
    static final double PLANE_START=1.45,PLANE_END=2.25;
    static final double MARKER_HALF=.26, HIT_EXTRA=.30, MAX_DEPTH=100_000_000;
    // IDs 0..2: axis. 3..5: plane with the corresponding omitted axis (YZ, XZ, XY).
    static final int[][] PLANE_AXES={{1,2},{0,2},{0,1}};
    static final String[] LABELS={"X","Y","Z","YZ","XZ","XY"};
    record Pick(int index,int axis,double depth){}
    record Drag(V start,V axis,V planeNormal,V initialPlaneHit,double initialAxisParameter,int handle) {
        V position(V origin,V direction){
            if(origin==null||direction==null)return null;
            V delta;
            if(axis!=null){
                double current=axisParameter(start,axis,origin,direction);
                if(!Double.isFinite(current))return null;
                delta=axis.mul(Math.rint(current-initialAxisParameter));
            }else{
                V hit=planeHit(start,planeNormal,origin,direction);
                if(hit==null||initialPlaneHit==null)return null;
                V d=hit.sub(initialPlaneHit);
                if(handle>=3){
                    // A plane handle must never change the remaining coordinate.
                    delta=new V(0,0,0);
                    for(int a:PLANE_AXES[handle-3])delta=delta.add(DIR[a].mul(Math.rint(d.dot(DIR[a]))));
                }else delta=new V(Math.rint(d.x()),Math.rint(d.y()),Math.rint(d.z()));
            }
            if(!Double.isFinite(delta.length()))return null;
            return start.add(delta);
        }
    }
    static double scale(V p,V camera){
        return Math.max(.35,Math.min(4,p.sub(camera).length()/16));
    }
    static V[] planeCorners(V p,int normal,double scale){
        V a=DIR[PLANE_AXES[normal][0]],b=DIR[PLANE_AXES[normal][1]];
        double lo=PLANE_START*scale,hi=PLANE_END*scale;
        return new V[]{p.add(a.mul(lo)).add(b.mul(lo)),p.add(a.mul(hi)).add(b.mul(lo)),
            p.add(a.mul(hi)).add(b.mul(hi)),p.add(a.mul(lo)).add(b.mul(hi))};
    }
    static double axisParameter(V p,V axis,V origin,V direction){
        V w=p.sub(origin);double b=axis.dot(direction),den=1-b*b;
        if(den<.0008)return Double.NaN;
        return (b*direction.dot(w)-axis.dot(w))/den;
    }
    static V planeHit(V point,V normal,V origin,V direction){
        double denom=normal.dot(direction);
        if(Math.abs(denom)<1e-5)return null;
        double t=point.sub(origin).dot(normal)/denom;
        return t>=0&&Double.isFinite(t)?origin.add(direction.mul(t)):null;
    }
    static double markerHalfExtent(V p,V camera){return MARKER_HALF*scale(p,camera);}
    /** Exact ray/box intersection for the same world-space cube that is rendered. */
    static double markerDepth(V p,V camera,V ray){
        double radius=markerHalfExtent(p,camera)+HIT_EXTRA*scale(p,camera);
        V q=p.sub(camera);
        double lo=0,hi=MAX_DEPTH;
        for(V axis:DIR){
            double c=q.dot(axis),d=ray.dot(axis);
            if(Math.abs(d)<1e-8){
                if(Math.abs(c)>radius)return Double.POSITIVE_INFINITY;
                continue;
            }
            double t1=(c-radius)/d,t2=(c+radius)/d;
            lo=Math.max(lo,Math.min(t1,t2));hi=Math.min(hi,Math.max(t1,t2));
            if(lo>hi)return Double.POSITIVE_INFINITY;
        }
        return lo;
    }
    static Pick pick(List<V> controls,int selected,V origin,V direction,double ignoredBlockDepth){
        if(origin==null||direction==null)return null;
        Pick best=null;double bestScore=Double.POSITIVE_INFINITY;
        // All nodes are visible overlays. Underlying blocks and the preview never hide their hit targets.
        // Prioritize the nearest projected marker center over any arrow or plane from the previous point.
        for(int i=0;i<controls.size();i++){
            V p=controls.get(i),w=p.sub(origin);double center=w.dot(direction);
            double depth=markerDepth(p,origin,direction);
            if(!Double.isFinite(depth)||center<0||center>MAX_DEPTH)continue;
            double miss=w.sub(direction.mul(center)).length()/scale(p,origin);
            double score=miss+.00005*depth;
            if(score<bestScore){best=new Pick(i,-1,depth);bestScore=score;}
        }
        Pick marker=best;
        double markerScore=bestScore;
        if(selected<0||selected>=controls.size())return marker;
        V p=controls.get(selected);double s=scale(p,origin);
        // A clicked center must win over its own handles.
        if(marker!=null&&marker.index()==selected)return marker;
        best=null;bestScore=Double.POSITIVE_INFINITY;
        // Plane interiors get priority over narrow arrow shafts.
        Pick plane=null;double planeDepth=Double.POSITIVE_INFINITY;
        for(int n=0;n<3;n++){
            V hit=planeHit(p,DIR[n],origin,direction);
            if(hit==null)continue;
            V delta=hit.sub(p);double a=delta.dot(DIR[PLANE_AXES[n][0]])/s,b=delta.dot(DIR[PLANE_AXES[n][1]])/s;
            double t=hit.sub(origin).dot(direction);
            if(a>=PLANE_START-.10&&a<=PLANE_END+.10&&b>=PLANE_START-.10&&b<=PLANE_END+.10&&t<=MAX_DEPTH&&t<planeDepth){
                plane=new Pick(selected,3+n,t);planeDepth=t;
            }
        }
        if(plane!=null)return preferMarker(marker,markerScore,plane,s);
        for(int a=0;a<3;a++){
            double param=axisParameter(p,DIR[a],origin,direction);
            if(!Double.isFinite(param))continue;
            double clamped=Math.max(HANDLE_START*s,Math.min(HANDLE_END*s,param));
            V w=p.add(DIR[a].mul(clamped)).sub(origin);double t=w.dot(direction);
            double miss=w.sub(direction.mul(t)).length()/s;
            double radius=clamped/s>=HANDLE_END-HEAD_LENGTH?.48:.26;
            if(t>=0&&t<=MAX_DEPTH&&miss<=radius){
                double score=miss+.001*t;
                if(score<bestScore){best=new Pick(selected,a,t);bestScore=score;}
            }
        }
        return preferMarker(marker,markerScore,best,s);
    }
    private static Pick preferMarker(Pick marker,double markerScore,Pick handle,double scale){
        if(marker==null)return handle;
        if(handle==null)return marker;
        // Resolve genuine overlap: a front-facing arrow must remain draggable even if a different
        // point is far behind it. Exact center clicks still select that point.
        if(marker.depth()<=handle.depth()+1.5*scale||markerScore<.12)return marker;
        return handle;
    }
    static Drag begin(V start,int axis,V origin,V direction){
        if(start==null||origin==null||direction==null||axis < -1||axis>5)return null;
        if(axis>=0&&axis<3){
            V a=DIR[axis];double parameter=axisParameter(start,a,origin,direction);
            if(!Double.isFinite(parameter))return null;
            return new Drag(start,a,null,null,parameter,axis);
        }
        V normal=axis<0?direction:DIR[axis-3];
        V hit=planeHit(start,normal,origin,direction);
        return hit==null?null:new Drag(start,null,normal,hit,0,axis);
    }
}
