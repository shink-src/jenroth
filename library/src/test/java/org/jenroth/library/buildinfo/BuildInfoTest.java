package org.jenroth.library.buildinfo;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class BuildInfoTest {
    @Test
    void FilledInByTheBuild() {
        assertTrue(BuildInfo.gitRevision().matches("[0-9a-f]*"), BuildInfo.gitRevision());
        assertTrue(Instant.parse(BuildInfo.buildTime()).isBefore(Instant.now().plusSeconds(60)));
    }
}
