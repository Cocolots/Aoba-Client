package net.aoba.managers;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SettingsFileTest {
    @TempDir Path dir;

    private final SettingsFile profile = new SettingsFile();
    private final Properties live = new Properties();

    @Test
    void failedSwitchDoesNotApplyPartialXmlOrRedirectShutdownSave() throws IOException {
        Path good = dir.resolve("good.xml");
        Path broken = dir.resolve("broken.xml");
        live.setProperty("marker", "original");
        SettingsFile.write(good, live);
        profile.load(good, live::putAll);
        live.setProperty("marker", "edited");
        String truncated = Files.readString(good).replace("</properties>", "");
        Files.writeString(broken, truncated);

        assertThatThrownBy(() -> profile.load(broken, live::putAll)).isInstanceOf(IOException.class);
        assertThat(live.getProperty("marker")).isEqualTo("edited");
        profile.save(() -> live);

        assertThat(Files.readString(broken)).isEqualTo(truncated);
        assertThat(Files.readString(good)).contains("edited");
        profile.save(() -> live);
        assertThat(Files.readString(dir.resolve("good.xml.bak"))).contains("original");
    }

    @Test
    void missingSelectionDoesNotCreateAProfileOrReplaceTheFirstRunTarget() throws IOException {
        Path initial = dir.resolve("settings/default.xml");
        Path missing = dir.resolve("settings/missing.xml");
        profile.loadOrCreate(initial, live::putAll);
        assertThatThrownBy(() -> profile.load(missing, live::putAll)).isInstanceOf(IOException.class);
        profile.save(() -> live);

        assertThat(initial).isRegularFile();
        assertThat(missing).doesNotExist();
    }

    @Test
    void brokenStartupFileIsProtectedUntilAValidProfileLoads() throws IOException {
        Path initial = Files.writeString(dir.resolve("default.xml"), "damaged");
        assertThatThrownBy(() -> profile.loadOrCreate(initial, live::putAll)).isInstanceOf(IOException.class);
        profile.save(() -> live);
        assertThat(Files.readString(initial)).isEqualTo("damaged");

        Path good = dir.resolve("good.xml");
        SettingsFile.write(good, live);
        profile.load(good, live::putAll);
        live.setProperty("marker", "recovered");
        profile.save(() -> live);
        assertThat(Files.readString(good)).contains("recovered");
    }

    @Test
    void failedReloadProtectsTheCurrentFileAndPreviousBackup() throws IOException {
        Path file = dir.resolve("default.xml");
        profile.loadOrCreate(file, live::putAll);
        profile.save(() -> live);
        byte[] original = Files.readAllBytes(file);
        live.setProperty("marker", "second");
        profile.save(() -> live);
        Files.writeString(file, "damaged");

        assertThatThrownBy(() -> profile.load(file, live::putAll)).isInstanceOf(IOException.class);
        profile.save(() -> live);
        assertThatThrownBy(() -> SettingsFile.write(file, live)).isInstanceOf(IOException.class);
        assertThat(Files.readString(file)).isEqualTo("damaged");
        assertThat(Files.readAllBytes(dir.resolve("default.xml.bak"))).isEqualTo(original);
        try (var files = Files.list(dir)) {
            assertThat(files).containsExactlyInAnyOrder(file, dir.resolve("default.xml.bak"));
        }
    }

    @Test
    void failedWriteLeavesTheOriginalIntact() throws IOException {
        Path file = dir.resolve("globals.xml");
        SettingsFile.write(file, live);
        byte[] original = Files.readAllBytes(file);
        var failing = new Properties() {
            @Override
            public void storeToXML(OutputStream out, String comment) throws IOException {
                out.write(1);
                throw new IOException("Interrupted write");
            }
        };

        assertThatThrownBy(() -> SettingsFile.write(file, failing)).isInstanceOf(IOException.class);
        assertThat(Files.readAllBytes(file)).isEqualTo(original);
        try (var files = Files.list(dir)) {
            assertThat(files).containsExactly(file);
        }
    }

    @Test
    void failedBackupDoesNotReplaceTheCurrentFile() throws IOException {
        Path file = dir.resolve("default.xml");
        SettingsFile.write(file, live);
        byte[] original = Files.readAllBytes(file);
        Path blocked = Files.createDirectory(dir.resolve("default.xml.bak"));
        Files.writeString(blocked.resolve("marker"), "occupied");
        live.setProperty("marker", "edited");

        assertThatThrownBy(() -> SettingsFile.write(file, live)).isInstanceOf(IOException.class);
        assertThat(Files.readAllBytes(file)).isEqualTo(original);
        try (var files = Files.list(dir)) {
            assertThat(files).containsExactlyInAnyOrder(file, blocked);
        }
    }
}
