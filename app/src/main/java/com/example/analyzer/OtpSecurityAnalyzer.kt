package com.example.analyzer

import com.example.data.local.RuleType
import com.example.data.local.SenderRuleEntity
import java.net.URI
import java.util.Locale

enum class RiskVerdict(val label: String) {
    SAFE("Verified Safe"),
    CAUTION("Review Carefully"),
    DANGER("High Phishing Risk")
}

enum class SignalSeverity {
    POSITIVE,
    INFO,
    WARNING,
    CRITICAL
}

data class SecuritySignal(
    val title: String,
    val detail: String,
    val severity: SignalSeverity
)

data class OtpAnalysisResult(
    val rawMessage: String,
    val senderLabel: String,
    val extractedOtp: String?,
    val extractedUrls: List<String>,
    val detectedBrand: String?,
    val riskScore: Int,
    val verdict: RiskVerdict,
    val signals: List<SecuritySignal>,
    val recommendedAction: String
)

object OtpSecurityAnalyzer {

    private val urlRegex = Regex(
        """(?i)\b((?:https?://|www\.)[^\s<>"{}|\\^`\[\]]+)"""
    )
    private val bareDomainRegex = Regex(
        """(?i)\b([a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?\.(?:com|net|org|io|co|xyz|top|click|tk|ml|ga|cf|gq|info|biz|app|dev|site|online|buzz|link|me|ly)(?:/[^\s]*)?)\b"""
    )
    private val otpContextRegex = Regex(
        """(?i)(?:code|otp|pin|passcode|token|verification|security|confirm(?:ation)?|one[- ]time)[^0-9A-Za-z]{0,20}(?:is|[:#\-])?\s*([0-9]{4,8})\b"""
    )
    private val otpPrefixRegex = Regex(
        """(?i)\b([0-9]{4,8})\b\s+(?:is your|is the|verification|security|login|sign[- ]in|one[- ]time|otp)"""
    )
    private val genericOtpRegex = Regex("""\b([0-9]{4,8})\b""")
    private val phoneNumberRegex = Regex("""(?:\+?\d[\d\-\s().]{8,16}\d)""")
    private val ipHostRegex = Regex("""^\d{1,3}(\.\d{1,3}){3}$""")

    private val shortenerDomains = setOf(
        "bit.ly", "tinyurl.com", "t.co", "goo.gl", "ow.ly", "rb.gy",
        "cutt.ly", "is.gd", "buff.ly", "shorturl.at", "rebrand.ly", "tiny.cc"
    )

    private val riskyTlds = setOf(
        "xyz", "top", "click", "tk", "ml", "ga", "cf", "gq",
        "buzz", "loan", "work", "rest", "zip", "mov", "quest", "cam"
    )

    private val sharingTrapPhrases = listOf(
        "share this code",
        "share the code",
        "read this code",
        "tell our agent",
        "give this code",
        "send this code",
        "reply with this code",
        "forward this code",
        "provide this otp",
        "share otp",
        "confirm refund with code",
        "agent will ask"
    )

    private val safeWarningPhrases = listOf(
        "do not share",
        "don't share",
        "never share",
        "will never ask you for this code",
        "nobody from",
        "keep this code private"
    )

    private val urgencyPhrases = listOf(
        "immediately",
        "act now",
        "within 5 minutes",
        "within 10 minutes",
        "account will be suspended",
        "account suspended",
        "account locked",
        "unauthorized transaction",
        "unusual activity",
        "legal action",
        "avoid suspension",
        "click below to cancel",
        "verify immediately",
        "urgent action"
    )

    private val brandOfficialDomains: Map<String, List<String>> = mapOf(
        "Google" to listOf("google.com", "accounts.google.com", "g.co"),
        "Apple" to listOf("apple.com", "icloud.com"),
        "PayPal" to listOf("paypal.com"),
        "Amazon" to listOf("amazon.com", "amazon.co.uk", "amazon.in", "amzn.to"),
        "Microsoft" to listOf("microsoft.com", "live.com", "aka.ms"),
        "Chase" to listOf("chase.com"),
        "Bank of America" to listOf("bankofamerica.com"),
        "Wells Fargo" to listOf("wellsfargo.com"),
        "Citibank" to listOf("citi.com", "citibank.com"),
        "WhatsApp" to listOf("whatsapp.com"),
        "Meta" to listOf("meta.com", "facebook.com", "instagram.com"),
        "Coinbase" to listOf("coinbase.com"),
        "Binance" to listOf("binance.com"),
        "Stripe" to listOf("stripe.com"),
        "GitHub" to listOf("github.com")
    )

