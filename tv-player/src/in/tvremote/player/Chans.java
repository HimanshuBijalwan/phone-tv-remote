package in.tvremote.player;
import java.util.*;
/** The channel tabs, in the same order as on the phone. Plain Java, so it is checked without a TV. */
final class Chans {
  static final class Ch{final String id,name;final int kind,lang;Ch(String i,String n,int k,int l){id=i;name=n;kind=k;lang=l;}}
  static final String[] TABS={"Favourite","HD","Khaas","News","Serial","Film","Khel","Bhakti","Gaane","Bachche","Gyan","Aur"};
  static final int[] KIND={0,0,0,12,5,6,8,15,13,7,10,0};
  static final int HINDI=1;
  private final List<Ch> all; private final Set<String> hd; private final Map<String,Integer> rank=new HashMap<>(); private List<String> fav=new ArrayList<>();
  Chans(List<Ch> all,Collection<String> hd,List<String> top){this.all=new ArrayList<>(all);this.hd=new HashSet<>(hd);for(int i=0;i<top.size();i++)rank.put(top.get(i),i);
    this.all.sort((a,b)->{int c=Integer.compare(rank(a),rank(b));return c!=0?c:a.name.compareToIgnoreCase(b.name);});}
  private int rank(Ch c){Integer r=rank.get(c.id);return r==null?999:r;}
  boolean empty(){return all.isEmpty();}
  void favs(String ids){fav=new ArrayList<>();for(String s:ids.split(","))if(s.matches("\\d{1,7}")&&fav.size()<24)fav.add(s);}
  /** More than one phone can use the TV: the newest list first, then what the others sent, 24 in all. */
  static String join(String now,String before){Set<String> o=new LinkedHashSet<>();for(String s:(now+","+before).split(","))if(!s.isEmpty()&&o.size()<24)o.add(s);return String.join(",",o);}
  Ch get(String id){for(Ch c:all)if(c.id.equals(id))return c;return null;}
  static int index(String tab){return Arrays.asList(TABS).indexOf(tab);}
  List<Ch> in(String tab){List<Ch> o=new ArrayList<>();int t=index(tab);if(t==0){for(String f:fav){Ch c=get(f);if(c!=null)o.add(c);}return o;}
    // HD and sport also hold other languages, after the Hindi ones.
    for(int pass=0;pass<2;pass++)for(Ch c:all){boolean hi=c.lang==HINDI;if(hi!=(pass==0))continue;
      boolean yes=t==1?hd.contains(c.id):t==6?c.kind==8:hi&&(t==2?o.size()<18:t==11?!known(c.kind):t>2&&c.kind==KIND[t]);if(yes)o.add(c);}
    return o;}
  private static boolean known(int k){for(int x:KIND)if(x!=0&&x==k)return true;return false;}
  /** Where channel up and down move: the tab it was opened from, else the channel's own topic. */
  String home(String tab,String id){if(index(tab)>=0&&has(tab,id)&&in(tab).size()>1)return tab;Ch c=get(id);if(c!=null)for(int i=3;i<KIND.length;i++)if((KIND[i]==c.kind||i==11)&&has(TABS[i],id)&&in(TABS[i]).size()>1)return TABS[i];
    return has("HD",id)?"HD":"Khaas";}
  private boolean has(String tab,String id){return at(in(tab),id)>=0;}
  static int at(List<Ch> l,String id){for(int i=0;i<l.size();i++)if(l.get(i).id.equals(id))return i;return -1;}
  /** The channel n places on, going round at the ends. */
  Ch step(String tab,String id,int n){List<Ch> l=in(home(tab,id));if(l.isEmpty())return null;int i=at(l,id);if(i<0)return l.get(n>0?0:l.size()-1);return l.get(Math.floorMod(i+n,l.size()));}
}
