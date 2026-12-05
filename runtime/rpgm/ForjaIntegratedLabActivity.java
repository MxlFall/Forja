package com.hatkid.mkxpz;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.util.Log;
import android.widget.RelativeLayout;
import com.forja.rgss.sdl.SDLActivity;
import java.io.File;
import java.util.Locale;

/** Minimal isolated bridge for synthetic fixtures in a disposable APK.
 * Real-game support and Android-specific Ruby extensions are not enabled. */
public final class MainActivity extends SDLActivity {
    public static final String EXTRA_GAME_PATH="mkxpz.game_path", EXTRA_GAME_TITLE="mkxpz.game_title",
        EXTRA_GAME_ID="mkxpz.game_id", EXTRA_RGSS="mkxpz.rgss", EXTRA_SCRIPTS="mkxpz.scripts";
    private static String GAME_PATH;
    private String launcher;
    private File captureFolder;
    private boolean fixture=true;
    private int generation;
    File captureFolder(){return captureFolder;}
    boolean isFixture(){return fixture;}
    int generation(){return generation;}
    @Override protected void onCreate(Bundle state){
        try{
            Intent i=getIntent();
            if(i.hasExtra("forja_rgss_uri")){
                org.json.JSONObject prepared=com.mxlfall.forja.RpgLabLaunch.prepare(this,i);
                GAME_PATH=prepared.getString("game");
                launcher=prepared.getString("launcher");
                captureFolder=new File(prepared.getString("captures"));
                fixture=prepared.getBoolean("fixture");
                generation=prepared.getInt("rgss");
            }else{
            int rgss=i.getIntExtra(EXTRA_RGSS,0);
            if(rgss<1||rgss>3)throw new IllegalArgumentException("Invalid fixture generation");
            File expected=new File(getFilesDir(),"forja-smoke/rgss"+rgss).getCanonicalFile();
            File actual=new File(i.getStringExtra(EXTRA_GAME_PATH)).getCanonicalFile();
            if(!expected.equals(actual)||!actual.isDirectory())throw new IllegalArgumentException("Not a synthetic fixture");
            GAME_PATH=actual.getAbsolutePath();
            generation=rgss;
            captureFolder=new File(getFilesDir(),"forja-smoke-captures");
            }
        }catch(Exception e){Log.e("ForjaRGSS","Invalid test launch",e);finish();return;}
        super.onCreate(state);
        if(mLayout!=null)new ForjaRpgControls(this,(RelativeLayout)mLayout);
    }
    // The pinned mkxp-z SDL fork deliberately leaves onStart() idle.
    // Its upstream MainActivity calls resumeNativeThread() in onStart()
    // on API 24+, whereas SDLActivity.onResume() handles pre-24 devices.
    // Without this handoff the surface and JNI load, but SDLThread never starts.
    @Override protected void onStart(){
        super.onStart();
        if(GAME_PATH!=null && mLayout!=null && mHasMultiWindow){
            Log.i("ForjaRGSS","Starting/resuming SDL native thread for RGSS"+generation);
            resumeNativeThread();
        }
    }
    @Override protected void onDestroy(){
        super.onDestroy();
        // This activity lives exclusively in :rgss. Ruby cannot reliably
        // reinitialize in the same process after a game has exited.
        android.os.Process.killProcess(android.os.Process.myPid());
    }
    @Override protected String[] getArguments(){return launcher==null?new String[0]:new String[]{"--conf="+launcher};}
    @Override protected String[] getLibraries(){
        return new String[]{"SDL2","SDL2_image","SDL2_ttf","SDL2_sound","openal","ruby","mkxp-z"};
    }
    public static native void nativeRequestQuit();
    private static String getSystemLanguage(){return Locale.getDefault().toString();}
    public static String getUserName(){return "Forja";}
    public static byte[] bridge(String command,byte[] arg){return new byte[0];}
    public static boolean hasVibrator(){return false;}
    public static void vibrate(int ms){}
    public static void vibrateStop(){}
    public static boolean inMultiWindow(Activity a){return a.isInMultiWindowMode();}
}