    fun analyze(
        message: String,
        sender: String = "",
        rules: List<SenderRuleEntity> = emptyList()
    ): OtpAnalysisResult {
        val trimmedMessage = message.trim()
        val trimmedSender = sender.trim()
        val lower = trimmedMessage.lowercase(Locale.ROOT)
        val lowerSender = trimmedSender.lowercase(Locale.ROOT)

        val signals = mutableListOf<SecuritySignal>()
        var score = 0

        val extractedOtp = extractOtpCode(trimmedMessage)
        val extractedUrls = extractUrls(trimmedMessage)
        val detectedBrand = detectBrand(trimmedMessage, trimmedSender)

        if (extractedOtp != null) {
            signals += SecuritySignal(
                title = "OTP Code Isolated ($extractedOtp)",
                detail = "Extracted ${extractedOtp.length}-digit verification code so you can copy digits cleanly without tapping links.",
                severity = SignalSeverity.INFO
            )
        } else {
            signals += SecuritySignal(
                title = "No Numeric OTP Detected",
                detail = "No standard 4–8 digit one-time code was found. Treat unsolicited security prompts with caution.",
                severity = SignalSeverity.WARNING
            )
            score += 10
        }

        // Check custom rules (blocked and trusted)
        val matchedBlockedRule = rules.firstOrNull { rule ->
            rule.type == RuleType.BLOCKED && matchesRule(rule.pattern, lower, lowerSender, extractedUrls)
        }
        val matchedTrustedRule = rules.firstOrNull { rule ->
            rule.type == RuleType.TRUSTED && matchesRule(rule.pattern, lower, lowerSender, extractedUrls)
        }

        if (matchedBlockedRule != null) {
            score += 65
            signals += SecuritySignal(
                title = "Matched Blocked Rule: ${matchedBlockedRule.pattern}",
                detail = matchedBlockedRule.note.ifBlank { "This sender or domain is on your personal blocklist." },
                severity = SignalSeverity.CRITICAL
            )
        }

        // 1. Check social-engineering OTP sharing traps (highest priority)
        val hasSafeWarning = safeWarningPhrases.any { lower.contains(it) }
        val matchedTrap = sharingTrapPhrases.firstOrNull { phrase ->
            lower.contains(phrase) && !isNegatedSharePhrase(lower, phrase)
        }
        if (matchedTrap != null) {
            score += 55
            signals += SecuritySignal(
                title = "OTP Sharing Social-Engineering Trap",
                detail = "Detected phrase \"$matchedTrap\". Legitimate banks and services never ask you to read or forward an OTP to an agent.",
                severity = SignalSeverity.CRITICAL
            )
        } else if (hasSafeWarning) {
            signals += SecuritySignal(
                title = "Standard Non-Sharing Reminder Present",
                detail = "Message explicitly reminds you not to share the code, matching standard OTP templates.",
                severity = SignalSeverity.POSITIVE
            )
        }

        // 2. Check urgency manipulation
        val urgencyHits = urgencyPhrases.filter { lower.contains(it) }
        if (urgencyHits.isNotEmpty()) {
            val delta = if (urgencyHits.size >= 2) 32 else 22
            score += delta
            signals += SecuritySignal(
                title = "Urgency & Panic Pressure Detected",
                detail = "Contains pressure language (${urgencyHits.take(2).joinToString(", ")}), commonly used in smishing lures.",
                severity = SignalSeverity.WARNING
            )
        }

        // 3. Check embedded URLs
        if (extractedUrls.isNotEmpty()) {
            if (extractedOtp != null) {
                score += 12
                signals += SecuritySignal(
                    title = "Embedded Link Inside OTP Message",
                    detail = "Standard verification SMS rarely requires clicking a URL. Always navigate to the app or site manually.",
                    severity = SignalSeverity.WARNING
                )
            }

            extractedUrls.forEach { rawUrl ->
                val host = extractHost(rawUrl)
                if (rawUrl.startsWith("http://", ignoreCase = true)) {
                    score += 25
                    signals += SecuritySignal(
                        title = "Unencrypted HTTP Link",
                        detail = "Link \"$host\" uses insecure HTTP instead of HTTPS.",
                        severity = SignalSeverity.CRITICAL
                    )
                }
                if (host.isNotEmpty() && ipHostRegex.matches(host)) {
                    score += 40
                    signals += SecuritySignal(
                        title = "Raw IP Address Link",
                        detail = "Link points directly to IP address $host rather than a verified domain.",
                        severity = SignalSeverity.CRITICAL
                    )
                }
                if (host.contains("xn--")) {
                    score += 38
                    signals += SecuritySignal(
                        title = "Punycode / Lookalike Domain",
                        detail = "Domain \"$host\" uses internationalized punycode encoding often abused for homograph spoofing.",
                        severity = SignalSeverity.CRITICAL
                    )
                }
                if (shortenerDomains.any { host == it || host.endsWith(".$it") }) {
                    score += 32
                    signals += SecuritySignal(
                        title = "Hidden Destination (URL Shortener)",
                        detail = "Shortened link \"$host\" obscures the real landing page.",
                        severity = SignalSeverity.CRITICAL
                    )
                }
                val tld = host.substringAfterLast('.', "")
                if (tld in riskyTlds) {
                    score += 26
                    signals += SecuritySignal(
                        title = "High-Risk Top-Level Domain (.$tld)",
                        detail = "Domain \"$host\" uses a TLD frequently associated with disposable phishing campaigns.",
                        severity = SignalSeverity.WARNING
                    )
                }
                val dotCount = host.count { it == '.' }
                if (dotCount >= 3 && !ipHostRegex.matches(host)) {
                    score += 22
                    signals += SecuritySignal(
                        title = "Deep Subdomain Obfuscation",
                        detail = "Domain \"$host\" chains multiple subdomains, a common technique to disguise the true root domain.",
                        severity = SignalSeverity.WARNING
                    )
                }

                // Brand impersonation mismatch
                if (detectedBrand != null && host.isNotEmpty()) {
                    val officialList = brandOfficialDomains[detectedBrand].orEmpty()
                    val isOfficial = officialList.any { official ->
                        host == official || host.endsWith(".$official")
                    }
                    if (!isOfficial) {
                        score += 48
                        signals += SecuritySignal(
                            title = "$detectedBrand Impersonation Mismatch",
                            detail = "Message references $detectedBrand, but links to \"$host\" instead of an official domain (${officialList.firstOrNull()}).",
                            severity = SignalSeverity.CRITICAL
                        )
                    } else {
                        signals += SecuritySignal(
                            title = "Official $detectedBrand Domain Verified",
                            detail = "Linked host \"$host\" matches the official $detectedBrand domain registry.",
                            severity = SignalSeverity.POSITIVE
                        )
                    }
                }
            }
        } else if (extractedOtp != null) {
            signals += SecuritySignal(
                title = "No External Links Found",
                detail = "Clean text-only OTP with zero clickable phishing vectors.",
                severity = SignalSeverity.POSITIVE
            )
        }

        // 4. Callback phone bait inside OTP
        val phoneMatches = phoneNumberRegex.findAll(trimmedMessage)
            .map { it.value.trim() }
            .filter { candidate ->
                val digitsOnly = candidate.filter(Char::isDigit)
                digitsOnly.length >= 10 && digitsOnly != extractedOtp
            }
            .toList()
        if (phoneMatches.isNotEmpty() && (lower.contains("call") || lower.contains("support") || lower.contains("help") || lower.contains("cancel"))) {
            score += 24
            signals += SecuritySignal(
                title = "Callback Scam Bait Detected",
                detail = "Message urges calling ${phoneMatches.first()}. Attackers use fake fraud-desk numbers to trick you into handing over OTPs.",
                severity = SignalSeverity.WARNING
            )
        }

        // Apply trusted rule bonus only if no critical trap/impersonation fired
        val hasCriticalSignal = signals.any { it.severity == SignalSeverity.CRITICAL }
        if (matchedTrustedRule != null) {
            if (!hasCriticalSignal) {
                score = (score - 20).coerceAtLeast(0)
            }
            signals += SecuritySignal(
                title = "Matched Trusted Rule: ${matchedTrustedRule.pattern}",
                detail = matchedTrustedRule.note.ifBlank { "This sender or domain is on your allowlist." },
                severity = SignalSeverity.POSITIVE
            )
        }

        val finalScore = score.coerceIn(0, 100)
        val verdict = when {
            finalScore >= 55 -> RiskVerdict.DANGER
            finalScore >= 22 -> RiskVerdict.CAUTION
            else -> RiskVerdict.SAFE
        }

        val recommendedAction = when (verdict) {
            RiskVerdict.DANGER -> "Do NOT tap any links or share this code. Delete the message and verify directly inside the official app."
            RiskVerdict.CAUTION -> "Verify you initiated this sign-in yourself before entering the code. Avoid tapping embedded links."
            RiskVerdict.SAFE -> if (extractedOtp != null) {
                "Looks clean. Use Safe Copy to grab only the code digits with automatic clipboard wipe."
            } else {
                "No phishing indicators detected in this message."
            }
        }

        return OtpAnalysisResult(
            rawMessage = trimmedMessage,
            senderLabel = trimmedSender.ifBlank { detectedBrand ?: "Unknown Sender" },
            extractedOtp = extractedOtp,
            extractedUrls = extractedUrls,
            detectedBrand = detectedBrand,
            riskScore = finalScore,
            verdict = verdict,
            signals = signals,
            recommendedAction = recommendedAction
        )
    }

