/*
 * Aoba Hacked Client
 * Copyright (C) 2019-2024 coltonk9043
 *
 * Licensed under the GNU General Public License, Version 3 or later.
 * See <http://www.gnu.org/licenses/>.
 */

package net.aoba.managers.macros;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Queue;
import com.mojang.blaze3d.platform.InputConstants;
import net.aoba.Aoba;
import net.aoba.event.events.TickEvent;
import net.aoba.event.listeners.TickListener;
import net.aoba.managers.macros.actions.KeyClickMacroEvent;
import net.aoba.managers.macros.actions.MacroEvent;
import net.aoba.managers.macros.actions.MouseClickMacroEvent;
import net.aoba.mixin.interfaces.IKeyboardHandler;
import net.aoba.mixin.interfaces.IMouseHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonInfo;

/**
 * Class responsible for playing back a Macro
 */
public class MacroPlayer implements TickListener {
	private static final Minecraft MC = Minecraft.getInstance();

	private Macro currentMacro = null;
	private volatile boolean isPlaying = false;
	private Thread playbackThread = null;
	private Runnable curOnFinished;
	
	// Tick-based playback state
	private Queue<MacroEvent> tickEventQueue = null;
	private int ticksUntilNextEvent = 0;
	private boolean tickListenerRegistered = false;

	public void play(Macro macro) {
		this.play(macro, null);
	}

	/**
	 * Plays a Macro back.
	 *
	 * @param macro Macro to play.
	 * @param onFinished Callback when the Macro is finished.
	 */
	public void play(Macro macro, Runnable onFinished) {
		stop();

		Aoba.getInstance().guiManager.setClickGuiOpen(false);

		currentMacro = macro;
		curOnFinished = onFinished;
		isPlaying = true;
		
		switch (macro.getPlaybackMode()) {
			case TIME_BASED -> playTimeBased();
			case TICK_BASED -> playTickBased();
			case MAX_SPEED -> playMaxSpeed();
		}
	}

	/**
	 * Stops the currently playing Macro.
	 */
	public void stop() {
		isPlaying = false;
		
		// Stop time-based thread
		if (playbackThread != null) {
			playbackThread.interrupt();
			playbackThread = null;
		}
		
		// Stop tick-based listener
		if (tickListenerRegistered) {
			Aoba.getInstance().eventManager.RemoveListener(TickListener.class, this);
			tickListenerRegistered = false;
			tickEventQueue = null;
			ticksUntilNextEvent = 0;
		}
		
		// Unpress any keys that are potentially still being pressed.
		if (currentMacro != null) {
			long window = MC.getWindow().handle();

			HashSet<Integer> keys = new HashSet<>();
			HashSet<Integer> buttons = new HashSet<>();

			for (MacroEvent event : currentMacro.getEvents()) {
				if (event instanceof KeyClickMacroEvent keyEvent) {
					keys.add(keyEvent.getButton());
				} else if (event instanceof MouseClickMacroEvent mouseEvent) {
					buttons.add(mouseEvent.getButton());
				}
			}

			for (int key : keys) {
				KeyEvent keyEvent = new KeyEvent(key, 0, 0);
				((IKeyboardHandler) MC.keyboardHandler).invokeKeyPress(window, InputConstants.RELEASE, keyEvent);
			}

			for (int button : buttons) {
				MouseButtonInfo buttonInfo = new MouseButtonInfo(button, 0);
				((IMouseHandler) MC.mouseHandler).executeOnMouseButton(window, buttonInfo, InputConstants.RELEASE);
			}
		}
		
		if(curOnFinished != null) {
			curOnFinished.run();
		}
		currentMacro = null;
	}

	/**
	 * Returns whether a Macro is currently playing.
	 *
	 * @return True if a Macro is playing, false otherwise.
	 */
	public boolean isPlaying() {
		return isPlaying;
	}
	
