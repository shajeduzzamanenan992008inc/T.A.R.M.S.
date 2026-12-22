package com.tarms.app.intelligence

import com.tarms.app.command.CommandAction
import com.tarms.app.command.CommandTranslator
import com.tarms.app.command.CommandValidationResult
import com.tarms.app.command.CommandValidator
import com.tarms.app.command.FailureRecoveryEngine
import com.tarms.app.command.TranslatedCommand
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

enum class GoalStepPriority {
    CRITICAL,
    HIGH,
    NORMAL,
    LOW,
}

enum class GoalTaskStatus {
    PENDING,
    READY,
    RUNNING,
    AWAITING_CONFIRMATION,
    COMPLETED,
    FAILED,
    SKIPPED,
    CANCELLED,
}

data class GoalRetryPolicy(
    val maxRetries: Int = 1,
    val safeToRetry: Boolean = true,
)

data class GoalPlanStep(
    val stepId: String,
    val order: Int,
    val rawClause: String,
    val translated: TranslatedCommand,
    val validationResult: CommandValidationResult,
    val priority: GoalStepPriority,
    val dependsOnStepId: String? = null,
    val dependsOnStepIds: List<String> = listOfNotNull(dependsOnStepId),
    val requiresConfirmation: Boolean = false,
    val isExecutable: Boolean = false,
    val recoveryHint: String,
    val explanation: String,
    val preconditions: List<String> = emptyList(),
    val expectedOutcome: String = "",
    val executionStatus: GoalTaskStatus = if (isExecutable) GoalTaskStatus.PENDING else GoalTaskStatus.SKIPPED,
    val failureInfo: String? = null,
    val retryPolicy: GoalRetryPolicy = GoalRetryPolicy(),
    val conditionKey: String? = null,
)

data class GoalPlanProgress(
    val completedSteps: Int,
    val failedSteps: Int,
    val cancelledSteps: Int,
    val remainingSteps: Int,
    val totalSteps: Int,
) {
    val fraction: Float
        get() = if (totalSteps <= 0) 0f else completedSteps.toFloat() / totalSteps.toFloat()
}

data class GoalPlanCheckpoint(
    val goalId: String,
    val planVersion: Int,
    val completedStepIds: List<String>,
    val failedStepIds: List<String>,
    val cancelled: Boolean = false,
)

data class GoalPlan(
    val originalGoal: String,
    val steps: List<GoalPlanStep>,
    val overallExecutable: Boolean,
    val requiresUserConfirmation: Boolean,
    val blockedReasons: List<String>,
    val reasoningTrace: List<String>,
    val goalId: String = "goal-0",
    val planVersion: Int = 1,
    val duplicateClauses: List<String> = emptyList(),
    val hasDependencyCycle: Boolean = false,
    val resourceWarnings: List<String> = emptyList(),
    val isClarificationNeeded: Boolean = false,
) {
    fun computeProgress(): GoalPlanProgress = GoalPlanProgress(
        completedSteps = steps.count { it.executionStatus == GoalTaskStatus.COMPLETED },
        failedSteps = steps.count { it.executionStatus == GoalTaskStatus.FAILED },
        cancelledSteps = steps.count { it.executionStatus == GoalTaskStatus.CANCELLED },
        remainingSteps = steps.count {
            it.executionStatus == GoalTaskStatus.PENDING ||
                it.executionStatus == GoalTaskStatus.READY ||
                it.executionStatus == GoalTaskStatus.RUNNING ||
                it.executionStatus == GoalTaskStatus.AWAITING_CONFIRMATION
        },
        totalSteps = steps.size,
    )

    fun toCheckpoint(cancelled: Boolean = false): GoalPlanCheckpoint = GoalPlanCheckpoint(
        goalId = goalId,
        planVersion = planVersion,
        completedStepIds = steps.filter { it.executionStatus == GoalTaskStatus.COMPLETED }.map { it.stepId },
        failedStepIds = steps.filter { it.executionStatus == GoalTaskStatus.FAILED }.map { it.stepId },
        cancelled = cancelled,
    )
}

