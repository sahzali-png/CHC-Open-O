package ca.openosp.openo.managers;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermission;
import java.util.EnumSet;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Checks the private option file that hands database credentials to mysqldump
 * instead of putting the password on the command line.
 *
 * @since 2026-12-25
 */
@DisplayName("AuditLogManager mysqldump credentials file")
@Tag("unit")
@Tag("fast")
@Tag("security")
@Tag("manager")
class AuditLogManagerCredentialsFileTest {

    @Test
    @DisplayName("should write a quoted client section that only the owner can read")
    void shouldWriteOwnerOnlyOptionFile_whenCredentialsGiven() throws Exception {
        Path file = AuditLogManager.writeMysqlCredentialsFile("openo", "pa\"ss\\word");
        try {
            String content = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);

            assertThat(content).isEqualTo("[client]\nuser=\"openo\"\npassword=\"pa\\\"ss\\\\word\"\n");
            if (FileSystems.getDefault().supportedFileAttributeViews().contains("posix")) {
                assertThat(Files.getPosixFilePermissions(file))
                        .isEqualTo(EnumSet.of(PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_WRITE));
            }
        } finally {
            Files.deleteIfExists(file);
        }
    }
}
