#include <jni.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <strings.h>
#include <stdint.h>
#include <math.h>
#include <fcntl.h>
#include <unistd.h>
#include <soxr.h>

/* SoundTouch bridge */
extern void* st_create(unsigned sr, unsigned ch, float tempo, float pitch);
extern void st_destroy(void* p);
extern int st_set(void* p, float tempo, float pitch);
extern int st_put(void* p, const float* data, unsigned frames);
extern unsigned st_available(void* p);
extern unsigned st_receive(void* p, float* data, unsigned frames);
extern void st_flush(void* p);
extern void st_clear(void* p);
#define DR_FLAC_IMPLEMENTATION
#include "dr_flac.h"
#define DR_WAV_IMPLEMENTATION
#include "dr_wav.h"
#define DR_MP3_IMPLEMENTATION
#include "dr_mp3.h"
#ifndef M_PI
#define M_PI 3.14159265358979323846
#endif

static int lfd = -1;
static void cr(const char *t) {
    if (lfd < 0) return;
    char b[48]; memset(b, ' ', 47); b[47] = '\n';
    size_t n = strlen(t); if (n > 46) n = 46;
    memcpy(b, t, n); pwrite(lfd, b, 48, 0);
}
JNIEXPORT void JNICALL Java_com_flacplay_player_Native_setLog(JNIEnv *e, jclass c, jstring path) {
    const char *p = (*e)->GetStringUTFChars(e, path, 0);
    lfd = open(p, O_WRONLY | O_CREAT | O_TRUNC, 0600);
    (*e)->ReleaseStringUTFChars(e, path, p);
}

static volatile double g_speed = 1.0;
static volatile float g_pitch = 1.0f;
static volatile int g_pitchLinked = 1;
static volatile int g_paramver = 0;
static volatile int g_spver = 0;
static float g_gain[10];
static volatile int g_eqon = 0, g_eqver = 0;
static volatile float g_pre = 0;
/* Параметрический эквалайзер: до PEQ_MAX полос {тип, частота Hz, усиление dB, Q}.
   Типы: 0 peak, 1 low shelf, 2 high shelf, 3 low-pass, 4 high-pass, 5 notch */
#define PEQ_MAX 16
static float g_pb[PEQ_MAX][4];
static volatile int g_pn = 0, g_peqon = 0, g_peqver = 0;
static volatile float g_ppre = 0;
/* ReplayGain: линейный множитель громкости (1.0 = выкл) */
static volatile float g_rg = 1.0f;
static const double FQ[10] = {31.25, 62.5, 125, 250, 500, 1000, 2000, 4000, 8000, 16000};


/* ===================== REVERB (Freeverb-style) =====================
   g_rv: 0 on, 1 dry, 2 wet, 3 decay RT60 (s), 4 size (delay scale),
         5 damping (0..1), 6 pre-delay (ms), 7 width (0..1),
         8 low cut (Hz), 9 high cut (Hz) */
static volatile int g_rvVer = 0;
static volatile float g_rv[10] = {0.0f, 1.0f, 0.3f, 1.8f, 1.0f, 0.5f, 20.0f, 1.0f, 80.0f, 10000.0f};

#define RV_NC 8
#define RV_NA 4
#define RV_SPREAD 23
#define RV_MAXSIZE 2.0
static const int RV_CT[RV_NC] = {1116, 1188, 1277, 1356, 1422, 1491, 1557, 1617};
static const int RV_AT[RV_NA] = {556, 441, 341, 225};

typedef struct {
    float *cb[2][RV_NC]; int cmax[2][RV_NC], clen[2][RV_NC], cidx[2][RV_NC];
    float cst[2][RV_NC], cfb[2][RV_NC];
    float *ab[2][RV_NA]; int alen[2][RV_NA], aidx[2][RV_NA];
    float *pd; int pdcap, pdidx, pdlen;
    double hpC[5], lpC[5], hpS[2][2], lpS[2][2];
    int hpOn, lpOn;
    float damp, dry, wet, wA, wB;
    int ver; double sr;
} Rv;

JNIEXPORT void JNICALL Java_com_flacplay_player_Native_setReverb(JNIEnv *e, jclass c, jfloatArray a) {
    if (!a || (*e)->GetArrayLength(e, a) < 10) return;
    float t[10];
    (*e)->GetFloatArrayRegion(e, a, 0, 10, t);
    for (int i = 0; i < 10; i++) if (!isfinite(t[i])) t[i] = g_rv[i];
    for (int i = 0; i < 10; i++) g_rv[i] = t[i];
    g_rvVer++;
}

typedef struct Dec Dec;

static volatile int g_enhMode = 0; /* 0 off, 1 mix, 2 solo-only-synth */
static volatile int g_enhVer = 0;
static void enh_recalc(Dec *d);

static void biquad_calc(int hp, double fc, double fs, double q, double *c) {
    if (fc < 10) fc = 10;
    if (fc > fs * 0.49) fc = fs * 0.49;
    double w0 = 2.0 * M_PI * fc / fs;
    double cosw = cos(w0), sinw = sin(w0);
    double alpha = sinw / (2.0 * q);
    double b0, b1, b2, a0, a1, a2;
    if (hp) { b0 = (1.0 + cosw) / 2.0; b1 = -(1.0 + cosw); b2 = (1.0 + cosw) / 2.0; }
    else { b0 = (1.0 - cosw) / 2.0; b1 = 1.0 - cosw; b2 = (1.0 - cosw) / 2.0; }
    a0 = 1.0 + alpha; a1 = -2.0 * cosw; a2 = 1.0 - alpha;
    c[0] = b0 / a0; c[1] = b1 / a0; c[2] = b2 / a0; c[3] = a1 / a0; c[4] = a2 / a0;
}

static float biquad_run(const double *c, double *z, float in) {
    double v = in;
    double y = c[0] * v + z[0];
    z[0] = c[1] * v - c[3] * y + z[1];
    z[1] = c[2] * v - c[4] * y;
    return (float)y;
}

JNIEXPORT void JNICALL Java_com_flacplay_player_Native_setEnh(JNIEnv *e, jclass c, jint mode) {
    if (mode < 0) mode = 0;
    if (mode > 2) mode = 2;
    g_enhMode = mode;
    g_enhVer++;
}

