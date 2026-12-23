/*
 * Aoba Hacked Client
 * Copyright (C) 2019-2024 coltonk9043
 *
 * Licensed under the GNU General Public License, Version 3 or later.
 * See <http://www.gnu.org/licenses/>.
 */

package net.aoba.managers.scripts;

import org.luaj.vm2.Globals;
import org.luaj.vm2.LuaTable;
import org.luaj.vm2.LuaValue;

import net.aoba.Aoba;
import net.aoba.AobaClient;
import net.aoba.module.Category;
import net.aoba.managers.ModuleManager;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.EnumSet;
import java.util.Set;

public class ScriptLoader {
    
    public static void loadScriptFromFile(File file) {
        String name = file.getName().replace(".lua", "");
        ScriptManager.getInstance().loadScript(name, file);
    }
    
    public static void createExampleScript(String name) {
        File scriptsDir = ScriptManager.getInstance().getScriptsDir();
        File exampleFile = new File(scriptsDir, name + ".lua");
        
        if (exampleFile.exists()) {
            return; // Don't overwrite
        }
        
        String content = getExampleScript(name);
        try {
            Files.writeString(exampleFile.toPath(), content);
                    AobaClient.LOGGER.info("Created example script: {}", name);
        } catch (IOException e) {
                    AobaClient.LOGGER.error("Failed to create example script: {}", e.getMessage());
        }
    }
    
    public static void createAllExamples() {
        createExampleScript("AutoEat");
        createExampleScript("AutoWalk");
        createExampleScript("HitboxExpander");
        createExampleScript("AutoCrystalHelper");
    }
    
    /**
     * Parse permission requirements from script header comments.
     * Format: -- @require permission1,permission2,permission3
         * Also supports module.permissions = {"PERM1", "PERM2"} table format.
     */
    public static Set<ScriptPermission> parsePermissions(File file) {
        EnumSet<ScriptPermission> perms = EnumSet.noneOf(ScriptPermission.class);
        
        try {
            String content = Files.readString(file.toPath());
            
                // Parse from @require/@permissions comments
            String[] lines = content.split("\n");
            
            for (String line : lines) {
                line = line.trim();
                if (line.startsWith("-- @require") || line.startsWith("-- @permissions")) {
                    String permStr = line.substring(line.indexOf(' ') + 1).trim();
                    String[] permIds = permStr.split(",");
                    
                    for (String permId : permIds) {
                        permId = permId.trim();
                        ScriptPermission perm = ScriptPermission.fromId(permId);
                        if (perm != null) {
                            perms.add(perm);
                        }
                    }
                    break; // Only parse first @require/@permissions line
                }
            }
            
                // Parse from module.permissions table
                // Pattern: module.permissions = { "PERM1", "PERM2" }
                java.util.regex.Pattern permPattern = java.util.regex.Pattern.compile("module\\.permissions\\s*=\\s*\\{([^}]+)\\}");
                java.util.regex.Matcher matcher = permPattern.matcher(content);
                if (matcher.find()) {
                    String permsStr = matcher.group(1);
                    String[] permIds = permsStr.split(",");
                
                    for (String permId : permIds) {
                        permId = permId.trim().replaceAll("^['\"]|['\"]$", ""); // Remove quotes
                        if (!permId.isEmpty()) {
                            ScriptPermission perm = ScriptPermission.fromId(permId);
                            if (perm != null) {
                                perms.add(perm);
                            }
                        }
                    }
                }
        } catch (IOException e) {
                    AobaClient.LOGGER.error("Failed to parse permissions from script: {}", e.getMessage());
        }
        
        return perms;
    }
    
    private static String getExampleScript(String name) {
        return switch (name) {
            case "AutoEat" -> AUTO_EAT_SCRIPT;
            case "AutoWalk" -> AUTO_WALK_SCRIPT;
            case "HitboxExpander" -> HITBOX_EXPANDER_SCRIPT;
            case "AutoCrystalHelper" -> AUTO_CRYSTAL_HELPER_SCRIPT;
            default -> "-- Example script: " + name + "\n";
        };
    }
    
    private static final String AUTO_EAT_SCRIPT = """
        -- AutoEat.lua
        -- Automatically eats food when hunger is low
        -- @require
        
        local module = aoba.module.create("AutoEat", "Automatically eats food when hunger is low", aoba.module.Category.PLAYER)
        
        module.permissions = {
            "INVENTORY_MANAGE",
            "ENTITY_INTERACT"
        }
        
        module.settings = {
            hungerThreshold = {
                type = "int",
                displayName = "Hunger Threshold",
                description = "Hunger level to start eating (0-20)",
                default = 17,
                min = 1,
                max = 20
            },
            priorityFood = {
                type = "boolean",
                displayName = "Priority Food",
                description = "Prefer golden apples/carrots",
                default = true
            }
        }
        
        function module:onTick()
            if not aoba.player.isAlive() then return end
            
            local hunger = aoba.player.getHunger()
            local threshold = self.settings.hungerThreshold:getValue()
            
            if hunger >= threshold then return end
            
            -- Find food in inventory
            local foodSlot = aoba.player.findFood(self.settings.priorityFood:getValue())
            if foodSlot == -1 then return end
            
            -- Eat food
            local oldSlot = aoba.player.getSelectedSlot()
            aoba.player.setSelectedSlot(foodSlot)
            aoba.player.useItem()
            aoba.player.setSelectedSlot(oldSlot)
        end
        
        return module
        """;
    
