package in.tvremote.player;
import java.util.*; import in.tvremote.player.Chans.Ch;
/** The TV player's channel tabs and channel up/down. */
public final class CheckChans {
  static void eq(String what,Object want,Object got){if(!want.equals(got))throw new AssertionError(what+": wanted "+want+", got "+got);System.out.println("ok  "+what);}
  static String ids(List<Ch> l){StringBuilder s=new StringBuilder();for(Ch c:l)s.append(c.id).append(' ');return s.toString().trim();}
  public static void run(){Chans c=new Chans(Arrays.asList(new Ch("1","B News",12,1),new Ch("2","A News",12,1),new Ch("3","Top News",12,1),new Ch("4","Sport En",8,6),new Ch("5","Sport Hi",8,1),new Ch("6","Odd",99,1),new Ch("7","Tamil",12,8)),Arrays.asList("4","1"),Arrays.asList("3"));
    eq("news tab, ranked first","3 2 1",ids(c.in("News")));eq("sport keeps other languages, Hindi first","5 4",ids(c.in("Khel")));eq("HD tab","1 4",ids(c.in("HD")));eq("rest","6",ids(c.in("Aur")));
    c.favs("5,3,77,x");eq("favourites in the phone's order","5 3",ids(c.in("Favourite")));
    eq("two phones share favourites","9,5,3",Chans.join("9,5","5,3"));eq("none from a new phone","5,3",Chans.join("","5,3"));
    eq("up goes on in the tab","2",c.step("News","3",1).id);eq("and round at the end","3",c.step("News","1",1).id);eq("down","1",c.step("News","3",-1).id);eq("favourites tab is followed","3",c.step("Favourite","5",1).id);
    eq("no tab: own topic","News",c.home("","1"));eq("not in that tab: own topic","News",c.home("Khel","2"));eq("unknown channel still moves",true,c.step("","77",1)!=null);eq("empty list",true,new Chans(new ArrayList<>(),new ArrayList<>(),new ArrayList<>()).step("","1",1)==null);}
}
