package dev.clothaxiom;

import java.util.*;
import dev.clothaxiom.ClothMesh.V;
import com.moulberry.axiom.UserAction;
import static dev.clothaxiom.CurveLinesTest.*;

public final class PlacementUndoTest {
    public static void main(String[] args)throws Exception{
        ClothTool tool=new ClothTool(null,null);
        tool.enableNativeControls();
        var adapter=new AxiomNativeTool(tool);
        var add=ClothTool.class.getDeclaredMethod("addAnchor",V.class);
        var row=ClothTool.class.getDeclaredMethod("addRow");
        var start=ClothTool.class.getDeclaredMethod("startSimulation");
        for(var m:List.of(add,row,start))m.setAccessible(true);
        for(var point:line(0,12))add.invoke(tool,point);
        row.invoke(tool);
        for(var point:line(6,16))add.invoke(tool,point);
        tool.chooseSurfaceMode(LoftGeometry.Mode.BEZIER);
        field("walls").set(tool,false);
        var before=Voxelizer.profiles((ClothMesh)field("mesh").get(tool));
        String[] axes={"windX","windY","windZ"};
        for(int i=0;i<3;i++)((float[])field(axes[i]).get(tool))[0]=i*5-3;
        var undo=tool.placementUndo(before.size());
        tool.reset();
        for(String axis:axes)((float[])field(axis).get(tool))[0]=0;
        check(adapter.callAction(UserAction.UNDO,null)==UserAction.ActionResult.NOT_HANDLED,"let Axiom undo placement");
        field("walls").set(tool,true);
        undo.perform();
        for(int i=0;i<3;i++)check(((float[])field(axes[i]).get(tool))[0]==i*5-3,"restore "+axes[i]);
        check(field("rowStarts").get(tool).equals(List.of(0,3))&&field("activeLine").getInt(tool)==1,"lines");
        check(field("selectedControl").getInt(tool)==5&&field("nativeNeedsSync").getBoolean(tool),"handles");
        check(!field("walls").getBoolean(tool)&&field("dirty").getBoolean(tool),"settings and preview");
        var mesh=(ClothMesh)field("mesh").get(tool);
        check(before.equals(Voxelizer.profiles(mesh)),"same editable surface");
        check(tool.selectLine(0)&&tool.deleteSelectedPoint(),"edit restored line");
        undo.perform();
        check(((List<?>)field("anchors").get(tool)).size()==5,"protect new edit");
        tool.reset();undo.perform();
        start.invoke(tool);
        mesh=(ClothMesh)field("mesh").get(tool);
        mesh.pin(0,true);
        for(int i=0;i<12;i++)mesh.step(1./60,9.8,1,.97,.4,6,null);
        var frame=mesh.p.clone();
        var simulation=tool.placementUndo(10);
        tool.reset();
        simulation.perform();
        var restored=(ClothMesh)field("mesh").get(tool);
        check(Arrays.equals(frame,restored.p)&&restored.isPinned(0),"simulation and pin");
        check(field("paused").getBoolean(tool)&&field("simulationStarted").getBoolean(tool),"paused");
        check(tool.callDelete()&&!field("simulationStarted").getBoolean(tool),"return to point editing");
        System.out.println("PASS: Axiom undo dispatch, editable lines, settings, geometry, paused simulation and pins");
    }
}
