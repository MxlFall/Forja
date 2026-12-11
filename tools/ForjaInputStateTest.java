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
    private static final class Clock implements ForjaInputState.TimedCombos.Scheduler {
        private static final class Event {
            final long at,order;final Runnable task;
            Event(long at,long order,Runnable task){this.at=at;this.order=order;this.task=task;}
        }
        long now,serial;
        final java.util.PriorityQueue<Event> queue=new java.util.PriorityQueue<>((a,b)->a.at!=b.at?Long.compare(a.at,b.at):Long.compare(a.order,b.order));
        public void post(Runnable task,int delay){queue.add(new Event(now+delay,serial++,task));}
        public void remove(Runnable task){queue.removeIf(event->event.task==task);}
        void advance(long time){
            if(time<now)throw new AssertionError("clock reversed");
            while(!queue.isEmpty()&&queue.peek().at<=time){Event event=queue.remove();now=event.at;event.task.run();}
            now=time;
        }
    }
    private static void timedCombos(){
        Clock clock=new Clock();List<String> log=new ArrayList<>();
        ForjaInputState state=new ForjaInputState((key,down)->log.add(clock.now+":"+key+":"+down));
        ForjaInputState.TimedCombos combo=new ForjaInputState.TimedCombos(state,clock);
        int[][] keys={{22},{66},{66},{52},{45,59},{51}};
        int[] hold={80,80,80,80,80,80},gap={40,40,40,40,40,0};
        equal(true,combo.start("touch:combo",keys,hold,gap));
        equal(false,combo.start("touch:combo",keys,hold,gap));
        keys[1][0]=999;hold[1]=1;gap[0]=1; // input copied
        clock.advance(680);
        equal(Arrays.asList("0:22:true","80:22:false","120:66:true","200:66:false","240:66:true","320:66:false","360:52:true","440:52:false","480:45:true","480:59:true","560:45:false","560:59:false","600:51:true","680:51:false"),log);
        equal(false,combo.isRunning("touch:combo"));
        log.clear();
        state.replace("physical:hold",59);
        equal(true,combo.start("device:2:combo",new int[][]{{59,22},{66}},new int[]{80,80},new int[]{40,0}));
        clock.advance(700);
        combo.cancelPrefix("device:2:");
        equal(true,state.isPressed(59));equal(false,state.isPressed(22));
        clock.advance(1000);
        equal(Arrays.asList("680:59:true","680:22:true","700:22:false"),log);
        state.release("physical:hold");
        equal(false,state.isPressed(59));
        equal(true,combo.start("touch:a",new int[][]{{13},{13}},new int[]{16,16},new int[]{0,0}));
        clock.advance(1016);
        equal(true,state.isPressed(13));
        combo.cancelAll();equal(false,state.isPressed(13));
        clock.advance(1200);equal(false,state.isPressed(13));
        equal(false,combo.start("bad",new int[][]{{13,-1}},new int[]{80},new int[]{0}));
        equal(false,combo.start("bad",new int[][]{{13,13}},new int[]{80},new int[]{0}));
        equal(false,combo.start("bad",new int[][]{{13}},new int[]{15},new int[]{0}));
        equal(true,combo.start("cooldown",new int[][]{{13}},new int[]{16},new int[]{40}));
        clock.advance(1216);equal(false,state.isPressed(13));equal(true,combo.isRunning("cooldown"));
        clock.advance(1256);equal(false,combo.isRunning("cooldown"));
        equal(true,combo.start("touch:old",new int[][]{{13},{27}},new int[]{80,80},new int[]{40,0}));
        clock.advance(1336);combo.cancel("touch:old");
        equal(true,combo.start("touch:old",new int[][]{{22}},new int[]{16},new int[]{0}));
        clock.advance(1500);equal(false,state.isPressed(22));equal(false,state.isPressed(27));
        equal(0,clock.queue.size());
        ForjaInputState.TimedCombos other=new ForjaInputState.TimedCombos(state,clock);
        ForjaInputState.TimedCombos fresh=new ForjaInputState.TimedCombos(state,clock);
        equal(true,other.start("device:2:shared",new int[][]{{13,22}},new int[]{80},new int[]{0}));
        equal(true,fresh.start("touch:shared",new int[][]{{13,27}},new int[]{80},new int[]{0}));
        other.cancelAll();equal(true,state.isPressed(13));equal(false,state.isPressed(22));equal(true,state.isPressed(27));
        fresh.cancelAll();equal(false,state.isPressed(13));equal(false,state.isPressed(27));
        equal(0,clock.queue.size());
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
        timedCombos();
        System.out.println("ForjaInputState: OK");
    }
}
