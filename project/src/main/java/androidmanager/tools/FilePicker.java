package java.androidmanager.tools;

import android.app.Activity;
import android.content.ClipData;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

import org.haxe.extension.Extension;
import org.haxe.lime.HaxeObject;

public class FilePicker extends Extension {
    private static final int OPEN = 7001;
    private static final int SAVE = 7002;
    private static final int FOLDER = 7003;

    private static HaxeObject callback;
    private static String sourcePath;

    public static void openFile(HaxeObject listener, String mime, boolean multiple) {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType(mime);
        intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, multiple);
        launch(listener, intent, OPEN);
    }

    public static void saveFile(HaxeObject listener, String path, String name, String mime) {
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType(mime);
        intent.putExtra(Intent.EXTRA_TITLE, name);
        sourcePath = path;
        launch(listener, intent, SAVE);
    }

    public static void openFolder(HaxeObject listener) {
        launch(listener, new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE), FOLDER);
    }

    private static void launch(final HaxeObject listener, final Intent intent, final int code) {
        Extension.mainActivity.runOnUiThread(new Runnable() {
            public void run() {
                try {
                    callback = listener;
                    Extension.mainActivity.startActivityForResult(intent, code);
                } catch (Exception e) {
                    send(listener, "onError", e.toString());
                }
            }
        });
    }

    @Override
    public boolean onActivityResult(final int requestCode, int resultCode, final Intent data) {
        if (requestCode < OPEN || requestCode > FOLDER) return true;

        final HaxeObject listener = callback;
        final String source = sourcePath;
        callback = null;
        if (listener == null) return false;

        if (resultCode != Activity.RESULT_OK || data == null) {
            send(listener, "onResult", "");
            return false;
        }

        new Thread(new Runnable() {
            public void run() {
                try {
                    if (requestCode == OPEN) {
                        send(listener, "onResult", importFiles(data));
                    } else if (requestCode == SAVE) {
                        Uri uri = data.getData();
                        try (InputStream in = new FileInputStream(source);
                             OutputStream out = Extension.mainActivity.getContentResolver().openOutputStream(uri, "wt")) {
                            copy(in, out);
                        }
                        send(listener, "onResult", uri.toString());
                    } else {
                        Uri uri = data.getData();
                        int flags = data.getFlags() & (Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
                        Extension.mainActivity.getContentResolver().takePersistableUriPermission(uri, flags);
                        send(listener, "onResult", uri.toString());
                    }
                } catch (Exception e) {
                    send(listener, "onError", e.toString());
                }
            }
        }).start();

        return false;
    }

    private static String importFiles(Intent data) throws IOException {
        ClipData clip = data.getClipData();
        int count = clip != null ? clip.getItemCount() : 1;
        File root = new File(Extension.mainActivity.getCacheDir(), "picker/" + System.nanoTime());
        StringBuilder paths = new StringBuilder();

        for (int i = 0; i < count; i++) {
            Uri uri = clip != null ? clip.getItemAt(i).getUri() : data.getData();
            File folder = new File(root, String.valueOf(i));
            if (!folder.mkdirs()) throw new IOException("Cannot create " + folder);
            File target = new File(folder, getName(uri));

            try (InputStream in = Extension.mainActivity.getContentResolver().openInputStream(uri);
                 OutputStream out = new FileOutputStream(target)) {
                copy(in, out);
            }

            if (i > 0) paths.append('\n');
            paths.append(target.getAbsolutePath());
        }

        return paths.toString();
    }

    private static String getName(Uri uri) {
        String name = null;
        try (Cursor cursor = Extension.mainActivity.getContentResolver().query(uri, new String[] { OpenableColumns.DISPLAY_NAME }, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) name = cursor.getString(0);
        }
        if (name == null) return "file";
        name = name.replace('/', '_').replace('\n', '_');
        return name.isEmpty() || name.equals(".") || name.equals("..") ? "file" : name;
    }

    private static void copy(InputStream in, OutputStream out) throws IOException {
        byte[] buffer = new byte[8192];
        int length;
        while ((length = in.read(buffer)) != -1) out.write(buffer, 0, length);
    }

    private static void send(HaxeObject listener, String method, String value) {
        listener.call1(method, value);
    }
}