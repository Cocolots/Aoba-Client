/*
 * Aoba Hacked Client
 * Copyright (C) 2019-2024 coltonk9043
 *
 * Licensed under the GNU General Public License, Version 3 or later.
 * See <http://www.gnu.org/licenses/>.
 */

package net.aoba.gui.navigation.windows;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

import com.mojang.blaze3d.platform.InputConstants;
import net.aoba.Aoba;
import net.aoba.gui.GuiManager;
import net.aoba.gui.UIElement;
import net.aoba.gui.components.ButtonComponent;
import net.aoba.gui.components.CheckboxComponent;
import net.aoba.gui.components.PanelComponent;
import net.aoba.gui.components.ScrollComponent;
import net.aoba.gui.components.SeparatorComponent;
import net.aoba.gui.components.StackPanelComponent;
import net.aoba.gui.components.StringComponent;
import net.aoba.gui.components.TextBoxComponent;
import net.aoba.gui.components.StackPanelComponent.StackType;
import net.aoba.gui.font.FontManager;
import net.aoba.gui.navigation.Window;
import net.aoba.gui.types.HorizontalAlignment;
import net.aoba.gui.types.SizeToContent;
import net.aoba.gui.types.TextWrapping;
import net.aoba.gui.types.VerticalAlignment;
import net.aoba.gui.types.TextAlign;
import net.aoba.gui.colors.Color;
import net.aoba.managers.scripts.ScriptManager;
import net.aoba.managers.scripts.LuaModule;
import net.aoba.managers.scripts.ScriptPermission;
import net.aoba.managers.scripts.ScriptPermissionsManager;

import java.util.EnumSet;
import java.util.Set;

public class ScriptWindow extends Window {
    private final ScriptManager scriptManager;
    private ItemsComponent<LuaModule> scriptsList;
    private TextBoxComponent searchBox;
    private ButtonComponent refreshButton;
    private ButtonComponent newScriptButton;
    private ButtonComponent openFolderButton;
    private StackPanelComponent scriptDetailsPanel;
        private LuaModule selectedScript;
    
