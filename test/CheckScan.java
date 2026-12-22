package in.tvremote.core;
/** Opens package-private parts of Scan to CoreCheck. */
public class CheckScan{public static int count(String ip,int p){return Scan.around(ip,p).size();}public static boolean local(String n){return Scan.local(n);}public static String name(String s){return Scan.name(s);}}
