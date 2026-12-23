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
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;

public class PlayerAPI {
    
    public static void register(Globals globals, LuaTable aobaTable, String scriptName) {
        LuaTable player = new LuaTable();
        aobaTable.set("player", player);
        
        // isAlive
        player.set("isAlive", new ZeroArgFunction() {
            @Override
            public LuaValue call() {
                Player p = Minecraft.getInstance().player;
                return LuaValue.valueOf(p != null && p.isAlive());
            }
        });
        
        // getHealth
        player.set("getHealth", new ZeroArgFunction() {
            @Override
            public LuaValue call() {
                Player p = Minecraft.getInstance().player;
                return p != null ? LuaValue.valueOf(p.getHealth()) : LuaValue.valueOf(0);
            }
        });
        
        // getMaxHealth
        player.set("getMaxHealth", new ZeroArgFunction() {
            @Override
            public LuaValue call() {
                Player p = Minecraft.getInstance().player;
                return p != null ? LuaValue.valueOf(p.getMaxHealth()) : LuaValue.valueOf(0);
            }
        });
        
        // getFoodLevel
        player.set("getFoodLevel", new ZeroArgFunction() {
            @Override
            public LuaValue call() {
                Player p = Minecraft.getInstance().player;
                return p != null ? LuaValue.valueOf(p.getFoodData().getFoodLevel()) : LuaValue.valueOf(0);
            }
        });
        
        // getPosition
        player.set("getPosition", new ZeroArgFunction() {
            @Override
            public LuaValue call() {
                Player p = Minecraft.getInstance().player;
                if (p != null) {
                    LuaTable pos = new LuaTable();
                    pos.set("x", LuaValue.valueOf(p.getX()));
                    pos.set("y", LuaValue.valueOf(p.getY()));
                    pos.set("z", LuaValue.valueOf(p.getZ()));
                    return pos;
                }
                return LuaValue.NIL;
            }
        });
        
        // getRotation
        player.set("getRotation", new ZeroArgFunction() {
            @Override
            public LuaValue call() {
                Player p = Minecraft.getInstance().player;
                if (p != null) {
                    LuaTable rot = new LuaTable();
                    rot.set("yaw", LuaValue.valueOf(p.getYRot()));
                    rot.set("pitch", LuaValue.valueOf(p.getXRot()));
                    return rot;
                }
                return LuaValue.NIL;
            }
        });
        
        // getSelectedSlot
        player.set("getSelectedSlot", new ZeroArgFunction() {
            @Override
            public LuaValue call() {
                Player p = Minecraft.getInstance().player;
                return p != null ? LuaValue.valueOf(p.getInventory().getSelectedSlot()) : LuaValue.valueOf(0);
            }
        });
        
        // setSelectedSlot
        player.set("setSelectedSlot", new OneArgFunction() {
            @Override
            public LuaValue call(LuaValue slot) {
                Player p = Minecraft.getInstance().player;
                if (p != null) {
                    p.getInventory().setSelectedSlot(slot.toint());
                    return LuaValue.valueOf(true);
                }
                return LuaValue.valueOf(false);
            }
        });
        
        // isSprinting
        player.set("isSprinting", new ZeroArgFunction() {
            @Override
            public LuaValue call() {
                Player p = Minecraft.getInstance().player;
                return LuaValue.valueOf(p != null && p.isSprinting());
            }
        });
        
        // isSneaking
        player.set("isSneaking", new ZeroArgFunction() {
            @Override
            public LuaValue call() {
                Player p = Minecraft.getInstance().player;
                return LuaValue.valueOf(p != null && p.isShiftKeyDown());
            }
        });
        
        // isOnGround
        player.set("isOnGround", new ZeroArgFunction() {
            @Override
            public LuaValue call() {
                Player p = Minecraft.getInstance().player;
                return LuaValue.valueOf(p != null && p.onGround());
            }
        });
        
        // getVelocity
        player.set("getVelocity", new ZeroArgFunction() {
            @Override
            public LuaValue call() {
                Player p = Minecraft.getInstance().player;
                if (p != null) {
                    LuaTable vel = new LuaTable();
                    vel.set("x", LuaValue.valueOf(p.getDeltaMovement().x));
                    vel.set("y", LuaValue.valueOf(p.getDeltaMovement().y));
                    vel.set("z", LuaValue.valueOf(p.getDeltaMovement().z));
                    return vel;
                }
                return LuaValue.NIL;
            }
        });
    }
}