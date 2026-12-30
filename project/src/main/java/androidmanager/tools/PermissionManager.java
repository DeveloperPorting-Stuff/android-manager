package java.androidmanager.tools;

import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.Settings;

import java.util.ArrayList;
import java.util.List;

import org.haxe.extension.Extension;
import org.haxe.lime.HaxeObject;

public class PermissionManager extends Extension {
    private static final int REQUEST_CODE = 1024;

    private static HaxeObject callback;
    private static String[] requested;

    public static boolean hasPermission(String permission) {
        if (Extension.mainContext == null || permission == null) return false;
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return true;
        return Extension.mainContext.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED;
    }

    public static boolean hasPermissions(String[] permissions) {
        if (permissions == null || permissions.length == 0) return false;
        for (String permission : permissions) {
            if (!hasPermission(permission)) return false;
        }
        return true;
    }

    public static void requestPermission(String permission) {
        requestPermissions(new String[] { permission }, null);
    }

    public static void requestPermissions(String[] permissions) {
        requestPermissions(permissions, null);
    }

    public static void requestPermissions(String[] permissions, final HaxeObject listener) {
        if (Extension.mainActivity == null || permissions == null) return;

        final List<String> missing = new ArrayList<String>();
        for (String permission : permissions) {
            if (permission != null && !hasPermission(permission)) missing.add(permission);
        }

        if (missing.isEmpty()) {
            send(listener, "", "");
            return;
        }

        Extension.mainActivity.runOnUiThread(new Runnable() {
            @Override
            public void run() {
                if (requested != null) {
                    if (listener != null) listener.call1("onError", "A permission request is already running");
                    return;
                }
                requested = missing.toArray(new String[0]);
                callback = listener;
                Extension.mainActivity.requestPermissions(requested, REQUEST_CODE);
            }
        });
    }

    @Override
    public boolean onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        if (requestCode != REQUEST_CODE || requested == null) return true;

        StringBuilder denied = new StringBuilder();
        StringBuilder blocked = new StringBuilder();

        for (String permission : requested) {
            if (hasPermission(permission)) continue;
            append(denied, permission);
            if (permissions.length > 0 && !Extension.mainActivity.shouldShowRequestPermissionRationale(permission)) {
                append(blocked, permission);
            }
        }

        HaxeObject listener = callback;
        callback = null;
        requested = null;
        send(listener, denied.toString(), blocked.toString());
        return false;
    }

    public static boolean hasAllFilesAccess() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) return Environment.isExternalStorageManager();
        return hasPermission("android.permission.WRITE_EXTERNAL_STORAGE");
    }

    public static void requestAllFilesAccess() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            open(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION);
        } else {
            requestPermission("android.permission.WRITE_EXTERNAL_STORAGE");
        }
    }

    public static void openAppSettings() {
        open(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
    }

    private static void open(final String action) {
        if (Extension.mainActivity == null) return;
        Extension.mainActivity.runOnUiThread(new Runnable() {
            @Override
            public void run() {
                Uri uri = Uri.fromParts("package", Extension.mainActivity.getPackageName(), null);
                Extension.mainActivity.startActivity(new Intent(action, uri));
            }
        });
    }

    private static void append(StringBuilder builder, String value) {
        if (builder.length() > 0) builder.append('\n');
        builder.append(value);
    }

    private static void send(HaxeObject listener, String denied, String blocked) {
        if (listener != null) listener.call2("onResult", denied, blocked);
    }
}