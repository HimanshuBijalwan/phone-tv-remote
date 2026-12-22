package in.tvremote.app;
import android.app.PendingIntent; import android.content.*; import android.content.pm.PackageInstaller; import android.os.Build;
import in.tvremote.core.Release; import java.io.*;
/** Hands a downloaded update to Android's installer. Android asks the user, and accepts it only with the same signing key. */
public class Update extends BroadcastReceiver {
  interface Failed{void why(String r);}
  static volatile Failed failed;
  static void install(Context c,String v,Release.Progress g)throws Exception{PackageInstaller pi=c.getPackageManager().getPackageInstaller();
    PackageInstaller.SessionParams sp=new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);sp.setAppPackageName(c.getPackageName());
    int id=pi.createSession(sp);boolean ok=false;
    try(PackageInstaller.Session s=pi.openSession(id)){try(OutputStream o=s.openWrite("app",0,-1)){Release.download(v,o,g);s.fsync(o);}
      // The installer adds its result to this intent, so it has to be mutable (1<<25 is FLAG_MUTABLE); it names this private receiver only.
      int f=PendingIntent.FLAG_UPDATE_CURRENT|(Build.VERSION.SDK_INT>=31?1<<25:0);
      s.commit(PendingIntent.getBroadcast(c,id,new Intent(c,Update.class),f).getIntentSender());ok=true;}
    finally{if(!ok)try{pi.abandonSession(id);}catch(Exception e){}}}
  public void onReceive(Context c,Intent i){int s=i.getIntExtra(PackageInstaller.EXTRA_STATUS,PackageInstaller.STATUS_FAILURE);Failed f=failed;
    if(s==PackageInstaller.STATUS_PENDING_USER_ACTION){Intent ask=i.getParcelableExtra(Intent.EXTRA_INTENT);try{c.startActivity(ask.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));}catch(Exception e){if(f!=null)f.why("install");}}
    else if(s!=PackageInstaller.STATUS_SUCCESS&&f!=null)f.why(s==PackageInstaller.STATUS_FAILURE_ABORTED?"cancel":"install");}
}
