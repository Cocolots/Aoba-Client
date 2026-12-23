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
import net.minecraft.client.Minecraft;

import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Base64;

public class UtilityAPI {
    
    public static void register(Globals globals, LuaTable aobaTable, String scriptName) {
        LuaTable util = new LuaTable();
        aobaTable.set("util", util);
        
        // File I/O (requires FILE_READ/FILE_WRITE permissions)
        util.set("readFile", new OneArgFunction() {
            @Override
            public LuaValue call(LuaValue path) {
                if (!ScriptAPI.checkPermission(aobaTable, ScriptPermission.FILE_READ)) {
                    Aoba.LOGGER.warn("[Script:{}] Permission denied: FILE_READ required for readFile", scriptName);
                    return LuaValue.NIL;
                }
                try {
                    Path p = Paths.get(path.tojstring());
                    if (!p.isAbsolute()) {
                        p = Paths.get(Aoba.getInstance().getConfigDir().getAbsolutePath(), "scripts", path.tojstring());
                    }
                    String content = Files.readString(p);
                    return LuaValue.valueOf(content);
                } catch (IOException e) {
                    Aoba.LOGGER.error("Error reading file: {}", e.getMessage());
                    return LuaValue.NIL;
                }
            }
        });
        
        util.set("writeFile", new TwoArgFunction() {
            @Override
            public LuaValue call(LuaValue path, LuaValue content) {
                if (!ScriptAPI.checkPermission(aobaTable, ScriptPermission.FILE_WRITE)) {
                    Aoba.LOGGER.warn("[Script:{}] Permission denied: FILE_WRITE required for writeFile", scriptName);
                    return LuaValue.valueOf(false);
                }
                try {
                    Path p = Paths.get(path.tojstring());
                    if (!p.isAbsolute()) {
                        p = Paths.get(Aoba.getInstance().getConfigDir().getAbsolutePath(), "scripts", path.tojstring());
                    }
                    Files.createDirectories(p.getParent());
                    Files.writeString(p, content.tojstring());
                    return LuaValue.valueOf(true);
                } catch (IOException e) {
                    Aoba.LOGGER.error("Error writing file: {}", e.getMessage());
                    return LuaValue.valueOf(false);
                }
            }
        });
        
        util.set("fileExists", new OneArgFunction() {
            @Override
            public LuaValue call(LuaValue path) {
                if (!ScriptAPI.checkPermission(aobaTable, ScriptPermission.FILE_READ)) {
                    Aoba.LOGGER.warn("[Script:{}] Permission denied: FILE_READ required for fileExists", scriptName);
                    return LuaValue.valueOf(false);
                }
                Path p = Paths.get(path.tojstring());
                if (!p.isAbsolute()) {
                    p = Paths.get(Aoba.getInstance().getConfigDir().getAbsolutePath(), "scripts", path.tojstring());
                }
                return LuaValue.valueOf(Files.exists(p));
            }
        });
        
        util.set("deleteFile", new OneArgFunction() {
            @Override
            public LuaValue call(LuaValue path) {
                if (!ScriptAPI.checkPermission(aobaTable, ScriptPermission.FILE_WRITE)) {
                    Aoba.LOGGER.warn("[Script:{}] Permission denied: FILE_WRITE required for deleteFile", scriptName);
                    return LuaValue.valueOf(false);
                }
                try {
                    Path p = Paths.get(path.tojstring());
                    if (!p.isAbsolute()) {
                        p = Paths.get(Aoba.getInstance().getConfigDir().getAbsolutePath(), "scripts", path.tojstring());
                    }
                    return LuaValue.valueOf(Files.deleteIfExists(p));
                } catch (IOException e) {
                    return LuaValue.valueOf(false);
                }
            }
        });
        
        util.set("listFiles", new OneArgFunction() {
            @Override
            public LuaValue call(LuaValue dir) {
                if (!ScriptAPI.checkPermission(aobaTable, ScriptPermission.FILE_READ)) {
                    Aoba.LOGGER.warn("[Script:{}] Permission denied: FILE_READ required for listFiles", scriptName);
                    return new LuaTable();
                }
                try {
                    Path p = Paths.get(dir.tojstring());
                    if (!p.isAbsolute()) {
                        p = Paths.get(Aoba.getInstance().getConfigDir().getAbsolutePath(), "scripts", dir.tojstring());
                    }
                    LuaTable table = new LuaTable();
                    int idx = 1;
                    Files.list(p).forEach(file -> {
                        table.set(idx++, LuaValue.valueOf(file.getFileName().toString()));
                    });
                    return table;
                } catch (IOException e) {
                    return new LuaTable();
                }
            }
        });
        
        // HTTP (requires NETWORK_HTTP permission)
        util.set("httpGet", new OneArgFunction() {
            @Override
            public LuaValue call(LuaValue url) {
                if (!ScriptAPI.checkPermission(aobaTable, ScriptPermission.NETWORK_HTTP)) {
                    Aoba.LOGGER.warn("[Script:{}] Permission denied: NETWORK_HTTP required for httpGet", scriptName);
                    return LuaValue.NIL;
                }
                try {
                    HttpURLConnection conn = (HttpURLConnection) new URL(url.tojstring()).openConnection();
                    conn.setRequestMethod("GET");
                    conn.setConnectTimeout(5000);
                    conn.setReadTimeout(10000);
                    
                    if (conn.getResponseCode() == 200) {
                        BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                        StringBuilder sb = new StringBuilder();
                        String line;
                        while ((line = reader.readLine()) != null) {
                            sb.append(line).append("\n");
                        }
                        reader.close();
                        return LuaValue.valueOf(sb.toString());
                    }
                    return LuaValue.NIL;
                } catch (Exception e) {
                    Aoba.LOGGER.error("HTTP GET error: {}", e.getMessage());
                    return LuaValue.NIL;
                }
            }
        });
        
        util.set("httpPost", new TwoArgFunction() {
            @Override
            public LuaValue call(LuaValue url, LuaValue data) {
                if (!ScriptAPI.checkPermission(aobaTable, ScriptPermission.NETWORK_HTTP)) {
                    Aoba.LOGGER.warn("[Script:{}] Permission denied: NETWORK_HTTP required for httpPost", scriptName);
                    return LuaValue.NIL;
                }
                try {
                    HttpURLConnection conn = (HttpURLConnection) new URL(url.tojstring()).openConnection();
                    conn.setRequestMethod("POST");
                    conn.setDoOutput(true);
                    conn.setConnectTimeout(5000);
                    conn.setReadTimeout(10000);
                    conn.setRequestProperty("Content-Type", "application/json");
                    
                    try (OutputStream os = conn.getOutputStream()) {
                        os.write(data.tojstring().getBytes());
                    }
                    
                    if (conn.getResponseCode() == 200) {
                        BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                        StringBuilder sb = new StringBuilder();
                        String line;
                        while ((line = reader.readLine()) != null) {
                            sb.append(line).append("\n");
                        }
                        reader.close();
                        return LuaValue.valueOf(sb.toString());
                    }
                    return LuaValue.NIL;
                } catch (Exception e) {
                    Aoba.LOGGER.error("HTTP POST error: {}", e.getMessage());
                    return LuaValue.NIL;
                }
            }
        });
        
        // JSON
        util.set("jsonParse", new OneArgFunction() {
            @Override
            public LuaValue call(LuaValue json) {
                try {
                    return jsonToLua(new com.google.gson.JsonParser().parse(json.tojstring()));
                } catch (Exception e) {
                    Aoba.LOGGER.error("JSON parse error: {}", e.getMessage());
                    return LuaValue.NIL;
                }
            }
        });
        
        util.set("jsonStringify", new OneArgFunction() {
            @Override
            public LuaValue call(LuaValue value) {
                try {
                    com.google.gson.JsonElement elem = luaToJson(value);
                    return LuaValue.valueOf(new com.google.gson.GsonBuilder().setPrettyPrinting().create().toJson(elem));
                } catch (Exception e) {
                    Aoba.LOGGER.error("JSON stringify error: {}", e.getMessage());
                    return LuaValue.NIL;
                }
            }
        });
        
        // Base64
        util.set("base64Encode", new OneArgFunction() {
            @Override
            public LuaValue call(LuaValue data) {
                return LuaValue.valueOf(Base64.getEncoder().encodeToString(data.tojstring().getBytes()));
            }
        });
        
        util.set("base64Decode", new OneArgFunction() {
            @Override
            public LuaValue call(LuaValue data) {
                try {
                    return LuaValue.valueOf(new String(Base64.getDecoder().decode(data.tojstring())));
                } catch (Exception e) {
                    return LuaValue.NIL;
                }
            }
        });
        
        // Math helpers
        util.set("distance", new FourArgFunction() {
            @Override
            public LuaValue call(LuaValue x1, LuaValue y1, LuaValue x2, LuaValue y2) {
                double dx = x2.tofloat() - x1.tofloat();
                double dy = y2.tofloat() - y1.tofloat();
                return LuaValue.valueOf(Math.sqrt(dx * dx + dy * dy));
            }
        });
        
        util.set("distance3D", new SixArgFunction() {
            @Override
            public LuaValue call(LuaValue x1, LuaValue y1, LuaValue z1, LuaValue x2, LuaValue y2, LuaValue z2) {
                double dx = x2.tofloat() - x1.tofloat();
                double dy = y2.tofloat() - y1.tofloat();
                double dz = z2.tofloat() - z1.tofloat();
                return LuaValue.valueOf(Math.sqrt(dx * dx + dy * dy + dz * dz));
            }
        });
        
        util.set("lerp", new ThreeArgFunction() {
            @Override
            public LuaValue call(LuaValue a, LuaValue b, LuaValue t) {
                return LuaValue.valueOf(a.tofloat() + (b.tofloat() - a.tofloat()) * t.tofloat());
            }
        });
        
        util.set("clamp", new ThreeArgFunction() {
            @Override
            public LuaValue call(LuaValue value, LuaValue min, LuaValue max) {
                float v = value.tofloat();
                float mi = min.tofloat();
                float ma = max.tofloat();
                return LuaValue.valueOf(Math.max(mi, Math.min(ma, v)));
            }
        });
        
        // Time
        util.set("getTime", new ZeroArgFunction() {
            @Override
            public LuaValue call() {
                return LuaValue.valueOf(System.currentTimeMillis());
            }
        });
        
        util.set("getTickTime", new ZeroArgFunction() {
            @Override
            public LuaValue call() {
                return LuaValue.valueOf(Minecraft.getInstance().level != null ? Minecraft.getInstance().level.getGameTime() : 0);
            }
        });
        
        // Logging
        util.set("log", new OneArgFunction() {
            @Override
            public LuaValue call(LuaValue msg) {
                Aoba.LOGGER.info("[Script:{}] {}", scriptName, msg.tojstring());
                return LuaValue.NIL;
            }
        });
        
        util.set("warn", new OneArgFunction() {
            @Override
            public LuaValue call(LuaValue msg) {
                Aoba.LOGGER.warn("[Script:{}] {}", scriptName, msg.tojstring());
                return LuaValue.NIL;
            }
        });
        
        util.set("error", new OneArgFunction() {
            @Override
            public LuaValue call(LuaValue msg) {
                Aoba.LOGGER.error("[Script:{}] {}", scriptName, msg.tojstring());
                return LuaValue.NIL;
            }
        });
        
        // Toast/notification
        util.set("toast", new TwoArgFunction() {
            @Override
            public LuaValue call(LuaValue title, LuaValue message) {
                Minecraft.getInstance().execute(() -> {
                    Minecraft.getInstance().getToasts().addToast(new net.minecraft.client.gui.toasts.SystemToast(
                        net.minecraft.client.gui.toasts.SystemToast.MULTIPLAYER_CONNECTION,
                        net.minecraft.network.chat.Component.literal(title.tojstring()),
                        net.minecraft.network.chat.Component.literal(message.tojstring())
                    ));
                });
                return LuaValue.NIL;
            }
        });
        
        // Chat message
        util.set("chat", new OneArgFunction() {
            @Override
            public LuaValue call(LuaValue message) {
                Minecraft.getInstance().execute(() -> {
                    net.aoba.managers.CommandManager.sendChatMessage(message.tojstring());
                });
                return LuaValue.NIL;
            }
        });
        
        // Run command
        util.set("runCommand", new OneArgFunction() {
            @Override
            public LuaValue call(LuaValue command) {
                Minecraft.getInstance().execute(() -> {
                    Aoba.getInstance().commandManager.command(new String[]{".aoba", command.tojstring()});
                });
                return LuaValue.NIL;
            }
        });
        
        // Sleep/delay (for coroutines)
        util.set("sleep", new OneArgFunction() {
            @Override
            public LuaValue call(LuaValue ms) {
                try {
                    Thread.sleep(ms.toint());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                return LuaValue.NIL;
            }
        });
    }
    
    private static LuaValue jsonToLua(com.google.gson.JsonElement elem) {
        if (elem.isJsonNull()) return LuaValue.NIL;
        if (elem.isJsonPrimitive()) {
            com.google.gson.JsonPrimitive prim = elem.getAsJsonPrimitive();
            if (prim.isBoolean()) return LuaValue.valueOf(prim.getAsBoolean());
            if (prim.isNumber()) return LuaValue.valueOf(prim.getAsDouble());
            return LuaValue.valueOf(prim.getAsString());
        }
        if (elem.isJsonArray()) {
            LuaTable table = new LuaTable();
            int idx = 1;
            for (com.google.gson.JsonElement e : elem.getAsJsonArray()) {
                table.set(idx++, jsonToLua(e));
            }
            return table;
        }
        if (elem.isJsonObject()) {
            LuaTable table = new LuaTable();
            for (Map.Entry<String, com.google.gson.JsonElement> entry : elem.getAsJsonObject().entrySet()) {
                table.set(entry.getKey(), jsonToLua(entry.getValue()));
            }
            return table;
        }
        return LuaValue.NIL;
    }
    
    private static com.google.gson.JsonElement luaToJson(LuaValue value) {
        if (value.isnil()) return com.google.gson.JsonNull.INSTANCE;
        if (value.isboolean()) return new com.google.gson.JsonPrimitive(value.toboolean());
        if (value.isnumber()) return new com.google.gson.JsonPrimitive(value.todouble());
        if (value.isstring()) return new com.google.gson.JsonPrimitive(value.tojstring());
        if (value.istable()) {
            LuaTable table = value.checktable();
            // Check if array-like
            boolean isArray = true;
            int maxIdx = 0;
            for (LuaValue key : table.keys()) {
                if (!key.isnumber()) {
                    isArray = false;
                    break;
                }
                int idx = key.toint();
                if (idx > maxIdx) maxIdx = idx;
            }
            
            if (isArray && maxIdx > 0) {
                com.google.gson.JsonArray array = new com.google.gson.JsonArray();
                for (int i = 1; i <= maxIdx; i++) {
                    array.add(luaToJson(table.get(i)));
                }
                return array;
            } else {
                com.google.gson.JsonObject obj = new com.google.gson.JsonObject();
                for (LuaValue key : table.keys()) {
                    obj.add(key.tojstring(), luaToJson(table.get(key)));
                }
                return obj;
            }
        }
        return com.google.gson.JsonNull.INSTANCE;
    }
}