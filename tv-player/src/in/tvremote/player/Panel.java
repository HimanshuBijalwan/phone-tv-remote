package in.tvremote.player;
import android.content.Context; import android.graphics.*; import android.view.*; import android.widget.*; import in.tvremote.player.Chans.Ch; import java.util.*;
/** The channel list over the picture. Up and down choose, left and right change the topic. It closes by itself when nobody touches it. */
final class Panel extends LinearLayout {
  interface Pick{void pick(Ch c);}
  private static final int AMBER=0xfff2a33a,INK=0xff2a1a03,BONE=0xffece5d6,DIM=0xffc9c1b0;
  private final TextView head,none; private final ListView list; private final Guide guide; private final Pick pick; private final float d; private Chans cs; private List<Ch> rows=new ArrayList<>(); private int tab,at; private String on="";
  private final Runnable close=this::close,ask=this::ask;
  private final BaseAdapter rowsView=new BaseAdapter(){public int getCount(){return rows.size();}public Object getItem(int i){return rows.get(i);}public long getItemId(int i){return i;}
    public View getView(int i,View v,ViewGroup g){LinearLayout r=(LinearLayout)v;if(r==null){r=new LinearLayout(getContext());r.setOrientation(VERTICAL);r.setGravity(Gravity.CENTER_VERTICAL);r.setPadding(dp(16),0,dp(12),0);r.setLayoutParams(new AbsListView.LayoutParams(-1,dp(58)));r.addView(text(19,true));r.addView(text(14,false));}
      Ch c=rows.get(i);Guide.Show s=guide.peek(c.id);TextView n=(TextView)r.getChildAt(0),p=(TextView)r.getChildAt(1);boolean me=i==at;n.setText((c.id.equals(on)?"\u25B6 ":"")+c.name);p.setText(s==null?"":s.now);p.setVisibility(s==null||s.now.isEmpty()?GONE:VISIBLE);
      r.setBackgroundColor(me?AMBER:0);n.setTextColor(me?INK:BONE);p.setTextColor(me?INK:DIM);return r;}};
  Panel(Context c,Guide g,Pick k){super(c);guide=g;pick=k;d=getResources().getDisplayMetrics().density;setOrientation(VERTICAL);setBackgroundColor(0xf025241f);setPadding(dp(32),dp(24),dp(12),dp(20));setVisibility(GONE);
    head=text(21,true);head.setTextColor(AMBER);head.setPadding(dp(16),0,0,dp(10));addView(head);none=text(17,false);none.setMaxLines(4);none.setTextColor(DIM);none.setPadding(dp(16),0,dp(12),0);addView(none);
    list=new ListView(c);list.setDivider(null);list.setSelector(android.R.color.transparent);list.setFocusable(false);list.setVerticalScrollBarEnabled(false);list.setAdapter(rowsView);addView(list,new LayoutParams(-1,0,1));}
  private int dp(int x){return Math.round(x*d);}
  private TextView text(int sp,boolean bold){TextView t=new TextView(getContext());t.setTextSize(sp);t.setMaxLines(1);t.setEllipsize(android.text.TextUtils.TruncateAt.END);if(bold)t.setTypeface(Typeface.DEFAULT_BOLD);return t;}
  boolean isOpen(){return getVisibility()==VISIBLE;}
  String tab(){return Chans.TABS[tab];}
  void open(Chans c,String t,String id){cs=c;on=id;tab=Math.max(0,Chans.index(t));setVisibility(VISIBLE);fill();}
  void close(){removeCallbacks(close);removeCallbacks(ask);guide.drop();setVisibility(GONE);}
  private void fill(){rows=cs.in(Chans.TABS[tab]);at=Math.max(0,Chans.at(rows,on));head.setText("\u25C0  "+getResources().getStringArray(R.array.tabs)[tab]+"  \u25B6");none.setText(tab==0?R.string.nofav:R.string.empty);none.setVisibility(rows.isEmpty()?VISIBLE:GONE);rowsView.notifyDataSetChanged();move();}
  private void move(){int h=list.getHeight()>0?list.getHeight():dp(400);list.setSelectionFromTop(at,Math.max(0,h/2-dp(29)));rowsView.notifyDataSetChanged();removeCallbacks(close);postDelayed(close,15000);removeCallbacks(ask);postDelayed(ask,250);}
  /** Programmes for the rows on the screen, the chosen one first. */
  private void ask(){guide.drop();for(int i=0;i<14;i++){int r=at+(i%2==0?-i/2:(i+1)/2);if(r>=0&&r<rows.size()&&guide.peek(rows.get(r).id)==null)guide.ask(rows.get(r).id,rows.get(r).name,(x,s)->rowsView.notifyDataSetChanged());}}
  boolean key(int k){int n=rows.size();switch(k){
    case KeyEvent.KEYCODE_DPAD_UP:if(n>0){at=(at+n-1)%n;move();}return true;case KeyEvent.KEYCODE_DPAD_DOWN:if(n>0){at=(at+1)%n;move();}return true;
    case KeyEvent.KEYCODE_CHANNEL_UP:if(n>0){at=Math.max(0,at-6);move();}return true;case KeyEvent.KEYCODE_CHANNEL_DOWN:if(n>0){at=Math.min(n-1,at+6);move();}return true;
    case KeyEvent.KEYCODE_DPAD_LEFT:case KeyEvent.KEYCODE_DPAD_RIGHT:tab=Math.floorMod(tab+(k==KeyEvent.KEYCODE_DPAD_LEFT?-1:1),Chans.TABS.length);fill();return true;
    case KeyEvent.KEYCODE_DPAD_CENTER:case KeyEvent.KEYCODE_ENTER:if(n>0)pick.pick(rows.get(at));return true;
    case KeyEvent.KEYCODE_BACK:case KeyEvent.KEYCODE_MENU:close();return true;}return false;}
}
