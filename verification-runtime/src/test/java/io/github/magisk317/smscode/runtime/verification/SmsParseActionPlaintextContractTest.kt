package io.github.magisk317.smscode.runtime.verification

import java.io.File
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Test

/**
 * Plaintext hygiene contract for the SMS parsing hot path.
 *
 * This contract moved here from the XposedSmsCode host's LogChannelContractTest
 * when the parser started shipping inside this kit (artifact-first Wave 3):
 * the scanned source now lives in this repository, so the check runs wherever
 * this module's unit tests run - kit CI on every change, and the host's
 * source-shaped (`-PsmscodeCoreSource`) builds.
 */
class SmsParseActionPlaintextContractTest {

    @Test
    fun smsParser_neverLogsSuccessfulSenderBodyOrCodePlaintext() {
        val sourceFile = File("src/main/java/io/github/magisk317/smscode/runtime/verification/SmsParseAction.kt")
        check(sourceFile.isFile) {
            "Parser source moved without updating this contract: ${sourceFile.absolutePath}"
        }
        val source = sourceFile.readText()

        assertFalse(source.contains("Sender" + ": %s"))
        assertFalse(source.contains("Body" + ": %s"))
        assertFalse(source.contains("Diag SMS " + "body"))
        assertFalse(source.contains("code=%s, " + "body=%s"))
    }
}