    private static final String AUTO_WALK_SCRIPT = """
        -- AutoWalk.lua
        -- Automatically walks forward
        -- @require
        
        local module = aoba.module.create("AutoWalk", "Automatically walks forward", aoba.module.Category.MOVEMENT)
        
        module.permissions = {
            "BLOCK_INTERACT"
        }
        
        module.settings = {
            speed = {
                type = "float",
                displayName = "Speed",
                description = "Walk speed multiplier",
                default = 1.0,
                min = 0.1,
                max = 5.0,
                step = 0.1
            }
        }
        
        function module:onEnable()
            aoba.player.setAutoWalk(true)
        end
        
        function module:onDisable()
            aoba.player.setAutoWalk(false)
        end
        
        function module:onTick()
            if not aoba.player.isAlive() then return end
            aoba.player.setForwardSpeed(self.settings.speed:getValue())
        end
        
        return module
        """;
    
    private static final String HITBOX_EXPANDER_SCRIPT = """
        -- HitboxExpander.lua
        -- Expands entity hitboxes for easier hitting
        -- @require
        
        local module = aoba.module.create("HitboxExpander", "Expands entity hitboxes", aoba.module.Category.COMBAT)
        
        module.permissions = {
            "ENTITY_INTERACT"
        }
        
        module.settings = {
            expandAmount = {
                type = "float",
                displayName = "Expand Amount",
                description = "How much to expand hitboxes",
                default = 0.5,
                min = 0.0,
                max = 3.0,
                step = 0.1
            },
            onlyHostile = {
                type = "boolean",
                displayName = "Only Hostile",
                description = "Only expand hostile mob hitboxes",
                default = false
            }
        }
        
        function module:onEnable()
            self.originalSizes = {}
        end
        
        function module:onDisable()
            -- Restore original hitboxes
            for entity, size in pairs(self.originalSizes) do
                if entity:isValid() then
                    entity:setHitboxSize(size.width, size.height)
                end
            end
            self.originalSizes = {}
        end
        
        function module:onTick()
            if not aoba.player.isAlive() then return end
            
            local expand = self.settings.expandAmount:getValue()
            local onlyHostile = self.settings.onlyHostile:getValue()
            
            local entities = aoba.world.getEntitiesInRange(6.0)
            for _, entity in ipairs(entities) do
                if entity ~= aoba.player.getPlayer() then
                    if not onlyHostile or entity:isHostile() then
                        if not self.originalSizes[entity] then
                            self.originalSizes[entity] = {
                                width = entity:getHitboxWidth(),
                                height = entity:getHitboxHeight()
                            }
                        end
                        local orig = self.originalSizes[entity]
                        entity:setHitboxSize(orig.width + expand, orig.height + expand)
                    end
                end
            end
        end
        
        return module
        """;
    
    private static final String AUTO_CRYSTAL_HELPER_SCRIPT = """
        -- AutoCrystalHelper.lua
        -- Helper for AutoCrystal: predicts best place/break positions
        -- @require
        
        local module = aoba.module.create("AutoCrystalHelper", "Crystal Aura helper", aoba.module.Category.COMBAT)
        
        module.permissions = {
            "BLOCK_INTERACT",
            "ENTITY_INTERACT",
            "MODULE_CONTROL"
        }
        
        module.settings = {
            predictTicks = {
                type = "int",
                displayName = "Predict Ticks",
                description = "Ticks ahead to predict",
                default = 2,
                min = 1,
                max = 10
            },
            minDamage = {
                type = "float",
                displayName = "Min Damage",
                description = "Minimum damage to target",
                default = 4.0,
                min = 0.5,
                max = 36.0,
                step = 0.5
            },
            maxSelfDamage = {
                type = "float",
                displayName = "Max Self Damage",
                description = "Maximum damage to self",
                default = 4.0,
                min = 0.5,
                max = 36.0,
                step = 0.5
            }
        }
        
        function module:onTick()
            if not aoba.player.isAlive() then return end
            
            local crystalAura = aoba.module.get("CrystalAura")
            if not crystalAura or not crystalAura:getState() then return end
            
            -- Get best place position
            local placePos = aoba.world.findBestCrystalPlace(
                self.settings.predictTicks:getValue(),
                self.settings.minDamage:getValue(),
                self.settings.maxSelfDamage:getValue()
            )
            
            if placePos then
                crystalAura:setTargetPos(placePos)
            end
            
            -- Get best break target
            local breakTarget = aoba.world.findBestCrystalBreak(
                self.settings.minDamage:getValue()
            )
            
            if breakTarget then
                crystalAura:setBreakTarget(breakTarget)
            end
        end
        
        return module
        """;
}