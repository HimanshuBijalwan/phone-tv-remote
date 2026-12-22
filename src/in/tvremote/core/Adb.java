package in.tvremote.core;
import java.io.*; import java.math.BigInteger; import java.net.*; import java.nio.*; import java.security.interfaces.RSAPublicKey; import java.util.*; import javax.crypto.Cipher;
/** One shell command per connection over the TV's USB-debugging port. Used only for fixed commands. */
public final class Adb {
  static final int CNXN=0x4e584e43,AUTH=0x48545541,OPEN=0x4e45504f,OKAY=0x59414b4f,CLSE=0x45534c43,WRTE=0x45545257;
  /** The TV has no open debugging port, so nothing was sent. */
  public static final class Off extends IOException{Off(){super("connect: debugging is off");}}
  public interface Ask{void allowOnTv();}
  private static void put(OutputStream o,int c,int a,int b,byte[] d)throws IOException{int sum=0;for(byte x:d)sum+=x&0xff;
    ByteBuffer h=ByteBuffer.allocate(24+d.length).order(ByteOrder.LITTLE_ENDIAN);h.putInt(c).putInt(a).putInt(b).putInt(d.length).putInt(sum).putInt(~c).put(d);o.write(h.array());o.flush();}
  private static final class M{int c,a,b;byte[] d;}
  private static M get(DataInputStream in)throws IOException{byte[] h=new byte[24];in.readFully(h);ByteBuffer q=ByteBuffer.wrap(h).order(ByteOrder.LITTLE_ENDIAN);M m=new M();m.c=q.getInt();m.a=q.getInt();m.b=q.getInt();int n=q.getInt();if(n<0||n>1<<20)throw new IOException("bad adb");m.d=new byte[n];in.readFully(m.d);return m;}
  static byte[] sign(Identity id,byte[] token)throws Exception{byte[] p={0x30,0x21,0x30,9,6,5,0x2b,0x0e,3,2,0x1a,5,0,4,0x14};byte[] x=Arrays.copyOf(p,p.length+token.length);System.arraycopy(token,0,x,p.length,token.length);
    Cipher c=Cipher.getInstance("RSA/ECB/PKCS1Padding");c.init(Cipher.ENCRYPT_MODE,id.key);return c.doFinal(x);}
  public static byte[] pub(RSAPublicKey k){BigInteger n=k.getModulus(),w=BigInteger.ONE.shiftLeft(32);ByteBuffer b=ByteBuffer.allocate(524).order(ByteOrder.LITTLE_ENDIAN);
    b.putInt(64).putInt(w.subtract(n.mod(w).modInverse(w)).intValue());le(b,n);le(b,BigInteger.ONE.shiftLeft(4096).mod(n));b.putInt(k.getPublicExponent().intValue());return b.array();}
  private static void le(ByteBuffer b,BigInteger v){byte[] m=Pairing.mag(v);for(int i=0;i<256;i++)b.put(i<m.length?m[m.length-1-i]:0);}
  public static String shell(Identity id,String host,String cmd,Ask ask)throws Exception{
    try(Socket s=new Socket()){try{s.connect(new InetSocketAddress(host,5555),2500);}catch(IOException e){throw new Off();}s.setSoTimeout(12000);DataInputStream in=new DataInputStream(new BufferedInputStream(s.getInputStream()));OutputStream o=s.getOutputStream();
      put(o,CNXN,0x01000000,4096,"host::\0".getBytes("UTF-8"));boolean signed=false,asked=false;M m;
      while((m=get(in)).c!=CNXN){if(m.c!=AUTH||m.a!=1)throw new IOException("adb auth");
        if(!signed){put(o,AUTH,2,0,sign(id,m.d));signed=true;}
        else if(!asked){asked=true;put(o,AUTH,3,0,(Base64.getEncoder().encodeToString(pub((RSAPublicKey)id.cert.getPublicKey()))+" phone-remote\0").getBytes("UTF-8"));s.setSoTimeout(60000);if(ask!=null)ask.allowOnTv();}
        else throw new IOException("adb denied");}
      s.setSoTimeout(20000);put(o,OPEN,1,0,("shell:"+cmd+"; echo \"#$?\"\0").getBytes("UTF-8"));int rid=0;ByteArrayOutputStream r=new ByteArrayOutputStream();
      while(true){m=get(in);if(m.c==OKAY)rid=m.a;else if(m.c==WRTE){r.write(m.d);put(o,OKAY,1,m.a,new byte[0]);}else if(m.c==CLSE){put(o,CLSE,1,m.a,new byte[0]);break;}}
      String t=r.toString("UTF-8").replace("\r","").trim();int i=t.lastIndexOf('#');if(i<0)throw new IOException("adb cut");
      if(!t.substring(i+1).equals("0"))throw new IOException("cmd failed: "+t);return t.substring(0,i).trim();}}
}
