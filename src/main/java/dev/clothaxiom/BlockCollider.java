package dev.clothaxiom;

import dev.clothaxiom.ClothMesh.V;
import dev.clothaxiom.Voxelizer.Cell;
import java.util.*;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Collision and placement agree on the full cell occupied by a building block. */
final class BlockCollider implements ClothMesh.Collider {
    private static final double MARGIN=.08;
    private final Function<BlockPos,BlockState> lookup;
    private final Map<BlockPos,BlockState> cache=new HashMap<>();
    BlockCollider(Level level){
        this(p->level.isOutsideBuildHeight(p)||!level.hasChunkAt(p)?null:level.getBlockState(p));
    }
    BlockCollider(Function<BlockPos,BlockState> lookup){this.lookup=lookup;}
    private static boolean obstacle(BlockState state){
        return state!=null&&!state.isAir()&&!(state.getBlock() instanceof LiquidBlock);
    }
    private boolean solid(int x,int y,int z){
        return obstacle(cache.computeIfAbsent(new BlockPos(x,y,z),lookup));
    }
    @Override public V resolve(V before,V point){
        V delta=point.sub(before);
        double span=Math.max(Math.abs(delta.x()),Math.max(Math.abs(delta.y()),Math.abs(delta.z())));
        if(span<=.45)return project(before,point);
        // Substep fast movement. Stop at first contact instead of stepping through
        // a thin obstacle. Bound work on extreme solver corrections.
        int steps=(int)Math.ceil(span/.45);
        V start=before;
        for(int i=1;i<=Math.min(steps,128);i++){
            V target=before.add(delta.mul(i/(double)steps));
            V hit=project(start,target);
            if(hit!=target)return hit;
            start=target;
        }
        return start;
    }
    private V project(V before,V point){
        double x=point.x(),y=point.y(),z=point.z();
        int x0=(int)Math.floor(x-MARGIN),x1=(int)Math.floor(x+MARGIN);
        int y0=(int)Math.floor(y-MARGIN),y1=(int)Math.floor(y+MARGIN);
        int z0=(int)Math.floor(z-MARGIN),z1=(int)Math.floor(z+MARGIN);
        boolean changed=false;
        for(int bx=x0;bx<=x1;bx++)for(int by=y0;by<=y1;by++)for(int bz=z0;bz<=z1;bz++){
            double lx=bx-MARGIN,hx=bx+1+MARGIN,ly=by-MARGIN,hy=by+1+MARGIN,lz=bz-MARGIN,hz=bz+1+MARGIN;
            if(x<=lx||x>=hx||y<=ly||y>=hy||z<=lz||z>=hz||!solid(bx,by,bz))continue;
            // Prefer the entry face. Internal seams cannot eject a vertex.
            double[] distances={hy-y,y-ly,x-lx,hx-x,z-lz,hz-z};
            boolean[] crossed={before.y()>=hy,before.y()<=ly,before.x()<=lx,before.x()>=hx,before.z()<=lz,before.z()>=hz};
            int side=-1;
            double best=Double.MAX_VALUE;
            for(int i=0;i<6;i++){
                double score=distances[i]+(crossed[i]?0:2);
                int[] d=DIR[i];
                if(score<best&&!solid(bx+d[0],by+d[1],bz+d[2])){side=i;best=score;}
            }
            if(side<0)continue;
            changed=true;
            switch(side){case 0->y=hy;case 1->y=ly;case 2->x=lx;case 3->x=hx;case 4->z=lz;case 5->z=hz;}
        }
        return changed?new V(x,y,z):point;
    }
    private static final int[][] DIR={{0,1,0},{0,-1,0},{-1,0,0},{1,0,0},{0,0,-1},{0,0,1}};
    private static Cell offset(Cell c,int i){
        int[] d=DIR[i];
        return new Cell(c.x()+d[0],c.y()+d[1],c.z()+d[2]);
    }
    private BlockState state(Cell c){return lookup.apply(new BlockPos(c.x(),c.y(),c.z()));}

    @Override public boolean sampleFaces(){return true;}

    // A contact patch can be wholly inside the terrain. Search independently
    // of already-visible cells, which may be absent throughout the patch.
    private Cell exposed(Cell c,int direction){
        for(int depth=1;depth<=8;depth++){
            c=offset(c,direction);
            BlockState block=state(c);
            if(block==null)return null;
            if(block.isAir())return c;
            if(!obstacle(block))return null;
        }
        return null;
    }
    private static int support(Cell c,int axis,Set<Cell> air){
        if(c==null)return -1;
        if(air.contains(c))return 8;
        int count=0;
        for(int j=0;j<6;j++)if(j/2!=axis/2&&air.contains(offset(c,j)))count++;
        return count;
    }
    Set<Cell> visible(Set<Cell> sampled,Map<Cell,Integer> profiles,boolean collide){
        Set<Cell> air=new LinkedHashSet<>();
        List<Cell> blocked=new ArrayList<>();
        for(Cell c:sampled){
            BlockState block=state(c);
            if(block!=null&&block.isAir())air.add(c);
            else if(collide&&obstacle(block))blocked.add(c);
        }
        Set<Cell> contacts=new LinkedHashSet<>();
        for(Cell c:blocked){
            int orientation=profiles.getOrDefault(c,0)&~255;
            int axis=orientation==Voxelizer.WALL_X?4:orientation==Voxelizer.WALL_Z?2:0;
            Cell target;
            if(axis==0){
                // Gravity drapes cloth above the column. Never redirect it
                // through a floor to a cavity below.
                target=exposed(c,0);
                if(target==null&&support(offset(c,1),0,air)>0)target=exposed(c,1);
            }else{
                Cell a=exposed(c,axis),b=exposed(c,axis+1);
                int sa=support(a,axis,air),sb=support(b,axis,air);
                if(sa==sb&&a!=null&&b!=null){
                    int da=Math.abs(a.x()-c.x())+Math.abs(a.z()-c.z());
                    int db=Math.abs(b.x()-c.x())+Math.abs(b.z()-c.z());
                    target=da<=db?a:b;
                }else target=sa>=sb?a:b;
                if(target==null)target=exposed(c,0);
            }
            if(target!=null)contacts.add(target);
        }
        air.addAll(contacts);
        return air;
    }
}
