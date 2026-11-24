# Keep the JNI-free, reflection-light app compact; nothing needs explicit keep rules
# beyond the Compose / lifecycle defaults that AGP already ships.
-dontwarn org.jetbrains.annotations.**