    private fun isNegatedSharePhrase(lowerMessage: String, phrase: String): Boolean {
        val idx = lowerMessage.indexOf(phrase)
        if (idx <= 0) return false
        val preceding = lowerMessage.substring((idx - 22).coerceAtLeast(0), idx)
        return preceding.contains("not ") ||
            preceding.contains("n't ") ||
            preceding.contains("never ") ||
            preceding.contains("no one ")
    }

    private fun extractOtpCode(text: String): String? {
        otpContextRegex.find(text)?.groupValues?.getOrNull(1)?.let { return it }
        otpPrefixRegex.find(text)?.groupValues?.getOrNull(1)?.let { return it }

        // Strip URLs before fallback numeric scan
        val withoutUrls = urlRegex.replace(text, " ")
        return genericOtpRegex.findAll(withoutUrls)
            .map { it.groupValues[1] }
            .firstOrNull { candidate ->
                val year = candidate.toIntOrNull()
                candidate.length in 4..8 && (year == null || year !in 1990..2035)
            }
    }

    private fun extractUrls(text: String): List<String> {
        val found = LinkedHashSet<String>()
        urlRegex.findAll(text).forEach { match ->
            found.add(match.groupValues[1].trimEnd('.', ',', ')', ']', '!', '?'))
        }
        bareDomainRegex.findAll(text).forEach { match ->
            val candidate = match.groupValues[1].trimEnd('.', ',', ')', ']', '!', '?')
            if (found.none { it.contains(candidate, ignoreCase = true) }) {
                found.add(candidate)
            }
        }
        return found.toList()
    }

    private fun extractHost(rawUrl: String): String {
        val normalized = if (rawUrl.startsWith("http://", true) || rawUrl.startsWith("https://", true)) {
            rawUrl
        } else {
            "https://$rawUrl"
        }
        return runCatching {
            URI(normalized).host?.lowercase(Locale.ROOT)?.removePrefix("www.").orEmpty()
        }.getOrDefault("")
    }

    private fun detectBrand(message: String, sender: String): String? {
        val combined = "$sender $message".lowercase(Locale.ROOT)
        return brandOfficialDomains.keys.firstOrNull { brand ->
            combined.contains(brand.lowercase(Locale.ROOT))
        }
    }

    private fun matchesRule(
        pattern: String,
        lowerMessage: String,
        lowerSender: String,
        urls: List<String>
    ): Boolean {
        val needle = pattern.trim().lowercase(Locale.ROOT)
        if (needle.isEmpty()) return false
        if (lowerSender.contains(needle) || lowerMessage.contains(needle)) return true
        return urls.any { extractHost(it).contains(needle) }
    }
}
