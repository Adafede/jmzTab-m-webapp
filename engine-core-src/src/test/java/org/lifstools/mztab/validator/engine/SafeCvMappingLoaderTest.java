package org.lifstools.mztab.validator.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import info.psidev.cvmapping.CvMapping;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.xml.parsers.DocumentBuilderFactory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SafeCvMappingLoaderTest {

    /**
     * Every rule of the mapping bundled with this engine's jmzTab-m is read. The rules are counted with a plain XML
     * parse, so the test holds for both engine lines and for a changed bundled mapping (CatalogCopyTest guards the
     * mapping's content).
     */
    @Test
    void loadsTheBundledDefaultMapping() throws Exception {
        byte[] bundled;
        try (InputStream in = getClass().getResourceAsStream("/mappings/mzTab-M-mapping.xml")) {
            assertNotNull(in, "/mappings/mzTab-M-mapping.xml is missing from the engine's jmzTab-m");
            bundled = in.readAllBytes();
        }
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        int rules = factory.newDocumentBuilder().parse(new ByteArrayInputStream(bundled))
            .getElementsByTagNameNS("*", "CvMappingRule").getLength();
        assertTrue(rules > 0, "The bundled mapping has no CvMappingRule");
        CvMapping mapping = SafeCvMappingLoader.load(new ByteArrayInputStream(bundled));
        assertEquals(rules, mapping.getCvMappingRuleList().getCvMappingRule().size());
    }

    @Test
    void loadsAMappingFileFromDisk(@TempDir Path dir) throws IOException {
        Path file = Files.writeString(dir.resolve("mapping.xml"), MappingFixtures.MINIMAL_MAPPING);
        CvMapping mapping = SafeCvMappingLoader.load(file);
        assertEquals("test", mapping.getModelName());
    }

    @Test
    void rejectsAnyDoctypeDeclaration() {
        InvalidMappingFileException ex = assertThrows(InvalidMappingFileException.class,
            () -> SafeCvMappingLoader.load(stream(MappingFixtures.MAPPING_WITH_DOCTYPE)));
        assertTrue(ex.getMessage().contains("DOCTYPE"), ex.getMessage());
    }

    @Test
    void rejectsMalformedXml() {
        assertThrows(InvalidMappingFileException.class,
            () -> SafeCvMappingLoader.load(stream("<CvMapping><unclosed></CvMapping>")));
    }

    private static InputStream stream(String xml) {
        return new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8));
    }
}
