package dev.clothaxiom;

import dev.clothaxiom.ClothMesh.V;
import java.util.*;

/** Ear-clips an ordered boundary, subdivides shared edges without cracks, and preserves anchor positions. */
final class PolygonGeometry {
    record P(double x,double y){}
    record Data(List<V> points,List<int[]> faces,Set<Integer> fixed){}
    static long edge(int a,int b){return ((long)Math.min(a,b)<<32)|(Math.max(a,b)&0xffffffffL);}
    private static double cross(P a,P b,P c){return (b.x-a.x)*(c.y-a.y)-(b.y-a.y)*(c.x-a.x);}
    private static boolean inside(P p,P a,P b,P c,double sign){
        return sign*cross(a,b,p)>=-1e-8&&sign*cross(b,c,p)>=-1e-8&&sign*cross(c,a,p)>=-1e-8;
    }
    private static boolean on(P a,P b,P c){
        return Math.abs(cross(a,b,c))<1e-8&&c.x>=Math.min(a.x,b.x)-1e-8&&c.x<=Math.max(a.x,b.x)+1e-8&&c.y>=Math.min(a.y,b.y)-1e-8&&c.y<=Math.max(a.y,b.y)+1e-8;
    }
    private static boolean intersects(P a,P b,P c,P d){
        double ac=cross(a,b,c),ad=cross(a,b,d),ca=cross(c,d,a),cb=cross(c,d,b);
        return (ac*ad< -1e-14&&ca*cb< -1e-14)||on(a,b,c)||on(a,b,d)||on(c,d,a)||on(c,d,b);
    }
    static Data create(List<V> anchors,double spacing,boolean pinEdges){
        if(!(spacing>0))throw new IllegalArgumentException("网格间距必须大于零。");
        int n=anchors.size();
        V normal=new V(0,0,0),base=anchors.getFirst();
        // Newell normal, computed relative to the first anchor to avoid cancellation at extreme coordinates.
        for(int i=0;i<n;i++)normal=normal.add(anchors.get(i).sub(base).cross(anchors.get((i+1)%n).sub(base)));
        if(normal.length()<1e-7)throw new IllegalArgumentException("闭合布面需要至少三个不共线的点，请沿边界依次选择。");
        normal=normal.unit();
        V basis= Math.abs(normal.y())<.9?new V(0,1,0):new V(1,0,0);
        V u=normal.cross(basis).unit(),v=normal.cross(u).unit();
        List<P> projected=new ArrayList<>();
        for(V p:anchors){V d=p.sub(base);projected.add(new P(d.dot(u),d.dot(v)));}
        for(int a=0;a<n;a++)for(int b=a+1;b<n;b++){
            int an=(a+1)%n,bn=(b+1)%n;if(an==b||bn==a)continue;
            if(intersects(projected.get(a),projected.get(an),projected.get(b),projected.get(bn)))
                throw new IllegalArgumentException("布面边界交叉。请沿外轮廓按顺时针或逆时针选点。");
        }
        double area=0;
        for(int i=0;i<n;i++){P a=projected.get(i),b=projected.get((i+1)%n);area+=a.x*b.y-b.x*a.y;}
        double sign=Math.signum(area);
        if(Math.abs(area)<1e-8)throw new IllegalArgumentException("布面面积太小。");
        List<Integer> ring=new ArrayList<>();for(int i=0;i<n;i++)ring.add(i);
        List<int[]> faces=new ArrayList<>();
        while(ring.size()>3){
            boolean clipped=false;
            for(int i=0;i<ring.size();i++){
                int a=ring.get((i+ring.size()-1)%ring.size()),b=ring.get(i),c=ring.get((i+1)%ring.size());
                if(sign*cross(projected.get(a),projected.get(b),projected.get(c))<1e-8)continue;
                boolean occupied=false;
                for(int d:ring)if(d!=a&&d!=b&&d!=c&&inside(projected.get(d),projected.get(a),projected.get(b),projected.get(c),sign)){
                    occupied=true;break;
                }
                if(occupied)continue;
                faces.add(new int[]{a,b,c});ring.remove(i);clipped=true;break;
            }
            if(!clipped)throw new IllegalArgumentException("无法三角化布面，请调整固定点间距或位置。");
        }
        int a=ring.get(0),b=ring.get(1),c=ring.get(2);
        if(Math.abs(cross(projected.get(a),projected.get(b),projected.get(c)))<1e-8)
            throw new IllegalArgumentException("最后的三角面面积为零，请调整固定点。");
        faces.add(new int[]{a,b,c});
        List<V> points=new ArrayList<>(anchors);
        Set<Long> boundary=new HashSet<>();
        Set<Integer> fixed=new HashSet<>();
        for(int i=0;i<n;i++){boundary.add(edge(i,(i+1)%n));fixed.add(i);}
        double longest=0;
        for(int[] t:faces)for(int k=0;k<3;k++)longest=Math.max(longest,points.get(t[k]).sub(points.get(t[(k+1)%3])).length());
        int rounds=Math.max(2,Math.min(5,(int)Math.ceil(Math.log(longest/spacing)/Math.log(2))));
        while(rounds>2&&((long)faces.size()<<(2*rounds))>4800)rounds--;
        for(int round=0;round<rounds;round++){
            Map<Long,Integer> mids=new HashMap<>();
            Set<Long> nextBoundary=new HashSet<>();
            List<int[]> next=new ArrayList<>();
            for(int[] t:faces){
                int x=t[0],y=t[1],z=t[2];
                int xy=mid(x,y,points,mids,boundary,nextBoundary,fixed,pinEdges);
                int yz=mid(y,z,points,mids,boundary,nextBoundary,fixed,pinEdges);
                int zx=mid(z,x,points,mids,boundary,nextBoundary,fixed,pinEdges);
                next.add(new int[]{x,xy,zx});next.add(new int[]{xy,y,yz});next.add(new int[]{zx,yz,z});next.add(new int[]{xy,yz,zx});
            }
            faces=next;boundary=nextBoundary;
        }
        return new Data(points,faces,fixed);
    }
    private static int mid(int a,int b,List<V> points,Map<Long,Integer> mids,Set<Long> boundary,Set<Long> nextBoundary,Set<Integer> fixed,boolean pinEdges){
        long key=edge(a,b);Integer existing=mids.get(key);if(existing!=null)return existing;
        int m=points.size();points.add(points.get(a).add(points.get(b)).mul(.5));mids.put(key,m);
        if(boundary.contains(key)){nextBoundary.add(edge(a,m));nextBoundary.add(edge(m,b));if(pinEdges)fixed.add(m);}
        return m;
    }
}
