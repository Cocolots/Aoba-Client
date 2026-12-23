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
import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.*;

import java.util.function.Consumer;

public class NetworkAPI {
    
    private static final java.util.Map<String, java.util.List<Consumer<Packet<?>>>> packetListeners = new java.util.concurrent.ConcurrentHashMap<>();
    
    public static void register(Globals globals, LuaTable aobaTable, String scriptName) {
        LuaTable network = new LuaTable();
        aobaTable.set("network", network);
        
        // sendPacket (requires PACKET_SEND permission)
        network.set("sendPacket", new OneArgFunction() {
            @Override
            public LuaValue call(LuaValue packetTable) {
                if (!ScriptAPI.checkPermission(aobaTable, ScriptPermission.PACKET_SEND)) {
                    Aoba.LOGGER.warn("[Script:{}] Permission denied: PACKET_SEND required for sendPacket", scriptName);
                    return LuaValue.valueOf(false);
                }
                if (!packetTable.istable()) return LuaValue.valueOf(false);
                
                String packetType = packetTable.get("type").tojstring();
                Packet<?> packet = createPacket(packetType, packetTable);
                
                if (packet != null && Minecraft.getInstance().getConnection() != null) {
                    Minecraft.getInstance().getConnection().send(packet);
                    return LuaValue.valueOf(true);
                }
                return LuaValue.valueOf(false);
            }
        });
        
        // sendPacketByName (simpler) - requires PACKET_SEND permission
        network.set("sendPacketByName", new TwoArgFunction() {
            @Override
            public LuaValue call(LuaValue packetName, LuaValue args) {
                if (!ScriptAPI.checkPermission(aobaTable, ScriptPermission.PACKET_SEND)) {
                    Aoba.LOGGER.warn("[Script:{}] Permission denied: PACKET_SEND required for sendPacketByName", scriptName);
                    return LuaValue.valueOf(false);
                }
                Packet<?> packet = createPacket(packetName.tojstring(), args.istable() ? args.checktable() : new LuaTable());
                if (packet != null && Minecraft.getInstance().getConnection() != null) {
                    Minecraft.getInstance().getConnection().send(packet);
                    return LuaValue.valueOf(true);
                }
                return LuaValue.valueOf(false);
            }
        });
        
        // onPacketReceive (requires PACKET_RECEIVE permission)
        network.set("onPacketReceive", new TwoArgFunction() {
            @Override
            public LuaValue call(LuaValue packetName, LuaValue callback) {
                if (!ScriptAPI.checkPermission(aobaTable, ScriptPermission.PACKET_RECEIVE)) {
                    Aoba.LOGGER.warn("[Script:{}] Permission denied: PACKET_RECEIVE required for onPacketReceive", scriptName);
                    return LuaValue.valueOf(false);
                }
                if (!callback.isfunction()) return LuaValue.valueOf(false);
                
                String name = packetName.tojstring();
                packetListeners.computeIfAbsent(name, k -> new java.util.ArrayList<>())
                    .add(pkt -> {
                        try {
                            callback.call(packetToTable(pkt));
                        } catch (Exception e) {
                            Aoba.LOGGER.error("Error in packet listener: {}", e.getMessage());
                        }
                    });
                return LuaValue.valueOf(true);
            }
        });
        
        // onPacketSend (for outgoing packets) - requires PACKET_RECEIVE permission
        network.set("onPacketSend", new TwoArgFunction() {
            @Override
            public LuaValue call(LuaValue packetName, LuaValue callback) {
                if (!ScriptAPI.checkPermission(aobaTable, ScriptPermission.PACKET_RECEIVE)) {
                    Aoba.LOGGER.warn("[Script:{}] Permission denied: PACKET_RECEIVE required for onPacketSend", scriptName);
                    return LuaValue.valueOf(false);
                }
                if (!callback.isfunction()) return LuaValue.valueOf(false);
                
                String name = packetName.tojstring() + "_sent";
                packetListeners.computeIfAbsent(name, k -> new java.util.ArrayList<>())
                    .add(pkt -> {
                        try {
                            callback.call(packetToTable(pkt));
                        } catch (Exception e) {
                            Aoba.LOGGER.error("Error in packet send listener: {}", e.getMessage());
                        }
                    });
                return LuaValue.valueOf(true);
            }
        });
        
        // cancelPacket (for outgoing) - requires PACKET_INTERCEPT permission
        network.set("cancelPacket", new OneArgFunction() {
            @Override
            public LuaValue call(LuaValue packetName) {
                if (!ScriptAPI.checkPermission(aobaTable, ScriptPermission.PACKET_INTERCEPT)) {
                    Aoba.LOGGER.warn("[Script:{}] Permission denied: PACKET_INTERCEPT required for cancelPacket", scriptName);
                    return LuaValue.NIL;
                }
                // This would need a packet interceptor
                // For now, just log
                Aoba.LOGGER.info("Packet cancel requested: {}", packetName.tojstring());
                return LuaValue.NIL;
            }
        });
        
        // getConnection
        network.set("getConnection", new ZeroArgFunction() {
            @Override
            public LuaValue call() {
                return LuaValue.valueOf(Minecraft.getInstance().getConnection() != null);
            }
        });
        
        // getPing
        network.set("getPing", new ZeroArgFunction() {
            @Override
            public LuaValue call() {
                // Approximate
                return LuaValue.valueOf(50);
            }
        });
        
        // isConnected
        network.set("isConnected", new ZeroArgFunction() {
            @Override
            public LuaValue call() {
                return LuaValue.valueOf(Minecraft.getInstance().getConnection() != null && Minecraft.getInstance().level != null);
            }
        });
        
        // getServerBrand
        network.set("getServerBrand", new ZeroArgFunction() {
            @Override
            public LuaValue call() {
                return Minecraft.getInstance().getServerBrand() != null 
                    ? LuaValue.valueOf(Minecraft.getInstance().getServerBrand()) 
                    : LuaValue.NIL;
            }
        });
        
        // getServerIP
        network.set("getServerIP", new ZeroArgFunction() {
            @Override
            public LuaValue call() {
                var conn = Minecraft.getInstance().getConnection();
                if (conn != null && conn.getRemoteAddress() != null) {
                    return LuaValue.valueOf(conn.getRemoteAddress().toString());
                }
                return LuaValue.NIL;
            }
        });
    }
    
