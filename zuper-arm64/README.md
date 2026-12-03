# ZUPER TV 1.55 — ARM64 compatibility build

This build process merges the four split APKs from the original bundle into one universal APK and adds the matching `arm64-v8a` native libraries.

The 14 ARM64 libraries are accepted only when their provider package contains the original ARM32 library byte-for-byte, or when every allocated ELF section is identical. The resulting APK retains both `armeabi-v7a` and `arm64-v8a`, is ZIP-aligned, and is signed with a new test certificate.

Run:

```bash
python3 build_zuper_arm64.py
```

Place `ZUPER TV [1.55].zip` beside the script. The output is `ZUPER-TV-1.55-universal-arm64.apk`.

Because the original signing key is unavailable, Android treats this build as a different signer. Uninstall the original package before installing this APK. App data from the original signed package cannot be migrated automatically.

Verified compatibility build:

- Package: `com.zuper.fire`
- Version: `1.55` / code `20015`
- Minimum SDK: 32
- Target SDK: 36
- ARM64 libraries: 14
- ARM32 libraries: 14
- Signature: APK Signature Scheme v3
- SHA-256: `7603f7dcc15cda4be95b33db29d3c760518bb8232fd1ee61c1a2f3aa6ac78b71`
