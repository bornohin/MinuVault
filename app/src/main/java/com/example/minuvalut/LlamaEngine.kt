package com.example.minuvalut

class LlamaEngine {
    companion object {
        init {
            System.loadLibrary("minuvalut")
        }
    }

    external fun initModel(modelPath: String): Boolean
    external fun completion(prompt: String): String
    external fun clearCache()
    external fun freeModel()
}
