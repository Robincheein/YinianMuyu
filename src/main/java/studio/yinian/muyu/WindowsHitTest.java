package studio.yinian.muyu;

import java.lang.foreign.*;
import java.lang.invoke.MethodHandle;

/** Changes hit transparency of this application's own transparent window only. */
final class WindowsHitTest implements AutoCloseable {
    private static final int GWL_EXSTYLE=-20;
    private static final long WS_EX_TRANSPARENT=0x20;
    private final MethodHandle getStyle,setStyle;
    private final MemorySegment window;
    private boolean passing;
    private WindowsHitTest(MethodHandle getStyle,MethodHandle setStyle,MemorySegment window){this.getStyle=getStyle;this.setStyle=setStyle;this.window=window;}
    static WindowsHitTest attach(String title){
        if(!System.getProperty("os.name","").startsWith("Windows"))return null;
        try(Arena arena=Arena.ofConfined()){
            Linker linker=Linker.nativeLinker();SymbolLookup user=SymbolLookup.libraryLookup("user32.dll",Arena.global());
            MethodHandle find=linker.downcallHandle(user.find("FindWindowW").orElseThrow(),FunctionDescriptor.of(ValueLayout.ADDRESS,ValueLayout.ADDRESS,ValueLayout.ADDRESS));
            MethodHandle get=linker.downcallHandle(user.find("GetWindowLongPtrW").orElseThrow(),FunctionDescriptor.of(ValueLayout.JAVA_LONG,ValueLayout.ADDRESS,ValueLayout.JAVA_INT));
            MethodHandle set=linker.downcallHandle(user.find("SetWindowLongPtrW").orElseThrow(),FunctionDescriptor.of(ValueLayout.JAVA_LONG,ValueLayout.ADDRESS,ValueLayout.JAVA_INT,ValueLayout.JAVA_LONG));
            MemorySegment text=arena.allocate((title.length()+1)*2L,2);for(int i=0;i<title.length();i++)text.setAtIndex(ValueLayout.JAVA_CHAR,i,title.charAt(i));
            MemorySegment hwnd=(MemorySegment)find.invokeExact(MemorySegment.NULL,text);if(hwnd.address()==0)return null;
            WindowsHitTest hit=new WindowsHitTest(get,set,hwnd);if(Boolean.getBoolean("muyu.debug")){long style=(long)get.invokeExact(hwnd,GWL_EXSTYLE);System.out.println("NATIVE_STYLE="+Long.toHexString(style));}return hit;
        }catch(Throwable error){System.err.println("Native window hit test unavailable: "+error.getClass().getSimpleName());return null;}
    }
    void passThrough(boolean value){
        if(value==passing)return;
        try{long style=(long)getStyle.invokeExact(window,GWL_EXSTYLE);long updated=value?style|WS_EX_TRANSPARENT:style&~WS_EX_TRANSPARENT;long previous=(long)setStyle.invokeExact(window,GWL_EXSTYLE,updated);passing=value;}
        catch(Throwable error){if(Boolean.getBoolean("muyu.debug"))error.printStackTrace();}
    }
    @Override public void close(){passThrough(false);}
}
