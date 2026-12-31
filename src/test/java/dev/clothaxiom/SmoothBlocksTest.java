package dev.clothaxiom;

import java.util.*;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;
import dev.clothaxiom.ClothMesh.V;
import dev.clothaxiom.Voxelizer.Cell;

public class SmoothBlocksTest {
    static void check(boolean pass,String name){if(!pass)throw new AssertionError(name);}
    static final Cell C=new Cell(0,0,0);
    static ClothMesh plane(double left,double right){
        return new ClothMesh(new V(0,left,0),new V(1,right,0),new V(0,0,1),1,1,false);
    }
    static BlockState sample(SmoothBlocks palette,double left,double right){
        var map=Voxelizer.profiles(plane(left,right));
        return palette.resolve(C,map.get(C),map.keySet());
    }
    public static void main(String[] args){
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        BlockCollisionTest.run();
        var stone=Blocks.COBBLESTONE.defaultBlockState();
        var palette=new SmoothBlocks(stone,true,true,true);
        check(sample(palette,.2,.2).getValue(SlabBlock.TYPE)==SlabType.BOTTOM,"bottom slab");
        check(sample(palette,.8,.8).getValue(SlabBlock.TYPE)==SlabType.TOP,"top slab");
        check(sample(palette,.5,.5)==stone,"middle full");
        var east=sample(palette,.25,.75);
        check(east.is(Blocks.COBBLESTONE_STAIRS)&&east.getValue(StairBlock.FACING)==Direction.EAST,"east "+east);
        check(sample(palette,.75,.25).getValue(StairBlock.FACING)==Direction.WEST,"west");
        check(sample(palette,.38,.88).getValue(StairBlock.HALF)==Half.TOP,"upside down");
        var edge=plane(.2,.2);
        for(int i=0;i<edge.p.length;i++){
            V v=edge.p[i];
            edge.p[i]=new V(v.x()*.04,v.y(),v.z());
        }
        var strip=Voxelizer.profiles(edge);
        check(palette.resolve(C,strip.get(C),strip.keySet()).is(Blocks.COBBLESTONE_SLAB),"thin edge");
        var vertical=plane(.2,.2);
        for(int i=0;i<vertical.p.length;i++){
            V v=vertical.p[i];
            vertical.p[i]=new V(3*v.x()-1,v.z(),.5);
        }
        var map=Voxelizer.profiles(vertical);
        var wall=palette.resolve(C,map.get(C),map.keySet());
        check(wall.is(Blocks.COBBLESTONE_WALL)&&wall.getValue(WallBlock.EAST)==WallSide.TALL
             &&wall.getValue(WallBlock.WEST)==WallSide.TALL&&!wall.getValue(WallBlock.UP),"wall "+wall);
        check(palette.resolve(C,map.get(C),Set.of(C))==stone,"isolated wall");
        check(sample(new SmoothBlocks(stone,false,false,false),.2,.2)==stone,"disabled");
        for(var color:net.minecraft.world.item.DyeColor.values()){
            var wool=new SmoothBlocks(Blocks.WOOL.pick(color).defaultBlockState(),true,true,true);
            check(sample(wool,.2,.2).is(Blocks.WOOL_SLAB.pick(color)),"wool "+color);
            var concrete=new SmoothBlocks(Blocks.CONCRETE.pick(color).defaultBlockState(),true,true,true);
            check(sample(concrete,.25,.75).is(Blocks.CONCRETE_STAIRS.pick(color)),"concrete "+color);
        }
        var glass=Blocks.GLASS.defaultBlockState();
        check(sample(new SmoothBlocks(glass,true,true,true),.2,.2)==glass,"unsupported");
        check(Voxelizer.profiles(plane(0,0)).keySet().equals(Set.of(C)),"grid plane");
        System.out.println("PASS: Minecraft slab halves, stairs, walls, material fallback, grid boundary");
    }
}
