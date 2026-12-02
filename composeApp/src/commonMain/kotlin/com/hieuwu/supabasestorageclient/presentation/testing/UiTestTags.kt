package com.hieuwu.supabasestorageclient.presentation.testing

/**
 * Stable handles for UI tests, applied with `Modifier.testTag`.
 *
 * Compose maps a test tag to Espresso's view tag on Android and to `accessibilityIdentifier` on
 * iOS, so the same string addresses a control from both the Compose test APIs and XCUITest.
 *
 * Only controls that tests cannot reach by their visible text need one. A button labelled
 * "Get Started" is already addressable; an icon button or a text field is not - it reaches the
 * accessibility tree with no label at all, which is why the onboarding checkbox was invisible to
 * XCUITest and left "Get Started" permanently disabled.
 *
 * These strings are part of the test contract: renaming one breaks the suites that use it.
 */
object UiTestTags {

    /** The "I understand the security risks" checkbox on the onboarding security slide. */
    const val ONBOARDING_ACKNOWLEDGE = "onboarding_acknowledge"

    /** Credential entry fields, in the order the sheet presents them. */
    const val CREDENTIALS_NAME = "credentials_name"
    const val CREDENTIALS_URL = "credentials_url"
    const val CREDENTIALS_KEY = "credentials_key"
}