    public ScriptWindow() {
        super("Scripts", 700, 500);
        sizeToContent = SizeToContent.Both;
        setProperty(UIElement.MinWidthProperty, 500f);
        setProperty(UIElement.MinHeightProperty, 400f);
        
        this.scriptManager = Aoba.getInstance().scriptManager;

        StackPanelComponent mainStack = new StackPanelComponent();
        mainStack.setSpacing(8f);
        
        // Header
        StringComponent header = new StringComponent("Lua Script Manager");
        header.setProperty(UIElement.FontWeightProperty, FontManager.WEIGHT_BOLD);
        header.bindProperty(UIElement.ForegroundProperty, GuiManager.foregroundHeaderColor);
        mainStack.addChild(header);

        mainStack.addChild(new SeparatorComponent());

        StringComponent description = new StringComponent("Manage and run Lua scripts. Scripts are loaded from the 'scripts' folder in the Aoba directory.");
        mainStack.addChild(description);

        // Toolbar
        PanelComponent toolbar = new PanelComponent();
        toolbar.setProperty(UIElement.HeightProperty, 40f);
        
        searchBox = new TextBoxComponent();
        searchBox.setProperty(UIElement.WidthProperty, 200f);
        searchBox.setProperty(UIElement.PlaceholderProperty, "Search scripts...");
        searchBox.setProperty(UIElement.HorizontalAlignmentProperty, HorizontalAlignment.Left);
        searchBox.addTextChangedListener(this::onSearchChanged);
        toolbar.addChild(searchBox);

        refreshButton = new ButtonComponent("Refresh");
        refreshButton.setProperty(UIElement.WidthProperty, 100f);
        refreshButton.setProperty(UIElement.HorizontalAlignmentProperty, HorizontalAlignment.Right);
        refreshButton.addClickListener(this::onRefreshClicked);
        toolbar.addChild(refreshButton);

        newScriptButton = new ButtonComponent("New Script");
        newScriptButton.setProperty(UIElement.WidthProperty, 100f);
        newScriptButton.setProperty(UIElement.HorizontalAlignmentProperty, HorizontalAlignment.Right);
        newScriptButton.addClickListener(this::onNewScriptClicked);
        toolbar.addChild(newScriptButton);

        openFolderButton = new ButtonComponent("Open Folder");
        openFolderButton.setProperty(UIElement.WidthProperty, 110f);
        openFolderButton.setProperty(UIElement.HorizontalAlignmentProperty, HorizontalAlignment.Right);
        openFolderButton.addClickListener(this::onOpenFolderClicked);
        toolbar.addChild(openFolderButton);

        mainStack.addChild(toolbar);

        // Main content area - split view
        PanelComponent contentPanel = new PanelComponent();
        contentPanel.setProperty(UIElement.HeightProperty, 350f);

        // Left side - Script list
        StackPanelComponent leftPanel = new StackPanelComponent();
        leftPanel.setProperty(UIElement.WidthProperty, 300f);
        leftPanel.setProperty(UIElement.HorizontalAlignmentProperty, HorizontalAlignment.Left);
        
        StringComponent listHeader = new StringComponent("Available Scripts");
        listHeader.setProperty(UIElement.FontWeightProperty, FontManager.WEIGHT_BOLD);
        leftPanel.addChild(listHeader);

        scriptsList = new ItemsComponent<>();
        scriptsList.setProperty(UIElement.WidthProperty, 300f);
        scriptsList.setProperty(UIElement.HeightProperty, 280f);
        scriptsList.setItemTemplate(this::createScriptItemTemplate);
        scriptsList.addSelectionChangedListener(this::onScriptSelected);
        leftPanel.addChild(scriptsList);

        // Right side - Script details
        scriptDetailsPanel = new StackPanelComponent();
        scriptDetailsPanel.setProperty(UIElement.WidthProperty, 380f);
        scriptDetailsPanel.setProperty(UIElement.HorizontalAlignmentProperty, HorizontalAlignment.Right);
        scriptDetailsPanel.setSpacing(8f);
        
        StringComponent detailsHeader = new StringComponent("Script Details");
        detailsHeader.setProperty(UIElement.FontWeightProperty, FontManager.WEIGHT_BOLD);
        scriptDetailsPanel.addChild(detailsHeader);
        
        scriptDetailsPanel.addChild(new SeparatorComponent());
        
        StringComponent noSelection = new StringComponent("Select a script to view details");
        noSelection.bindProperty(UIElement.ForegroundProperty, GuiManager.foregroundMutedColor);
        scriptDetailsPanel.addChild(noSelection);

        contentPanel.addChild(leftPanel);
        contentPanel.addChild(scriptDetailsPanel);

        mainStack.addChild(contentPanel);

        // Status bar
        StringComponent statusText = new StringComponent("");
        statusText.bindProperty(UIElement.ForegroundProperty, GuiManager.foregroundMutedColor);
        mainStack.addChild(statusText);

        setRootComponent(mainStack);
        
        // Initial load
        refreshScripts();
    }

    private void refreshScripts() {
        scriptsList.setItems(new ArrayList<>(scriptManager.getLoadedModules()));
        updateStatus();
    }

    private void updateStatus() {
        int loaded = scriptManager.getLoadedScripts().size();
        int enabled = (int) scriptManager.getLoadedScripts().stream().filter(LuaModule::isEnabled).count();
        // Update status text - would need a reference to the status component
    }

    private UIElement createScriptItemTemplate(LuaModule entry) {
        StackPanelComponent item = new StackPanelComponent(StackType.Horizontal);
        item.setSpacing(8f);
        item.setProperty(UIElement.HeightProperty, 32f);
        item.setProperty(UIElement.BackgroundProperty, GuiManager.backgroundSecondaryColor);

        CheckboxComponent enabledCheckbox = new CheckboxComponent();
        enabledCheckbox.setProperty(UIElement.IsCheckedProperty, entry.getState());
        enabledCheckbox.addClickListener(e -> {
            boolean enabled = enabledCheckbox.getProperty(UIElement.IsCheckedProperty);
            scriptManager.setScriptEnabled(entry.getScriptName(), enabled);
            scriptsList.refresh();
        });
        item.addChild(enabledCheckbox);

        StringComponent nameText = new StringComponent(entry.getName());
        nameText.setProperty(UIElement.VerticalAlignmentProperty, VerticalAlignment.Center);
        nameText.bindProperty(UIElement.ForegroundProperty, entry.getState() ? GuiManager.foregroundColor : GuiManager.foregroundMutedColor);
        item.addChild(nameText);

        if (entry.getErrorMessage() != null && !entry.getErrorMessage().isEmpty()) {
            StringComponent errorBadge = new StringComponent("Error");
            errorBadge.setProperty(UIElement.ForegroundProperty, new Color(220, 40, 40));
            errorBadge.setProperty(UIElement.FontSizeProperty, 10f);
            errorBadge.setProperty(UIElement.VerticalAlignmentProperty, VerticalAlignment.Center);
            item.addChild(errorBadge);
        }

        item.addClickListener(e -> scriptsList.setSelectedItem(entry));
        
        return item;
    }

