package dev.clothaxiom;

import net.minecraft.client.Minecraft;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import org.lwjgl.sdl.SDLMouse;

final class Platform {
    static boolean leftDown(Minecraft client){
        return (SDLMouse.SDL_GetMouseState(null,null)&SDLMouse.SDL_BUTTON_LMASK)!=0;
    }
    static net.minecraft.gizmos.Gizmos.TemporaryCollection frame(Minecraft client){
        return client.levelRenderer.collectPerFrameRenderThreadGizmos();
    }
    static Block[] coloredShapes(BlockState state){
        // The colored collections are keyed by dye rather than a name suffix.
        for(var color:net.minecraft.world.item.DyeColor.values()){
            boolean wool=state.is(Blocks.WOOL.pick(color));
            if(wool || state.is(Blocks.CONCRETE.pick(color))){
                return new Block[]{(wool?Blocks.WOOL_SLAB:Blocks.CONCRETE_SLAB).pick(color),(wool?Blocks.WOOL_STAIRS:Blocks.CONCRETE_STAIRS).pick(color)};
            }
        }
        return null;
    }
}
