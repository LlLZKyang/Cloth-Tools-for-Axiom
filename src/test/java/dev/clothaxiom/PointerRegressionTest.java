package dev.clothaxiom;

import com.moulberry.axiomclientapi.IAxiomWorldRenderContext;
import com.moulberry.axiomclientapi.service.ToolService;
import com.moulberry.axiomclientapi.service.RegionProvider;
import net.minecraft.world.phys.Vec3;
import java.lang.reflect.Proxy;
import java.lang.reflect.Field;
import java.util.concurrent.atomic.AtomicReference;

public final class PointerRegressionTest {
    private static void check(boolean condition, String message) {
        if(!condition)throw new AssertionError(message);
    }
    private static Object field(ClothTool tool, String name) throws Exception {
        Field field=ClothTool.class.getDeclaredField(name);field.setAccessible(true);return field.get(tool);
    }
    public static void main(String[] args) throws Exception {
        AtomicReference<Vec3> ray=new AtomicReference<>();
        AtomicReference<Vec3> camera=new AtomicReference<>(new Vec3(3,4,5));
        ToolService tools=(ToolService)Proxy.newProxyInstance(ToolService.class.getClassLoader(),new Class[]{ToolService.class},
            (p,m,a)->m.getName().equals("getLookDirection")?ray.get():m.getName().equals("isMouseDown")?false:null);
        RegionProvider regions=(RegionProvider)Proxy.newProxyInstance(RegionProvider.class.getClassLoader(),new Class[]{RegionProvider.class},(p,m,a)->null);
        IAxiomWorldRenderContext context=(IAxiomWorldRenderContext)Proxy.newProxyInstance(IAxiomWorldRenderContext.class.getClassLoader(),new Class[]{IAxiomWorldRenderContext.class},
            (p,m,a)->m.getName().equals("position")?camera.get():null);
        ClothTool tool=new ClothTool(tools,regions);
        // Reproduce the user's crash: select the tool over the GUI, while getLookDirection() yields null.
        tool.render(context);
        check(field(tool,"direction")==null,"Missing direction should remain null");
        ray.set(new Vec3(2,0,0));tool.render(context);
        check(new ClothMesh.V(1,0,0).equals(field(tool,"direction")),"Valid ray should normalize");
        ray.set(null);tool.render(context);
        check(field(tool,"direction")==null,"Stale ray must be cleared when hovering GUI");
        ray.set(new Vec3(0,0,0));tool.render(context);
        check(field(tool,"direction")==null,"Zero ray should be ignored");
        ray.set(new Vec3(Double.NaN,0,0));tool.render(context);
        check(field(tool,"direction")==null,"Nonfinite ray should be ignored");
        camera.set(null);ray.set(new Vec3(1,0,0));tool.render(context);
        check(field(tool,"origin")==null&&field(tool,"direction")==null,"Missing camera should clear ray");
        tool.render(null);
        check(field(tool,"origin")==null&&field(tool,"direction")==null,"Missing context should clear ray");
        System.out.println("PASS: Axiom tool selection / null ray, valid ray, GUI hover, zero / NaN ray, missing camera / context");
    }
}
