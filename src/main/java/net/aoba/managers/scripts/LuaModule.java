/*
 * Aoba Hacked Client
 * Copyright (C) 2019-2024 coltonk9043
 *
 * Licensed under the GNU General Public License, Version 3 or later.
 * See <http://www.gnu.org/licenses/>.
 */

package net.aoba.managers.scripts;

import org.luaj.vm2.Globals;
import org.luaj.vm2.LuaFunction;
import org.luaj.vm2.LuaTable;
import org.luaj.vm2.LuaValue;

import net.aoba.Aoba;
import net.aoba.AobaClient;
import net.aoba.module.Category;
import net.aoba.module.Module;
import net.aoba.managers.ModuleManager;
import net.aoba.settings.Setting;
import net.aoba.settings.types.*;
import net.aoba.managers.scripts.ScriptPermission;
import net.aoba.managers.scripts.api.EventAPI;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class LuaModule extends Module {
    private final String scriptName;
    private final Globals globals;
    private final LuaTable moduleTable;
    private final Map<String, Setting<?>> settings = new HashMap<>();
    private final List<LuaFunction> tickCallbacks = new ArrayList<>();
    private final List<LuaFunction> enableCallbacks = new ArrayList<>();
    private final List<LuaFunction> disableCallbacks = new ArrayList<>();
    private final java.nio.file.Path scriptPath;
    private String errorMessage;
    
    public LuaModule(String scriptName, String name, String description, Category category, Globals globals, LuaTable moduleTable, java.nio.file.Path scriptPath) {
        super(name);
        this.scriptName = scriptName;
        this.globals = globals;
        this.moduleTable = moduleTable;
        this.scriptPath = scriptPath;
        setCategory(category);
        setDescription(description);
        
        // Register settings defined in the module table
        registerSettings();
        
        // Register callbacks
        registerCallbacks();
    }
    
    private void registerSettings() {
        LuaValue settingsTable = moduleTable.get("settings");
        if (settingsTable.istable()) {
            LuaTable table = settingsTable.checktable();
            for (LuaValue key : table.keys()) {
                String settingName = key.tojstring();
                LuaValue value = table.get(key);
                if (value.istable()) {
                    createSettingFromTable(settingName, value.checktable());
                }
            }
        }
    }
    
    private void createSettingFromTable(String name, LuaTable table) {
        String type = table.get("type").tojstring();
        String displayName = table.get("displayName").tojstring();
        String description = table.get("description").optjstring(displayName);
        
        Setting<?> setting = null;
        
        switch (type.toLowerCase()) {
            case "boolean": {
                boolean defaultValue = table.get("default").optboolean(false);
                BooleanSetting s = BooleanSetting.builder()
                    .id(scriptName + "_" + name)
                    .displayName(displayName)
                    .description(description)
                    .defaultValue(defaultValue)
                    .build();
                setting = s;
                break;
            }
            case "float": {
                float defaultValue = (float) table.get("default").optdouble(0.0);
                float min = (float) table.get("min").optdouble(-Float.MAX_VALUE);
                float max = (float) table.get("max").optdouble(Float.MAX_VALUE);
                float step = (float) table.get("step").optdouble(0.1);
                FloatSetting s = FloatSetting.builder()
                    .id(scriptName + "_" + name)
                    .displayName(displayName)
                    .description(description)
                    .defaultValue(defaultValue)
                    .minValue(min)
                    .maxValue(max)
                    .step(step)
                    .build();
                setting = s;
                break;
            }
            case "int":
            case "integer": {
                int defaultValue = table.get("default").optint(0);
                int min = table.get("min").optint(Integer.MIN_VALUE);
                int max = table.get("max").optint(Integer.MAX_VALUE);
                net.aoba.settings.types.IntegerSetting s = net.aoba.settings.types.IntegerSetting.builder()
                    .id(scriptName + "_" + name)
                    .displayName(displayName)
                    .description(description)
                    .defaultValue(defaultValue)
                    .minValue(min)
                    .maxValue(max)
                    .build();
                setting = s;
                break;
            }
            case "string": {
                String defaultValue = table.get("default").optjstring("");
                StringSetting s = StringSetting.builder()
                    .id(scriptName + "_" + name)
                    .displayName(displayName)
                    .description(description)
                    .defaultValue(defaultValue)
                    .build();
                setting = s;
                break;
            }
            case "enum": {
                            // For enum settings, use StringSetting since we can't create enum values from Lua without the enum class
                String defaultValue = table.get("default").optjstring("");
                LuaValue values = table.get("values");
                String[] options = new String[0];
                if (values.istable()) {
                    List<String> opts = new ArrayList<>();
                                for (LuaValue key : values.checktable().keys()) {
                                    opts.add(values.checktable().get(key).tojstring());
                    }
                    options = opts.toArray(new String[0]);
                }
                            // Use StringSetting with the first option as default if available
                            StringSetting s = StringSetting.builder()
                    .id(scriptName + "_" + name)
                    .displayName(displayName)
                    .description(description)
                                .defaultValue(defaultValue.isEmpty() && options.length > 0 ? options[0] : defaultValue)
                    .build();
                setting = s;
                break;
            }
            case "keybind": {
                int defaultValue = table.get("default").optint(0);
                KeybindSetting s = KeybindSetting.builder()
                    .id(scriptName + "_" + name)
                    .displayName(displayName)
                    .description(description)
                                .defaultValue(net.aoba.utils.input.Keybind.from(defaultValue))
                    .build();
                setting = s;
                break;
            }
        }
        
        if (setting != null) {
            settings.put(name, setting);
            addSetting(setting);
        }
    }
    
    private void registerCallbacks() {
        // onEnable
        LuaValue onEnable = moduleTable.get("onEnable");
        if (onEnable.isfunction()) {
            enableCallbacks.add(onEnable.checkfunction());
        }
        
        // onDisable
        LuaValue onDisable = moduleTable.get("onDisable");
        if (onDisable.isfunction()) {
            disableCallbacks.add(onDisable.checkfunction());
        }
        
        // onTick
        LuaValue onTick = moduleTable.get("onTick");
        if (onTick.isfunction()) {
            tickCallbacks.add(onTick.checkfunction());
        }
        
        // Register event callbacks from moduleTable.events
        LuaValue events = moduleTable.get("events");
        if (events.istable()) {
            LuaTable eventsTable = events.checktable();
            for (LuaValue key : eventsTable.keys()) {
                String eventName = key.tojstring();
                LuaValue callback = eventsTable.get(key);
                if (callback.isfunction()) {
                            net.aoba.managers.scripts.api.EventAPI.subscribe(this, eventName, callback.checkfunction());
                }
            }
        }
    }
    
    @Override
    public void onEnable() {
        for (LuaFunction cb : enableCallbacks) {
            try {
                cb.call();
            } catch (Exception e) {
                    AobaClient.LOGGER.error("Error in onEnable for {}: {}", getName(), e.getMessage());
            }
        }
    }
    
    @Override
    public void onDisable() {
        for (LuaFunction cb : disableCallbacks) {
            try {
                cb.call();
            } catch (Exception e) {
                    AobaClient.LOGGER.error("Error in onDisable for {}: {}", getName(), e.getMessage());
            }
        }
    }
    
    @Override
        public void onToggle() {
            // Called when module state changes (both enable and disable)
        }
    
    public void onTick(net.aoba.event.events.TickEvent.Pre event) {
        for (LuaFunction cb : tickCallbacks) {
            try {
                    cb.call(LuaValue.valueOf("PRE"));
            } catch (Exception e) {
                    AobaClient.LOGGER.error("Error in onTick for {}: {}", getName(), e.getMessage());
            }
        }
        }
    
        public void onTick(net.aoba.event.events.TickEvent.Post event) {
            for (LuaFunction cb : tickCallbacks) {
                try {
                    cb.call(LuaValue.valueOf("POST"));
                } catch (Exception e) {
                    AobaClient.LOGGER.error("Error in onTick for {}: {}", getName(), e.getMessage());
            }
        }
    }    
    public String getScriptName() {
        return scriptName;
    }
    
    public Globals getGlobals() {
        return globals;
    }
    
    public LuaTable getModuleTable() {
        return moduleTable;
    }
    
    public Setting<?> getSetting(String name) {
        return settings.get(name);
    }
    
    public <T> T getSettingValue(String name) {
        Setting<?> setting = settings.get(name);
        return setting != null ? (T) setting.getValue() : null;
    }
    
    public java.nio.file.Path getScriptPath() {
        return scriptPath;
    }
    
    public String getDescription() {
        return moduleTable.get("description").optjstring("");
    }
    
    public String getAuthor() {
        return moduleTable.get("author").optjstring("");
    }
    
    public String getVersion() {
        return moduleTable.get("version").optjstring("1.0");
    }
    
    public String getErrorMessage() {
        return errorMessage;
    }
    
    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }
    
        public Set<ScriptPermission> getRequiredPermissions() {
            LuaValue permissionsValue = moduleTable.get("permissions");
            if (!permissionsValue.istable()) {
                return EnumSet.noneOf(ScriptPermission.class);
            }
        
            LuaTable permissionsTable = permissionsValue.checktable();
            Set<ScriptPermission> permissions = EnumSet.noneOf(ScriptPermission.class);
        
                    for (LuaValue key : permissionsTable.keys()) {
                        LuaValue value = permissionsTable.get(key);
                String permName = value.tojstring();
                try {
                    ScriptPermission perm = ScriptPermission.valueOf(permName.toUpperCase());
                    permissions.add(perm);
                } catch (IllegalArgumentException e) {
                    // Invalid permission name, skip
                }
            }
        
            return permissions;
        }
}