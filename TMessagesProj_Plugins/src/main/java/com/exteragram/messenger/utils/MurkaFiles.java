/*
 * This is the source code of MurkaGram for Android.
 * It is licensed under GNU GPL v. 2 or later.
 */

package com.exteragram.messenger.utils;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InterruptedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.Set;
import java.util.zip.CRC32;
import java.util.zip.ZipEntry;
import java.util.zip.ZipException;
import java.util.zip.ZipFile;

/**
 * Files and ZIP archives for the plugin engine, only with what Android has (java.nio.file needs Android 8, as plugins do).
 */
public final class MurkaFiles {

    private static final int BUFFER = 64 * 1024;

    private MurkaFiles() {
    }

    public interface Cancellation {
        boolean isCancelled();
    }

    /** What an archive may contain at most. The real unpacked bytes are counted, not the sizes the archive claims. */
    public static final class ZipLimits {
        final long maxEntries;
        final long maxTotalSize;
        final long maxFileSize;
        final long maxRatio;

        public ZipLimits(long maxEntries, long maxTotalSize, long maxFileSize, long maxRatio) {
            this.maxEntries = maxEntries;
            this.maxTotalSize = maxTotalSize;
            this.maxFileSize = maxFileSize;
            this.maxRatio = maxRatio;
        }
    }

    public static File createDirectory(File dir) throws IOException {
        Files.createDirectories(dir.toPath());
        return dir;
    }

    public static void deleteFile(File file) throws IOException {
        Files.deleteIfExists(file.toPath());
    }

