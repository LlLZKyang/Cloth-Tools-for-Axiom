package dev.clothaxiom;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import dev.clothaxiom.ClothMesh.V;
import dev.clothaxiom.Voxelizer.Cell;
import static dev.clothaxiom.SmoothBlocksTest.check;

final class BlockCollisionTest {
    // Run in the already bootstrapped Minecraft block-state test process.
    static void run(){
        BlockState air=Blocks.AIR.defaultBlockState();
        var blocks=List.of(Blocks.STONE,Blocks.STONE_SLAB,Blocks.STONE_STAIRS,Blocks.COBBLESTONE_WALL,Blocks.OAK_FENCE,Blocks.GLASS_PANE);
        for(var block:blocks){
            var collision=new BlockCollider(p->p.equals(BlockPos.ZERO)?block.defaultBlockState():air);
            V high=new V(.5,2,.5);
            check(collision.resolve(high,new V(.5,.78,.5)).y()>1,"top "+block);
            check(collision.resolve(high,new V(.5,-2,.5)).y()>1,"fast fall "+block);
            check(collision.resolve(new V(-1,.9,.5),new V(.2,.9,.5)).x()<0,"side "+block);
            check(collision.resolve(new V(.5,-1,.5),high).y()<0,"underside "+block);
        }
        var floor=new BlockCollider(p->p.getY()==0?blocks.get(Math.floorMod(p.getX(),blocks.size())).defaultBlockState():air);
        var mesh=new ClothMesh(new V(-3,3,0),new V(4,3,0),new V(0,0,1),4,1,false);
        mesh.clearPins();
        for(int i=0;i<100;i++)mesh.step(1./60,9.8,0,.97,.4,6,floor);
        for(V v:mesh.p)check(v.y()>1&&v.y()<1.1,"flat mixed floor "+v);
        var profiles=Voxelizer.profiles(mesh);
        var visible=floor.visible(profiles.keySet(),profiles,true);
        check(visible.size()==28&&visible.stream().allMatch(c->c.y()==1),"continuous preview");
        var strip=new BlockCollider(p->p.getY()==0&&p.getZ()==0?Blocks.STONE_SLAB.defaultBlockState():air);
        Set<Cell> sampled=new LinkedHashSet<>();
        for(int x=-5;x<6;x++)for(int z=-1;z<=1;z++)sampled.add(new Cell(x,0,z));
        var result=strip.visible(sampled,Map.of(),true);
        for(int x=-5;x<6;x++)check(result.contains(new Cell(x,1,0))&&!result.contains(new Cell(x,0,0)),"bridge step");
        check(strip.visible(sampled,Map.of(),false).size()==22,"disabled");
        Set<Cell> patch=new LinkedHashSet<>();
        for(int x=0;x<11;x++)for(int z=0;z<7;z++)patch.add(new Cell(x,0,z));
        var platform=new BlockCollider(p->p.getY()<=0?Blocks.STONE_SLAB.defaultBlockState():air);
        var covered=platform.visible(patch,Map.of(),true);
        check(covered.size()==77&&covered.stream().allMatch(c->c.y()==1),"fully obstructed patch");
        var stairs=new BlockCollider(p->p.getY()<=p.getZ()/2?Blocks.STONE_STAIRS.defaultBlockState():air);
        var draped=stairs.visible(patch,Map.of(),true);
        check(draped.size()==77&&draped.stream().allMatch(c->c.y()==1+c.z()/2),"multi-layer steps");
        var unavailable=new BlockCollider(p->p.getY()==0?Blocks.STONE.defaultBlockState():null);
        check(unavailable.visible(patch,Map.of(),true).isEmpty(),"unloaded cells");
        var coarse=new ClothMesh(new V(-1,1.081,-1),new V(2,1.081,-1),new V(0,0,1),3,3,false);
        coarse.clearPins();
        var post=new BlockCollider(p->p.equals(BlockPos.ZERO)?Blocks.STONE_SLAB.defaultBlockState():air);
        coarse.step(.025,9.8,0,.97,.4,6,post);
        check((coarse.p[1].y()+coarse.p[2].y())*.5>=1.079999,"interior edge caught post");
        System.out.println("PASS: 77/77 covered platform, stepped terrain, unloaded cells and coarse mesh edge");
        var water=new BlockCollider(p->Blocks.WATER.defaultBlockState());
        V inside=new V(.5,.5,.5);
        check(water.resolve(inside,inside).equals(inside),"fluid");
        System.out.println("PASS: full-cell collision, sides, fast movement, mixed floor, contact strip and air-only placement");
    }
}
