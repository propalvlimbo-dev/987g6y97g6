# ElytrixItem fix10

Based on fix9 (SHA256 `8e90216af12b6e69252bf13d1afd6ec14c302608f7d56f629a77ce2d006f64bc`), retaining all prior trap changes.

Fixes rune («шар», RuneItem shar1–shar4/donshar) awakening progress: `OffhandBonusListener.onDeath` counted a kill on **any** living entity, because it only checked `victim.getKiller()` and never the victim's type. Mobs killed by a player advanced the awakening counter.

fix10 inserts a guard at the start of `onDeath`: if the dead entity is not a `Player`, the handler returns immediately. Only player kills now advance/awaken шары. Player kills keep working because `PlayerDeathEvent` extends `EntityDeathEvent` and `Player` is a `LivingEntity`.

Also bumps the plugin version string to `2.5.7-fix10` (fix9 still reported `2.5.7-fix8`).

Built and ASM BasicVerifier checked; not tested on an actual server.
