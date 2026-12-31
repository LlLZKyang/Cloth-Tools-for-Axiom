package dev.clothaxiom;

import java.util.*;

/** Standalone cloth solver. No Minecraft or rendering dependency. */
public final class ClothMesh {
    public record V(double x, double y, double z) {
        public V add(V p) { return new V(x+p.x,y+p.y,z+p.z); }
        public V sub(V p) { return new V(x-p.x,y-p.y,z-p.z); }
        public V mul(double a) { return new V(x*a,y*a,z*a); }
        public double dot(V p) { return x*p.x+y*p.y+z*p.z; }
        public V cross(V p) { return new V(y*p.z-z*p.y,z*p.x-x*p.z,x*p.y-y*p.x); }
        public double length() { return Math.sqrt(dot(this)); }
        public V unit() { double n=length(); return n>1e-9?mul(1/n):new V(0,0,0); }
    }
    public interface Collider {
        V resolve(V before,V predicted);
        default boolean sampleFaces(){return false;}
    }
    private static final class Constraint {
        final int i,j,type;
        final double rest;
        double lambda;
        Constraint(int i,int j,int type,double rest){this.i=i;this.j=j;this.type=type;this.rest=rest;}
    }
    public final int columns, rows;
    public final V[] p;
    private final V[] previous, locked;
    private final boolean[] pinned;
    private final List<Constraint> constraints=new ArrayList<>();
    // V is immutable. Keep only the mutable solver data in Axiom history.
    static final class Frame {
        private final V[] positions,previous,locked;
        private final boolean[] pins;
        Frame(ClothMesh mesh){
            positions=mesh.p.clone();
            previous=mesh.previous.clone();
            locked=mesh.locked.clone();
            pins=mesh.pinned.clone();
        }
        void apply(ClothMesh mesh){
            int n=positions.length;
            System.arraycopy(positions,0,mesh.p,0,n);
            System.arraycopy(previous,0,mesh.previous,0,n);
            System.arraycopy(locked,0,mesh.locked,0,n);
            System.arraycopy(pins,0,mesh.pinned,0,n);
        }
    }
    private int grab=-1;
    private V grabTarget;
    private int[][] faceIndices;
    private long[] contactEdges;
    public ClothMesh(V a,V b,V extension,double depth,double spacing,boolean edgePinned) {
        this(List.of(a,b),extension,depth,spacing,edgePinned);
    }
    // Every selected point is included exactly in the first row, even with uneven spacing.
    public ClothMesh(List<V> anchors,V extension,double depth,double spacing,boolean edgePinned) {
        validateAnchors(anchors,2);
        if(depth<=0||spacing<=0)throw new IllegalArgumentException("布长和网格间距必须大于零。");
        double length=0;
        for(int i=1;i<anchors.size();i++)length+=anchors.get(i).sub(anchors.get(i-1)).length();
        if(!Double.isFinite(length))throw new IllegalArgumentException("控制点坐标无效。");
        int maxColumns=97;
        double sample=Math.max(spacing,length/Math.max(1,maxColumns-anchors.size()));
        List<V> tops=new ArrayList<>();
        List<Integer> fixedColumns=new ArrayList<>();
        tops.add(anchors.getFirst());fixedColumns.add(0);
        for(int i=1;i<anchors.size();i++){
            V a=anchors.get(i-1),b=anchors.get(i);
            int steps=Math.max(1,(int)Math.ceil(a.sub(b).length()/sample));
            for(int k=1;k<=steps;k++)tops.add(k==steps?b:a.add(b.sub(a).mul(k/(double)steps)));
            fixedColumns.add(tops.size()-1);
        }
        columns=tops.size();
        rows=Math.max(2,Math.min(49,Math.min(3200/columns,1+(int)Math.ceil(depth/spacing))));
        int n=columns*rows;
        p=new V[n];previous=new V[n];locked=new V[n];pinned=new boolean[n];
        V initial=tops.get(1).sub(tops.getFirst());
        V perp=new V(-initial.z(),0,initial.x()).unit();
        double sign=perp.dot(extension)<0?-1:1;
        for(int x=0;x<columns;x++){
            V tangent=tops.get(Math.min(columns-1,x+1)).sub(tops.get(Math.max(0,x-1)));
            V out=new V(-tangent.z(),0,tangent.x()).unit().mul(sign);
            if(out.length()<1e-8)out=extension.unit();
            for(int y=0;y<rows;y++){
                int i=index(x,y);
                p[i]=tops.get(x).add(out.mul(depth*y/(double)(rows-1)));
                previous[i]=locked[i]=p[i];
            }
        }
        for(int y=0;y<rows;y++) for(int x=0;x<columns;x++){
            link(x,y,x+1,y,0);link(x,y,x,y+1,0);
            link(x,y,x+1,y+1,1);link(x,y,x-1,y+1,1);
            link(x,y,x+2,y,2);link(x,y,x,y+2,2);
        }
        for(int x:fixedColumns)pin(index(x,0),true);
        if(edgePinned)for(int x=0;x<columns;x++)pin(index(x,0),true);
    }
    private ClothMesh(PolygonGeometry.Data data) {
        columns=rows=0;
        p=data.points().toArray(V[]::new);
        previous=p.clone();locked=p.clone();pinned=new boolean[p.length];
        faceIndices=data.faces().toArray(int[][]::new);
        for(int i:data.fixed())pin(i,true);
        Map<Long,Integer> other=new HashMap<>();
        for(int[] t:faceIndices){
            for(int k=0;k<3;k++){
                int a=t[k],b=t[(k+1)%3],c=t[(k+2)%3];
                long key=PolygonGeometry.edge(a,b);
                Integer opposite=other.putIfAbsent(key,c);
                if(opposite==null)constraints.add(new Constraint(a,b,0,p[a].sub(p[b]).length()));
                else if(opposite!=c)constraints.add(new Constraint(opposite,c,2,p[opposite].sub(p[c]).length()));
            }
        }
    }
    public static ClothMesh polygon(List<V> anchors,double spacing,boolean edgePinned){
        validateAnchors(anchors,3);
        return new ClothMesh(PolygonGeometry.create(anchors,spacing,edgePinned));
    }
    public static ClothMesh loft(List<List<V>> rows,double spacing,boolean smooth,boolean pinEdges){
        return new ClothMesh(LoftGeometry.create(rows,spacing,smooth,pinEdges));
    }
    static ClothMesh loft(List<List<V>> lines,double spacing,LoftGeometry.Mode mode,boolean pinEdges){
        return new ClothMesh(LoftGeometry.create(lines,spacing,mode,pinEdges));
    }

