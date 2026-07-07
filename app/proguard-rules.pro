# Keep our JNI interface class and its methods
-keep class com.example.minuvalut.LlamaEngine {
    native <methods>;
}

# Keep the data models if they are used in JNI (though not currently)
-keep class com.example.minuvalut.Transaction { *; }
