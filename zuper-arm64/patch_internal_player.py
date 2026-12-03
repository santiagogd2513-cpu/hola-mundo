#!/usr/bin/env python3
import subprocess
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

ANDROID = "http://schemas.android.com/apk/res/android"
ET.register_namespace("android", ANDROID)

BRIDGE_SMALI = r'''.class public Lcom/zuper/fire/InternalPlayerBridgeActivity;
.super Landroid/app/Activity;
.source "InternalPlayerBridgeActivity.java"

.method public constructor <init>()V
    .locals 0
    invoke-direct {p0}, Landroid/app/Activity;-><init>()V
    return-void
.end method

.method protected onCreate(Landroid/os/Bundle;)V
    .locals 5
    invoke-super {p0, p1}, Landroid/app/Activity;->onCreate(Landroid/os/Bundle;)V

    invoke-virtual {p0}, Landroid/app/Activity;->getIntent()Landroid/content/Intent;
    move-result-object v0

    new-instance v1, Landroid/content/Intent;
    const-class v2, Lcom/zuper/fire/PlayerActivity;
    invoke-direct {v1, p0, v2}, Landroid/content/Intent;-><init>(Landroid/content/Context;Ljava/lang/Class;)V

    invoke-virtual {v0}, Landroid/content/Intent;->getExtras()Landroid/os/Bundle;
    move-result-object v2
    if-eqz v2, :extras_done
    invoke-virtual {v1, v2}, Landroid/content/Intent;->putExtras(Landroid/os/Bundle;)Landroid/content/Intent;

    :extras_done
    invoke-virtual {v0}, Landroid/content/Intent;->getDataString()Ljava/lang/String;
    move-result-object v2
    if-nez v2, :url_ready
    const-string v3, "url"
    invoke-virtual {v0, v3}, Landroid/content/Intent;->getStringExtra(Ljava/lang/String;)Ljava/lang/String;
    move-result-object v2

    :url_ready
    if-eqz v2, :title_copy
    const-string v3, "videoUrl"
    invoke-virtual {v1, v3, v2}, Landroid/content/Intent;->putExtra(Ljava/lang/String;Ljava/lang/String;)Landroid/content/Intent;

    :title_copy
    const-string v3, "title"
    invoke-virtual {v0, v3}, Landroid/content/Intent;->getStringExtra(Ljava/lang/String;)Ljava/lang/String;
    move-result-object v4
    if-eqz v4, :launch
    const-string v3, "videoName"
    invoke-virtual {v1, v3, v4}, Landroid/content/Intent;->putExtra(Ljava/lang/String;Ljava/lang/String;)Landroid/content/Intent;

    :launch
    invoke-virtual {p0, v1}, Landroid/app/Activity;->startActivity(Landroid/content/Intent;)V
    invoke-virtual {p0}, Landroid/app/Activity;->finish()V
    return-void
.end method
'''

def android_attr(name):
    return f"{{{ANDROID}}}{name}"

def main():
    if len(sys.argv) != 4:
        raise SystemExit("Usage: patch_internal_player.py APKEditor.jar input.apk output.apk")
    editor, source, output = map(Path, sys.argv[1:])
    decoded = Path("decoded-internal-player")
    subprocess.run(["java", "-jar", str(editor), "d", "-i", str(source), "-o", str(decoded), "-f"], check=True)

    replacements = 0
    for smali in (decoded / "smali").rglob("*.smali"):
        text = smali.read_text(encoding="utf-8")
        count = text.count('"com.gogi.playerapp"')
        if count:
            smali.write_text(text.replace('"com.gogi.playerapp"', '"com.zuper.fire"'), encoding="utf-8")
            replacements += count
    if replacements != 5:
        raise RuntimeError(f"Expected 5 external-player package references, found {replacements}")

    manifest = decoded / "AndroidManifest.xml"
    tree = ET.parse(manifest)
    root = tree.getroot()
    application = root.find("application")
    if application is None:
        raise RuntimeError("Application node not found")

    activity = ET.SubElement(application, "activity", {
        android_attr("theme"): "@android:style/Theme.Translucent.NoTitleBar",
        android_attr("name"): "com.zuper.fire.InternalPlayerBridgeActivity",
        android_attr("exported"): "true",
        android_attr("excludeFromRecents"): "true",
        android_attr("noHistory"): "true",
        android_attr("screenOrientation"): "landscape",
    })
    intent_filter = ET.SubElement(activity, "intent-filter", {android_attr("priority"): "1000"})
    ET.SubElement(intent_filter, "action", {android_attr("name"): "android.intent.action.VIEW"})
    ET.SubElement(intent_filter, "category", {android_attr("name"): "android.intent.category.DEFAULT"})
    ET.SubElement(intent_filter, "data", {android_attr("mimeType"): "video/*"})
    tree.write(manifest, encoding="utf-8", xml_declaration=True)

    bridge = decoded / "smali" / "classes7" / "com" / "zuper" / "fire" / "InternalPlayerBridgeActivity.smali"
    bridge.parent.mkdir(parents=True, exist_ok=True)
    bridge.write_text(BRIDGE_SMALI, encoding="utf-8")

    subprocess.run(["java", "-jar", str(editor), "b", "-i", str(decoded), "-o", str(output), "-f"], check=True)
    print(f"Patched {replacements} player calls and added internal bridge: {output}")

if __name__ == "__main__":
    main()
