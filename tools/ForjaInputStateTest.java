import com.mxlfall.forja.ForjaInputState;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

// Run: javac -d /tmp/forja-input app/src/main/java/com/mxlfall/forja/ForjaInputState.java tools/ForjaInputStateTest.java
// Then: java -cp /tmp/forja-input ForjaInputStateTest
public final class ForjaInputStateTest {
    private static void equal(Object expected,Object actual){
        if(!expected.equals(actual))throw new AssertionError(expected+" != "+actual);
    }
    private static void near(float expected,float actual){
        if(Math.abs(expected-actual)>0.0001f || Float.isNaN(actual))
            throw new AssertionError(expected+" != "+actual);
    }
    public static void main(String[] args){
        List<String> events=new ArrayList<>();
        ForjaInputState state=new ForjaInputState((key,down)->events.add(key+":"+down));
        state.replace("touch:1",13);
        state.replace("device:12:key:1",13,13);
        state.release("touch:1");
        equal(Arrays.asList("13:true"),events);
        equal(true,state.isPressed(13));
        state.releasePrefix("device:12:");
        equal(Arrays.asList("13:true","13:false"),events);
        events.clear();
        state.replace("touch:2",37,38,37);
        state.replace("touch:2",38,39);
        state.replace("touch:3",38);
        state.release("touch:2");
        state.releaseAll();
        state.releaseAll();
        equal(Arrays.asList("37:true","38:true","37:false","39:true","39:false","38:false"),events);
        events.clear();
        state.replace("device:1:axis",37);
        state.replace("device:10:axis",37);
        state.releasePrefix("device:1:");
        equal(true,state.isPressed(37));
        state.releasePrefix("device:10:");
        equal(Arrays.asList("37:true","37:false"),events);
        float[] idle=ForjaInputState.stick(0.1f,0f,0.2f);
        near(0f,idle[0]);near(0f,idle[1]);
        float[] half=ForjaInputState.stick(0.6f,0f,0.2f);
        near(0.5f,half[0]);near(0f,half[1]);
        float[] diagonal=ForjaInputState.stick(1f,1f,0.2f);
        near((float)Math.sqrt(0.5),diagonal[0]);near(diagonal[0],diagonal[1]);
        near(0f,ForjaInputState.stick(Float.NaN,1f,0.2f)[0]);
        near(0f,ForjaInputState.stick(1f,1f,1f)[1]);
        System.out.println("ForjaInputState: OK");
    }
}
