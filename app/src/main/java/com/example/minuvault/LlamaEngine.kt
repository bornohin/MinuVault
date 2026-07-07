package com.example.minuvault

class LlamaEngine {
    companion object {
        init {
            System.loadLibrary("minuvault")
        }
    }

    external fun initModel(modelPath: String): Boolean
    external fun completion(prompt: String): String
    external fun clearCache()
    external fun freeModel()
}
