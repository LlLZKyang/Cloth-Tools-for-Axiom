package dev.clothaxiom;
import java.nio.ByteBuffer;
import java.io.InputStream;
public final class ToolbarIconTest {
    static void check(boolean b,String m){if(!b)throw new AssertionError(m);}
    public static void main(String[] args)throws Exception{
        check(ToolbarIcon.substitute(ToolbarIcon.TOOL_NAME,'?',false)=='?',"No font: preserve default");
        check(ToolbarIcon.substitute(ToolbarIcon.TOOL_NAME,'?',true)==ToolbarIcon.CODEPOINT,"Own icon mapping");
        check(ToolbarIcon.substitute("Painter",'P',true)=='P',"Other tools must be unchanged");
        check(ToolbarIcon.substitute(null,'X',true)=='X',"Null tool name");
        try(InputStream in=ToolbarIcon.class.getResourceAsStream("/assets/cloth_tools_axiom/cloth_icons.ttf")){
            check(in!=null,"Font resource missing");
            byte[] data=in.readAllBytes();
            check(data.length>128&&ByteBuffer.wrap(data).getInt()==0x00010000,"Invalid TrueType header");
        }
        ToolbarIcon.invalidate();
        check(ToolbarIcon.resolve(ToolbarIcon.TOOL_NAME,'?')=='?',"Reset restores original glyph");
        System.out.println("PASS: own toolbar character only, no font fallback, valid packaged TTF resource");
    }
}
