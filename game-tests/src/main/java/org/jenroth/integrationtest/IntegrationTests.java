package org.jenroth.integrationtest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.jenroth.testing.extensions.ExpectExtensions.expectContains;

import org.junit.jupiter.api.Test;
import org.jenroth.utility.memory.Blob;
import org.jenroth.utility.streams.FileOutputStream;
import org.jenroth.utility.system.Fs;
import org.jenroth.utility.system.OePath;
import org.jenroth.utility.system.ProcessResult;

final class IntegrationTests extends IntegrationTest {
    private static final String configName = "jenroth.ini";

    @Test
    void issue1167a() {
        // Startup looked for jenroth.ini in the wrong place, a first start has to create it in the user folder.
        ProcessResult result = runJenroth("--headless", "--exit-after-start", "--user-path", userPath().str());
        assertEquals(0, result.exitCode(), result.stdErr());
        assertTrue(Fs.exists(userPath().resolve(configName)), result.stdErr());
    }

    @Test
    void issue1167b() {
        // The game ignored jenroth.ini on startup, ran with the defaults and wrote them over the file on exit.
        OePath configPath = userPath().resolve(configName);
        try (FileOutputStream stream = new FileOutputStream(configPath)) {
            stream.write("[gameplay]\nparty_walk_speed = 400\n");
        }

        ProcessResult result = runJenroth("--headless", "--exit-after-start", "--user-path", userPath().str());
        assertEquals(0, result.exitCode(), result.stdErr());
        expectContains(Blob.fromFile(configPath).str(), "party_walk_speed = 400");
    }
}
