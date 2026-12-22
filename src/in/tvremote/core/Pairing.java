package in.tvremote.core;
import java.math.BigInteger; import java.security.MessageDigest; import java.security.interfaces.RSAPublicKey; import java.util.*; import javax.net.ssl.SSLSocket;
/** start() makes the TV show a 6 character code, finish(code) returns the TV's pin. */
public final class Pairing {
  private final Identity id; private final SSLSocket s;
  private static Pb msg(){return new Pb().num(1,2).num(2,200);}
  public Pairing(Identity id,String host)throws Exception{this.id=id;s=id.connect(host,6467,null);
    try{put(msg().msg(10,new Pb().str(1,"atvremote").str(2,"Phone Remote")));want(11);
      Pb enc=new Pb().num(1,3).num(2,6);
      put(msg().msg(20,new Pb().msg(1,enc).num(3,1)));want(20);
      put(msg().msg(30,new Pb().msg(1,enc).num(2,1)));want(31);s.setSoTimeout(20000);}catch(Exception e){close();throw e;}}
  private void put(Pb m)throws Exception{s.getOutputStream().write(m.framed());s.getOutputStream().flush();}
  private void want(int f)throws Exception{Map<Integer,Object> m=Pb.parse(Pb.readFrame(s.getInputStream()));if(Pb.n(m,2)!=200||!m.containsKey(f))throw new Exception("TV refused: "+Pb.n(m,2));}
  static byte[] mag(BigInteger i){byte[] b=i.toByteArray();return b[0]==0&&b.length>1?Arrays.copyOfRange(b,1,b.length):b;}
  public static byte[] hex(String h){byte[] b=new byte[h.length()/2];for(int i=0;i<b.length;i++)b[i]=(byte)Integer.parseInt(h.substring(2*i,2*i+2),16);return b;}
  public String finish(String code)throws Exception{
    code=code.trim();if(!code.matches("[0-9a-fA-F]{6}"))throw new IllegalArgumentException("code");
    java.security.cert.Certificate tv=s.getSession().getPeerCertificates()[0];MessageDigest d=MessageDigest.getInstance("SHA-256");
    for(RSAPublicKey k:new RSAPublicKey[]{(RSAPublicKey)id.cert.getPublicKey(),(RSAPublicKey)tv.getPublicKey()}){d.update(mag(k.getModulus()));d.update(mag(k.getPublicExponent()));}
    byte[] c=hex(code);d.update(c,1,2);byte[] h=d.digest();if(h[0]!=c[0])throw new IllegalArgumentException("code");
    put(msg().msg(40,new Pb().raw(1,h)));want(41);close();return Identity.fp(tv);}
  public void close(){try{s.close();}catch(Exception e){}}
}
