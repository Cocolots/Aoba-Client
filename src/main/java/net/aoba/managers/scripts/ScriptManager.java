/*
 * Aoba Hacked Client
 * Copyright (C) 2019-2024 coltonk9043
 *
 * Licensed under the GNU General Public License, Version 3 or later.
 * See <http://www.gnu.org/licenses/>.
 */

package net.aoba.managers.scripts;

import org.luaj.vm2.Globals;
import org.luaj.vm2.LuaValue;
import org.luaj.vm2.lib.jse.JsePlatform;

import net.aoba.Aoba;
import net.aoba.AobaClient;
import net.aoba.module.Module;
import net.aoba.managers.ModuleManager;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class ScriptManager {
    private static ScriptManager INSTANCE;
    
    private final Map<String, Globals> scriptStates = new ConcurrentHashMap<>();
    private final Map<String, LuaModule> loadedModules = new ConcurrentHashMap<>();
    private final Map<String, File> scriptFiles = new HashMap<>();
    private final List<String> loadErrors = new ArrayList<>();
    private final File scriptsDir;
    
    public ScriptManager() {
        this.scriptsDir = new File(Aoba.getInstance().getConfigDir(), "scripts");
        if (!scriptsDir.exists()) {
            scriptsDir.mkdirs();
        }
    }
    
    public static ScriptManager getInstance() {
        if (INSTANCE == null) {
            INSTANCE = new ScriptManager();
        }
        return INSTANCE;
    }
    
    public void initialize() {
            AobaClient.LOGGER.info("Initializing Lua Script Engine...");
        discoverScripts();
        ScriptLoader.createAllExamples();
        loadAllScripts();
            AobaClient.LOGGER.info("Lua Script Engine initialized. Loaded {} scripts.", loadedModules.size());
    }
    
    private void discoverScripts() {
        scriptFiles.clear();
        File[] files = scriptsDir.listFiles((dir, name) -> name.endsWith(".lua"));
        if (files != null) {
            for (File file : files) {
                String scriptName = file.getName().replace(".lua", "");
                scriptFiles.put(scriptName, file);
            }
        }
    }
    
    public void loadAllScripts() {
        loadErrors.clear();
        for (Map.Entry<String, File> entry : scriptFiles.entrySet()) {
            try {
                loadScript(entry.getKey(), entry.getValue());
            } catch (Exception e) {
                String error = "Failed to load script " + entry.getKey() + ": " + e.getMessage();
                            AobaClient.LOGGER.error(error, e);
                loadErrors.add(error);
            }
        }
    }
    
    public void loadScript(String name, File file) {
        if (loadedModules.containsKey(name)) {
            unloadScript(name);
        }
        
        Globals globals = JsePlatform.standardGlobals();
        
        // Sandbox: restrict dangerous functions
        sandboxGlobals(globals);
        
        // Register Aoba API
        ScriptAPI.register(globals, name);
        
        // Load and execute script
        LuaValue chunk = globals.loadfile(file.getAbsolutePath());
        if (chunk.isnil()) {
            throw new RuntimeException("Failed to compile script: " + file.getName());
        }
        
        LuaValue result = chunk.call();
        if (!result.isnil() && result.isboolean() && !result.toboolean()) {
            throw new RuntimeException("Script returned false: " + file.getName());
        }
        
        scriptStates.put(name, globals);
                AobaClient.LOGGER.info("Loaded Lua script: {}", name);
    }
    
    private void sandboxGlobals(Globals globals) {
        // Remove dangerous functions
        globals.set("os", LuaValue.NIL);
        globals.set("io", LuaValue.NIL);
        globals.set("package", LuaValue.NIL);
        globals.set("require", LuaValue.NIL);
        globals.set("dofile", LuaValue.NIL);
        globals.set("loadfile", LuaValue.NIL);
        globals.set("load", LuaValue.NIL);
        globals.set("loadstring", LuaValue.NIL);
        
        // Safe alternatives will be provided via ScriptAPI
        globals.set("print", globals.get("print")); // Keep print for debugging
    }
    
    public void unloadScript(String name) {
        LuaModule module = loadedModules.remove(name);
        if (module != null) {
                Aoba.getInstance().moduleManager.removeModule(module);
                AobaClient.LOGGER.info("Unloaded Lua module: {}", module.getName());
        }
        scriptStates.remove(name);
    }
    
    public void reloadScript(String name) {
        File file = scriptFiles.get(name);
        if (file != null) {
            loadScript(name, file);
        }
    }
    
    public void reloadAllScripts() {
        discoverScripts();
        loadAllScripts();
    }
    
    public void registerLuaModule(LuaModule module) {
        String name = module.getScriptName();
        loadedModules.put(name, module);
            Aoba.getInstance().moduleManager.addModule(module);
            AobaClient.LOGGER.info("Registered Lua module: {} from script {}", module.getName(), name);
    }
    
    public void unregisterLuaModule(String scriptName) {
        LuaModule module = loadedModules.remove(scriptName);
        if (module != null) {
                Aoba.getInstance().moduleManager.removeModule(module);
        }
    }
    
    public Globals getScriptState(String name) {
        return scriptStates.get(name);
    }
    
    public LuaModule getModule(String scriptName) {
        return loadedModules.get(scriptName);
    }
    
    public List<String> getLoadedScripts() {
        return new ArrayList<>(scriptFiles.keySet());
    }
    
    public List<String> getLoadErrors() {
        return new ArrayList<>(loadErrors);
    }
    
    public File getScriptsDir() {
        return scriptsDir;
    }
    
    public List<LuaModule> getLoadedModules() {
        return new ArrayList<>(loadedModules.values());
    }
    
    public LuaModule getScript(String name) {
        return loadedModules.get(name);
    }
    
    public void setScriptEnabled(String name, boolean enabled) {
        LuaModule module = loadedModules.get(name);
        if (module != null) {
                if (enabled && !module.state.getValue()) {
                module.enable();
                } else if (!enabled && module.state.getValue()) {
                module.disable();
            }
        }
    }
    
    public void shutdown() {
        for (String name : new ArrayList<>(loadedModules.keySet())) {
            unloadScript(name);
        }
        scriptStates.clear();
        scriptFiles.clear();
    }
}