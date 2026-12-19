package io.github.magisk317.smscode.rule.utils

import io.github.magisk317.smscode.rule.model.SmsCodeMatchedRuleSource
import io.github.magisk317.smscode.rule.model.SmsCodeParseSource
import io.github.magisk317.smscode.rule.model.SmsCodeParseSourceKind
import io.github.magisk317.smscode.rule.model.SmsCodeRuleSpec
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.Test

class SmsCodeUtilsTest {
    private val persianKeywordsRegex = "رمز\\s*یکبار\\s*مصرف|کد\\s*تایید|کد\\s*تأیید|کد\\s*فعالسازی|رمز\\s*پویا|رمز|کد|پویا"

    @Test
    fun `parse prefers custom rule when available`() {
        val result = SmsCodeUtils.parseSmsCodeResult(
            content = "【Acme】login code is Z9X8, valid for five minutes",
            keywordsRegex = "code",
            rules = listOf(
                SmsCodeRuleSpec(
                    company = "Acme",
                    codeKeyword = "login",
                    codeRegex = "[A-Z0-9]{4}",
                ),
            ),
        )

        assertEquals("Z9X8", result.code)
        assertNotNull(result.matchedRule)
        assertEquals(SmsCodeMatchedRuleSource.CUSTOM, result.matchedRule?.source)
    }

    @Test
    fun `parse ignores date like tokens and keeps nearby verification code`() {
        val result = SmsCodeUtils.parseSmsCodeResult(
            content = "【Acme】2026年03月28日验证码123456，请勿泄露。",
            keywordsRegex = "验证码",
        )

        assertEquals("123456", result.code)
        assertEquals(SmsCodeMatchedRuleSource.BUILTIN, result.matchedRule?.source)
    }

    @Test
    fun `parse ignores url domain token even when custom keyword is too broad`() {
        val result = SmsCodeUtils.parseSmsCodeResult(
            content = "请点击 br.pingan.com/zYR 完成后续操作。",
            keywordsRegex = "pin",
        )

        assertEquals("", result.code)
    }

    @Test
    fun `parse extracts verification code with a non-ascii password keyword and rejects data unit tokens`() {
        val sms = "【中国移动客户端】验证密码：037481。尊敬的客户，您好！您正在中国移动线上渠道为     号码兑换流量红包100MB（24小时），资费0元，包含流量100MB，办理成功后立即生效，24小时后失效，验证码有效期2分钟，若非本人操作请勿泄露，任何索取行为均可能涉嫌诈骗。"

        // Rule for Gmail (targeted to package, should not fallback to 100MB)
        val gmailRule = SmsCodeRuleSpec(
            company = "Gmail",
            codeKeyword = "验证码",
            codeRegex = "(?i)(?<![A-Z0-9])(?=[A-Z0-9]{4,10}(?![A-Z0-9]))(?=[A-Z0-9]*\\d)[A-Z0-9]{4,10}",
            packageNameHint = "com.google.android.gm",
            priority = 120,
            source = SmsCodeMatchedRuleSource.OFFICIAL,
        )

        // China Mobile official rule
        val chinaMobileRule = SmsCodeRuleSpec(
            company = "中国移动",
            codeKeyword = "验证密码",
            codeRegex = "(?<=验证密码[:：])\\d{4,8}",
            priority = 120,
            source = SmsCodeMatchedRuleSource.OFFICIAL,
        )

        val result = SmsCodeUtils.parseSmsCodeResult(
            content = sms,
            keywordsRegex = "验证码|验证密码",
            rules = listOf(gmailRule, chinaMobileRule),
        )

        assertEquals("037481", result.code)
        assertEquals(SmsCodeMatchedRuleSource.OFFICIAL, result.matchedRule?.source)
    }

    @Test
    fun `parse accepts verification code followed by sentence period`() {
        val result = SmsCodeUtils.parseSmsCodeResult(
            content =
                "【优速通】您的 Coinbase 验证代码是：123456. " +
                    "请勿与任何人分享此代码；我们的员工绝不会要求您提供代码。",
            keywordsRegex = "验证代码",
        )

        assertEquals("123456", result.code)
        assertEquals(SmsCodeMatchedRuleSource.BUILTIN, result.matchedRule?.source)
    }

