package dev.clothaxiom;

import java.util.*;
import dev.clothaxiom.ClothMesh.V;

/** Conservative triangle/box SAT with spatial subdivision; no fixed edge-length or triangle volume cap. */
public final class Voxelizer {
    public record Cell(int x,int y,int z){}
    private static final V[] AXIS={new V(1,0,0),new V(0,1,0),new V(0,0,1)};
    static final int CELL_BUDGET=150_000, TEST_BUDGET=1_800_000;
    private static final String LARGE="布面已保留，但超过本次方块预览预算；可分段生成较大的布面。";
    private static final class Budget{
        long visited;
        Map<Cell,Integer> profiles;
        void use(long n){visited+=n;if(visited>TEST_BUDGET)throw new IllegalStateException(LARGE);}
    }
    private record Projection(V axis,double lo,double hi,double ax,double ay,double az){}
    interface Surface {void triangles(ClothMesh.Triangle consumer);}
    public static Set<Cell> surface(ClothMesh mesh){return surface(mesh::triangles);}
    static Set<Cell> surface(Surface mesh){
        Set<Cell> cells=new LinkedHashSet<>();
        Budget budget=new Budget();
        mesh.triangles((a,b,c)->triangle(a,b,c,cells,budget));
        return cells;
    }
    // The low and high nibbles describe the bottom and top footprint.
    // Within each layer, bits are NW, NE, SW, SE. Merge all triangles,
    // including folds, before choosing a single state for a cell.
    static Map<Cell,Integer> profiles(ClothMesh mesh){return profiles(mesh::triangles);}
    static Map<Cell,Integer> profiles(Surface mesh){
        Budget budget=new Budget();
        budget.profiles=new LinkedHashMap<>();
        Set<Cell> cells=new HashSet<>();
        mesh.triangles((a,b,c)->triangle(a,b,c,cells,budget));
        budget.profiles.replaceAll((cell,bits)->{
            int profile=bits & 2047;
            if((profile&255)==0){
                if((bits&(1<<11))!=0)profile|=15;
                if((bits&(1<<12))!=0)profile|=240;
            }
            return profile;
        });
        return budget.profiles;
    }
    static final int WALL_X=256, WALL_Z=512, OTHER=1024;
    private static int profile(V a,List<Projection> axes,int x,int y,int z,int orientation){
        int mask=orientation;
        for(int i=0;i<8;i++){
            double cx=x+.25+.5*(i&1), cz=z+.25+.5*((i>>1)&1);
            double cy=y+.25+.5*(i>>2);
            // Inset horizontally to reject corner grazes. Overlap vertically
            // so a slope crossing mid-height can form a connected stair.
            if(intersects(a,axes,cx,cy,cz,.16,.28,.16))mask|=1<<i;
        }
        // Very thin intersections can miss all inset probes. Keep their
        // height as a fallback only, so they cannot distort a stronger hit.
        if(mask==orientation){
            if(intersects(a,axes,x+.5,y+.25,z+.5,.5,.25,.5))mask|=1<<11;
            if(intersects(a,axes,x+.5,y+.75,z+.5,.5,.25,.5))mask|=1<<12;
        }
        return mask;
    }
    private static void triangle(V a,V b,V c,Set<Cell> out,Budget budget){
        if(!finite(a)||!finite(b)||!finite(c))throw new IllegalStateException("布料顶点超出有效世界坐标。");
        int x0=floor(Math.min(a.x(),Math.min(b.x(),c.x()))-1e-6),x1=floor(Math.max(a.x(),Math.max(b.x(),c.x()))+1e-6);
        int y0=floor(Math.min(a.y(),Math.min(b.y(),c.y()))-1e-6),y1=floor(Math.max(a.y(),Math.max(b.y(),c.y()))+1e-6);
        int z0=floor(Math.min(a.z(),Math.min(b.z(),c.z()))-1e-6),z1=floor(Math.max(a.z(),Math.max(b.z(),c.z()))+1e-6);
        if(budget.profiles!=null){
            // Exclude cells touched only at a triangle's outer edge. A sheet
            // on an integer plane belongs to exactly one layer.
            x0=floor(Math.min(a.x(),Math.min(b.x(),c.x()))+1e-7);
            y0=floor(Math.min(a.y(),Math.min(b.y(),c.y()))+1e-7);
            z0=floor(Math.min(a.z(),Math.min(b.z(),c.z()))+1e-7);
            x1=Math.max(x0,floor(Math.max(a.x(),Math.max(b.x(),c.x()))-1e-7));
            y1=Math.max(y0,floor(Math.max(a.y(),Math.max(b.y(),c.y()))-1e-7));
            z1=Math.max(z0,floor(Math.max(a.z(),Math.max(b.z(),c.z()))-1e-7));
        }
        // Work relative to one triangle point for accuracy far from world origin.
        V e0=b.sub(a),e1=c.sub(b),e2=a.sub(c),relC=c.sub(a);
        ArrayList<Projection> axes=new ArrayList<>(13);
        for(V axis:AXIS)addAxis(axes,axis,e0,relC);
        V normal=e0.cross(e1);
        addAxis(axes,normal,e0,relC);
        int orientation=OTHER;
        if(budget.profiles!=null){
            double length=normal.length();
            if(length>1e-10 && Math.abs(normal.y())<.35*length)
                orientation=Math.abs(normal.x())>Math.abs(normal.z())?WALL_Z:WALL_X;
        }
        for(V e:new V[]{e0,e1,e2})for(V axis:AXIS)addAxis(axes,e.cross(axis),e0,relC);
        visit(a,axes,x0,x1,y0,y1,z0,z1,out,budget,orientation);
    }
    private static void addAxis(List<Projection> list,V source,V b,V c){
        double len=source.length();
        if(!Double.isFinite(len)||len<1e-10)return;
        V axis=source.mul(1/len);double pb=b.dot(axis),pc=c.dot(axis);
        list.add(new Projection(axis,Math.min(0,Math.min(pb,pc)),Math.max(0,Math.max(pb,pc)),Math.abs(axis.x()),Math.abs(axis.y()),Math.abs(axis.z())));
    }
    private static boolean intersects(V a,List<Projection> axes,double cx,double cy,double cz,double hx,double hy,double hz){
        double x=cx-a.x(),y=cy-a.y(),z=cz-a.z();
        for(Projection p:axes){
            double center=x*p.axis.x()+y*p.axis.y()+z*p.axis.z();
            double extent=hx*p.ax+hy*p.ay+hz*p.az;
            if(p.lo>center+extent+1e-7||p.hi<center-extent-1e-7)return false;
        }
        return true;
    }
    private static void visit(V a,List<Projection> axes,int x0,int x1,int y0,int y1,int z0,int z1,Set<Cell> out,Budget budget,int orientation){
        budget.use(1);
        int dx=x1-x0+1,dy=y1-y0+1,dz=z1-z0+1;
        if(!intersects(a,axes,x0+dx*.5,y0+dy*.5,z0+dz*.5,dx*.5,dy*.5,dz*.5))return;
        // Partition large bounding boxes before rasterizing. The coarse SAT rejects empty space,
        // including the vast majority of the enclosing volume of a sloped cloth triangle.
        if(dx>256||dy>256||dz>256||(long)dx*dy*dz>256){
            if(dx>=dy&&dx>=dz){int m=x0+(x1-x0)/2;visit(a,axes,x0,m,y0,y1,z0,z1,out,budget,orientation);visit(a,axes,m+1,x1,y0,y1,z0,z1,out,budget,orientation);}
            else if(dy>=dz){int m=y0+(y1-y0)/2;visit(a,axes,x0,x1,y0,m,z0,z1,out,budget,orientation);visit(a,axes,x0,x1,m+1,y1,z0,z1,out,budget,orientation);}
            else {int m=z0+(z1-z0)/2;visit(a,axes,x0,x1,y0,y1,z0,m,out,budget,orientation);visit(a,axes,x0,x1,y0,y1,m+1,z1,out,budget,orientation);}
            return;
        }
        budget.use((long)dx*dy*dz);
        for(int x=x0;x<=x1;x++)for(int y=y0;y<=y1;y++)for(int z=z0;z<=z1;z++){
            if(intersects(a,axes,x+.5,y+.5,z+.5,.5,.5,.5)){
                Cell cell=new Cell(x,y,z);
                if(budget.profiles!=null){
                    int bits=profile(a,axes,x,y,z,orientation);
                    budget.profiles.merge(cell,bits,(u,v)->u|v);
                }
                out.add(cell);
                if(out.size()>CELL_BUDGET)throw new IllegalStateException(LARGE);
            }
        }
    }
    private static boolean finite(V v){return Double.isFinite(v.x())&&Double.isFinite(v.y())&&Double.isFinite(v.z())&&Math.abs(v.x())<31_000_000&&Math.abs(v.z())<31_000_000&&Math.abs(v.y())<100_000;}
    private static int floor(double x){return (int)Math.floor(x);}
}
