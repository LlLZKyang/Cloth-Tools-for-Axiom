package dev.clothaxiom;

import com.moulberry.axiom.tools.modelling.GizmoList;
import com.moulberry.axiom.gizmo.Gizmo;
import com.moulberry.axiom.render.AxiomWorldRenderContext;
import dev.clothaxiom.ClothMesh.V;
import net.minecraft.world.phys.Vec3;
import java.util.List;

/** One real Axiom modelling GizmoList for all control points, independent from the cloth solver. */
final class AxiomNativeControls {
    private final GizmoList list=new GizmoList();
    private static Vec3 vec(V p){return new Vec3(p.x(),p.y(),p.z());}
    private static V v(Vec3 p){return new V(p.x(),p.y(),p.z());}
    void initialize(List<V> points,int selected){
        list.clear();
        for(V point:points){
            list.addGizmo(vec(point));
            Gizmo g=list.getGizmos().getLast();
            g.enableRotation=false;
            g.enableScale=false;
            g.enableAxes=true;
            g.translationSnapping=1;
            // Reduce native minimum visual scale; keep Axiom's own center/arrow shapes.
            g.minVisualScale=Math.min(g.minVisualScale,5f);
        }
        if(selected>=0&&selected<list.size())list.setActiveGizmo(selected);
        else list.deselectActiveGizmo();
    }
    int active(){return list.hasActiveGizmo()?list.getActiveGizmoIndex():-1;}
    int size(){return list.size();}
    boolean click(){return list.leftClick();}
    boolean grabbed(){return list.hasGrabbedGizmo();}
    boolean update(AxiomWorldRenderContext context){return list.updateGizmos(context);}
    void render(AxiomWorldRenderContext context){list.renderGizmos(context);}
    V position(int index){return v(list.getGizmos().get(index).getTargetVec());}
    void restore(int index,V position){list.getGizmos().get(index).moveToVecInstantly(vec(position));}
    void select(int index){if(index>=0&&index<list.size())list.setActiveGizmo(index);}
    void reset(){list.clear();}
}
