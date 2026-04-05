package ru.liptsoft.demo.whisper.batch.util;

import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

@Component
public class ZipArchiveBuilder {
    public void build(Path sourceDirectory, Path zipFilePath) throws IOException {
        Files.createDirectories(zipFilePath.getParent());
        try (Stream<Path> stream = Files.walk(sourceDirectory);
             OutputStream outputStream = Files.newOutputStream(zipFilePath);
             ZipOutputStream zipOutputStream = new ZipOutputStream(outputStream, StandardCharsets.UTF_8)) {
            List<Path> files = stream
                    .filter(Files::isRegularFile)
                    .filter(path -> !path.equals(zipFilePath))
                    .sorted()
                    .toList();
            for (Path file : files) {
                String entryName = sourceDirectory.relativize(file).toString().replace('\\', '/');
                ZipEntry entry = new ZipEntry(entryName);
                zipOutputStream.putNextEntry(entry);
                Files.copy(file, zipOutputStream);
                zipOutputStream.closeEntry();
            }
        }
    }
}
