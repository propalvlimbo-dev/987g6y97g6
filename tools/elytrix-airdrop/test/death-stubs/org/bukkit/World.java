package org.bukkit;public interface World {enum Environment{NORMAL,NETHER,THE_END}Environment getEnvironment();Location getSpawnLocation();}
