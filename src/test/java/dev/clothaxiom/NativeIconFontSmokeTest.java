package dev.clothaxiom;
import imgui.moulberry92.ImGui;
import imgui.moulberry92.ImFontConfig;
public final class NativeIconFontSmokeTest {
    public static void main(String[] args)throws Exception{
        // Native ImGui atlas test without a Minecraft window or graphics device.
        ImGui.createContext();
        try{
            var atlas=ImGui.getIO().getFonts();
            String label=LoftGeometry.Mode.CATMULL_ROM.label;
            if(!label.equals("Catmull-Rom 卡特莫尔曲面"))throw new AssertionError(label);
            short[] ranges=atlas.getGlyphRangesChineseSimplifiedCommon();
            boolean supported=false;
            for(int i=0;i+1<ranges.length&&ranges[i]!=0;i+=2){
                if(Short.toUnsignedInt(ranges[i])<='莫'&&'莫'<=Short.toUnsignedInt(ranges[i+1]))supported=true;
            }
            if(!supported)throw new AssertionError("Missing 莫 in ImGui simplified Chinese range");
            System.out.println("PASS: Catmull-Rom label and simplified Chinese range for 莫");
            var config=new ImFontConfig();
            config.setSizePixels(32);
            var base=atlas.addFontDefault(config);
            config.destroy();
            if(!ToolbarIcon.merge(atlas,base))throw new AssertionError("Failed to merge glyph");
            if(!atlas.build())throw new AssertionError("Atlas build failed");
            float width=base.calcTextSizeAX(32,10000,0,String.valueOf(ToolbarIcon.CODEPOINT));
            float plain=base.calcTextSizeAX(32,10000,0,"A");
            if(!Float.isFinite(width)||Math.abs(width-32)>4||plain<4)throw new AssertionError("unexpected glyph advance "+width+" native character "+plain);
            System.out.println("PASS: native ImGui font atlas merged and baked new cloth icon, advance="+width+", ordinary glyph="+plain);
        }finally{
            ImGui.destroyContext();
        }
    }
}
