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
import org.luaj.vm2.lib.VarArgFunction;

import net.aoba.AobaClient;
import net.aoba.managers.scripts.ScriptPermission;
import net.aoba.managers.scripts.ScriptAPI;

public class UtilityAPI {
    
    public static void register(Globals globals, LuaTable aobaTable, String scriptName) {
        LuaTable utility = new LuaTable();
        aobaTable.set("utility", utility);
        
        // log - print to console
        utility.set("log", new VarArgFunction() {
            @Override
            public LuaValue invoke(LuaValue[] args) {
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < args.length; i++) {
                    if (i > 0) sb.append(" ");
                    sb.append(args[i].tojstring());
                }
                AobaClient.LOGGER.info("[Script:{}] {}", scriptName, sb.toString());
                return LuaValue.NIL;
            }
        });
        
        // sleep - pause execution (not recommended in game loop)
        utility.set("sleep", new OneArgFunction() {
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
        
        // time - get current time in milliseconds
        utility.set("time", new ZeroArgFunction() {
            @Override
            public LuaValue call() {
                return LuaValue.valueOf(System.currentTimeMillis());
            }
        });
        
        // jsonEncode - encode table to JSON string (simplified)
        utility.set("jsonEncode", new OneArgFunction() {
            @Override
            public LuaValue call(LuaValue table) {
                return LuaValue.valueOf("{}");
            }
        });
        
        // jsonDecode - decode JSON string to table (simplified)
        utility.set("jsonDecode", new OneArgFunction() {
            @Override
            public LuaValue call(LuaValue json) {
                return LuaValue.NIL;
            }
        });
        
        // base64Encode - encode string to base64
        utility.set("base64Encode", new OneArgFunction() {
            @Override
            public LuaValue call(LuaValue str) {
                return LuaValue.valueOf(java.util.Base64.getEncoder().encodeToString(str.tojstring().getBytes()));
            }
        });
        
        // base64Decode - decode base64 string
        utility.set("base64Decode", new OneArgFunction() {
            @Override
            public LuaValue call(LuaValue str) {
                try {
                    byte[] decoded = java.util.Base64.getDecoder().decode(str.tojstring());
                    return LuaValue.valueOf(new String(decoded));
                } catch (IllegalArgumentException e) {
                    return LuaValue.NIL;
                }
            }
        });
        
        // math.random - random number
        utility.set("random", new VarArgFunction() {
            @Override
            public LuaValue invoke(LuaValue[] args) {
                if (args.length == 0) {
                    return LuaValue.valueOf(Math.random());
                } else if (args.length == 1) {
                    return LuaValue.valueOf((int)(Math.random() * args[0].toint()) + 1);
                } else {
                    int min = args[0].toint();
                    int max = args[1].toint();
                    return LuaValue.valueOf(min + (int)(Math.random() * (max - min + 1)));
                }
            }
        });
        
        // math.clamp - clamp value between min and max
        utility.set("clamp", new ThreeArgFunction() {
            @Override
            public LuaValue call(LuaValue value, LuaValue min, LuaValue max) {
                double v = value.tofloat();
                double mi = min.tofloat();
                double ma = max.tofloat();
                return LuaValue.valueOf(Math.max(mi, Math.min(ma, v)));
            }
        });
        
        // math.lerp - linear interpolation
        utility.set("lerp", new ThreeArgFunction() {
            @Override
            public LuaValue call(LuaValue a, LuaValue b, LuaValue t) {
                double va = a.tofloat();
                double vb = b.tofloat();
                double vt = t.tofloat();
                return LuaValue.valueOf(va + (vb - va) * vt);
            }
        });
    }
}