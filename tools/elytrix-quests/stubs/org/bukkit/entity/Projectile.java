package org.bukkit.entity;

import org.bukkit.projectile.ProjectileSource;

public interface Projectile extends Entity {
    ProjectileSource getShooter();
}
