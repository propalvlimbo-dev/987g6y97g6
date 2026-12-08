package ru.rooyzee.elytrixairdrop.patch;
import java.util.*;
/** Main-thread arena-scoped exemption: don't recapture a dead participant until they leave. */
public final class FireDeathGrace {
 private static final Map<Object,Set<UUID>> EXEMPT=new WeakHashMap<>();
 private FireDeathGrace(){}
 public static void mark(Object arena,UUID player){EXEMPT.computeIfAbsent(arena,k->new HashSet<>()).add(player);}
 public static boolean canLock(Object arena,UUID player,boolean playerInside){Set<UUID> set=EXEMPT.get(arena);if(set==null||!set.contains(player))return true;if(!playerInside){set.remove(player);if(set.isEmpty())EXEMPT.remove(arena);}return false;}
 public static void clear(Object arena){EXEMPT.remove(arena);}
}
