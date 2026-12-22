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
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.List;

public class WorldAPI {
    
    public static void register(Globals globals, LuaTable aobaTable, String scriptName) {
        LuaTable world = new LuaTable();
        aobaTable.set("world", world);
        
        // getBlock
        world.set("getBlock", new ThreeArgFunction() {
            @Override
            public LuaValue call(LuaValue x, LuaValue y, LuaValue z) {
                return getBlockAt(x.toint(), y.toint(), z.toint());
            }
        });
        
        // getBlock at BlockPos
        world.set("getBlockPos", new OneArgFunction() {
            @Override
            public LuaValue call(LuaValue pos) {
                if (!pos.istable()) return LuaValue.NIL;
                int x = pos.get("x").toint();
                int y = pos.get("y").toint();
                int z = pos.get("z").toint();
                return getBlockAt(x, y, z);
            }
        });
        
        // setBlock
        world.set("setBlock", new org.luaj.vm2.lib.FourArgFunction() {
            @Override
            public LuaValue call(LuaValue x, LuaValue y, LuaValue z, LuaValue blockName) {
                Player p = Minecraft.getInstance().player;
                if (p == null) return LuaValue.valueOf(false);
                
                Block block = Block.byItem(net.minecraft.world.item.Item.byName(blockName.tojstring()));
                if (block == Blocks.AIR) return LuaValue.valueOf(false);
                
                BlockPos pos = new BlockPos(x.toint(), y.toint(), z.toint());
                net.aoba.utils.player.InteractionUtils.placeBlock(pos, net.minecraft.world.InteractionHand.MAIN_HAND);
                return LuaValue.valueOf(true);
            }
        });
        
        // canPlaceBlock
        world.set("canPlaceBlock", new ThreeArgFunction() {
            @Override
            public LuaValue call(LuaValue x, LuaValue y, LuaValue z) {
                BlockPos pos = new BlockPos(x.toint(), y.toint(), z.toint());
                return LuaValue.valueOf(Minecraft.getInstance().level.getBlockState(pos).canBeReplaced());
            }
        });
        
        // raycast
        world.set("raycast", new ThreeArgFunction() {
            @Override
            public LuaValue call(LuaValue x, LuaValue y, LuaValue z) {
                Player p = Minecraft.getInstance().player;
                if (p == null) return LuaValue.NIL;
                
                net.minecraft.world.phys.Vec3 start = p.getEyePosition();
                net.minecraft.world.phys.Vec3 end = new net.minecraft.world.phys.Vec3(x.tofloat(), y.tofloat(), z.tofloat());
                BlockHitResult result = Minecraft.getInstance().level.clip(new net.minecraft.world.phys.BlockClipContext(
                    start, end,
                    net.minecraft.world.phys.BlockClipContext.Block.COLLIDER,
                    net.minecraft.world.phys.BlockClipContext.Fluid.NONE,
                    p
                ));
                
                if (result.getType() == HitResult.Type.BLOCK) {
                    BlockPos pos = result.getBlockPos();
                    LuaTable table = new LuaTable();
                    table.set("x", LuaValue.valueOf(pos.getX()));
                    table.set("y", LuaValue.valueOf(pos.getY()));
                    table.set("z", LuaValue.valueOf(pos.getZ()));
                    table.set("side", LuaValue.valueOf(result.getDirection().ordinal()));
                    return table;
                }
                return LuaValue.NIL;
            }
        });
        
        // raycast from player
        world.set("raycastFromPlayer", new OneArgFunction() {
            @Override
            public LuaValue call(LuaValue distance) {
                Player p = Minecraft.getInstance().player;
                if (p == null) return LuaValue.NIL;
                
                net.minecraft.world.phys.Vec3 start = p.getEyePosition();
                net.minecraft.world.phys.Vec3 look = p.getLookAngle().scale(distance.tofloat());
                net.minecraft.world.phys.Vec3 end = start.add(look);
                
                BlockHitResult result = Minecraft.getInstance().level.clip(new net.minecraft.world.phys.BlockClipContext(
                    start, end,
                    net.minecraft.world.phys.BlockClipContext.Block.COLLIDER,
                    net.minecraft.world.phys.BlockClipContext.Fluid.NONE,
                    p
                ));
                
                if (result.getType() == HitResult.Type.BLOCK) {
                    BlockPos pos = result.getBlockPos();
                    LuaTable table = new LuaTable();
                    table.set("x", LuaValue.valueOf(pos.getX()));
                    table.set("y", LuaValue.valueOf(pos.getY()));
                    table.set("z", LuaValue.valueOf(pos.getZ()));
                    table.set("side", LuaValue.valueOf(result.getDirection().ordinal()));
                    return table;
                }
                return LuaValue.NIL;
            }
        });
        
        // getEntitiesInRange
        world.set("getEntitiesInRange", new OneArgFunction() {
            @Override
            public LuaValue call(LuaValue range) {
                Player p = Minecraft.getInstance().player;
                if (p == null) return new LuaTable();
                
                double r = range.tofloat();
                List<Entity> entities = Minecraft.getInstance().level.getEntities(p, p.getBoundingBox().inflate(r));
                LuaTable result = new LuaTable();
                int idx = 1;
                for (Entity e : entities) {
                    if (e != p) {
                        result.set(idx++, entityToTable(e));
                    }
                }
                return result;
            }
        });
        
        // getPlayersInRange
        world.set("getPlayersInRange", new OneArgFunction() {
            @Override
            public LuaValue call(LuaValue range) {
                Player p = Minecraft.getInstance().player;
                if (p == null) return new LuaTable();
                
                double r = range.tofloat();
                List<Entity> entities = Minecraft.getInstance().level.getEntities(p, p.getBoundingBox().inflate(r));
                LuaTable result = new LuaTable();
                int idx = 1;
                for (Entity e : entities) {
                    if (e instanceof Player && e != p) {
                        result.set(idx++, entityToTable(e));
                    }
                }
                return result;
            }
        });
        
        // getHostileEntitiesInRange
        world.set("getHostileEntitiesInRange", new OneArgFunction() {
            @Override
            public LuaValue call(LuaValue range) {
                Player p = Minecraft.getInstance().player;
                if (p == null) return new LuaTable();
                
                double r = range.tofloat();
                List<Entity> entities = Minecraft.getInstance().level.getEntities(p, p.getBoundingBox().inflate(r));
                LuaTable result = new LuaTable();
                int idx = 1;
                for (Entity e : entities) {
                    if (e instanceof LivingEntity && e != p && ((LivingEntity) e).isHostile()) {
                        result.set(idx++, entityToTable(e));
                    }
                }
                return result;
            }
        });
        
        // findBestCrystalPlace (helper for crystal aura)
        world.set("findBestCrystalPlace", new ThreeArgFunction() {
            @Override
            public LuaValue call(LuaValue predictTicks, LuaValue minDamage, LuaValue maxSelfDamage) {
                // This would integrate with CrystalAura logic
                // For now, return a placeholder
                return LuaValue.NIL;
            }
        });
        
        // findBestCrystalBreak
        world.set("findBestCrystalBreak", new OneArgFunction() {
            @Override
            public LuaValue call(LuaValue minDamage) {
                // This would integrate with CrystalAura logic
                return LuaValue.NIL;
            }
        });
        
        // getBlockName
        world.set("getBlockName", new ThreeArgFunction() {
            @Override
            public LuaValue call(LuaValue x, LuaValue y, LuaValue z) {
                BlockState state = Minecraft.getInstance().level.getBlockState(new BlockPos(x.toint(), y.toint(), z.toint()));
                return LuaValue.valueOf(state.getBlock().toString());
            }
        });
        
        // isAir
        world.set("isAir", new ThreeArgFunction() {
            @Override
            public LuaValue call(LuaValue x, LuaValue y, LuaValue z) {
                BlockState state = Minecraft.getInstance().level.getBlockState(new BlockPos(x.toint(), y.toint(), z.toint()));
                return LuaValue.valueOf(state.isAir());
            }
        });
        
        // isReplaceable
        world.set("isReplaceable", new ThreeArgFunction() {
            @Override
            public LuaValue call(LuaValue x, LuaValue y, LuaValue z) {
                BlockState state = Minecraft.getInstance().level.getBlockState(new BlockPos(x.toint(), y.toint(), z.toint()));
                return LuaValue.valueOf(state.canBeReplaced());
            }
        });
        
        // getDimension
        world.set("getDimension", new ZeroArgFunction() {
            @Override
            public LuaValue call() {
                Player p = Minecraft.getInstance().player;
                if (p == null) return LuaValue.valueOf("overworld");
                return LuaValue.valueOf(p.level.dimension().location().toString());
            }
        });
        
        // getTime
        world.set("getTime", new ZeroArgFunction() {
            @Override
            public LuaValue call() {
                return LuaValue.valueOf(Minecraft.getInstance().level.getDayTime());
            }
        });
        
        // isDay
        world.set("isDay", new ZeroArgFunction() {
            @Override
            public LuaValue call() {
                long time = Minecraft.getInstance().level.getDayTime() % 24000;
                return LuaValue.valueOf(time > 1000 && time < 13000);
            }
        });
        
        // isNight
        world.set("isNight", new ZeroArgFunction() {
            @Override
            public LuaValue call() {
                long time = Minecraft.getInstance().level.getDayTime() % 24000;
                return LuaValue.valueOf(time >= 13000 || time <= 1000);
            }
        });
    }
    
