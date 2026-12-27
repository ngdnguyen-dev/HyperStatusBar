#include <android/log.h>
#include <fcntl.h>
#include <jni.h>
#include <pthread.h>
#include <sys/stat.h>
#include <unistd.h>

#include <cstdint>
#include <cstring>
#include <string>
#include <vector>

#include "zygisk.hpp"

#define LOG_TAG "HyperStatusBar"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

static constexpr const char *DEX_PATH = "/data/adb/modules/hyperstatusbar/hyperstatusbar.dex";
static constexpr const char *CONFIG_PATH = "/data/adb/hyperstatusbar/config.json";
static constexpr const char *DEFAULT_CONFIG_PATH = "/data/adb/modules/hyperstatusbar/config.default.json";

namespace {

bool readAll(int fd, void *buf, size_t len) {
    auto *p = static_cast<uint8_t *>(buf);
    while (len > 0) {
        ssize_t n = read(fd, p, len);
        if (n <= 0) return false;
        p += n;
        len -= static_cast<size_t>(n);
    }
    return true;
}

bool writeAll(int fd, const void *buf, size_t len) {
    const auto *p = static_cast<const uint8_t *>(buf);
    while (len > 0) {
        ssize_t n = write(fd, p, len);
        if (n <= 0) return false;
        p += n;
        len -= static_cast<size_t>(n);
    }
    return true;
}

std::vector<uint8_t> readFileBytes(const char *path) {
    std::vector<uint8_t> out;
    int fd = open(path, O_RDONLY);
    if (fd < 0) return out;
    struct stat st {};
    if (fstat(fd, &st) == 0 && st.st_size > 0 && st.st_size < 32 * 1024 * 1024) {
        out.resize(static_cast<size_t>(st.st_size));
        if (!readAll(fd, out.data(), out.size())) {
            out.clear();
        }
    }
    close(fd);
    return out;
}

struct LoaderPayload {
    JavaVM *vm = nullptr;
    std::vector<uint8_t> dexBytes;
    std::string configJson;
};

void *injectThread(void *arg) {
    auto *payload = static_cast<LoaderPayload *>(arg);
    if (!payload || !payload->vm || payload->dexBytes.empty()) {
        delete payload;
        return nullptr;
    }

    JNIEnv *env = nullptr;
    if (payload->vm->AttachCurrentThread(&env, nullptr) != JNI_OK || !env) {
        LOGE("AttachCurrentThread failed");
        delete payload;
        return nullptr;
    }

    jclass activityThreadCls = env->FindClass("android/app/ActivityThread");
    if (!activityThreadCls) {
        env->ExceptionClear();
        LOGE("ActivityThread class not found");
        payload->vm->DetachCurrentThread();
        delete payload;
        return nullptr;
    }

    jmethodID currentAppMid = env->GetStaticMethodID(
        activityThreadCls, "currentApplication", "()Landroid/app/Application;");
    if (!currentAppMid) {
        env->ExceptionClear();
        LOGE("currentApplication method not found");
        payload->vm->DetachCurrentThread();
        delete payload;
        return nullptr;
    }

    jobject appObj = nullptr;
    for (int i = 0; i < 120; ++i) {
        appObj = env->CallStaticObjectMethod(activityThreadCls, currentAppMid);
        if (env->ExceptionCheck()) {
            env->ExceptionClear();
            appObj = nullptr;
        }
        if (appObj != nullptr) break;
        usleep(100 * 1000); // 100ms, up to 12 seconds
    }

    if (!appObj) {
        LOGE("Timed out waiting for SystemUI Application");
        payload->vm->DetachCurrentThread();
        delete payload;
        return nullptr;
    }

    // Give SystemUI a brief moment to inflate its status bar window
    usleep(800 * 1000);

    jclass contextCls = env->GetObjectClass(appObj);
    jmethodID getClassLoaderMid = env->GetMethodID(
        contextCls, "getClassLoader", "()Ljava/lang/ClassLoader;");
    jobject parentLoader = env->CallObjectMethod(appObj, getClassLoaderMid);

    jobject byteBuf = env->NewDirectByteBuffer(
        payload->dexBytes.data(), static_cast<jlong>(payload->dexBytes.size()));

    jclass dexLoaderCls = env->FindClass("dalvik/system/InMemoryDexClassLoader");
    jmethodID dexLoaderCtor = env->GetMethodID(
        dexLoaderCls, "<init>", "(Ljava/nio/ByteBuffer;Ljava/lang/ClassLoader;)V");
    jobject dexLoader = env->NewObject(dexLoaderCls, dexLoaderCtor, byteBuf, parentLoader);

    if (env->ExceptionCheck() || !dexLoader) {
        env->ExceptionDescribe();
        env->ExceptionClear();
        LOGE("Failed to create InMemoryDexClassLoader");
        payload->vm->DetachCurrentThread();
        delete payload;
        return nullptr;
    }

    jmethodID loadClassMid = env->GetMethodID(
        dexLoaderCls, "loadClass", "(Ljava/lang/String;)Ljava/lang/Class;");
    jstring entryClassName = env->NewStringUTF("com.hyperstatusbar.HyperStatusBarEntry");
    auto entryCls = static_cast<jclass>(env->CallObjectMethod(dexLoader, loadClassMid, entryClassName));

    if (env->ExceptionCheck() || !entryCls) {
        env->ExceptionDescribe();
        env->ExceptionClear();
        LOGE("Failed to load com.hyperstatusbar.HyperStatusBarEntry");
        payload->vm->DetachCurrentThread();
        delete payload;
        return nullptr;
    }

    jmethodID initMid = env->GetStaticMethodID(
        entryCls, "init", "(Landroid/app/Application;Ljava/lang/String;)V");
    if (env->ExceptionCheck() || !initMid) {
        env->ExceptionDescribe();
        env->ExceptionClear();
        LOGE("HyperStatusBarEntry.init not found");
        payload->vm->DetachCurrentThread();
        delete payload;
        return nullptr;
    }

    jstring cfgStr = env->NewStringUTF(payload->configJson.c_str());
    env->CallStaticVoidMethod(entryCls, initMid, appObj, cfgStr);
    if (env->ExceptionCheck()) {
        env->ExceptionDescribe();
        env->ExceptionClear();
        LOGE("HyperStatusBarEntry.init threw exception");
    } else {
        LOGI("HyperStatusBarEntry.init invoked successfully!");
    }

    payload->vm->DetachCurrentThread();
    // Free configJson buffer immediately; keep only dexBytes alive for InMemoryDexClassLoader!
    std::string().swap(payload->configJson);
    return nullptr;
}

class HyperStatusBarModule : public zygisk::ModuleBase {
public:
    void onLoad(zygisk::Api *api, JNIEnv *env) override {
        this->api = api;
        this->env = env;
    }

