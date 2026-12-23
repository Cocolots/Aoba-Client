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

import net.aoba.Aoba;
import net.aoba.AobaClient;
import net.aoba.rendering.Renderer2D;
import net.aoba.rendering.shaders.Shader;
import net.minecraft.client.Minecraft;
import net.aoba.gui.colors.Color;
import net.aoba.managers.scripts.ScriptPermission;
import net.aoba.managers.scripts.ScriptAPI;

public class RenderAPI {
    
    public static void register(Globals globals, LuaTable aobaTable, String scriptName) {
        LuaTable render = new LuaTable();
        aobaTable.set("render", render);
        
        // 2D Rendering - uses Renderer2D
        render.set("drawRect", new VarArgFunction() {
            @Override
            public LuaValue invoke(LuaValue[] args) {
                if (args.length < 5) return LuaValue.NIL;
                int x = args[0].toint();
                int y = args[1].toint();
                int w = args[2].toint();
                int h = args[3].toint();
                int c = args[4].toint();
                int cr = (c >> 16) & 0xFF;
                int cg = (c >> 8) & 0xFF;
                int cb = c & 0xFF;
                int ca = (c >> 24) & 0xFF;
                
                Aoba.getInstance().addRenderTask(renderer -> {
                    renderer.drawBox(x, y, w, h, Shader.solid(new Color(cr, cg, cb, ca)));
                });
                return LuaValue.NIL;
            }
        });
        
        render.set("drawRectRGB", new VarArgFunction() {
            @Override
            public LuaValue invoke(LuaValue[] args) {
                if (args.length < 6) return LuaValue.NIL;
                int x = args[0].toint();
                int y = args[1].toint();
                int w = args[2].toint();
                int h = args[3].toint();
                int rgb = args[4].toint();
                float a = args[5].tofloat();
                int finalColor = (rgb & 0xFFFFFF) | ((int)(a * 255) << 24);
                int cr = (finalColor >> 16) & 0xFF;
                int cg = (finalColor >> 8) & 0xFF;
                int cb = finalColor & 0xFF;
                int ca = (finalColor >> 24) & 0xFF;
                
                Aoba.getInstance().addRenderTask(renderer -> {
                    renderer.drawBox(x, y, w, h, Shader.solid(new Color(cr, cg, cb, ca)));
                });
                return LuaValue.NIL;
            }
        });
        
        render.set("drawLine", new VarArgFunction() {
            @Override
            public LuaValue invoke(LuaValue[] args) {
                if (args.length < 5) return LuaValue.NIL;
                int x1 = args[0].toint();
                int y1 = args[1].toint();
                int x2 = args[2].toint();
                int y2 = args[3].toint();
                int c = args[4].toint();
                int cr = (c >> 16) & 0xFF;
                int cg = (c >> 8) & 0xFF;
                int cb = c & 0xFF;
                int ca = (c >> 24) & 0xFF;
                
                Aoba.getInstance().addRenderTask(renderer -> {
                    renderer.drawLine(x1, y1, x2, y2, Shader.solid(new Color(cr, cg, cb, ca)));
                });
                return LuaValue.NIL;
            }
        });
        
        render.set("drawText", new VarArgFunction() {
            @Override
            public LuaValue invoke(LuaValue[] args) {
                if (args.length < 4) return LuaValue.NIL;
                String str = args[0].tojstring();
                int x = args[1].toint();
                int y = args[2].toint();
                int c = args[3].toint();
                int cr = (c >> 16) & 0xFF;
                int cg = (c >> 8) & 0xFF;
                int cb = c & 0xFF;
                int ca = (c >> 24) & 0xFF;
                
                Aoba.getInstance().addRenderTask(renderer -> {
                    renderer.drawString(str, x, y, Shader.solid(new Color(cr, cg, cb, ca)), Minecraft.getInstance().font);
                });
                return LuaValue.NIL;
            }
        });
        
        render.set("drawTextShadow", new VarArgFunction() {
            @Override
            public LuaValue invoke(LuaValue[] args) {
                if (args.length < 4) return LuaValue.NIL;
                String str = args[0].tojstring();
                int x = args[1].toint();
                int y = args[2].toint();
                int c = args[3].toint();
                int cr = (c >> 16) & 0xFF;
                int cg = (c >> 8) & 0xFF;
                int cb = c & 0xFF;
                int ca = (c >> 24) & 0xFF;
                int scr = 0, scg = 0, scb = 0, sca = 255;
                
                Aoba.getInstance().addRenderTask(renderer -> {
                    renderer.drawString(str, x + 1, y + 1, Shader.solid(new Color(scr, scg, scb, sca)), Minecraft.getInstance().font);
                    renderer.drawString(str, x, y, Shader.solid(new Color(cr, cg, cb, ca)), Minecraft.getInstance().font);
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
        
        // Color utilities
        render.set("color", new VarArgFunction() {
            @Override
            public LuaValue invoke(LuaValue[] args) {
                if (args.length < 4) return LuaValue.NIL;
                int ir = args[0].toint() & 0xFF;
                int ig = args[1].toint() & 0xFF;
                int ib = args[2].toint() & 0xFF;
                int ia = args[3].toint() & 0xFF;
                return LuaValue.valueOf((ia << 24) | (ir << 16) | (ig << 8) | ib);
            }
        });
        
        render.set("colorRGB", new VarArgFunction() {
            @Override
            public LuaValue invoke(LuaValue[] args) {
                if (args.length < 3) return LuaValue.NIL;
                int ir = args[0].toint() & 0xFF;
                int ig = args[1].toint() & 0xFF;
                int ib = args[2].toint() & 0xFF;
                return LuaValue.valueOf(0xFF000000 | (ir << 16) | (ig << 8) | ib);
            }
        });
        
        render.set("hexToColor", new OneArgFunction() {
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
}