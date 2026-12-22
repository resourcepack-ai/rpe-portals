package ai.resourcepack.addons.portals.text;

import ai.resourcepack.common.text.MessagesAudit;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class WordsTest {

    @Test
    void theCodeAndMessagesYmlAgree() throws Exception {
        assertEquals(List.of(), MessagesAudit.of(Path.of("src/main/java"))
                .within("players").within("console").built("players.help-")
                .problems());
    }
}
