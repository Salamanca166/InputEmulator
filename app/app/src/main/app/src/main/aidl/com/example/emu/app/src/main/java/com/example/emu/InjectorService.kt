package com.example.emu

import java.io.File

// Этот класс Shizuku запускает отдельным процессом с правами shell (uid 2000),
// поэтому команда `input` здесь имеет право внедрять события.
class InjectorService : IInjector.Stub() {

    private val sh = ProcessBuilder("sh")
        .redirectOutput(File("/dev/null"))
        .redirectError(File("/dev/null"))
        .start()

    private val writer = sh.outputStream.bufferedWriter()

    @Synchronized
    override fun exec(cmd: String) {
        writer.write(cmd)
        writer.newLine()
        writer.flush()
    }

    override fun destroy() {
        sh.destroy()
        System.exit(0)
    }
}