    private void onSearchChanged(String text) {
        // Filter scripts list
        String search = text.toLowerCase();
        List<LuaModule> filtered = scriptManager.getLoadedModules().stream()
            .filter(s -> s.getName().toLowerCase().contains(search))
            .toList();
        scriptsList.setItems(new ArrayList<>(filtered));
    }

    private void onRefreshClicked() {
        scriptManager.reloadAllScripts();
        refreshScripts();
    }

    private void onNewScriptClicked() {
        // Open a dialog to create new script
        openNewScriptDialog();
    }

    private void onOpenFolderClicked() {
        try {
            Path scriptsDir = Paths.get("scripts").toAbsolutePath();
            if (!Files.exists(scriptsDir)) {
                Files.createDirectories(scriptsDir);
            }
            java.awt.Desktop.getDesktop().open(scriptsDir.toFile());
        } catch (IOException e) {
            Aoba.LOGGER.error("Failed to open scripts folder", e);
        }
    }

    private void onScriptSelected(LuaModule entry) {
        this.selectedScript = entry;
        updateDetailsPanel(entry);
    }

    private void updateDetailsPanel(LuaModule entry) {
        scriptDetailsPanel.clearChildren();
        
        StringComponent detailsHeader = new StringComponent("Script Details");
        detailsHeader.setProperty(UIElement.FontWeightProperty, FontManager.WEIGHT_BOLD);
        scriptDetailsPanel.addChild(detailsHeader);

        scriptDetailsPanel.addChild(new SeparatorComponent());

        // Name
        StackPanelComponent nameRow = new StackPanelComponent(StackType.Horizontal);
        nameRow.addChild(new StringComponent("Name:"));
        StringComponent nameValue = new StringComponent(entry.getName());
        nameValue.setProperty(UIElement.ForegroundProperty, GuiManager.foregroundColor);
        nameRow.addChild(nameValue);
        scriptDetailsPanel.addChild(nameRow);

        // Path
        StackPanelComponent pathRow = new StackPanelComponent(StackType.Horizontal);
        pathRow.addChild(new StringComponent("Path:"));
        StringComponent pathValue = new StringComponent(entry.getScriptPath().toString());
        pathValue.setProperty(UIElement.ForegroundProperty, GuiManager.foregroundMutedColor);
        pathRow.addChild(pathValue);
        scriptDetailsPanel.addChild(pathRow);

        // Description
        String description = entry.getDescription();
        if (description != null && !description.isEmpty()) {
            scriptDetailsPanel.addChild(new SeparatorComponent());
            StringComponent descHeader = new StringComponent("Description:");
            descHeader.setProperty(UIElement.FontWeightProperty, FontManager.WEIGHT_BOLD);
            scriptDetailsPanel.addChild(descHeader);
            
            StringComponent descText = new StringComponent(description);
            descText.setProperty(StringComponent.TextWrappingProperty, TextWrapping.Wrap);
            scriptDetailsPanel.addChild(descText);
        }

        // Author
        String author = entry.getAuthor();
        if (author != null && !author.isEmpty()) {
            StackPanelComponent authorRow = new StackPanelComponent(StackType.Horizontal);
            authorRow.addChild(new StringComponent("Author:"));
            StringComponent authorValue = new StringComponent(author);
            authorValue.setProperty(UIElement.ForegroundProperty, GuiManager.foregroundMutedColor);
            authorRow.addChild(authorValue);
            scriptDetailsPanel.addChild(authorRow);
        }

        // Version
        String version = entry.getVersion();
        if (version != null && !version.isEmpty()) {
            StackPanelComponent versionRow = new StackPanelComponent(StackType.Horizontal);
            versionRow.addChild(new StringComponent("Version:"));
            StringComponent versionValue = new StringComponent(version);
            versionValue.setProperty(UIElement.ForegroundProperty, GuiManager.foregroundMutedColor);
            versionRow.addChild(versionValue);
            scriptDetailsPanel.addChild(versionRow);
        }

        // Permissions
        scriptDetailsPanel.addChild(new SeparatorComponent());
        StringComponent permHeader = new StringComponent("Permissions:");
        permHeader.setProperty(UIElement.FontWeightProperty, FontManager.WEIGHT_BOLD);
        scriptDetailsPanel.addChild(permHeader);
        
        ScriptPermissionsManager permManager = ScriptPermissionsManager.getInstance();
        String scriptName = entry.getScriptName();
        Set<ScriptPermission> granted = permManager.getGrantedPermissions(scriptName);
        Set<ScriptPermission> requested = entry.getRequiredPermissions();
        
        for (ScriptPermission perm : ScriptPermission.values()) {
            if (perm == ScriptPermission.NONE) continue;
            
            boolean isGranted = granted.contains(perm);
            boolean isRequested = requested.contains(perm);
            
            if (!isGranted && !isRequested) continue;
            
            StackPanelComponent permRow = new StackPanelComponent(StackType.Horizontal);
            permRow.setSpacing(8f);
            
            CheckboxComponent permCheckbox = new CheckboxComponent();
            permCheckbox.setProperty(UIElement.IsCheckedProperty, isGranted);
            permCheckbox.setEnabled(isRequested); // Only allow toggling if script requests it
            permCheckbox.addClickListener(e -> {
                boolean newState = permCheckbox.getProperty(UIElement.IsCheckedProperty);
                if (newState) {
                    permManager.grantPermission(scriptName, perm);
                } else {
                    permManager.revokePermission(scriptName, perm);
                }
                updateDetailsPanel(entry);
            });
            permRow.addChild(permCheckbox);
            
            StringComponent permName = new StringComponent(perm.getDisplayName());
            permName.setProperty(UIElement.ForegroundProperty, isRequested ? GuiManager.foregroundColor : GuiManager.foregroundMutedColor);
            if (!isRequested) {
                permName.setProperty(UIElement.ForegroundProperty, new Color(100, 100, 100));
            }
            permRow.addChild(permName);
            
            if (perm.isDangerous()) {
                StringComponent dangerBadge = new StringComponent("⚠");
                dangerBadge.setProperty(UIElement.ForegroundProperty, new Color(220, 180, 40));
                dangerBadge.setProperty(UIElement.FontSizeProperty, 10f);
                dangerBadge.setProperty(UIElement.VerticalAlignmentProperty, VerticalAlignment.Center);
                dangerBadge.setProperty(UIElement.ToolTipProperty, "Dangerous permission - requires explicit approval");
                permRow.addChild(dangerBadge);
            }
            
            scriptDetailsPanel.addChild(permRow);
        }

        // Error
        String errorMessage = entry.getErrorMessage();
        if (errorMessage != null && !errorMessage.isEmpty()) {
            scriptDetailsPanel.addChild(new SeparatorComponent());
            StringComponent errorHeader = new StringComponent("Error:");
            errorHeader.setProperty(UIElement.FontWeightProperty, FontManager.WEIGHT_BOLD);
            errorHeader.setProperty(UIElement.ForegroundProperty, new Color(220, 40, 40));
            scriptDetailsPanel.addChild(errorHeader);
            
            StringComponent errorText = new StringComponent(errorMessage);
            errorText.setProperty(UIElement.ForegroundProperty, new Color(220, 40, 40));
            errorText.setProperty(StringComponent.TextWrappingProperty, TextWrapping.Wrap);
            scriptDetailsPanel.addChild(errorText);
        }

        // Action buttons
        scriptDetailsPanel.addChild(new SeparatorComponent());
        
        PanelComponent buttonPanel = new PanelComponent();
        buttonPanel.setProperty(UIElement.HeightProperty, 40f);

        ButtonComponent toggleButton = new ButtonComponent(entry.getState() ? "Disable" : "Enable");
        toggleButton.setProperty(UIElement.WidthProperty, 100f);
        toggleButton.addClickListener(e -> {
            boolean newState = !entry.getState();
            scriptManager.setScriptEnabled(entry.getScriptName(), newState);
            updateDetailsPanel(entry);
            scriptsList.refresh();
        });
        buttonPanel.addChild(toggleButton);

        ButtonComponent reloadButton = new ButtonComponent("Reload");
        reloadButton.setProperty(UIElement.WidthProperty, 100f);
        reloadButton.setProperty(UIElement.HorizontalAlignmentProperty, HorizontalAlignment.Right);
        reloadButton.addClickListener(e -> {
            scriptManager.reloadScript(entry.getScriptName());
            refreshScripts();
            LuaModule reloaded = scriptManager.getScript(entry.getScriptName());
            if (reloaded != null) {
                updateDetailsPanel(reloaded);
            }
        });
        buttonPanel.addChild(reloadButton);

        ButtonComponent editButton = new ButtonComponent("Edit");
        editButton.setProperty(UIElement.WidthProperty, 100f);
        editButton.setProperty(UIElement.HorizontalAlignmentProperty, HorizontalAlignment.Right);
        editButton.addClickListener(e -> openScriptInEditor(entry));
        buttonPanel.addChild(editButton);

        ButtonComponent deleteButton = new ButtonComponent("Delete");
        deleteButton.setProperty(UIElement.WidthProperty, 100f);
        deleteButton.setProperty(UIElement.HorizontalAlignmentProperty, HorizontalAlignment.Right);
        deleteButton.setProperty(UIElement.ForegroundProperty, new Color(220, 40, 40));
        deleteButton.addClickListener(e -> {
            scriptManager.unloadScript(entry.getScriptName());
            refreshScripts();
        });
        buttonPanel.addChild(deleteButton);

        scriptDetailsPanel.addChild(buttonPanel);
    }

