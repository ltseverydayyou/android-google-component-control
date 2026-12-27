package com.vyperia.componentcontrol;
import android.os.SystemClock;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

final class PackageCommands {
    static final Set<String> ALLOWED = new java.util.HashSet<>(Arrays.asList("com.google.android.safetycore", "com.google.android.verifier", "com.google.android.contactkeys"));
    static final int REMOVE=0, DISABLE=1, RESTORE=2, ENABLE=3;
    static String[] args(String pkg,int operation,int user) {
        if (!ALLOWED.contains(pkg) || user < 0 || user > 99999) throw new IllegalArgumentException("Invalid package or user");
        String u=Integer.toString(user);
        switch (operation) {
            case REMOVE: return new String[]{"/system/bin/pm","uninstall","--user",u,pkg};
            case DISABLE: return new String[]{"/system/bin/pm","disable-user","--user",u,pkg};
            case RESTORE: return new String[]{"/system/bin/cmd","package","install-existing","--user",u,pkg};
            case ENABLE: return new String[]{"/system/bin/pm","enable","--user",u,pkg};
            default: throw new IllegalArgumentException("Unsupported action");
        }
    }
    static String run(String... args) {
        Process process=null;
        try {
            process=new ProcessBuilder(args).redirectErrorStream(true).start();
            final Process readerProcess=process;
            final ByteArrayOutputStream out=new ByteArrayOutputStream();
            Thread reader=new Thread(()->{
                try(InputStream in=readerProcess.getInputStream()) {
                    byte[] b=new byte[2048]; int n;
                    while((n=in.read(b))!=-1) if(out.size()<8192) out.write(b,0,Math.min(n,8192-out.size()));
                } catch(Exception ignored) {}
            });
            reader.start();
            long until=SystemClock.elapsedRealtime()+15000;
            int code;
            while(true) {
                try {code=process.exitValue();break;}
                catch(IllegalThreadStateException pending) {
                    if(SystemClock.elapsedRealtime()>=until){process.destroy();return "ERROR: command timed out";}
                    SystemClock.sleep(30);
                }
            }
            reader.join(1000);
            String output=new String(out.toByteArray(),StandardCharsets.UTF_8).trim();
            return (code==0?"OK: ":"ERROR: ")+output;
        } catch(Exception e) {return "ERROR: "+e.getClass().getSimpleName()+": "+e.getMessage();}
        finally { if(process!=null) process.destroy(); }
    }
    static String root(String pkg,int operation,int user) {
        return run("su","-c",android.text.TextUtils.join(" ",args(pkg,operation,user)));
    }
    static boolean success(String result) {
        return result!=null && result.startsWith("OK:") && !result.toLowerCase(java.util.Locale.ROOT).contains("failure") && !result.toLowerCase(java.util.Locale.ROOT).contains("error:");
    }
}
