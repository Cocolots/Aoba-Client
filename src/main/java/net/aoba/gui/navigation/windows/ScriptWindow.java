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
import java.util.List;

import com.mojang.blaze3d.platform.InputConstants;
import net.aoba.AobaClient;
import net.aoba.gui.GuiManager;
import net.aoba.gui.UIElement;
import net.aoba.gui.components.ButtonComponent;
import net.aoba.gui.components.CheckboxComponent;
import net.aoba.gui.components.PanelComponent;
import net.aoba.gui.components.SeparatorComponent;
import net.aoba.gui.components.StackPanelComponent;
import net.aoba.gui.components.StringComponent;
import net.aoba.gui.components.TextBoxComponent;
import net.aoba.gui.font.FontManager;
import net.aoba.gui.navigation.Window;
import net.aoba.gui.types.HorizontalAlignment;
import net.aoba.gui.types.SizeToContent;
import net.aoba.gui.types.VerticalAlignment;
import net.aoba.gui.types.TextAlign;
import net.aoba.managers.scripts.ScriptManager;
import net.aoba.managers.scripts.LuaModule;
import net.aoba.managers.scripts.ScriptPermission;
import net.aoba.managers.scripts.ScriptPermissionsManager;
import net.aoba.rendering.shaders.Shader;
import net.aoba.gui.colors.Color;

public class ScriptWindow extends Window {
    private final ScriptManager scriptManager;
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
        
        this.scriptManager = AobaClient.getInstance().scriptManager;

        StackPanelComponent mainStack = new StackPanelComponent();
        mainStack.setDirection(StackPanelComponent.StackType.Vertical);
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
        searchBox.setProperty(TextBoxComponent.PlaceholderText, "Search scripts...");
        searchBox.setProperty(UIElement.HorizontalAlignmentProperty, HorizontalAlignment.Left);
        toolbar.addChild(searchBox);

        refreshButton = new ButtonComponent(this::onRefreshClicked);
        refreshButton.setProperty(UIElement.WidthProperty, 100f);
        refreshButton.setProperty(UIElement.HorizontalAlignmentProperty, HorizontalAlignment.Right);
        StringComponent refreshText = new StringComponent("Refresh");
        refreshText.setProperty(StringComponent.TextAlignmentProperty, TextAlign.Center);
        refreshText.setProperty(UIElement.VerticalAlignmentProperty, VerticalAlignment.Center);
        refreshButton.setContent(refreshText);
        toolbar.addChild(refreshButton);

        newScriptButton = new ButtonComponent(this::onNewScriptClicked);
        newScriptButton.setProperty(UIElement.WidthProperty, 100f);
        newScriptButton.setProperty(UIElement.HorizontalAlignmentProperty, HorizontalAlignment.Right);
        StringComponent newText = new StringComponent("New Script");
        newText.setProperty(StringComponent.TextAlignmentProperty, TextAlign.Center);
        newText.setProperty(UIElement.VerticalAlignmentProperty, VerticalAlignment.Center);
        newScriptButton.setContent(newText);
        toolbar.addChild(newScriptButton);

        openFolderButton = new ButtonComponent(this::onOpenFolderClicked);
        openFolderButton.setProperty(UIElement.WidthProperty, 110f);
        openFolderButton.setProperty(UIElement.HorizontalAlignmentProperty, HorizontalAlignment.Right);
        StringComponent folderText = new StringComponent("Open Folder");
        folderText.setProperty(StringComponent.TextAlignmentProperty, TextAlign.Center);
        folderText.setProperty(UIElement.VerticalAlignmentProperty, VerticalAlignment.Center);
        openFolderButton.setContent(folderText);
        toolbar.addChild(openFolderButton);

        mainStack.addChild(toolbar);

        // Main content area - split view
        PanelComponent contentPanel = new PanelComponent();
        contentPanel.setProperty(UIElement.HeightProperty, 350f);

        // Left side - Script list
        StackPanelComponent leftPanel = new StackPanelComponent();
        leftPanel.setDirection(StackPanelComponent.StackType.Vertical);
        leftPanel.setProperty(UIElement.WidthProperty, 300f);
        leftPanel.setProperty(UIElement.HorizontalAlignmentProperty, HorizontalAlignment.Left);
        
        StringComponent scriptsLabel = new StringComponent("Loaded Scripts:");
        leftPanel.addChild(scriptsLabel);
        
        // Simple list using StringComponents for now
        for (LuaModule module : scriptManager.getLoadedModules()) {
            StackPanelComponent item = new StackPanelComponent();
            item.setDirection(StackPanelComponent.StackType.Horizontal);
            item.setSpacing(8f);
            item.setProperty(UIElement.HeightProperty, 32f);
            
            CheckboxComponent enabledCheckbox = new CheckboxComponent();
            enabledCheckbox.setProperty(CheckboxComponent.IsCheckedProperty, module.state.getValue());
            item.addChild(enabledCheckbox);
            
            StringComponent nameText = new StringComponent(module.getName());
            nameText.setProperty(UIElement.VerticalAlignmentProperty, VerticalAlignment.Center);
            item.addChild(nameText);
            
            item.setOnClicked(e -> onScriptSelected(module));
            leftPanel.addChild(item);
        }

        // Right side - Details
        scriptDetailsPanel = new StackPanelComponent();
        scriptDetailsPanel.setDirection(StackPanelComponent.StackType.Vertical);
        scriptDetailsPanel.setSpacing(8f);
        
