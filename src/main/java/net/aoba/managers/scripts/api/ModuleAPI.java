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
import org.luaj.vm2.lib.ZeroArgFunction;
import org.luaj.vm2.lib.OneArgFunction;
import org.luaj.vm2.lib.TwoArgFunction;
import org.luaj.vm2.lib.ThreeArgFunction;

import net.aoba.Aoba;
import net.aoba.AobaClient;
import net.aoba.module.Category;
import net.aoba.module.Module;
import net.aoba.managers.ModuleManager;
import net.aoba.managers.scripts.LuaModule;
import net.aoba.managers.scripts.ScriptManager;
import net.aoba.managers.scripts.ScriptPermission;
import net.aoba.managers.scripts.ScriptAPI;

import java.util.List;

public class ModuleAPI {
    
    public static void register(Globals globals, LuaTable aobaTable, String scriptName) {
        LuaTable module = new LuaTable();
        aobaTable.set("module", module);
        
        // create - creates a new Lua module (requires MODULE_REGISTER permission)
        module.set("create", new ThreeArgFunction() {
            @Override
            public LuaValue call(LuaValue name, LuaValue description, LuaValue category) {
                if (!ScriptAPI.checkPermission(aobaTable, ScriptPermission.MODULE_REGISTER)) {
                                    AobaClient.LOGGER.warn("[Script:{}] Permission denied: MODULE_REGISTER required for module.create", scriptName);
                    return LuaValue.NIL;
                }
                String catName = category.tojstring();
                Category cat = Category.of(catName);
                
                // Create module table for the script to populate
                LuaTable moduleTable = new LuaTable();
                moduleTable.set("name", name);
                moduleTable.set("description", description);
                moduleTable.set("category", category);
                
                return moduleTable;
            }
        });
        
        // register - registers a module table as a real module (requires MODULE_REGISTER permission)
        module.set("register", new OneArgFunction() {
            @Override
            public LuaValue call(LuaValue moduleTable) {
                if (!ScriptAPI.checkPermission(aobaTable, ScriptPermission.MODULE_REGISTER)) {
                                    AobaClient.LOGGER.warn("[Script:{}] Permission denied: MODULE_REGISTER required for module.register", scriptName);
                    return LuaValue.valueOf(false);
                }
                if (!moduleTable.istable()) return LuaValue.valueOf(false);
                
                LuaTable table = moduleTable.checktable();
                String name = table.get("name").tojstring();
                String desc = table.get("description").optjstring("");
                String catName = table.get("category").optjstring("Other");
                Category cat = Category.of(catName);
                
                // Get the script's globals
                Globals globals = ScriptManager.getInstance().getScriptState(scriptName);
                if (globals == null) return LuaValue.valueOf(false);
                
                        // Get script file path
                        java.io.File scriptFile = ScriptManager.getInstance().getScriptsDir();
                        java.nio.file.Path scriptPath = scriptFile.toPath().resolve(scriptName + ".lua");
                
                // Create LuaModule
                        LuaModule luaModule = new LuaModule(scriptName, name, desc, cat, globals, table, scriptPath);
                
                // Register it
                ScriptManager.getInstance().registerLuaModule(luaModule);
                
                return LuaValue.valueOf(true);
            }
        });
        
        // getModule
        module.set("get", new OneArgFunction() {
            @Override
            public LuaValue call(LuaValue name) {
                Module m = Aoba.getInstance().moduleManager.getModuleByName(name.tojstring());
                if (m != null) {
                    return moduleToTable(m);
                }
                return LuaValue.NIL;
            }
        });
        
        // getState
        module.set("getState", new OneArgFunction() {
            @Override
            public LuaValue call(LuaValue name) {
                                Module m = Aoba.getInstance().moduleManager.getModuleByName(name.tojstring());
                                return m != null ? LuaValue.valueOf(m.state.getValue()) : LuaValue.NIL;
            }
        });
        
        // setState (requires MODULE_MANAGE permission)
        module.set("setState", new TwoArgFunction() {
            @Override
            public LuaValue call(LuaValue name, LuaValue state) {
                if (!ScriptAPI.checkPermission(aobaTable, ScriptPermission.MODULE_MANAGE)) {
                            AobaClient.LOGGER.warn("[Script:{}] Permission denied: MODULE_MANAGE required for module.setState", scriptName);
                    return LuaValue.valueOf(false);
                }
                        Module m = Aoba.getInstance().moduleManager.getModuleByName(name.tojstring());
                if (m != null) {
                            m.state.setValue(state.toboolean());
                    return LuaValue.valueOf(true);
                }
                return LuaValue.valueOf(false);
            }
        });
        
        // toggle (requires MODULE_MANAGE permission)
        module.set("toggle", new OneArgFunction() {
            @Override
            public LuaValue call(LuaValue name) {
                if (!ScriptAPI.checkPermission(aobaTable, ScriptPermission.MODULE_MANAGE)) {
                            AobaClient.LOGGER.warn("[Script:{}] Permission denied: MODULE_MANAGE required for module.toggle", scriptName);
                    return LuaValue.valueOf(false);
                }
                        Module m = Aoba.getInstance().moduleManager.getModuleByName(name.tojstring());
                if (m != null) {
                    m.toggle();
                    return LuaValue.valueOf(true);
                }
                return LuaValue.valueOf(false);
            }
        });
        
        // getAllModules
        module.set("getAll", new ZeroArgFunction() {
            @Override
            public LuaValue call() {
                        List<Module> modules = Aoba.getInstance().moduleManager.modules;
                LuaTable table = new LuaTable();
                int idx = 1;
                for (Module m : modules) {
                    table.set(idx++, moduleToTable(m));
                }
                return table;
            }
        });
        
        // getModulesByCategory
        module.set("getByCategory", new OneArgFunction() {
            @Override
            public LuaValue call(LuaValue category) {
                        Category cat = Category.of(category.tojstring());
                if (cat == null) return new LuaTable();
                
                        List<Module> modules = Aoba.getInstance().moduleManager.modules.stream().filter(m -> m.getCategory() == cat).toList();
                LuaTable table = new LuaTable();
                int idx = 1;
                for (Module m : modules) {
                    table.set(idx++, moduleToTable(m));
                }
                return table;
            }
        });
        
        // getEnabledModules
        module.set("getEnabled", new ZeroArgFunction() {
            @Override
            public LuaValue call() {
                        List<Module> modules = Aoba.getInstance().moduleManager.modules.stream().filter(m -> m.state.getValue()).toList();
                LuaTable table = new LuaTable();
                int idx = 1;
                for (Module m : modules) {
                    table.set(idx++, moduleToTable(m));
                }
                return table;
            }
        });
        
        // isEnabled
        module.set("isEnabled", new OneArgFunction() {
            @Override
            public LuaValue call(LuaValue name) {
                        Module m = Aoba.getInstance().moduleManager.getModuleByName(name.tojstring());
                        return m != null ? LuaValue.valueOf(m.state.getValue()) : LuaValue.valueOf(false);
            }
        });
    }
    
    private static LuaTable moduleToTable(Module m) {
        LuaTable table = new LuaTable();
        table.set("name", LuaValue.valueOf(m.getName()));
        table.set("description", LuaValue.valueOf(m.getDescription()));
        table.set("category", LuaValue.valueOf(m.getCategory().getName()));
            table.set("enabled", LuaValue.valueOf(m.state.getValue()));
            table.set("keybind", LuaValue.valueOf(m.getBind().getValue().getKeyCode()));
        table.set("isLuaModule", LuaValue.valueOf(m instanceof LuaModule));
        
        // Settings
        LuaTable settings = new LuaTable();
        int idx = 1;
        for (net.aoba.settings.Setting<?> s : m.getSettings()) {
            LuaTable st = new LuaTable();
                st.set("id", LuaValue.valueOf(s.ID));
                st.set("name", LuaValue.valueOf(s.displayName));
            st.set("type", LuaValue.valueOf(s.getClass().getSimpleName().replace("Setting", "").toLowerCase()));
            settings.set(idx++, st);
        }
        table.set("settings", settings);
        
        return table;
    }
}