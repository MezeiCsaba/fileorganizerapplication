package service;

import com.drew.imaging.ImageMetadataReader;
import com.drew.metadata.Metadata;
import com.drew.metadata.exif.ExifSubIFDDirectory;
import org.apache.commons.io.FilenameUtils;

import java.io.File;
import java.io.IOException;
import java.nio.file.*;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class FileOrganizerService {

    private final Consumer<String> logger;
    private static final Set<String> DEFAULT_EXTS = Set.of(
            "jpg", "jpeg", "png", "mp4", "mov", "avi", "ts", "mkv", "heic", "3gp");

    public FileOrganizerService(Consumer<String> logger) {
        this.logger = logger;
    }

    public void copyFiles(File sourceDir, File targetDir) {
        if (sourceDir == null || !sourceDir.isDirectory()) {
            logger.accept("⚠ A forrás mappa nem létezik vagy nem mappa: " + sourceDir);
            return;
        }
        if (targetDir == null) {
            logger.accept("⚠ A célmappa nincs megadva.");
            return;
        }

        Instant start = Instant.now();
        int total = 0;
        int copied = 0;
        int skipped = 0;
        int errors = 0;

        try (Stream<Path> walk = Files.walk(sourceDir.toPath())) {
            List<Path> files = walk
                    .filter(Files::isRegularFile)
                    .filter(p -> {
                        String ext = FilenameUtils.getExtension(p.getFileName().toString()).toLowerCase();
                        return DEFAULT_EXTS.contains(ext);
                    })
                    .collect(Collectors.toList());

            total = files.size();
            logger.accept("Összes fájl: " + total);

            for (int i = 0; i < total; i++) {
                Path p = files.get(i);
                try {
                    File f = p.toFile();

                    LocalDateTime dt = detectCreationDate(f);
                    if (dt == null) {
                        Instant iTime = Files.getLastModifiedTime(p).toInstant();
                        dt = LocalDateTime.ofInstant(iTime, ZoneId.systemDefault());
                    }

                    String year = dt.format(DateTimeFormatter.ofPattern("yyyy"));
                    String month = dt.format(DateTimeFormatter.ofPattern("MM"));

                    Path destDir = targetDir.toPath().resolve(Paths.get(year, month));
                    Files.createDirectories(destDir);

                    Path destFile = destDir.resolve(p.getFileName());

                    if (Files.exists(destFile)) {
                        skipped++;
                        continue;
                    }

                    Files.copy(p, destFile);
                    copied++;

                } catch (Exception ex) {
                    errors++;
                }

                int percent = (int) (((i + 1) * 100.0) / total);
                if ((i % 5 == 0) || i == total - 1) { // kb. 5 fájlonként frissít
                    logger.accept("PROGRESS:" + percent + "," + (i + 1) + "," + total);
                }
            }

        } catch (IOException e) {
            logger.accept("❌ Hiba a bejárás közben: " + e.getMessage());
        }

        Instant end = Instant.now();
        long seconds = Duration.between(start, end).toSeconds();

        String summary = String.format("""
                ✅ Másolás befejezve.
                ---------------------------
                Összes fájl:      %d
                Másolva:          %d
                Kihagyva:         %d
                Hibás:            %d
                Időtartam:        %d másodperc
                """, total, copied, skipped, errors, seconds);

        logger.accept("PROGRESS:100," + total + "," + total);
        logger.accept(summary);
    }

    private LocalDateTime detectCreationDate(File file) {
        try {
            Metadata metadata = ImageMetadataReader.readMetadata(file);
            ExifSubIFDDirectory exif = metadata.getFirstDirectoryOfType(ExifSubIFDDirectory.class);
            if (exif != null) {
                Date d = exif.getDateOriginal();
                if (d != null)
                    return LocalDateTime.ofInstant(d.toInstant(), ZoneId.systemDefault());
            }
        } catch (Exception ignored) {
        }
        return null;
    }
}
