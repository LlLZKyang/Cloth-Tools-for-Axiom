package dev.clothaxiom;

import net.minecraft.client.Minecraft;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import org.lwjgl.glfw.GLFW;

final class Platform {
    static boolean leftDown(Minecraft client){
        return GLFW.glfwGetMouseButton(client.getWindow().handle(),GLFW.GLFW_MOUSE_BUTTON_LEFT)==GLFW.GLFW_PRESS;
    }
    static net.minecraft.gizmos.Gizmos.TemporaryCollection frame(Minecraft client){
        return client.levelRenderer.collectPerFrameRenderThreadGizmos();
    }
    static Block[] coloredShapes(BlockState state){
        return null;
    }
}
