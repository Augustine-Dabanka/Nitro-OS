#include <jni.h>
#include <string>

#if defined(__aarch64__)
static constexpr const char* kHostAbi = "arm64-v8a";
#elif defined(__arm__)
static constexpr const char* kHostAbi = "armeabi-v7a";
#elif defined(__x86_64__)
static constexpr const char* kHostAbi = "x86_64";
#elif defined(__i386__)
static constexpr const char* kHostAbi = "x86";
#else
static constexpr const char* kHostAbi = "unknown";
#endif

extern "C" JNIEXPORT jstring JNICALL
Java_dev_nitroos_RuntimeProbe_nativeReport(JNIEnv* env, jobject /* thiz */) {
    const std::string report =
        std::string("Nitro native research module loaded\n") +
        "Host ABI: " + kHostAbi + "\n" +
        "Native layer: C++17 / Android NDK\n" +
        "Guest execution: NOT IMPLEMENTED\n" +
        "Mach-O loader: NOT IMPLEMENTED\n" +
        "Syscall compatibility: NOT IMPLEMENTED\n" +
        "Graphics bridge: NOT IMPLEMENTED\n\n" +
        "This probe verifies native-library packaging and reports the host "
        "architecture. It does not execute Apple binaries.";
    return env->NewStringUTF(report.c_str());
}