    private void openNewScriptDialog() {
        // Simple text input for script name
        StackPanelComponent dialog = new StackPanelComponent();
        dialog.setSpacing(12f);
        
        StringComponent prompt = new StringComponent("Enter script name (without .lua extension):");
        dialog.addChild(prompt);
        
        TextBoxComponent nameInput = new TextBoxComponent();
        nameInput.setProperty(UIElement.WidthProperty, 300f);
        dialog.addChild(nameInput);
        
        PanelComponent buttonPanel = new PanelComponent();
        buttonPanel.setProperty(UIElement.HeightProperty, 40f);
        
        ButtonComponent createButton = new ButtonComponent("Create");
        createButton.setProperty(UIElement.WidthProperty, 100f);
        createButton.addClickListener(e -> {
            String name = nameInput.getText().trim();
            if (!name.isEmpty()) {
                if (!name.endsWith(".lua")) {
                    name += ".lua";
                }
                createNewScript(name);
            }
            // Close dialog - would need dialog system
        });
        buttonPanel.addChild(createButton);
        
        ButtonComponent cancelButton = new ButtonComponent("Cancel");
        cancelButton.setProperty(UIElement.WidthProperty, 100f);
        cancelButton.setProperty(UIElement.HorizontalAlignmentProperty, HorizontalAlignment.Right);
        buttonPanel.addChild(cancelButton);
        
        dialog.addChild(buttonPanel);
        
        // For now, just create a default script
        createNewScript("MyScript.lua");
    }

