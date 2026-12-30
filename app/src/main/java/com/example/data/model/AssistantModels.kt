package com.example.data.model

enum class AppTab(val label: String, val code: String) {
    COMMAND("Command", "CMD-01"),
    BRIEFINGS("Briefings", "LOG-02"),
    SYSTEMS("Systems", "SYS-03")
}

enum class CoreState(val label: String) {
    IDLE("CORE STANDBY"),
    LISTENING("AUDIO INPUT"),
    THINKING("SYNTHESIZING"),
    SPEAKING("VOCAL OUTPUT")
}

enum class MessageRole {
    USER,
    ASSISTANT
}

enum class BriefingCategory(val displayName: String, val tag: String) {
    ALL("All", "ALL"),
    MORNING("Morning", "AM-BRF"),
    DIAGNOSTICS("Diagnostics", "DIAG"),
    STRATEGY("Strategy", "STRAT"),
    VISUAL("Visual", "VIS")
}

data class ChatMessage(
    val id: Long = 0,
    val role: MessageRole,
    val content: String,
    val timestamp: Long = System.currentTimeMillis(),
    val imageUri: String? = null,
    val isSampleResponse: Boolean = false,
    val protocolTag: String? = null
)

data class BriefingRecord(
    val id: Long = 0,
    val title: String,
    val category: BriefingCategory,
    val summary: String,
    val keyPoints: List<String>,
    val recommendation: String,
    val timestamp: Long = System.currentTimeMillis(),
    val isSampleResponse: Boolean = true
)

data class QuickProtocol(
    val id: String,
    val title: String,
    val code: String,
    val prompt: String,
    val category: BriefingCategory
)

data class SystemTelemetry(
    val batteryPercent: Int = 0,
    val isCharging: Boolean = false,
    val memoryUsedPercent: Int = 0,
    val memoryDetail: String = "",
    val storageUsedPercent: Int = 0,
    val storageDetail: String = "",
    val networkStatus: String = "Checking…",
    val isNetworkConnected: Boolean = false,
    val deviceModel: String = "",
    val androidVersion: String = "",
    val uptimeLabel: String = ""
)

data class JarvisPreferences(
    val operatorName: String = "Operator",
    val ttsEnabled: Boolean = true,
    val speechRate: Float = 1.0f,
    val speechPitch: Float = 0.95f
)

val DefaultQuickProtocols = listOf(
    QuickProtocol(
        id = "morning_brief",
        title = "Daily Briefing",
        code = "P-01",
        prompt = "Give me a concise tactical daily briefing with top priorities and focus strategy.",
        category = BriefingCategory.MORNING
    ),
    QuickProtocol(
        id = "system_diag",
        title = "System Check",
        code = "P-02",
        prompt = "Run a quick system diagnostics summary and recommend battery and memory optimizations.",
        category = BriefingCategory.DIAGNOSTICS
    ),
    QuickProtocol(
        id = "code_review",
        title = "Architecture",
        code = "P-03",
        prompt = "Outline a clean checklist for reviewing Kotlin and Jetpack Compose architecture.",
        category = BriefingCategory.STRATEGY
    ),
    QuickProtocol(
        id = "schedule_draft",
        title = "Focus Plan",
        code = "P-04",
        prompt = "Draft a balanced deep-work schedule with 90-minute execution blocks.",
        category = BriefingCategory.STRATEGY
    )
)
