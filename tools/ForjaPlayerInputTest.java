import com.mxlfall.forja.ForjaPlayerInput;
import java.util.*;

public final class ForjaPlayerInputTest {
    private static void check(boolean value){if(!value)throw new AssertionError();}
    public static void main(String[] args){
        List<String> events=new ArrayList<>();
        ForjaPlayerInput p=new ForjaPlayerInput(4,(player,key,down)->events.add(player+":"+key+":"+down));
        check(p.connect(11,"same")==1);
        check(p.connect(12,"same")==2);
        p.deviceInput(11,"a",13);
        p.deviceInput(12,"a",13);
        check(events.equals(Arrays.asList("1:13:true","2:13:true")));
        p.disconnect(11);
        check(events.get(2).equals("1:13:false")&&p.player(12)==2);
        check(p.connect(13,"unique")==3);
        p.deviceInput(13,"b",27);
        p.assign(13,2);
        check(p.player(12)==3&&p.player(13)==2);
        check(events.contains("2:13:false")&&events.contains("3:27:false"));
        p.disconnect(13);
        check(p.connect(14,"unique")==2);
        p.virtualInput(1,"x",90);
        p.deviceInput(14,"x",90);
        p.disconnect(14);
        check(events.get(events.size()-1).equals("2:90:false"));
        p.clear();
        check(events.get(events.size()-1).equals("1:90:false"));
        System.out.println("ForjaPlayerInput: OK");
    }
}