    private void createNewScript(String name) {
        try {
            Path scriptsDir = Paths.get("scripts");
            if (!Files.exists(scriptsDir)) {
                Files.createDirectories(scriptsDir);
            }
            
            Path scriptPath = scriptsDir.resolve(name);
            String template = "-- " + name + "\n-- A new Lua script for Aoba Client\n\n"
                + "local module = {}\n"
                + "module.name = \"" + name.replace(".lua", "") + "\"\n"
                + "module.description = \"A new script\"\n"
                + "module.author = \"You\"\n"
                + "module.version = \"1.0\"\n\n"
                + "function module.onEnable()\n"
                + "    print(\"Script enabled: \" .. module.name)\n"
                + "end\n\n"
                + "function module.onDisable()\n"
                + "    print(\"Script disabled: \" .. module.name)\n"
                + "end\n\n"
                + "function module.onTick()\n"
                + "    -- Called every tick\n"
                + "end\n\n"
                + "return module\n";
            
            Files.writeString(scriptPath, template);
            scriptManager.loadScript(scriptPath);
            refreshScripts();
        } catch (IOException e) {
            Aoba.LOGGER.error("Failed to create script", e);
        }
    }

    private void openScriptInEditor(LuaModule entry) {
        try {
            java.awt.Desktop.getDesktop().edit(entry.getScriptPath().toFile());
        } catch (IOException e) {
            Aoba.LOGGER.error("Failed to open script in editor", e);
        }
    }
}
