# R8 rules for the release build (androidApp/build.gradle.kts). Most of what
# the app runs is reached from native code (fyde_sdk_bridge, the Rust SDK)
# by name, which R8 can't see: everything below keeps a name some native
# side looks up.

# rustls-platform-verifier's Kotlin half (sdkBridge) is only ever called from
# Rust over JNI, which R8 can't see: keep it whole, as its README asks.
-keep, includedescriptorclasses class org.rustls.platformverifier.** { *; }

# UniFFI's generated Kotlin bindings (sdkBridge, package uniffi.fyde_sdk) go
# through JNA: its Structure subclasses are read field by field by name
# (getFieldOrder), its Callback interfaces are found by reflection, and
# `Native.register` binds `external fun`s by their names. Keep the bindings
# whole, and JNA itself (it ships no consumer rules for R8).
-keep class uniffi.** { *; }
-keep class com.sun.jna.** { *; }
-keep class * implements com.sun.jna.** { *; }
-keepclassmembers class * extends com.sun.jna.** { *; }
-dontwarn java.awt.**
-dontwarn com.sun.jna.**

# The app's implementations of the bindings' callback interfaces
# (WebviewEngine, the scraper/log/document-change listeners...): Rust calls
# them through the interfaces above, whose kept methods keep these
# overrides alive. Kept whole anyway, so a stack trace from a callback reads.
-keep class * implements uniffi.fyde_sdk.** { *; }

# JNI entry points exported by the bridge's native library and resolved by
# their mangled class + method names (Java_<class>_<method>):
# PlatformVerifier.initialize (sdkBridge/rust/src/android.rs) and the
# keyring crate's Keyring.initializeNdkContext.
-keep class com.peltoche.fyde.PlatformVerifier { *; }
-keep class io.crates.keyring.** { *; }
-keepclasseswithmembernames,includedescriptorclasses class * {
    native <methods>;
}

# Keep line numbers so crash reports from a release build can be read
# (retrace with the mapping file R8 writes to build/outputs/mapping/).
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
