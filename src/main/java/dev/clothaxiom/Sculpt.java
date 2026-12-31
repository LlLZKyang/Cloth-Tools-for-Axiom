package dev.clothaxiom;

import java.util.*;
import dev.clothaxiom.ClothMesh.V;
import static dev.clothaxiom.PolygonGeometry.edge;

/** Immutable mesh snapshots. Solver topology and velocities stay untouched. */
final class Sculpt {
    enum Brush { FOLD, PINCH, GRAB, SMOOTH }
    record Hit(V point,V normal,int face){}
    record Sheet(V[] p,int[][] faces,BitSet fixed,BitSet rim) implements Voxelizer.Surface {
        public void triangles(ClothMesh.Triangle visitor){
            for(int[] t:faces)visitor.visit(p[t[0]],p[t[1]],p[t[2]]);
        }
        Hit hit(V eye,V ray){
            if(eye==null||ray==null)return null;
            double best=Double.POSITIVE_INFINITY;
            Hit result=null;
            for(int i=0;i<faces.length;i++){
                int[] t=faces[i];
                V a=p[t[0]],u=p[t[1]].sub(a),v=p[t[2]].sub(a),h=ray.cross(v);
                double det=u.dot(h);
                if(Math.abs(det)<1e-10)continue;
                V s=eye.sub(a);
                double x=s.dot(h)/det;
                if(x< -1e-8||x>1.00000001)continue;
                V q=s.cross(u);
                double y=ray.dot(q)/det,d=v.dot(q)/det;
                if(y< -1e-8||x+y>1.00000001||d<=0||d>=best)continue;
                best=d;
                result=new Hit(eye.add(ray.mul(d)),u.cross(v).unit().mul(det>0?1:-1),i);
            }
            return result;
        }
    }
    record Backup(Sheet base,Sheet current){}
    static final int LIMIT=16000;
    final Sheet base;
    Sheet current,prior;
    final Deque<Sheet> undo=new ArrayDeque<>(),redo=new ArrayDeque<>();
    Brush brush=Brush.FOLD;
    double radius=5,strength=.6,height=2,width=3,softness=.65;
    boolean boundary=true,subdivide=true,limited;
    private Brush active;
    private V last,axis;
    private double sign;
    private Sheet grabBase;
    private V[] reference;
    private double[] distance;
    Sculpt(ClothMesh mesh){
        BitSet fixed=new BitSet();
        for(int i=0;i<mesh.p.length;i++)if(mesh.isPinned(i))fixed.set(i);
        base=current=sheet(mesh.p.clone(),mesh.faces(),fixed);
    }
    Sculpt(Backup saved){base=saved.base;current=saved.current;}
    Backup backup(){return new Backup(base,current);}
    static Sheet sheet(V[] p,int[][] faces,BitSet fixed){
        Set<Long> outside=new HashSet<>();
        for(int[] t:faces)for(int i=0;i<3;i++){
            long key=edge(t[i],t[(i+1)%3]);
            if(!outside.add(key))outside.remove(key);
        }
        BitSet rim=new BitSet();
        for(long k:outside){rim.set((int)(k>>>32));rim.set((int)k);}
        return new Sheet(p,faces,fixed,rim);
    }
    static V nearest(V p,V a,V b){
        V d=b.sub(a);
        double f=Math.clamp(p.sub(a).dot(d)/Math.max(1e-12,d.dot(d)),0,1);
        return a.add(d.mul(f));
    }
    // Split both incident faces for every chosen edge, including the brush fringe.
    private static void split(int a,int b,int c,Map<Long,Integer> mids,List<int[]> out){
        Integer ab=mids.get(edge(a,b)),bc=mids.get(edge(b,c)),ca=mids.get(edge(c,a));
        if(ab!=null&&bc!=null&&ca!=null){
            out.add(new int[]{a,ab,ca});out.add(new int[]{ab,b,bc});
            out.add(new int[]{ca,bc,c});out.add(new int[]{ab,bc,ca});return;
        }
        int[] t={a,b,c};
        for(int j=0;j<3;j++){
            int x=t[j],y=t[(j+1)%3],z=t[(j+2)%3];
            Integer m=mids.get(edge(x,y));
            if(m!=null){split(x,m,z,mids,out);split(m,y,z,mids,out);return;}
        }
        out.add(t);
    }
    private void refine(V center){
        if(!subdivide)return;
        double target=Math.clamp(Math.min(width/4,radius/5),.35,1);
        for(int round=0;round<5;round++){
            V[] p=reference;
            Map<Long,Integer> mids=new LinkedHashMap<>();
            for(int[] t:current.faces)for(int j=0;j<3;j++){
                int a=t[j],b=t[(j+1)%3];
                if(p[a].sub(p[b]).length()<=target ||
                    nearest(center,p[a],p[b]).sub(center).length()>radius)continue;
                long k=edge(a,b);
                if(!mids.containsKey(k))mids.put(k,p.length+mids.size());
                if(p.length+mids.size()>LIMIT){limited=true;return;}
            }
            if(mids.isEmpty())return;
            V[] next=Arrays.copyOf(current.p,p.length+mids.size());
            reference=Arrays.copyOf(p,next.length);
            distance=Arrays.copyOf(distance,next.length);
            Arrays.fill(distance,p.length,next.length,Double.POSITIVE_INFINITY);
            BitSet fixed=(BitSet)current.fixed.clone();
            for(var entry:mids.entrySet()){
                long k=entry.getKey();
                int a=(int)(k>>>32),b=(int)k,m=entry.getValue();
                reference[m]=p[a].add(p[b]).mul(.5);
                next[m]=next[a].add(next[b]).mul(.5);
                if(fixed.get(a)&&fixed.get(b))fixed.set(m);
            }
            List<int[]> faces=new ArrayList<>();
            for(int[] t:current.faces)split(t[0],t[1],t[2],mids,faces);
            current=sheet(next,faces.toArray(int[][]::new),fixed);
        }
    }
    Hit pick(V eye,V ray){return (prior==null?current:prior).hit(eye,ray);}
    void begin(Hit hit,boolean invert,boolean smooth,V ray){
        end();
        prior=current;active=smooth?Brush.SMOOTH:brush;
        sign=invert?-1:1;last=hit.point;axis=active==Brush.GRAB?ray:hit.normal;
        reference=current.p;
        distance=new double[reference.length];
        Arrays.fill(distance,Double.POSITIVE_INFINITY);
        refine(last);
        grabBase=current;
        if(active!=Brush.GRAB)apply(last,last,1);
    }
    void move(V eye,V ray,Hit hit){
        if(prior==null)return;
        if(active==Brush.GRAB){
            double denom=axis.dot(ray);
            if(Math.abs(denom)<1e-5)return;
            double t=axis.dot(last.sub(eye))/denom;
            if(t<=0)return;
            V delta=eye.add(ray.mul(t)).sub(last);
            if(delta.length()>radius*4)return;
            current=grabBase;
            apply(last,last,1,delta);
        }else if(hit!=null){
            double span=hit.point.sub(last).length();
            if(span<Math.min(radius,width)*.1)return;
            V from=last;
            int n=Math.min(8,(int)Math.ceil(span/(radius*.6)));
            for(int i=1;i<=n;i++){
                V to=from.add(hit.point.sub(from).mul(i/(double)n));
                refine(to);
                axis=hit.normal;
                apply(last,to,1);
                last=to;
            }
        }
    }
    private void apply(V a,V b,double amount){apply(a,b,amount,null);}
    private void apply(V a,V b,double amount,V delta){
        V[] p=reference,next=current.p.clone(),sum=null;
        int[] degree=null;
        if(active==Brush.SMOOTH){
            sum=new V[p.length];degree=new int[p.length];
            Arrays.fill(sum,new V(0,0,0));
            for(int[] t:current.faces)for(int i=0;i<3;i++){
                int j=t[i];sum[j]=sum[j].add(p[t[(i+1)%3]]).add(p[t[(i+2)%3]]);degree[j]+=2;
            }
        }
        for(int i=0;i<p.length;i++){
            if(current.fixed.get(i)||boundary&&current.rim.get(i))continue;
            V offset=p[i].sub(nearest(p[i],a,b));
            double d=offset.length(),r=d/radius;
            // Use closest approach over the stroke, independent of render frequency.
            if(r>=1||d>=distance[i]&&active!=Brush.GRAB)continue;
            distance[i]=d;
            double f=Math.pow(1-r*r,1+softness*3)*strength*amount;
            V displacement;
            switch(active){
                case FOLD -> {
                    double q=d/Math.min(width*.5,radius*.6);
                    displacement=axis.mul(sign*height*(1-2*q*q)*Math.exp(-q*q));
                }
                case PINCH -> displacement=offset.sub(axis.mul(offset.dot(axis))).mul(-sign*.65);
                case GRAB -> displacement=delta.mul(sign);
                default -> {if(degree[i]==0)continue;displacement=sum[i].mul(1.0/degree[i]).sub(p[i]);}
            }
            next[i]=p[i].add(displacement.mul(f));
        }
        current=new Sheet(next,current.faces,current.fixed,current.rim);
    }
    void end(){
        if(prior!=null&&current!=prior){
            undo.push(prior);redo.clear();
            if(undo.size()>20)undo.removeLast();
        }
        prior=grabBase=null;reference=null;distance=null;
    }
    void history(boolean forward){
        end();
        var src=forward?redo:undo;
        if(src.isEmpty())return;
        (forward?undo:redo).push(current);
        current=src.pop();
    }
    void clear(){end();if(current!=base){prior=current;current=base;end();}limited=false;}
}
