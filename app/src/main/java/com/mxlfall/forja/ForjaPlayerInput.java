package com.mxlfall.forja;

import java.util.*;

/** Digital input routing for engines with local multiplayer.
 * Main-thread only; player numbers are one-based, 0 means unassigned.
 * Connection IDs distinguish even two identical Android gamepads.
 * Descriptors are reconnect hints, never the live identity.
 */
public final class ForjaPlayerInput {
    public interface Sink { void key(int player,int code,boolean down); }
    private final ForjaInputState[] inputs;
    private final Map<Integer,String> connected=new LinkedHashMap<>();
    private final Map<Integer,Integer> assigned=new LinkedHashMap<>();
    private final String[] remembered;
    public ForjaPlayerInput(int players,Sink sink){
        if(players<1||players>16||sink==null)throw new IllegalArgumentException("players/sink");
        inputs=new ForjaInputState[players];remembered=new String[players];
        for(int i=0;i<players;i++){
            final int player=i+1;
            inputs[i]=new ForjaInputState((code,down)->sink.key(player,code,down));
        }
    }
    private void validatePlayer(int player){
        if(player<1||player>inputs.length)throw new IllegalArgumentException("player");
    }
    public int player(int device){return assigned.getOrDefault(device,0);}
    public int playerCount(){return inputs.length;}
    public Map<Integer,Integer> assignments(){return Collections.unmodifiableMap(new LinkedHashMap<>(assigned));}
    private Integer occupant(int player){
        for(Map.Entry<Integer,Integer> e:assigned.entrySet())if(e.getValue()==player)return e.getKey();
        return null;
    }
    private String prefix(int device){return "device:"+device+":";}
    public int connect(int device,String descriptor){
        if(device<0)throw new IllegalArgumentException("device");
        String d=descriptor==null?"":descriptor;
        if(connected.containsKey(device)){
            if(Objects.equals(connected.get(device),d))return player(device);
            disconnect(device);
        }
        connected.put(device,d);
        int preferred=0,matches=0;
        if(!d.isEmpty()){
            int liveMatches=0;
            for(String live:connected.values())if(d.equals(live))liveMatches++;
            for(int i=0;i<remembered.length;i++)if(d.equals(remembered[i])){matches++;preferred=i+1;}
            if(liveMatches==1&&matches==1&&occupant(preferred)==null){assign(device,preferred);return preferred;}
        }
        for(int p=1;p<=inputs.length;p++)if(occupant(p)==null&&remembered[p-1]==null){assign(device,p);return p;}
        for(int p=1;p<=inputs.length;p++)if(occupant(p)==null){assign(device,p);return p;}
        return 0;
    }
    /** Explicit assignment swaps occupied ports if the device already had a port.
     * Release all inputs on affected ports before the assignment changes.
     */
    public void assign(int device,int target){
        validatePlayer(target);
        if(!connected.containsKey(device))throw new IllegalArgumentException("device not connected");
        int old=player(device);
        if(old==target)return;
        Integer other=occupant(target);
        if(old>0)inputs[old-1].releasePrefix(prefix(device));
        if(other!=null){
            inputs[target-1].releasePrefix(prefix(other));
            assigned.remove(other);
            if(old>0){
                assigned.put(other,old);
                remembered[old-1]=connected.get(other);
            }
        }else if(old>0)remembered[old-1]=null;
        assigned.put(device,target);
        remembered[target-1]=connected.get(device);
    }
    public void releaseDevice(int device){
        int port=player(device);
        if(port>0)inputs[port-1].releasePrefix(prefix(device));
    }
    public void disconnect(int device){
        int old=player(device);
        if(old>0)inputs[old-1].releasePrefix(prefix(device));
        assigned.remove(device);connected.remove(device);
        // Leave port vacant and remember its descriptor; never shift another player mid-game.
    }
    public void deviceInput(int device,String source,int... keys){
        if(source==null||source.isEmpty())throw new IllegalArgumentException("source");
        int player=player(device);
        if(player>0)inputs[player-1].replace(prefix(device)+source,keys);
    }
    public void virtualInput(int player,String source,int... keys){
        validatePlayer(player);
        if(source==null||source.isEmpty())throw new IllegalArgumentException("source");
        inputs[player-1].replace("virtual:"+source,keys);
    }
    public void clearPlayer(int player){validatePlayer(player);inputs[player-1].releaseAll();}
    public void clear(){for(ForjaInputState input:inputs)input.releaseAll();}
}
