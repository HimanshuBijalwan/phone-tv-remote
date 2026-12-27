package in.tvremote.core;
import java.io.*; import java.net.*;
/** Talks to the JioTV Go app's own server on the TV. Plain HTTP inside the home Wi-Fi, never beyond the TV. */
public final class Jtv {
  public static final String APP="com.skylake.skytv.jgorunner"; static final int PORT=5350;
  public static final class Reply{public final int code;public final byte[] body;Reply(int c,byte[] b){code=c;body=b;}}
  public static boolean up(String host){try(Socket s=new Socket()){s.connect(new InetSocketAddress(host,PORT),1500);return true;}catch(IOException e){return false;}}
  public static Reply get(String host,String path)throws IOException{return get(host,PORT,path);}
  static Reply get(String host,int port,String path)throws IOException{try(Socket s=new Socket()){s.connect(new InetSocketAddress(host,port),2500);s.setSoTimeout(15000);
      s.getOutputStream().write(("GET "+path+" HTTP/1.0\r\nHost: "+host+"\r\nConnection: close\r\n\r\n").getBytes("US-ASCII"));
      ByteArrayOutputStream o=new ByteArrayOutputStream();InputStream in=s.getInputStream();byte[] b=new byte[16384];for(int n;(n=in.read(b))>0;){o.write(b,0,n);if(o.size()>4<<20)throw new IOException("too big");}
      return parse(o.toByteArray());}}
  static Reply parse(byte[] r)throws IOException{String h=new String(r,"ISO-8859-1");int e=h.indexOf("\r\n\r\n");if(e<0||!h.matches("(?s)HTTP/1\\.[01] \\d{3}.*"))throw new IOException("bad reply");
    String head=h.substring(0,e).toLowerCase(java.util.Locale.ROOT);java.util.regex.Matcher m=java.util.regex.Pattern.compile("content-length: *(\\d+)").matcher(head);int have=r.length-e-4;
    if(head.contains("transfer-encoding")||m.find()&&Long.parseLong(m.group(1))!=have)throw new IOException("cut short");return new Reply(Integer.parseInt(h.substring(9,12)),java.util.Arrays.copyOfRange(r,e+4,r.length));}
  /** "" when the channel opens, "plan" when Jio says the plan does not cover it, else "jtvno". A refusal can be momentary, so it asks twice. */
  public static String check(String host,String id)throws Exception{for(int i=0;;i++){Reply r=get(host,"/live/mpd/"+id);if(r.code>=400&&!new String(r.body,"UTF-8").contains("No eligible plan"))r=get(host,"/live/"+id+".m3u8");if(r.code/100==3||r.code==200)return "";
      if(new String(r.body,"UTF-8").contains("No eligible plan"))return "plan";if(i==1)return "jtvno";Thread.sleep(800);}}
  /** Opens the channel in our own HD player when it is on the TV, else the light stream in whichever video player the TV has. */
  public static String play(String id,String name,String tab,String fav){if(!id.matches("\\d{1,7}"))throw new IllegalStateException("channel");
    if(!tab.matches("[A-Za-z]{0,12}")||!fav.matches("[0-9,]{0,200}"))throw new IllegalStateException("channel");name="'"+name.replaceAll("[^A-Za-z0-9 .+&-]","")+"'";return "if pm path in.tvremote.player >/dev/null 2>&1; then am start -n in.tvremote.player/.Play --es id "+id+" --es name "+name+(tab.isEmpty()?"":" --es tab "+tab)+" --es fav '"+fav+"'"+
      " 2>&1; else am start -f 0x10008000 -a android.intent.action.VIEW -d http://127.0.0.1:"+PORT+"/live/"+id+".m3u8 -t application/vnd.apple.mpegurl --es android.intent.extra.TITLE "+name+" 2>&1; fi; true";}
  /** Our player goes back to the channel before; it must be on the TV, in a version that knows this. */
  public static final String LAST="pm path in.tvremote.player >/dev/null 2>&1 && am start -n in.tvremote.player/.Play --ez last true 2>&1 || echo Error",
    NOW="cat /sdcard/Android/data/in.tvremote.player/files/now 2>/dev/null; true";
}
