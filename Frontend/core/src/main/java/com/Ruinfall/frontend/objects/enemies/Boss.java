package com.Ruinfall.frontend.objects.enemies;

import com.badlogic.gdx.graphics.Color;
import com.Ruinfall.frontend.objects.Collidable;
import com.Ruinfall.frontend.objects.Player;
import com.Ruinfall.frontend.objects.patterns.entityStrategy.FixedMovement;
import com.Ruinfall.frontend.objects.patterns.shootingStrategy.SpreadShot;

public class Boss extends Enemy {

    public Boss(String name, int hp) {
        super(380, 400, 64, 64, Color.BLUE, name, hp, 5000L);
        setShootingPattern(new SpreadShot(200f, 3, 30f));
        setMovementPattern(new FixedMovement());
        this.name = name;
        this.maxHP = hp;
    }

    public Boss(float x, float y, String name, int hp) {
        super(x, y, 64, 64, Color.BLUE, name, hp, 5000L);
        setShootingPattern(new SpreadShot(200f, 3, 30f));
        setMovementPattern(new FixedMovement());

        this.x = x;
        this.y = y;
        this.name = name;
        this.maxHP = hp;
    }

    @Override
    public void onCollision(Collidable other) {
        if (other instanceof Player) {
            // Player-boss contact handled by gameplay collision systems
        }
    }

}
