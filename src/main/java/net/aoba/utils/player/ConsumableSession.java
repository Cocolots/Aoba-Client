package net.aoba.utils.player;

import java.util.function.Predicate;

/** Tracks one item-use action so every exit path can release input and slots. */
public final class ConsumableSession {
	private boolean active;
	private int previousSlot = -1;
	private int itemSlot = -1;
	private long startedAtMs;
	private long timeoutMs = -1;
	private Predicate<ConsumableSession> expirationPredicate;

	public ConsumableSession() {
		this(-1, null);
	}

	public ConsumableSession(long timeoutMs) {
		this(timeoutMs, null);
	}

	public ConsumableSession(long timeoutMs, Predicate<ConsumableSession> expirationPredicate) {
		this.timeoutMs = timeoutMs;
		this.expirationPredicate = expirationPredicate;
	}

	public boolean start(int selectedSlot, int itemSlot, long nowMs) {
		if (active || itemSlot < 0) {
			return false;
		}
		active = true;
		previousSlot = selectedSlot;
		this.itemSlot = itemSlot;
		startedAtMs = nowMs;
		return true;
	}

	public boolean isExpired(long nowMs) {
		if (!active) {
			return false;
		}
		if (expirationPredicate != null && expirationPredicate.test(this)) {
			return true;
		}
		if (timeoutMs >= 0 && nowMs >= startedAtMs && nowMs - startedAtMs >= timeoutMs) {
			return true;
		}
		return false;
	}

	@Deprecated
	public boolean isExpired(long nowMs, long timeoutMs) {
		return active && timeoutMs >= 0 && nowMs >= startedAtMs && nowMs - startedAtMs >= timeoutMs;
	}

	public int stop() {
		int slot = previousSlot;
		clear();
		return slot;
	}

	public void clear() {
		active = false;
		previousSlot = -1;
		itemSlot = -1;
		startedAtMs = 0;
	}

	public boolean isActive() {
		return active;
	}

	public int getPreviousSlot() {
		return previousSlot;
	}

	public int getItemSlot() {
		return itemSlot;
	}

	public long getStartedAtMs() {
		return startedAtMs;
	}

	public long getTimeoutMs() {
		return timeoutMs;
	}

	public Predicate<ConsumableSession> getExpirationPredicate() {
		return expirationPredicate;
	}
}