    @Test
    fun `official rule accepts verification code followed by sentence period`() {
        val result = SmsCodeUtils.parseSmsCodeResult(
            content = "【Acme】验证代码：123456. 请勿泄露。",
            keywordsRegex = "验证代码",
            rules = listOf(
                SmsCodeRuleSpec(
                    company = "Acme",
                    codeKeyword = "验证代码",
                    codeRegex = "\\d{6}",
                    source = SmsCodeMatchedRuleSource.OFFICIAL,
                ),
            ),
        )

        assertEquals("123456", result.code)
        assertEquals(SmsCodeMatchedRuleSource.OFFICIAL, result.matchedRule?.source)
    }

    @Test
    fun `parse still rejects numeric token inside bare domain`() {
        val result = SmsCodeUtils.parseSmsCodeResult(
            content = "Verification code lookup: example.123456.com",
            keywordsRegex = "code",
        )

        assertEquals("", result.code)
    }

    @Test
    fun `parse skips invalid custom rule and keeps later matching rule`() {
        val result = SmsCodeUtils.parseSmsCodeResult(
            content = "【Acme】验证码:246810",
            keywordsRegex = "验证码",
            rules = listOf(
                SmsCodeRuleSpec(
                    company = "Acme",
                    codeKeyword = "验证码",
                    codeRegex = "[",
                ),
                SmsCodeRuleSpec(
                    company = "Acme",
                    codeKeyword = "验证码",
                    codeRegex = "(?<=验证码:)\\d{6}",
                ),
            ),
        )

        assertEquals("246810", result.code)
        assertEquals(SmsCodeMatchedRuleSource.CUSTOM, result.matchedRule?.source)
    }

    @Test
    fun `parse can fallback to custom rule when company token is missing`() {
        val result = SmsCodeUtils.parseSmsCodeResult(
            content = "【验证密码】领奖验证码:2108，5分钟有效；请前往移动云盘APP领取。",
            keywordsRegex = "验证码",
            rules = listOf(
                SmsCodeRuleSpec(
                    company = "中国移动云盘",
                    codeKeyword = "领奖验证码",
                    codeRegex = "(?<=领奖验证码[:：])\\d{4,8}",
                ),
            ),
        )

        assertEquals("2108", result.code)
        assertEquals(SmsCodeMatchedRuleSource.CUSTOM, result.matchedRule?.source)
    }

    @Test
    fun `parse marks official rule hit as official source`() {
        val result = SmsCodeUtils.parseSmsCodeResult(
            content = "【Acme】验证码:246810",
            keywordsRegex = "验证码",
            rules = listOf(
                SmsCodeRuleSpec(
                    company = "Acme",
                    codeKeyword = "验证码",
                    codeRegex = "(?<=验证码:)\\d{6}",
                    source = SmsCodeMatchedRuleSource.OFFICIAL,
                ),
            ),
        )

        assertEquals("246810", result.code)
        assertEquals(SmsCodeMatchedRuleSource.OFFICIAL, result.matchedRule?.source)
    }

    @Test
    fun `parse prefers strict company hit over relaxed fallback candidate`() {
        val result = SmsCodeUtils.parseSmsCodeResult(
            content = "【Acme】验证码:246810",
            keywordsRegex = "验证码",
            rules = listOf(
                SmsCodeRuleSpec(
                    company = "Other",
                    codeKeyword = "验证码",
                    codeRegex = "\\d{4}",
                ),
                SmsCodeRuleSpec(
                    company = "Acme",
                    codeKeyword = "验证码",
                    codeRegex = "(?<=验证码:)\\d{6}",
                ),
            ),
        )

        assertEquals("246810", result.code)
        assertEquals(SmsCodeMatchedRuleSource.CUSTOM, result.matchedRule?.source)
        assertEquals(2, result.matchedRule?.ordinal)
    }

