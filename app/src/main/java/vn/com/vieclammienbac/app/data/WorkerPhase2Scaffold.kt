package vn.com.vieclammienbac.app.data

/**
 * Navigation tabs planned for authenticated NLĐ (Worker) experience in Phase 2.
 */
enum class WorkerAuthenticatedTab(val route: String, val label: String) {
    JOBS("worker_jobs", "Việc làm"),
    ATTENDANCE_REWARDS("worker_attendance_rewards", "Chấm công"),
    INCOME("worker_income", "Thu nhập"),
    WORK_HISTORY("worker_work_history", "Lịch sử"),
    ACCOUNT("worker_account", "Tài khoản")
}

data class WorkerSession(
    val workerId: String,
    val displayName: String,
    val phone: String? = null
)

/**
 * Lightweight Phase 2 contract so authenticated worker session & GPS/TimeAnchor/Outbox modules
 * can plug into the app shell without structural rewrites.
 */
interface WorkerSessionRepository {
    suspend fun currentSession(): WorkerSession?
    suspend fun signIn(identifier: String, password: String): Result<WorkerSession>
    suspend fun signOut()
}
