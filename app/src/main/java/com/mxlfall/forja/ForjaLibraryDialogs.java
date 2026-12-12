package com.mxlfall.forja;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Native library dialogs based on V29/V30 .dialog, .pref and .dialog-actions.
 * All destructive operations remain explicit callbacks; cancel never changes data. */
final class ForjaLibraryDialogs {
    private final Activity host;
    private final boolean compact;
    ForjaLibraryDialogs(Activity a){host=a;android.content.res.Configuration c=a.getResources().getConfiguration();compact=ForjaLibraryGeometry.compact(c.screenWidthDp,c.screenHeightDp);}
    int dp(int v){return ForjaVisual.dp(host,v);}
    AlertDialog.Builder builder(String name){
        TextView title=ForjaVisual.text(host,name,compact?15:20,ForjaVisual.FG);title.setTypeface(null,Typeface.NORMAL);title.setPadding(dp(compact?12:20),dp(compact?9:18),dp(12),dp(compact?7:12));title.setMaxLines(3);
        return new AlertDialog.Builder(host).setCustomTitle(title);
    }
    AlertDialog show(AlertDialog.Builder builder){AlertDialog dialog=builder.create();show(dialog);return dialog;}
    void show(AlertDialog dialog){
        dialog.show();
        Window w=dialog.getWindow();
        if(w!=null){w.setBackgroundDrawable(ForjaVisual.surface(host,0xff2c2c2c,3,0xff554b35));int width=host.getResources().getDisplayMetrics().widthPixels;w.setLayout(Math.max(1,Math.min(dp(520),(int)(width*.92f))),-2);w.setGravity(Gravity.CENTER);w.addFlags(android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND);w.setDimAmount(.56f);}
        for(int which:new int[]{DialogInterface.BUTTON_POSITIVE,DialogInterface.BUTTON_NEGATIVE,DialogInterface.BUTTON_NEUTRAL}){
            android.widget.Button b=dialog.getButton(which);if(b!=null){b.setTextColor(ForjaVisual.GOLD);b.setTextSize(compact?12:14);b.setAllCaps(true);}
        }
    }
    LinearLayout column(){LinearLayout l=new LinearLayout(host);l.setOrientation(LinearLayout.VERTICAL);return l;}
    TextView title(String s){TextView t=ForjaVisual.text(host,s,13,ForjaVisual.GOLD);t.setPadding(dp(14),dp(10),dp(14),dp(6));return t;}
    void property(LinearLayout panel,String key,String value){panel.addView(title(key));TextView t=ForjaVisual.text(host,value==null||value.isEmpty()?"—":value,compact?12:14,ForjaVisual.FG);t.setTextIsSelectable(true);t.setPadding(dp(14),0,dp(14),dp(8));panel.addView(t);}
    ScrollView scroll(LinearLayout panel){ScrollView s=new ScrollView(host);s.setFillViewport(false);s.addView(panel,new ScrollView.LayoutParams(-1,-2));return s;}
    void confirm(String title,String message,String action,Runnable accepted){
        show(builder(title).setMessage(message).setNegativeButton("Cancelar",null).setPositiveButton(action,(d,w)->accepted.run()));
    }
}
