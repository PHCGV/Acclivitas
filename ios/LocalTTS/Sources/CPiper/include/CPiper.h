#pragma once
#include <stdint.h>
typedef struct AcclivitasPiper AcclivitasPiper;
typedef struct { float *samples; int32_t count; int32_t sample_rate; } AcclivitasAudio;
AcclivitasPiper *acclivitas_piper_create(const char *model, const char *tokens, const char *data);
void acclivitas_piper_cancel(AcclivitasPiper *engine);
void acclivitas_piper_reset(AcclivitasPiper *engine);
void acclivitas_piper_destroy(AcclivitasPiper *engine);
AcclivitasAudio acclivitas_piper_generate(AcclivitasPiper *engine, const char *text, int32_t speaker, float speed);
void acclivitas_audio_free(AcclivitasAudio audio);
