package dev.clothaxiom;

import imgui.moulberry92.ImGui;
import imgui.moulberry92.ImDrawList;

/** Original cloth wireframe rendered inside the supported CustomTool options panel. */
final class ClothPanelIcon {
    private static final int BLUE=0xFF664421,WHITE=0xFFFFFFFF; // ImGui ABGR
    static void draw(){
        float size=Math.max(28,ImGui.getTextLineHeight()*1.6f);
        float x=ImGui.getCursorScreenPosX(),y=ImGui.getCursorScreenPosY(),s=size/128f;
        ImDrawList dl=ImGui.getWindowDrawList();
        dl.addRectFilled(x,y,x+size,y+size,BLUE);
        for(int row=0;row<4;row++){
            float offset=row*18f;
            bezier(dl,x,y,s,19,37+offset,36,15+offset,50,21+offset,65,34+offset);
            bezier(dl,x,y,s,65,34+offset,82,49+offset,96,48+offset,109-row*2,33+offset);
        }
        for(int col=0;col<5;col++){
            float px=19+22.5f*col;
            float top=switch(col){case 0->37;case 1->23;case 2->34;case 3->42;default->33;};
            bezier(dl,x,y,s,px,top,px-7,top+18,px-5,top+36,px-(col==4?6:0),top+54);
        }
        ImGui.dummy(size,size);
    }
    private static void bezier(ImDrawList dl,float x,float y,float s,float ax,float ay,float bx,float by,float cx,float cy,float dx,float dy){
        dl.addBezierCubic(x+ax*s,y+ay*s,x+bx*s,y+by*s,x+cx*s,y+cy*s,x+dx*s,y+dy*s,WHITE,Math.max(1,5.6f*s));
    }
}
