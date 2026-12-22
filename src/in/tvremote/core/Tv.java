package in.tvremote.core;
import java.io.*; import java.util.*; import javax.net.ssl.*;
/** Live remote connection. run() blocks until the link drops. */
public final class Tv {
  public interface Listener{void changed();void typing(String label);}
  private volatile SSLSocket s; private volatile long imeC,fieldC; private boolean hasC,hasF;
  public volatile boolean up,on; public volatile String app=""; public volatile int vol=-1; public volatile boolean muted;
  private final Listener l; public Tv(Listener l){this.l=l;}
  static final int FEATURES=1|2|4|32|64|512;
  public void run(Identity id,String host,String pin)throws Exception{
    long act=FEATURES;SSLSocket c=id.connect(host,6466,pin);s=c;hasC=hasF=false;imeC=fieldC=0;
    try{InputStream in=new BufferedInputStream(c.getInputStream());
      while(true){Map<Integer,Object> m=Pb.parse(Pb.readFrame(in));
        if(m.containsKey(1)){act&=Pb.n(Pb.sub(m,1),1);put(new Pb().msg(1,new Pb().num(1,act).msg(2,new Pb().num(3,1).str(4,"1").str(5,"atvremote").str(6,"1.0.0"))));}
        else if(m.containsKey(2))put(new Pb().msg(2,new Pb().num(1,act)));
        else if(m.containsKey(8)){put(new Pb().msg(9,new Pb().num(1,Pb.n(Pb.sub(m,8),1))));continue;}
        else if(m.containsKey(20)){Map<Integer,Object> i=Pb.sub(m,20),a=Pb.sub(i,1),t=Pb.sub(i,2);app=Pb.s(a,12);imeC=Pb.n(a,1);fieldC=Pb.n(t,1);hasC=imeC!=0;hasF=fieldC!=0;}
        else if(m.containsKey(22)){Map<Integer,Object> q=Pb.sub(m,22);if(q.containsKey(2)){fieldC=Pb.n(Pb.sub(q,2),1);hasF=true;l.typing(Pb.s(Pb.sub(q,2),6));}}
        else if(m.containsKey(21)){Map<Integer,Object> q=Pb.sub(m,21);if(!hasC)imeC=Pb.n(q,1);if(!hasF)fieldC=Pb.n(q,2);}
        else if(m.containsKey(50)){Map<Integer,Object> v=Pb.sub(m,50);vol=(int)Pb.n(v,7);muted=Pb.n(v,8)!=0;}
        else if(m.containsKey(40)){on=Pb.n(Pb.sub(m,40),1)!=0;up=true;}
        else continue;
        l.changed();}
    }finally{up=false;close();l.changed();}}
  private synchronized void put(Pb m)throws IOException{SSLSocket c=s;if(c==null)throw new IOException("offline");OutputStream o=c.getOutputStream();o.write(m.framed());o.flush();}
  private void ready()throws IOException{if(!up)throw new IOException("offline");}
  public void key(int code)throws IOException{ready();put(keyMsg(code));}
  /** Live typing: remove del characters, then add t. Plain keys work even in apps with their own on-screen keys. */
  public void type(int del,String t)throws IOException{for(int i=0;i<del&&i<300;i++)key(67);StringBuilder o=new StringBuilder();
    for(int i=0;i<t.length();){int c=t.codePointAt(i);i+=Character.charCount(c);int k=code(c);if(k==0)o.appendCodePoint(c);else{flush(o);key(k);}}flush(o);}
  private void flush(StringBuilder o)throws IOException{if(o.length()>0){text(o.toString());o.setLength(0);}}
  public static int code(int c){return c>='a'&&c<='z'?29+c-'a':c>='0'&&c<='9'?7+c-'0':c==' '?62:0;}
  public static Pb keyMsg(int code){return new Pb().msg(10,new Pb().num(1,code).num(2,3));}
  public void link(String url)throws IOException{ready();put(linkMsg(url));}
  /** Opens an app without debugging. Some TVs drop the remote link for a moment when they get this. */
  public void launch(String pkg)throws IOException{link("market://launch?id="+pkg);}
  public static Pb linkMsg(String url){return new Pb().msg(90,new Pb().str(1,url));}
  public void text(String t)throws IOException{ready();put(textMsg(t,imeC,fieldC));}
  public static Pb textMsg(String t,long c,long f){int n=t.codePointCount(0,t.length());return new Pb().msg(21,new Pb().num(1,c).num(2,f).msg(3,new Pb().num(1,1).msg(2,new Pb().num(1,n).num(2,n).str(3,t))));}
  public void close(){SSLSocket c=s;s=null;if(c!=null)try{c.close();}catch(IOException e){}}
}
