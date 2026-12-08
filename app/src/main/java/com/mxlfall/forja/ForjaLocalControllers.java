package com.mxlfall.forja;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.hardware.input.InputManager;
import android.os.Handler;
import android.os.Looper;
import android.view.InputDevice;
import java.util.*;

/** Android device lifecycle and explicit port selection for multiplayer-capable engines.
 * Engines own this adapter and call start/stop on the main thread.
 * Single-player engines retain their existing input adapter.
 */
final class ForjaLocalControllers implements InputManager.InputDeviceListener {
    private final InputManager manager;
    private final ForjaPlayerInput players;
    private final Map<Integer,String> devices=new LinkedHashMap<>();
    private boolean registered;
    ForjaLocalControllers(Context context,ForjaPlayerInput players){
        this.players=Objects.requireNonNull(players);
        manager=(InputManager)context.getSystemService(Context.INPUT_SERVICE);
    }
    private static boolean supported(InputDevice d){
        if(d==null||d.isVirtual())return false;
        int s=d.getSources();
        return (s&InputDevice.SOURCE_GAMEPAD)==InputDevice.SOURCE_GAMEPAD||
            (s&InputDevice.SOURCE_JOYSTICK)==InputDevice.SOURCE_JOYSTICK;
    }
    void start(){
        if(manager==null||registered)return;
        manager.registerInputDeviceListener(this,new Handler(Looper.getMainLooper()));
        registered=true;
        reconcile();
    }
    void stop(){
        if(manager!=null&&registered)manager.unregisterInputDeviceListener(this);
        registered=false;
        players.clear();
        // Keep assignments while suspended; reconcile disconnects on resume.
    }
    private void reconcile(){
        if(manager==null)return;
        Set<Integer> live=new HashSet<>();
        for(int id:manager.getInputDeviceIds()){
            InputDevice d=manager.getInputDevice(id);
            if(supported(d)){live.add(id);sync(id);}
        }
        for(int id:new ArrayList<>(devices.keySet()))if(!live.contains(id))remove(id);
    }
    private void sync(int id){
        InputDevice d=manager==null?null:manager.getInputDevice(id);
        if(!supported(d)){remove(id);return;}
        String descriptor=d.getDescriptor();
        if(devices.containsKey(id)&&!Objects.equals(devices.get(id),descriptor))remove(id);
        devices.put(id,descriptor);
        players.connect(id,descriptor);
    }
    private void remove(int id){devices.remove(id);players.disconnect(id);}
    @Override public void onInputDeviceAdded(int id){if(registered)sync(id);}
    @Override public void onInputDeviceRemoved(int id){if(registered)remove(id);}
    @Override public void onInputDeviceChanged(int id){if(registered){players.deviceInput(id,"changed");sync(id);}}
    int player(int device){return players.player(device);}
    void input(int device,String source,int... keys){
        if(!registered)return;
        if(!devices.containsKey(device))sync(device);
        if(devices.containsKey(device))players.deviceInput(device,source,keys);
    }
    void showAssignments(Activity activity){
        if(!registered||activity.isFinishing()||activity.isDestroyed())return;
        reconcile();
        List<Integer> ids=new ArrayList<>(devices.keySet());
        if(ids.isEmpty()){
            new AlertDialog.Builder(activity).setTitle("Controles conectados")
                .setMessage("Conecte um gamepad Bluetooth ou USB pelas configurações do Android.")
                .setPositiveButton("OK",null).show();return;
        }
        String[] labels=new String[ids.size()];
        for(int i=0;i<ids.size();i++){
            int id=ids.get(i),p=players.player(id);
            InputDevice d=manager.getInputDevice(id);
            labels[i]=(d==null?"Controle":d.getName())+" • "+(p==0?"Sem jogador":"Jogador "+p);
        }
        new AlertDialog.Builder(activity).setTitle("Controles conectados")
            .setItems(labels,(dialog,i)->choosePlayer(activity,ids.get(i)))
            .setNegativeButton("Fechar",null).show();
    }
    private void choosePlayer(Activity activity,int device){
        reconcile();
        if(!devices.containsKey(device)){showAssignments(activity);return;}
        String[] labels=new String[players.playerCount()];
        Map<Integer,Integer> assignments=players.assignments();
        for(int i=0;i<labels.length;i++){
            int port=i+1;boolean used=assignments.containsValue(port);
            labels[i]="Jogador "+port+(used?" • ocupado":" • livre");
        }
        new AlertDialog.Builder(activity).setTitle("Atribuir jogador")
            .setSingleChoiceItems(labels,players.player(device)-1,(d,i)->{
                d.dismiss();
                reconcile();
                if(devices.containsKey(device))players.assign(device,i+1);
                showAssignments(activity);
            }).setNegativeButton("Cancelar",null).show();
    }
}
