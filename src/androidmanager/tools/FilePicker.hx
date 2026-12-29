package androidmanager;

#if android
import lime.system.JNI;
#end

class FilePicker
{
	public static function openFile(onSelect:String->Void, ?onCancel:Void->Void, ?onError:String->Void, mime:String = "*/*"):Void
	{
		#if android
		var method = JNI.createStaticMethod("java/androidmanager/tools/FilePicker", "openFile", "(Lorg/haxe/lime/HaxeObject;Ljava/lang/String;Z)V");
		method(new PickerListener(onSelect, onCancel, onError), mime, false);
		#end
	}

	public static function openFiles(onSelect:Array<String>->Void, ?onCancel:Void->Void, ?onError:String->Void, mime:String = "*/*"):Void
	{
		#if android
		var method = JNI.createStaticMethod("java/androidmanager/tools/FilePicker", "openFile", "(Lorg/haxe/lime/HaxeObject;Ljava/lang/String;Z)V");
		method(new PickerListener(function(result) onSelect(result.split("\n")), onCancel, onError), mime, true);
		#end
	}

	public static function saveFile(sourcePath:String, name:String, ?onSave:String->Void, ?onCancel:Void->Void, ?onError:String->Void,
			mime:String = "application/octet-stream"):Void
	{
		#if android
		var method = JNI.createStaticMethod("java/androidmanager/tools/FilePicker", "saveFile",
			"(Lorg/haxe/lime/HaxeObject;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)V");
		method(new PickerListener(onSave, onCancel, onError), sourcePath, name, mime);
		#end
	}

	public static function openFolder(onSelect:String->Void, ?onCancel:Void->Void, ?onError:String->Void):Void
	{
		#if android
		var method = JNI.createStaticMethod("java/androidmanager/tools/FilePicker", "openFolder", "(Lorg/haxe/lime/HaxeObject;)V");
		method(new PickerListener(onSelect, onCancel, onError));
		#end
	}
}

#if android
@:keep
private class PickerListener #if (lime >= "8.0.0") implements lime.system.JNI.JNISafety #end
{
	var select:String->Void;
	var cancel:Void->Void;
	var error:String->Void;

	public function new(select:String->Void, cancel:Void->Void, error:String->Void)
	{
		this.select = select;
		this.cancel = cancel;
		this.error = error;
	}

	#if (lime >= "8.0.0")
	@:runOnMainThread
	#end
	public function onResult(value:String):Void
	{
		if (value == "")
		{
			if (cancel != null) cancel();
		}
		else if (select != null) select(value);
	}

	#if (lime >= "8.0.0")
	@:runOnMainThread
	#end
	public function onError(message:String):Void
	{
		if (error != null) error(message);
	}
}
#end
