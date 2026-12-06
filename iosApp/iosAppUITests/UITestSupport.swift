import XCTest

/// Shared plumbing for the XCUITest flows: these drive the real app bundle on a simulator against a
/// real Supabase project, so they need the project's address and a way to get the app back to a
/// known starting point.
class SupabucktUITestCase: XCTestCase {

    /// Must match `UiTestTags` in commonMain.
    enum Tag {
        static let acknowledge = "onboarding_acknowledge"
        static let name = "credentials_name"
        static let url = "credentials_url"
        static let key = "credentials_key"
    }

    private(set) var app: XCUIApplication!

    /// Written into `TestProject.generated.swift` by `scripts/run-ios-ui-tests.sh` before it
    /// builds. An environment variable still wins, for running a single flow straight from Xcode.
    ///
    /// xcodebuild's `TEST_RUNNER_` prefix looks like the right channel for this and is not: in this
    /// Xcode it injects nothing into the UI-test runner's environment, so the flows silently
    /// skipped. Generating a source file is boring and deterministic by comparison.
    static var projectURL: String {
        ProcessInfo.processInfo.environment["SUPABASE_TEST_URL"] ?? GeneratedTestProject.url
    }

    static var projectKey: String {
        ProcessInfo.processInfo.environment["SUPABASE_TEST_KEY"] ?? GeneratedTestProject.key
    }

    static var isConfigured: Bool { !projectURL.isEmpty && !projectKey.isEmpty }

    override func setUpWithError() throws {
        try super.setUpWithError()
        continueAfterFailure = false
        try XCTSkipUnless(
            Self.isConfigured,
            """
            These flows need a throwaway Supabase project. Run them through \
            scripts/run-ios-ui-tests.sh, which starts a local stack and exports \
            SUPABASE_TEST_URL and SUPABASE_TEST_KEY.
            """
        )
        app = XCUIApplication()
        app.launch()
    }

    override func tearDown() {
        app?.terminate()
        app = nil
        super.tearDown()
    }

    // MARK: - waiting

    @discardableResult
    func require(_ element: XCUIElement, _ what: String, timeout: TimeInterval = 30) -> XCUIElement {
        XCTAssertTrue(
            element.waitForExistence(timeout: timeout),
            "\(what) never appeared within \(Int(timeout))s.\n\(app.debugDescription)"
        )
        return element
    }

    func requireGone(_ element: XCUIElement, _ what: String, timeout: TimeInterval = 20) {
        let gone = expectation(for: NSPredicate(format: "exists == false"), evaluatedWith: element)
        XCTAssertEqual(
            XCTWaiter.wait(for: [gone], timeout: timeout), .completed,
            "\(what) was still on screen after \(Int(timeout))s.\n\(app.debugDescription)"
        )
    }

    // MARK: - acting

    /// Compose text fields reach the accessibility tree with no label, so they are addressed by the
    /// test tag that `UiTestTags` puts on them. Tapping first gives the field focus; without it the
    /// keystrokes go nowhere.
    func type(_ text: String, intoFieldTagged tag: String) {
        let field = require(app.descendants(matching: .any).matching(identifier: tag).firstMatch,
                            "field tagged \(tag)")
        field.tap()
        field.typeText(text)
    }

    func tapButton(_ label: String, timeout: TimeInterval = 30) {
        require(app.buttons[label], "button \"\(label)\"", timeout: timeout).tap()
    }

    /// Lowers the on-screen keyboard if it is up.
    ///
    /// It covers the bottom of the sheet, so the submit button can be laid out underneath it and
    /// stay unreachable no matter how far the content is scrolled.
    func dismissKeyboard() {
        guard app.keyboards.count > 0 else { return }
        for name in ["Return", "return", "Done", "done"] {
            let key = app.keyboards.buttons[name]
            if key.exists {
                key.tap()
                return
            }
        }
        // No return key (the field is single-line but the keyboard may not offer one): tapping the
        // sheet's own title takes focus off the field without activating anything.
        let title = app.staticTexts["Add Supabase Credentials"]
        if title.exists { title.tap() }
    }

