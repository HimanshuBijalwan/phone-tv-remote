package in.tvremote.core;
/** Turns the TV's own Private DNS setting to AdGuard's public ad-blocking server, and back to automatic. */
public final class AdFree {
  public static final String GET="[ \"$(settings get global private_dns_mode)\" = hostname ] && [ \"$(settings get global private_dns_specifier)\" = dns.adguard-dns.com ] && echo on || echo off";
  public static final String OFF="settings put global private_dns_mode opportunistic; echo off";
  /** Some networks block this kind of DNS, which would cut the TV off, so it is undone unless an ad address is really blocked.
   *  The address is a new made-up one each time: the TV remembers old answers, and only the ad-blocking server answers for a made-up one.
   *  It finishes by itself within about 20 seconds even if the phone goes away. */
  public static final String ON="trap '' HUP PIPE; if [ $(getprop ro.build.version.sdk) -lt 28 ]; then echo old; else settings put global private_dns_specifier dns.adguard-dns.com; settings put global private_dns_mode hostname; n=0; r=fail; "
    +"while [ $n -lt 4 ]; do sleep 2; echo .; if timeout 3 ping -c1 -W2 a$RANDOM$n.doubleclick.net 2>&1 | grep -qE '\\((127\\.0\\.0\\.1|0\\.0\\.0\\.0|::)\\)'; then r=on; break; fi; n=$((n+1)); done; [ $r = on ] || settings put global private_dns_mode opportunistic; echo $r; fi";
  public static String last(String out){String[] w=out.trim().split("\\s+");return w[w.length-1];}
}
