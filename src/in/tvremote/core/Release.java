package in.tvremote.core;
import java.io.*; import java.net.*; import java.util.regex.*;
/** Finds and downloads the newest released APK. Only plain HTTPS requests to GitHub; nothing about the user is sent. */
public final class Release {
  static final String REPO="https://github.com/HimanshuBijalwan/phone-tv-remote/releases/";
  public interface Progress{void percent(int p);}
  /** The version behind "latest", for example 1.5. GitHub answers with a redirect to its tag. */
  public static String latest()throws IOException{HttpURLConnection c=open(REPO+"latest?t="+System.currentTimeMillis()); // GitHub can repeat an old answer for the plain address
    c.setInstanceFollowRedirects(false);c.setRequestMethod("HEAD");
    try{c.getResponseCode();String v=version(c.getHeaderField("Location"));if(v==null)throw new IOException("no release");return v;}finally{c.disconnect();}}
  static String version(String url){if(url==null)return null;Matcher m=Pattern.compile("/releases/tag/v(\\d{1,4}(\\.\\d{1,4}){1,3})$").matcher(url);return m.find()?m.group(1):null;}
  public static boolean newer(String a,String b){String[] x=a.split("\\."),y=b.split("\\.");for(int i=0;i<Math.max(x.length,y.length);i++){int p=i<x.length?Integer.parseInt(x[i]):0,q=i<y.length?Integer.parseInt(y[i]):0;if(p!=q)return p>q;}return false;}
  public static long download(String v,OutputStream o,Progress g)throws IOException{HttpURLConnection c=open(REPO+"download/v"+v+"/TV-Remote.apk");
    try{if(c.getResponseCode()!=200)throw new IOException("http "+c.getResponseCode());long size=c.getContentLengthLong(),done=0;int last=-1;byte[] b=new byte[16384];
      try(InputStream in=c.getInputStream()){for(int n;(n=in.read(b))>0;){o.write(b,0,n);done+=n;int p=size>0?(int)(done*100/size):0;if(p!=last)g.percent(last=p);}}
      if(size>0&&done!=size)throw new IOException("cut short");return done;}finally{c.disconnect();}}
  private static HttpURLConnection open(String u)throws IOException{HttpURLConnection c=(HttpURLConnection)new URL(u).openConnection();c.setConnectTimeout(10000);c.setReadTimeout(20000);c.setRequestProperty("User-Agent","phone-tv-remote");return c;}
}