/**
 * Deterministic multi-step goal decomposition and planning engine (Phase 2 Enhanced).
 *
 * Preserves full backward compatibility with Phase 1 while adding:
 * - Goal IDs, plan versioning, and execution checkpoints
 * - Nested multi-dependency support with DFS cycle detection
 * - Duplicate task clause detection
 * - Preconditions, expected outcomes, retry safety policies, and resource-aware warnings
 * - Failure-aware replanning and cancellation propagation
 * - Real progress estimation strictly from actual step states
 * - Honest clarification flagging for vague requests (e.g., "ei kaj ta step by step koro")
 */
@Singleton
class GoalPlanningEngine @Inject constructor(
    private val translator: CommandTranslator,
    private val validator: CommandValidator,
) {
    private var goalSequence = 0L

    fun plan(goalText: String): GoalPlan = plan(goalText = goalText, planVersion = 1, goalId = null)

    fun plan(
        goalText: String,
        planVersion: Int = 1,
        goalId: String? = null,
    ): GoalPlan {
        val effectiveGoalId = goalId ?: nextGoalId()
        val trimmedGoal = goalText.trim()
        if (trimmedGoal.isEmpty()) {
            return GoalPlan(
                originalGoal = "",
                steps = emptyList(),
                overallExecutable = false,
                requiresUserConfirmation = false,
                blockedReasons = listOf("Goal text is empty."),
                reasoningTrace = listOf("Rejected empty goal before planning."),
                goalId = effectiveGoalId,
                planVersion = planVersion,
            )
        }

        // Detect vague multi-step meta-requests lacking concrete actions.
        if (VAGUE_GOAL_REGEX.containsMatchIn(trimmedGoal) && !HAS_CONCRETE_ACTION_REGEX.containsMatchIn(trimmedGoal)) {
            return GoalPlan(
                originalGoal = trimmedGoal,
                steps = emptyList(),
                overallExecutable = false,
                requiresUserConfirmation = false,
                blockedReasons = listOf("Please tell me the exact steps you want me to run (for example: \"turn on flashlight then check battery\")."),
                reasoningTrace = listOf("Detected underspecified goal request; requesting owner clarification instead of guessing."),
                goalId = effectiveGoalId,
                planVersion = planVersion,
                isClarificationNeeded = true,
            )
        }

        val rawClauses = splitIntoClauses(trimmedGoal)
        val seenNormalized = mutableSetOf<String>()
        val duplicates = mutableListOf<String>()
        val clauses = mutableListOf<String>()
        for (clause in rawClauses) {
            val norm = clause.lowercase(Locale.ROOT).replace(SPACE_REGEX, " ").trim()
            if (seenNormalized.add(norm)) {
                clauses += clause
            } else {
                duplicates += clause
            }
        }

        val trace = mutableListOf(
            "Assigned $effectiveGoalId (v$planVersion); split goal into ${rawClauses.size} clause(s), ${clauses.size} unique.",
        )
        if (duplicates.isNotEmpty()) {
            trace += "Deduplicated ${duplicates.size} repeated clause(s): ${duplicates.joinToString(", ")}"
        }

        val blockedReasons = mutableListOf<String>()
        val resourceWarnings = mutableListOf<String>()
        val steps = mutableListOf<GoalPlanStep>()
        var previousStepId: String? = null
        var anyConfirmationNeeded = false
        var anyExecutable = false

        clauses.forEachIndexed { index, clause ->
            val stepId = "step-${index + 1}"
            val (conditionKey, cleanedClause) = extractConditionPrefix(clause)
            val translated = translator.translate(cleanedClause)
            val validation = validator.validateAction(translated)
            val priority = determinePriority(translated.action)
            val requiresConfirmation = translated.requiresConfirmation || isHighImpactAction(translated.action)
            val executable = validation is CommandValidationResult.Valid &&
                translated.action !is CommandAction.Unknown &&
                translated.action !is CommandAction.Ambiguous &&
                translated.action !is CommandAction.Prohibited &&
                translated.action !is CommandAction.FileOperationUnsupported &&
                translated.action !is CommandAction.UiElementInteractionUnsupported

            val preconditions = buildPreconditions(translated.action, previousStepId, conditionKey)
            val expectedOutcome = buildExpectedOutcome(translated.action)
            val isHighImpact = translated.action.actionName in FailureRecoveryEngine.HIGH_IMPACT_ACTIONS ||
                requiresConfirmation
            val retryPolicy = buildRetryPolicy(translated.action, isHighImpact)

            if (translated.action is CommandAction.OpenUrl || translated.action is CommandAction.OpenAppAndSearch) {
                resourceWarnings += "Step ${index + 1} (${translated.action.actionName}) expects internet/target app availability."
            }
            if (translated.action is CommandAction.SetDeviceMode && !translated.action.mode.directToggleSupported) {
                resourceWarnings += "Step ${index + 1} (${translated.action.mode.label}) requires manual toggle in Android Settings."
            }

            val explanation = buildExplanation(cleanedClause, translated, validation, requiresConfirmation)
            val recoveryHint = buildRecoveryHint(translated.action, validation)

            if (!executable) {
                val reason = when (validation) {
                    is CommandValidationResult.Prohibited -> "Step ${index + 1} blocked (${validation.category}): ${validation.reason}"
                    is CommandValidationResult.Invalid -> "Step ${index + 1} invalid: ${validation.reason}"
                    is CommandValidationResult.Unauthorized -> "Step ${index + 1} unauthorized: ${validation.reason}"
                    is CommandValidationResult.Duplicate -> "Step ${index + 1} duplicate: ${validation.reason}"
                    CommandValidationResult.Valid -> "Step ${index + 1} requires clarification (${translated.action.actionName})."
                }
                blockedReasons += reason
            } else {
                anyExecutable = true
            }

            if (requiresConfirmation) {
                anyConfirmationNeeded = true
            }

            trace += "Planned $stepId -> ${translated.action.actionName} " +
                "(confidence=${formatConfidence(translated.confidence)}, priority=${priority.name}, executable=$executable" +
                (if (conditionKey != null) ", condition=$conditionKey" else "") +
                (if (requiresConfirmation) ", confirmation=required)" else ")")

            val deps = listOfNotNull(previousStepId)
            steps += GoalPlanStep(
                stepId = stepId,
                order = index + 1,
                rawClause = cleanedClause,
                translated = translated,
                validationResult = validation,
                priority = priority,
                dependsOnStepId = previousStepId,
                dependsOnStepIds = deps,
                requiresConfirmation = requiresConfirmation,
                isExecutable = executable,
                recoveryHint = recoveryHint,
                explanation = explanation,
                preconditions = preconditions,
                expectedOutcome = expectedOutcome,
                executionStatus = if (executable) {
                    if (requiresConfirmation) GoalTaskStatus.AWAITING_CONFIRMATION else GoalTaskStatus.READY
                } else {
                    GoalTaskStatus.SKIPPED
                },
                retryPolicy = retryPolicy,
                conditionKey = conditionKey,
            )

            if (executable) {
                previousStepId = stepId
            }
        }

        val hasCycle = hasDependencyCycle(steps)
        if (hasCycle) {
            blockedReasons += "Dependency cycle detected in generated plan."
        }

        val overallExecutable = steps.isNotEmpty() && blockedReasons.isEmpty() && anyExecutable && !hasCycle
        if (blockedReasons.isNotEmpty()) {
            trace += "Plan marked partially/fully blocked: ${blockedReasons.size} issue(s) require owner review."
        } else {
            trace += "All ${steps.size} step(s) validated and ready for sequential execution via CommandPipeline."
        }

        return GoalPlan(
            originalGoal = trimmedGoal,
            steps = steps,
            overallExecutable = overallExecutable,
            requiresUserConfirmation = anyConfirmationNeeded,
            blockedReasons = blockedReasons,
            reasoningTrace = trace,
            goalId = effectiveGoalId,
            planVersion = planVersion,
            duplicateClauses = duplicates,
            hasDependencyCycle = hasCycle,
            resourceWarnings = resourceWarnings.distinct(),
        )
    }

    /**
     * Validates an arbitrary list of steps for circular dependencies using 3-color DFS.
     */
    fun hasDependencyCycle(steps: List<GoalPlanStep>): Boolean {
        val adj = steps.associate { it.stepId to it.dependsOnStepIds }
        val state = mutableMapOf<String, Int>() // 0=unvisited, 1=visiting, 2=done

        fun dfs(node: String): Boolean {
            when (state[node] ?: 0) {
                1 -> return true
                2 -> return false
            }
            state[node] = 1
            for (dep in adj[node].orEmpty()) {
                if (dep in adj && dfs(dep)) return true
            }
            state[node] = 2
            return false
        }

        return steps.any { dfs(it.stepId) }
    }

    /**
     * Updates a step status immutably and propagates cancellation to dependent steps when cancelled.
     */
    fun updateStepStatus(
        plan: GoalPlan,
        stepId: String,
        newStatus: GoalTaskStatus,
        failureInfo: String? = null,
    ): GoalPlan {
        val cancelledIds = mutableSetOf<String>()
        if (newStatus == GoalTaskStatus.CANCELLED) {
            cancelledIds += stepId
            var added = true
            while (added) {
                added = false
                for (step in plan.steps) {
                    if (step.stepId !in cancelledIds && step.dependsOnStepIds.any { it in cancelledIds }) {
                        cancelledIds += step.stepId
                        added = true
                    }
                }
            }
        }
        val updatedSteps = plan.steps.map { step ->
            when {
                step.stepId == stepId -> step.copy(executionStatus = newStatus, failureInfo = failureInfo)
                step.stepId in cancelledIds -> step.copy(
                    executionStatus = GoalTaskStatus.CANCELLED,
                    failureInfo = "Cancelled because prerequisite step was cancelled.",
                )
                else -> step
            }
        }
        return plan.copy(steps = updatedSteps)
    }

    /**
     * Produces a version-bumped replanned [GoalPlan] after [failedStepId] fails,
     * preserving already completed steps and isolating failed dependent steps.
     */
    fun replanAfterFailure(
        plan: GoalPlan,
        failedStepId: String,
        failureReason: String,
    ): GoalPlan {
        val failedIds = mutableSetOf(failedStepId)
        val updatedSteps = plan.steps.map { step ->
            when {
                step.stepId == failedStepId -> step.copy(
                    executionStatus = GoalTaskStatus.FAILED,
                    failureInfo = failureReason,
                )
                step.executionStatus == GoalTaskStatus.COMPLETED -> step
                step.dependsOnStepIds.any { it in failedIds } -> {
                    failedIds += step.stepId
                    step.copy(
                        executionStatus = GoalTaskStatus.SKIPPED,
                        failureInfo = "Blocked by failed prerequisite step ($failedStepId).",
                    )
                }
                else -> step
            }
        }
        val newTrace = plan.reasoningTrace + "Replanned v${plan.planVersion + 1}: isolated failure at $failedStepId ($failureReason)."
        return plan.copy(
            steps = updatedSteps,
            planVersion = plan.planVersion + 1,
            overallExecutable = updatedSteps.any { it.executionStatus == GoalTaskStatus.READY },
            blockedReasons = plan.blockedReasons + "Step $failedStepId failed: $failureReason",
            reasoningTrace = newTrace,
        )
    }

    /**
     * Propagates cancellation across all non-completed steps.
     */
    fun cancelAllPending(plan: GoalPlan, reason: String = "Cancelled by owner."): GoalPlan =
        plan.copy(
            overallExecutable = false,
            steps = plan.steps.map { step ->
                if (step.executionStatus == GoalTaskStatus.COMPLETED || step.executionStatus == GoalTaskStatus.FAILED) {
                    step
                } else {
                    step.copy(executionStatus = GoalTaskStatus.CANCELLED, failureInfo = reason)
                }
            },
            reasoningTrace = plan.reasoningTrace + "Plan cancelled: $reason",
        )

    internal fun splitIntoClauses(raw: String): List<String> {
        val protectedUrlPlaceholders = mutableMapOf<String, String>()
        var placeholderIndex = 0
        val masked = URL_REGEX.replace(raw) { match ->
            val key = "__TARMS_URL_${placeholderIndex++}__"
            protectedUrlPlaceholders[key] = match.value
            key
        }

        val parts = CLAUSE_SPLIT_REGEX.split(masked)
            .map { part ->
                var restored = part.trim()
                for ((placeholder, url) in protectedUrlPlaceholders) {
                    restored = restored.replace(placeholder, url)
                }
                restored
            }
            .filter { it.isNotBlank() }

        return if (parts.isEmpty()) listOf(raw.trim()) else parts.take(MAX_PLAN_STEPS)
    }

    private fun extractConditionPrefix(clause: String): Pair<String?, String> {
        val match = CONDITIONAL_PREFIX_REGEX.find(clause) ?: return null to clause
        val condition = match.groupValues[1].trim().lowercase(Locale.ROOT)
        val remainder = match.groupValues[2].trim()
        return if (remainder.isNotEmpty()) condition to remainder else null to clause
    }

    private fun buildPreconditions(
        action: CommandAction,
        previousStepId: String?,
        conditionKey: String?,
    ): List<String> = buildList {
        add("Owner authorization verified")
        if (previousStepId != null) add("Step $previousStepId completed")
        if (conditionKey != null) add("Condition: $conditionKey")
        when (action) {
            is CommandAction.SetBrightness,
            is CommandAction.AdjustBrightness,
            -> add("WRITE_SETTINGS permission granted")
            is CommandAction.GestureTap,
            is CommandAction.GestureSwipe,
            is CommandAction.GestureLongPress,
            is CommandAction.GestureScroll,
            -> add("Accessibility service enabled")
            CommandAction.LockDevice -> add("Device Admin enabled")
            is CommandAction.MakePhoneCall -> add("CALL_PHONE permission (or dialer handoff)")
            else -> Unit
        }
    }

    private fun buildExpectedOutcome(action: CommandAction): String = when (action) {
        is CommandAction.SetFlashlight -> "Flashlight turned ${if (action.enabled) "on" else "off"}"
        is CommandAction.SetVolume -> "Volume set to ${action.percent}%"
        is CommandAction.SetBrightness -> "Brightness set to ${action.percent}%"
        is CommandAction.SetDeviceMode -> "${action.mode.label} ${if (action.mode.directToggleSupported) "updated" else "Settings opened"}"
        CommandAction.CheckBattery -> "Current battery status reported"
        CommandAction.CheckAllModes -> "Current device mode status reported"
        is CommandAction.OpenApp -> "${action.appQuery} opened"
        is CommandAction.OpenAppAndSearch -> "${action.appQuery} opened with search for \"${action.searchQuery}\""
        is CommandAction.OpenUrl -> "Official URL opened via Android intent"
        is CommandAction.MediaControl -> "Media action ${action.command.label} dispatched"
        is CommandAction.SocialPlatformAction -> "Official platform page opened for owner-confirmed ${action.action.label}"
        CommandAction.LockDevice -> "Device screen locked"
        else -> "Executed ${action.actionName}"
    }

    private fun buildRetryPolicy(action: CommandAction, isHighImpact: Boolean): GoalRetryPolicy =
        when {
            isHighImpact -> GoalRetryPolicy(maxRetries = 0, safeToRetry = false)
            action is CommandAction.CheckBattery ||
                action is CommandAction.CheckStorage ||
                action is CommandAction.CheckAllModes ||
                action is CommandAction.CheckDiagnostics ->
                GoalRetryPolicy(maxRetries = 1, safeToRetry = true)
            action is CommandAction.SetDeviceMode && !action.mode.directToggleSupported ->
                GoalRetryPolicy(maxRetries = 0, safeToRetry = false)
            else -> GoalRetryPolicy(maxRetries = 1, safeToRetry = true)
        }

    private fun determinePriority(action: CommandAction): GoalStepPriority = when (action) {
        CommandAction.EmergencyStop,
        CommandAction.Disconnect,
        -> GoalStepPriority.CRITICAL

        CommandAction.LockDevice,
        CommandAction.EndPhoneCall,
        is CommandAction.MakePhoneCall,
        is CommandAction.SetDeviceMode,
        is CommandAction.SetWifi,
        is CommandAction.SetBluetooth,
        is CommandAction.RequestUninstallApp,
        -> GoalStepPriority.HIGH

        CommandAction.CheckBattery,
        CommandAction.CheckStorage,
        CommandAction.CheckDiagnostics,
        CommandAction.CheckPermissions,
        CommandAction.CheckConnectionStatus,
        CommandAction.CheckAllModes,
        CommandAction.ShowCommandHistory,
        CommandAction.ListInstalledApps,
        CommandAction.Help,
        -> GoalStepPriority.LOW

        else -> GoalStepPriority.NORMAL
    }

    private fun isHighImpactAction(action: CommandAction): Boolean = when (action) {
        CommandAction.LockDevice,
        CommandAction.Disconnect,
        is CommandAction.MakePhoneCall,
        CommandAction.EndPhoneCall,
        is CommandAction.RequestUninstallApp,
        is CommandAction.SocialPlatformAction,
        -> true
        else -> false
    }

    private fun buildExplanation(
        clause: String,
        translated: TranslatedCommand,
        validation: CommandValidationResult,
        requiresConfirmation: Boolean,
    ): String {
        val statusLabel = when (validation) {
            CommandValidationResult.Valid -> "validated"
            is CommandValidationResult.Prohibited -> "blocked (${validation.category})"
            is CommandValidationResult.Invalid -> "invalid"
            is CommandValidationResult.Unauthorized -> "unauthorized"
            is CommandValidationResult.Duplicate -> "duplicate"
        }
        val confirmSuffix = if (requiresConfirmation) " Owner confirmation required before execution." else ""
        return "Clause \"$clause\" mapped to ${translated.action.actionName} " +
            "(${formatConfidence(translated.confidence)} confidence) and $statusLabel.$confirmSuffix"
    }

    private fun buildRecoveryHint(
        action: CommandAction,
        validation: CommandValidationResult,
    ): String = when {
        validation is CommandValidationResult.Prohibited ->
            "Remove the restricted request and retry with an approved Android action."
        validation is CommandValidationResult.Invalid ->
            "Check parameters (volume/brightness 0-100, valid https URL, or explicit app name) and retry."
        action is CommandAction.Unknown ->
            "Rephrase with a clearer verb and target (e.g., \"turn on flashlight\" or \"open YouTube and search lo-fi\")."
        action is CommandAction.Ambiguous ->
            "Clarify the target action or app name before running this step."
        action is CommandAction.SetDeviceMode && !action.mode.directToggleSupported ->
            "Android restricts silent toggling for ${action.mode.label}; T.A.R.M.S. will open the official Settings panel for owner toggle."
        action is CommandAction.SocialPlatformAction ->
            "Opens the official platform page so the owner can confirm the social action directly."
        else ->
            "If this step fails on device, retry after granting any required Android permission or verifying screen state."
    }

    private fun formatConfidence(value: Float): String {
        val clamped = value.coerceIn(0f, 1f)
        val pct = (clamped * 100f).toInt()
        return "$pct%"
    }

    @Synchronized
    private fun nextGoalId(): String {
        goalSequence += 1L
        return "goal-$goalSequence"
    }

    companion object {
        const val MAX_PLAN_STEPS = 8

        private val SPACE_REGEX = Regex("""\s+""")
        private val URL_REGEX = Regex("""https?://\S+""", RegexOption.IGNORE_CASE)
        private val CLAUSE_SPLIT_REGEX = Regex(
            """(?:\s*;\s*|\s*\bthen\b\s*|\s*\band then\b\s*|\s*\bafter that\b\s*|\s*\btarpor\b\s*|\s*তারপর\s*|\s*\band\s+(?=(?:open|turn|set|check|play|pause|mute|dim|lock|scroll|search|show|go|if)\b))""",
            RegexOption.IGNORE_CASE,
        )
        private val CONDITIONAL_PREFIX_REGEX = Regex(
            """^(?:if\s+([a-z0-9_\s]+?),?\s+then\s+|jodi\s+([a-z0-9_\s]+?),?\s+)(.+)$""",
            RegexOption.IGNORE_CASE,
        )
        private val VAGUE_GOAL_REGEX = Regex(
            """\b(?:step\s*by\s*step|ei\s+kaj\s*ta|this\s+task|complete\s+this|kaj\s+shes\s+koro)\b""",
            RegexOption.IGNORE_CASE,
        )
        private val HAS_CONCRETE_ACTION_REGEX = Regex(
            """\b(?:flashlight|torch|wifi|wi-fi|bluetooth|volume|brightness|battery|storage|dnd|silent|vibrate|youtube|facebook|chrome|lock|play|pause|scroll|open|search|mode)\b""",
            RegexOption.IGNORE_CASE,
        )
    }
}
