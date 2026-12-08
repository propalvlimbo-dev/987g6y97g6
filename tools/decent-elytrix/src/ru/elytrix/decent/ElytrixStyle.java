package ru.elytrix.decent;
import java.util.*;
import java.util.regex.Pattern;
import eu.decentsoftware.holograms.api.holograms.HologramLine;
import eu.decentsoftware.holograms.api.holograms.HologramPage;
import eu.decentsoftware.holograms.display.*;
import eu.decentsoftware.holograms.display.attribute.DisplayAttribute;
import eu.decentsoftware.holograms.display.attribute.definition.TextBackgroundColorAttributeDefinition;
import eu.decentsoftware.holograms.display.attribute.definition.TextShadowAttributeDefinition;
import eu.decentsoftware.holograms.display.attribute.value.color.RgbaValue;
import eu.decentsoftware.holograms.display.attribute.value.primitives.BooleanValue;
/** Render-only styling; never changes saved contents, placeholders, actions or coordinates. */
public final class ElytrixStyle {
 private static volatile boolean enabled=true;
 private static final Pattern FORMAT=Pattern.compile("(?i)§[0-9a-fk-orx]|&#[0-9a-f]{6}|&x(?:&[0-9a-f]){6}|&[0-9a-fk-or]|</?#[0-9a-f]{6}>");
 private static final String PINK="§x§F§8§B§E§F§B";
 private ElytrixStyle(){}
 public static void enabled(boolean value){enabled=value;}
 public static String display(String text,int index,String name){if(!enabled||name.startsWith("elytrix_event_"))return text;return style(text,index==0);}
 public static String legacy(String text,HologramLine line){if(!enabled||text==null||text.isEmpty())return text;HologramPage page=line.getParent();if(page==null)return text;List<HologramLine> lines=page.getLines();int index=lines.indexOf(line);return style(text,index==0);}
 static String style(String text,boolean title){if(text==null||text.isEmpty())return text;String plain=FORMAT.matcher(text).replaceAll("");return title?PINK+"§l"+plain:"§f"+plain;}
 public static void displayAppearance(DisplayBase d){if(!enabled||!(d instanceof TextDisplay))return;d.setAttribute(TextBackgroundColorAttributeDefinition.KEY,new DisplayAttribute<>(TextBackgroundColorAttributeDefinition.KEY,new RgbaValue(0,0,0,0)));d.setAttribute(TextShadowAttributeDefinition.KEY,new DisplayAttribute<>(TextShadowAttributeDefinition.KEY,BooleanValue.TRUE));}
 public static boolean dynamic(String name){return name.equals("elytrix_event_title")||name.equals("elytrix_event_body");}
}
