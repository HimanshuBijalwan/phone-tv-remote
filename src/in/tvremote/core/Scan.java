package in.tvremote.core;
import java.net.*; import java.security.cert.X509Certificate; import java.util.*; import java.util.concurrent.*; import javax.net.ssl.SSLSocket;
/** Finds TVs by asking each address on the phone's own Wi-Fi whether the remote port is open. Works where TV announcements get lost. */
public final class Scan {
  public interface Hit{void tv(String host,String name,String pin);}
  /** Home Wi-Fi and hotspot only; never the mobile network. */
  static boolean local(String nic){return nic.matches("(wlan|swlan|ap|softap|eth|en|br|wl)[a-z_]*\\d.*");}
  static List<String> around(String ip,int prefix){int a=0;for(String p:ip.split("\\."))a=a<<8|Integer.parseInt(p);prefix=Math.max(24,Math.min(30,prefix));int mask=-1<<(32-prefix),net=a&mask;List<String> o=new ArrayList<>();
    for(int i=1;i<~mask;i++){int x=net+i;if(x!=a)o.add((x>>>24)+"."+(x>>16&255)+"."+(x>>8&255)+"."+(x&255));}return o;}
  static Set<String> hosts()throws SocketException{Set<String> o=new LinkedHashSet<>();for(NetworkInterface n:Collections.list(NetworkInterface.getNetworkInterfaces()))if(n.isUp()&&!n.isLoopback()&&local(n.getName()))
      for(InterfaceAddress a:n.getInterfaceAddresses())if(a.getAddress() instanceof Inet4Address&&a.getAddress().isSiteLocalAddress())o.addAll(around(a.getAddress().getHostAddress(),a.getNetworkPrefixLength()));return o;}
  public static int run(final Identity id,final Hit hit)throws Exception{ExecutorService x=Executors.newFixedThreadPool(48);final java.util.concurrent.atomic.AtomicInteger n=new java.util.concurrent.atomic.AtomicInteger();
    try{for(final String h:hosts())x.execute(()->{try(Socket s=new Socket()){s.connect(new InetSocketAddress(h,6466),700);}catch(Exception e){return;}
        // Only the greeting: the TV shows a code when pairing starts, not here.
        try(SSLSocket s=id.connect(h,6467,null)){X509Certificate c=(X509Certificate)s.getSession().getPeerCertificates()[0];hit.tv(h,name(c.getSubjectX500Principal().getName("RFC1779",Collections.singletonMap("2.5.4.46","DNQ"))),Identity.fp(c));n.incrementAndGet();}catch(Exception e){}});
      x.shutdown();x.awaitTermination(15,TimeUnit.SECONDS);}finally{x.shutdownNow();}return n.get();}
  /** Subjects look like dnQualifier=product/device/MODEL, or CN=atvremote/product/device/MODEL/address on other TVs. */
  static String name(String subject){java.util.regex.Matcher m=java.util.regex.Pattern.compile("DNQ=\"?[^/,]*/[^/,]*/([^/,\"]+)").matcher(subject);if(m.find())return m.group(1).trim();
    m=java.util.regex.Pattern.compile("CN=\"?atvremote/[^/,]*/[^/,]*/([^/,\"]+)/").matcher(subject);return m.find()?m.group(1).trim():"Android TV";}
}
