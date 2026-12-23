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
import org.luaj.vm2.lib.FourArgFunction;
import org.luaj.vm2.lib.FiveArgFunction;
import org.luaj.vm2.lib.SixArgFunction;

import net.aoba.Aoba;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

public class RenderAPI {
    
    public static void register(Globals globals, LuaTable aobaTable, String scriptName) {
        LuaTable render = new LuaTable();
        aobaTable.set("render", render);
        
        // 2D Rendering
        render.set("drawRect", new FiveArgFunction() {
            @Override
            public LuaValue call(LuaValue x, LuaValue y, LuaValue w, LuaValue h, LuaValue color) {
                int c = color.toint();
                float r = ((c >> 16) & 0xFF) / 255f;
                float g = ((c >> 8) & 0xFF) / 255f;
                float b = (c & 0xFF) / 255f;
                float a = ((c >> 24) & 0xFF) / 255f;
                
                Aoba.getInstance().addRenderTask(guiGraphics -> {
                    guiGraphics.fill(x.toint(), y.toint(), x.toint() + w.toint(), y.toint() + h.toint(), c);
                });
                return LuaValue.NIL;
            }
        });
        
        render.set("drawRectRGB", new SixArgFunction() {
            @Override
            public LuaValue call(LuaValue x, LuaValue y, LuaValue w, LuaValue h, LuaValue rgb, LuaValue alpha) {
                int c = rgb.toint();
                float a = alpha.tofloat();
                int finalColor = (c & 0xFFFFFF) | ((int)(a * 255) << 24);
                
                Aoba.getInstance().addRenderTask(guiGraphics -> {
                    guiGraphics.fill(x.toint(), y.toint(), x.toint() + w.toint(), y.toint() + h.toint(), finalColor);
                });
                return LuaValue.NIL;
            }
        });
        
        render.set("drawLine", new FiveArgFunction() {
            @Override
            public LuaValue call(LuaValue x1, LuaValue y1, LuaValue x2, LuaValue y2, LuaValue color) {
                int c = color.toint();
                Aoba.getInstance().addRenderTask(guiGraphics -> {
                    // Draw line using fill with 1px width
                    if (x1.toint() == x2.toint()) {
                        guiGraphics.fill(x1.toint(), Math.min(y1.toint(), y2.toint()), x1.toint() + 1, Math.max(y1.toint(), y2.toint()), c);
                    } else {
                        guiGraphics.fill(Math.min(x1.toint(), x2.toint()), y1.toint(), Math.max(x1.toint(), x2.toint()), y1.toint() + 1, c);
                    }
                });
                return LuaValue.NIL;
            }
        });
        
        render.set("drawText", new FourArgFunction() {
            @Override
            public LuaValue call(LuaValue text, LuaValue x, LuaValue y, LuaValue color) {
                String str = text.tojstring();
                int c = color.toint();
                Aoba.getInstance().addRenderTask(guiGraphics -> {
                    guiGraphics.drawString(Minecraft.getInstance().font, str, x.toint(), y.toint(), c);
                });
                return LuaValue.NIL;
            }
        });
        
        render.set("drawTextShadow", new FourArgFunction() {
            @Override
            public LuaValue call(LuaValue text, LuaValue x, LuaValue y, LuaValue color) {
                String str = text.tojstring();
                int c = color.toint();
                Aoba.getInstance().addRenderTask(guiGraphics -> {
                    guiGraphics.drawString(Minecraft.getInstance().font, str, x.toint(), y.toint(), c, true);
                });
                return LuaValue.NIL;
            }
        });
        
        render.set("getTextWidth", new OneArgFunction() {
            @Override
            public LuaValue call(LuaValue text) {
                return LuaValue.valueOf(Minecraft.getInstance().font.width(text.tojstring()));
            }
        });
        
        render.set("getFontHeight", new ZeroArgFunction() {
            @Override
            public LuaValue call() {
                return LuaValue.valueOf(Minecraft.getInstance().font.lineHeight);
            }
        });
        
        // 3D Rendering (world space) - requires RENDER_3D permission
        render.set("drawBox3D", new SevenArgFunction() {
            @Override
            public LuaValue call(LuaValue x, LuaValue y, LuaValue z, LuaValue w, LuaValue h, LuaValue d, LuaValue color) {
                if (!ScriptAPI.checkPermission(aobaTable, ScriptPermission.RENDER_3D)) {
                    Aoba.LOGGER.warn("[Script:{}] Permission denied: RENDER_3D required for drawBox3D", scriptName);
                    return LuaValue.NIL;
                }
                int c = color.toint();
                float r = ((c >> 16) & 0xFF) / 255f;
                float g = ((c >> 8) & 0xFF) / 255f;
                float b = (c & 0xFF) / 255f;
                float a = ((c >> 24) & 0xFF) / 255f;
                
                double px = x.tofloat();
                double py = y.tofloat();
                double pz = z.tofloat();
                double pw = w.tofloat();
                double ph = h.tofloat();
                double pd = d.tofloat();
                
                Aoba.getInstance().addWorldRenderTask((poseStack, bufferSource, camera) -> {
                    RenderSystem.enableBlend();
                    RenderSystem.defaultBlendFunc();
                    RenderSystem.disableCull();
                    RenderSystem.depthMask(false);
                    
                    // Draw box lines
                    drawBox(poseStack, bufferSource, px, py, pz, pw, ph, pd, r, g, b, a);
                    
                    RenderSystem.depthMask(true);
                    RenderSystem.enableCull();
                    RenderSystem.disableBlend();
                });
                return LuaValue.NIL;
            }
        });
        
        render.set("drawBox3DFilled", new SevenArgFunction() {
            @Override
            public LuaValue call(LuaValue x, LuaValue y, LuaValue z, LuaValue w, LuaValue h, LuaValue d, LuaValue color) {
                if (!ScriptAPI.checkPermission(aobaTable, ScriptPermission.RENDER_3D)) {
                    Aoba.LOGGER.warn("[Script:{}] Permission denied: RENDER_3D required for drawBox3DFilled", scriptName);
                    return LuaValue.NIL;
                }
                int c = color.toint();
                float r = ((c >> 16) & 0xFF) / 255f;
                float g = ((c >> 8) & 0xFF) / 255f;
                float b = (c & 0xFF) / 255f;
                float a = ((c >> 24) & 0xFF) / 255f;
                
                double px = x.tofloat();
                double py = y.tofloat();
                double pz = z.tofloat();
                double pw = w.tofloat();
                double ph = h.tofloat();
                double pd = d.tofloat();
                
                Aoba.getInstance().addWorldRenderTask((poseStack, bufferSource, camera) -> {
                    RenderSystem.enableBlend();
                    RenderSystem.defaultBlendFunc();
                    RenderSystem.disableCull();
                    RenderSystem.depthMask(false);
                    
                    // Draw filled box
                    drawFilledBox(poseStack, bufferSource, px, py, pz, pw, ph, pd, r, g, b, a);
                    
                    RenderSystem.depthMask(true);
                    RenderSystem.enableCull();
                    RenderSystem.disableBlend();
                });
                return LuaValue.NIL;
            }
        });
        
        render.set("drawLine3D", new SevenArgFunction() {
            @Override
            public LuaValue call(LuaValue x1, LuaValue y1, LuaValue z1, LuaValue x2, LuaValue y2, LuaValue z2, LuaValue color) {
                if (!ScriptAPI.checkPermission(aobaTable, ScriptPermission.RENDER_3D)) {
                    Aoba.LOGGER.warn("[Script:{}] Permission denied: RENDER_3D required for drawLine3D", scriptName);
                    return LuaValue.NIL;
                }
                int c = color.toint();
                float r = ((c >> 16) & 0xFF) / 255f;
                float g = ((c >> 8) & 0xFF) / 255f;
                float b = (c & 0xFF) / 255f;
                float a = ((c >> 24) & 0xFF) / 255f;
                
                Aoba.getInstance().addWorldRenderTask((poseStack, bufferSource, camera) -> {
                    RenderSystem.enableBlend();
                    RenderSystem.defaultBlendFunc();
                    RenderSystem.disableCull();
                    RenderSystem.lineWidth(2f);
                    
                    drawLine3D(poseStack, bufferSource, 
                        x1.tofloat(), y1.tofloat(), z1.tofloat(),
                        x2.tofloat(), y2.tofloat(), z2.tofloat(),
                        r, g, b, a);
                    
                    RenderSystem.lineWidth(1f);
                    RenderSystem.enableCull();
                    RenderSystem.disableBlend();
                });
                return LuaValue.NIL;
            }
        });
        
        // World to screen
        render.set("worldToScreen", new ThreeArgFunction() {
            @Override
            public LuaValue call(LuaValue x, LuaValue y, LuaValue z) {
                Entity camera = Minecraft.getInstance().getCameraEntity();
                if (camera == null) return LuaValue.NIL;
                
                Vec3 pos = new Vec3(x.tofloat(), y.tofloat(), z.tofloat());
                Vec3 projected = net.aoba.utils.render.RenderUtils.worldToScreen(pos);
                
                if (projected != null) {
                    LuaTable table = new LuaTable();
                    table.set("x", LuaValue.valueOf((int) projected.x));
                    table.set("y", LuaValue.valueOf((int) projected.y));
                    table.set("z", LuaValue.valueOf(projected.z)); // depth
                    return table;
                }
                return LuaValue.NIL;
            }
        });
        
        // Draw entity ESP box - requires RENDER_3D permission
        render.set("drawEntityBox", new ThreeArgFunction() {
            @Override
            public LuaValue call(LuaValue entityId, LuaValue color, LuaValue filled) {
                if (!ScriptAPI.checkPermission(aobaTable, ScriptPermission.RENDER_3D)) {
                    Aoba.LOGGER.warn("[Script:{}] Permission denied: RENDER_3D required for drawEntityBox", scriptName);
                    return LuaValue.NIL;
                }
                int c = color.toint();
                boolean fill = filled.toboolean();
                
                Aoba.getInstance().addWorldRenderTask((poseStack, bufferSource, camera) -> {
                    Entity entity = Minecraft.getInstance().level.getEntity(entityId.toint());
                    if (entity != null) {
                        float r = ((c >> 16) & 0xFF) / 255f;
                        float g = ((c >> 8) & 0xFF) / 255f;
                        float b = (c & 0xFF) / 255f;
                        float a = ((c >> 24) & 0xFF) / 255f;
                        
                        double w = entity.getBbWidth() / 2;
                        double h = entity.getBbHeight();
                        
                        if (fill) {
                            drawFilledBox(poseStack, bufferSource, 
                                entity.getX(), entity.getY(), entity.getZ(),
                                w, h, w, r, g, b, a * 0.3f);
                        }
                        drawBox(poseStack, bufferSource,
                            entity.getX(), entity.getY(), entity.getZ(),
                            w, h, w, r, g, b, a);
                    }
                });
                return LuaValue.NIL;
            }
        });
        
        // Draw tracer line to entity - requires RENDER_3D permission
        render.set("drawTracer", new ThreeArgFunction() {
            @Override
            public LuaValue call(LuaValue entityId, LuaValue color, LuaValue fromTop) {
                if (!ScriptAPI.checkPermission(aobaTable, ScriptPermission.RENDER_3D)) {
                    Aoba.LOGGER.warn("[Script:{}] Permission denied: RENDER_3D required for drawTracer", scriptName);
                    return LuaValue.NIL;
                }
                int c = color.toint();
                boolean top = fromTop.toboolean();
                
                Aoba.getInstance().addWorldRenderTask((poseStack, bufferSource, camera) -> {
                    Entity entity = Minecraft.getInstance().level.getEntity(entityId.toint());
                    Player player = Minecraft.getInstance().player;
                    if (entity != null && player != null) {
                        float r = ((c >> 16) & 0xFF) / 255f;
                        float g = ((c >> 8) & 0xFF) / 255f;
                        float b = (c & 0xFF) / 255f;
                        float a = ((c >> 24) & 0xFF) / 255f;
                        
                        double ex = entity.getX();
                        double ey = top ? entity.getY() + entity.getBbHeight() : entity.getY();
                        double ez = entity.getZ();
                        
                        drawLine3D(poseStack, bufferSource,
                            player.getX(), player.getEyeY(), player.getZ(),
                            ex, ey, ez,
                            r, g, b, a);
                    }
                });
                return LuaValue.NIL;
            }
        });
        
        // Color helpers
        render.set("color", new FourArgFunction() {
            @Override
            public LuaValue call(LuaValue r, LuaValue g, LuaValue b, LuaValue a) {
                int ir = (int)(r.tofloat() * 255);
                int ig = (int)(g.tofloat() * 255);
                int ib = (int)(b.tofloat() * 255);
                int ia = (int)(a.tofloat() * 255);
                return LuaValue.valueOf((ia << 24) | (ir << 16) | (ig << 8) | ib);
            }
        });
        
        render.set("colorRGB", new ThreeArgFunction() {
            @Override
            public LuaValue call(LuaValue r, LuaValue g, LuaValue b) {
                int ir = (int)(r.tofloat() * 255);
                int ig = (int)(g.tofloat() * 255);
                int ib = (int)(b.tofloat() * 255);
                return LuaValue.valueOf(0xFF000000 | (ir << 16) | (ig << 8) | ib);
            }
        });
        
        render.set("colorHex", new OneArgFunction() {
            @Override
            public LuaValue call(LuaValue hex) {
                String h = hex.tojstring().replace("#", "");
                if (h.length() == 6) {
                    h = "FF" + h;
                }
                return LuaValue.valueOf(Integer.parseInt(h, 16));
            }
        });
        
        render.set("rainbow", new OneArgFunction() {
            @Override
            public LuaValue call(LuaValue speed) {
                float s = speed.tofloat();
                long time = System.currentTimeMillis();
                float hue = (time * s) % 360 / 360f;
                int rgb = java.awt.Color.HSBtoRGB(hue, 1f, 1f);
                return LuaValue.valueOf(rgb);
            }
        });
    }
    
    // Helper methods for 3D rendering
    private static void drawBox(PoseStack poseStack, MultiBufferSource bufferSource, 
                                double x, double y, double z, double w, double h, double d,
                                float r, float g, float b, float a) {
        // Simplified - would need proper vertex buffer rendering
        // This is a placeholder for the actual implementation
    }
    
    private static void drawFilledBox(PoseStack poseStack, MultiBufferSource bufferSource,
                                      double x, double y, double z, double w, double h, double d,
                                      float r, float g, float b, float a) {
        // Simplified - would need proper vertex buffer rendering
    }
    
    private static void drawLine3D(PoseStack poseStack, MultiBufferSource bufferSource,
                                   double x1, double y1, double z1,
                                   double x2, double y2, double z2,
                                   float r, float g, float b, float a) {
        // Simplified - would need proper vertex buffer rendering
    }
}