    private static LuaValue getBlockAt(int x, int y, int z) {
        BlockState state = Minecraft.getInstance().level.getBlockState(new BlockPos(x, y, z));
        Block block = state.getBlock();
        LuaTable table = new LuaTable();
        table.set("name", LuaValue.valueOf(block.toString()));
        table.set("x", LuaValue.valueOf(x));
        table.set("y", LuaValue.valueOf(y));
        table.set("z", LuaValue.valueOf(z));
        table.set("hardness", LuaValue.valueOf(block.defaultDestroyTime()));
        table.set("isAir", LuaValue.valueOf(state.isAir()));
        table.set("isReplaceable", LuaValue.valueOf(state.canBeReplaced()));
        return table;
    }
    
    private static LuaTable entityToTable(Entity e) {
        LuaTable table = new LuaTable();
        table.set("id", LuaValue.valueOf(e.getId()));
        table.set("name", LuaValue.valueOf(e.getType().toString()));
        table.set("x", LuaValue.valueOf(e.getX()));
        table.set("y", LuaValue.valueOf(e.getY()));
        table.set("z", LuaValue.valueOf(e.getZ()));
        table.set("yaw", LuaValue.valueOf(e.getYRot()));
        table.set("pitch", LuaValue.valueOf(e.getXRot()));
        table.set("onGround", LuaValue.valueOf(e.onGround()));
        table.set("isAlive", LuaValue.valueOf(e.isAlive()));
        
        if (e instanceof LivingEntity) {
            LivingEntity le = (LivingEntity) e;
            table.set("health", LuaValue.valueOf(le.getHealth()));
            table.set("maxHealth", LuaValue.valueOf(le.getMaxHealth()));
            table.set("isHostile", LuaValue.valueOf(le.isHostile()));
        }
        
        if (e instanceof Player) {
            table.set("isPlayer", LuaValue.valueOf(true));
            table.set("playerName", LuaValue.valueOf(e.getName().getString()));
        } else {
            table.set("isPlayer", LuaValue.valueOf(false));
        }
        
        return table;
    }
}