struct Dec {
    int wav; drflac *f; drwav *w; int mp3; drmp3 *m;
    unsigned sr, ch, bits; unsigned long long total;
    int32_t *tmp; size_t cap; uint8_t *out; size_t ocap;
    soxr_t sx; unsigned osr; double irate; int spver, eqver;
    void *soundtouch;
    int stver, stFlushed, stLinked;
    float *stbuf;
    size_t stcap, stpend, stoff;
    float *fin; size_t fincap, pend, off; int eof;
    float *fo; size_t focap; uint32_t rng;
    long long inpos;
    int act[10]; double bq[10][5]; double st[10][2][2];
    char *path; int enhVer;
    int eqAny; drmp3_seek_point *mp3sp; drmp3_uint32 mp3spn;
    int peqver, peqAny; int pact[PEQ_MAX]; double pbq[PEQ_MAX][5]; double pst[PEQ_MAX][2][2];
    double enhInHpC[5], enhInLpC[5], enhOutHpC[5], enhOutLpC[5];
    double lpBassC[5], hpBassC[5];
    double enhInHpSt[2][2], enhInLpSt[2][2];
    double enhOutHpSt[2][2], enhOutLpSt[2][2];
    double hpPreSt[2][2], hpPostSt[2][2], lpBassSt[2][2], hpBassSt[2][2];
    Rv *rv; int rvfail, rvWasOn;
    /* внешний декодер (Java Mc: MediaCodec для m4a/aac/ogg/opus) */
    int ext; jobject jsrc; JNIEnv *env;
    jmethodID mRead, mSeek, mClose;
    jfloatArray jbuf; size_t jbufcap;
};


static void enh_recalc(Dec *d) {
    d->enhVer = g_enhVer;
    double fs = d->osr ? d->osr : d->sr;

    if (fs >= 40000.0) {
        double hi = fmin(20000.0, fs * 0.45);
        biquad_calc(1, 7000.0, fs, 0.707, d->enhInHpC);
        biquad_calc(0, hi * 0.5, fs, 0.707, d->enhInLpC);
        biquad_calc(1, 14000.0, fs, 0.707, d->enhOutHpC);
        biquad_calc(0, hi, fs, 0.707, d->enhOutLpC);
    }

    biquad_calc(0, 150, fs, 0.707, d->lpBassC);
    biquad_calc(1, 80, fs, 0.707, d->hpBassC);
}

static void enh_apply(Dec *d, float *x, size_t frames) {
    int mode = g_enhMode;
    if (mode == 0 || !d->mp3) return;

    double fs = d->osr ? d->osr : d->sr;
    int highEnabled = fs >= 40000.0;
    unsigned ch = d->ch > 2 ? 2 : d->ch;

    for (size_t f = 0; f < frames; f++) {
        for (unsigned c = 0; c < ch; c++) {
            size_t idx = f * d->ch + c;
            float in = x[idx];
            float synth = 0.0f;

            if (highEnabled) {
                float band = biquad_run(d->enhInHpC, d->enhInHpSt[c], in);
                band = biquad_run(d->enhInLpC, d->enhInLpSt[c], band);

                float doubled = band * band;
                float hi = biquad_run(d->enhOutHpC, d->enhOutHpSt[c], doubled);
                hi = biquad_run(d->enhOutLpC, d->enhOutLpSt[c], hi);
                synth += hi * 15.8f;
            }

            float bassIn = biquad_run(d->lpBassC, d->lpBassSt[c], in);
            float bassShaped = bassIn * fabsf(bassIn) * 2.0f;
            float bassHarm = biquad_run(d->hpBassC, d->hpBassSt[c], bassShaped);
            synth += bassHarm * 0.22f;

            x[idx] = (mode == 2) ? synth : (in + synth);
        }
    }
}



/* ===================== внешний декодер (Java Mc) ===================== */
static int ext_match(const char *p) {
    static const char *x[] = {".m4a", ".aac", ".ogg", ".opus", ".oga", ".mka"};
    size_t pl = strlen(p);
    for (size_t i = 0; i < sizeof x / sizeof x[0]; i++) {
        size_t l = strlen(x[i]);
        if (pl > l && strcasecmp(p + pl - l, x[i]) == 0) return 1;
    }
    return 0;
}

static int ext_open(JNIEnv *e, Dec *d, const char *p) {
    jclass k = (*e)->FindClass(e, "com/flacplay/player/Mc");
    if (!k) { (*e)->ExceptionClear(e); return 0; }
    jmethodID mo = (*e)->GetStaticMethodID(e, k, "open", "(Ljava/lang/String;)Lcom/flacplay/player/Mc;");
    jmethodID mSr = (*e)->GetMethodID(e, k, "sr", "()I");
    jmethodID mCh = (*e)->GetMethodID(e, k, "ch", "()I");
    jmethodID mTot = (*e)->GetMethodID(e, k, "total", "()J");
    d->mRead = (*e)->GetMethodID(e, k, "read", "([FI)I");
    d->mSeek = (*e)->GetMethodID(e, k, "seek", "(J)V");
    d->mClose = (*e)->GetMethodID(e, k, "close", "()V");
    if (!mo || !mSr || !mCh || !mTot || !d->mRead || !d->mSeek || !d->mClose) { (*e)->ExceptionClear(e); return 0; }
    jstring js = (*e)->NewStringUTF(e, p);
    if (!js) { (*e)->ExceptionClear(e); return 0; }
    jobject o = (*e)->CallStaticObjectMethod(e, k, mo, js);
    (*e)->DeleteLocalRef(e, js);
    if ((*e)->ExceptionCheck(e)) { (*e)->ExceptionClear(e); return 0; }
    if (!o) return 0;
    d->jsrc = (*e)->NewGlobalRef(e, o);
    (*e)->DeleteLocalRef(e, o);
    if (!d->jsrc) return 0;
    jint isr = (*e)->CallIntMethod(e, d->jsrc, mSr);
    if ((*e)->ExceptionCheck(e)) { (*e)->ExceptionClear(e); return 0; }
    jint ich = (*e)->CallIntMethod(e, d->jsrc, mCh);
    if ((*e)->ExceptionCheck(e)) { (*e)->ExceptionClear(e); return 0; }
    jlong itot = (*e)->CallLongMethod(e, d->jsrc, mTot);
    if ((*e)->ExceptionCheck(e)) { (*e)->ExceptionClear(e); itot = 0; }
    d->sr = isr > 0 ? (unsigned)isr : 0;
    d->ch = ich > 0 ? (unsigned)ich : 0;
    d->total = itot > 0 ? (unsigned long long)itot : 0;
    d->bits = 16;
    d->ext = 1;
    d->env = e;
    return d->sr > 0 && d->ch > 0 && d->ch <= 8;
}

