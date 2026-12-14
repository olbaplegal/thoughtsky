# R8 rules for the release build.
# kotlinx.serialization, Compose, AndroidX and coroutines ship their own rules in their jars; add here only
# what the app itself needs.

# Keep line numbers in crash reports (Play Console deobfuscates them with the uploaded mapping file).
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
