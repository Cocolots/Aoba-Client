/*
 * Aoba Hacked Client
 * Copyright (C) 2019-2024 coltonk9043
 *
 * Licensed under the GNU General Public License, Version 3 or later.
 * See <http://www.gnu.org/licenses/>.
 */

package net.aoba.managers.scripts.api;

import org.luaj.vm2.Globals;
import org.luaj.vm2.LuaTable;
import org.luaj.vm2.LuaValue;
import org.luaj.vm2.LuaFunction;
import org.luaj.vm2.lib.ZeroArgFunction;
import org.luaj.vm2.lib.OneArgFunction;
import org.luaj.vm2.lib.TwoArgFunction;

import net.aoba.Aoba;
import net.aoba.AobaClient;
import net.aoba.managers.EventManager;
import net.aoba.event.events.*;
import net.aoba.event.listeners.*;
import net.aoba.managers.scripts.LuaModule;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class EventAPI {
    
    // eventName -> (scriptName -> list of callbacks)
    private static final Map<String, Map<String, java.util.List<LuaFunction>>> eventCallbacks = new ConcurrentHashMap<>();
    
    public static void register(Globals globals, LuaTable aobaTable, String scriptName) {
        LuaTable events = new LuaTable();
        aobaTable.set("events", events);
        
        // subscribe
        events.set("subscribe", new TwoArgFunction() {
            @Override
            public LuaValue call(LuaValue eventName, LuaValue callback) {
                if (!callback.isfunction()) return LuaValue.valueOf(false);
                
                String name = eventName.tojstring();
                eventCallbacks.computeIfAbsent(name, k -> new ConcurrentHashMap<>())
                    .computeIfAbsent(scriptName, k -> new java.util.ArrayList<>())
                    .add(callback.checkfunction());
                
                // Register with actual event manager if not already done
                registerEventListener(name);
                
                return LuaValue.valueOf(true);
            }
        });
        
        // unsubscribe
        events.set("unsubscribe", new TwoArgFunction() {
            @Override
            public LuaValue call(LuaValue eventName, LuaValue callback) {
                String name = eventName.tojstring();
                Map<String, java.util.List<LuaFunction>> scripts = eventCallbacks.get(name);
                if (scripts != null) {
                    java.util.List<LuaFunction> callbacks = scripts.get(scriptName);
                    if (callbacks != null) {
                        callbacks.remove(callback.checkfunction());
                        if (callbacks.isEmpty()) {
                            scripts.remove(scriptName);
                        }
                    }
                }
                return LuaValue.NIL;
            }
        });
        
        // unsubscribeAll (for script unload)
        events.set("unsubscribeAll", new OneArgFunction() {
            @Override
            public LuaValue call(LuaValue scriptName) {
                String name = scriptName.tojstring();
                for (Map<String, java.util.List<LuaFunction>> scripts : eventCallbacks.values()) {
                    scripts.remove(name);
                }
                return LuaValue.NIL;
            }
        });
        
        // Event constants
        LuaTable types = new LuaTable();
        events.set("Type", types);
        types.set("TICK_PRE", LuaValue.valueOf("TickEvent.Pre"));
        types.set("TICK_POST", LuaValue.valueOf("TickEvent.Post"));
        types.set("RENDER_2D", LuaValue.valueOf("RenderEvent.2D"));
        types.set("RENDER_3D", LuaValue.valueOf("RenderEvent.3D"));
        types.set("PACKET_SEND", LuaValue.valueOf("PacketEvent.Send"));
        types.set("PACKET_RECEIVE", LuaValue.valueOf("PacketEvent.Receive"));
        types.set("KEY_PRESS", LuaValue.valueOf("KeyEvent.Press"));
        types.set("KEY_RELEASE", LuaValue.valueOf("KeyEvent.Release"));
        types.set("MOUSE_CLICK", LuaValue.valueOf("MouseEvent.Click"));
        types.set("MOUSE_RELEASE", LuaValue.valueOf("MouseEvent.Release"));
        types.set("CHAT_RECEIVE", LuaValue.valueOf("ChatEvent.Receive"));
        types.set("CHAT_SEND", LuaValue.valueOf("ChatEvent.Send"));
        types.set("ENTITY_SPAWN", LuaValue.valueOf("EntityEvent.Spawn"));
        types.set("ENTITY_DESPAWN", LuaValue.valueOf("EntityEvent.Despawn"));
        types.set("BLOCK_BREAK", LuaValue.valueOf("BlockEvent.Break"));
        types.set("BLOCK_PLACE", LuaValue.valueOf("BlockEvent.Place"));
    }
    
    private static void registerEventListener(String eventName) {
        // This would register with Aoba's EventManager
        // For now, we'll handle it through the LuaModule callbacks
    }
    
    public static void fireEvent(String eventName, Object... args) {
        Map<String, java.util.List<LuaFunction>> scripts = eventCallbacks.get(eventName);
        if (scripts != null) {
            for (Map.Entry<String, java.util.List<LuaFunction>> entry : scripts.entrySet()) {
                for (LuaFunction callback : entry.getValue()) {
                    try {
                        // Convert args to Lua values
                        LuaValue[] luaArgs = new LuaValue[args.length];
                        for (int i = 0; i < args.length; i++) {
                            luaArgs[i] = toLuaValue(args[i]);
                        }
                        callback.invoke(luaArgs);
                    } catch (Exception e) {
                        AobaClient.LOGGER.error("Error in event callback for {}: {}", eventName, e.getMessage());
                    }
                }
            }
        }
    }
    
    public static void subscribe(LuaModule module, String eventName, LuaFunction callback) {
        String scriptName = module.getScriptName();
        eventCallbacks.computeIfAbsent(eventName, k -> new ConcurrentHashMap<>())
            .computeIfAbsent(scriptName, k -> new java.util.ArrayList<>())
            .add(callback);
    }
    
    private static LuaValue toLuaValue(Object obj) {
        if (obj == null) return LuaValue.NIL;
        if (obj instanceof Boolean) return LuaValue.valueOf((Boolean) obj);
        if (obj instanceof Number) return LuaValue.valueOf(((Number) obj).doubleValue());
        if (obj instanceof String) return LuaValue.valueOf((String) obj);
        if (obj instanceof net.aoba.event.events.TickEvent.Pre) return LuaValue.valueOf(0);
        if (obj instanceof net.aoba.event.events.TickEvent.Post) return LuaValue.valueOf(1);
        return LuaValue.valueOf(obj.toString());
    }
}