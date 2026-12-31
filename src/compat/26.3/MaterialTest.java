package dev.clothaxiom;

import net.minecraft.world.level.block.Blocks;
import static dev.clothaxiom.SmoothBlocksTest.*;

final class MaterialTest {
    static void run(){
        for(var color:net.minecraft.world.item.DyeColor.values()){
            var wool=new SmoothBlocks(Blocks.WOOL.pick(color).defaultBlockState(),true,true,true);
            check(sample(wool,.2,.2).is(Blocks.WOOL_SLAB.pick(color)),"wool "+color);
            var concrete=new SmoothBlocks(Blocks.CONCRETE.pick(color).defaultBlockState(),true,true,true);
            check(sample(concrete,.25,.75).is(Blocks.CONCRETE_STAIRS.pick(color)),"concrete "+color);
        }
    }
}
