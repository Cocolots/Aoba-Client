/*
 * Aoba Hacked Client
 * Copyright (C) 2019-2024 coltonk9043
 *
 * Licensed under the GNU General Public License, Version 3 or later.
 * See <http://www.gnu.org/licenses/>.
 */

package net.aoba.managers.scripts.api;

import org.luaj.vm2.Globals;
import org.luaj.vm2.LuaFunction;
import org.luaj.vm2.LuaTable;
import org.luaj.vm2.LuaValue;
import org.luaj.vm2.Varargs;
import org.luaj.vm2.lib.ZeroArgFunction;
import org.luaj.vm2.lib.OneArgFunction;
import org.luaj.vm2.lib.TwoArgFunction;
import org.luaj.vm2.lib.ThreeArgFunction;

import net.aoba.Aoba;
import net.aoba.managers.scripts.ScriptManager;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.core.BlockPos;

public class PlayerAPI {
    
    public static void register(Globals globals, LuaTable aobaTable, String scriptName) {
        LuaTable player = new LuaTable();
        aobaTable.set("player", player);
        
        // Get player instance
        player.set("getPlayer", new ZeroArgFunction() {
            @Override
            public LuaValue call() {
                return LuaValue.valueOf(Minecraft.getInstance().player != null);
            }
        });
        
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
                return p != null ? LuaValue.valueOf(p.getMaxHealth()) : LuaValue.valueOf(20);
            }
        });
        
        // getHunger
        player.set("getHunger", new ZeroArgFunction() {
            @Override
            public LuaValue call() {
                Player p = Minecraft.getInstance().player;
                return p != null ? LuaValue.valueOf(p.getFoodData().getFoodLevel()) : LuaValue.valueOf(20);
            }
        });
        
        // getSaturation
        player.set("getSaturation", new ZeroArgFunction() {
            @Override
            public LuaValue call() {
                Player p = Minecraft.getInstance().player;
                return p != null ? LuaValue.valueOf(p.getFoodData().getSaturationLevel()) : LuaValue.valueOf(0);
            }
        });
        
        // getPosition
        player.set("getPosition", new ZeroArgFunction() {
            @Override
            public LuaValue call() {
                Player p = Minecraft.getInstance().player;
                if (p == null) return LuaValue.NIL;
                LuaTable pos = new LuaTable();
                pos.set("x", LuaValue.valueOf(p.getX()));
                pos.set("y", LuaValue.valueOf(p.getY()));
                pos.set("z", LuaValue.valueOf(p.getZ()));
                return pos;
            }
        });
        
        // getBlockPosition
        player.set("getBlockPosition", new ZeroArgFunction() {
            @Override
            public LuaValue call() {
                Player p = Minecraft.getInstance().player;
                if (p == null) return LuaValue.NIL;
                BlockPos pos = p.blockPosition();
                LuaTable bp = new LuaTable();
                bp.set("x", LuaValue.valueOf(pos.getX()));
                bp.set("y", LuaValue.valueOf(pos.getY()));
                bp.set("z", LuaValue.valueOf(pos.getZ()));
                return bp;
            }
        });
        
        // getRotation
        player.set("getRotation", new ZeroArgFunction() {
            @Override
            public LuaValue call() {
                Player p = Minecraft.getInstance().player;
                if (p == null) return LuaValue.NIL;
                LuaTable rot = new LuaTable();
                rot.set("yaw", LuaValue.valueOf(p.getYRot()));
                rot.set("pitch", LuaValue.valueOf(p.getXRot()));
                return rot;
            }
        });
        
        // setRotation
        player.set("setRotation", new TwoArgFunction() {
            @Override
            public LuaValue call(LuaValue yaw, LuaValue pitch) {
                Player p = Minecraft.getInstance().player;
                if (p != null) {
                    p.setYRot(yaw.tofloat());
                    p.setXRot(pitch.tofloat());
                }
                return LuaValue.NIL;
            }
        });
        
        // getVelocity
        player.set("getVelocity", new ZeroArgFunction() {
            @Override
            public LuaValue call() {
                Player p = Minecraft.getInstance().player;
                if (p == null) return LuaValue.NIL;
                LuaTable vel = new LuaTable();
                vel.set("x", LuaValue.valueOf(p.getDeltaMovement().x));
                vel.set("y", LuaValue.valueOf(p.getDeltaMovement().y));
                vel.set("z", LuaValue.valueOf(p.getDeltaMovement().z));
                return vel;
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
                return LuaValue.valueOf(p != null && p.isCrouching());
            }
        });
        
        // getSelectedSlot
        player.set("getSelectedSlot", new ZeroArgFunction() {
            @Override
            public LuaValue call() {
                Player p = Minecraft.getInstance().player;
                return p != null ? LuaValue.valueOf(p.getInventory().selected) : LuaValue.valueOf(0);
            }
        });
        
        // setSelectedSlot
        player.set("setSelectedSlot", new OneArgFunction() {
            @Override
            public LuaValue call(LuaValue slot) {
                Player p = Minecraft.getInstance().player;
                if (p != null) {
                    p.getInventory().selected = slot.toint();
                    p.containerMenu.broadcastChanges();
                }
                return LuaValue.NIL;
            }
        });
        
        // getHeldItem
        player.set("getHeldItem", new OneArgFunction() {
            @Override
            public LuaValue call(LuaValue hand) {
                Player p = Minecraft.getInstance().player;
                if (p == null) return LuaValue.NIL;
                ItemStack stack = hand.toint() == 0 ? p.getMainHandItem() : p.getOffhandItem();
                return stack != null ? itemStackToTable(stack) : LuaValue.NIL;
            }
        });
        
        // getInventoryItem
        player.set("getInventoryItem", new OneArgFunction() {
            @Override
            public LuaValue call(LuaValue slot) {
                Player p = Minecraft.getInstance().player;
                if (p == null) return LuaValue.NIL;
                ItemStack stack = p.getInventory().getItem(slot.toint());
                return stack != null ? itemStackToTable(stack) : LuaValue.NIL;
            }
        });
        
        // findItem
        player.set("findItem", new OneArgFunction() {
            @Override
            public LuaValue call(LuaValue itemName) {
                Player p = Minecraft.getInstance().player;
                if (p == null) return LuaValue.valueOf(-1);
                String name = itemName.tojstring().toUpperCase();
                for (int i = 0; i < 36; i++) {
                    ItemStack stack = p.getInventory().getItem(i);
                    if (stack != null && stack.getItem().toString().toUpperCase().contains(name)) {
                        return LuaValue.valueOf(i);
                    }
                }
                return LuaValue.valueOf(-1);
            }
        });
        
        // findFood
        player.set("findFood", new OneArgFunction() {
            @Override
            public LuaValue call(LuaValue priority) {
                Player p = Minecraft.getInstance().player;
                if (p == null) return LuaValue.valueOf(-1);
                
                boolean preferGolden = priority.toboolean();
                
                // First pass: golden food
                if (preferGolden) {
                    for (int i = 0; i < 36; i++) {
                        ItemStack stack = p.getInventory().getItem(i);
                        if (stack != null && (stack.getItem() == Items.GOLDEN_APPLE || stack.getItem() == Items.ENCHANTED_GOLDEN_APPLE || stack.getItem() == Items.GOLDEN_CARROT)) {
                            return LuaValue.valueOf(i);
                        }
                    }
                }
                
                // Second pass: regular food
                for (int i = 0; i < 36; i++) {
                    ItemStack stack = p.getInventory().getItem(i);
                    if (stack != null && stack.getItem().isEdible()) {
                        return LuaValue.valueOf(i);
                    }
                }
                
                return LuaValue.valueOf(-1);
            }
        });
        
        // useItem (eat/drink)
        player.set("useItem", new ZeroArgFunction() {
            @Override
            public LuaValue call() {
                Player p = Minecraft.getInstance().player;
                if (p != null) {
                    net.aoba.utils.player.InteractionUtils.rightClick();
                }
                return LuaValue.NIL;
            }
        });
        
        // attack
        player.set("attack", new ZeroArgFunction() {
            @Override
            public LuaValue call() {
                Player p = Minecraft.getInstance().player;
                if (p != null) {
                    net.aoba.utils.player.InteractionUtils.attack();
                }
                return LuaValue.NIL;
            }
        });
        
        // swingHand
        player.set("swingHand", new OneArgFunction() {
            @Override
            public LuaValue call(LuaValue hand) {
                Player p = Minecraft.getInstance().player;
                if (p != null) {
                    p.swing(hand.toint() == 0 ? net.minecraft.world.InteractionHand.MAIN_HAND : net.minecraft.world.InteractionHand.OFF_HAND);
                }
                return LuaValue.NIL;
            }
        });
        
        // setAutoWalk
        player.set("setAutoWalk", new OneArgFunction() {
            @Override
            public LuaValue call(LuaValue enabled) {
                Aoba.getInstance().setAutoWalk(enabled.toboolean());
                return LuaValue.NIL;
            }
        });
        
        // setForwardSpeed
        player.set("setForwardSpeed", new OneArgFunction() {
            @Override
            public LuaValue call(LuaValue speed) {
                Player p = Minecraft.getInstance().player;
                if (p != null) {
                    // This would need a speed module or custom movement logic
                    // For now, just store the value
                    Aoba.getInstance().setForwardSpeed(speed.tofloat());
                }
                return LuaValue.NIL;
            }
        });
        
        // getPing
        player.set("getPing", new ZeroArgFunction() {
            @Override
            public LuaValue call() {
                // Return approximate ping
                return LuaValue.valueOf(Minecraft.getInstance().getConnection() != null ? 50 : 0);
            }
        });
        
        // isUsingItem
        player.set("isUsingItem", new ZeroArgFunction() {
            @Override
            public LuaValue call() {
                Player p = Minecraft.getInstance().player;
                return LuaValue.valueOf(p != null && p.isUsingItem());
            }
        });
        
        // getItemUseDuration
        player.set("getItemUseDuration", new ZeroArgFunction() {
            @Override
            public LuaValue call() {
                Player p = Minecraft.getInstance().player;
                return p != null ? LuaValue.valueOf(p.getUseItemRemainingTicks()) : LuaValue.valueOf(0);
            }
        });
    }
    
    private static LuaTable itemStackToTable(ItemStack stack) {
        LuaTable table = new LuaTable();
        table.set("name", LuaValue.valueOf(stack.getItem().toString()));
        table.set("count", LuaValue.valueOf(stack.getCount()));
        table.set("maxCount", LuaValue.valueOf(stack.getMaxStackSize()));
        table.set("damage", LuaValue.valueOf(stack.getDamageValue()));
        table.set("maxDamage", LuaValue.valueOf(stack.getMaxDamage()));
        return table;
    }
}