static void ext_free(JNIEnv *e, Dec *d) {
    if (!d->jsrc) return;
    (*e)->CallVoidMethod(e, d->jsrc, d->mClose);
    if ((*e)->ExceptionCheck(e)) (*e)->ExceptionClear(e);
    (*e)->DeleteGlobalRef(e, d->jsrc);
    d->jsrc = 0;
    if (d->jbuf) { (*e)->DeleteGlobalRef(e, d->jbuf); d->jbuf = 0; d->jbufcap = 0; }
}

JNIEXPORT void JNICALL Java_com_flacplay_player_Native_setGain(JNIEnv *e, jclass c, jfloat lin) {
    if (!isfinite(lin) || lin <= 0.0f) lin = 1.0f;
    if (lin > 8.0f) lin = 8.0f;
    g_rg = lin;
}

JNIEXPORT jlong JNICALL Java_com_flacplay_player_Native_open(JNIEnv *e, jclass c, jstring path) {
    if (!path) return 0;
    const char *p = (*e)->GetStringUTFChars(e, path, 0);
    if (!p) return 0;
    Dec *d = calloc(1, sizeof *d);
    if (!d) { (*e)->ReleaseStringUTFChars(e, path, p); return 0; }
    d->rng = 2463534242u; d->spver = -1; d->stver = -1; d->stLinked = -1; d->eqver = -1; d->peqver = -1;
    unsigned char magic[4] = {0};
    FILE *fp = fopen(p, "rb");
    if (fp) { if (fread(magic, 1, 4, fp) != 4) memset(magic, 0, 4); fclose(fp); }
    int ok = 0;
    size_t pl = strlen(p);
    int extMp3 = pl > 4 && strcasecmp(p + pl - 4, ".mp3") == 0;
    int isFlac = !memcmp(magic, "fLaC", 4);
    int isRiff = !memcmp(magic, "RIFF", 4) || !memcmp(magic, "RF64", 4);
    int sniffMp3 = !memcmp(magic, "ID3", 3) || (magic[0] == 0xFF && (magic[1] & 0xE0) == 0xE0);
    int isExt = ext_match(p);
    if (isExt) {
        ok = ext_open(e, d, p);
        if (!ok) ext_free(e, d);
    } else if (!isFlac && !isRiff && (extMp3 || sniffMp3)) {
        d->mp3 = 1; d->m = malloc(sizeof(drmp3));
        if (d->m && drmp3_init_file(d->m, p, NULL)) {
            d->sr = d->m->sampleRate; d->ch = d->m->channels; d->bits = 16;
            d->total = drmp3_get_pcm_frame_count(d->m); ok = d->sr > 0 && d->ch > 0;
            if (!ok) { drmp3_uninit(d->m); free(d->m); d->m = 0; }
        } else { free(d->m); d->m = 0; }
    } else if (isFlac) {
        d->f = drflac_open_file(p, NULL);
        if (d->f) { d->sr = d->f->sampleRate; d->ch = d->f->channels; d->bits = d->f->bitsPerSample; d->total = d->f->totalPCMFrameCount; ok = 1; }
    } else {
        d->wav = 1;
        d->w = malloc(sizeof(drwav));
        if (d->w && drwav_init_file(d->w, p, NULL)) { d->sr = d->w->sampleRate; d->ch = d->w->channels; d->bits = d->w->bitsPerSample; d->total = d->w->totalPCMFrameCount; ok = 1; }
        else { free(d->w); d->w = 0; }
    }
    (*e)->ReleaseStringUTFChars(e, path, p);
    if (!ok) { free(d); return 0; }
    /* path нужен только для диагностики; на ошибке не утекает */
    d->path = NULL;
    return (jlong)(intptr_t)d;
}

JNIEXPORT jlongArray JNICALL Java_com_flacplay_player_Native_info(JNIEnv *e, jclass c, jlong h) {
    Dec *d = (Dec *)(intptr_t)h;
    if (!d) return NULL;
    jlong v[4] = {d->sr, d->ch, d->bits, (jlong)d->total};
    jlongArray r = (*e)->NewLongArray(e, 4);
    (*e)->SetLongArrayRegion(e, r, 0, 4, v);
    return r;
}

static int rebuild(Dec *d) {
    cr("rebuild");
    if (d->sx) { soxr_delete(d->sx); d->sx = 0; }
    d->spver = g_spver;
    if (!d->osr) d->osr = d->sr;
    d->irate = d->sr * (g_pitchLinked ? g_speed : 1.0);
    if (fabs(d->irate - d->osr) < 1e-6) return 0;
    soxr_io_spec_t io = soxr_io_spec(SOXR_FLOAT32_I, SOXR_FLOAT32_I);
    soxr_quality_spec_t q = soxr_quality_spec(SOXR_VHQ, 0);
    q.passband_end = 0.99;
    soxr_runtime_spec_t rt = soxr_runtime_spec(1);
    soxr_error_t err = 0;
    d->sx = soxr_create(d->irate, d->osr, d->ch, &err, &io, &q, &rt);
    return d->sx ? 0 : -1;
}

JNIEXPORT jint JNICALL Java_com_flacplay_player_Native_setOut(JNIEnv *e, jclass c, jlong h, jint osr) {
    Dec *d = (Dec *)(intptr_t)h;
    d->osr = osr; d->pend = d->off = 0; d->eof = 0; d->eqver = -1; d->peqver = -1;
    if (d->soundtouch) st_clear(d->soundtouch);
    d->stpend = d->stoff = 0;
    d->stFlushed = 0;
    if (d->mp3) {
        enh_recalc(d);
    }
    return rebuild(d);
}

JNIEXPORT void JNICALL Java_com_flacplay_player_Native_setSpeed(JNIEnv *e, jclass c, jdouble s) {
    if (s < 0.25) s = 0.25;
    if (s > 4.0) s = 4.0;
    g_speed = s; g_spver++;
}

JNIEXPORT void JNICALL Java_com_flacplay_player_Native_setPlaybackParams(
        JNIEnv *e, jclass c, jfloat speed, jfloat pitch, jboolean linked) {
    if (!isfinite(speed)) speed = 1.0f;
    if (!isfinite(pitch)) pitch = 1.0f;
    if (speed < 0.25f) speed = 0.25f;
    if (speed > 4.0f) speed = 4.0f;
    if (pitch < 0.25f) pitch = 0.25f;
    if (pitch > 4.0f) pitch = 4.0f;

    int oldLinked = g_pitchLinked;
    g_speed = speed;
    g_pitch = pitch;
    g_pitchLinked = linked ? 1 : 0;
    g_paramver++;
    if (oldLinked != (linked ? 1 : 0) || linked) g_spver++;
}