    /** Symbolic links are deleted themselves, what they point to is not touched. */
    public static void deleteRecursively(File file) throws IOException {
        final Path root = file.toPath();
        if (!Files.exists(root, LinkOption.NOFOLLOW_LINKS)) {
            return;
        }
        Files.walkFileTree(root, new SimpleFileVisitor<Path>() {
            @Override
            public FileVisitResult visitFile(Path path, BasicFileAttributes attrs) throws IOException {
                Files.delete(path);
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult postVisitDirectory(Path path, IOException e) throws IOException {
                if (e != null) {
                    throw e;
                }
                Files.delete(path);
                return FileVisitResult.CONTINUE;
            }
        });
    }

    /** Leaves an empty directory, creates it if there is none. */
    public static void cleanDirectory(File dir) throws IOException {
        createDirectory(dir);
        final File[] children = dir.listFiles();
        if (children == null) {
            throw new IOException("Cannot list " + dir);
        }
        for (File child : children) {
            deleteRecursively(child);
        }
    }

    public static void copy(File from, File to) throws IOException {
        try (InputStream in = new FileInputStream(from)) {
            writeAtomic(to, in);
        }
    }

    /** Moves a file or a directory inside one storage. If it fails, the old target stays. */
    public static void move(File from, File to, boolean replace) throws IOException {
        final Path source = from.toPath();
        final Path target = to.toPath();
        if (!Files.exists(source, LinkOption.NOFOLLOW_LINKS)) {
            throw new IOException("Nothing to move: " + from);
        }
        createParent(to);
        if (!Files.exists(target, LinkOption.NOFOLLOW_LINKS)) {
            Files.move(source, target);
            return;
        }
        if (!replace) {
            throw new FileAlreadyExistsException(to.getPath());
        }
        final File old = new File(to.getAbsoluteFile().getParentFile(), to.getName() + ".old");
        deleteRecursively(old);
        Files.move(target, old.toPath());
        try {
            Files.move(source, target);
        } catch (IOException | RuntimeException e) {
            Files.move(old.toPath(), target);
            throw e;
        }
        deleteRecursively(old);
    }

    public static String readText(File file, long maxBytes) throws IOException {
        try (InputStream in = new FileInputStream(file)) {
            final ByteArrayOutputStream out = new ByteArrayOutputStream();
            final byte[] buffer = new byte[8 * 1024];
            int read;
            while ((read = in.read(buffer)) != -1) {
                if (out.size() + (long) read > maxBytes) {
                    throw new IOException(file.getName() + " is larger than " + maxBytes + " bytes");
                }
                out.write(buffer, 0, read);
            }
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        }
    }

    public static void writeText(File file, String text) throws IOException {
        writeAtomic(file, new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8)));
    }

    /** The file gets either the whole new content or keeps the old one. Does not close the stream. */
    public static void writeAtomic(File file, InputStream in) throws IOException {
        createParent(file);
        final File temp = File.createTempFile("murka", ".tmp", file.getAbsoluteFile().getParentFile());
        try {
            try (FileOutputStream out = new FileOutputStream(temp)) {
                final byte[] buffer = new byte[BUFFER];
                int read;
                while ((read = in.read(buffer)) != -1) {
                    out.write(buffer, 0, read);
                }
                out.getFD().sync();
            }
            Files.move(temp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } finally {
            Files.deleteIfExists(temp.toPath());
        }
    }

    public static void touch(File file) throws IOException {
        createParent(file);
        if (!file.createNewFile() && !file.setLastModified(System.currentTimeMillis())) {
            throw new IOException("Cannot touch " + file);
        }
    }

    /**
     * Unpacks into a new directory: an old one is deleted, after an error nothing is left.
     * Links are never created, a link from the archive becomes a plain file with its text.
     */
    public static void extractZip(File archive, File targetDir, ZipLimits limits, Cancellation cancellation) throws IOException {
        deleteRecursively(targetDir);
        boolean done = false;
        try (ZipFile zip = new ZipFile(archive)) {
            checkZip(zip, limits);
            createDirectory(targetDir);
            final Path root = targetDir.toPath().toAbsolutePath().normalize();
            final byte[] buffer = new byte[BUFFER];
            long total = 0;
            final Enumeration<? extends ZipEntry> entries = zip.entries();
            while (entries.hasMoreElements()) {
                checkCancelled(cancellation);
                final ZipEntry entry = entries.nextElement();
                final Path path = root.resolve(entry.getName()).normalize();
                if (path.equals(root) || !path.startsWith(root)) {
                    throw new ZipException("Unsafe path in the archive: " + entry.getName());
                }
                if (entry.isDirectory()) {
                    Files.createDirectories(path);
                    continue;
                }
                Files.createDirectories(path.getParent());
                total += extractEntry(zip, entry, path.toFile(), limits, limits.maxTotalSize - total, buffer, cancellation);
            }
            done = true;
        } finally {
            if (!done) {
                deleteRecursively(targetDir);
            }
        }
    }

    private static long extractEntry(ZipFile zip, ZipEntry entry, File file, ZipLimits limits, long totalLeft, byte[] buffer, Cancellation cancellation) throws IOException {
        final long maxByRatio = Math.max(entry.getCompressedSize(), 1) * limits.maxRatio;
        final CRC32 crc = new CRC32();
        long size = 0;
        final InputStream in = zip.getInputStream(entry);
        if (in == null) {
            throw new ZipException("Cannot read " + entry.getName());
        }
        try (InputStream input = in; FileOutputStream out = new FileOutputStream(file)) {
            int read;
            while ((read = input.read(buffer)) != -1) {
                checkCancelled(cancellation);
                size += read;
                if (size > limits.maxFileSize || size > totalLeft || size > maxByRatio) {
                    throw new ZipException("The archive unpacks to too much data: " + entry.getName());
                }
                crc.update(buffer, 0, read);
                out.write(buffer, 0, read);
            }
        }
        if (entry.getSize() != -1 && entry.getSize() != size || entry.getCrc() != -1 && entry.getCrc() != crc.getValue()) {
            throw new ZipException("Damaged file in the archive: " + entry.getName());
        }
        return size;
    }

    /** Refuses a bad archive before anything is written. */
    private static void checkZip(ZipFile zip, ZipLimits limits) throws IOException {
        if (zip.size() > limits.maxEntries) {
            throw new ZipException("Too many files in the archive: " + zip.size());
        }
        final Set<String> names = new HashSet<>();
        long total = 0;
        final Enumeration<? extends ZipEntry> entries = zip.entries();
        while (entries.hasMoreElements()) {
            final ZipEntry entry = entries.nextElement();
            final String name = entry.getName();
            if (!isSafeName(name)) {
                throw new ZipException("Unsafe path in the archive: " + name);
            }
            if (!names.add(entry.isDirectory() ? name.substring(0, name.length() - 1) : name)) {
                throw new ZipException("The same path twice in the archive: " + name);
            }
            final long size = Math.max(entry.getSize(), 0);
            total += size;
            if (size > limits.maxFileSize || total > limits.maxTotalSize) {
                throw new ZipException("The archive unpacks to too much data: " + name);
            }
        }
    }

    private static boolean isSafeName(String name) {
        if (name.isEmpty() || name.indexOf('\\') >= 0 || name.indexOf('\0') >= 0 || name.matches("[A-Za-z]:.*")) {
            return false;
        }
        final String path = name.endsWith("/") ? name.substring(0, name.length() - 1) : name;
        for (String part : path.split("/", -1)) {
            if (part.isEmpty() || part.equals(".") || part.equals("..")) {
                return false;
            }
        }
        return true;
    }

    private static void checkCancelled(Cancellation cancellation) throws IOException {
        if (cancellation != null && cancellation.isCancelled()) {
            throw new InterruptedIOException("Cancelled");
        }
    }

    private static void createParent(File file) throws IOException {
        final File parent = file.getAbsoluteFile().getParentFile();
        if (parent != null) {
            createDirectory(parent);
        }
    }
}
