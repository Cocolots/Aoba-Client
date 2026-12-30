package net.aoba.managers;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Properties;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Tracks the file that can safely receive the next automatic save. */
final class SettingsFile {
	private Path target;

	void loadOrCreate(Path initial, Consumer<Properties> apply) throws IOException {
		if (target == null && Files.notExists(initial)) {
			// First run. An explicitly selected profile must already exist.
			target = initial;
			return;
		}
		load(target == null ? initial : target, apply);
	}

	void load(Path file, Consumer<Properties> apply) throws IOException {
		// A failed reload must not overwrite the unreadable file on shutdown.
		if (file.equals(target))
			target = null;

		Properties data = read(file);

		// Only a complete XML document may change live settings. If applying
		// settings fails partway through, neither profile is safe to overwrite.
		target = null;
		apply.accept(data);
		target = file;
	}

	private static Properties read(Path file) throws IOException {
		Properties data = new Properties();
		try (var input = Files.newInputStream(file)) {
			data.loadFromXML(input);
		}
		return data;
	}

	void save(Supplier<Properties> snapshot) throws IOException {
		if (target != null)
			write(target, snapshot.get());
	}

	static void write(Path file, Properties data) throws IOException {
		Path folder = Files.createDirectories(file.getParent());
		Path staged = Files.createTempFile(folder, "settings-", ".tmp");
		try {
			try (var output = Files.newOutputStream(staged)) {
				data.storeToXML(output, null);
			}
			if (Files.notExists(file)) {
				Files.move(staged, file);
				return;
			}

			if (!Files.isRegularFile(file))
				throw new IOException("Not a settings file: " + file);
			// An unchanged shutdown save should not rotate away a useful backup.
			if (read(file).equals(data))
				return;
			backup(file);
			replace(staged, file);
		} finally {
			Files.deleteIfExists(staged);
		}
	}

	private static void backup(Path file) throws IOException {
		Path backup = Files.createTempFile(file.getParent(), "backup-", ".tmp");
		try {
			Files.copy(file, backup, StandardCopyOption.REPLACE_EXISTING);
			replace(backup, file.resolveSibling(file.getFileName() + ".bak"));
		} finally {
			Files.deleteIfExists(backup);
		}
	}

	private static void replace(Path source, Path destination) throws IOException {
		try {
			Files.move(source, destination, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
		} catch (AtomicMoveNotSupportedException e) {
			Files.move(source, destination, StandardCopyOption.REPLACE_EXISTING);
		}
	}
}