JNIEXPORT void JNICALL Java_com_flacplay_player_Native_setEq(JNIEnv *e, jclass c, jfloatArray g, jboolean on, jfloat pre) {
    (*e)->GetFloatArrayRegion(e, g, 0, 10, g_gain);
    g_pre = pre; g_eqon = on ? 1 : 0; g_eqver++;
}

JNIEXPORT jlong JNICALL Java_com_flacplay_player_Native_pos(JNIEnv *e, jclass c, jlong h) {
    Dec *d = (Dec *)(intptr_t)h;
    long long p;
    if (!g_pitchLinked && d->soundtouch) {
        long long queued = (long long)st_available(d->soundtouch)
                         + (long long)d->stpend;
        p = d->inpos - (long long)((double)queued * g_speed);
    } else {
        p = d->inpos - (long long)d->pend;
    }
    return p < 0 ? 0 : p;
}

static void eqcalc(Dec *d) {
    d->eqver = g_eqver;
    d->eqAny = 0;
    memset(d->st, 0, sizeof d->st);
    for (int i = 0; i < 10; i++) {
        double g = g_gain[i];
        d->act[i] = (fabs(g) >= 0.01 && FQ[i] < d->osr * 0.45);
        if (!d->act[i]) continue;
        d->eqAny = 1;
        double A = pow(10.0, g / 40.0), w0 = 2.0 * M_PI * FQ[i] / d->osr;
        double al = sin(w0) / (2.0 * 1.5), a0 = 1.0 + al / A;
        d->bq[i][0] = (1.0 + al * A) / a0;
        d->bq[i][1] = -2.0 * cos(w0) / a0;
        d->bq[i][2] = (1.0 - al * A) / a0;
        d->bq[i][3] = d->bq[i][1];
        d->bq[i][4] = (1.0 - al / A) / a0;
    }
}

static void eqapply(Dec *d, float *x, size_t frames) {
    unsigned ch = d->ch > 2 ? 2 : d->ch;
    double pre = pow(10.0, g_pre / 20.0);
    for (size_t f = 0; f < frames; f++) {
        for (unsigned c = 0; c < ch; c++) {
            double v = x[f * d->ch + c] * pre;
            for (int i = 0; i < 10; i++) {
                if (!d->act[i]) continue;
                double *b = d->bq[i], *z = d->st[i][c];
                double y = b[0] * v + z[0];
                z[0] = b[1] * v - b[3] * y + z[1];
                z[1] = b[2] * v - b[4] * y;
                v = y;
            }
            x[f * d->ch + c] = (float)v;
        }
    }
}

JNIEXPORT void JNICALL Java_com_flacplay_player_Native_setPeq(JNIEnv *e, jclass c, jfloatArray p, jboolean on, jfloat pre) {
    int n = 0;
    if (p) {
        jsize len = (*e)->GetArrayLength(e, p);
        n = len / 4;
        if (n > PEQ_MAX) n = PEQ_MAX;
        if (n > 0) (*e)->GetFloatArrayRegion(e, p, 0, n * 4, &g_pb[0][0]);
    }
    g_pn = n; g_ppre = pre; g_peqon = on ? 1 : 0; g_peqver++;
}

/* Коэффициенты бикваада по формулам Audio EQ Cookbook (RBJ), нормированы на a0:
   {b0, b1, b2, a1, a2}. Возвращает 0, если полоса ничего не меняет. */
static int peq_coef(int type, double f, double gdb, double q, double fs, double *o) {
    if (f < 10) f = 10;
    if (f > fs * 0.45) return 0;
    if (q < 0.05) q = 0.05;
    if (q > 30) q = 30;
    if ((type <= 2) && fabs(gdb) < 0.01) return 0;
    double w0 = 2.0 * M_PI * f / fs, cw = cos(w0), sw = sin(w0), al = sw / (2.0 * q);
    double b0, b1, b2, a0, a1, a2;
    if (type == 0) {
        double A = pow(10.0, gdb / 40.0);
        b0 = 1.0 + al * A; b1 = -2.0 * cw; b2 = 1.0 - al * A;
        a0 = 1.0 + al / A; a1 = -2.0 * cw; a2 = 1.0 - al / A;
    } else if (type == 1 || type == 2) {
        double A = pow(10.0, gdb / 40.0), sA = sqrt(A);
        if (type == 1) {
            b0 = A * ((A + 1) - (A - 1) * cw + 2 * sA * al);
            b1 = 2 * A * ((A - 1) - (A + 1) * cw);
            b2 = A * ((A + 1) - (A - 1) * cw - 2 * sA * al);
            a0 = (A + 1) + (A - 1) * cw + 2 * sA * al;
            a1 = -2 * ((A - 1) + (A + 1) * cw);
            a2 = (A + 1) + (A - 1) * cw - 2 * sA * al;
        } else {
            b0 = A * ((A + 1) + (A - 1) * cw + 2 * sA * al);
            b1 = -2 * A * ((A - 1) + (A + 1) * cw);
            b2 = A * ((A + 1) + (A - 1) * cw - 2 * sA * al);
            a0 = (A + 1) - (A - 1) * cw + 2 * sA * al;
            a1 = 2 * ((A - 1) - (A + 1) * cw);
            a2 = (A + 1) - (A - 1) * cw - 2 * sA * al;
        }
    } else if (type == 3) {
        b0 = (1.0 - cw) / 2.0; b1 = 1.0 - cw; b2 = (1.0 - cw) / 2.0;
        a0 = 1.0 + al; a1 = -2.0 * cw; a2 = 1.0 - al;
    } else if (type == 4) {
        b0 = (1.0 + cw) / 2.0; b1 = -(1.0 + cw); b2 = (1.0 + cw) / 2.0;
        a0 = 1.0 + al; a1 = -2.0 * cw; a2 = 1.0 - al;
    } else {
        b0 = 1.0; b1 = -2.0 * cw; b2 = 1.0;
        a0 = 1.0 + al; a1 = -2.0 * cw; a2 = 1.0 - al;
    }
    o[0] = b0 / a0; o[1] = b1 / a0; o[2] = b2 / a0; o[3] = a1 / a0; o[4] = a2 / a0;
    return 1;
}

