package io.github.magisk317.smscode.rule.notification

import io.github.magisk317.smscode.rule.model.SmsCodeParseSource
import io.github.magisk317.smscode.rule.model.SmsCodeParseSourceKind
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The engine contract every host (JVM and Kotlin/Native) must satisfy: these
 * cases carry the inline (?i group, lookbehind/lookahead, and CJK anchors, so
 * running this suite on a simulator is the acceptance gate before iOS enables
 * code extraction.
 */
class NotificationSmsCodeRulesTest {

    @Test
    fun `english keyword extracts six digit code`() {
        assertEquals(
            "123456",
            NotificationSmsCodeRules.extractCode("Your verification code is 123456", null),
        )
    }

    @Test
    fun `uppercase otp keyword folds case`() {
        assertEquals(
            "654321",
            NotificationSmsCodeRules.extractCode("YOUR OTP: 654321 do not share", null),
        )
    }

    @Test
    fun `chinese keyword extracts code`() {
        assertEquals(
            "123456",
            NotificationSmsCodeRules.extractCode("您的验证码为123456，请勿泄露。", null),
        )
    }

    @Test
    fun `nearest token to keyword wins over longer digit run`() {
        assertEquals(
            "1234",
            NotificationSmsCodeRules.extractCode("【中国移动】验证码1234，订单号654321已发货", null),
        )
    }

    @Test
    fun `google voice source matched rule extracts alphanumeric code`() {
        val source = SmsCodeParseSource(
            packageName = "com.google.android.apps.googlevoice",
            sender = "Google Voice",
            sourceKind = SmsCodeParseSourceKind.APP_NOTIFICATION,
        )
        assertEquals(
            "246810",
            NotificationSmsCodeRules.extractCode("Your Google Voice code is 246810.", source),
        )
    }

    @Test
    fun `quantity unit is not a code`() {
        assertEquals(
            "",
            NotificationSmsCodeRules.extractCode("Your code is valid for 100MB data", null),
        )
    }
}