    private static Packet<?> createPacket(String type, LuaTable args) {
        return switch (type.toLowerCase()) {
            case "chat", "message" -> {
                String msg = args.get("message").tojstring();
                yield new ServerboundChatPacket(msg);
            }
            case "command" -> {
                String cmd = args.get("command").tojstring();
                yield new ServerboundCommandSuggestionPacket(0, cmd);
            }
            case "move", "position" -> {
                double x = args.get("x").optdouble(0);
                double y = args.get("y").optdouble(0);
                double z = args.get("z").optdouble(0);
                boolean onGround = args.get("onGround").optboolean(false);
                yield new ServerboundMovePlayerPacket.Pos(x, y, z, onGround);
            }
            case "rotation" -> {
                float yaw = args.get("yaw").optfloat(0);
                float pitch = args.get("pitch").optfloat(0);
                boolean onGround = args.get("onGround").optboolean(false);
                yield new ServerboundMovePlayerPacket.Rot(yaw, pitch, onGround);
            }
            case "move_rot", "position_rotation" -> {
                double x = args.get("x").optdouble(0);
                double y = args.get("y").optdouble(0);
                double z = args.get("z").optdouble(0);
                float yaw = args.get("yaw").optfloat(0);
                float pitch = args.get("pitch").optfloat(0);
                boolean onGround = args.get("onGround").optboolean(false);
                yield new ServerboundMovePlayerPacket.PosRot(x, y, z, yaw, pitch, onGround);
            }
            case "swing", "swing_arm" -> {
                int hand = args.get("hand").optint(0);
                yield new ServerboundSwingPacket(hand == 0 ? net.minecraft.world.InteractionHand.MAIN_HAND : net.minecraft.world.InteractionHand.OFF_HAND);
            }
            case "use_item", "interact" -> {
                int hand = args.get("hand").optint(0);
                yield new ServerboundUseItemPacket(hand == 0 ? net.minecraft.world.InteractionHand.MAIN_HAND : net.minecraft.world.InteractionHand.OFF_HAND);
            }
            case "use_item_on", "place_block" -> {
                int x = args.get("x").optint(0);
                int y = args.get("y").optint(0);
                int z = args.get("z").optint(0);
                int direction = args.get("direction").optint(0);
                int hand = args.get("hand").optint(0);
                var pos = new net.minecraft.core.BlockPos(x, y, z);
                var dir = net.minecraft.core.Direction.values()[direction % 6];
                yield new ServerboundUseItemOnPacket(
                    hand == 0 ? net.minecraft.world.InteractionHand.MAIN_HAND : net.minecraft.world.InteractionHand.OFF_HAND,
                    new net.minecraft.world.phys.BlockHitResult(
                        new net.minecraft.world.phys.Vec3(x + 0.5, y + 0.5, z + 0.5),
                        dir,
                        pos,
                        false
                    ),
                    0
                );
            }
            case "attack", "hit_entity" -> {
                int entityId = args.get("entityId").optint(0);
                yield new ServerboundPunchPacket();
            }
            case "interact_entity" -> {
                int entityId = args.get("entityId").optint(0);
                boolean attack = args.get("attack").optboolean(false);
                int hand = args.get("hand").optint(0);
                yield new ServerboundInteractEntityPacket(entityId, attack, hand == 0 ? net.minecraft.world.InteractionHand.MAIN_HAND : net.minecraft.world.InteractionHand.OFF_HAND, new net.minecraft.world.phys.Vec3(0, 0, 0));
            }
            case "drop_item" -> {
                int slot = args.get("slot").optint(0);
                boolean all = args.get("all").optboolean(false);
                yield new ServerboundDropItemPacket(slot, all);
            }
            case "change_slot", "held_item_change" -> {
                int slot = args.get("slot").optint(0);
                yield new ServerboundSetCarriedItemPacket(slot);
            }
            case "teleport_accept", "tp_accept" -> {
                int id = args.get("id").optint(0);
                yield new ServerboundAcceptTeleportationPacket(id);
            }
            case "resource_pack" -> {
                String url = args.get("url").tojstring();
                String hash = args.get("hash").tojstring();
                boolean required = args.get("required").optboolean(false);
                yield new ServerboundResourcePackPacket(url, hash, required);
            }
            default -> {
                Aoba.LOGGER.warn("Unknown packet type: {}", type);
                yield null;
            }
        };
    }
    