static void peqcalc(Dec *d) {
    d->peqver = g_peqver;
    d->peqAny = 0;
    double fs = d->osr ? d->osr : d->sr;
    int n = g_pn;
    for (int i = 0; i < PEQ_MAX; i++) {
        int was = d->pact[i];
        int on = 0;
        if (i < n) on = peq_coef((int)g_pb[i][0], g_pb[i][1], g_pb[i][2], g_pb[i][3], fs, d->pbq[i]);
        d->pact[i] = on;
        if (on) { d->peqAny = 1; if (!was) memset(d->pst[i], 0, sizeof d->pst[i]); }
    }
}

static void peqapply(Dec *d, float *x, size_t frames) {
    unsigned ch = d->ch > 2 ? 2 : d->ch;
    double pre = pow(10.0, g_ppre / 20.0);
    for (size_t f = 0; f < frames; f++) {
        for (unsigned c = 0; c < ch; c++) {
            double v = x[f * d->ch + c] * pre;
            for (int i = 0; i < PEQ_MAX; i++) {
                if (!d->pact[i]) continue;
                double *b = d->pbq[i], *z = d->pst[i][c];
                double y = b[0] * v + z[0];
                z[0] = b[1] * v - b[3] * y + z[1];
                z[1] = b[2] * v - b[4] * y;
                v = y;
            }
            x[f * d->ch + c] = (float)v;
        }
    }
}

/* Мягкий лимитер: линейно до 0.89, дальше плавно сжимает к 1.0.
   Включается только когда работают EQ/улучшатель, чтобы не трогать чистый сигнал. */
static void softclip(float *x, size_t n) {
    const float k = 0.89f, r = 1.0f - 0.89f;
    for (size_t i = 0; i < n; i++) {
        float v = x[i], a = fabsf(v);
        if (a > k) {
            float y = k + r * tanhf((a - k) / r);
            x[i] = v < 0 ? -y : y;
        }
    }
}


static float clampf(float v, float lo, float hi) { return v < lo ? lo : (v > hi ? hi : v); }

static void rv_free(Dec *d) {
    Rv *r = d->rv;
    if (!r) return;
    for (int c = 0; c < 2; c++) {
        for (int i = 0; i < RV_NC; i++) free(r->cb[c][i]);
        for (int i = 0; i < RV_NA; i++) free(r->ab[c][i]);
    }
    free(r->pd);
    free(r);
    d->rv = NULL;
}

static void rv_clear(Dec *d) {
    Rv *r = d->rv;
    if (!r) return;
    for (int c = 0; c < 2; c++) {
        for (int i = 0; i < RV_NC; i++) {
            memset(r->cb[c][i], 0, sizeof(float) * (size_t)r->cmax[c][i]);
            r->cidx[c][i] = 0; r->cst[c][i] = 0.0f;
        }
        for (int i = 0; i < RV_NA; i++) {
            memset(r->ab[c][i], 0, sizeof(float) * (size_t)r->alen[c][i]);
            r->aidx[c][i] = 0;
        }
    }
    memset(r->pd, 0, sizeof(float) * (size_t)r->pdcap);
    r->pdidx = 0;
    memset(r->hpS, 0, sizeof r->hpS); memset(r->lpS, 0, sizeof r->lpS);
}

static int rv_alloc(Dec *d) {
    double sr = d->osr ? d->osr : d->sr;
    if (sr < 8000.0) sr = 8000.0;
    double scale = sr / 44100.0;
    Rv *r = calloc(1, sizeof *r);
    if (!r) return -1;
    d->rv = r;
    r->sr = sr; r->ver = -1;
    for (int c = 0; c < 2; c++) {
        int sp = c ? RV_SPREAD : 0;
        for (int i = 0; i < RV_NC; i++) {
            int mx = (int)ceil((RV_CT[i] + sp) * scale * RV_MAXSIZE) + 8;
            r->cmax[c][i] = mx;
            r->cb[c][i] = calloc((size_t)mx, sizeof(float));
            if (!r->cb[c][i]) goto fail;
            r->clen[c][i] = (int)((RV_CT[i] + sp) * scale);
        }
        for (int i = 0; i < RV_NA; i++) {
            int ln = (int)((RV_AT[i] + sp) * scale);
            if (ln < 2) ln = 2;
            r->alen[c][i] = ln;
            r->ab[c][i] = calloc((size_t)ln, sizeof(float));
            if (!r->ab[c][i]) goto fail;
        }
    }
    r->pdcap = (int)(sr * 0.25) + 8;
    r->pd = calloc((size_t)r->pdcap, sizeof(float));
    if (!r->pd) goto fail;
    return 0;
fail:
    rv_free(d);
    return -1;
}

static void rv_recalc(Dec *d) {
    Rv *r = d->rv;
    float p[10];
    int ver = g_rvVer;
    for (int i = 0; i < 10; i++) p[i] = g_rv[i];
    r->ver = ver;
    double sr = r->sr, scale = sr / 44100.0;
    float size = clampf(p[4], 0.5f, (float)RV_MAXSIZE);
    float rt60 = clampf(p[3], 0.1f, 20.0f);
    for (int c = 0; c < 2; c++) {
        int sp = c ? RV_SPREAD : 0;
        for (int i = 0; i < RV_NC; i++) {
            int ln = (int)((RV_CT[i] + sp) * scale * size);
            if (ln < 8) ln = 8;
            if (ln > r->cmax[c][i]) ln = r->cmax[c][i];
            r->clen[c][i] = ln;
            if (r->cidx[c][i] >= ln) r->cidx[c][i] = 0;
            double fb = pow(10.0, -3.0 * (double)ln / (sr * (double)rt60));
            if (fb > 0.995) fb = 0.995;
            r->cfb[c][i] = (float)fb;
        }
    }
    r->damp = clampf(p[5], 0.0f, 1.0f) * 0.85f;
    r->dry = clampf(p[1], 0.0f, 1.0f);
    r->wet = clampf(p[2], 0.0f, 1.0f) * 3.0f;
    float w = clampf(p[7], 0.0f, 1.0f);
    r->wA = (1.0f + w) * 0.5f; r->wB = (1.0f - w) * 0.5f;
    int pdl = (int)(clampf(p[6], 0.0f, 200.0f) * 0.001 * sr);
    if (pdl > r->pdcap - 2) pdl = r->pdcap - 2;
    r->pdlen = pdl;
    if (r->pdidx >= r->pdcap) r->pdidx = 0;
    float lowcut = clampf(p[8], 20.0f, 2000.0f);
    float highcut = clampf(p[9], 1000.0f, 20000.0f);
    r->hpOn = lowcut > 25.0f;
    r->lpOn = highcut < sr * 0.45 && highcut < 19900.0f;
    if (r->hpOn) biquad_calc(1, lowcut, sr, 0.707, r->hpC);
    if (r->lpOn) biquad_calc(0, highcut, sr, 0.707, r->lpC);
}