    @Test
    fun `parse applies packageNameHint only when source is present`() {
        val rule = SmsCodeRuleSpec(
            company = "Gmail",
            codeKeyword = "verification code",
            codeRegex = "(?<![A-Z0-9])(?=[A-Z0-9]{4,10}(?![A-Z0-9]))(?=[A-Z0-9]*\\d)[A-Z0-9]{4,10}",
            packageNameHint = "com.google.android.gm",
        )

        val noSourceNoCompanyResult = SmsCodeUtils.parseSmsCodeResult(
            content = "Your verification code is 731284",
            keywordsRegex = "验证码",
            rules = listOf(rule),
        )
        val noSourceCompanyMatchedResult = SmsCodeUtils.parseSmsCodeResult(
            content = "【Gmail】Your verification code is 731284",
            keywordsRegex = "验证码",
            rules = listOf(rule),
        )
        val matchedPackageResult = SmsCodeUtils.parseSmsCodeResult(
            content = "Your verification code is 731284",
            keywordsRegex = "验证码",
            rules = listOf(rule),
            source = SmsCodeParseSource(
                packageName = "com.google.android.gm",
                sourceKind = SmsCodeParseSourceKind.APP_NOTIFICATION,
            ),
        )
        val mismatchedPackageResult = SmsCodeUtils.parseSmsCodeResult(
            content = "Your verification code is 731284",
            keywordsRegex = "验证码",
            rules = listOf(rule),
            source = SmsCodeParseSource(
                packageName = "com.example.mail",
                sourceKind = SmsCodeParseSourceKind.APP_NOTIFICATION,
            ),
        )

        assertEquals("", noSourceNoCompanyResult.code)
        assertEquals("731284", noSourceCompanyMatchedResult.code)
        assertEquals("731284", matchedPackageResult.code)
        assertEquals("", mismatchedPackageResult.code)
    }

    @Test
    fun `parse applies senderRegex to notification sender source`() {
        val rule = SmsCodeRuleSpec(
            company = "Voice",
            codeKeyword = "verification code",
            codeRegex = "(?<![A-Z0-9])(?=[A-Z0-9]{4,10}(?![A-Z0-9]))(?=[A-Z0-9]*\\d)[A-Z0-9]{4,10}",
            senderRegex = "Google Voice|voice-noreply@example\\.com",
        )

        val matchedSenderResult = SmsCodeUtils.parseSmsCodeResult(
            content = "Your Google Voice verification code is GV42",
            keywordsRegex = "验证码",
            rules = listOf(rule),
            source = SmsCodeParseSource(
                sender = "Google Voice",
                title = "Google Voice",
                sourceKind = SmsCodeParseSourceKind.APP_NOTIFICATION,
            ),
        )
        val mismatchedSenderResult = SmsCodeUtils.parseSmsCodeResult(
            content = "Your Google Voice verification code is GV42",
            keywordsRegex = "验证码",
            rules = listOf(rule),
            source = SmsCodeParseSource(
                sender = "Marketing",
                title = "Promotion",
                sourceKind = SmsCodeParseSourceKind.APP_NOTIFICATION,
            ),
        )

        assertEquals("GV42", matchedSenderResult.code)
        assertEquals("", mismatchedSenderResult.code)
    }

    @Test
    fun `parse does not treat url amount date or order numbers as custom-rule codes`() {
        val broadRule = SmsCodeRuleSpec(
            company = "Acme",
            codeKeyword = "code",
            codeRegex = "\\d{4,8}",
        )

        listOf(
            "Open https://example.com/123456?code=reset to continue.",
            "Your amount is 50000.00 USD, code SAVE20 applies at checkout.",
            "Your appointment is 2026年07月06日. use code SAVE20 for parking.",
            "Order 246810 has shipped and tracking details are ready. Promo code SAVE20 expires today.",
        ).forEach { content ->
            val result = SmsCodeUtils.parseSmsCodeResult(
                content = content,
                keywordsRegex = "验证码",
                rules = listOf(broadRule),
            )

            assertEquals("", result.code, "content=$content")
        }
    }

    @Test
    fun `parse extracts Persian OTP code with default regex and Persian digits - Issue 267`() {
        val persianSms = """
            انتقال به
            56765*1234
            مبلغ 100,000
            رمز 55412884
            تاریخ 1405/06/13 11:33:06
        """.trimIndent()

        val result = SmsCodeUtils.parseSmsCodeResult(
            content = persianSms,
            keywordsRegex = persianKeywordsRegex,
        )

        assertEquals("55412884", result.code)
    }

    @Test
    fun `parse extracts Persian OTP code when digits are Eastern Arabic numerals - Issue 267`() {
        // ۵۵۴۱۲۸۸۴ in Persian digits corresponds to 55412884
        val persianDigitsSms = """
            انتقال به
            ۵۶۷۶۵*۱۲۳۴
            مبلغ ۱۰۰,۰۰۰
            رمز ۵۵۴۱۲۸۸۴
            تاریخ ۱۴۰۵/۰۶/۱۳ ۱۱:۳۳:۰۶
        """.trimIndent()

        val result = SmsCodeUtils.parseSmsCodeResult(
            content = persianDigitsSms,
            keywordsRegex = persianKeywordsRegex,
        )

        assertEquals("55412884", result.code)
    }

