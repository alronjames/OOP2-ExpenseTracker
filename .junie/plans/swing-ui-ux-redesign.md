---
sessionId: session-261130-162319-1bqm
---

# Requirements

### Goal
Polish the existing Java Swing Personal Expense Tracker into a calm, accessible desktop workspace that clearly communicates location and the next action, without changing financial logic, data models, or persistence.

### Scope
- Preserve the existing roles, page content, and business behavior; refine presentation, navigation, validation, and interaction feedback only.
- Match the fintech reference palette: deep teal `#0F766E`, darker teal hover `#115E59`, mint `#F0FDFA`, cool-slate canvas `#F8FAFC`, white cards, slate text, emerald income, and coral-red spending.
- Use a reusable `UITheme` helper for palette, fonts, spacing, rounded borders, buttons, and shared layout tokens, retaining compatibility with existing theme/style callers.
- Use concise bold text labels in the left navigation. Personal users see Overview, Transactions, Budgets & Reports, and Recommendations; advisors and admins retain only their existing role-appropriate workspace.
- Keep an app name, current page, signed-in username and role, and Logout in the top bar. Set the minimum main-window size to 1000×640 and keep layouts resize-safe.
- Make controls visibly clickable with primary, secondary, destructive, hover, pressed, keyboard-focus, disabled, and hand-cursor states. Confirm destructive actions.
- Add consistent anti-aliased typography, spacing, rounded surfaces/inputs/buttons, accessible contrast, logical Tab order, shared currency/date formatting, inline field errors, and plain-language empty/error messages.
- Animate page changes, dialogs, hover feedback, and budget progress subtly and cancellably; never block user input.

### Screen outcomes
- Login uses an approximately 800×500 split layout: a deep-teal 45% brand panel with a simple wallet/chart mark and a white 55% sign-in panel with inline feedback and a show/hide password control.
- The main header includes a brand mark/title, current page, signed-in username and role, a teal initial avatar, and Logout.
- Overview remains the first personal-user page and shows monthly income, spending, remaining budget, net balance, recent transactions, and category spending.
- Overview keeps four responsive KPI cards and a two-column recent-transactions/category-spending area, with readable right-aligned currency values and a helpful empty state.
- Transactions keeps search/type/category/date filters above its table; add/edit remain focused dialogs and edit/delete operate on the selected row.
- Budgets & Reports keeps month and limit controls together, with spent/remaining context, an animated progress bar, and category breakdown table.
- Recommendations show dated cards with advisor attribution and a friendly empty state.
- Advisor and admin workspaces retain their existing purpose and data flows, with the same visual, validation, confirmation, and accessibility conventions.

# Technical Design

### Current Implementation
`ExpenseTrackerApp.java` owns role-aware page construction, the header/left rail, and a `CardLayout`; its rail currently marks selection with a white surface and changes unselected labels to plain weight. `AppStyle.java` supplies shared colors, basic button/table styling, cards, and locale-default currency formatting. `DashboardPanel.java`, `TransactionPanel.java`, `BudgetReportPanel.java`, and `RecommendationPanel.java` already provide the personal-user screen structure; `AdvisorPanel.java` and `AdminPanel.java` are separate role-specific panels. Forms and confirmations currently use `JOptionPane`, including the transaction editor, registration, advisor messages, and admin destructive actions. No reusable animation/timer helper, custom paint path, or startup text-antialiasing setup exists.

### Key Decisions
- Use the selected shared-Animator architecture: a reusable `Animator` owns cancellable Swing timers/easing, while an animated page host and shared dialog/control wrappers define what is painted. Keep existing panel boundaries and domain operations intact.
- Add `UITheme.java` as the canonical palette, typography, and layout-token layer; retain `Theme.java` and `AppStyle.java` as compatibility facades so existing components and action bindings continue to work.
- Use custom Swing painting only where rounded shapes or animated alpha/translation/scale are required, applying the requested rendering hints in each custom `paintComponent`. Set text-AA system properties before any top-level window is instantiated.

### Page and animation structure
```mermaid
graph LR
App[ExpenseTrackerApp] --> Shell[Header and role rail]
Shell --> Host[Animated page host]
Host --> Pages[Existing role-specific panels]
Host --> Animator[Shared Animator]
Dialogs[Animated dialog wrapper] --> Animator
Controls[Styled buttons and progress] --> Animator
Theme[Theme and AppStyle] --> Shell
Theme --> Pages
```
`AnimatedPageHost` will coordinate the existing page cards: outgoing content fades over 150 ms; the incoming page fades in and moves up about 12 px over 250 ms, both with the requested ease-out curve. It will cancel/replace an in-flight transition on rapid navigation and keep the new page responsive. `Animator` will use EDT-owned `javax.swing.Timer` ticks at roughly 16 ms and expose cancellation/completion so hover, dialog, and progress effects do not leak timers. Dialog wrappers will provide 96%-to-100% opening scale/fade and a 300 ms fade/shrink close; button hover transitions target about 150 ms, and budget progress transitions target 500 ms.

### Files and Responsibilities
- Add `src/UITheme.java` and evolve `src/Theme.java`/`src/AppStyle.java` to provide the required palette, Segoe UI/SansSerif font setup, shared rounded component styling, accessible focus/disabled states, and consistent format helpers.
- Add `src/Animator.java`, `src/AnimatedPageHost.java`, and `src/AnimatedDialog.java` for cancellable easing/timers, page switching, and animated dialog presentation while preserving existing dialog results and action handlers.
- Update `src/ExpenseTrackerApp.java` for the specified app name, bold text-only rail labels, teal selected state, role-aware page-title header, animated host, and 1000×640 minimum size.
- Update `src/LoginForm.java` to configure system text antialiasing before window creation and use the shared theme/dialog behavior.
- Update `src/DashboardPanel.java`, `src/TransactionPanel.java`, `src/BudgetReportPanel.java`, and `src/RecommendationPanel.java` for consistent visual hierarchy, formats, inline validation/empty states, and progress animation without changing transaction or budget operations.
- Update `src/AdvisorPanel.java` and `src/AdminPanel.java` to apply the shared control states and animated confirmations/messages while preserving their existing advisor/admin operations.