/* in-place: x has d->ch interleaved channels (1 or 2 handled) */
static void rv_process(Dec *d, float *x, size_t frames) {
    if (d->rvfail) return;
    if (!d->rv) {
        if (rv_alloc(d) != 0) { d->rvfail = 1; return; }
    }
    Rv *r = d->rv;
    if (r->ver != g_rvVer) rv_recalc(d);
    unsigned ch = d->ch > 2 ? 2 : d->ch;
    unsigned nc = ch > 1 ? 2 : 1;
    const float damp1 = r->damp, damp2 = 1.0f - r->damp;
    for (size_t f = 0; f < frames; f++) {
        float inL = x[f * d->ch];
        float inR = ch > 1 ? x[f * d->ch + 1] : inL;
        float mono = (inL + inR) * 0.5f * 0.015f + 1e-18f;
        float del = mono;
        if (r->pdlen > 0) {
            r->pd[r->pdidx] = mono;
            int ri = r->pdidx - r->pdlen;
            if (ri < 0) ri += r->pdcap;
            del = r->pd[ri];
            if (++r->pdidx >= r->pdcap) r->pdidx = 0;
        }
        float wc[2] = {0.0f, 0.0f};
        for (unsigned c = 0; c < nc; c++) {
            float acc = 0.0f;
            for (int i = 0; i < RV_NC; i++) {
                float *b = r->cb[c][i];
                int ix = r->cidx[c][i];
                float o = b[ix];
                float st = o * damp2 + r->cst[c][i] * damp1;
                r->cst[c][i] = st;
                b[ix] = del + st * r->cfb[c][i];
                if (++ix >= r->clen[c][i]) ix = 0;
                r->cidx[c][i] = ix;
                acc += o;
            }
            for (int i = 0; i < RV_NA; i++) {
                float *b = r->ab[c][i];
                int ix = r->aidx[c][i];
                float bo = b[ix];
                b[ix] = acc + bo * 0.5f;
                acc = bo - acc;
                if (++ix >= r->alen[c][i]) ix = 0;
                r->aidx[c][i] = ix;
            }
            wc[c] = acc;
        }
        float wl, wr;
        if (nc > 1) {
            wl = wc[0] * r->wA + wc[1] * r->wB;
            wr = wc[1] * r->wA + wc[0] * r->wB;
        } else { wl = wr = wc[0]; }
        if (r->hpOn) { wl = biquad_run(r->hpC, r->hpS[0], wl); wr = biquad_run(r->hpC, r->hpS[1], wr); }
        if (r->lpOn) { wl = biquad_run(r->lpC, r->lpS[0], wl); wr = biquad_run(r->lpC, r->lpS[1], wr); }
        x[f * d->ch] = inL * r->dry + wl * r->wet;
        if (ch > 1) x[f * d->ch + 1] = inR * r->dry + wr * r->wet;
    }
}

static size_t rd(Dec *d, size_t frames, float *dst) {
    if (d->ext) {
        JNIEnv *en = d->env;
        if (!en || !d->jsrc) return 0;
        size_t need = frames * d->ch;
        if (d->jbufcap < need) {
            if (d->jbuf) { (*en)->DeleteGlobalRef(en, d->jbuf); d->jbuf = 0; d->jbufcap = 0; }
            jfloatArray la = (*en)->NewFloatArray(en, (jsize)need);
            if (!la) { (*en)->ExceptionClear(en); return 0; }
            d->jbuf = (jfloatArray)(*en)->NewGlobalRef(en, la);
            (*en)->DeleteLocalRef(en, la);
            if (!d->jbuf) return 0;
            d->jbufcap = need;
        }
        jint g = (*en)->CallIntMethod(en, d->jsrc, d->mRead, d->jbuf, (jint)frames);
        if ((*en)->ExceptionCheck(en)) { (*en)->ExceptionClear(en); return 0; }
        if (g <= 0) return 0;
        if ((size_t)g > frames) g = (jint)frames;
        (*en)->GetFloatArrayRegion(en, d->jbuf, 0, (jsize)((size_t)g * d->ch), dst);
        d->inpos += g;
        return (size_t)g;
    }
    if (d->mp3) {
        unsigned long long g = drmp3_read_pcm_frames_f32(d->m, frames, dst);
        d->inpos += g;
        return (size_t)g;
    }
    size_t need = frames * d->ch;
    if (d->cap < need) {
        int32_t *nt = realloc(d->tmp, need * 4);
        if (!nt) return 0;
        d->tmp = nt; d->cap = need;
    }
    unsigned long long got = d->wav ? drwav_read_pcm_frames_s32(d->w, frames, d->tmp)
                                    : drflac_read_pcm_frames_s32(d->f, frames, d->tmp);
    size_t n = (size_t)got * d->ch;
    for (size_t i = 0; i < n; i++) dst[i] = (float)((double)d->tmp[i] / 2147483648.0);
    d->inpos += got;
    return (size_t)got;
}

static float urand(Dec *d) {
    uint32_t x = d->rng; x ^= x << 13; x ^= x >> 17; x ^= x << 5; d->rng = x;
    return (float)(x >> 8) * (1.0f / 16777216.0f);
}

/* mode: 16 = s16, 24 = packed s24, 32 = s32, 0 = float. frames = OUTPUT frames */

