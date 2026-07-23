#include <jni.h>
#include <string>
#include <vector>
#include <sstream>
#include <unistd.h>
#include <ctime>
#include <android/log.h>

#include "llama.h"

#define TAG "MinuVaultJNI"
#define LOGD(...) __android_log_print(ANDROID_LOG_DEBUG, TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, TAG, __VA_ARGS__)

static void llama_log_callback(ggml_log_level level, const char * text, void * user_data) {
    (void)level;
    (void)user_data;
    __android_log_print(ANDROID_LOG_INFO, "llama.cpp", "%s", text);
}

static llama_model* g_model = nullptr;
static llama_context* g_context = nullptr;

#define UNUSED(x) (void)(x)

extern "C"
JNIEXPORT void JNICALL
Java_com_example_minuvault_LlamaEngine_clearCache(JNIEnv* env, jobject thiz) {
    UNUSED(env);
    UNUSED(thiz);
    if (g_context) {
        llama_memory_t mem = llama_get_memory(g_context);
        if (mem) {
            llama_memory_clear(mem, true);
        }
    }
}

extern "C"
JNIEXPORT void JNICALL
Java_com_example_minuvault_LlamaEngine_freeModel(JNIEnv* env, jobject thiz) {
    UNUSED(env);
    UNUSED(thiz);
    if (g_context) {
        llama_free(g_context);
        g_context = nullptr;
    }
    if (g_model) {
        llama_model_free(g_model);
        g_model = nullptr;
    }
    LOGD("Native resources freed successfully");
}

extern "C"
JNIEXPORT jboolean JNICALL
Java_com_example_minuvault_LlamaEngine_initModel(JNIEnv* env, jobject thiz, jstring model_path) {
    UNUSED(thiz);
    const char* path = env->GetStringUTFChars(model_path, nullptr);

    // Free existing resources if re-initializing
    if (g_context) {
        llama_free(g_context);
        g_context = nullptr;
    }
    if (g_model) {
        llama_model_free(g_model);
        g_model = nullptr;
    }

    static bool backend_initialized = false;
    if (!backend_initialized) {
        llama_log_set(llama_log_callback, nullptr);
        llama_backend_init();
        backend_initialized = true;
    }

    llama_model_params model_params = llama_model_default_params();
    model_params.n_gpu_layers = 0; // Pure CPU

    g_model = llama_model_load_from_file(path, model_params);

    if (!g_model) {
        LOGE("Failed to load model from path: %s", path);
        env->ReleaseStringUTFChars(model_path, path);
        return JNI_FALSE;
    }

    env->ReleaseStringUTFChars(model_path, path);

    int n_threads = 6; // Optimized for S25 Ultra Performance cores

    llama_context_params ctx_params = llama_context_default_params();
    ctx_params.n_ctx = 2048;
    ctx_params.n_batch = 2048;
    ctx_params.n_ubatch = 512;
    ctx_params.n_threads = n_threads;
    ctx_params.n_threads_batch = n_threads;

    g_context = llama_init_from_model(g_model, ctx_params);
    if (!g_context) {
        LOGE("Failed to create context");
        llama_model_free(g_model);
        g_model = nullptr;
        return JNI_FALSE;
    }

    LOGD("Model initialized successfully from %s", path);
    return JNI_TRUE;
}

extern "C"
JNIEXPORT jstring JNICALL
Java_com_example_minuvault_LlamaEngine_completion(JNIEnv* env, jobject thiz, jstring prompt) {
    UNUSED(thiz);
    if (!g_context || !g_model) {
        LOGE("Model or context not initialized");
        return env->NewStringUTF("Error: Model not initialized");
    }

    LOGD("Starting completion...");
    // Always clear KV cache to ensure stability for fresh requests
    llama_memory_t mem = llama_get_memory(g_context);
    if (mem) {
        llama_memory_clear(mem, true);
    } else {
        LOGE("No KV cache memory found in context");
    }

    const char* prompt_text = env->GetStringUTFChars(prompt, nullptr);
    LOGD("Prompt: %s", prompt_text);

    // Tokenize
    std::vector<llama_token> tokens(2048);
    int n_tokens = llama_tokenize(llama_model_get_vocab(g_model), prompt_text,
                                 static_cast<int32_t>(strlen(prompt_text)),
                                 tokens.data(), static_cast<int32_t>(tokens.size()), true, true);
    if (n_tokens < 0) {
        tokens.resize(-n_tokens);
        n_tokens = llama_tokenize(llama_model_get_vocab(g_model), prompt_text,
                                 static_cast<int32_t>(strlen(prompt_text)),
                                 tokens.data(), static_cast<int32_t>(tokens.size()), true, true);
    }
    tokens.resize(n_tokens);
    env->ReleaseStringUTFChars(prompt, prompt_text);

    if (n_tokens == 0) return env->NewStringUTF("");
    LOGD("Tokenized %d tokens", n_tokens);

    // Prompt processing
    llama_batch batch = llama_batch_init(n_tokens, 0, 1);
    for (int i = 0; i < n_tokens; ++i) {
        batch.token[i] = tokens[i];
        batch.pos[i] = i;
        batch.n_seq_id[i] = 1;
        batch.seq_id[i][0] = 0;
        batch.logits[i] = static_cast<int8_t>(i == n_tokens - 1);
    }
    batch.n_tokens = n_tokens;

    LOGD("Decoding prompt batch...");
    if (llama_decode(g_context, batch) != 0) {
        LOGE("llama_decode failed for prompt");
        llama_batch_free(batch);
        return env->NewStringUTF("Error: Decode failed during prompt processing");
    }

    // Token generation
    std::string response;
    int n_cur = n_tokens;
    int n_predict = 512;

    llama_batch run_batch = llama_batch_init(1, 0, 1);

    // We use batch.n_tokens - 1 because we want logits from the last token of the prompt batch
    int logits_idx = batch.n_tokens - 1;

    LOGD("Starting generation loop...");
    for (int i = 0; i < n_predict; i++) {
        float* logits = llama_get_logits_ith(g_context, logits_idx);
        if (!logits) {
            LOGE("Failed to get logits at idx %d", logits_idx);
            break;
        }

        int n_vocab = llama_vocab_n_tokens(llama_model_get_vocab(g_model));

        llama_token id = 0;
        float max_logit = -1e10;
        for (int v = 0; v < n_vocab; v++) {
            if (logits[v] > max_logit) {
                max_logit = logits[v];
                id = v;
            }
        }

        if (llama_vocab_is_eog(llama_model_get_vocab(g_model), id)) {
            LOGD("EOG token reached");
            break;
        }

        char buf[256];
        int n = llama_token_to_piece(llama_model_get_vocab(g_model), id, buf, sizeof(buf), 0, true);
        if (n > 0) {
            std::string piece(buf, n);
            if (piece == "<|im_end|>" || piece == "<|endoftext|>") break;
            response += piece;
        }

        run_batch.token[0] = id;
        run_batch.pos[0] = n_cur++;
        run_batch.n_seq_id[0] = 1;
        run_batch.seq_id[0][0] = 0;
        run_batch.logits[0] = true;
        run_batch.n_tokens = 1;

        if (llama_decode(g_context, run_batch) != 0) {
            LOGE("llama_decode failed in loop at iteration %d", i);
            break;
        }

        logits_idx = 0;
    }

    llama_batch_free(batch);
    llama_batch_free(run_batch);

    LOGD("Completion finished. Response length: %zu", response.length());
    return env->NewStringUTF(response.c_str());
}
