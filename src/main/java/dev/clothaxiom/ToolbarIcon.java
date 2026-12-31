package dev.clothaxiom;

import com.moulberry.axiom.editor.EditorUI;
import imgui.moulberry92.ImFont;
import imgui.moulberry92.ImFontAtlas;
import imgui.moulberry92.ImFontConfig;
import java.io.IOException;
import org.slf4j.LoggerFactory;

/** Optional per-version toolbar integration; the public custom-tool registration remains unchanged. */
public final class ToolbarIcon {
    public static final char CODEPOINT='\uF8E7';
    public static final String TOOL_NAME="多点建面（布料模拟）";
    private static final String RESOURCE="/assets/cloth_tools_axiom/cloth_icons.ttf";
    private static final short[] GLYPHS={(short)CODEPOINT,(short)CODEPOINT,0};
    private static boolean loaded;
    private ToolbarIcon(){}

    public static void invalidate(){loaded=false;}

    public static void mergeIntoNativeIconFont(){
        ImFont font=EditorUI.icons;
        if(loaded||font==null)return;
        try{
            var io=EditorUI.getIO();
            if(io==null)return;
            var atlas=io.getFonts();
            if(atlas==null)return;
            loaded=merge(atlas,font);
            if(loaded)LoggerFactory.getLogger("cloth_tools_axiom").info("Cloth toolbar glyph loaded (U+F8E7).");
        }catch(IOException|RuntimeException|LinkageError e){
            loaded=false;
            LoggerFactory.getLogger("cloth_tools_axiom").warn("Optional toolbar icon unavailable; preserving the original icon",e);
        }
    }

    static boolean merge(ImFontAtlas atlas,ImFont font)throws IOException{
        try(var input=ToolbarIcon.class.getResourceAsStream(RESOURCE)){
            if(input==null)throw new IOException("Missing "+RESOURCE);
            byte[] ttf=input.readAllBytes();
            if(ttf.length<128)throw new IOException("Invalid icon font");
            float size=font.getLegacySize();
            if(!Float.isFinite(size)||size<1)size=32;
            ImFontConfig config=new ImFontConfig();
            try{
                config.setName("Cloth Tools icon");
                config.setMergeMode(true);
                config.setDstFont(font);
                config.setPixelSnapH(true);
                // Merge only our own private-use character into the existing icon font.
                return atlas.addFontFromMemoryTTF(ttf,size,config,GLYPHS)!=null;
            }finally{
                config.destroy();
            }
        }
    }
    public static char resolve(String name,char original){
        return substitute(name,original,loaded);
    }
    static char substitute(String name,char original,boolean available){
        return available&&TOOL_NAME.equals(name)?CODEPOINT:original;
    }
}