# Testing

### Validation Approach
- Compile all project sources with the existing JDK and no added dependencies: `javac -d out src\*.java`.
- Verify both startup entry paths configure text-AA properties before constructing a window, and inspect that every custom `paintComponent` applies the configured rendering hints.
- Exercise or inspect personal, advisor, and admin navigation; confirm page labels/role context, selected styling, tab order, minimum size, and resize behavior.
- Check timer completion/cancellation for rapid page changes, repeated hover changes, dialog dismissal, and progress-value updates; ensure UI work remains on Swing's event-dispatch thread.
- Validate that invalid transaction/month/budget/recommendation inputs show field-level or nearby plain-language errors; confirm deletes require consent; verify empty states and consistent date/currency formats.
- Confirm existing transaction, budget, recommendation, account, and category operations still call their current domain methods and leave data/persistence classes untouched.

# Delivery Steps

### ✓ Step 1: Establish the shared visual and accessibility foundation
The application has one consistent visual theme and accessible, visibly interactive Swing controls.
- Add `src/Theme.java` for the specified palette, font scale/fallback, rounded surfaces, component borders, and contrast-conscious semantic colors; keep `src/AppStyle.java` as a compatibility facade for existing panel helpers.
- Add/reuse themed button and input styling for normal, hover, pressed, focused, and disabled states, including hand cursor and minimum button height.
- Configure `awt.useSystemAAFontSettings=on` and `swing.aatext=true` before creating top-level windows from the startup paths in `src/LoginForm.java` and `src/ExpenseTrackerApp.java`.
- Centralize consistent currency and date display without changing stored values or finance calculations.

### ✓ Step 2: Add cancellable page and dialog animations
Page navigation and dialogs use subtle, non-blocking transitions driven by the approved shared Animator design.
- Add `src/Animator.java` with 16 ms Swing timer ticks, cubic ease-out interpolation, cancellation, and safe completion callbacks on the EDT.
- Add `src/AnimatedPageHost.java` to transition the existing `CardLayout` pages with the specified outgoing fade and incoming fade/12 px slide, cancelling the previous effect on quick navigation.
- Add `src/AnimatedDialog.java` and route existing form, confirmation, and message dialog presentation through it while preserving each current result/action contract.
- Add the required rendering hints to custom painting and verify repeated navigation/dialog close operations leave no active timers.

### ✓ Step 3: Integrate the shell and user-facing pages
Personal users see the requested clear page hierarchy, matching controls, feedback, and animated budget progress.
- Update `src/ExpenseTrackerApp.java` with the app/page/user/role/logout header, bold text-only role-appropriate navigation, teal current-page styling, animated page host, and 1000×640 minimum size.
- Refine `src/DashboardPanel.java`, `src/TransactionPanel.java`, `src/BudgetReportPanel.java`, and `src/RecommendationPanel.java` using the shared theme and stable resize layouts; retain existing records and domain calls.
- Animate budget progress toward its calculated value and preserve the existing transaction table/filter/editor/delete flow with focused validation and confirmation feedback.
- Keep Overview as the initial personal-user page and verify empty lists and date/currency output remain understandable.

### ✓ Step 4: Apply shared interaction conventions to advisor and admin workspaces
Advisor and admin workflows retain their role-specific scope and gain the same polished, accessible interaction behavior.
- Update `src/AdvisorPanel.java` with shared control styling, helpful empty/validation feedback, and animated dialogs while preserving client review and recommendation operations.
- Update `src/AdminPanel.java` with shared control styling and animated destructive confirmations/messages while preserving account/category management and self-delete safeguards.
- Check keyboard focus, disabled controls, destructive confirmation, and resize behavior in both role workspaces.
- Compile all Java sources and verify no domain/data-store behavior or external dependencies were introduced.

### ✓ Step 5: Fix input text visibility
Ensure text remains legible while entering or editing values in shared form controls.
- Trace input foreground, background, caret, and selection styling through `src/Theme.java` and `src/AppStyle.java`.
- Fix the shared input styling and verify affected forms retain readable text and compile.

### ✓ Step 6: Match the fintech reference login and overview
Bring the login and main overview closer to the supplied fintech reference while preserving database and event behavior.
- Add `src/UITheme.java` for the specified palette, typography, spacing, and rounded styling tokens, keeping current `Theme`/`AppStyle` callers compatible.
- Redesign `src/LoginForm.java` as a split-screen sign-in view with a brand panel, inline feedback, and a show/hide password control; retain sign-in and registration actions.
- Refine `src/ExpenseTrackerApp.java` and `src/DashboardPanel.java` with the logo/initial avatar header, responsive KPI cards, right-aligned amounts, row styling, and category empty state.
- Compile all Java sources and check that database, model, and existing action/controller code remains unchanged.

### ✓ Step 7: Format currency as Philippine pesos
Ensure all displayed monetary amounts use the Philippine peso currency and symbol.
- Update the shared currency formatter in `src/AppStyle.java` to use PHP regardless of the host computer's default locale.
- Verify all screens that use the shared formatter display Philippine pesos and compile successfully.