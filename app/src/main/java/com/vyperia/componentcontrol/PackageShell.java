package com.vyperia.componentcontrol;
import android.content.Context;
import android.os.Binder;

public final class PackageShell extends IPackageShell.Stub {
    private final int appUid,user;
    public PackageShell(Context context) {
        if(!"com.vyperia.componentcontrol".equals(context.getPackageName())) throw new SecurityException("Invalid context");
        appUid=context.getApplicationInfo().uid;
        user=appUid/100000;
    }
    private void check() {if(Binder.getCallingUid()!=appUid) throw new SecurityException("Unauthorized caller");}
    @Override public String perform(String pkg,int operation) {
        check();
        return PackageCommands.run(PackageCommands.args(pkg,operation,user));
    }
    @Override public void destroy(){check();System.exit(0);}
}
