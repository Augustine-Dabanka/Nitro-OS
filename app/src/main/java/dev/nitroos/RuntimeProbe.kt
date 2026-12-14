package dev.nitroos

/**
 * Native runtime research entry point.
 *
 * This is a host capability probe only. It is not an iOS guest runtime.
 */
class RuntimeProbe {
    external fun nativeReport(): String

    companion object {
        init {
            System.loadLibrary("nitro_runtime_probe")
        }
    }
}
