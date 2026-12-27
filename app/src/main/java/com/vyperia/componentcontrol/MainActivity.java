package com.vyperia.componentcontrol;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ComponentName;
import android.content.Intent;
import android.content.ServiceConnection;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.IBinder;
import android.os.Process;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.Arrays;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import rikka.shizuku.Shizuku;

public final class MainActivity extends Activity {
    private static final int BG=0xff0c1520, CARD=0xff162534, EDGE=0xff2b4051, TEXT=0xffeff7fb, MUTED=0xff9aaebe, ACCENT=0xff55d5c2, AMBER=0xffffc16a, RED=0xffff8d91;
    private static final long VERSION=2147483647L;
    private static final String[] PACKAGES={"com.google.android.safetycore","com.google.android.verifier","com.google.android.contactkeys"};
    private static final String[] SHORT={"safetycore","verifier","contactkeys"};
    private static final String[] NAMES={"Android System SafetyCore","Android Developer Verifier","Android System Key Verifier"};
    private static final String[] INFO={
        "On-device sensitive-content classification. Removing it can disable supported content warnings in Google Messages.",
        "Checks developer registration for Android apps. Disabling it may affect install verification and security; Android can retain its system copy.",
        "Verifies contact encryption keys in supported messaging apps. Removing it can disable contact-key verification."};
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private LinearLayout body;
    private ScrollView scroll;
    private TextView backendLabel;
    private boolean busy, destroyed, rootMode, shizukuRequested, linking;
    private IPackageShell shell;
    private Shizuku.UserServiceArgs serviceArgs;
    private final Shizuku.OnRequestPermissionResultListener permission=(request,result)->runOnUiThread(()->{
        if(request==702&&result==PackageManager.PERMISSION_GRANTED) link();
        else if(request==702) {shizukuRequested=false; message("Shizuku permission declined."); refresh();}
    });
    private final Shizuku.OnBinderDeadListener binderDead=()->runOnUiThread(()->{shell=null;linking=false;refresh();});
    private final ServiceConnection connection=new ServiceConnection(){
        @Override public void onServiceConnected(ComponentName n,IBinder b){if(destroyed)return; shell=IPackageShell.Stub.asInterface(b);linking=false;rootMode=false;refresh();}
        @Override public void onServiceDisconnected(ComponentName n){shell=null;linking=false;refresh();}
    };
    private enum State { ABSENT, REMOVED, DISABLED, INSTALLED, PLACEHOLDER, OTHER }
    private static final class Status {
        State state; boolean system, userDisabled; long version; String source;
        Status(State s,boolean sys,long v,String p){state=s;system=sys;version=v;source=p;}
    }
    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        serviceArgs=new Shizuku.UserServiceArgs(new ComponentName(this,PackageShell.class)).processNameSuffix("package_control").tag("component-control").daemon(false).version(1);
        Shizuku.addRequestPermissionResultListener(permission);
        Shizuku.addBinderDeadListener(binderDead);
        refresh();
    }
    @Override public void onResume(){super.onResume();if(!busy)refresh();}
    @Override public void onDestroy(){
        destroyed=true;
        Shizuku.removeRequestPermissionResultListener(permission);
        Shizuku.removeBinderDeadListener(binderDead);
        if(shell!=null||linking)try{Shizuku.unbindUserService(serviceArgs,connection,true);}catch(Exception ignored){}
        worker.shutdownNow();
        super.onDestroy();
    }
    private int dp(float v){return Math.round(v*getResources().getDisplayMetrics().density);}
    private GradientDrawable shape(int color,int border,int radius){
        GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));if(border!=0)d.setStroke(dp(1),border);return d;
    }
    private TextView text(String value,int sp,int color,boolean bold){
        TextView t=new TextView(this);t.setText(value);t.setTextColor(color);t.setTextSize(sp);t.setFontFeatureSettings("kern");if(bold)t.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));t.setIncludeFontPadding(false);return t;
    }
    private LinearLayout column(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    private LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    private void add(LinearLayout parent,View child,int margin){
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(margin);parent.addView(child,lp);
    }
    private TextView button(String label,boolean primary,Runnable work){
        TextView t=text(label,13,primary?BG:TEXT,true);t.setGravity(Gravity.CENTER);t.setMinHeight(dp(44));t.setPadding(dp(9),dp(8),dp(9),dp(8));
        t.setBackground(shape(primary?ACCENT:0xff213546,primary?0:EDGE,9));t.setClickable(!busy);t.setEnabled(!busy);t.setAlpha(busy?.55f:1);t.setOnClickListener(v->{if(!busy)work.run();});return t;
    }
    private void pair(LinearLayout parent,TextView a,TextView b){
        LinearLayout r=row();LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1);p.rightMargin=dp(6);r.addView(a,p);r.addView(b,new LinearLayout.LayoutParams(0,-2,1));add(parent,r,9);
    }
    private void message(String s){if(!destroyed)Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
    private PackageInfo packageInfo(String p){
        int flags=PackageManager.MATCH_UNINSTALLED_PACKAGES|(Build.VERSION.SDK_INT>=28?PackageManager.GET_SIGNING_CERTIFICATES:PackageManager.GET_SIGNATURES);
        try{return getPackageManager().getPackageInfo(p,flags);}catch(PackageManager.NameNotFoundException e){return null;}
    }
    private Signature[] signatures(PackageInfo p){
        if(p==null)return null;
        return Build.VERSION.SDK_INT>=28 && p.signingInfo!=null?p.signingInfo.getApkContentsSigners():p.signatures;
    }
    private boolean ownSigner(PackageInfo p){
        Signature[] a=signatures(p),b=signatures(packageInfo(getPackageName()));
        return a!=null&&b!=null&&a.length==1&&b.length==1&&a[0].equals(b[0]);
    }
    private Status status(int i){
        PackageInfo p=packageInfo(PACKAGES[i]);
        if(p==null||p.applicationInfo==null)return new Status(State.ABSENT,false,0,"");
        ApplicationInfo a=p.applicationInfo;
        boolean system=(a.flags&(ApplicationInfo.FLAG_SYSTEM|ApplicationInfo.FLAG_UPDATED_SYSTEM_APP))!=0;
        long v=Build.VERSION.SDK_INT>=28?p.getLongVersionCode():p.versionCode;
        boolean installed=(a.flags&ApplicationInfo.FLAG_INSTALLED)!=0;
        boolean enabled=a.enabled;
        if(!installed){
            Status result=new Status(State.REMOVED,system,v,a.sourceDir);
            try {
                int setting=getPackageManager().getApplicationEnabledSetting(PACKAGES[i]);
                result.userDisabled=setting==PackageManager.COMPONENT_ENABLED_STATE_DISABLED||setting==PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER;
            } catch(Exception ignored) {}
            return result;
        }
        if(v==VERSION&&ownSigner(p))return new Status(State.PLACEHOLDER,system,v,a.sourceDir);
        if(v>=2000000000L&&!system)return new Status(State.OTHER,false,v,a.sourceDir);
        return new Status(enabled?State.INSTALLED:State.DISABLED,system,v,a.sourceDir);
    }
    private boolean privileged(){try{return rootMode||(shell!=null&&shell.asBinder().isBinderAlive());}catch(Exception e){return rootMode;}}
    private String mode(){return busy?"Working...":rootMode?"Root connected":privileged()?"Shizuku connected":linking?"Connecting to Shizuku...":"Standard Android mode";}
    private void refresh(){
        if(destroyed)return;
        int previous=scroll==null?0:scroll.getScrollY();
        scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(BG);scroll.setClipToPadding(false);
        body=column();body.setPadding(dp(18),dp(20),dp(18),dp(25));scroll.addView(body,new ScrollView.LayoutParams(-1,-2));
        setContentView(scroll);
        if(Build.VERSION.SDK_INT>=30)scroll.setOnApplyWindowInsetsListener((v,insets)->{
            android.graphics.Insets bars=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
            v.setPadding(bars.left,bars.top,bars.right,bars.bottom);return insets;
        });
        add(body,text("VYPERIA  /  DEVICE TOOLS",11,ACCENT,true),0);
        add(body,text("Component Control",29,TEXT,true),8);
        add(body,text("Manage three optional Google components. No background services or monitoring.",14,MUTED,false),9);
        LinearLayout access=column();access.setPadding(dp(14),dp(13),dp(14),dp(13));access.setBackground(shape(CARD,EDGE,13));
        backendLabel=text(mode(),14,privileged()?ACCENT:MUTED,true);add(access,backendLabel,0);
        pair(access,button("Use Root",false,this::authorizeRoot),button("Use Shizuku",false,this::authorizeShizuku));
        add(access,button("Standard mode / Refresh",false,()->{rootMode=false;disconnectShizuku();refresh();}),8);
        add(body,access,18);
        for(int i=0;i<PACKAGES.length;i++)card(i,status(i));
        add(body,text("Placeholders are inert, signed independently, and have version code 2147483647. They cannot replace an existing Google-signed system package. OEM updates may restore removed components.",12,MUTED,false),18);
        add(body,button("Refresh package status",false,this::refresh),14);
        scroll.post(()->{if(scroll!=null)scroll.scrollTo(0,previous);});
    }
    private void card(int i,Status s){
        LinearLayout box=column();box.setPadding(dp(15),dp(15),dp(15),dp(15));box.setBackground(shape(CARD,EDGE,12));
        LinearLayout top=row();
        TextView title=text(NAMES[i],16,TEXT,true);top.addView(title,new LinearLayout.LayoutParams(0,-2,1));
        String state;int tint;
        switch(s.state){
            case PLACEHOLDER: state="PLACEHOLDER";tint=ACCENT;break;
            case ABSENT: state="ABSENT";tint=ACCENT;break;
            case REMOVED: state=s.userDisabled?"REMOVED + DISABLED":"REMOVED FOR USER";tint=AMBER;break;
            case DISABLED: state="DISABLED";tint=AMBER;break;
            case OTHER: state="OTHER HIGH VERSION";tint=AMBER;break;
            default: state="INSTALLED";tint=RED;
        }
        TextView chip=text(state,10,tint,true);chip.setPadding(dp(6),dp(5),dp(6),dp(5));chip.setBackground(shape(0xff102130,0,5));top.addView(chip);
        add(box,top,0);
        add(box,text(PACKAGES[i],11,MUTED,false),6);
        if(s.version>0)add(box,text("Version "+s.version+(s.system?"  |  System package":""),12,MUTED,false),7);
        add(box,text(INFO[i],13,MUTED,false),11);
        switch(s.state){
            case ABSENT:
                pair(box,button("Install placeholder",true,()->install(i)),button("Original on Play",false,()->original(i)));break;
            case REMOVED:
                add(box,text(s.userDisabled?"Removed and explicitly disabled for this user. System updates can still change this state.":"Original package record remains. You may try a placeholder, but Android normally rejects a different signing certificate.",12,AMBER,false),9);
                pair(box,button("Install placeholder",true,()->install(i)),button("Disable for user",false,()->disable(i)));
                pair(box,button("Restore original",false,()->restore(i)),button("App details",false,()->settings(i)));break;
            case DISABLED:
                add(box,text("Disabled for this user. The original package still occupies its package name.",12,AMBER,false),9);
                pair(box,button("Uninstall",true,()->remove(i)),button("Enable / Restore",false,()->restore(i)));break;
            case PLACEHOLDER:
                add(box,text("Verified Vyperia signing certificate. No code, permissions or launcher.",12,ACCENT,false),9);
                pair(box,button("Uninstall placeholder",false,()->remove(i)),button("App details",false,()->settings(i)));break;
            case OTHER:
                add(box,text("This high-version package has a different signing certificate. It may be an older placeholder; verify it before removing.",12,AMBER,false),9);
                pair(box,button("Uninstall",true,()->remove(i)),button("App details",false,()->settings(i)));break;
            default:
                pair(box,button("Uninstall",true,()->remove(i)),button("Disable",false,()->disable(i)));break;
        }
        add(body,box,13);
    }
    private void confirm(String title,String detail,Runnable action){
        new AlertDialog.Builder(this).setTitle(title).setMessage(detail).setNegativeButton("Cancel",null).setPositiveButton("Continue",(d,w)->action.run()).show();
    }
    private void authorizeRoot(){
        busy=true;refresh();
        worker.execute(()->{String result=PackageCommands.run("su","-c","id -u");runOnUiThread(()->{
            busy=false;rootMode=result.trim().equals("OK: 0");if(rootMode)disconnectShizuku();message(rootMode?"Root connected":"Root unavailable or denied");refresh();
        });});
    }
    private void authorizeShizuku(){
        try{
            if(!Shizuku.pingBinder()){message("Start Shizuku first.");return;}
            shizukuRequested=true;
            if(Shizuku.checkSelfPermission()!=PackageManager.PERMISSION_GRANTED){Shizuku.requestPermission(702);return;}
            link();
        }catch(Exception e){message("Shizuku unavailable: "+e.getMessage());}
    }
    private void link(){
        if(destroyed||linking||(shell!=null&&shell.asBinder().isBinderAlive()))return;
        linking=true;refresh();
        try{Shizuku.bindUserService(serviceArgs,connection);}
        catch(Exception e){linking=false;message("Unable to connect Shizuku");refresh();}
        new android.os.Handler(getMainLooper()).postDelayed(()->{if(linking){disconnectShizuku();message("Shizuku connection timed out");refresh();}},12000);
    }
    private void disconnectShizuku(){
        if(shell!=null||linking)try{Shizuku.unbindUserService(serviceArgs,connection,true);}catch(Exception ignored){}
        shell=null;linking=false;shizukuRequested=false;
    }
    private String command(int i,int op){
        try{
            if(rootMode)return PackageCommands.root(PACKAGES[i],op,Process.myUid()/100000);
            if(shell!=null&&shell.asBinder().isBinderAlive())return shell.perform(PACKAGES[i],op);
            return "ERROR: no privileged backend";
        }catch(Exception e){return "ERROR: "+e.getMessage();}
    }
    private void runAction(int i,int op,boolean fallback){
        busy=true;refresh();
        worker.execute(()->{
            String result=command(i,op);
            boolean fell=false;
            if(fallback){ android.os.SystemClock.sleep(120);
                Status now=status(i);
                if(now.state==State.INSTALLED){String second=command(i,PackageCommands.DISABLE);result=result+"\nDisable fallback: "+second;fell=true;}
            }
            if(op==PackageCommands.RESTORE&&PackageCommands.success(result))result=result+"\n"+command(i,PackageCommands.ENABLE);
            final String output=result;
            final boolean usedFallback=fell;
            runOnUiThread(()->{
                busy=false;if(destroyed)return;refresh();
                Status now=status(i);
                String verified=now.state==State.ABSENT?"Package absent. Placeholder installation is available.":now.state==State.REMOVED?(now.userDisabled?"Removed and explicitly disabled for this Android user; package remains on the device.":"Removed for this Android user; package remains on the device."):now.state==State.DISABLED?"Package disabled.":now.state==State.INSTALLED?"Original package installed and enabled.":"Current status: "+now.state;
                new AlertDialog.Builder(this).setTitle(usedFallback?"Uninstall / disable result":"Package action result").setMessage(verified+"\n\n"+output).setPositiveButton("OK",null).show();
            });
        });
    }
    private void remove(int i){
        confirm("Uninstall "+NAMES[i]+"?","This removes the package for your current Android user and may delete its data. If Android refuses removal, privileged mode will try disabling it instead.\n\n"+INFO[i],()->{
            if(privileged())runAction(i,PackageCommands.REMOVE,true);
            else {try{startActivity(new Intent(Intent.ACTION_DELETE,Uri.parse("package:"+PACKAGES[i])));}catch(Exception e){settings(i);}}
        });
    }
    private void disable(int i){
        confirm("Disable "+NAMES[i]+"?",INFO[i]+"\n\nRequest Android to persist an explicit disabled state for your current user. This survives ordinary reboots, but a system update or administrator may undo it.",()->{
            if(privileged())runAction(i,PackageCommands.DISABLE,false);
            else if(status(i).state==State.REMOVED) new AlertDialog.Builder(this).setTitle("Choose access method").setMessage("Android Settings cannot reliably disable a package already removed for your user. Connect Shizuku or Root, then tap Disable for user again.").setNegativeButton("App details",(d,w)->settings(i)).setNeutralButton("Shizuku",(d,w)->authorizeShizuku()).setPositiveButton("Root",(d,w)->authorizeRoot()).show();
            else settings(i);
        });
    }
    private void restore(int i){
        confirm("Restore original component?","Restore or enable the existing Google package for your current Android user.",()->{
            Status current=status(i);
            if(privileged())runAction(i,current.state==State.REMOVED?PackageCommands.RESTORE:PackageCommands.ENABLE,false);
            else if(current.state==State.REMOVED)original(i);else settings(i);
        });
    }
    private void settings(int i){
        try{startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+PACKAGES[i])));}catch(Exception e){message("Android app details unavailable");}
    }
    private void original(int i){
        try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("market://details?id="+PACKAGES[i])));}catch(Exception e){
            try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://play.google.com/store/apps/details?id="+PACKAGES[i])));}catch(Exception ignored){message("No app store or browser available");}
        }
    }
    private void install(int i){
        State state=status(i).state; if(state!=State.ABSENT&&state!=State.REMOVED){refresh();message("Remove the installed package first.");return;}
        confirm("Install empty placeholder?","This replaces no Google code. The empty APK uses "+PACKAGES[i]+", independent signing and maximum version code. "+(state==State.REMOVED?"The original package record remains; Android will normally reject the mismatched signature. No signature checks will be bypassed. ":"Android may still refuse installation on locked or managed devices. ")+INFO[i],()->{
            if(Build.VERSION.SDK_INT>=26&&!getPackageManager().canRequestPackageInstalls()){
                try{startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:"+getPackageName())));message("Allow installs from this app, then tap Install placeholder again.");}catch(Exception e){message("Unknown-source installs unavailable.");}return;
            }
            try{
                Uri uri=Uri.parse("content://"+getPackageName()+".packages/"+SHORT[i]+".apk");
                Intent intent=new Intent(Intent.ACTION_VIEW).setDataAndType(uri,"application/vnd.android.package-archive").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                intent.setClipData(android.content.ClipData.newRawUri("Placeholder APK",uri));
                startActivity(intent);
            }catch(Exception e){message("Android package installer unavailable: "+e.getMessage());}
        });
    }
}
