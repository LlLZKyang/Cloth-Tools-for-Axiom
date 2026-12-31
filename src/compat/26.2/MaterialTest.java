package dev.clothaxiom;

import net.minecraft.world.level.block.Blocks;
import static dev.clothaxiom.SmoothBlocksTest.*;

final class MaterialTest {
    static void run(){
        for(var block:new net.minecraft.world.level.block.Block[]{Blocks.WOOL.pick(net.minecraft.world.item.DyeColor.WHITE),Blocks.CONCRETE.pick(net.minecraft.world.item.DyeColor.RED)}){
            var palette=new SmoothBlocks(block.defaultBlockState(),true,true,true);
            check(sample(palette,.2,.2).is(block),"missing slab fallback");
            check(sample(palette,.25,.75).is(block),"missing stairs fallback");
        }
    }
}
