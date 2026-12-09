# ElytrixItem fix9

Based on fix8 (SHA256 6d0e4340589f1db99d3e806f247f704b2a4236ed1e8aef37eec3f2b784c8d51f), retaining its prior trap safety changes. Removes the periodic Player.damage(0.35) call inside ExplosiveTrapListener.tick only; the pearl cooldown, particles, trap placement, ejection and cleanup are unchanged. Does not grant fire resistance, cancel external fire/lava damage, or extinguish existing fire on players. The embedded schematic palette contains no fire, magma or lava blocks. Built and ASM BasicVerifier checked; not tested on an actual server.
