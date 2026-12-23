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

import net.aoba.Aoba;
import net.aoba.settings.Setting;
import net.aoba.settings.types.*;
import net.aoba.module.Module;
import net.aoba.module.ModuleManager;

import java.util.Map;

public class SettingsAPI {
    
    public static void register(Globals globals, LuaTable aobaTable, String scriptName) {
        LuaTable settings = new LuaTable();
        aobaTable.set("settings", settings);
        
        // getSetting
        settings.set("get", new OneArgFunction() {
            @Override
            public LuaValue call(LuaValue id) {
                Setting<?> setting = Aoba.getInstance().settingManager.getSettingById(id.tojstring());
                if (setting != null) {
                    return settingToTable(setting);
                }
                return LuaValue.NIL;
            }
        });
        
        // getValue
        settings.set("getValue", new OneArgFunction() {
            @Override
            public LuaValue call(LuaValue id) {
                Setting<?> setting = Aoba.getInstance().settingManager.getSettingById(id.tojstring());
                if (setting != null) {
                    return valueToLua(setting.getValue());
                }
                return LuaValue.NIL;
            }
        });
        
        // setValue
        settings.set("setValue", new TwoArgFunction() {
            @Override
            public LuaValue call(LuaValue id, LuaValue value) {
                Setting<?> setting = Aoba.getInstance().settingManager.getSettingById(id.tojstring());
                if (setting != null) {
                    try {
                        setting.setValue(luaToValue(setting, value));
                        return LuaValue.valueOf(true);
                    } catch (Exception e) {
                        Aoba.LOGGER.error("Error setting value: {}", e.getMessage());
                    }
                }
                return LuaValue.valueOf(false);
            }
        });
        
        // getModuleSetting
        settings.set("getModuleSetting", new TwoArgFunction() {
            @Override
            public LuaValue call(LuaValue moduleName, LuaValue settingId) {
                Module module = ModuleManager.getInstance().getModuleByName(moduleName.tojstring());
                if (module != null) {
                    Setting<?> setting = module.getSetting(settingId.tojstring());
                    if (setting != null) {
                        return settingToTable(setting);
                    }
                }
                return LuaValue.NIL;
            }
        });
        
        // getModuleSettingValue
        settings.set("getModuleSettingValue", new TwoArgFunction() {
            @Override
            public LuaValue call(LuaValue moduleName, LuaValue settingId) {
                Module module = ModuleManager.getInstance().getModuleByName(moduleName.tojstring());
                if (module != null) {
                    Setting<?> setting = module.getSetting(settingId.tojstring());
                    if (setting != null) {
                        return valueToLua(setting.getValue());
                    }
                }
                return LuaValue.NIL;
            }
        });
        
        // setModuleSettingValue
        settings.set("setModuleSettingValue", new org.luaj.vm2.lib.ThreeArgFunction() {
            @Override
            public LuaValue call(LuaValue moduleName, LuaValue settingId, LuaValue value) {
                Module module = ModuleManager.getInstance().getModuleByName(moduleName.tojstring());
                if (module != null) {
                    Setting<?> setting = module.getSetting(settingId.tojstring());
                    if (setting != null) {
                        try {
                            setting.setValue(luaToValue(setting, value));
                            return LuaValue.valueOf(true);
                        } catch (Exception e) {
                            Aoba.LOGGER.error("Error setting module value: {}", e.getMessage());
                        }
                    }
                }
                return LuaValue.valueOf(false);
            }
        });
        
        // getAllSettings
        settings.set("getAll", new ZeroArgFunction() {
            @Override
            public LuaValue call() {
                Map<String, Setting<?>> all = Aoba.getInstance().settingManager.getSettings();
                LuaTable table = new LuaTable();
                int idx = 1;
                for (Setting<?> s : all.values()) {
                    table.set(idx++, settingToTable(s));
                }
                return table;
            }
        });
        
        // getModuleSettings
        settings.set("getModuleSettings", new OneArgFunction() {
            @Override
            public LuaValue call(LuaValue moduleName) {
                Module module = ModuleManager.getInstance().getModuleByName(moduleName.tojstring());
                if (module != null) {
                    LuaTable table = new LuaTable();
                    int idx = 1;
                    for (Setting<?> s : module.getSettings()) {
                        table.set(idx++, settingToTable(s));
                    }
                    return table;
                }
                return LuaValue.NIL;
            }
        });
        
        // saveConfig (requires SETTINGS_CONFIG permission)
        settings.set("saveConfig", new ZeroArgFunction() {
            @Override
            public LuaValue call() {
                if (!ScriptAPI.checkPermission(aobaTable, ScriptPermission.SETTINGS_CONFIG)) {
                    Aoba.LOGGER.warn("[Script:{}] Permission denied: SETTINGS_CONFIG required for settings.saveConfig", scriptName);
                    return LuaValue.NIL;
                }
                Aoba.getInstance().configManager.saveConfig();
                return LuaValue.NIL;
            }
        });
        
        // loadConfig (requires SETTINGS_CONFIG permission)
        settings.set("loadConfig", new ZeroArgFunction() {
            @Override
            public LuaValue call() {
                if (!ScriptAPI.checkPermission(aobaTable, ScriptPermission.SETTINGS_CONFIG)) {
                    Aoba.LOGGER.warn("[Script:{}] Permission denied: SETTINGS_CONFIG required for settings.loadConfig", scriptName);
                    return LuaValue.NIL;
                }
                Aoba.getInstance().configManager.loadConfig();
                return LuaValue.NIL;
            }
        });
    }
    