        StringComponent noSelection = new StringComponent("Select a script to view details");
        noSelection.bindProperty(UIElement.ForegroundProperty, GuiManager.foregroundColor);
        scriptDetailsPanel.addChild(noSelection);

        contentPanel.addChild(leftPanel);
        contentPanel.addChild(scriptDetailsPanel);

        mainStack.addChild(contentPanel);

        // Status bar
        StringComponent statusText = new StringComponent("Loaded: " + scriptManager.getLoadedScripts().size() + " scripts");
        statusText.bindProperty(UIElement.ForegroundProperty, GuiManager.foregroundColor);
        mainStack.addChild(statusText);

        setContent(mainStack);
    }

    private void onRefreshClicked() {
        scriptManager.reloadAllScripts();
    }

    private void onNewScriptClicked() {
        // Open a dialog to create new script
    }

    private void onOpenFolderClicked() {
        try {
            Path scriptsDir = Paths.get("scripts").toAbsolutePath();
            if (!Files.exists(scriptsDir)) {
                Files.createDirectories(scriptsDir);
            }
            java.awt.Desktop.getDesktop().open(scriptsDir.toFile());
        } catch (IOException e) {
            AobaClient.LOGGER.error("Failed to open scripts folder", e);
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
        StackPanelComponent nameRow = new StackPanelComponent();
        nameRow.setDirection(StackPanelComponent.StackType.Horizontal);
        StringComponent nameLabel = new StringComponent("Name: ");
        StringComponent nameValue = new StringComponent(entry.getName());
        nameValue.bindProperty(UIElement.ForegroundProperty, GuiManager.foregroundColor);
        nameRow.addChild(nameLabel);
        nameRow.addChild(nameValue);
        scriptDetailsPanel.addChild(nameRow);
        
        // Author
        StackPanelComponent authorRow = new StackPanelComponent();
        authorRow.setDirection(StackPanelComponent.StackType.Horizontal);
        StringComponent authorLabel = new StringComponent("Author: ");
        StringComponent authorValue = new StringComponent(entry.getAuthor());
        authorValue.bindProperty(UIElement.ForegroundProperty, GuiManager.foregroundColor);
        authorRow.addChild(authorLabel);
        authorRow.addChild(authorValue);
        scriptDetailsPanel.addChild(authorRow);
        
        // Version
        StackPanelComponent versionRow = new StackPanelComponent();
        versionRow.setDirection(StackPanelComponent.StackType.Horizontal);
        StringComponent versionLabel = new StringComponent("Version: ");
        StringComponent versionValue = new StringComponent(entry.getVersion());
        versionValue.bindProperty(UIElement.ForegroundProperty, GuiManager.foregroundColor);
        versionRow.addChild(versionLabel);
        versionRow.addChild(versionValue);
        scriptDetailsPanel.addChild(versionRow);
        
        // Description
        StackPanelComponent descRow = new StackPanelComponent();
        descRow.setDirection(StackPanelComponent.StackType.Horizontal);
        StringComponent descLabel = new StringComponent("Description: ");
        StringComponent descValue = new StringComponent(entry.getDescription());
        descValue.bindProperty(UIElement.ForegroundProperty, GuiManager.foregroundColor);
        descRow.addChild(descLabel);
        descRow.addChild(descValue);
        scriptDetailsPanel.addChild(descRow);
        
        // Path
        StackPanelComponent pathRow = new StackPanelComponent();
        pathRow.setDirection(StackPanelComponent.StackType.Horizontal);
        StringComponent pathLabel = new StringComponent("Path: ");
        StringComponent pathValue = new StringComponent(entry.getScriptPath().toString());
        pathValue.bindProperty(UIElement.ForegroundProperty, GuiManager.foregroundColor);
        pathRow.addChild(pathLabel);
        pathRow.addChild(pathValue);
        scriptDetailsPanel.addChild(pathRow);
        
        // Permissions
        scriptDetailsPanel.addChild(new SeparatorComponent());
        StringComponent permHeader = new StringComponent("Permissions:");
        permHeader.setProperty(UIElement.FontWeightProperty, FontManager.WEIGHT_BOLD);
        scriptDetailsPanel.addChild(permHeader);
        
        for (ScriptPermission perm : entry.getRequiredPermissions()) {
            StringComponent permText = new StringComponent("  - " + perm.getId());
            permText.bindProperty(UIElement.ForegroundProperty, 
                ScriptPermissionsManager.getInstance().hasPermission(entry.getScriptName(), perm) 
                    ? GuiManager.foregroundColor 
                    : GuiManager.foregroundAccentColor);
            scriptDetailsPanel.addChild(permText);
        }
        
        if (entry.getErrorMessage() != null && !entry.getErrorMessage().isEmpty()) {
            scriptDetailsPanel.addChild(new SeparatorComponent());
            StringComponent errorHeader = new StringComponent("Error:");
            errorHeader.setProperty(UIElement.FontWeightProperty, FontManager.WEIGHT_BOLD);
            scriptDetailsPanel.addChild(errorHeader);
            
            StringComponent errorText = new StringComponent(entry.getErrorMessage());
                        errorText.setProperty(UIElement.ForegroundProperty, Shader.solid(new Color(220, 40, 40)));
            scriptDetailsPanel.addChild(errorText);
        }
    }
}