    private static LuaTable packetToTable(Packet<?> packet) {
        LuaTable table = new LuaTable();
        table.set("type", LuaValue.valueOf(packet.getClass().getSimpleName()));
        
        if (packet instanceof ServerboundChatPacket cp) {
            table.set("message", LuaValue.valueOf(cp.getMessage()));
        } else if (packet instanceof ServerboundMovePlayerPacket mp) {
            table.set("x", LuaValue.valueOf(mp.getX()));
            table.set("y", LuaValue.valueOf(mp.getY()));
            table.set("z", LuaValue.valueOf(mp.getZ()));
            table.set("yaw", LuaValue.valueOf(mp.getYRot()));
            table.set("pitch", LuaValue.valueOf(mp.getXRot()));
            table.set("onGround", LuaValue.valueOf(mp.isOnGround()));
        } else if (packet instanceof ServerboundSwingPacket sp) {
            table.set("hand", LuaValue.valueOf(sp.getHand() == net.minecraft.world.InteractionHand.MAIN_HAND ? 0 : 1));
        } else if (packet instanceof ServerboundUseItemPacket uip) {
            table.set("hand", LuaValue.valueOf(uip.getHand() == net.minecraft.world.InteractionHand.MAIN_HAND ? 0 : 1));
        } else if (packet instanceof ServerboundSetCarriedItemPacket scip) {
            table.set("slot", LuaValue.valueOf(scip.getSlot()));
        }
        
        return table;
    }
    
    // Called by packet event handler
    public static void onPacketReceived(Packet<?> packet) {
        String type = packet.getClass().getSimpleName();
        var listeners = packetListeners.get(type);
        if (listeners != null) {
            for (Consumer<Packet<?>> listener : listeners) {
                listener.accept(packet);
            }
        }
        // Also check for wildcard
        listeners = packetListeners.get("*");
        if (listeners != null) {
            for (Consumer<Packet<?>> listener : listeners) {
                listener.accept(packet);
            }
        }
    }
    
        // Called by send packet event handler
        public static void onPacketSent(Packet<?> packet) {
            String type = packet.getClass().getSimpleName();
            var listeners = packetListeners.get(type + "_sent");
            if (listeners != null) {
                for (Consumer<Packet<?>> listener : listeners) {
                    listener.accept(packet);
                }
            }
            // Also check for wildcard
            listeners = packetListeners.get("*_sent");
            if (listeners != null) {
                for (Consumer<Packet<?>> listener : listeners) {
                    listener.accept(packet);
                }
            }
        }
}