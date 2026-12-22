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
        
        // Register all API modules
        PlayerAPI.register(globals, aoba, scriptName);
        WorldAPI.register(globals, aoba, scriptName);
        RenderAPI.register(globals, aoba, scriptName);
        NetworkAPI.register(globals, aoba, scriptName);
        SettingsAPI.register(globals, aoba, scriptName);
        EventAPI.register(globals, aoba, scriptName);
        ModuleAPI.register(globals, aoba, scriptName);
        UtilityAPI.register(globals, aoba, scriptName);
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
}