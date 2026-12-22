package in.tvremote.core;
import java.io.*; import java.math.BigInteger; import java.nio.file.*; import java.net.Socket; import java.security.*; import java.security.cert.*; import java.security.interfaces.*; import java.security.spec.*; import java.text.SimpleDateFormat; import java.util.*; import javax.net.ssl.*;
/** This phone's own key and self-signed certificate, made once and kept in app-private storage. */
public final class Identity {
  public final RSAPrivateKey key; public final X509Certificate cert;
  Identity(RSAPrivateKey k,X509Certificate c){key=k;cert=c;}
  public static Identity load(File dir)throws Exception{
    File kf=new File(dir,"id.key"),cf=new File(dir,"id.crt");
    if(!kf.exists()||!cf.exists()){
      KeyPairGenerator g=KeyPairGenerator.getInstance("RSA");g.initialize(2048);KeyPair p=g.generateKeyPair();
      byte[] c=selfSign(p);Files.write(cf.toPath(),c);Files.write(kf.toPath(),p.getPrivate().getEncoded());}
    return of(Files.readAllBytes(kf.toPath()),Files.readAllBytes(cf.toPath()));}
  public static Identity of(byte[] pkcs8,byte[] crt)throws Exception{
    return new Identity((RSAPrivateKey)KeyFactory.getInstance("RSA").generatePrivate(new PKCS8EncodedKeySpec(pkcs8)),(X509Certificate)CertificateFactory.getInstance("X.509").generateCertificate(new ByteArrayInputStream(crt)));}
  static byte[] tlv(int t,byte[]... parts){int n=0;for(byte[] p:parts)n+=p.length;ByteArrayOutputStream o=new ByteArrayOutputStream();o.write(t);
    if(n<128)o.write(n);else if(n<256){o.write(0x81);o.write(n);}else{o.write(0x82);o.write(n>>8);o.write(n);}
    for(byte[] p:parts)o.write(p,0,p.length);return o.toByteArray();}
  static byte[] selfSign(KeyPair p)throws Exception{
    byte[] alg=tlv(0x30,tlv(6,new byte[]{0x2a,(byte)0x86,0x48,(byte)0x86,(byte)0xf7,0x0d,1,1,0x0b}),tlv(5));
    byte[] name=tlv(0x30,tlv(0x31,tlv(0x30,tlv(6,new byte[]{0x55,4,3}),tlv(0x0c,"TV Remote".getBytes("UTF-8")))));
    SimpleDateFormat f=new SimpleDateFormat("yyMMddHHmmss'Z'",Locale.US);f.setTimeZone(TimeZone.getTimeZone("UTC"));long now=System.currentTimeMillis();
    // Starts early because a TV without internet time can be years behind.
    byte[] val=tlv(0x30,tlv(0x17,"180101000000Z".getBytes("US-ASCII")),tlv(0x17,f.format(new Date(now+20L*365*86400000)).getBytes("US-ASCII")));
    byte[] tbs=tlv(0x30,tlv(0xa0,tlv(2,new byte[]{2})),tlv(2,new BigInteger(62,new SecureRandom()).add(BigInteger.ONE).toByteArray()),alg,name,val,name,p.getPublic().getEncoded());
    Signature s=Signature.getInstance("SHA256withRSA");s.initSign(p.getPrivate());s.update(tbs);byte[] sig=s.sign(),bits=new byte[sig.length+1];System.arraycopy(sig,0,bits,1,sig.length);
    return tlv(0x30,tbs,alg,tlv(3,bits));}
  /** pin: hex SHA-256 of the TV certificate, or null while pairing (the on-screen code then proves it). */
  SSLSocket connect(String host,int port,final String pin)throws Exception{
    X509ExtendedKeyManager km=new X509ExtendedKeyManager(){
      public String[] getClientAliases(String t,Principal[] i){return new String[]{"a"};}
      public String chooseClientAlias(String[] t,Principal[] i,Socket s){return "a";}
      public String chooseEngineClientAlias(String[] t,Principal[] i,SSLEngine e){return "a";}
      public String[] getServerAliases(String t,Principal[] i){return null;}
      public String chooseServerAlias(String t,Principal[] i,Socket s){return null;}
      public X509Certificate[] getCertificateChain(String a){return new X509Certificate[]{cert};}
      public PrivateKey getPrivateKey(String a){return key;}};
    X509TrustManager tm=new X509TrustManager(){
      public void checkClientTrusted(X509Certificate[] c,String a)throws CertificateException{throw new CertificateException("client");}
      public void checkServerTrusted(X509Certificate[] c,String a)throws CertificateException{
        try{if(pin!=null&&!pin.equals(fp(c[0])))throw new CertificateException("Not the paired TV");}catch(CertificateException e){throw e;}catch(Exception e){throw new CertificateException(e);}}
      public X509Certificate[] getAcceptedIssuers(){return new X509Certificate[0];}};
    SSLContext x=SSLContext.getInstance("TLS");x.init(new KeyManager[]{km},new TrustManager[]{tm},null);
    Socket raw=new Socket();try{raw.connect(new java.net.InetSocketAddress(host,port),4000);raw.setTcpNoDelay(true);raw.setSoTimeout(16000);
      SSLSocket s=(SSLSocket)x.getSocketFactory().createSocket(raw,host,port,true);s.startHandshake();return s;}catch(Exception e){raw.close();throw e;}}
  static String fp(java.security.cert.Certificate c)throws Exception{StringBuilder b=new StringBuilder();for(byte v:MessageDigest.getInstance("SHA-256").digest(c.getEncoded()))b.append(String.format("%02x",v));return b.toString();}
}
