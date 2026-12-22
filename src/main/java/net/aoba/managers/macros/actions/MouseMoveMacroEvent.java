/*
 * Aoba Hacked Client
 * Copyright (C) 2019-2024 coltonk9043
 *
 * Licensed under the GNU General Public License, Version 3 or later.
 * See <http://www.gnu.org/licenses/>.
 */

package net.aoba.managers.macros.actions;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

import net.aoba.mixin.interfaces.IMouseHandler;
import net.minecraft.client.MouseHandler;

public class MouseMoveMacroEvent extends MacroEvent {
	// Version 1: absolute coordinates (legacy)
	// Version 2: delta coordinates (current)
	private static final byte CURRENT_VERSION = 2;
	
	private double deltaX = 0;
	private double deltaY = 0;
	private byte version = CURRENT_VERSION;
	
	public MouseMoveMacroEvent() {
		
	}
	
	public MouseMoveMacroEvent(long timestamp, double deltaX, double deltaY) {
		super(timestamp);
		this.deltaX = deltaX;
		this.deltaY = deltaY;
		this.version = CURRENT_VERSION;
	}
	
	// Legacy constructor for backward compatibility
	public MouseMoveMacroEvent(long timestamp, double x, double y, boolean legacy) {
		super(timestamp);
		this.deltaX = x;
		this.deltaY = y;
		this.version = 1;
	}

	@Override
	public void write(DataOutputStream fs) throws IOException {
		super.write(fs);
			if (version >= 2) {
				fs.writeByte(version);
			}
		fs.writeDouble(deltaX);
		fs.writeDouble(deltaY);
	}

	@Override
	public void read(DataInputStream in) throws IOException {
		super.read(in);
			// Version is already set by constructor (1 for legacy, 2 for new)
			// For new format (version 2), the version byte is written in the stream
			// For legacy format (version 1), no version byte in stream
			if (version >= 2) {
				// New format: read version byte (already validated by constructor)
				in.readByte(); // consume version byte
				deltaX = in.readDouble();
				deltaY = in.readDouble();
			} else {
				// Legacy format: read absolute coordinates directly
				deltaX = in.readDouble();
				deltaY = in.readDouble();
			}
	}

	@Override
	public void execute() {
		MouseHandler mouse = MC.mouseHandler;
		IMouseHandler iMouse = (IMouseHandler)mouse;
		if(iMouse != null) {
			if (version == 1) {
				// Legacy: absolute coordinates
				iMouse.executeOnCursorPos(MC.getWindow().handle(), deltaX, deltaY, deltaX - mouse.xpos(), deltaY - mouse.ypos());
			} else {
				// Current: delta coordinates
				iMouse.executeOnCursorPos(MC.getWindow().handle(), 
					mouse.xpos() + deltaX, mouse.ypos() + deltaY, 
					deltaX, deltaY);
			}
		}
	}
	
	public double getDeltaX() {
		return deltaX;
	}
	
	public double getDeltaY() {
		return deltaY;
	}
	
	public void setDelta(double deltaX, double deltaY) {
		this.deltaX = deltaX;
		this.deltaY = deltaY;
	}
}
