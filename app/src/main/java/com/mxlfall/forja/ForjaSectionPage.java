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
    final LinearLayout root,body,bar;
    final boolean compact;
    private final int gold=0xffd4b66c,fg=0xfff1eee7,muted=0xffbcb9b1;
    ForjaSectionPage(Activity activity,String title,Runnable back){
        host=activity;android.content.res.Configuration c=host.getResources().getConfiguration();compact=ForjaLibraryGeometry.compact(c.screenWidthDp,c.screenHeightDp);root=new LinearLayout(host);root.setOrientation(LinearLayout.VERTICAL);root.setBackgroundColor(0xff111111);
        bar=new LinearLayout(host);bar.setGravity(Gravity.CENTER_VERTICAL);bar.setBackgroundColor(0xff151515);
        android.widget.FrameLayout arrow=new android.widget.FrameLayout(host);arrow.addView(ForjaVisual.icon(host,"back",gold),new android.widget.FrameLayout.LayoutParams(dp(23),dp(23),Gravity.CENTER));arrow.setContentDescription("Voltar");arrow.setFocusable(true);arrow.setOnClickListener(v->back.run());bar.addView(arrow,new LinearLayout.LayoutParams(dp(compact?34:44),dp(compact?34:45)));
        TextView name=text(title,compact?14:16,gold);name.setTypeface(null,Typeface.NORMAL);name.setSingleLine();name.setEllipsize(android.text.TextUtils.TruncateAt.END);bar.addView(name,new LinearLayout.LayoutParams(0,dp(compact?34:45),1));root.addView(bar);View rule=new View(host);rule.setBackgroundColor(0xff554b35);root.addView(rule,new LinearLayout.LayoutParams(-1,dp(1)));
        ScrollView scroll=new ScrollView(host);scroll.setFillViewport(true);body=new LinearLayout(host);body.setOrientation(LinearLayout.VERTICAL);body.setPadding(0,0,0,dp(8));scroll.addView(body);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));host.setContentView(root);
    }
    void scopes(int active,String context,boolean hasGames,Runnable general,Runnable console,Runnable game){
        LinearLayout tabs=new LinearLayout(host);tabs.setGravity(Gravity.CENTER_VERTICAL);
        String[] labels={"Gerais","Console","Jogo"};Runnable[] actions={general,console,game};
        for(int i=0;i<3;i++){
            final int index=i;boolean enabled=i!=2||hasGames;
            LinearLayout cell=new LinearLayout(host);cell.setOrientation(LinearLayout.VERTICAL);TextView name=text(labels[i],compact?11:13,!enabled?0xff666666:i==active?gold:muted);name.setGravity(Gravity.CENTER);
            cell.addView(name,new LinearLayout.LayoutParams(-1,dp(compact?31:38)));View underline=new View(host);underline.setBackgroundColor(i==active?gold:0xff151515);cell.addView(underline,new LinearLayout.LayoutParams(-1,dp(2)));
            cell.setContentDescription(labels[i]);cell.setSelected(i==active);cell.setEnabled(enabled);cell.setFocusable(enabled);if(enabled)cell.setOnClickListener(v->actions[index].run());tabs.addView(cell,new LinearLayout.LayoutParams(0,-2,1));
        }
        if(compact){int width=Math.min(330,Math.max(150,host.getResources().getConfiguration().screenWidthDp*42/100));bar.addView(tabs,new LinearLayout.LayoutParams(dp(width),-2));}
        else{tabs.setBackgroundColor(0xff151515);root.addView(tabs,2,new LinearLayout.LayoutParams(-1,-2));TextView label=text(context,11,muted);label.setPadding(dp(12),dp(5),dp(12),dp(5));root.addView(label,3,new LinearLayout.LayoutParams(-1,-2));}
    }
    int dp(int x){return Math.round(x*host.getResources().getDisplayMetrics().density);}
    TextView text(String value,int size,int color){TextView t=new TextView(host);t.setText(value);t.setTextSize(size);t.setTextColor(color);t.setGravity(Gravity.CENTER_VERTICAL);return t;}
    void heading(String title){TextView t=text(title,compact?12:13,gold);t.setTypeface(null,Typeface.NORMAL);t.setBackgroundColor(0xff292929);t.setPadding(dp(compact?12:16),dp(compact?7:18),dp(16),dp(compact?4:8));body.addView(t);}
    void note(String value){TextView t=text(value,12,muted);t.setPadding(dp(16),dp(8),dp(16),dp(8));body.addView(t);}
    void row(String title,String subtitle,Runnable run){
        LinearLayout line=new LinearLayout(host);line.setGravity(Gravity.CENTER_VERTICAL);line.setPadding(dp(compact?12:16),dp(compact?6:14),dp(compact?12:16),dp(compact?6:14));line.setMinimumHeight(dp(compact?38:57));
        android.widget.ImageView ico=ForjaVisual.icon(host,ForjaVisual.rowIcon(title),gold);LinearLayout.LayoutParams ip=new LinearLayout.LayoutParams(dp(compact?18:22),dp(compact?18:22));ip.rightMargin=dp(compact?10:19);line.addView(ico,ip);
        LinearLayout words=new LinearLayout(host);words.setOrientation(LinearLayout.VERTICAL);words.addView(text(title,compact?13:16,fg));
        if(subtitle!=null&&!subtitle.isEmpty()){TextView detail=text(subtitle,compact?11:13,muted);detail.setPadding(0,dp(compact?2:4),0,0);words.addView(detail);}line.addView(words,new LinearLayout.LayoutParams(0,-2,1));
        if(run!=null){line.addView(ForjaVisual.icon(host,"chev",muted),new LinearLayout.LayoutParams(dp(18),dp(18)));line.setBackground(ForjaVisual.press(host,ForjaVisual.BG,0,0));line.setFocusable(true);line.setOnClickListener(v->run.run());}
        body.addView(line);View divider=new View(host);divider.setBackgroundColor(0xff292929);body.addView(divider,new LinearLayout.LayoutParams(-1,dp(1)));
    }
}
