package com.example

import com.example.analyzer.OtpSecurityAnalyzer
import com.example.analyzer.RiskVerdict
import com.example.crypto.TotpAlgorithm
import com.example.crypto.TotpGenerator
import com.example.data.local.RuleType
import com.example.data.local.SenderRuleEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OtpShieldUnitTest {

    @Test
    fun totpGenerator_matchesRfc6238TestVectorSha1() {
        // RFC 6238 test secret ASCII "12345678901234567890" encoded in Base32
        val rfcSecretBase32 = "GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ"
        val code8 = TotpGenerator.generateCode(
            secretBase32 = rfcSecretBase32,
            timeSeconds = 59L,
            periodSeconds = 30,
            digits = 8,
            algorithm = TotpAlgorithm.SHA1
        )
        assertEquals("94287082", code8)

        val code6 = TotpGenerator.generateCode(
            secretBase32 = rfcSecretBase32,
            timeSeconds = 59L,
            periodSeconds = 30,
            digits = 6,
            algorithm = TotpAlgorithm.SHA1
        )
        assertEquals("287082", code6)
    }

    @Test
    fun analyzer_classifiesCleanBankOtpAsSafe() {
        val result = OtpSecurityAnalyzer.analyze(
            message = "Your GitHub sign-in verification code is 482917. Never share this code with anyone.",
            sender = "GitHub"
        )
        assertEquals("482917", result.extractedOtp)
        assertEquals(RiskVerdict.SAFE, result.verdict)
        assertTrue(result.riskScore < 22)
    }

    @Test
    fun analyzer_detectsPhishingBrandImpersonationAndRiskyDomain() {
        val result = OtpSecurityAnalyzer.analyze(
            message = "URGENT: PayPal account suspended in 5 minutes! Use code 739104 and verify immediately at http://paypal-verify.secure-check.xyz/login",
            sender = "PayPal Alert"
        )
        assertEquals("739104", result.extractedOtp)
        assertEquals(RiskVerdict.DANGER, result.verdict)
        assertTrue(result.riskScore >= 55)
    }

    @Test
    fun analyzer_detectsSocialEngineeringAgentTrap() {
        val result = OtpSecurityAnalyzer.analyze(
            message = "Unauthorized transaction detected. Read this code 619204 to our support agent on +1-800-555-0192 to confirm refund.",
            sender = "Bank Desk"
        )
        assertEquals("619204", result.extractedOtp)
        assertEquals(RiskVerdict.DANGER, result.verdict)
    }

    @Test
    fun analyzer_appliesCustomBlockedRule() {
        val rules = listOf(
            SenderRuleEntity(
                id = 1L,
                pattern = "SCAMMER-ID",
                type = RuleType.BLOCKED,
                note = "Known spoofed header"
            )
        )
        val result = OtpSecurityAnalyzer.analyze(
            message = "Your code is 112233",
            sender = "SCAMMER-ID",
            rules = rules
        )
        assertEquals(RiskVerdict.DANGER, result.verdict)
    }
}
