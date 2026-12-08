package ru.elytrix.decent;
import java.util.*;
public final class EventFrame {
 private EventFrame(){}
 public static String[] render(List<EventSource.Event> events,long tick){
  if(events.isEmpty())return new String[]{"&#F8BEFB&lАКТИВНЫХ НЕТ.","","",""};
  int index=(int)((tick/30L)%events.size());int phase=(int)(tick%30L);
  if(events.size()>1&&phase<4){String[] trans={"&8✦ &7Переключение &8✦","&#F8BEFB✦ &7Переключение &8✦","&8✦ &7Переключение &#F8BEFB✦","&#F8BEFB✦ &fСледующее событие &#F8BEFB✦"};return new String[]{"&#F8BEFB&lСОБЫТИЯ",trans[phase],"",""};}
  EventSource.Event e=events.get(index);return new String[]{"&#F8BEFB&l"+e.title.toUpperCase(Locale.ROOT),e.detail,e.coords,events.size()>1?"&7Активных событий: &#F8BEFB"+events.size():"&fПодробнее: &#F8BEFB/events"};
 }
}
