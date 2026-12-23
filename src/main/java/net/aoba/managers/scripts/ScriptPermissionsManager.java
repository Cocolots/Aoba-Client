/*
 * Aoba Hacked Client
 * Copyright (C) 2019-2024 coltonk9043
 *
 * Licensed under the GNU General Public License, Version 3 or later.
 * See <http://www.gnu.org/licenses/>.
 */

package net.aoba.managers.scripts;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;

import net.aoba.Aoba;
import net.aoba.AobaClient;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.lang.reflect.Type;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Manages script permissions - stores granted permissions per script and handles permission requests.
 */
public class ScriptPermissionsManager {
    private static ScriptPermissionsManager INSTANCE;
    
    private final File permissionsFile;
    private final Map<String, Set<ScriptPermission>> grantedPermissions = new ConcurrentHashMap<>();
    private final Map<String, Set<ScriptPermission>> requestedPermissions = new ConcurrentHashMap<>();
    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();
    
    private ScriptPermissionsManager() {
        this.permissionsFile = new File(Aoba.getInstance().getConfigDir(), "script_permissions.json");
        loadPermissions();
    }
    
    public static ScriptPermissionsManager getInstance() {
        if (INSTANCE == null) {
            INSTANCE = new ScriptPermissionsManager();
        }
        return INSTANCE;
    }
    
    private void loadPermissions() {
        if (!permissionsFile.exists()) {
            return;
        }
        
        try (FileReader reader = new FileReader(permissionsFile)) {
            Type type = new TypeToken<Map<String, Set<String>>>() {}.getType();
            Map<String, Set<String>> data = gson.fromJson(reader, type);
            
            if (data != null) {
                for (Map.Entry<String, Set<String>> entry : data.entrySet()) {
                    String scriptName = entry.getKey();
                    Set<String> permIds = entry.getValue();
                    EnumSet<ScriptPermission> perms = EnumSet.noneOf(ScriptPermission.class);
                    
                    for (String permId : permIds) {
                        ScriptPermission perm = ScriptPermission.fromId(permId);
                        if (perm != null) {
                            perms.add(perm);
                        }
                    }
                    
                    grantedPermissions.put(scriptName, perms);
                }
            }
        } catch (IOException e) {
                                AobaClient.LOGGER.error("Failed to load script permissions", e);
                            }
    }
    
    public void savePermissions() {
        try (FileWriter writer = new FileWriter(permissionsFile)) {
                Map<String, Set<String>> data = new java.util.HashMap<>();
            
            for (Map.Entry<String, Set<ScriptPermission>> entry : grantedPermissions.entrySet()) {
                String scriptName = entry.getKey();
                    Set<String> permIds = new java.util.HashSet<>();
                
                for (ScriptPermission perm : entry.getValue()) {
                    permIds.add(perm.getId());
                }
                
                data.put(scriptName, permIds);
            }
            
            gson.toJson(data, writer);
        } catch (IOException e) {
                AobaClient.LOGGER.error("Failed to save script permissions", e);
            }
    }
    
    /**
     * Get all granted permissions for a script (includes defaults).
     */
    public Set<ScriptPermission> getGrantedPermissions(String scriptName) {
        EnumSet<ScriptPermission> perms = EnumSet.copyOf(ScriptPermission.getDefaultPermissions());
        Set<ScriptPermission> granted = grantedPermissions.get(scriptName);
        if (granted != null) {
            perms.addAll(granted);
        }
        return perms;
    }
    
    /**
     * Check if a script has a specific permission.
     */
    public boolean hasPermission(String scriptName, ScriptPermission permission) {
        if (ScriptPermission.getDefaultPermissions().contains(permission)) {
            return true;
        }
        Set<ScriptPermission> granted = grantedPermissions.get(scriptName);
        return granted != null && granted.contains(permission);
    }
    
    /**
     * Grant a permission to a script.
     */
    public void grantPermission(String scriptName, ScriptPermission permission) {
        grantedPermissions.computeIfAbsent(scriptName, k -> EnumSet.noneOf(ScriptPermission.class))
            .add(permission);
        savePermissions();
    }
    
    /**
     * Revoke a permission from a script.
     */
    public void revokePermission(String scriptName, ScriptPermission permission) {
        Set<ScriptPermission> granted = grantedPermissions.get(scriptName);
        if (granted != null) {
            granted.remove(permission);
            savePermissions();
        }
    }
    
    /**
     * Request a permission for a script (stored for UI prompt).
     */
    public void requestPermission(String scriptName, ScriptPermission permission) {
        requestedPermissions.computeIfAbsent(scriptName, k -> EnumSet.noneOf(ScriptPermission.class))
            .add(permission);
    }
    
    /**
     * Get pending permission requests for a script.
     */
    public Set<ScriptPermission> getRequestedPermissions(String scriptName) {
        return requestedPermissions.getOrDefault(scriptName, EnumSet.noneOf(ScriptPermission.class));
    }
    
    /**
     * Clear pending requests after user responds.
     */
    public void clearRequests(String scriptName) {
        requestedPermissions.remove(scriptName);
    }
    
    /**
     * Check if script has any pending requests.
     */
    public boolean hasPendingRequests(String scriptName) {
        Set<ScriptPermission> requests = requestedPermissions.get(scriptName);
        return requests != null && !requests.isEmpty();
    }
    
    /**
     * Get all scripts with granted permissions.
     */
    public Set<String> getScriptsWithPermissions() {
        return grantedPermissions.keySet();
    }
}