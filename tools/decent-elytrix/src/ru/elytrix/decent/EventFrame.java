package ru.elytrix.decent;
import java.util.*;
/** One call per four server ticks. Stable membership shows each event for 15 seconds,
 * followed by a three second transition. Membership changes restart safely. */
public final class EventFrame {
 private List<String> previous=Collections.emptyList();
 private int index,elapsed;private boolean transition;
 public String[] next(List<EventSource.Event> events){
  List<String> ids=new ArrayList<>();for(EventSource.Event e:events)ids.add(e.title);
  if(!ids.equals(previous)){previous=ids;index=0;elapsed=0;transition=false;}
  if(events.isEmpty())return new String[]{"&#F8BEFB&lАКТИВНЫХ НЕТ","","",""};
  if(events.size()==1)return active(events.get(0));
  if(transition){String dots=switch((elapsed/5)%3){case 0->".";case 1->"..";default->"...";};String[] result={"&#F8BEFB&lАКТИВНЫЙ ИВЕНТ","&7Переключение"+dots,"",""};if(++elapsed>=15){elapsed=0;transition=false;index=(index+1)%events.size();}return result;}
  String[] result=active(events.get(index));if(++elapsed>=75){elapsed=0;transition=true;}return result;
 }
 private String[] active(EventSource.Event e){return new String[]{"&#F8BEFB&lАКТИВНЫЙ ИВЕНТ","&#F8BEFB"+e.title,"",""};}
}
