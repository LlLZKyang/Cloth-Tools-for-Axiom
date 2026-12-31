package dev.clothaxiom;

import dev.clothaxiom.ClothMesh.V;
import imgui.moulberry92.ImGui;
import imgui.moulberry92.flag.ImGuiKey;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.phys.Vec3;

final class SculptView {
    private static final String[] names={"褶皱","聚拢","拖拽","平滑"};
    private final float[] radius={5},power={.6f},height={2},width={3},falloff={.65f};
    boolean blocks,ctrl,shift,adjust,down,pressed;
    private float mouseX;
    void options(Sculpt s){
        ctrl=ImGui.getIO().getKeyCtrl();
        shift=ImGui.getIO().getKeyShift();
        boolean f=ImGui.isKeyDown(ImGuiKey.F);
        float x=ImGui.getMousePosX();
        if(f&&adjust){
            float dx=x-mouseX;
            if(shift)power[0]=Math.clamp(power[0]+dx*.004f,.01f,1f);
            else radius[0]=Math.clamp(radius[0]+dx*.06f,1f,32f);
        }
        mouseX=x;adjust=f;
        for(int i=0;i<4;i++){
            if(i%2==1)ImGui.sameLine();
            if(ImGui.radioButton(names[i],s.brush.ordinal()==i))s.brush=Sculpt.Brush.values()[i];
        }
        ImGui.sliderFloat("半径（格）",radius,1,32);
        ImGui.sliderFloat("笔刷强度",power,.01f,1);
        if(s.brush==Sculpt.Brush.FOLD){
            ImGui.sliderFloat("褶皱高度",height,.25f,10);
            ImGui.sliderFloat("褶皱宽度",width,.5f,16);
        }
        ImGui.sliderFloat("边缘柔和",falloff,0,1);
        s.radius=radius[0];s.strength=power[0];s.height=height[0];s.width=width[0];s.softness=falloff[0];
        if(ImGui.checkbox("保持边界",s.boundary))s.boundary=!s.boundary;
        if(ImGui.checkbox("自动局部细分",s.subdivide))s.subdivide=!s.subdivide;
        if(ImGui.checkbox("查看方块轮廓",blocks))blocks=!blocks;
        ImGui.textWrapped("左键绘制，Ctrl 反向，Shift 平滑。按住 F 横移调半径，Shift+F 调强度。");
        if(s.limited)ImGui.textWrapped("已达到细分预算，后续笔画使用现有网格。");
    }
    void draw(Sculpt.Sheet sheet,Sculpt.Hit hit,V eye,double radius){
        if(!blocks){
            V[] points=sheet.p();
            Vec3[] vertices=new Vec3[points.length];
            for(int i=0;i<points.length;i++)vertices[i]=GizmoRenderer.pos(points[i]);
            Gizmos.addGizmo((out,time)->{
                V light=new V(-.45,.8,.4).unit();
                for(int[] t:sheet.faces()){
                    int i=t[0],j=t[1],k=t[2];
                    V normal=points[j].sub(points[i]).cross(points[k].sub(points[i])).unit();
                    if(normal.dot(eye.sub(points[i]))<0){int tmp=j;j=k;k=tmp;normal=normal.mul(-1);}
                    int l=(int)(110+85*normal.dot(light));
                    int color=0xff000000 | l<<16 | (l+38)<<8 | (l+59);
                    out.addTriangleFan(new Vec3[]{vertices[i],vertices[j],vertices[k]},color);
                }
            });
        }
        if(hit==null)return;
        V n=hit.normal(),u=n.cross(Math.abs(n.y())<.9?new V(0,1,0):new V(1,0,0)).unit();
        V v=n.cross(u),center=hit.point().add(n.mul(.035));
        V prev=center.add(u.mul(radius));
        for(int i=1;i<=48;i++){
            double a=i*Math.PI/24;
            V next=center.add(u.mul(radius*Math.cos(a))).add(v.mul(radius*Math.sin(a)));
            Gizmos.line(GizmoRenderer.pos(prev),GizmoRenderer.pos(next),shift?0xff65ffdc:ctrl?0xffff8970:0xffffdf57,2f).setAlwaysOnTop();
            prev=next;
        }
        Gizmos.point(GizmoRenderer.pos(center),0xffffffff,5f).setAlwaysOnTop();
    }
}
