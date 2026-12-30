/*
 * Aoba Hacked Client
 * Copyright (C) 2019-2024 coltonk9043
 *
 * Licensed under the GNU General Public License, Version 3 or later.
 * See <http://www.gnu.org/licenses/>.
 */

package net.aoba.managers;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.*;
import java.util.stream.Collectors;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.InputConstants.Key;
import com.mojang.logging.LogUtils;

import net.aoba.gui.colors.Color;
import net.aoba.gui.types.Rectangle;
import net.aoba.rendering.shaders.Shader;
import net.aoba.settings.Setting;
import net.aoba.settings.types.*;
import net.aoba.utils.input.Keybind;
import net.aoba.utils.types.Range;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;

public class SettingManager {
	private static final Minecraft MC = Minecraft.getInstance();

	private static final SettingsFile globals = new SettingsFile();
	private static final SettingsFile profile = new SettingsFile();

	private final static HashSet<Setting<?>> globalSettings = new HashSet<>();
	private final static HashSet<Setting<?>> settings = new HashSet<>();
	public final static List<String> configNames = new ArrayList<String>();

	public SettingManager() {
		refreshSettingFiles();
	}

	/**
	 * Registers a setting that is a part of a settings profile.
	 * 
	 * @param setting Setting to add to the settings list.
	 */
	public static void registerSetting(Setting<?> setting) {
		settings.add(setting);
	}

	/**
	 * Registers a global setting that will not change regardless of settings
	 * profile.
	 * 
	 * @param setting Setting to add to global settings list.
	 */
	public static void registerGlobalSetting(Setting<?> setting) {
		globalSettings.add(setting);
	}

	private static Path settingsDirectory() {
		return MC.gameDirectory.toPath().resolve("aoba").resolve("settings");
	}

	public static void setCurrentConfig(String name) {
		loadProfile(name);
	}

	/** Returns false if the selected profile could not be loaded. */
	public static boolean loadProfile(String name) {
		if (!configNames.contains(name))
			return false;

		try {
			profile.load(settingsDirectory().resolve(name + ".xml"), data -> deserializeSettings(data, settings));
			return true;
		} catch (IOException | RuntimeException e) {
			LogUtils.getLogger().error("Could not load profile {}", name, e);
			return false;
		}
	}

	/**
	 * Rescans the %appdata%\.minecraft\aoba\settings directory for settings XML
	 * files.
	 */
	public static void refreshSettingFiles() {
		File settingsFolder = settingsDirectory().toFile();
		configNames.clear();

		if (settingsFolder.exists() && settingsFolder.isDirectory()) {
			LogUtils.getLogger().info("Found Settings Directory: " + settingsFolder.getAbsolutePath());
			File[] files = settingsFolder.listFiles((dir, name) -> name.endsWith(".xml"));

			if (files != null) {
				for (File file : files) {
					String name = file.getName().substring(0, file.getName().length() - 4);
					if (file.isFile() && !name.equalsIgnoreCase("globals"))
						configNames.add(name);
				}
			}
		}
	}

	/** Saves only the files that loaded successfully or were absent on first run. */
	public static void saveSettings() throws IOException {
		// A failure in either file must not prevent the other shutdown saves.
		try {
			globals.save(() -> serializeSettings(globalSettings));
		} catch (IOException | RuntimeException e) {
			LogUtils.getLogger().error("Could not save global settings", e);
		}
		try {
			profile.save(() -> serializeSettings(settings));
		} catch (IOException | RuntimeException e) {
			LogUtils.getLogger().error("Could not save profile settings", e);
		}
	}

	/** Saves a copy without switching the active profile. */
	public static void saveCopy(String fileName) throws IOException {
		if (fileName.equalsIgnoreCase("default") || fileName.equalsIgnoreCase("globals"))
			throw new IOException("Reserved profile name: " + fileName);

		Path folder = settingsDirectory();
		Path file = folder.resolve(fileName + ".xml");
		if (!folder.equals(file.getParent()))
			throw new IOException("Expected a profile name without a directory");
		SettingsFile.write(file, serializeSettings(settings));
	}

