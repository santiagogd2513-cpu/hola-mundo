#!/usr/bin/env python3
import hashlib
import shutil
import struct
import subprocess
import tempfile
import urllib.request
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent
SOURCE = ROOT / "ZUPER TV [1.55].zip"
OUTPUT = ROOT / "ZUPER-TV-1.55-universal-arm64.apk"

ARTEFACTS = {
    "apkeditor.jar": "https://github.com/REAndroid/APKEditor/releases/download/V1.4.9/APKEditor-1.4.9.jar",
    "signer.jar": "https://github.com/patrickfav/uber-apk-signer/releases/download/v1.3.0/uber-apk-signer-1.3.0.jar",
    "quickjs.aar": "https://repo.maven.apache.org/maven2/io/github/dokar3/quickjs-kt-android/1.0.1/quickjs-kt-android-1.0.1.aar",
    "gif.aar": "https://repo.maven.apache.org/maven2/pl/droidsonroids/gif/android-gif-drawable/1.2.29/android-gif-drawable-1.2.29.aar",
    "crashlytics.aar": "https://dl.google.com/dl/android/maven2/com/google/firebase/firebase-crashlytics-ndk/20.1.0/firebase-crashlytics-ndk-20.1.0.aar",
    "datastore.aar": "https://dl.google.com/dl/android/maven2/androidx/datastore/datastore-core-android/1.1.7/datastore-core-android-1.1.7.aar",
    "pangle-ad.aar": "https://artifact.bytedance.com/repository/pangle/com/pangle/global/pag-sdk-ad/unfat-8005-20260512201037-release/pag-sdk-ad-unfat-8005-20260512201037-release.aar",
    "pag-apm.aar": "https://artifact.bytedance.com/repository/pangle/com/pangle/global/pag-apm/2.0.0.8/pag-apm-2.0.0.8.aar",
    "pag-gecko.aar": "https://artifact.bytedance.com/repository/pangle/com/pangle/global/pag-gecko/2.0.0.7/pag-gecko-2.0.0.7.aar",
}

def download(url: str, target: Path) -> None:
    if target.exists():
        return
    print(f"Downloading {target.name}")
    with urllib.request.urlopen(url, timeout=120) as response, target.open("wb") as out:
        shutil.copyfileobj(response, out)

def allocated_sections(blob: bytes):
    if blob[:4] != b"\x7fELF" or blob[4] != 1:
        raise ValueError("Expected a 32-bit ELF reference")
    section_offset = struct.unpack_from("<I", blob, 32)[0]
    section_size, count, names_index = struct.unpack_from("<HHH", blob, 46)
    headers = [struct.unpack_from("<10I", blob, section_offset + i * section_size) for i in range(count)]
    names_header = headers[names_index]
    names = blob[names_header[4]:names_header[4] + names_header[5]]
    result = {}
    for header in headers:
        if not header[2] & 2:
            continue
        name = names[header[0]:].split(b"\0", 1)[0].decode()
        contents = b"" if header[1] == 8 else blob[header[4]:header[4] + header[5]]
        result[name] = (header[1], header[2], header[3], header[5], contents)
    return result

def main() -> None:
    if not SOURCE.exists():
        raise SystemExit(f"Missing source bundle: {SOURCE}")
    with tempfile.TemporaryDirectory(prefix="zuper-arm64-") as temp_name:
        temp = Path(temp_name)
        downloads = temp / "downloads"
        downloads.mkdir()
        for name, url in ARTEFACTS.items():
            download(url, downloads / name)
        source_dir = temp / "source"
        source_dir.mkdir()
        with zipfile.ZipFile(SOURCE) as bundle:
            bundle.extractall(source_dir)
        original_libs = {}
        with zipfile.ZipFile(source_dir / "split_config.armeabi_v7a.apk") as split:
            for name in split.namelist():
                if name.startswith("lib/armeabi-v7a/") and name.endswith(".so"):
                    original_libs[Path(name).name] = split.read(name)
        arm64_libs = {}
        verified = set()
        for aar_path in downloads.glob("*.aar"):
            with zipfile.ZipFile(aar_path) as aar:
                for lib_name, original in original_libs.items():
                    arm32_path = f"jni/armeabi-v7a/{lib_name}"
                    arm64_path = f"jni/arm64-v8a/{lib_name}"
                    if arm32_path not in aar.namelist() or arm64_path not in aar.namelist():
                        continue
                    candidate32 = aar.read(arm32_path)
                    if candidate32 == original or allocated_sections(candidate32) == allocated_sections(original):
                        candidate64 = aar.read(arm64_path)
                        if candidate64[:5] != b"\x7fELF\x02" or struct.unpack_from("<H", candidate64, 18)[0] != 183:
                            raise RuntimeError(f"Invalid ARM64 ELF: {lib_name}")
                        arm64_libs[lib_name] = candidate64
                        verified.add(lib_name)
        missing = sorted(set(original_libs) - verified)
        if missing:
            raise RuntimeError(f"No matching ARM64 libraries for: {', '.join(missing)}")
        if len(arm64_libs) != 14:
            raise RuntimeError(f"Expected 14 ARM64 libraries, found {len(arm64_libs)}")
        merged = temp / "merged.apk"
        subprocess.run([
            "java", "-jar", str(downloads / "apkeditor.jar"), "m",
            "-i", str(SOURCE), "-o", str(merged),
            "-extractNativeLibs", "true", "-validate-modules",
        ], check=True)
        unsigned = temp / "ZUPER-TV-1.55-universal-arm64-unsigned.apk"
        shutil.copy2(merged, unsigned)
        with zipfile.ZipFile(unsigned, "a", compression=zipfile.ZIP_DEFLATED) as apk:
            for lib_name, blob in sorted(arm64_libs.items()):
                apk.writestr(f"lib/arm64-v8a/{lib_name}", blob)
        signed_dir = temp / "signed"
        subprocess.run([
            "java", "-jar", str(downloads / "signer.jar"),
            "-a", str(unsigned), "-o", str(signed_dir),
            "--allowResign", "--verbose",
        ], check=True)
        signed = next(signed_dir.glob("*-aligned-debugSigned.apk"))
        shutil.copy2(signed, OUTPUT)
        with zipfile.ZipFile(OUTPUT) as apk:
            names = apk.namelist()
            arm64 = [n for n in names if n.startswith("lib/arm64-v8a/") and n.endswith(".so")]
            arm32 = [n for n in names if n.startswith("lib/armeabi-v7a/") and n.endswith(".so")]
            if len(arm64) != 14 or len(arm32) != 14:
                raise RuntimeError(f"Unexpected library counts: ARM64={len(arm64)}, ARM32={len(arm32)}")
        subprocess.run([
            "java", "-jar", str(downloads / "signer.jar"),
            "-a", str(OUTPUT), "-y", "--verbose",
        ], check=True)
        print(f"Built: {OUTPUT}")
        print(f"SHA-256: {hashlib.sha256(OUTPUT.read_bytes()).hexdigest()}")

if __name__ == "__main__":
    main()