    private static LuaTable settingToTable(Setting<?> setting) {
        LuaTable table = new LuaTable();
        table.set("id", LuaValue.valueOf(setting.getId()));
        table.set("displayName", LuaValue.valueOf(setting.getDisplayName()));
        table.set("description", LuaValue.valueOf(setting.getDescription()));
        table.set("value", valueToLua(setting.getValue()));
        table.set("type", LuaValue.valueOf(setting.getClass().getSimpleName().replace("Setting", "").toLowerCase()));
        
        if (setting instanceof FloatSetting fs) {
            table.set("min", LuaValue.valueOf(fs.getMinValue()));
            table.set("max", LuaValue.valueOf(fs.getMaxValue()));
            table.set("step", LuaValue.valueOf(fs.getStep()));
        } else if (setting instanceof net.aoba.settings.types.IntegerSetting is) {
            table.set("min", LuaValue.valueOf(is.getMinValue()));
            table.set("max", LuaValue.valueOf(is.getMaxValue()));
        } else if (setting instanceof EnumSetting es) {
            LuaTable values = new LuaTable();
            int idx = 1;
            for (String v : es.getValues()) {
                values.set(idx++, LuaValue.valueOf(v));
            }
            table.set("values", values);
        }
        
        return table;
    }
    
    private static LuaValue valueToLua(Object value) {
        if (value == null) return LuaValue.NIL;
        if (value instanceof Boolean) return LuaValue.valueOf((Boolean) value);
        if (value instanceof Number) return LuaValue.valueOf(((Number) value).doubleValue());
        if (value instanceof String) return LuaValue.valueOf((String) value);
        return LuaValue.valueOf(value.toString());
    }
    
    private static Object luaToValue(Setting<?> setting, LuaValue value) {
        if (setting instanceof BooleanSetting) {
            return value.toboolean();
        } else if (setting instanceof FloatSetting) {
            return (float) value.todouble();
        } else if (setting instanceof net.aoba.settings.types.IntegerSetting) {
            return value.toint();
        } else if (setting instanceof StringSetting) {
            return value.tojstring();
        } else if (setting instanceof EnumSetting) {
            return value.tojstring();
        } else if (setting instanceof KeybindSetting) {
            return value.toint();
        } else if (setting instanceof ColorSetting) {
            return value.toint();
        }
        return value.tojstring();
    }
}