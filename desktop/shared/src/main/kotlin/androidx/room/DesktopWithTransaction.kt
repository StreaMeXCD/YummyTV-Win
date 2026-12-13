package androidx.room

/**
 * Windows-версия `androidx.room.withTransaction` (room-ktx есть только на Android).
 * В Room KMP DAO-вызовы внутри блока идут через соединение транзакции из контекста корутины.
 */
suspend fun <R> RoomDatabase.withTransaction(block: suspend () -> R): R =
    useWriterConnection { transactor -> transactor.immediateTransaction { block() } }
