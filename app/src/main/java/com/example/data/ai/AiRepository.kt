package com.example.data.ai

import com.example.data.model.BriefingCategory
import com.example.data.model.BriefingRecord
import com.example.data.model.SystemTelemetry
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Single gateway for all AI capabilities in Jarvis AI.
 * Currently backed by [PlaceholderAiRepository] because Firebase AI Logic
 * is not enabled in this workspace.
 */
interface AiRepository {
    val isLiveModelConnected: Boolean

    fun streamReply(
        prompt: String,
        operatorName: String,
        telemetry: SystemTelemetry,
        hasImageAttachment: Boolean = false
    ): Flow<String>

    suspend fun generateBriefing(
        category: BriefingCategory,
        operatorName: String,
        telemetry: SystemTelemetry
    ): BriefingRecord
}

/**
 * Clearly labeled placeholder implementation used when Firebase setup is declined.
 * Never makes external network calls or embeds API keys.
 */
class PlaceholderAiRepository : AiRepository {

    override val isLiveModelConnected: Boolean = false

    override fun streamReply(
        prompt: String,
        operatorName: String,
        telemetry: SystemTelemetry,
        hasImageAttachment: Boolean
    ): Flow<String> = flow {
        val fullResponse = buildSampleResponse(
            prompt = prompt,
            operatorName = operatorName,
            telemetry = telemetry,
            hasImageAttachment = hasImageAttachment
        )
        val tokens = fullResponse.split(" ")
        val buffer = StringBuilder()
        delay(320L)
        for ((index, word) in tokens.withIndex()) {
            if (index > 0) buffer.append(' ')
            buffer.append(word)
            emit(buffer.toString())
            delay(28L)
        }
    }

    override suspend fun generateBriefing(
        category: BriefingCategory,
        operatorName: String,
        telemetry: SystemTelemetry
    ): BriefingRecord {
        delay(650L)
        val stamp = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
        return when (category) {
            BriefingCategory.DIAGNOSTICS -> BriefingRecord(
                title = "System Telemetry Audit ($stamp)",
                category = BriefingCategory.DIAGNOSTICS,
                summary = "Sample diagnostic briefing for $operatorName using live device readings. " +
                    "Battery is at ${telemetry.batteryPercent}% (${if (telemetry.isCharging) "charging" else "discharging"}) " +
                    "with ${telemetry.memoryUsedPercent}% RAM allocated and ${telemetry.networkStatus} connectivity.",
                keyPoints = listOf(
                    "Power reserve: ${telemetry.batteryPercent}% on ${telemetry.deviceModel}",
                    "Memory pressure: ${telemetry.memoryDetail}",
                    "Storage headroom: ${telemetry.storageDetail}",
                    "AI Engine: Sample Mode (enable Firebase to activate live Gemini)"
                ),
                recommendation = if (telemetry.batteryPercent < 25) {
                    "Connect a charger soon and lower display brightness to extend standby time."
                } else {
                    "System telemetry looks healthy. Keep background sync trimmed for peak efficiency."
                },
                isSampleResponse = true
            )

            BriefingCategory.STRATEGY -> BriefingRecord(
                title = "Execution Strategy Block ($stamp)",
                category = BriefingCategory.STRATEGY,
                summary = "Sample deep-work roadmap prepared for $operatorName. Focused execution beats " +
                    "fragmented multitasking—anchor the next three hours around one primary deliverable.",
                keyPoints = listOf(
                    "Block 1 (90 min): Architecture and highest-leverage problem",
                    "Recovery (15 min): Step away from screens and hydrate",
                    "Block 2 (60 min): Polish details, verify edge cases, and log outcomes",
                    "Live AI Note: Enable Firebase AI Logic for tailored planning with Gemini"
                ),
                recommendation = "Define a single binary finish line before starting Block 1.",
                isSampleResponse = true
            )

            BriefingCategory.VISUAL -> BriefingRecord(
                title = "Visual Recon Summary ($stamp)",
                category = BriefingCategory.VISUAL,
                summary = "Sample visual analysis template for $operatorName. Attach any image from the " +
                    "Command Deck using the Photo Picker to preview multimodal prompts.",
                keyPoints = listOf(
                    "Zero-permission Android Photo Picker pipeline is ready",
                    "Image thumbnails are attached and stored locally with each log entry",
                    "Live multimodal vision requires Firebase AI Logic to connect Gemini"
                ),
                recommendation = "Enable Firebase when you're ready for real scene, document, and object Q&A.",
                isSampleResponse = true
            )

            else -> BriefingRecord(
                title = "Daily Tactical Briefing ($stamp)",
                category = BriefingCategory.MORNING,
                summary = "Good standing, $operatorName. This sample briefing pairs your real device " +
                    "status (${telemetry.batteryPercent}% battery, ${telemetry.networkStatus}) with a " +
                    "structured three-priority template.",
                keyPoints = listOf(
                    "Priority 01: Clear your highest-impact task before midday",
                    "Priority 02: Protect uninterrupted focus blocks with notifications batched",
                    "Priority 03: Review open notes and capture tomorrow's first step",
                    "AI Status: Sample output — Firebase AI Logic is required for live Gemini"
                ),
                recommendation = "Start with a quick 10-minute triage, then commit fully to Priority 01.",
                isSampleResponse = true
            )
        }
    }