    void preAppSpecialize(zygisk::AppSpecializeArgs *args) override {
        if (!args || !args->nice_name) {
            api->setOption(zygisk::DLCLOSE_MODULE_LIBRARY);
            return;
        }
        const char *name = env->GetStringUTFChars(args->nice_name, nullptr);
        if (!name) {
            api->setOption(zygisk::DLCLOSE_MODULE_LIBRARY);
            return;
        }
        bool isSystemUI = (strcmp(name, "com.android.systemui") == 0);
        env->ReleaseStringUTFChars(args->nice_name, name);

        if (!isSystemUI) {
            api->setOption(zygisk::DLCLOSE_MODULE_LIBRARY);
            return;
        }

        targetSystemUI = true;
        int fd = api->connectCompanion();
        if (fd >= 0) {
            uint32_t dexLen = 0;
            if (readAll(fd, &dexLen, sizeof(dexLen)) && dexLen > 0 && dexLen < 32 * 1024 * 1024) {
                dexBytes.resize(dexLen);
                if (!readAll(fd, dexBytes.data(), dexLen)) {
                    dexBytes.clear();
                }
            }
            uint32_t cfgLen = 0;
            if (readAll(fd, &cfgLen, sizeof(cfgLen)) && cfgLen > 0 && cfgLen < 4 * 1024 * 1024) {
                configJson.resize(cfgLen);
                if (!readAll(fd, configJson.data(), cfgLen)) {
                    configJson.clear();
                }
            }
            close(fd);
            LOGI("Loaded from companion: dex=%zu bytes, cfg=%zu bytes", dexBytes.size(), configJson.size());
        } else {
            LOGE("Failed to connect to Zygisk companion");
        }
    }

    void postAppSpecialize(const zygisk::AppSpecializeArgs *args) override {
        (void)args;
        if (!targetSystemUI || dexBytes.empty()) {
            return;
        }
        JavaVM *vm = nullptr;
        if (env->GetJavaVM(&vm) != JNI_OK || !vm) {
            LOGE("GetJavaVM failed");
            return;
        }

        auto *payload = new LoaderPayload();
        payload->vm = vm;
        payload->dexBytes = std::move(dexBytes);
        payload->configJson = std::move(configJson);

        pthread_t tid;
        if (pthread_create(&tid, nullptr, injectThread, payload) == 0) {
            pthread_detach(tid);
        } else {
            LOGE("pthread_create failed");
            delete payload;
        }
    }

private:
    zygisk::Api *api = nullptr;
    JNIEnv *env = nullptr;
    bool targetSystemUI = false;
    std::vector<uint8_t> dexBytes;
    std::string configJson;
};

void companionHandler(int client) {
    auto dex = readFileBytes(DEX_PATH);
    uint32_t dexLen = static_cast<uint32_t>(dex.size());
    writeAll(client, &dexLen, sizeof(dexLen));
    if (dexLen > 0) {
        writeAll(client, dex.data(), dexLen);
    }

    auto cfg = readFileBytes(CONFIG_PATH);
    if (cfg.empty()) {
        cfg = readFileBytes(DEFAULT_CONFIG_PATH);
    }
    uint32_t cfgLen = static_cast<uint32_t>(cfg.size());
    writeAll(client, &cfgLen, sizeof(cfgLen));
    if (cfgLen > 0) {
        writeAll(client, cfg.data(), cfgLen);
    }
    close(client);
}

} // namespace

REGISTER_ZYGISK_MODULE(HyperStatusBarModule)
REGISTER_ZYGISK_COMPANION(companionHandler)
