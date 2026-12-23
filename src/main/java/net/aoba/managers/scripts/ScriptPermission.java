/*
 * Aoba Hacked Client
 * Copyright (C) 2019-2024 coltonk9043
 *
 * Licensed under the GNU General Public License, Version 3 or later.
 * See <http://www.gnu.org/licenses/>.
 */

package net.aoba.managers.scripts;

import java.util.EnumSet;
import java.util.Set;

/**
 * Permissions that can be granted to Lua scripts.
 * Scripts must request permissions in their metadata, and users must approve them.
 */
public enum ScriptPermission {
    // File system access
    FILE_READ("file.read", "Read files from disk"),
    FILE_WRITE("file.write", "Write files to disk"),
    FILE_DELETE("file.delete", "Delete files"),
    FILE_LIST("file.list", "List directory contents"),
    
    // Network access
    HTTP_GET("http.get", "Make HTTP GET requests"),
    HTTP_POST("http.post", "Make HTTP POST requests"),
    HTTP_DOWNLOAD("http.download", "Download files via HTTP"),
    WEBSOCKET("websocket", "Create WebSocket connections"),
    
    // Packet manipulation
    PACKET_SEND("packet.send", "Send custom packets"),
    PACKET_RECEIVE("packet.receive", "Listen to incoming packets"),
    PACKET_MODIFY("packet.modify", "Modify/intercept packets"),
    PACKET_CANCEL("packet.cancel", "Cancel outgoing packets"),
    PACKET_INTERCEPT("packet.intercept", "Intercept and cancel packets"),
    
    // Render access
    RENDER_2D("render.2d", "Draw 2D elements (ESP, HUD, etc.)"),
    RENDER_3D("render.3d", "Draw 3D elements (boxes, tracers, etc.)"),
    RENDER_SHADER("render.shader", "Use custom shaders"),
    
    // System access
    COMMAND_EXECUTE("command.execute", "Execute client commands"),
    CHAT_SEND("chat.send", "Send chat messages"),
    SETTINGS_MODIFY("settings.modify", "Modify module settings"),
    MODULE_CONTROL("module.control", "Enable/disable other modules"),
    MODULE_REGISTER("module.register", "Register new modules"),
    MODULE_MANAGE("module.manage", "Manage existing modules (enable/disable/toggle)"),
    
    // Advanced
    ROTATION_CONTROL("rotation.control", "Control player rotation silently"),
    INVENTORY_MANAGE("inventory.manage", "Manage inventory programmatically"),
    ENTITY_INTERACT("entity.interact", "Interact with entities (attack, use, etc.)"),
    BLOCK_INTERACT("block.interact", "Place/break blocks programmatically"),
    
    // Dangerous - require explicit user confirmation
    SYSTEM_EXEC("system.exec", "Execute system commands (DANGEROUS)"),
    JAVA_REFLECTION("java.reflection", "Access Java reflection (DANGEROUS)"),
    NATIVE_ACCESS("native.access", "Access native libraries (DANGEROUS)");
    
    private final String id;
    private final String description;
    
    ScriptPermission(String id, String description) {
        this.id = id;
        this.description = description;
    }
    
    public String getId() {
        return id;
    }
    
    public String getDescription() {
        return description;
    }
    
    public static ScriptPermission fromId(String id) {
        for (ScriptPermission perm : values()) {
            if (perm.id.equals(id)) {
                return perm;
            }
        }
        return null;
    }
    
    /**
     * Get default permissions granted to all scripts (safe operations).
     */
    public static Set<ScriptPermission> getDefaultPermissions() {
        return EnumSet.of(
            FILE_READ,
            HTTP_GET,
            PACKET_RECEIVE,
            RENDER_2D,
            RENDER_3D,
            COMMAND_EXECUTE,
            CHAT_SEND,
            SETTINGS_MODIFY,
            ENTITY_INTERACT,
            BLOCK_INTERACT
        );
    }
    
    /**
     * Get dangerous permissions that require explicit user approval.
     */
    public static Set<ScriptPermission> getDangerousPermissions() {
        return EnumSet.of(
            FILE_WRITE,
            FILE_DELETE,
            HTTP_POST,
            HTTP_DOWNLOAD,
            WEBSOCKET,
            PACKET_SEND,
            PACKET_MODIFY,
            PACKET_CANCEL,
            RENDER_SHADER,
            MODULE_CONTROL,
            ROTATION_CONTROL,
            INVENTORY_MANAGE,
            SYSTEM_EXEC,
            JAVA_REFLECTION,
            NATIVE_ACCESS
        );
    }
    
    /**
     * Check if a permission is dangerous.
     */
    public boolean isDangerous() {
        return getDangerousPermissions().contains(this);
    }
}