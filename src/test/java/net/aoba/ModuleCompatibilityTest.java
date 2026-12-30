package net.aoba;

import net.aoba.managers.ModuleManager;
import net.aoba.module.Module;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashSet;

import static org.assertj.core.api.Assertions.assertThat;

class ModuleCompatibilityTest {
    @Test
    void allBuiltInModulesAreRegisteredAndResolveTheirSignatures() throws Exception {
        var registered = Arrays.stream(ModuleManager.class.getDeclaredFields())
                .map(Field::getType)
                .filter(Module.class::isAssignableFrom)
                .toList();

        var root = Path.of(ModuleManager.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        var modules = new HashSet<Class<?>>();
        try (var files = Files.walk(root.resolve("net/aoba/module/modules"))) {
            for (var file : files.filter(p -> p.toString().endsWith(".class")).toList()) {
                var name = root.relativize(file).toString().replace(java.io.File.separatorChar, '.');
                var type = Class.forName(name.substring(0, name.length() - 6), false, Module.class.getClassLoader());
                type.getDeclaredMethods();
                type.getDeclaredFields();
                if (Module.class.isAssignableFrom(type) && !Modifier.isAbstract(type.getModifiers())) {
                    type.getConstructor();
                    modules.add(type);
                }
            }
        }
        assertThat(modules).isNotEmpty();
        assertThat(registered).doesNotHaveDuplicates().containsExactlyInAnyOrderElementsOf(modules);
    }
}