	private static Properties serializeSettings(HashSet<Setting<?>> settings) {
		Properties properties = new Properties();
		for (Setting<?> setting : settings) {
			try {
				switch (setting.type) {
				case FLOAT, INTEGER, BOOLEAN, STRING -> {
					properties.setProperty(setting.ID, String.valueOf(setting.getValue()));
				}
				case FONT -> {
					FontSetting fontSetting = (FontSetting) setting;
					properties.setProperty(setting.ID, fontSetting.getFontName());
				}
				case KEYBIND -> {
					KeybindSetting keybindSetting = (KeybindSetting)setting;
					Keybind key = keybindSetting.getValue();
					properties.setProperty(setting.ID, String.valueOf(key.getKeyCode() + "," + key.getIsMomentary()));
				}
				case RECTANGLE -> {
					Rectangle rect = (Rectangle) setting.getValue();
					properties.setProperty(setting.ID,
							rect.x() + "," + rect.y() + "," + rect.width() + "," + rect.height());
				}
				case COLOR -> {
					Color c = (Color) setting.getValue();
					properties.setProperty(setting.ID, c.getColorAsHex());
				}
				case SHADER -> {
					ShaderSetting sSetting = (ShaderSetting) setting;
					StringBuilder s = new StringBuilder();
					s.append(sSetting.getShaderId());
					Shader shader = sSetting.getValue();
					if (shader != null && shader.uniformValues().length > 0) {
						for (float v : shader.uniformValues())
							s.append(",").append(v);
					}
					properties.setProperty(setting.ID, s.toString());
				}
				case BLOCKS -> {
					@SuppressWarnings("unchecked")
					HashSet<Block> s = (HashSet<Block>) setting.getValue();
					StringBuilder result = new StringBuilder();

					int iteration = 0;
					for (Block block : s) {
						Identifier id = BuiltInRegistries.BLOCK.getKey(block);
						result.append(id.getNamespace()).append(":").append(id.getPath());
						if (iteration != s.size() - 1) {
							result.append(",");
						}
						iteration++;
					}

					properties.setProperty(setting.ID, result.toString());
				}
				case ENTITIES -> {
					@SuppressWarnings("unchecked")
					Set<EntityType<?>> s = (Set<EntityType<?>>) setting.getValue();
					StringBuilder result = new StringBuilder();

					int iteration = 0;
					for (EntityType<?> entityType : s) {
						Identifier id = BuiltInRegistries.ENTITY_TYPE.getKey(entityType);
						result.append(id.getNamespace()).append(":").append(id.getPath());
						if (iteration != s.size() - 1) {
							result.append(",");
						}
						iteration++;
					}

					properties.setProperty(setting.ID, result.toString());
				}
				case ENUM -> {
					properties.setProperty(setting.ID, ((Enum<?>) setting.getValue()).name());
				}
				case VEC3D -> {
					Vec3 vec = (Vec3) setting.getValue();
					properties.setProperty(setting.ID, vec.x + "," + vec.y + "," + vec.z);
				}
				case RANGE -> {
					Range range = (Range) setting.getValue();
					properties.setProperty(setting.ID, range.min() + "," + range.max());
				}
				case HOTBAR -> {
					@SuppressWarnings("unchecked")
					List<Boolean> s = (List<Boolean>) setting.getValue();
					StringBuilder result = new StringBuilder();

					int iteration = 0;
					for (Boolean value : s) {
						result.append(value.toString());
						if (iteration != s.size() - 1) {
							result.append(",");
						}
						iteration++;
					}

					properties.setProperty(setting.ID, result.toString());
				}
				default -> throw new IllegalArgumentException("Unexpected value: " + setting.type);
				}
			} catch (Exception e) {
				throw new IllegalStateException("Could not save setting " + setting.ID, e);
			}
		}
		return properties;
	}

	public static void loadGlobalSettings() {
		try {
			globals.loadOrCreate(settingsDirectory().resolve("globals.xml"), data -> deserializeSettings(data, globalSettings));
		} catch (IOException | RuntimeException e) {
			LogUtils.getLogger().error("Could not load global settings", e);
		}
	}

	public static void loadSettings() {
		try {
			profile.loadOrCreate(settingsDirectory().resolve("default.xml"), data -> deserializeSettings(data, settings));
		} catch (IOException | RuntimeException e) {
			LogUtils.getLogger().error("Could not load profile settings", e);
		}
	}

