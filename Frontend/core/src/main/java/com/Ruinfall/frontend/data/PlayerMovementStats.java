package com.Ruinfall.frontend.data;

import com.badlogic.gdx.math.Vector2;

public class PlayerMovementStats {
    public Vector2 normalColliderSize = new Vector2(0.8f, 1.375f);
    public Vector2 duckColliderSize = new Vector2(0.8f, 0.75f);
    public float cornerCorrectionDistance = 0.50f;
    public float dashFloorPopDistance = 0.50f;

    public float maxRun = 13.5f;
    public float runAccel = 155.0f;
    public float runReduce = 58.0f;
    public float airMult = 0.78f;
    public float duckFriction = 68.0f;

    public float gravity = 112.5f;
    public float halfGravThreshold = 5.5f;
    public float maxFall = 21.0f;
    public float fastMaxFall = 31.0f;
    public float fastMaxAccel = 40.0f;

    public float jumpSpeed = 14.8f;
    public float airJumpSpeed = 13.6f;
    public float varJumpTime = 0.22f;
    public float jumpHBoost = 5.5f;
    public float coyoteTime = 0.12f;
    public float jumpBufferTime = 0.12f;

    public float wallSlideStartMax = 2.5f;
    public float wallSlideTime = 1.20f;
    public float wallJumpCheckDist = 0.375f;
    public float wallJumpHSpeed = 18.5f;
    public float wallJumpForceTime = 0.16f;

    public float climbMaxStamina = 110.0f;
    public float climbUpSpeed = 7.8f;
    public float climbDownSpeed = 11.5f;
    public float climbSlipSpeed = 3.75f;
    public float climbAccel = 125.0f;
    public float climbUpCost = 24.0f;
    public float climbStillCost = 4.5f;
    public float climbJumpCost = 16.0f;
    public float climbTiredThreshold = 20.0f;
    public float climbHopY = 15.5f;
    public float climbHopX = 13.5f;
    public float climbHopForceTime = 0.10f;

    public int maxDashes = 1;
    public int maxAirJumps = 1;
    public float dashSpeed = 33.0f;
    public float endDashSpeed = 22.0f;
    public float endDashUpMult = 0.78f;
    public float dashTime = 0.15f;
    public float dashAttackTime = 0.30f;
    public float dashCooldown = 0.80f;
    public float dashRefillCooldown = 0.10f;
    public float dashFreezeTime = 0.045f;
    public float dashBufferTime = 0.12f;

    public float superJumpSpeed = 14.5f;
    public float superJumpH = 35.0f;
    public float hyperJumpVertMult = 0.50f;
    public float hyperJumpHMult = 1.25f;
    public float superWallJumpCheckDist = 0.625f;
    public float superWallJumpSpeed = 20.0f;
    public float superWallJumpH = 21.25f;
    public float superWallJumpVarTime = 0.25f;
    public float ultraSpeedMult = 1.20f;

    public float maxLiftBoostX = 31.25f;
    public float maxLiftBoostY = 16.25f;
    public float liftBoostGraceTime = 0.15f;

    public float grapplePullSpeed = 26.5f;
    public float grappleInputBias = 0.28f;
    public float grappleMaxLaunchSpeedX = 24.0f;
    public float grappleMaxLaunchSpeedY = 18.5f;
    public float grappleJumpBoostY = 14.5f;
    public float grappleAirDrag = 14.0f;
}
