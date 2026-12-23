# Bundled native libraries

## libv2ray.aar

- Project: 2dust/AndroidLibXrayLite (Xray-core for Android)
- Version: v26.12.11 (Xray-core 26.12.x)
- Source: https://github.com/2dust/AndroidLibXrayLite/releases/download/v26.12.11/libv2ray.aar
- SHA-256: 228e169a49c44a7f49474c8eff900201c035f2e1abe16088dfeeaee491544d20
- ABIs: arm64-v8a, armeabi-v7a, x86, x86_64 (64-bit .so are 16KB-page aligned)

Bundled statically at build time via implementation(files("libs/libv2ray.aar")).
No native code is ever downloaded at runtime (Google Play DCL compliant).
