#include "CPiper.h"
#include <sherpa-onnx/c-api/c-api.h>
#include <stdatomic.h>
#include <stdlib.h>
#include <string.h>

struct AcclivitasPiper { const SherpaOnnxOfflineTts *tts; atomic_int cancelled; };

AcclivitasPiper *acclivitas_piper_create(const char *model, const char *tokens, const char *data) {
    SherpaOnnxOfflineTtsConfig config = {0};
    config.model.vits.model = model;
    config.model.vits.tokens = tokens;
    config.model.vits.data_dir = data;
    config.model.vits.noise_scale = 0.667f;
    config.model.vits.noise_scale_w = 0.8f;
    config.model.vits.length_scale = 1.0f;
    config.model.num_threads = 2;
    config.model.provider = "cpu";
    config.max_num_sentences = 1;
    config.silence_scale = 0.2f;
    const SherpaOnnxOfflineTts *tts = SherpaOnnxCreateOfflineTts(&config);
    if (!tts) return NULL;
    AcclivitasPiper *engine = calloc(1, sizeof(*engine));
    if (!engine) { SherpaOnnxDestroyOfflineTts(tts); return NULL; }
    engine->tts = tts;
    atomic_init(&engine->cancelled, 0);
    return engine;
}

void acclivitas_piper_cancel(AcclivitasPiper *engine) { if (engine) atomic_store(&engine->cancelled, 1); }
void acclivitas_piper_reset(AcclivitasPiper *engine) { if (engine) atomic_store(&engine->cancelled, 0); }
void acclivitas_piper_destroy(AcclivitasPiper *engine) {
    if (engine) { SherpaOnnxDestroyOfflineTts(engine->tts); free(engine); }
}
static int32_t progress(const float *samples, int32_t n, float value, void *arg) {
    return !atomic_load(&((AcclivitasPiper *)arg)->cancelled);
}
AcclivitasAudio acclivitas_piper_generate(AcclivitasPiper *engine, const char *text, int32_t speaker, float speed) {
    AcclivitasAudio output = {0};
    if (!engine || !text || !*text || speed < 0.5f || speed > 1.5f) return output;
    // Reset is synchronized by the caller before generation, never after a cancellation.
    if (atomic_load(&engine->cancelled)) return output;
    SherpaOnnxGenerationConfig config = {0};
    config.sid = speaker; config.speed = speed; config.silence_scale = 0.2f;
    const SherpaOnnxGeneratedAudio *audio = SherpaOnnxOfflineTtsGenerateWithConfig(engine->tts, text, &config, progress, engine);
    if (audio && audio->n > 0 && !atomic_load(&engine->cancelled)) {
        output.samples = malloc((size_t)audio->n * sizeof(float));
        if (output.samples) {
            memcpy(output.samples, audio->samples, (size_t)audio->n * sizeof(float));
            output.count = audio->n; output.sample_rate = audio->sample_rate;
        }
    }
    if (audio) SherpaOnnxDestroyOfflineTtsGeneratedAudio(audio);
    return output;
}
void acclivitas_audio_free(AcclivitasAudio audio) { free(audio.samples); }