	private static void deserializeSettings(Properties config, HashSet<Setting<?>> settings) {
		for (Setting setting : settings) {
			try {
				String value = config.getProperty(setting.ID, null);
				if (value == null)
					continue;

				switch (setting.type) {
					case FLOAT -> {
						FloatSetting floatSetting = (FloatSetting) setting;
						floatSetting.setValue(Float.parseFloat(value));
					}
					case INTEGER -> {
						IntegerSetting intSetting = (IntegerSetting) setting;
						intSetting.setValue(Integer.parseInt(value));
					}
					case BOOLEAN -> {
						setting.setValue(Boolean.parseBoolean(value));
					}
					case STRING -> {
						setting.setValue(value);
					}
					case FONT -> {
						FontSetting fontSetting = (FontSetting) setting;
						fontSetting.setFontName(value);
					}
					case KEYBIND -> {
						KeybindSetting keybindSetting = (KeybindSetting) setting;
						String[] keybindValue = value.split(",");
						int keyCode = Integer.parseInt(keybindValue[0]);
						boolean momentary = false;
						if(keybindValue.length > 1)
							momentary = Boolean.parseBoolean(keybindValue[1]);
						
						Key key = InputConstants.Type.KEYBOARD.getOrCreate(keyCode);
						keybindSetting.setValue(new Keybind(key, momentary));
					}
					case RECTANGLE -> {
						String[] dimensions = value.split(",");
						if (dimensions.length == 4) {
							float x = dimensions[0].equals("null") ? 0f : Float.parseFloat(dimensions[0]);
							float y = dimensions[1].equals("null") ? 0f : Float.parseFloat(dimensions[1]);
							float width = dimensions[2].equals("null") ? 0f : Float.parseFloat(dimensions[2]);
							float height = dimensions[3].equals("null") ? 0f : Float.parseFloat(dimensions[3]);

							setting.setValue(new Rectangle(x, y, width, height));
						}
					}
					case COLOR -> {
						String hex = value.replace("#", "");
						Color c = Color.convertHextoRGB(hex);
						setting.setValue(c);
					}
					case SHADER -> {
						String[] splits = value.split(",");
						ShaderSetting sSetting = (ShaderSetting) setting;
						if (splits.length >= 1) {
							sSetting.setShaderId(splits[0]);
							Shader shader = sSetting.getValue();
							if (shader != null && splits.length > 1) {
								float[] vals = shader.uniformValues();
								for (int idx = 0; idx < Math.min(splits.length - 1, vals.length); idx++) {
									try {
										vals[idx] = Float.parseFloat(splits[idx + 1]);
									} catch (NumberFormatException ignored) {}
								}
							}
						}
					}
					case BLOCKS -> {
						String[] ids = value.split(",");
						HashSet<Block> result = new HashSet<Block>();
						for (String str : ids) {
							Identifier i = Identifier.parse(str);
							result.add(BuiltInRegistries.BLOCK.getValue(i));
						}
						setting.setValue(result);
					}
					case ENTITIES -> {
						String[] ids = value.split(",");
						HashSet<EntityType<?>> result = new HashSet<EntityType<?>>();
						for (String str : ids) {
							if (str.isEmpty())
								continue;
							Identifier i = Identifier.parse(str);
							result.add(BuiltInRegistries.ENTITY_TYPE.getValue(i));
						}
						setting.setValue(result);
					}
					case INDEXEDSTRINGLIST, STRINGLIST ->
							throw new UnsupportedOperationException("Unimplemented case: " + setting.type);
					case ENUM -> {
						Enum<?> enumValue = Enum.valueOf((((Enum<?>) setting.getValue()).getDeclaringClass()),
								value);
						setting.setValue(enumValue);
					}
					case VEC3D -> {
						String[] components = value.split(",");
						if (components.length == 3) {
							float x = Float.parseFloat(components[0]);
							float y = Float.parseFloat(components[1]);
							float z = Float.parseFloat(components[2]);
							setting.setValue(new Vec3(x, y, z));
						}
					}
					case RANGE -> {
						String[] components = value.split(",");
						if (components.length == 2) {
							float lo = Float.parseFloat(components[0]);
							float hi = Float.parseFloat(components[1]);
							setting.setValue(new Range(lo, hi));
						}
					}
					case HOTBAR -> {
						List<Boolean> result = Arrays.stream(value.split(","))
								.map(String::trim)
								.map(Boolean::parseBoolean)
								.collect(Collectors.toList());
						setting.setValue(result);
					}
					default -> throw new IllegalArgumentException("Unexpected value: " + setting.type);
				}
			} catch (Exception e) {
				LogUtils.getLogger().error(e.getMessage());
			}
		}
	}
}
