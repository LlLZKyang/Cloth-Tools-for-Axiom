package dev.clothaxiom;

import java.util.List;
import dev.clothaxiom.ClothMesh.V;
import com.moulberry.axiom.UserAction;
import static dev.clothaxiom.CurveLinesTest.*;

public class AirPointTest {
    @SuppressWarnings("unchecked")
    public static void main(String[] args)throws Exception{
        var tool=new ClothTool(null,null);
        tool.enableNativeControls();
        var adapter=new AxiomNativeTool(tool);
        check(adapter.callAction(UserAction.EXTRUDE,null)==UserAction.ActionResult.NOT_HANDLED,"no viewport");
        var points=(List<V>)field("anchors").get(tool);
        V eye=new V(0,100,0),forward=new V(0,0,1);
        check(!tool.appendAirPoint(eye,forward,null)&&!tool.appendAirPoint(eye,forward,eye),"invalid ray");
        check(tool.appendAirPoint(eye,forward,forward)&&points.getFirst().equals(new V(0,100,8)),"first air point");
        tool.appendAirPoint(eye,forward,new V(1,0,2));
        check(points.getLast().sub(new V(4,100,8)).length()<1e-7,"screen plane");
        tool.appendAirPoint(eye,forward,new V(1,0,2));
        check(points.size()==2,"duplicate");
        var row=ClothTool.class.getDeclaredMethod("addRow");row.setAccessible(true);row.invoke(tool);
        eye=new V(0,100,-200);
        tool.appendAirPoint(eye,forward,new V(0,4,208));
        tool.appendAirPoint(eye,forward,new V(4,4,208));
        check(points.getLast().sub(new V(4,104,8)).length()<1e-6&&field("mesh").get(tool)!=null,"empty line inherits depth");
        tool.selectLine(0);
        tool.appendAirPoint(eye,forward,new V(80,0,208));
        check(points.get(2).x()>79&&field("selectedControl").getInt(tool)==2&&field("rowStarts").get(tool).equals(List.of(0,3)),"old line");
        var controls=new AxiomNativeControls();controls.initialize(points,2);
        check(controls.active()==2&&controls.size()==5,"native gizmos");
        check(tool.callDelete()&&points.size()==4,"undo air point");
        for(String mode:List.of("simulationStarted","pinMode")){
            field(mode).setBoolean(tool,true);
            check(!tool.appendAirPoint(eye,forward,forward),mode);
            field(mode).setBoolean(tool,false);
        }
        tool.enterSculpt();
        check(!tool.appendAirPoint(eye,forward,forward)&&points.size()==4,"sculpt");
        System.out.println("PASS: EXTRUDE viewport guard, cursor projection, long range, line insertion, native handles, undo and mode guards");
    }
}
