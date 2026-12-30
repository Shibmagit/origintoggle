package com.shibmagit.origintoggle.core.redact

/**
 * Strips private, account, token, push-service, and biometric identifiers before
 * any diagnostic report leaves the device.
 */
object ReportRedactor {

    private val sensitiveKeyPattern = Regex(
        pattern = "(pushservice\\.(back_up|client_id|uuid|other|account)|" +
            "unique_id|faceunlock_ids|fingerprint_ids|" +
            "imei|serialno|macaddr|android_id|" +
            "auth_token|session_id|password|pin_status|" +
            "settingAvatarPath|bbk\\.account|account_name|user_id|" +
            "backup_transport|gsm\\.sim|search_url)",
        option = RegexOption.IGNORE_CASE
    )

    private val longSecretPattern = Regex("[A-Za-z0-9+/=]{48,}")
    private val uuidPattern = Regex(
        "[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}"
    )

    fun redactLine(line: String): String {
        val eqIdx = line.indexOf('=')
        if (eqIdx > 0) {
            val key = line.substring(0, eqIdx).trim()
            if (sensitiveKeyPattern.containsMatchIn(key)) {
                return "$key=[REDACTED]"
            }
        }
        val colonIdx = line.indexOf(':')
        if (line.startsWith("[") && colonIdx > 0) {
            val propKey = line.substring(1, colonIdx).trim().trimEnd(']')
            if (sensitiveKeyPattern.containsMatchIn(propKey)) {
                return "[$propKey]: [REDACTED]"
            }
        }
        return line
            .replace(uuidPattern, "[REDACTED_UUID]")
            .replace(longSecretPattern, "[REDACTED_BLOB]")
    }

    fun redactReport(raw: String): String {
        return raw.lineSequence()
            .joinToString("\n") { redactLine(it) }
    }
}
