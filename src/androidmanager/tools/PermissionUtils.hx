package androidmanager.tools;

#if android
import androidmanager.jni.JNICache;
#end

/**
 * Utility class for managing Android permissions via JNI.
 * Allows checking and requesting runtime permissions on Android devices.
 * @see https://developer.android.com/guide/topics/permissions/overview
 */
class PermissionUtils {

    #if android
    private static inline var CLASS_NAME = "java/androidmanager/tools/PermissionManager";

    private static function getMethod(name:String, signature:String):Dynamic {
        try {
            return JNICache.getStaticMethod(CLASS_NAME, name, signature);
        } catch(e:Dynamic) {
            trace("JNI ERROR (" + name + "): " + e);
            return null;
        }
    }

    private static function formatPermission(permission:String):Null<String> {
        if (permission == null)
            return null;

        permission = StringTools.trim(permission);
        if (permission.length == 0)
            return null;

        return permission.indexOf(".") != -1
            ? permission
            : "android.permission." + permission;
    }

    private static function formatPermissions(permissions:Array<String>):Array<String> {
        var formatted:Array<String> = [];
        if (permissions == null)
            return formatted;

        for (permission in permissions) {
            var formattedPermission = formatPermission(permission);
            if (formattedPermission != null && formatted.indexOf(formattedPermission) == -1)
                formatted.push(formattedPermission);
        }

        return formatted;
    }
    #end

    /**
     * Checks whether the application has been granted a specific Android permission.
     * @param permission The Android permission string (e.g., "android.permission.READ_EXTERNAL_STORAGE").
     * @return `true` if the permission is granted or if the device runs an older Android version where permissions are granted at install time. Returns `false` otherwise or if a JNI error occurs.
     */
    public static function hasPermission(permission:String):Bool {
        #if android
        var formattedPermission = formatPermission(permission);
        if (formattedPermission == null)
            return false;

        var method = getMethod("hasPermission", "(Ljava/lang/String;)Z");
        return method != null ? method(formattedPermission) : false;
        #else
        return false;
        #end
    }

    /**
     * Triggers the native Android permission request dialog for a single permission.
     * @param permission The Android permission string to request.
     */
    @:deprecated("`requestPermission` is deprecated, use `requestPermissions`")
    public static function requestPermission(permission:String, ?onResult:Array<String>->Array<String>->Void, ?onError:String->Void):Void {
        requestPermissions(permission, onResult, onError);
    }

    /**
     * Checks whether the application has been granted a list of specific Android permissions.
     * @param permissions An array of Android permission strings to check.
     * @return `true` if ALL permissions in the array are granted, `false` otherwise.
     */
    public static function hasPermissions(permissions:Array<String>):Bool {
        #if android
        var formattedPermissions = formatPermissions(permissions);
        if (formattedPermissions.length == 0)
            return false;

        var method = getMethod("hasPermissions", "([Ljava/lang/String;)Z");
        return method != null ? method(formattedPermissions) : false;
        #else
        return false;
        #end
    }

    /**
     * Triggers the native Android permission request dialog for multiple permissions at once.
     * @param permissions A single Android permission string or an array of them.
     */
    public static function requestPermissions(permissions:PermissionList, ?onResult:Array<String>->Array<String>->Void, ?onError:String->Void):Void {
        #if android
        var formattedPermissions = formatPermissions(permissions);
        if (formattedPermissions.length == 0)
            return;

        var method = getMethod("requestPermissions", "([Ljava/lang/String;Lorg/haxe/lime/HaxeObject;)V");
        if (method != null) method(formattedPermissions, new PermissionListener(onResult, onError));
        #end
    }

    public static function hasAllFilesAccess():Bool {
        #if android
        var method = getMethod("hasAllFilesAccess", "()Z");
        return method != null ? method() : false;
        #else
        return false;
        #end
    }

    public static function requestAllFilesAccess():Void {
        #if android
        var method = getMethod("requestAllFilesAccess", "()V");
        if (method != null) method();
        #end
    }

    public static function openAppSettings():Void {
        #if android
        var method = getMethod("openAppSettings", "()V");
        if (method != null) method();
        #end
    }
}

abstract PermissionList(Array<String>) from Array<String> to Array<String> {
    @:from static inline function fromString(permission:String):PermissionList {
        return [permission];
    }
}

#if android
@:keep
private class PermissionListener #if (lime >= "8.0.0") implements lime.system.JNI.JNISafety #end {
    var result:Array<String>->Array<String>->Void;
    var error:String->Void;

    public function new(result:Array<String>->Array<String>->Void, error:String->Void) {
        this.result = result;
        this.error = error;
    }

    #if (lime >= "8.0.0")
    @:runOnMainThread
    #end
    public function onResult(denied:String, blocked:String):Void {
        if (result != null) result(split(denied), split(blocked));
    }

    #if (lime >= "8.0.0")
    @:runOnMainThread
    #end
    public function onError(message:String):Void {
        if (error != null) error(message);
    }

    function split(value:String):Array<String> {
        return value == "" ? [] : value.split("\n");
    }
}
#end
