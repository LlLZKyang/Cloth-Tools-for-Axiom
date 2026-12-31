package dev.clothaxiom;

import java.util.*;
import net.minecraft.core.Direction;
import net.minecraft.data.BlockFamilies;
import net.minecraft.data.BlockFamily;
import net.minecraft.data.BlockFamily.Variant;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;
import dev.clothaxiom.Voxelizer.Cell;

/** Pick the smallest same-family shape that covers the sampled surface. */
final class SmoothBlocks {
    private static final Direction[] SIDES={Direction.EAST,Direction.WEST,Direction.SOUTH,Direction.NORTH};
    private static final int[] FOOTPRINT={10,5,12,3};
    private final BlockState original;
    private final Block slab,stairs,wall;

    SmoothBlocks(BlockState state,boolean slabs,boolean steps,boolean walls){
        original=state;
        // The colored collections are keyed by dye rather than a name suffix.
        for(var color:net.minecraft.world.item.DyeColor.values()){
            boolean wool=state.is(Blocks.WOOL.pick(color));
            if(wool || state.is(Blocks.CONCRETE.pick(color))){
                slab=slabs?(wool?Blocks.WOOL_SLAB:Blocks.CONCRETE_SLAB).pick(color):null;
                stairs=steps?(wool?Blocks.WOOL_STAIRS:Blocks.CONCRETE_STAIRS).pick(color):null;
                wall=null;
                return;
            }
        }
        BlockFamily family=BlockFamilies.getAllFamilies()
            .filter(f->f.getBaseBlock()==state.getBlock()).findFirst().orElse(null);
        slab=slabs && family!=null?family.get(Variant.SLAB):null;
        stairs=steps && family!=null?family.get(Variant.STAIRS):null;
        wall=walls && family!=null?family.get(Variant.WALL):null;
    }

    BlockState resolve(Cell cell,int profile,Set<Cell> cells){
        int axis=profile & ~255;
        if(axis==Voxelizer.WALL_X || axis==Voxelizer.WALL_Z){
            if(!(wall instanceof WallBlock))return original;
            BlockState result=wall.defaultBlockState();
            int connections=0;
            for(Direction side:SIDES){
                Cell adjacent=new Cell(cell.x()+side.getStepX(),cell.y(),cell.z()+side.getStepZ());
                if(!cells.contains(adjacent))continue;
                connections++;
                result=result.setValue(WallBlock.PROPERTY_BY_DIRECTION.get(side),WallSide.TALL);
            }
            return connections==0?original:result.setValue(WallBlock.UP,connections!=2 ||
                result.getValue(WallBlock.EAST)!=result.getValue(WallBlock.WEST));
        }
        int lo=profile&15,hi=(profile>>4)&15;
        if((lo|hi)==0)return original;
        if((lo==0 || hi==0) && slab instanceof SlabBlock)
            return slab.defaultBlockState().setValue(SlabBlock.TYPE,lo==0?SlabType.TOP:SlabType.BOTTOM);
        if(lo!=0 && hi!=0 && stairs instanceof StairBlock){
            // For an exact diagonal either half fits. Prefer the upright step.
            boolean top=Integer.bitCount(hi)>Integer.bitCount(lo);
            int narrow=top?lo:hi;
            for(int i=0;i<4;i++){
                if(narrow==FOOTPRINT[i])
                    return stairs.defaultBlockState().setValue(StairBlock.HALF,top?Half.TOP:Half.BOTTOM)
                        .setValue(StairBlock.FACING,SIDES[i]);
            }
        }
        return original;
    }
}