static int st_read_frames(Dec *d, size_t frames, float *dst,
                          size_t *out_frames) {
    size_t got = 0;
    const size_t chunk = 4096;
    int stalled = 0;
    unsigned ch = d->ch;

    while (got < frames) {

        /* Остаток SoundTouch уже передан в SoXR. */
        if (d->stpend) {
            size_t idone = 0, odone = 0;

            soxr_error_t er = soxr_process(
                d->sx,
                d->stbuf + d->stoff * ch,
                d->stpend,
                &idone,
                dst + got * ch,
                frames - got,
                &odone
            );

            if (er) return -1;

            d->stoff += idone;
            d->stpend -= idone;
            got += odone;

            if (!d->stpend) d->stoff = 0;

            if (!idone && !odone) {
                if (++stalled > 8) break;
            } else {
                stalled = 0;
            }
            continue;
        }

        /* Забираем готовые кадры SoundTouch. */
        unsigned avail = st_available(d->soundtouch);

        if (avail) {
            size_t take = avail > chunk ? chunk : avail;

            if (d->sx) {
                size_t need = chunk * ch;

                if (d->stcap < chunk) {
                    float *tmp = realloc(d->stbuf, need * sizeof(float));
                    if (!tmp) return -1;

                    d->stbuf = tmp;
                    d->stcap = chunk;
                }

                unsigned n = st_receive(
                    d->soundtouch, d->stbuf, (unsigned)take
                );

                if (!n) {
                    if (++stalled > 8) break;
                    continue;
                }

                d->stoff = 0;
                d->stpend = n;
                stalled = 0;
                continue;
            }

            if (take > frames - got) take = frames - got;

            unsigned n = st_receive(
                d->soundtouch,
                dst + got * ch,
                (unsigned)take
            );

            got += n;

            if (!n) {
                if (++stalled > 8) break;
            } else {
                stalled = 0;
            }
            continue;
        }

        /* Подаём SoundTouch следующую порцию PCM. */
        if (!d->eof) {
            size_t need = chunk * ch;

            if (d->fincap < need) {
                float *tmp = realloc(d->fin, need * sizeof(float));
                if (!tmp) return -1;

                d->fin = tmp;
                d->fincap = need;
            }

            size_t n = rd(d, chunk, d->fin);

            if (n) {
                if (st_put(d->soundtouch, d->fin, (unsigned)n) != 0)
                    return -1;

                stalled = 0;
            } else {
                d->eof = 1;

                if (!d->stFlushed) {
                    st_flush(d->soundtouch);
                    d->stFlushed = 1;
                }
            }
            continue;
        }

        /* SoundTouch закончил. Дренируем остаток SoXR. */
        if (d->sx) {
            size_t idone = 0, odone = 0;

            soxr_error_t er = soxr_process(
                d->sx, NULL, 0, &idone,
                dst + got * ch,
                frames - got,
                &odone
            );

            if (er) return -1;

            got += odone;

            if (!odone) break;
            continue;
        }

        break;
    }

    *out_frames = got;
    return 0;
}

JNIEXPORT jint JNICALL Java_com_flacplay_player_Native_read(JNIEnv *e, jclass c, jlong h, jbyteArray out, jint frames, jint mode) {
    Dec *d = (Dec *)(intptr_t)h;
    d->env = e;
    unsigned ch = d->ch;
    int bps = mode == 16 ? 2 : mode == 24 ? 3 : 4;
    int linked = g_pitchLinked ? 1 : 0;

    if (d->stver != g_paramver) {
        if (d->stLinked != linked) {
            if (d->soundtouch) st_clear(d->soundtouch);

            d->stpend = d->stoff = 0;
            d->pend = d->off = 0;
            d->eof = 0;
            d->stFlushed = 0;

            if (d->sx) soxr_clear(d->sx);
        }

        if (linked) {
            if (d->soundtouch) {
                st_destroy(d->soundtouch);
                d->soundtouch = 0;
            }
        } else {
            if (!d->soundtouch) {
                d->soundtouch = st_create(
                    d->sr, d->ch, (float)g_speed, g_pitch
                );
                if (!d->soundtouch) return -1;
            } else {
                if (st_set(
                    d->soundtouch, (float)g_speed, g_pitch
                ) != 0) return -1;
            }
        }

        d->stLinked = linked;
        d->stver = g_paramver;
    }

    if (d->spver != g_spver && rebuild(d) != 0) return -1;
    int eq = g_eqon;
    if (eq && d->eqver != g_eqver) eqcalc(d);
    /* плоский EQ (все полосы 0 dB, preamp 0) не должен ломать bit-perfect */
    int eqEff = eq && (d->eqAny || fabsf(g_pre) >= 0.01f);
    int peq = g_peqon;
    if (peq && d->peqver != g_peqver) peqcalc(d);
    int peqEff = peq && (d->peqAny || fabsf(g_ppre) >= 0.01f);
    int enhOn = d->mp3 && g_enhMode != 0;
    int rvOn = g_rv[0] > 0.5f && g_rv[2] > 0.0005f;
    float rgg = g_rg;
    int rgOn = fabsf(rgg - 1.0f) > 1e-4f;
    int fpath = d->mp3 || d->ext || rgOn || d->sx || eqEff || peqEff || rvOn || !linked || (mode == 16 && d->bits > 16);
    size_t got = 0;

    if (!fpath) {
        size_t need = (size_t)frames * ch;
        if (d->cap < need) {
            int32_t *nt = realloc(d->tmp, need * 4);
            if (!nt) return -1;
            d->tmp = nt; d->cap = need;
        }
        got = d->wav ? drwav_read_pcm_frames_s32(d->w, frames, d->tmp)
                     : drflac_read_pcm_frames_s32(d->f, frames, d->tmp);
        d->inpos += got;
        size_t n = got * ch, bytes = n * bps;
        if (d->ocap < bytes + 4) {
            uint8_t *no = realloc(d->out, bytes + 4);
            if (!no) return -1;
            d->out = no; d->ocap = bytes + 4;
        }
        uint8_t *o = d->out;
        for (size_t i = 0; i < n; i++) {
            int32_t v = d->tmp[i];
            if (mode == 16) { int16_t s = (int16_t)(v >> 16); memcpy(o + i * 2, &s, 2); }
            else if (mode == 24) { int32_t s = v >> 8; o[i*3] = s & 0xFF; o[i*3+1] = (s >> 8) & 0xFF; o[i*3+2] = (s >> 16) & 0xFF; }
            else if (mode == 32) { memcpy(o + i * 4, &v, 4); }
            else { float f = (float)((double)v / 2147483648.0); memcpy(o + i * 4, &f, 4); }
        }
        (*e)->SetByteArrayRegion(e, out, 0, (jsize)bytes, (jbyte *)o);
        return (jint)got;
    }

    size_t fneed = (size_t)frames * ch;
    if (d->focap < fneed) {
        float *nf = realloc(d->fo, fneed * 4);
        if (!nf) return -1;
        d->fo = nf; d->focap = fneed;
    }
    if (!linked) {
        if (st_read_frames(d, frames, d->fo, &got) != 0) return -1;
    } else if (!d->sx) {
        got = rd(d, frames, d->fo);
    } else {
        int guard = 0;
        while (got < (size_t)frames) {
            if (d->pend == 0 && !d->eof) {
                size_t want = (size_t)((double)(frames - got) * d->irate / d->osr) + 1;
                if (d->fincap < want * ch) {
                    float *nf = realloc(d->fin, want * ch * 4);
                    if (!nf) return -1;
                    d->fin = nf; d->fincap = want * ch;
                }
                size_t n = rd(d, want, d->fin);
                d->off = 0; d->pend = n;
                if (n == 0) d->eof = 1;
            }
            size_t idone = 0, odone = 0;
            soxr_error_t er = soxr_process(d->sx, d->pend ? d->fin + d->off * ch : NULL, d->pend, &idone,
                                           d->fo + got * ch, frames - got, &odone);
            if (er) break;
            d->off += idone; d->pend -= idone; got += odone;
            if (d->eof && d->pend == 0 && odone == 0) break;
            if (idone == 0 && odone == 0 && !d->eof) { if (++guard > 4) break; } else guard = 0;
        }
    }
    if (rgOn && got) { size_t rn = got * ch; for (size_t i = 0; i < rn; i++) d->fo[i] *= rgg; }
    if (eqEff && got) eqapply(d, d->fo, got);
    if (peqEff && got) peqapply(d, d->fo, got);
    if (got) enh_apply(d, d->fo, got);
    if (rvOn) {
        if (got) rv_process(d, d->fo, got);
        d->rvWasOn = 1;
    } else if (d->rvWasOn) {
        /* реверб выключили: сбрасываем хвост, чтобы он не вылез при следующем включении */
        rv_clear(d);
        d->rvWasOn = 0;
    }
    if ((eqEff || peqEff || enhOn || rvOn || rgg > 1.0f) && got) softclip(d->fo, got * ch);
    size_t n = got * ch, bytes = n * bps;
    if (d->ocap < bytes + 4) {
        uint8_t *no = realloc(d->out, bytes + 4);
        if (!no) return -1;
        d->out = no; d->ocap = bytes + 4;
    }
    uint8_t *o = d->out;
    for (size_t i = 0; i < n; i++) {
        float x = d->fo[i];
        if (mode == 16) {
            float y = x * 32768.0f + (urand(d) - urand(d));
            long v = lrintf(y); if (v > 32767) v = 32767; if (v < -32768) v = -32768;
            int16_t s = (int16_t)v; memcpy(o + i * 2, &s, 2);
        } else if (mode == 24) {
            long v = lrintf(x * 8388608.0f); if (v > 8388607) v = 8388607; if (v < -8388608) v = -8388608;
            o[i*3] = v & 0xFF; o[i*3+1] = (v >> 8) & 0xFF; o[i*3+2] = (v >> 16) & 0xFF;
        } else if (mode == 32) {
            double y = (double)x * 2147483648.0; if (y > 2147483647.0) y = 2147483647.0; if (y < -2147483648.0) y = -2147483648.0;
            int32_t s = (int32_t)y; memcpy(o + i * 4, &s, 4);
        } else { memcpy(o + i * 4, &x, 4); }
    }
    (*e)->SetByteArrayRegion(e, out, 0, (jsize)bytes, (jbyte *)o);
    return (jint)got;
}

