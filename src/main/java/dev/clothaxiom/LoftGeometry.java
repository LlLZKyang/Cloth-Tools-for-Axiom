package dev.clothaxiom;

import java.util.*;
import dev.clothaxiom.ClothMesh.V;

/** Ordered, sampled control rows joined into a continuous loft. Control points remain actual vertices. */
final class LoftGeometry {
    enum Mode { FLAT("平面"), CATMULL_ROM("Catmull-Rom 卡特莫尔曲面"), BEZIER("Bézier 贝塞尔曲面");
        final String label;
        Mode(String label){this.label=label;}
    }
    static final int MAX_LINES=16, MAX_POINTS=64;
    private record Row(List<V> points,double[] time,double length){}
    private static Row row(List<V> points){
        double[] t=new double[points.size()];
        for(int i=1;i<t.length;i++)t[i]=t[i-1]+points.get(i).sub(points.get(i-1)).length();
        double length=t[t.length-1];if(length<.1)throw new IllegalArgumentException("每排需要两个不同的控制点。");
        for(int i=1;i<t.length;i++)t[i]/=length;
        return new Row(points,t,length);
    }
    private static V hermite(V a,V b,V m0,V m1,double t){
        double t2=t*t,t3=t2*t;
        return a.mul(2*t3-3*t2+1).add(m0.mul(t3-2*t2+t)).add(b.mul(-2*t3+3*t2)).add(m1.mul(t3-t2));
    }
    private static int exact(Row r,double t){
        for(int i=0;i<r.time.length;i++)if(Math.abs(r.time[i]-t)<1e-12)return i;
        return -1;
    }
    private static V sample(Row r,double t,boolean smooth){
        int match=exact(r,t);if(match>=0)return r.points.get(match);
        int i=0;while(i<r.time.length-2&&r.time[i+1]<t)i++;
        V a=r.points.get(i),b=r.points.get(i+1);
        double dt=r.time[i+1]-r.time[i],u=(t-r.time[i])/dt;
        if(!smooth)return a.add(b.sub(a).mul(u));
        int prev=Math.max(0,i-1),next=Math.min(r.time.length-1,i+2);
        V m0=b.sub(r.points.get(prev)).mul(dt/(r.time[i+1]-r.time[prev]));
        V m1=r.points.get(next).sub(a).mul(dt/(r.time[next]-r.time[i]));
        return hermite(a,b,m0,m1,u);
    }
    private static void addFraction(TreeSet<Double> set,double f){
        Double floor=set.floor(f),ceil=set.ceiling(f);
        if((floor==null||f-floor>1e-12)&&(ceil==null||ceil-f>1e-12))set.add(f);
    }
    static PolygonGeometry.Data create(List<List<V>> controls,double spacing,Mode mode,boolean pinEdges){
        if(mode==Mode.BEZIER)return bezierSurface(controls,spacing,pinEdges);
        return create(controls,spacing,mode==Mode.CATMULL_ROM,pinEdges);
    }
    static PolygonGeometry.Data create(List<List<V>> controls,double spacing,boolean smooth,boolean pinEdges){
        if(controls.size()<2||controls.size()>MAX_LINES)throw new IllegalArgumentException("至少需要两条有效控制线。");
        if(spacing<=0)throw new IllegalArgumentException("网格间距必须大于零。");
        List<V> all=new ArrayList<>();List<Row> rows=new ArrayList<>();TreeSet<Double> fractions=new TreeSet<>();
        double maxWidth=0;
        for(List<V> control:controls){
            if(control.size()<2)throw new IllegalArgumentException("每排至少选择两个点。");
            all.addAll(control);Row row=row(control);rows.add(row);maxWidth=Math.max(maxWidth,row.length);
            for(double t:row.time)addFraction(fractions,t);
        }
        ClothMesh.validateAnchors(all,4);
        int maxColumns=Math.max(fractions.size(),Math.min(65,2800/Math.max(2,rows.size()+1)));
        int segments=Math.max(2,Math.min(maxColumns-fractions.size(),(int)Math.ceil(maxWidth/spacing)));
        for(int k=0;k<=segments;k++)addFraction(fractions,k/(double)segments);
        List<Double> ts=new ArrayList<>(fractions);int cols=ts.size();
        List<List<V>> sampled=new ArrayList<>();
        for(Row r:rows){List<V> s=new ArrayList<>();for(double t:ts)s.add(sample(r,t,smooth));sampled.add(s);}
        double[] distances=new double[rows.size()-1];double total=0;
        for(int r=0;r<distances.length;r++){
            double d=0;for(int c=0;c<cols;c++)d=Math.max(d,sampled.get(r+1).get(c).sub(sampled.get(r).get(c)).length());
            distances[r]=d;total+=d;
        }
        int maxRows=Math.max(rows.size()+1,Math.min(65,2800/cols));
        double dy=Math.max(spacing,total/Math.max(1,maxRows-rows.size()));
        List<V> points=new ArrayList<>();Set<Integer> fixed=new HashSet<>();List<Integer> controlRows=new ArrayList<>();
        for(int r=0;r<rows.size()-1;r++){
            int divisions=Math.max(1,(int)Math.ceil(distances[r]/dy));
            controlRows.add(points.size()/cols);
            for(int k=0;k<divisions;k++){
                double t=k/(double)divisions;
                for(int c=0;c<cols;c++){
                    V a=sampled.get(r).get(c),b=sampled.get(r+1).get(c);
                    V p;
                    if(!smooth||k==0)p=a.add(b.sub(a).mul(t));
                    else{
                        V before=sampled.get(Math.max(0,r-1)).get(c),after=sampled.get(Math.min(rows.size()-1,r+2)).get(c);
                        p=hermite(a,b,b.sub(before).mul(.5),after.sub(a).mul(.5),t);
                    }
                    points.add(p);
                }
            }
        }
        controlRows.add(points.size()/cols);points.addAll(sampled.getLast());
        int count=points.size()/cols;
        for(int r=0;r<rows.size();r++)for(int c=0;c<cols;c++){
            if(exact(rows.get(r),ts.get(c))>=0)fixed.add(controlRows.get(r)*cols+c);
        }
        if(pinEdges){
            for(int x=0;x<cols;x++){fixed.add(x);fixed.add((count-1)*cols+x);}
            for(int y=0;y<count;y++){fixed.add(y*cols);fixed.add(y*cols+cols-1);}
        }
        List<int[]> faces=new ArrayList<>();
        for(int y=0;y<count-1;y++)for(int x=0;x<cols-1;x++){
            int a=y*cols+x,b=a+1,c=a+cols,d=c+1;
            faces.add(new int[]{a,b,c});faces.add(new int[]{b,d,c});
        }
        return new PolygonGeometry.Data(points,faces,fixed);
    }
    /** De Casteljau evaluation: all handles influence a curve, only its first/last handles are interpolated. */
    static V bezier(List<V> control,double t){
        if(control.isEmpty())throw new IllegalArgumentException("控制线为空。");
        if(t<=0)return control.getFirst();
        if(t>=1)return control.getLast();
        V[] values=control.toArray(V[]::new);
        for(int n=values.length-1;n>0;n--)
            for(int i=0;i<n;i++)values[i]=values[i].add(values[i+1].sub(values[i]).mul(t));
        return values[0];
    }
    static V bezierSurfacePoint(List<List<V>> lines,double across,double along){
        List<V> profile=new ArrayList<>(lines.size());
        for(List<V> line:lines)profile.add(bezier(line,along));
        return bezier(profile,across);
    }
    private static PolygonGeometry.Data bezierSurface(List<List<V>> lines,double spacing,boolean pinEdges){
        if(lines.size()<2||lines.size()>MAX_LINES||!(spacing>0))throw new IllegalArgumentException("需要至少两条有效控制线，且网格间距大于零。");
        List<V> all=new ArrayList<>();double width=0,depth=0;
        for(List<V> line:lines){
            if(line.size()<2)throw new IllegalArgumentException("每条线至少需要两个点。");
            all.addAll(line);width=Math.max(width,row(line).length);
        }
        ClothMesh.validateAnchors(all,4);
        // Estimate extent using corresponding samples, including unequal-length profiles.
        for(int r=1;r<lines.size();r++){
            double d=0;
            for(int k=0;k<=8;k++){
                double t=k/8.0;
                d=Math.max(d,bezier(lines.get(r),t).sub(bezier(lines.get(r-1),t)).length());
            }
            depth+=d;
        }
        int nu=Math.max(4,Math.min(64,(int)Math.ceil(depth/spacing)));
        int nv=Math.max(4,Math.min(64,(int)Math.ceil(width/spacing)));
        while((nu+1)*(nv+1)>3000){if(nu>=nv)nu--;else nv--;}
        int cols=nv+1,rows=nu+1;
        List<V> vertices=new ArrayList<>(cols*rows);
        List<int[]> faces=new ArrayList<>(nu*nv*2);
        Set<Integer> fixed=new HashSet<>();
        // Precompute each line's samples once. Bézier across profiles gives a continuous tensor surface.
        List<List<V>> profiles=new ArrayList<>(cols);
        for(int j=0;j<cols;j++){
            List<V> p=new ArrayList<>(lines.size());
            for(List<V> line:lines)p.add(bezier(line,j/(double)nv));
            profiles.add(p);
        }
        for(int i=0;i<rows;i++)for(int j=0;j<cols;j++){
            int index=vertices.size();vertices.add(bezier(profiles.get(j),i/(double)nu));
            if(pinEdges&&(i==0||i==nu||j==0||j==nv))fixed.add(index);
        }
        for(int i=0;i<nu;i++)for(int j=0;j<nv;j++){
            int a=i*cols+j,b=a+1,c=a+cols,d=c+1;
            faces.add(new int[]{a,b,c});faces.add(new int[]{b,d,c});
        }
        return new PolygonGeometry.Data(vertices,faces,fixed);
    }
    static List<V> guide(List<V> control,Mode mode){
        if(control.size()<2||mode==Mode.FLAT)return control;
        int segments=Math.max(16,Math.min(96,control.size()*12));
        List<V> out=new ArrayList<>(segments+1);
        Row profile=row(control);
        for(int i=0;i<=segments;i++){
            double t=i/(double)segments;
            out.add(mode==Mode.BEZIER?bezier(control,t):sample(profile,t,true));
        }
        return out;
    }
}
