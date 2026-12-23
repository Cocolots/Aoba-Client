/*
 * Aoba Hacked Client
 * Copyright (C) 2019-2024 coltonk9043
 *
 * Licensed under the GNU General Public License, Version 3 or later.
 * See <http://www.gnu.org/licenses/>.
 */

package net.aoba.managers.scripts;

import org.luaj.vm2.Globals;
import org.luaj.vm2.LuaTable;
import org.luaj.vm2.LuaValue;

import net.aoba.managers.scripts.api.*;

public class ScriptAPI {
    
    public static void register(Globals globals, String scriptName) {
        LuaTable aoba = globals.get("aoba").checktable();
        if (aoba.isnil()) {
            aoba = new LuaTable();
            globals.set("aoba", aoba);
        }
        
        // Store script name for permission checks
        aoba.set("__scriptName", LuaValue.valueOf(scriptName));
        
        // Register all API modules
        PlayerAPI.register(globals, aoba, scriptName);
        WorldAPI.register(globals, aoba, scriptName);
        RenderAPI.register(globals, aoba, scriptName);
        NetworkAPI.register(globals, aoba, scriptName);
        SettingsAPI.register(globals, aoba, scriptName);
        EventAPI.register(globals, aoba, scriptName);
        ModuleAPI.register(globals, aoba, scriptName);
        UtilityAPI.register(globals, aoba, scriptName);
        
        // Add permission check helper
        aoba.set("hasPermission", new org.luaj.vm2.lib.OneArgFunction() {
            @Override
            public LuaValue call(LuaValue permName) {
                ScriptPermission perm = ScriptPermission.fromId(permName.tojstring());
                if (perm != null) {
                    boolean has = ScriptPermissionsManager.getInstance().hasPermission(scriptName, perm);
                    return LuaValue.valueOf(has);
                }
                return LuaValue.valueOf(false);
            }
        });
        
        // Add request permission helper
        aoba.set("requestPermission", new org.luaj.vm2.lib.OneArgFunction() {
            @Override
            public LuaValue call(LuaValue permName) {
                ScriptPermission perm = ScriptPermission.fromId(permName.tojstring());
                if (perm != null) {
                    ScriptPermissionsManager.getInstance().requestPermission(scriptName, perm);
                    return LuaValue.valueOf(true);
                }
                return LuaValue.valueOf(false);
            }
        });
    }
    
    // Helper to create a Lua table with functions
    public static LuaTable createTable(Globals globals, String name) {
        LuaTable table = new LuaTable();
        globals.set(name, table);
        return table;
    }
    
    // Helper to add a Java function to a table
    public static void addFunction(LuaTable table, String name, org.luaj.vm2.LuaFunction func) {
        table.set(name, func);
    }
    
    /**
     * Get the script name from the aoba table.
     */
    public static String getScriptName(LuaTable aoba) {
        LuaValue val = aoba.get("__scriptName");
        return val.isnil() ? "unknown" : val.tojstring();
    }
    
    /**
     * Check permission for the current script context.
     */
    public static boolean checkPermission(LuaTable aoba, ScriptPermission permission) {
        String scriptName = getScriptName(aoba);
        return ScriptPermissionsManager.getInstance().hasPermission(scriptName, permission);
    }
    
    /**
     * Require permission - throws error if not granted.
     */
    public static void requirePermission(LuaTable aoba, ScriptPermission permission) {
        if (!checkPermission(aoba, permission)) {
            throw new SecurityException("Permission denied: " + permission.getId() + 
                ". Request it in your script metadata or ask the user to grant it.");
        }
    }
}