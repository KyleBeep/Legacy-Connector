package org.kylebeep.legacyconnector.core;

/** The Java packages of the classes in a mod's file, as FML's containers own them. */
public final class OwnedPackages {
    private OwnedPackages() {}

    public static java.util.List<String> of(java.nio.file.Path source) throws java.io.IOException {
        var result = new java.util.ArrayList<String>();
        if (java.nio.file.Files.isDirectory(source)) {
            try (var files = java.nio.file.Files.walk(source)) {
                files.filter(java.nio.file.Files::isRegularFile).forEach(path ->
                        addPackage(result, source.relativize(path).toString().replace(java.io.File.separatorChar, '/')));
            }
        } else {
            try (var jar = new java.util.zip.ZipFile(source.toFile())) {
                var entries = jar.entries();
                while (entries.hasMoreElements()) addPackage(result, entries.nextElement().getName());
            }
        }
        return result;
    }

    public static void addPackage(java.util.Collection<String> packages, String path) {
        int slash = path.lastIndexOf('/');
        if (slash > 0 && path.endsWith(".class") && !path.startsWith("META-INF/")) {
            packages.add(path.substring(0, slash).replace('/', '.'));
        }
    }
}
