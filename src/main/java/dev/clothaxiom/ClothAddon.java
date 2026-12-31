package dev.clothaxiom;
import com.moulberry.axiomclientapi.service.*;
import net.fabricmc.api.ClientModInitializer;
import org.slf4j.LoggerFactory;
import java.util.ServiceLoader;

public final class ClothAddon implements ClientModInitializer {
    @Override public void onInitializeClient(){
        var registry=ServiceLoader.load(ToolRegistryService.class).findFirst();
        var tools=ServiceLoader.load(ToolService.class).findFirst();
        var regions=ServiceLoader.load(RegionProvider.class).findFirst();
        if(registry.isPresent()&&tools.isPresent()&&regions.isPresent()){
            ClothTool cloth=new ClothTool(tools.get(),regions.get());
            cloth.enableLineModeByDefault();
            // Prefer the native Tool route so Axiom routes LEFT_MOUSE directly to GizmoList.leftClick.
            try{
                com.moulberry.axiom.tools.ToolManager.addTool(new AxiomNativeTool(cloth));
                cloth.enableNativeControls();
                AxiomInputBridge.register(cloth,true);
                LoggerFactory.getLogger("cloth_tools_axiom").info("Registered native Axiom modelling tool");
            }catch(RuntimeException|LinkageError ex){
                registry.get().register(cloth);
                AxiomInputBridge.register(cloth,false);
                LoggerFactory.getLogger("cloth_tools_axiom").warn("Native Tool registration unavailable; using public CustomTool",ex);
            }
            LoggerFactory.getLogger("cloth_tools_axiom").info("Registered Cloth: Drape");
        } else LoggerFactory.getLogger("cloth_tools_axiom").warn("Axiom public tool services unavailable; Cloth tool was not registered.");
    }
}