    @Test
    fun `parse extracts Persian OTP code next to short keyword after a long keyword phrase - Issue 267`() {
        // 2026-09-26 feedback original: the long phrase "رمز پویا" sits on line 2 while the code
        // follows the bare "رمز" on the last line. Nearness must consider every keyword match,
        // not only the first one, otherwise the real code falls outside the distance threshold.
        val persianSms = """
            بلو
            بفرمایید رمز پویا
            خرید
            اسنپ پي
            مبلغ: 2,730,000 ریال
            رمز: 942144
        """.trimIndent()

        val result = SmsCodeUtils.parseSmsCodeResult(
            content = persianSms,
            keywordsRegex = persianKeywordsRegex,
        )

        assertEquals("942144", result.code)
    }

    @Test
    fun `parse extracts Eastern Arabic Persian OTP next to short keyword - Issue 267`() {
        // ۹۴۲۱۴۴ in Persian digits corresponds to 942144
        val persianDigitsSms = """
            بلو
            بفرمایید رمز پویا
            خرید
            اسنپ پي
            مبلغ: 2,730,000 ریال
            رمز: ۹۴۲۱۴۴
        """.trimIndent()

        val result = SmsCodeUtils.parseSmsCodeResult(
            content = persianDigitsSms,
            keywordsRegex = persianKeywordsRegex,
        )

        assertEquals("942144", result.code)
    }

    @Test
    fun `parse keeps nearest code when a date line follows Persian OTP - Issue 267`() {
        // The trailing date yields a 4-digit run closer to the line-2 keyword than the code is,
        // but the code sits immediately after the adjacent "رمز" and must still win.
        val persianSms = """
            بلو
            بفرمایید رمز پویا
            خرید
            اسنپ پي
            مبلغ: 2,730,000 ریال
            رمز 942144
            تاریخ 1405/06/13
        """.trimIndent()

        val result = SmsCodeUtils.parseSmsCodeResult(
            content = persianSms,
            keywordsRegex = persianKeywordsRegex,
        )

        assertEquals("942144", result.code)
    }

    @Test
    fun `parse prefers code adjacent to keyword over higher level digit run elsewhere - Issue 267`() {
        // 654321 is a 6-digit run (higher match level) but it belongs to the order id;
        // 1234 sits right next to the keyword and is the actual code.
        val result = SmsCodeUtils.parseSmsCodeResult(
            content = "【Acme】验证码1234，订单号654321已发货，请勿泄露。",
            keywordsRegex = "验证码",
        )

        assertEquals("1234", result.code)
    }

    @Test
    fun `parse respects dynamic rejectedSuffixes from rule catalog`() {
        val rule = SmsCodeRuleSpec(
            company = "GameService",
            codeKeyword = "code",
            codeRegex = "(?<![a-zA-Z0-9])[0-9]{4,8}(?![a-zA-Z0-9])",
            rejectedSuffixes = listOf("pts", "points", "min"),
            source = SmsCodeMatchedRuleSource.OFFICIAL,
        )

        val sms = "GameService code: your bonus is 5000pts! Your code is 123456, valid for 10min."
        val result = SmsCodeUtils.parseSmsCodeResult(
            content = sms,
            keywordsRegex = "code",
            rules = listOf(rule),
        )

        assertEquals("123456", result.code)
    }