    static void validateAnchors(List<V> anchors,int min){
        if(anchors.size()<min||anchors.size()>LoftGeometry.MAX_POINTS)throw new IllegalArgumentException("需要"+min+"至"+LoftGeometry.MAX_POINTS+"个控制点。");
        for(int i=0;i<anchors.size();i++)for(int j=0;j<i;j++){
            double d=anchors.get(i).sub(anchors.get(j)).length();
            if(!Double.isFinite(d)||d<.5)throw new IllegalArgumentException("控制点之间至少间隔0.5格，且不能重复。");
        }
    }
    public int index(int x,int y){return y*columns+x;}
    private void link(int x,int y,int xx,int yy,int type){
        if(xx<0||xx>=columns||yy<0||yy>=rows)return;
        int i=index(x,y),j=index(xx,yy);
        constraints.add(new Constraint(i,j,type,p[i].sub(p[j]).length()));
    }
    public boolean isPinned(int i){return pinned[i];}
    public int pinnedCount(){int n=0;for(boolean b:pinned)if(b)n++;return n;}
    public void pin(int i,boolean value){if(i<0||i>=p.length)return; pinned[i]=value; locked[i]=p[i];previous[i]=p[i];}
    public void clearPins(){release();for(int i=0;i<p.length;i++)pin(i,false);}
    public void grab(int i,V target){ if(i<0||i>=p.length)return;grab=i;grabTarget=target; }
    public void moveGrab(V target){if(grab>=0)grabTarget=target;}
    public void release(){if(grab>=0){ if(pinned[grab])locked[grab]=p[grab]; previous[grab]=p[grab]; }grab=-1;}
    private double weight(int i){return pinned[i]||i==grab?0:1;}
    private void enforcePin(int i){if(i==grab)p[i]=grabTarget;else if(pinned[i])p[i]=locked[i];}
    public void step(double dt,double gravity,double wind,double stiffness,double bending,int iterations,Collider collider){
        step(dt,gravity,new V(wind,0,0),stiffness,bending,iterations,collider);
    }
    public void step(double dt,double gravity,V wind,double stiffness,double bending,int iterations,Collider collider){
        dt=Math.max(0.001,Math.min(dt,0.025));
        V force=new V(wind.x(),wind.y()-gravity,wind.z());
        for(int i=0;i<p.length;i++){
            if(weight(i)==0){enforcePin(i);previous[i]=p[i];continue;}
            V old=p[i];
            p[i]=p[i].add(p[i].sub(previous[i]).mul(.987)).add(force.mul(dt*dt));
            previous[i]=old;
            if(collider!=null)p[i]=collider.resolve(old,p[i]);
        }
        for(Constraint c:constraints)c.lambda=0;
        double stretch=(1-stiffness)*(1-stiffness)*.0006+.00000001;
        double shear=stretch*2;
        double bend=(1-bending)*(1-bending)*.018+.0000001;
        for(int round=0;round<iterations;round++){
            for(Constraint c:constraints){
                double wi=weight(c.i),wj=weight(c.j);
                if(wi+wj==0)continue;
                V delta=p[c.i].sub(p[c.j]); double length=delta.length();
                if(length<1e-8)continue;
                double alpha=(c.type==0?stretch:c.type==1?shear:bend)/(dt*dt);
                double dl=(-(length-c.rest)-alpha*c.lambda)/(wi+wj+alpha);
                c.lambda+=dl; V correction=delta.mul(dl/length);
                if(wi>0)p[c.i]=p[c.i].add(correction.mul(wi));
                if(wj>0)p[c.j]=p[c.j].sub(correction.mul(wj));
            }
            if(round==iterations-1&&collider!=null&&collider.sampleFaces()){
                if(contactEdges==null){
                    if(faceIndices==null)faceIndices=faces();
                    Set<Long> edges=new LinkedHashSet<>();
                    for(int[] t:faceIndices)for(int k=0;k<3;k++)
                        edges.add(PolygonGeometry.edge(t[k],t[(k+1)%3]));
                    contactEdges=edges.stream().mapToLong(Long::longValue).toArray();
                }
                for(int[] t:faceIndices)projectSample(collider,t[0],t[1],t[2]);
                for(long edge:contactEdges)projectSample(collider,(int)(edge>>>32),(int)edge,-1);
            }
            // Collision projection every other iteration and on the final iteration.
            for(int i=0;i<p.length;i++){
                if(weight(i)==0){enforcePin(i);continue;}
                if(collider!=null && ((round&1)==1||round==iterations-1))p[i]=collider.resolve(previous[i],p[i]);
            }
        }
    }
    // A narrow obstacle can fit between vertices. Distribute the correction
    // for a swept midpoint or centroid across only the movable particles.
    private void projectSample(Collider collider,int a,int b,int c){
        double free=weight(a)+weight(b)+(c<0?0:weight(c));
        if(free==0)return;
        int n=c<0?2:3;
        V now=p[a].add(p[b]),old=previous[a].add(previous[b]);
        if(c>=0){now=now.add(p[c]);old=old.add(previous[c]);}
        now=now.mul(1.0/n);
        V hit=collider.resolve(old.mul(1.0/n),now);
        if(hit.equals(now))return;
        V delta=hit.sub(now).mul(n/free);
        if(weight(a)>0)p[a]=p[a].add(delta);
        if(weight(b)>0)p[b]=p[b].add(delta);
        if(c>=0&&weight(c)>0)p[c]=p[c].add(delta);
    }
    public int nearestRay(V origin,V dir,double radius){
        int candidate=-1;double best=Double.POSITIVE_INFINITY;
        for(int i=0;i<p.length;i++){
            V d=p[i].sub(origin);double t=d.dot(dir);
            if(t<0||!Double.isFinite(t))continue;
            double miss=d.sub(dir.mul(t)).length();
            // Prefer visible near points, and avoid selecting far away cloth.
            double score=miss+.002*t;
            if(miss<=radius&&score<best){best=score;candidate=i;}
        }
        return candidate;
    }
    int[][] faces(){
        if(faceIndices!=null)return faceIndices;
        List<int[]> out=new ArrayList<>();
        for(int y=0;y<rows-1;y++)for(int x=0;x<columns-1;x++){
            int a=index(x,y),b=index(x+1,y),c=index(x,y+1),d=index(x+1,y+1);
            out.add(new int[]{a,b,c});out.add(new int[]{b,d,c});
        }
        return out.toArray(int[][]::new);
    }
    public interface Triangle { void visit(V a,V b,V c); }
    public void triangles(Triangle consumer){
        if(faceIndices!=null){
            for(int[] t:faceIndices)consumer.visit(p[t[0]],p[t[1]],p[t[2]]);
            return;
        }
        for(int y=0;y<rows-1;y++)for(int x=0;x<columns-1;x++){
            V a=p[index(x,y)],b=p[index(x+1,y)],c=p[index(x,y+1)],d=p[index(x+1,y+1)];
            consumer.visit(a,b,c);consumer.visit(b,d,c);
        }
    }
}