    /// Taps a button in the credentials sheet, scrolling the sheet until it is actually there.
    ///
    /// Two things conspire here. Compose publishes only laid-out nodes to the accessibility tree,
    /// so a button below the fold is absent rather than merely unhittable - waiting for it times
    /// out. And a real service-role key is long enough to push the submit button down there, which
    /// is why a flow typing a short dummy key could reach it directly.
    ///
    /// Scrolling the application as a whole is not a substitute: it swipes whatever is frontmost,
    /// which with the keyboard up moved the sheet rather than its content.
    func tapSheetButton(_ label: String, scrollAttempts: Int = 6) {
        dismissKeyboard()

        let button = app.buttons[label]
        if button.waitForExistence(timeout: 10) {
            tapWhenHittable(button)
            return
        }

        for attempt in 1...scrollAttempts {
            let scroller = app.scrollViews.allElementsBoundByIndex.last
            if let scroller, scroller.exists {
                scroller.swipeUp()
            } else {
                app.swipeUp()
            }
            if button.waitForExistence(timeout: 3) {
                tapWhenHittable(button)
                return
            }
            XCTContext.runActivity(named: "scrolled the sheet \(attempt)/\(scrollAttempts) looking for \"\(label)\"") { _ in }
        }

        XCTFail("""
            button "\(label)" never came into view after \(scrollAttempts) scrolls of the sheet.
            \(app.debugDescription)
            """)
    }

    /// A node can be published but sit under the sheet's edge; nudge it into view before tapping.
    private func tapWhenHittable(_ element: XCUIElement) {
        if element.isHittable {
            element.tap()
            return
        }
        let scroller = app.scrollViews.allElementsBoundByIndex.last
        if let scroller, scroller.exists { scroller.swipeUp() }
        if element.isHittable {
            element.tap()
        } else {
            // Last resort: hit its centre directly, which works for a node the tree knows about
            // but reports as not hittable.
            element.coordinate(withNormalizedOffset: CGVector(dx: 0.5, dy: 0.5)).tap()
        }
    }

    func tapTagged(_ tag: String, _ what: String) {
        require(app.descendants(matching: .any).matching(identifier: tag).firstMatch, what).tap()
    }

    // MARK: - flows

    /// Walks the onboarding pager and the security acknowledgement, leaving the app on whatever it
    /// shows a connected-but-credential-less user.
    func completeOnboarding() {
        // The pager's proceed button is "Next" until the last slide, so skipping is the stable way
        // through; its label would otherwise change under us mid-tap.
        tapButton("Skip")
        require(app.staticTexts["I understand the security risks"], "the security acknowledgement")

        // An unlabelled 48x48 checkbox - unreachable without its test tag, and "Get Started" stays
        // disabled until it is ticked.
        tapTagged(Tag.acknowledge, "the acknowledgement checkbox")

        let getStarted = require(app.buttons["Get Started"], "the \"Get Started\" button")
        XCTAssertTrue(getStarted.isEnabled, "\"Get Started\" is still disabled after acknowledging")
        getStarted.tap()
    }

    /// Opens the add-credentials sheet. Onboarding leaves the app on `Screen.Credentials`, and the
    /// entry fields live in a `ModalBottomSheet` behind `uiState.showAddSheet` - until it is open
    /// the fields do not exist.
    ///
    /// Which control opens it depends on what is already saved: the screen's floating action
    /// button is gated on `uiState.credentials.isNotEmpty()`, so a fresh install offers only the
    /// empty state's "Add My First Credentials". Both are accepted here for that reason.
    func openAddCredentialsSheet() {
        let firstRun = app.buttons["Add My First Credentials"]
        let fab = app.buttons["Add Credential"]

        if firstRun.waitForExistence(timeout: 30) {
            firstRun.tap()
        } else {
            require(fab, "an add-credential control (neither the empty state's button nor the FAB)")
                .tap()
        }
        require(app.staticTexts["Add Supabase Credentials"], "the credentials sheet")
    }

    /// Fills the credentials sheet with the test project and waits for the bucket list.
    func connect(projectName: String) {
        openAddCredentialsSheet()
        type(projectName, intoFieldTagged: Tag.name)
        type(Self.projectURL, intoFieldTagged: Tag.url)
        type(Self.projectKey, intoFieldTagged: Tag.key)

        tapSheetButton("Add")
        requireGone(app.staticTexts["Add Supabase Credentials"], "the credentials sheet")

        require(app.staticTexts[projectName], "the saved project \"\(projectName)\"").tap()
        require(app.staticTexts["Buckets"], "the bucket list")
    }
}