    @Test
    fun `parse extracts code from catalog rules alone when keywords regex is blank`() {
        // Host preference defaults are empty; the bundled rule catalog must fully
        // take over keyword anchoring and extraction (Plan-B end state).
        val sms = "【中国移动客户端】验证密码：037481。尊敬的客户，您好！您正在中国移动线上渠道为     号码兑换流量红包100MB（24小时），资费0元，包含流量100MB，办理成功后立即生效，24小时后失效，验证码有效期2分钟，若非本人操作请勿泄露，任何索取行为均可能涉嫌诈骗。"
        val gmailRule = SmsCodeRuleSpec(
            company = "Gmail",
            codeKeyword = "验证码",
            codeRegex = "(?i)(?<![A-Z0-9])(?=[A-Z0-9]{4,10}(?![A-Z0-9]))(?=[A-Z0-9]*\\d)[A-Z0-9]{4,10}",
            packageNameHint = "com.google.android.gm",
            priority = 120,
            source = SmsCodeMatchedRuleSource.OFFICIAL,
        )
        val chinaMobileRule = SmsCodeRuleSpec(
            company = "中国移动",
            codeKeyword = "验证密码",
            codeRegex = "(?<=验证密码[:：])\\d{4,8}",
            priority = 120,
            source = SmsCodeMatchedRuleSource.OFFICIAL,
        )
        val genericNumericRule = SmsCodeRuleSpec(
            company = null,
            codeKeyword = "验证码",
            codeRegex = "(?<![a-zA-Z0-9])[0-9]{4,8}(?![a-zA-Z0-9])",
            priority = 10,
            source = SmsCodeMatchedRuleSource.OFFICIAL,
        )

        val result = SmsCodeUtils.parseSmsCodeResult(
            content = sms,
            keywordsRegex = "",
            rules = listOf(gmailRule, chinaMobileRule, genericNumericRule),
        )

        assertEquals("037481", result.code)
        assertEquals(SmsCodeMatchedRuleSource.OFFICIAL, result.matchedRule?.source)
    }

    @Test
    fun `parse finds nothing with blank keywords regex when generic rules cannot anchor`() {
        // Without the targeted china-mobile rule the generic keyword cannot anchor
        // the leading code (beyond the distance threshold), so nothing may be
        // extracted and the quantity-unit tokens must stay rejected.
        val sms = "【中国移动客户端】尊敬的客户，您正在中国移动线上渠道兑换流量红包100MB（24小时），资费0元，包含流量100MB，办理成功后立即生效，24小时后失效，验证码有效期2分钟。"
        val genericNumericRule = SmsCodeRuleSpec(
            company = null,
            codeKeyword = "验证码",
            codeRegex = "(?<![a-zA-Z0-9])[0-9]{4,8}(?![a-zA-Z0-9])",
            priority = 10,
            source = SmsCodeMatchedRuleSource.OFFICIAL,
        )

        val result = SmsCodeUtils.parseSmsCodeResult(
            content = sms,
            keywordsRegex = "",
            rules = listOf(genericNumericRule),
        )

        assertEquals("", result.code)
    }

    @Test
    fun `parse suppresses generic fallback when targeted brand mismatches source`() {
        // A notification claiming another app's brand (sender matches the targeted
        // rule, package does not) must not yield a code via the generic fallback.
        val voiceRule = SmsCodeRuleSpec(
            company = "Google Voice",
            codeKeyword = "code",
            codeRegex = "(?i)(?<![A-Z0-9])(?=[A-Z0-9]{4,10}(?![A-Z0-9]))(?=[A-Z0-9]*\\d)[A-Z0-9]{4,10}",
            packageNameHint = "com.google.android.apps.googlevoice",
            senderRegex = "Google Voice|Voice",
            priority = 120,
            source = SmsCodeMatchedRuleSource.OFFICIAL,
        )

        val result = SmsCodeUtils.parseSmsCodeResult(
            content = "Google Voice\nYour Google Voice verification code is GV42",
            keywordsRegex = "(?i)(?<![a-z])(?:verification|verify|otp|passcode|pin|code)(?![a-z])",
            rules = listOf(voiceRule),
            source = SmsCodeParseSource(
                packageName = "com.example.chat",
                sender = "Google Voice",
                title = "Google Voice",
                sourceKind = SmsCodeParseSourceKind.APP_NOTIFICATION,
            ),
        )

        assertEquals("", result.code)
    }

    @Test
    fun `official rule keyword matches across unicode case`() {
        // Catalog keywords are literal for OFFICIAL rules; the quoted pattern must
        // fold case for non-ASCII scripts (Cyrillic) or the rule is skipped.
        val result = SmsCodeUtils.parseSmsCodeResult(
            content = "Код: 482910",
            keywordsRegex = "",
            rules = listOf(
                SmsCodeRuleSpec(
                    company = null,
                    codeKeyword = "код",
                    codeRegex = "(?<![a-zA-Z0-9])[0-9]{4,8}(?![a-zA-Z0-9])",
                    priority = 10,
                    source = SmsCodeMatchedRuleSource.OFFICIAL,
                ),
            ),
        )

        assertEquals("482910", result.code)
    }
}
