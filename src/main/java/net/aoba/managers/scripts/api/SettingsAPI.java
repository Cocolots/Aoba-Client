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

import net.aoba.AobaClient;
import net.aoba.managers.SettingManager;
import net.aoba.managers.scripts.ScriptPermission;
import net.aoba.managers.scripts.ScriptAPI;

public class SettingsAPI {
    
    public static void register(Globals globals, LuaTable aobaTable, String scriptName) {
        LuaTable settings = new LuaTable();
        aobaTable.set("settings", settings);
        
        // get - get setting value by ID (simplified)
        settings.set("get", new OneArgFunction() {
            @Override
            public LuaValue call(LuaValue id) {
                // Simplified - would need proper implementation
                return LuaValue.NIL;
            }
        });
        
        // set - set setting value by ID (simplified)
        settings.set("set", new TwoArgFunction() {
            @Override
            public LuaValue call(LuaValue id, LuaValue value) {
                // Simplified - would need proper implementation
                return LuaValue.valueOf(false);
            }
        });
        
        // saveConfig - save global config
        settings.set("saveConfig", new ZeroArgFunction() {
            @Override
            public LuaValue call() {
                if (!ScriptAPI.checkPermission(aobaTable, ScriptPermission.SETTINGS_MODIFY)) {
                    AobaClient.LOGGER.warn("[Script:{}] Permission denied: SETTINGS_MODIFY required for settings.saveConfig", scriptName);
                    return LuaValue.valueOf(false);
                }
                try {
                    SettingManager.saveSettings();
                } catch (Exception e) {
                    AobaClient.LOGGER.error("Error saving settings", e);
                    return LuaValue.valueOf(false);
                }
                return LuaValue.valueOf(true);
            }
        });
        
        // loadConfig - load global config
        settings.set("loadConfig", new ZeroArgFunction() {
            @Override
            public LuaValue call() {
                if (!ScriptAPI.checkPermission(aobaTable, ScriptPermission.SETTINGS_MODIFY)) {
                    AobaClient.LOGGER.warn("[Script:{}] Permission denied: SETTINGS_MODIFY required for settings.loadConfig", scriptName);
                    return LuaValue.valueOf(false);
                }
                try {
                    SettingManager.loadSettings();
                } catch (Exception e) {
                    AobaClient.LOGGER.error("Error loading settings", e);
                    return LuaValue.valueOf(false);
                }
                return LuaValue.valueOf(true);
            }
        });
    }
}