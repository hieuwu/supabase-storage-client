import XCTest

/// A new user onboarding and connecting a project - the real app, on a simulator, talking to a real
/// Supabase project. Unlike the Kotlin `iosTest` flows this drives the shipped bundle, so it covers
/// the keychain-backed credential store and real hit-testing that those flows cannot.
final class ConnectFlowUITests: SupabucktUITestCase {

    func testANewUserOnboardsEntersCredentialsAndReachesTheBucketList() throws {
        completeOnboarding()
        connect(projectName: "XCUITest Project")

        XCTAssertTrue(app.staticTexts["Buckets"].exists, "expected to land on the bucket list")
    }

    func testARejectedKeyKeepsTheUserOnTheCredentialsScreen() throws {
        completeOnboarding()
        openAddCredentialsSheet()

        type("Bad Key Project", intoFieldTagged: Tag.name)
        type(Self.projectURL, intoFieldTagged: Tag.url)
        type("not-a-real-service-role-key", intoFieldTagged: Tag.key)
        tapSheetButton("Add")

        // The project saves, but opening it cannot list buckets, so the app must not pretend it is
        // connected.
        if app.staticTexts["Bad Key Project"].waitForExistence(timeout: 10) {
            app.staticTexts["Bad Key Project"].tap()
        }
        XCTAssertFalse(
            app.staticTexts["Buckets"].waitForExistence(timeout: 10),
            "a rejected key should not reach the bucket list.\n\(app.debugDescription)"
        )
    }
}
