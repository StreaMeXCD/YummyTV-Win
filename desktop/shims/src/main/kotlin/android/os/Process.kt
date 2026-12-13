package android.os

/** Windows-версия android.os.Process. */
object Process {
    @JvmStatic fun myPid(): Int = ProcessHandle.current().pid().toInt()

    @JvmStatic fun myTid(): Int = Thread.currentThread().threadId().toInt()

    @JvmStatic fun killProcess(pid: Int) {
        if (pid == myPid()) kotlin.system.exitProcess(0)
    }
}