JNIEXPORT void JNICALL Java_com_flacplay_player_Native_seek(JNIEnv *e, jclass c, jlong h, jlong frame) {
    Dec *d = (Dec *)(intptr_t)h;
    d->env = e;
    if (d->ext) {
        (*e)->CallVoidMethod(e, d->jsrc, d->mSeek, (jlong)frame);
        if ((*e)->ExceptionCheck(e)) (*e)->ExceptionClear(e);
    } else if (d->mp3) {
        /* Таблица seek строится лениво при первой перемотке: иначе drmp3 декодирует с начала */
        if (!d->mp3sp) {
            drmp3_uint32 n = 600;
            drmp3_seek_point *sp = malloc(n * sizeof *sp);
            if (sp && drmp3_calculate_seek_points(d->m, &n, sp) && n > 0) {
                if (drmp3_bind_seek_table(d->m, n, sp)) { d->mp3sp = sp; d->mp3spn = n; }
                else free(sp);
            } else free(sp);
            if (!d->mp3sp) d->mp3sp = (drmp3_seek_point *)1; /* не пытаться снова */
        }
        drmp3_seek_to_pcm_frame(d->m, (drmp3_uint64)frame);
    }
    else if (d->wav) drwav_seek_to_pcm_frame(d->w, (drwav_uint64)frame);
    else drflac_seek_to_pcm_frame(d->f, (drflac_uint64)frame);
    d->inpos = frame;
    d->pend = d->off = 0; d->eof = 0;
    memset(d->st, 0, sizeof d->st);
    memset(d->enhInHpSt, 0, sizeof d->enhInHpSt); memset(d->enhInLpSt, 0, sizeof d->enhInLpSt);
    memset(d->enhOutHpSt, 0, sizeof d->enhOutHpSt); memset(d->enhOutLpSt, 0, sizeof d->enhOutLpSt);
    memset(d->lpBassSt, 0, sizeof d->lpBassSt); memset(d->hpBassSt, 0, sizeof d->hpBassSt);
    if (d->sx) soxr_clear(d->sx);
    if (d->soundtouch) st_clear(d->soundtouch);
    d->stpend = d->stoff = 0;
    d->stFlushed = 0;
    rv_clear(d);
}

JNIEXPORT void JNICALL Java_com_flacplay_player_Native_close(JNIEnv *e, jclass c, jlong h) {
    Dec *d = (Dec *)(intptr_t)h;
    if (!d) return;
    if (d->soundtouch) st_destroy(d->soundtouch);
    if (d->sx) soxr_delete(d->sx);
    if (d->ext) ext_free(e, d);
    if (d->f) drflac_close(d->f);
    if (d->m) { drmp3_uninit(d->m); free(d->m); }
    if (d->w) { drwav_uninit(d->w); free(d->w); }
    if (d->mp3sp && d->mp3sp != (drmp3_seek_point *)1) free(d->mp3sp);
    rv_free(d);
    free(d->stbuf); free(d->tmp); free(d->out); free(d->fin); free(d->fo); free(d);
}