	// TickListener implementation
	@Override
	public void onTick(TickEvent.Pre event) {
		if (!isPlaying || tickEventQueue == null || currentMacro == null) {
			return;
		}
		
		if (ticksUntilNextEvent > 0) {
			ticksUntilNextEvent--;
			return;
		}
		
		MacroEvent nextEvent = tickEventQueue.poll();
		while (nextEvent != null && isPlaying) {
			nextEvent.execute();
			
			// For TICK_BASED, calculate ticks until next event based on timestamp difference
			// For MAX_SPEED, ticksUntilNextEvent stays 0 (execute all in same tick)
			if (currentMacro.getPlaybackMode() == Macro.PlaybackMode.TICK_BASED) {
				if (!tickEventQueue.isEmpty()) {
					MacroEvent peekEvent = tickEventQueue.peek();
					long currentTimestamp = nextEvent.getTimestamp();
					long nextTimestamp = peekEvent.getTimestamp();
					long nsDiff = nextTimestamp - currentTimestamp;
					// Convert nanoseconds to ticks (20 ticks/sec = 50ms per tick = 50,000,000 ns)
					ticksUntilNextEvent = Math.max(0, (int) ((nsDiff + 49_999_999) / 50_000_000));
				}
			}
			
			if (ticksUntilNextEvent > 0 || currentMacro.getPlaybackMode() == Macro.PlaybackMode.MAX_SPEED) {
				break;
			}
			
			nextEvent = tickEventQueue.poll();
		}
		
		// Check if macro is done
		if (tickEventQueue.isEmpty()) {
			if (currentMacro.isLooping()) {
				// Restart the macro
				tickEventQueue = new ArrayDeque<>(currentMacro.getEvents());
				ticksUntilNextEvent = 0;
			} else {
				// Macro finished
				stop();
			}
		}
	}

	@Override
	public void onTick(TickEvent.Post event) {
		// Not used
	}

	/**
	 * Time-based playback (original behavior) - runs in separate thread
	 */
	private void playTimeBased() {
		playbackThread = new Thread(this::executeTimeBased, "aoba-macro-player");
		playbackThread.setDaemon(true);
		playbackThread.start();
	}
	
	/**
	 * Tick-based playback - registers as TickListener
	 */
	private void playTickBased() {
		tickEventQueue = new ArrayDeque<>(currentMacro.getEvents());
		ticksUntilNextEvent = 0;
		
		if (!tickListenerRegistered) {
			Aoba.getInstance().eventManager.AddListener(TickListener.class, this);
			tickListenerRegistered = true;
		}
	}
	
	/**
	 * Max speed playback - executes all events as fast as possible
	 */
	private void playMaxSpeed() {
		tickEventQueue = new ArrayDeque<>(currentMacro.getEvents());
		ticksUntilNextEvent = 0;
		
		if (!tickListenerRegistered) {
			Aoba.getInstance().eventManager.AddListener(TickListener.class, this);
			tickListenerRegistered = true;
		}
	}

	/**
	 * Original time-based execution in separate thread
	 */
	private void executeTimeBased() {
		try {
			do {
				Queue<MacroEvent> events = new ArrayDeque<>(currentMacro.getEvents());
				long startTime = System.nanoTime();

				MacroEvent event = events.poll();
				while (event != null && isPlaying) {
					long waitTime = event.getTimestamp() - (System.nanoTime() - startTime);
					if (waitTime > 0) {
						long millis = waitTime / 1_000_000;
						int nanos = (int) (waitTime % 1_000_000);
						Thread.sleep(millis, nanos);
					}

					if (!isPlaying)
						break;

					event.execute();
					event = events.poll();
				}
			} while (isPlaying && currentMacro != null && currentMacro.isLooping());
		} catch (InterruptedException e) {

		} finally {
			this.stop();
		}
	}
}



	/**
	 * Returns whether a Macro is currently playing.
	 *
	 * @return True if a Macro is playing, false otherwise.
	 */
	public boolean isPlaying() {
		return isPlaying;
	}

	/**
	 * Executes the currently selected Macro.
	 */
	private void execute() {
		try {
			do {
				Queue<MacroEvent> events = new ArrayDeque<>(currentMacro.getEvents());
				long startTime = System.nanoTime();

				MacroEvent event = events.poll();
				while (event != null && isPlaying) {
					long waitTime = event.getTimestamp() - (System.nanoTime() - startTime);
					if (waitTime > 0) {
						long millis = waitTime / 1_000_000;
						int nanos = (int) (waitTime % 1_000_000);
						Thread.sleep(millis, nanos);
					}

					if (!isPlaying)
						break;

					event.execute();
					event = events.poll();
				}
			} while (isPlaying && currentMacro != null && currentMacro.isLooping());
		} catch (InterruptedException e) {

		} finally {
			this.stop();
		}
	}
}
