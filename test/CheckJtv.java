package in.tvremote.core;
import java.io.*; import java.net.*;
/** Runs the channel client against a small fake server that answers like JioTV Go. */
public final class CheckJtv {
  static void eq(String what,Object want,Object got){if(!want.equals(got))throw new AssertionError(what+": wanted "+want+", got "+got);System.out.println("ok  "+what);}
  static String ask(String...answers)throws Exception{try(ServerSocket s=new ServerSocket(0,5,InetAddress.getByName("127.0.0.1"))){Thread t=new Thread(()->{try{for(String a:answers)try(Socket c=s.accept()){c.getInputStream().read(new byte[2000]);c.getOutputStream().write(a.getBytes("UTF-8"));}}catch(IOException e){}});t.start();
      Jtv.Reply r=Jtv.get("127.0.0.1",s.getLocalPort(),"/x");return r.code+" "+new String(r.body,"UTF-8");}}
  public static void run()throws Exception{
    eq("reply from the TV","200 हाँ",ask("HTTP/1.1 200 OK\r\nContent-Length: 9\r\n\r\nहाँ"));
    eq("redirect is a reply","302 ",ask("HTTP/1.1 302 Found\r\nLocation: /render\r\nContent-Length: 0\r\n\r\n"));
    for(String bad:new String[]{"HTTP/1.1 200 OK\r\nContent-Length: 90\r\n\r\nhalf","nonsense"})try{ask(bad);throw new AssertionError("accepted: "+bad);}catch(IOException e){System.out.println("ok  broken reply rejected");}
    eq("channel name cannot add a command",true,Jtv.play("173","A'; reboot; $(x)`y`\"","News","1,2").contains("--es id 173 --es name 'A reboot xy' --es tab News --es fav '1,2' 2>&1"));
    for(String[] b:new String[][]{{"1;reboot","",""},{"1","a b",""},{"1","","1';x"}})try{Jtv.play(b[0],"x",b[1],b[2]);throw new AssertionError("accepted: "+b[0]);}catch(IllegalStateException e){System.out.println("ok  bad channel, tab or favourites rejected");}
  }
}
