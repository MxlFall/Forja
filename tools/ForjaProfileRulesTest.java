import com.mxlfall.forja.ForjaProfileRules;
import java.util.*;

public final class ForjaProfileRulesTest {
    static Map<String,String> map(String... pairs){
        Map<String,String> m=new LinkedHashMap<>();
        for(int i=0;i<pairs.length;i+=2)m.put(pairs[i],pairs[i+1]);
        return m;
    }
    static void eq(Object a,Object b){if(!Objects.equals(a,b))throw new AssertionError(a+" != "+b);}
    static void reject(Runnable task){
        try{task.run();}catch(IllegalArgumentException e){return;}
        throw new AssertionError("Expected rejection");
    }
    public static void main(String[] args){
        Map<String,String> original=map("action.primary","A","opacity","75");
        ForjaProfileRules.Profile mario=ForjaProfileRules.Profile.create("Mario","n64",original);
        original.put("opacity","1");
        eq("75",mario.settings.get("opacity"));
        ForjaProfileRules.Profile renamed=mario.rename("Mario 64");
        eq(mario.id,renamed.id);
        ForjaProfileRules.Profile copy=renamed.duplicate("Zelda");
        if(copy.id.equals(mario.id))throw new AssertionError("Copy shares identity");
        eq("75",renamed.settings.get("opacity"));
        eq("40",copy.edit(map("opacity","40")).settings.get("opacity"));
        eq(true,mario.compatible("n64"));eq(false,mario.compatible("ps1"));
        ForjaProfileRules.Profile universal=ForjaProfileRules.Profile.create("USB",null,map("opacity","90","action.primary","X","action.extra","R3"));
        ForjaProfileRules.UniversalSelection on=new ForjaProfileRules.UniversalSelection(universal,true);
        Map<String,String> factory=map("opacity","100","action.primary","default","essential","yes");
        Map<String,String> general=map("opacity","60","model","general");
        Map<String,String> console=map("model","n64","action.primary","B");
        Map<String,String> game=map("opacity","45","gameOnly","yes");
        Map<String,String> normal=ForjaProfileRules.resolve("n64",factory,general,console,renamed,game,on.setActive(false),null);
        eq("45",normal.get("opacity"));eq("n64",normal.get("model"));
        eq("A",normal.get("action.primary"));
        ForjaProfileRules.Projection projection=(system,values)->map("opacity",values.get("opacity"),"action.primary",values.get("action.primary"));
        Map<String,String> override=ForjaProfileRules.resolve("n64",factory,general,console,renamed,game,on,projection);
        eq("90",override.get("opacity"));eq("X",override.get("action.primary"));eq("yes",override.get("essential"));
        eq(null,override.get("gameOnly"));eq(null,override.get("model"));eq(null,override.get("action.extra"));
        eq(normal,ForjaProfileRules.resolve("n64",factory,general,console,renamed,game,on.setActive(false),null));
        eq("45",game.get("opacity"));eq("75",renamed.settings.get("opacity"));
        eq("90",ForjaProfileRules.resolve("ps1",factory,null,null,null,null,on,projection).get("opacity"));
        reject(()->ForjaProfileRules.resolve("ps1",factory,null,null,mario,null,on.setActive(false),null));
        reject(()->ForjaProfileRules.resolve("ps1",factory,null,null,universal,null,on.setActive(false),null));
        reject(()->new ForjaProfileRules.UniversalSelection(mario,true));
        reject(()->new ForjaProfileRules.UniversalSelection(null,true));
        reject(()->ForjaProfileRules.resolve("n64",factory,null,null,null,null,on,null));
        eq("confirm",ForjaProfileRules.defaultTouchAction("ok"));
        eq("cancel",ForjaProfileRules.defaultTouchAction("back"));
        eq("left",ForjaProfileRules.defaultTouchAction("left"));
        eq(null,ForjaProfileRules.defaultTouchAction("extra_test"));
        eq("confirm",ForjaProfileRules.nativeTouchDefinition("ok","advance,menu"));
        eq("off",ForjaProfileRules.nativeTouchDefinition("ok","off"));
        eq("default",ForjaProfileRules.nativeTouchDefinition("hide",null));
        eq(true,ForjaProfileRules.nativeTouchCompatible("ok","confirm"));
        eq(true,ForjaProfileRules.nativeTouchCompatible("ok","default"));
        eq(false,ForjaProfileRules.nativeTouchCompatible("ok","menu,advance"));
        eq(false,ForjaProfileRules.nativeTouchCompatible("back","confirm"));
        String[] vn=ForjaProfileRules.commandIds(ForjaProfileRules.CommandEngine.RENPY);
        String[] rgss=ForjaProfileRules.commandIds(ForjaProfileRules.CommandEngine.RGSS);
        String[] modern=ForjaProfileRules.commandIds(ForjaProfileRules.CommandEngine.RPG_MODERN);
        eq(8,vn.length);eq(Arrays.asList(modern),Arrays.asList(rgss));
        eq(11,ForjaProfileRules.classicRpgKeys().length);
        eq(59,ForjaProfileRules.classicRpgKeys()[8]);eq(45,ForjaProfileRules.classicRpgKeys()[9]);eq(51,ForjaProfileRules.classicRpgKeys()[10]);
        eq(true,ForjaProfileRules.optionalGameCommand("dash"));eq(false,ForjaProfileRules.optionalGameCommand("ok"));
        eq("dash",ForjaProfileRules.nativeTouchDefinition("dash",null));
        eq(Arrays.asList(vn),Arrays.asList(Arrays.copyOf(modern,8)));
        eq(Arrays.asList("dash","pageup","pagedown"),Arrays.asList(Arrays.copyOfRange(modern,8,11)));
        eq(11,ForjaProfileRules.modernRpgKeys().length);
        eq(16,ForjaProfileRules.modernRpgKeys()[8]);eq(33,ForjaProfileRules.modernRpgKeys()[9]);eq(34,ForjaProfileRules.modernRpgKeys()[10]);
        for(ForjaProfileRules.CommandEngine engine:ForjaProfileRules.CommandEngine.values()){
            eq(ForjaProfileRules.commandIds(engine).length,ForjaProfileRules.commandLabels(engine).length);
            eq(ForjaProfileRules.commandIds(engine).length,new HashSet<>(Arrays.asList(ForjaProfileRules.commandIds(engine))).size());
        }
        if(ForjaProfileRules.commandLabels(ForjaProfileRules.CommandEngine.RENPY)[2].equals(ForjaProfileRules.commandLabels(ForjaProfileRules.CommandEngine.RPG_MODERN)[2]))throw new AssertionError("Distinct advance behavior");
        eq("android",ForjaProfileRules.keyboardMode(null));eq("android",ForjaProfileRules.keyboardMode("invalid"));eq("auto",ForjaProfileRules.keyboardMode("auto"));eq("manual",ForjaProfileRules.keyboardMode("manual"));
        eq(0,ForjaProfileRules.keyboardIndex("android"));eq(1,ForjaProfileRules.keyboardIndex("auto"));eq(2,ForjaProfileRules.keyboardIndex("manual"));
        eq("confirm,left",ForjaProfileRules.normalizeGameCommands(ForjaProfileRules.CommandEngine.RENPY,"confirm,left,confirm"));
        eq(null,ForjaProfileRules.normalizeGameCommands(ForjaProfileRules.CommandEngine.RENPY,"confirm,dash"));
        eq(null,ForjaProfileRules.normalizeGameCommands(ForjaProfileRules.CommandEngine.RPG_MODERN,"confirm,unknown"));
        eq(null,ForjaProfileRules.normalizeGameCommands(ForjaProfileRules.CommandEngine.RPG_MODERN,"confirm,"));
        eq("dash,pageup",ForjaProfileRules.normalizeGameCommands(ForjaProfileRules.CommandEngine.RGSS,"dash,pageup"));
        int[] keys={13,27,90};java.util.function.IntPredicate tool=code->code==-10003;
        eq(null,ForjaProfileRules.resolvePadCodes(null,keys,tool));
        eq(0,ForjaProfileRules.resolvePadCodes("",keys,tool).length);
        eq("[13, 27]",Arrays.toString(ForjaProfileRules.resolvePadCodes("13,27,13",keys,tool)));
        eq(0,ForjaProfileRules.resolvePadCodes("13,99",keys,tool).length);
        eq(0,ForjaProfileRules.resolvePadCodes("13,-10003",keys,tool).length);
        eq(0,ForjaProfileRules.resolvePadCodes("-10004",keys,tool).length);
        eq(0,ForjaProfileRules.resolvePadCodes("13,",keys,tool).length);
        eq("[-10003]",Arrays.toString(ForjaProfileRules.resolvePadCodes("-10003",keys,tool)));
        int[] rgssKeys=ForjaProfileRules.classicRpgKeys();
        eq("[59, 22]",Arrays.toString(ForjaProfileRules.gameCommandCodes(ForjaProfileRules.CommandEngine.RGSS,"dash,right",rgssKeys)));
        eq("[66, 59]",Arrays.toString(ForjaProfileRules.gameCommandCodes(ForjaProfileRules.CommandEngine.RGSS,"confirm,dash,confirm",rgssKeys)));
        eq(0,ForjaProfileRules.gameCommandCodes(ForjaProfileRules.CommandEngine.RGSS,"confirm,unknown",rgssKeys).length);
        eq(0,ForjaProfileRules.gameCommandCodes(ForjaProfileRules.CommandEngine.RGSS,"off",rgssKeys).length);
        Map<String,String> extras=new LinkedHashMap<>();
        String first="extra_00000000000000000000000000000001";
        extras.put(first,"dash,right");extras.put("extra_00000000000000000000000000000002","off");
        extras.put("extra_00000000000000000000000000000003","confirm,bad");
        extras.put("extra_invalid","confirm");
        for(int i=4;i<24;i++)extras.put(String.format(Locale.ROOT,"extra_%032x",i),"confirm");
        Map<String,String> projected=ForjaProfileRules.extraTouchCommands(ForjaProfileRules.CommandEngine.RGSS,extras);
        eq(12,projected.size());eq("dash,right",projected.get(first));eq(24,extras.size());
        eq(false,ForjaProfileRules.extraTouchCommands(ForjaProfileRules.CommandEngine.RENPY,extras).containsKey(first));
        eq(true,ForjaProfileRules.extraTouchId(first));eq(false,ForjaProfileRules.extraTouchId("extra_invalid"));
        // Six distinct simultaneous commands are already valid in the legacy format.
        String six="confirm,cancel,advance,menu,right,dash";
        eq(6,ForjaProfileRules.gameCommandCodes(ForjaProfileRules.CommandEngine.RGSS,six,ForjaProfileRules.classicRpgKeys()).length);
        // Six sequential steps, with a repeated confirm and a final simultaneous pair.
        String sequence="seq.v1:80/40/right;80/40/confirm;80/40/confirm;80/40/cancel;80/40/advance;80/0/menu,dash";
        java.util.List<ForjaProfileRules.ComboStep> steps=ForjaProfileRules.parseTimedCombo(ForjaProfileRules.CommandEngine.RGSS,sequence);
        eq(6,steps.size());eq("right",steps.get(0).commands);eq("confirm",steps.get(1).commands);eq("confirm",steps.get(2).commands);
        eq("menu,dash",steps.get(5).commands);eq(80,steps.get(5).holdMs);eq(0,steps.get(5).gapMs);
        eq(null,ForjaProfileRules.parseTimedCombo(ForjaProfileRules.CommandEngine.RENPY,sequence));
        eq(null,ForjaProfileRules.normalizeGameCommands(ForjaProfileRules.CommandEngine.RGSS,sequence));
        eq(null,ForjaProfileRules.parseTimedCombo(ForjaProfileRules.CommandEngine.RGSS,"confirm,menu"));
        eq(null,ForjaProfileRules.parseTimedCombo(ForjaProfileRules.CommandEngine.RGSS,"seq.v1:0/40/confirm"));
        eq(null,ForjaProfileRules.parseTimedCombo(ForjaProfileRules.CommandEngine.RGSS,"seq.v1:80/2001/confirm"));
        eq(null,ForjaProfileRules.parseTimedCombo(ForjaProfileRules.CommandEngine.RGSS,"seq.v1:80/40/confirm,confirm"));
        eq(null,ForjaProfileRules.parseTimedCombo(ForjaProfileRules.CommandEngine.RGSS,"seq.v1:80/40/forja.quit"));
        eq(null,ForjaProfileRules.parseTimedCombo(ForjaProfileRules.CommandEngine.RGSS,"seq.v1:80/40/confirm;"));
        StringBuilder longSequence=new StringBuilder("seq.v1:");
        for(int i=0;i<17;i++){if(i>0)longSequence.append(';');longSequence.append("80/40/confirm");}
        eq(null,ForjaProfileRules.parseTimedCombo(ForjaProfileRules.CommandEngine.RGSS,longSequence.toString()));
        String many="seq.v1:80/40/"+six+";80/40/"+six+";80/40/"+six+";80/40/"+six+";80/40/"+six+";80/0/"+six;
        eq(null,ForjaProfileRules.parseTimedCombo(ForjaProfileRules.CommandEngine.RGSS,many));
        ForjaProfileRules.TimedComboPlan classic=ForjaProfileRules.resolveTimedCombo(ForjaProfileRules.CommandEngine.RGSS,sequence,ForjaProfileRules.classicRpgKeys());
        eq(6,classic.keys.length);eq("[22]",Arrays.toString(classic.keys[0]));eq("[52, 59]",Arrays.toString(classic.keys[5]));
        eq(80,classic.holds[0]);eq(40,classic.gaps[0]);eq(0,classic.gaps[5]);
        ForjaProfileRules.TimedComboPlan modernPlan=ForjaProfileRules.resolveTimedCombo(ForjaProfileRules.CommandEngine.RPG_MODERN,sequence,ForjaProfileRules.modernRpgKeys());
        eq("[88, 16]",Arrays.toString(modernPlan.keys[5]));
        eq(null,ForjaProfileRules.resolveTimedCombo(ForjaProfileRules.CommandEngine.RENPY,"seq.v1:80/40/confirm",new int[8]));
        eq(null,ForjaProfileRules.resolveTimedCombo(ForjaProfileRules.CommandEngine.RGSS,"seq.v1:80/40/unknown",ForjaProfileRules.classicRpgKeys()));
        eq(true,ForjaProfileRules.timedComboValue(sequence));eq(false,ForjaProfileRules.timedComboValue("confirm,menu"));
        eq(sequence,ForjaProfileRules.normalizeTouchBinding(ForjaProfileRules.CommandEngine.RGSS,sequence));
        eq(null,ForjaProfileRules.normalizeTouchBinding(ForjaProfileRules.CommandEngine.RENPY,sequence));
        eq("right",ForjaProfileRules.firstBindingCommand(ForjaProfileRules.CommandEngine.RGSS,sequence));
        eq("confirm",ForjaProfileRules.firstBindingCommand(ForjaProfileRules.CommandEngine.RGSS,"confirm,menu"));
        eq(null,ForjaProfileRules.firstBindingCommand(ForjaProfileRules.CommandEngine.RGSS,"off"));
        Map<String,String> timedExtras=map(first,sequence);
        eq(sequence,ForjaProfileRules.extraTouchCommands(ForjaProfileRules.CommandEngine.RGSS,timedExtras).get(first));
        eq(0,ForjaProfileRules.extraTouchCommands(ForjaProfileRules.CommandEngine.RENPY,timedExtras).size());
        eq("Golpe especial",ForjaProfileRules.controlName("  Golpe especial  "));
        eq("",ForjaProfileRules.controlName("bad\nname"));
        eq("",ForjaProfileRules.controlName(null));
        eq("",ForjaProfileRules.controlName(new String(new char[65]).replace('\0','a')));
        eq("confirm",ForjaProfileRules.normalizeTouchBinding(ForjaProfileRules.CommandEngine.RENPY,"confirm"));
        eq(null,ForjaProfileRules.normalizeTouchBinding(ForjaProfileRules.CommandEngine.RENPY,"confirm,menu"));
        eq(null,ForjaProfileRules.normalizeTouchBinding(ForjaProfileRules.CommandEngine.RENPY,sequence));
        eq("confirm,menu",ForjaProfileRules.normalizeTouchBinding(ForjaProfileRules.CommandEngine.RGSS,"confirm,menu"));
        eq(0,ForjaProfileRules.extraTouchCommands(ForjaProfileRules.CommandEngine.RENPY,map(first,"confirm,menu")).size());
        eq("confirm",ForjaProfileRules.extraTouchCommands(ForjaProfileRules.CommandEngine.RENPY,map(first,"confirm")).get(first));
        Map<String,String> previous=map("button.v1.ok","future,confirm","unknown.setting","keep","opacity","60");
        Map<String,String> captured=map("opacity","80");
        Map<String,String> merged=ForjaProfileRules.mergeProfileUpdate(previous,new LinkedHashMap<>(previous),captured);
        eq("future,confirm",merged.get("button.v1.ok"));eq("keep",merged.get("unknown.setting"));eq("80",merged.get("opacity"));
        eq("60",previous.get("opacity"));
        try{ForjaProfileRules.mergeProfileUpdate(previous,map("opacity","40"),captured);throw new AssertionError("stale edit accepted");}catch(IllegalStateException expected){}
        eq("future,confirm",ForjaProfileRules.capturedTouchDefinition("future,confirm","off"));
        eq("off",ForjaProfileRules.capturedTouchDefinition("off","confirm"));
        eq("confirm",ForjaProfileRules.capturedTouchDefinition(null,"confirm"));
        eq(sequence,ForjaProfileRules.capturedTouchDefinition(sequence,"off"));
        Map<String,String> prefixed=map("button.v1."+first,sequence,"button.v1.ok","confirm","layout.v1."+first+".size","120");
        eq(sequence,ForjaProfileRules.profileExtraTouchCommands(ForjaProfileRules.CommandEngine.RGSS,prefixed).get(first));
        eq(0,ForjaProfileRules.profileExtraTouchCommands(ForjaProfileRules.CommandEngine.RENPY,prefixed).size());
        eq(1,ForjaProfileRules.profileExtraTouchCommands(ForjaProfileRules.CommandEngine.RGSS,prefixed).size());
        System.out.println("ForjaProfileRules: OK");
    }
}