    private fun buildSampleResponse(
        prompt: String,
        operatorName: String,
        telemetry: SystemTelemetry,
        hasImageAttachment: Boolean
    ): String {
        val normalized = prompt.lowercase(Locale.getDefault())
        val prefix = "[SAMPLE RESPONSE]\n"
        val footer = "\n\nNote: Live Gemini answers require Firebase AI Logic."

        if (hasImageAttachment) {
            return prefix +
                "At your service, $operatorName. Your image attachment has been queued in the local Command Log. " +
                "Multimodal visual inspection is currently running in sample mode, so I cannot inspect pixels yet." +
                footer
        }

        return prefix + when {
            "battery" in normalized || "system" in normalized || "diagnostic" in normalized || "status" in normalized -> {
                "Diagnostics complete, $operatorName. Current device readings show battery at " +
                    "${telemetry.batteryPercent}% (${if (telemetry.isCharging) "charging" else "on battery"}), " +
                    "RAM utilization at ${telemetry.memoryUsedPercent}% (${telemetry.memoryDetail}), " +
                    "storage at ${telemetry.storageUsedPercent}% (${telemetry.storageDetail}), " +
                    "and network status: ${telemetry.networkStatus}."
            }
            "briefing" in normalized || "priority" in normalized || "morning" in normalized -> {
                "Tactical briefing ready, $operatorName.\n" +
                    "• Device: ${telemetry.batteryPercent}% battery · ${telemetry.networkStatus}\n" +
                    "• Focus 01: Complete your primary deliverable first\n" +
                    "• Focus 02: Batch messages into two short check-in windows\n" +
                    "• Focus 03: End with a 5-minute reset for tomorrow"
            }
            "schedule" in normalized || "plan" in normalized || "focus" in normalized -> {
                "Draft deep-work sequence for $operatorName:\n" +
                    "• 00:00–01:30 — Core execution block (notifications muted)\n" +
                    "• 01:30–01:45 — Reset and movement break\n" +
                    "• 01:45–02:45 — Secondary build, review, or correspondence\n" +
                    "• 02:45–03:00 — Log progress and lock next milestone"
            }
            "architecture" in normalized || "code" in normalized || "kotlin" in normalized || "compose" in normalized -> {
                "Architecture review checklist:\n" +
                    "• Keep state unidirectional with ViewModel + StateFlow\n" +
                    "• Collect flows safely using collectAsStateWithLifecycle()\n" +
                    "• Enforce 48dp touch targets and edge-to-edge WindowInsets\n" +
                    "• Isolate persistence and AI behind clean repository interfaces"
            }
            "bhojpuri" in normalized || "kaise" in normalized || "ba" in normalized || "ka ba" in normalized || "suna" in normalized || "pranam" in normalized || "haaal" in normalized -> {
                "Pranam $operatorName! Sab thik thaak ba? Jarvis online ba aur rauaar seva me taiyar ba. Batav, ka sahayata kari?"
            }
            "hello" in normalized || "hi" in normalized || "hey" in normalized || "jarvis" in normalized -> {
                "Online and standing by, $operatorName. Voice input, text-to-speech, local command logging, " +
                    "and live device telemetry are operational. (Tip: Aap Bhojpuri me bhi baat kar sakela!)"
            }
            else -> {
                "Acknowledged, $operatorName. You asked: \"${prompt.trim()}\". " +
                    "This preview interface is running with placeholder responses while Firebase is disconnected. " +
                    "Your command has been saved locally in the Briefings log."
            }
        } + footer
    }
}
