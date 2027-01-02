package org.kylebeep.legacyconnector.v1_20_1.migrate;

import java.util.Optional;

/** FML's {@code JarVersionLookupHandler}, which 1.21.1 no longer has. Names no game class: a mod may ask while its classes load. */
public final class JarVersion1201 {
    private JarVersion1201() {}

    public static Optional<String> getImplementationVersion(Class<?> clazz) {
        return Optional.ofNullable(clazz.getPackage().getImplementationVersion());
    }
}
