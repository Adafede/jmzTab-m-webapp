/*
 * Copyright 2026 LIFS Tools Consortium.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.lifstools.mztab.validator.webapp.validationprofile;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * The newest version of a catalog profile, read from its version files
 * ({@code validation-profiles/<id>/<x.y.z>.xml} on the classpath) rather than
 * from the index.
 * The mzTab-M 2.1 profile gets a new version with each changed jmzTab-m 2.1
 * snapshot (CatalogCopyTest of the 2.1 engine adds it), so tests of the real
 * catalog ask for its latest version here instead of naming it.
 */
public final class CatalogVersionFiles {

    private static final Pattern VERSION_FILE = Pattern.compile("^(\\d+)\\.(\\d+)\\.(\\d+)\\.xml$");

    private CatalogVersionFiles() {
    }

    /** The highest x.y.z of the profile's version files on the classpath. */
    public static String latestVersion(String id) {
        URL url = CatalogVersionFiles.class.getResource("/validation-profiles/" + id);
        if (url == null) {
            throw new IllegalStateException("validation-profiles/" + id + " is not on the classpath");
        }
        Path dir;
        try {
            dir = Path.of(url.toURI());
        } catch (URISyntaxException e) {
            throw new IllegalStateException(e);
        }
        try (Stream<Path> files = Files.list(dir)) {
            return files.map(f -> VERSION_FILE.matcher(f.getFileName().toString()))
                .filter(Matcher::matches)
                .max(Comparator.<Matcher>comparingInt(m -> Integer.parseInt(m.group(1)))
                    .thenComparingInt(m -> Integer.parseInt(m.group(2)))
                    .thenComparingInt(m -> Integer.parseInt(m.group(3))))
                .map(m -> m.group(1) + "." + m.group(2) + "." + m.group(3))
                .orElseThrow(() -> new IllegalStateException("No version file in " + dir));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
