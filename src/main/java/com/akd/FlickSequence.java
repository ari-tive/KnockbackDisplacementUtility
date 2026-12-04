package com.akd;

/**
 * Tick-by-tick state machine for one flick: turn the view out, hold it, then put the view back and
 * click in the same tick.
 *
 * <p>The last part is the whole technique, and it is why this is a fair trick and not a packet
 * trick. The client sends its rotation once per tick, at the end of the tick
 * ({@code ClientPlayerEntity#sendMovementPackets}), and the server keeps the yaw it was last sent.
 * Vanilla builds knockback from that yaw. So:
 *
 * <ol>
 *   <li><b>turn out</b> - the view is turned to the flick angle; the end of the tick sends that yaw
 *       and the server now holds it.</li>
 *   <li><b>hold</b> - the view stays there, so the server keeps the flicked yaw.</li>
 *   <li><b>click tick</b> - the view is put back on the player's real aim, so the crosshair is on
 *       the target and the click lands, and the click is queued at the same time. The attack packet
 *       leaves during the tick, before the restored yaw does, so the server resolves the hit with
 *       the flicked yaw and only then learns the view is back.</li>
 * </ol>
 *
 * <p>Both rotations are ordinary rotations of the camera and the click is the ordinary attack key:
 * nothing is written, replaced, reordered or sent by hand.
 */
public final class FlickSequence {
	private boolean active;
	private int tick;
	private float degrees;
	private boolean smooth;
	private int outTicks;
	private int holdTicks;
	/** Rotation this sequence has added to the player's own yaw, in degrees. */
	private float applied;
	private boolean clickPending;

	public boolean isActive() {
		return active;
	}

	/**
	 * @param degrees   signed angle to turn, in degrees
	 * @param smooth    ease the turn out instead of snapping straight to the angle
	 * @param outTicks  ticks spent turning out, at least 1
	 * @param holdTicks ticks spent holding the angle before the click
	 */
	public void start(float degrees, boolean smooth, int outTicks, int holdTicks) {
		this.degrees = degrees;
		this.smooth = smooth;
		this.outTicks = Math.max(1, outTicks);
		this.holdTicks = Math.max(0, holdTicks);
		this.tick = 0;
		this.applied = 0.0F;
		this.clickPending = false;
		this.active = true;
	}

	/**
	 * Stops the sequence without clicking.
	 *
	 * @return the yaw change needed to undo the rotation already applied, so the view can be put
	 *         back where the player left it
	 */
	public float cancel() {
		if (!active) {
			return 0.0F;
		}
		active = false;
		clickPending = false;
		float undo = -applied;
		applied = 0.0F;
		return undo;
	}

	/**
	 * Advances the sequence by one tick.
	 *
	 * @return the yaw change, in degrees, to add to the player's current yaw this tick
	 */
	public float update() {
		if (!active) {
			return 0.0F;
		}

		float target;
		if (tick < outTicks) {
			target = degrees * progress(tick + 1);
		} else if (tick < outTicks + holdTicks) {
			target = degrees;
		} else {
			// Back on the player's real aim. The click is queued now, so the attack packet goes out
			// before this tick's rotation packet does.
			target = 0.0F;
			clickPending = true;
			active = false;
		}

		float delta = target - applied;
		applied = target;
		tick++;
		return delta;
	}

	/** True once, on the tick the view is back and the click is due. */
	public boolean consumeClick() {
		if (!clickPending) {
			return false;
		}
		clickPending = false;
		return true;
	}

	/** 0..1 through the turn-out phase; 1 straight away when the smooth animation is off. */
	private float progress(int finishedTicks) {
		if (!smooth) {
			return 1.0F;
		}
		float t = finishedTicks / (float) outTicks;
		return t * t * (3.0F - 2.0F * t);
	}
}
