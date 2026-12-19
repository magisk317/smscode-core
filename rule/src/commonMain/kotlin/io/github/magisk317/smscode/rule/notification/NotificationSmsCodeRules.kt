package io.github.magisk317.smscode.rule.notification

import io.github.magisk317.smscode.rule.model.SmsCodeParseSource
import io.github.magisk317.smscode.rule.model.SmsCodeRuleSpec
import io.github.magisk317.smscode.rule.utils.SmsCodeUtils

/**
 * Notification-flavoured verification-code vocabulary shared by every capture
 * host: the Android Xposed notification analyzer and the iOS companion both
 * capture from notification-shaped content, so they must agree on the keyword
 * regex, code regexes and the targeted brand rules. Diverging vocabularies
 * would drift recordType/smsCode per platform against the same backend.
 *
 * NOTE for native hosts: [KEYWORDS_REGEX] carries a Java-style inline flag
 * group (?i...); the JVM engine has always accepted it, but the iOS runtime
 * must confirm the Kotlin/Native regex engine compiles it before iOS enables
 * code extraction (the parse call degrades to "no code" if it does not).
 */
object NotificationSmsCodeRules {

    const val KEYWORDS_REGEX =
        "验证码|校验码|检验码|确认码|激活码|动态码|安全码|(?i)(?<![a-z])(?:verification|verify|otp|passcode|pin|code)(?![a-z])"

    const val ALPHANUMERIC_CODE_REGEX =
        "(?i)(?<![A-Z0-9])(?=[A-Z0-9]{4,10}(?![A-Z0-9]))(?=[A-Z0-9]*\\d)[A-Z0-9]{4,10}"

    val TARGETED_RULES = listOf(
        SmsCodeRuleSpec(company = "Gmail", codeKeyword = "code", codeRegex = ALPHANUMERIC_CODE_REGEX, packageNameHint = "com.google.android.gm"),
        SmsCodeRuleSpec(company = "Email", codeKeyword = "code", codeRegex = ALPHANUMERIC_CODE_REGEX, packageNameHint = "com.android.email"),
        SmsCodeRuleSpec(
            company = "Google Voice",
            codeKeyword = "code",
            codeRegex = ALPHANUMERIC_CODE_REGEX,
            packageNameHint = "com.google.android.apps.googlevoice",
            senderRegex = "Google Voice|Voice",
        ),
    )

    fun extractCode(content: String, source: SmsCodeParseSource?): String {
        if (content.isBlank()) return ""
        return SmsCodeUtils.parseSmsCodeResult(
            content = content,
            keywordsRegex = KEYWORDS_REGEX,
            rules = TARGETED_RULES,
            source = source,
        ).code
    }
}
