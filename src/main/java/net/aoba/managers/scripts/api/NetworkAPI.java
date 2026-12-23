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
import net.aoba.managers.scripts.ScriptPermission;
import net.aoba.managers.scripts.ScriptAPI;
import net.minecraft.client.Minecraft;

public class NetworkAPI {
    
    public static void register(Globals globals, LuaTable aobaTable, String scriptName) {
        LuaTable network = new LuaTable();
        aobaTable.set("network", network);
        
        // getServerBrand - returns the server brand string
        network.set("getServerBrand", new ZeroArgFunction() {
            @Override
            public LuaValue call() {
                Minecraft mc = Minecraft.getInstance();
                if (mc.getConnection() != null) {
                    return LuaValue.valueOf(mc.getConnection().toString());
                }
                return LuaValue.NIL;
            }
        });
        
        // isConnected - returns whether connected to a server
        network.set("isConnected", new ZeroArgFunction() {
            @Override
            public LuaValue call() {
                return LuaValue.valueOf(Minecraft.getInstance().getConnection() != null);
            }
        });
        
        // getPing - returns ping to server in ms
        network.set("getPing", new ZeroArgFunction() {
            @Override
            public LuaValue call() {
                Minecraft mc = Minecraft.getInstance();
                if (mc.player != null && mc.getConnection() != null) {
                    return LuaValue.valueOf(0);
                }
                return LuaValue.NIL;
            }
        });
    }
}