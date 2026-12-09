package org.bukkit;import java.util.List;import org.bukkit.entity.Player;public interface World{boolean isChunkLoaded(int x,int z);List<Player> getPlayers();}
