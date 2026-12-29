package in.tvremote.core;
import java.util.*;
/** Turns off apps that only bring promos, store demos, logs or unused extras, and turns the same ones back on.
 *  Nothing is uninstalled. The names come from the app lists in https://github.com/Ansub/tv-detox (MIT), without everything a TV may need:
 *  HDMI and Live TV, settings, setup, keyboards, casting, voice, phone remote and the apps behind the remote's own buttons.
 *  The TV's home screen is changed too, but only when TV Detox's own one (com.ansub.tvhome) is installed, and never on Google TV, where some sets got stuck restarting. */
public final class Detox {
  public static final List<String> JUNK=Collections.unmodifiableList(Arrays.asList(
    "com.tcl.bootadservice","com.tcl.esticker","com.tcl.exhibit","com.tcl.bi","com.tcl.waterfall.overseas","com.tcl.messagebox","com.tcl.channelplus","com.tcl.tv.plus","com.tcl.interactive","com.tcl.logkit","com.tcl.repairguide","com.tcl.ocean.instructions","com.tcl.keyhelp","com.tcl.copydatatotv",
    "com.google.android.tvrecommendations","com.google.android.backdrop","com.google.android.feedback","com.google.android.tv.bugreportsender","com.google.android.videos","com.google.android.music","com.google.android.play.games","com.android.printspooler",
    "tv.samba.ssm.ui","fusion.android.tv.demo","com.mediatek.MtkDemo","com.heytap.tv.msgboard","com.oneplus.tv.userguide"));
  public static final String HOME="com.google.android.tvlauncher";
  private static final String PLAIN="com.ansub.tvhome",FILE="/data/local/tmp/tvremote-detox.txt";
  private static final String OFFS="f="+FILE+"; d=$(pm list packages -d) || exit 1; d=\" $(echo $d) \"; ";
  /** One line each: "on NAME" can be turned off, "mine NAME" was turned off by this button, "off NAME" was off already.
   *  Left out: apps Android always keeps running, the screensaver in use, and an app that saved the Wi-Fi (Android forgets the network with it). */
  public static final String GET=OFFS+"a=$(pm list packages) || exit 1; a=\" $(echo $a) \"; s=$(settings get secure screensaver_components); w=\" $(echo $(dumpsys wifi | grep -o 'cname=[^ ]*')) \"; "
    +"for p in "+String.join(" ",JUNK)+"; do case \"$a\" in *\" package:$p \"*) ;; *) continue;; esac; "
    +"case \"$d\" in *\" package:$p \"*) if grep -qx \"$p\" $f 2>/dev/null; then echo \"mine $p\"; else echo \"off $p\"; fi; continue;; esac; "
    +"case \"$s\" in *\"$p/\"*) continue;; esac; case \"$w\" in *\" cname=$p \"*) continue;; esac; "
    +"case \"$(dumpsys package $p | grep -m1 pkgFlags=)\" in *PERSISTENT*|'') continue;; esac; echo \"on $p\"; done; "
    +"case \"$a\" in *\" package:com.google.android.apps.tv.launcherx \"*) ;; *\" package:"+PLAIN+" \"*) p="+HOME+"; case \"$a\" in *\" package:$p \"*) "
    +"case \"$d\" in *\" package:$p \"*) grep -qx $p $f 2>/dev/null && echo \"mine $p\" || echo \"off $p\";; *) echo \"on $p\";; esac;; esac;; esac";
  /** Each name is saved on the TV before that app is turned off, so it can always be turned back on, from any phone. */
  public static String on(String names){StringBuilder b=new StringBuilder();for(String n:names.split(","))if(JUNK.contains(n))b.append(' ').append(n);boolean home=Arrays.asList(names.split(",")).contains(HOME);if(b.length()==0&&!home)throw new IllegalStateException("none");
    return "trap '' HUP PIPE; f="+FILE+"; "+(b.length()==0?"":"for p in"+b+"; do grep -qx \"$p\" $f 2>/dev/null || echo \"$p\" >> $f || exit 1; pm disable-user --user 0 $p >/dev/null 2>&1; echo .; done; ")+(home?PLAINHOME:"")+GET;}
  /** The old home screen stays off only if the TV then really answers with the new one. */
  private static final String PLAINHOME="p="+HOME+"; grep -qx $p $f 2>/dev/null || echo $p >> $f || exit 1; pm enable "+PLAIN+" >/dev/null 2>&1; cmd package set-home-activity "+PLAIN+"/.MainActivity >/dev/null 2>&1; pm disable-user --user 0 $p >/dev/null 2>&1; echo .; sleep 2; "
    +"case \"$(cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME | tail -n 1)\" in "+PLAIN+"/*) ;; *) pm enable $p >/dev/null 2>&1; cmd package set-home-activity $p/.MainActivity >/dev/null 2>&1;; esac; ";
  /** Only what this button turned off. A name stays saved until the TV confirms that the app is back. */
  public static final String OFF="trap '' HUP PIPE; f="+FILE+"; for p in $(cat $f 2>/dev/null); do pm enable $p >/dev/null 2>&1; echo .; [ $p != "+HOME+" ] || cmd package set-home-activity $p/.MainActivity >/dev/null 2>&1; done; "
    +OFFS+"k=; for p in $(cat $f 2>/dev/null); do case \"$d\" in *\" package:$p \"*) k=\"$k $p\";; esac; done; rm -f $f; for p in $k; do echo $p >> $f; done; "+GET;
}
