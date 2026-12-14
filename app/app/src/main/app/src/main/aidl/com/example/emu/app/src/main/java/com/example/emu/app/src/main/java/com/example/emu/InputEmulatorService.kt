package com.example.emu

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.ComponentName
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.IBinder
import android.os.RemoteException
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent
import rikka.shizuku.Shizuku

class InputEmulatorService : AccessibilityService() {

    companion object {
        var instance: InputEmulatorService? = null
            private set
    }

    // ---------- НАСТРОЙКИ ----------
    // Клавиша (KeyEvent.KEYCODE_*) -> точка касания в пикселях экрана телефона.
    private val keymap: Map<Int, Pair<Int, Int>> = mapOf(
        KeyEvent.KEYCODE_A     to (200 to 1500),
        KeyEvent.KEYCODE_D     to (880 to 1500),
        KeyEvent.KEYCODE_W     to (540 to 1200),
        KeyEvent.KEYCODE_SPACE to (540 to 1800),
    )
    // --------------------------------

    private val held = HashSet<Int>()
    private var injector: IInjector? = null

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            injector = IInjector.Stub.asInterface(binder)
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            injector = null
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        serviceInfo = serviceInfo.apply {
            flags = flags or AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS
        }
        bindInjector()
    }

    // Подключается к Shizuku. Вызывается при старте службы и после выдачи разрешения.
    fun bindInjector() {
        if (injector != null) return
        if (!Shizuku.pingBinder()) return
        if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) return

        val args = Shizuku.UserServiceArgs(
            ComponentName(packageName, InjectorService::class.java.name)
        )
            .processNameSuffix("injector")
            .daemon(false)

        Shizuku.bindUserService(args, connection)
    }

    override fun onKeyEvent(event: KeyEvent): Boolean {
        val (x, y) = keymap[event.keyCode] ?: return false  // не наша клавиша

        when (event.action) {
            KeyEvent.ACTION_DOWN -> {
                // repeatCount == 0 отсекает автоповтор, held.add не даёт нажать дважды
                if (event.repeatCount == 0 && held.add(event.keyCode)) {
                    send("input motionevent DOWN $x $y")
                }
            }
            KeyEvent.ACTION_UP -> {
                if (held.remove(event.keyCode)) {
                    send("input motionevent UP $x $y")
                }
            }
        }
        return true
    }

    private fun send(cmd: String) {
        val inj = injector
        if (inj == null) {
            bindInjector()
            return
        }
        try {
            inj.exec(cmd)
        } catch (e: RemoteException) {
            injector = null
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}

    override fun onDestroy() {
        instance = null
        super.onDestroy()
    }
}
