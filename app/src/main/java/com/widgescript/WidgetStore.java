package com.widgescript;

import android.content.Context;

import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Хранилище виджетов. Каждый виджет — папка files/widgets/<id>/ с файлами:
 *   manifest.json  — {"name": "...", "version": 1}
 *   index.html, style.css, script.js
 */
public class WidgetStore {

    private final Context ctx;
    private final File root;

    public WidgetStore(Context ctx) {
        this.ctx = ctx;
        this.root = new File(ctx.getFilesDir(), "widgets");
        if (!root.exists()) root.mkdirs();
    }

    public File dirOf(String id) {
        return new File(root, id);
    }

    public boolean exists(String id) {
        return dirOf(id).isDirectory();
    }

    public List<String> listIds() {
        List<String> out = new ArrayList<>();
        File[] dirs = root.listFiles();
        if (dirs == null) return out;
        for (File d : dirs) {
            if (d.isDirectory() && new File(d, "manifest.json").exists()) out.add(d.getName());
        }
        return out;
    }

    public String readName(String id) {
        try {
            JSONObject m = new JSONObject(readFile(id, "manifest.json"));
            return m.optString("name", id);
        } catch (Exception e) {
            return id;
        }
    }

    public void createBlank(String id) {
        File d = dirOf(id);
        d.mkdirs();
        writeFile(id, "manifest.json",
                "{\n  \"name\": \"" + id + "\",\n  \"version\": 1\n}\n");
        writeFile(id, "index.html",
                "<!doctype html>\n<html><head><meta charset=\"utf-8\">\n"
                        + "<meta name=\"viewport\" content=\"width=device-width,initial-scale=1\">\n"
                        + "<link rel=\"stylesheet\" href=\"style.css\"></head>\n"
                        + "<body><h1>Привет!</h1><script src=\"script.js\"></script></body></html>\n");
        writeFile(id, "style.css", "body { font-family: sans-serif; text-align: center; }\n");
        writeFile(id, "script.js", "console.log('widget started');\n");
    }

    public String readFile(String id, String name) {
        File f = new File(dirOf(id), name);
        if (!f.exists()) return "";
        try (InputStream in = new java.io.FileInputStream(f)) {
            java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
            return new String(bos.toByteArray(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            return "";
        }
    }

    public void writeFile(String id, String name, String content) {
        File d = dirOf(id);
        if (!d.exists()) d.mkdirs();
        try (OutputStream out = new FileOutputStream(new File(d, name))) {
            out.write(content.getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public void delete(String id) {
        deleteRecursive(dirOf(id));
    }

    private void deleteRecursive(File f) {
        File[] kids = f.listFiles();
        if (kids != null) for (File k : kids) deleteRecursive(k);
        f.delete();
    }

    /** Копирует примеры из assets/examples в хранилище, если их ещё нет. */
    public void installExamplesIfMissing() {
        try {
            String[] examples = ctx.getAssets().list("examples");
            if (examples == null) return;
            for (String id : examples) {
                if (exists(id)) continue;
                File d = dirOf(id);
                d.mkdirs();
                for (String f : new String[]{"manifest.json", "index.html", "style.css", "script.js"}) {
                    copyAsset("examples/" + id + "/" + f, new File(d, f));
                }
            }
        } catch (IOException ignored) {
        }
    }

    private void copyAsset(String asset, File to) throws IOException {
        try (InputStream in = ctx.getAssets().open(asset);
             OutputStream out = new FileOutputStream(to)) {
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
        }
    }
}
