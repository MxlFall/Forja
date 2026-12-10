package com.mxlfall.forja;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Engine-independent profile resolution. Keys represent semantic control
 * settings, not Android keycodes. Adapters provide a validated projection
 * of universal settings into the current engine's supported actions.
 * Persistence and Android UI are intentionally separate from this class.
 */
public final class ForjaProfileRules {
    private ForjaProfileRules() {}

    public static final class Profile {
        public final String id;
        public final String name;
        // Null means universal, otherwise a stable system identifier.
        public final String system;
        public final Map<String,String> settings;

        public Profile(String id,String name,String system,Map<String,String> settings){
            this.id=UUID.fromString(id).toString();
            this.name=validateName(name);
            if(system!=null&&(system.trim().isEmpty()||system.length()>128))
                throw new IllegalArgumentException("Invalid system identifier");
            this.system=system;
            this.settings=immutable(settings);
        }
        public static Profile create(String name,String system,Map<String,String> settings){
            return new Profile(UUID.randomUUID().toString(),name,system,settings);
        }
        public boolean universal(){return system==null;}
        public boolean compatible(String target){return universal()||system.equals(target);}
        public Profile rename(String name){return new Profile(id,name,system,settings);}
        public Profile edit(Map<String,String> values){return new Profile(id,name,system,values);}
        public Profile duplicate(String name){return create(name,system,settings);}
    }

    /** Global activation is separate from the selected profile and game settings. */
    public static final class UniversalSelection {
        public final Profile profile;
        public final boolean active;
        public UniversalSelection(Profile profile,boolean active){
            if(profile!=null&&!profile.universal())throw new IllegalArgumentException("Not universal");
            if(active&&profile==null)throw new IllegalArgumentException("Missing universal profile");
            this.profile=profile;this.active=active;
        }
        public UniversalSelection setActive(boolean active){return new UniversalSelection(profile,active);}
    }

    public interface Projection {
        Map<String,String> supportedSettings(String targetSystem, Map<String,String> universalSettings);
    }

    public static Map<String,String> resolve(String system, Map<String,String> factory,
            Map<String,String> general, Map<String,String> console,
            Profile selected, Map<String,String> game, UniversalSelection universal,
            Projection projection){
        if(system==null||system.trim().isEmpty())throw new IllegalArgumentException("Missing system");
        if(selected!=null&&(selected.universal()||!selected.compatible(system)))
            throw new IllegalArgumentException("Profile is not scoped to this system");
        Map<String,String> effective=new LinkedHashMap<>(immutable(factory));
        if(universal!=null&&universal.active){
            if(projection==null)throw new IllegalArgumentException("Universal projection required");
            effective.putAll(immutable(projection.supportedSettings(system,universal.profile.settings)));
        }else{
            effective.putAll(immutable(general));
            effective.putAll(immutable(console));
            if(selected!=null)effective.putAll(selected.settings);
            effective.putAll(immutable(game));
        }
        return Collections.unmodifiableMap(effective);
    }
    /** Stable semantic defaults for the shared virtual control IDs. */
    public static String defaultTouchAction(String id){
        if(id==null)return null;
        switch(id){
            case "ok": return "confirm";
            case "back": return "cancel";
            case "advance": case "menu": case "left": case "up": case "right": case "down": return id;
            default: return null;
        }
    }

    /** Native overlays currently support visibility, not arbitrary virtual-button combos.
     * A foreign combo must not silently masquerade as an applied mapping when captured.
     */
    public static String nativeTouchDefinition(String id,String requested){
        if("off".equals(requested))return "off";
        String action=defaultTouchAction(id);
        return action==null?"default":action;
    }
    public static boolean nativeTouchCompatible(String id,String requested){
        return requested==null||"default".equals(requested)||"off".equals(requested)
            ||requested.equals(defaultTouchAction(id));
    }

    private static String validateName(String name){
        if(name==null||name.trim().isEmpty()||name.trim().length()>80)
            throw new IllegalArgumentException("Invalid profile name");
        return name.trim();
    }
    private static Map<String,String> immutable(Map<String,String> source){
        Map<String,String> copy=new LinkedHashMap<>();
        if(source!=null){
            if(source.size()>4096)throw new IllegalArgumentException("Too many settings");
            for(Map.Entry<String,String> e:source.entrySet()){
                if(e.getKey()==null||e.getKey().isEmpty()||e.getKey().length()>256||
                    e.getValue()==null||e.getValue().length()>4096)
                    throw new IllegalArgumentException("Invalid setting");
                copy.put(e.getKey(),e.getValue());
            }
        }
        return Collections.unmodifiableMap(copy);
    }
}
