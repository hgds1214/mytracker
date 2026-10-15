package com.zeus.tec.ui.dpld.utils;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public class ZipUtils {

    private static final int BUFFER_SIZE = 8192;

    public static boolean zipDirectory(
            File sourceDir,
            File zipFile) {

        if (sourceDir == null
                || !sourceDir.exists()
                || !sourceDir.isDirectory()) {
            return false;
        }

        try (
                FileOutputStream fileOutputStream =
                        new FileOutputStream(zipFile);

                BufferedOutputStream bufferedOutputStream =
                        new BufferedOutputStream(fileOutputStream);

                ZipOutputStream zipOutputStream =
                        new ZipOutputStream(bufferedOutputStream)
        ) {

            zipFileRecursive(
                    sourceDir,
                    sourceDir.getName(),
                    zipOutputStream
            );

            return true;

        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    private static void zipFileRecursive(
            File source,
            String entryName,
            ZipOutputStream outputStream) throws Exception {

        if (source.isDirectory()) {

            File[] children = source.listFiles();

            if (children == null || children.length == 0) {

                ZipEntry entry = new ZipEntry(entryName + "/");
                outputStream.putNextEntry(entry);
                outputStream.closeEntry();

                return;
            }

            for (File child : children) {

                zipFileRecursive(
                        child,
                        entryName + "/" + child.getName(),
                        outputStream
                );
            }

            return;
        }

        ZipEntry entry = new ZipEntry(entryName);

        outputStream.putNextEntry(entry);

        try (
                FileInputStream fileInputStream =
                        new FileInputStream(source);

                BufferedInputStream inputStream =
                        new BufferedInputStream(fileInputStream)
        ) {

            byte[] buffer = new byte[BUFFER_SIZE];

            int length;

            while ((length = inputStream.read(buffer)) != -1) {
                outputStream.write(buffer, 0, length);
            }
        }

        outputStream.closeEntry();
    }
}
