package com.mxlfall.forja;

import android.app.Activity;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Common compact native screen for preferences, profile library and files. */
final class ForjaSectionPage {
    final Activity host;
    final LinearLayout root,body;
    private final int gold=0xffd4b66c,fg=0xfff1eee7,muted=0xffbcb9b1;
    ForjaSectionPage(Activity activity,String title,Runnable back){
        host=activity;root=new LinearLayout(host);root.setOrientation(LinearLayout.VERTICAL);root.setBackgroundColor(0xff111111);
        LinearLayout bar=new LinearLayout(host);bar.setGravity(Gravity.CENTER_VERTICAL);bar.setBackgroundColor(0xff151515);
        android.widget.FrameLayout arrow=new android.widget.FrameLayout(host);arrow.addView(ForjaVisual.icon(host,"back",gold),new android.widget.FrameLayout.LayoutParams(dp(23),dp(23),Gravity.CENTER));arrow.setContentDescription("Voltar");arrow.setFocusable(true);arrow.setOnClickListener(v->back.run());bar.addView(arrow,new LinearLayout.LayoutParams(dp(44),dp(44)));
        TextView name=text(title,16,fg);name.setTypeface(null,Typeface.BOLD);name.setMaxLines(1);bar.addView(name,new LinearLayout.LayoutParams(0,dp(44),1));root.addView(bar);
        ScrollView scroll=new ScrollView(host);scroll.setFillViewport(true);body=new LinearLayout(host);body.setOrientation(LinearLayout.VERTICAL);body.setPadding(dp(12),dp(8),dp(12),dp(8));scroll.addView(body);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));host.setContentView(root);
    }
    int dp(int x){return Math.round(x*host.getResources().getDisplayMetrics().density);}
    TextView text(String value,int size,int color){TextView t=new TextView(host);t.setText(value);t.setTextSize(size);t.setTextColor(color);t.setGravity(Gravity.CENTER_VERTICAL);return t;}
    void heading(String title){TextView t=text(title,12,gold);t.setTypeface(null,Typeface.BOLD);t.setPadding(dp(4),dp(12),0,dp(5));body.addView(t);}
    void note(String value){TextView t=text(value,12,muted);t.setPadding(dp(4),dp(8),dp(4),dp(8));body.addView(t);}
    void row(String title,String subtitle,Runnable run){
        LinearLayout line=new LinearLayout(host);line.setGravity(Gravity.CENTER_VERTICAL);line.setPadding(dp(8),dp(5),dp(8),dp(5));line.setMinimumHeight(dp(53));
        android.widget.ImageView ico=ForjaVisual.icon(host,ForjaVisual.rowIcon(title),gold);LinearLayout.LayoutParams ip=new LinearLayout.LayoutParams(dp(22),dp(22));ip.rightMargin=dp(14);line.addView(ico,ip);
        LinearLayout words=new LinearLayout(host);words.setOrientation(LinearLayout.VERTICAL);words.addView(text(title,15,fg));
        if(subtitle!=null&&!subtitle.isEmpty())words.addView(text(subtitle,12,muted));line.addView(words,new LinearLayout.LayoutParams(0,-2,1));
        if(run!=null){line.addView(ForjaVisual.icon(host,"chev",muted),new LinearLayout.LayoutParams(dp(18),dp(18)));line.setFocusable(true);line.setOnClickListener(v->run.run());}
        body.addView(line);View divider=new View(host);divider.setBackgroundColor(0xff292929);body.addView(divider,new LinearLayout.LayoutParams(-1,dp(1)));
    }
}
