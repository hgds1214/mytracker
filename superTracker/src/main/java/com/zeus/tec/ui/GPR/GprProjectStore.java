package com.zeus.tec.ui.GPR;

import org.json.JSONObject;
import java.io.*;
import java.util.*;
import java.util.zip.*;

/** 文件扫描/打包/删除均须在工作线程执行。只操作根目录下的一级项目文件夹。 */
public final class GprProjectStore {
    public static final class Project {
        public File folder;
        public String name, location = "", operator = "", note = "";
        public long bytes, modified;
        public int boreholes;
        public final List<File> dztFiles = new ArrayList<>();
    }
    private final File root;
    public GprProjectStore(File root) throws IOException { this.root = root.getCanonicalFile(); }
    public File root() { return root; }

    public List<Project> scan() throws Exception {
        if (!root.exists() && !root.mkdirs()) throw new IOException("无法创建数据目录");
        List<Project> result = new ArrayList<>();
        for (File folder : children(root)) {
            checkInterrupted();
            if (folder.getName().startsWith(".") || !folder.isDirectory() || isLink(folder)) continue;
            checkProject(folder);
            Project p = new Project();
            p.folder = folder;
            p.name = folder.getName();
            p.modified = folder.lastModified();
            walk(p, folder);
            Set<String> holes = new HashSet<>();
            for (File dzt : p.dztFiles) {
                String relative = relative(folder, dzt);
                int slash = relative.indexOf('/');
                if (slash > 0) holes.add(relative.substring(0, slash));
            }
            p.boreholes = holes.size();
            Collections.sort(p.dztFiles, (a, b) -> relativeUnchecked(folder, a)
                    .compareToIgnoreCase(relativeUnchecked(folder, b)));
            File metadata = new File(folder, "projectInfo.json");
            if (!metadata.isFile()) metadata = new File(folder, "info.json");
            if (metadata.isFile() && !isLink(metadata)) {
                try {
                    JSONObject j = new JSONObject(readSmallUtf8(metadata));
                    p.name = text(j, "projectName", p.name);
                    p.location = text(j, "location", "");
                    p.operator = text(j, "operator", "");
                    p.note = text(j, "remark", "");
                } catch (Exception e) { p.note = "项目信息读取失败，已使用文件夹信息"; }
            }
            result.add(p);
        }
        Collections.sort(result, (a, b) -> Long.compare(b.modified, a.modified));
        return result;
    }
    private static String text(JSONObject j, String key, String fallback) {
        if (j.isNull(key)) return fallback;
        String s = j.optString(key, "").trim();
        return s.isEmpty() ? fallback : s;
    }
    private void walk(Project p, File dir) throws IOException {
        for (File file : children(dir)) {
            checkInterrupted();
            if (isLink(file)) continue;
            p.modified = Math.max(p.modified, file.lastModified());
            if (file.isDirectory()) walk(p, file);
            else if (file.isFile()) {
                p.bytes += file.length();
                if (file.getName().toLowerCase(Locale.ROOT).endsWith(".dzt")) p.dztFiles.add(file);
            }
        }
    }
    public File zip(Project project, File destinationDir) throws IOException {
        checkProject(project.folder);
        if (!destinationDir.isDirectory() && !destinationDir.mkdirs()) throw new IOException("无法创建分享目录");
        File output = File.createTempFile("gpr_project_", ".zip", destinationDir);
        try (ZipOutputStream zip = new ZipOutputStream(new BufferedOutputStream(new FileOutputStream(output)))) {
            zipTree(project.folder, project.folder, zip);
        } catch (IOException | RuntimeException e) { output.delete(); throw e; }
        return output;
    }
    private void zipTree(File base, File file, ZipOutputStream zip) throws IOException {
        checkInterrupted();
        if (isLink(file)) throw new IOException("项目包含链接文件，无法打包：" + file.getName());
        String entry = base.getName() + (file.equals(base) ? "" : "/" + relative(base, file));
        if (file.isDirectory()) {
            ZipEntry ze = new ZipEntry(entry + "/"); ze.setTime(file.lastModified());
            zip.putNextEntry(ze); zip.closeEntry();
            for (File child : children(file)) zipTree(base, child, zip);
        } else {
            ZipEntry ze = new ZipEntry(entry); ze.setTime(file.lastModified());
            zip.putNextEntry(ze);
            try (InputStream in = new BufferedInputStream(new FileInputStream(file))) {
                byte[] buffer = new byte[64 * 1024]; int n;
                while ((n = in.read(buffer)) != -1) { checkInterrupted(); zip.write(buffer, 0, n); }
            }
            zip.closeEntry();
        }
    }
    public void delete(Project project) throws IOException {
        checkProject(project.folder);
        deleteTree(project.folder);
    }
    private void deleteTree(File file) throws IOException {
        checkInterrupted();
        if (isLink(file)) throw new IOException("项目包含链接文件，已停止删除：" + file.getName());
        if (file.isDirectory()) for (File child : children(file)) deleteTree(child);
        if (!file.delete()) throw new IOException("删除失败：" + file.getName());
    }
    private void checkProject(File folder) throws IOException {
        if (isLink(folder) || !root.equals(folder.getCanonicalFile().getParentFile()))
            throw new IOException("项目必须是数据根目录下的一级文件夹");
    }
    private static boolean isLink(File f) throws IOException {
        return !f.getAbsoluteFile().equals(f.getCanonicalFile());
    }
    private static File[] children(File f) throws IOException {
        File[] list = f.listFiles();
        if (list == null) throw new IOException("无法读取目录：" + f.getName());
        return list;
    }
    private static String relative(File base, File child) throws IOException {
        String prefix = base.getCanonicalPath() + File.separator;
        String path = child.getCanonicalPath();
        if (!path.startsWith(prefix)) throw new IOException("文件超出项目目录");
        return path.substring(prefix.length()).replace(File.separatorChar, '/');
    }
    public static String relativeUnchecked(File base, File child) {
        try { return relative(base, child); } catch (IOException e) { return child.getName(); }
    }
    private static void checkInterrupted() throws InterruptedIOException {
        if (Thread.currentThread().isInterrupted()) throw new InterruptedIOException("操作已取消");
    }
    private static String readSmallUtf8(File file) throws IOException {
        try (InputStream in = new FileInputStream(file); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] b = new byte[4096]; int n;
            while ((n = in.read(b)) != -1) {
                if (out.size() + n > 1024 * 1024) throw new IOException("项目信息超过1MB");
                out.write(b, 0, n);
            }
            String s = out.toString("UTF-8");
            return s.startsWith("\uFEFF") ? s.substring(1) : s;
        }
    }
}
