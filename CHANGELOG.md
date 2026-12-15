# Changelog

All notable changes to Talex are documented here. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and versioning follows
[Semantic Versioning](https://semver.org/).

## [Unreleased]

### Added

- A slide-to-confirm danger zone: three rows the user drags, an arrow that becomes a check, and a `Delete all data` button that unlocks only when all three are complete (ADR-0053).

### Changed

- The quick-add fan tiles use a constant 6 dp gap between neighbours and from the dock, with clean rounded corners for 2–5 sectors; labels measure their width at the label's own radius so five sectors and long translations stay inside the slice (ADR-0055).
- The plus follows the finger with a spring while the fan opens and closes, detaching with a dedicated haptic, instead of playing a fixed animation (ADR-0055).
- The transaction form no longer locks the dock: slots, the fan and the FAB stay active there like on every other screen, and only the section highlight makes room for the focused plus (ADR-0056).
- The quick-add fan is redrawn as rounded glass tiles with a type-coloured rim, an icon badge and a bold label; the ring spans the standard content width and adapts to the screen and the sector count (ADR-0054).
- The plus lifts out of the dock to the fan's centre while the ring is open and returns with the same M3 spatial spring; the dock itself stays in place.
- On the transaction form the dock highlights no section and focuses the plus instead (ADR-0054).
- Backup and restore is rebuilt as tonal cards: a lock badge and two wide actions for the snapshot, dataset icons and tonal action buttons for the CSV list, and an error-tinted danger card.
- The CSV list merges Settings and Preferences into one `Settings and preferences` item and one `scope,key,type,value` file (ADR-0052).

### Fixed

- A glide that starts on the FAB, slides onto the dock and then back onto the FAB re-enters the speed-dial (and keeps it when rising over the FAB) instead of pulling the fan.
- A glide started on the FAB that slides onto the dock slots and then rises out of the dock opens the fan instead of re-entering the speed-dial; the plus glyph now gives the same spring bounce as the dock slot icons when pressed or glided over.
- Every snackbar host now shares the same bottom offset (navigation bar inset plus the dock gap, following the dock when it hides), so plain messages no longer slide under the dock.
- Income and Expense icons are swapped everywhere: Income now shows the down-left arrow (SouthWest) and Expense the up-right arrow (NorthEast).
- A glide that starts on the FAB can now slide onto the plus and up to open the fan (the plus column takes over from the speed-dial), and the FAB speed-dial label no longer shows the active destination's name while the fan is open.
- A gesture that starts on the plus never opens the FAB speed-dial any more, even on a screen opened from the FAB where the labeled FAB is wider; the fan opens as usual and closes any open speed-dial.
- Fan tile borders are drawn as one uniform round-joined stroke without near-duplicate path points, so the rim no longer thickens at the corners.
- The plus icon now simply shrinks away and a constant-thickness ring (a little over two fifths of the button, stroke width matching the other icons) grows in its place; fan tiles fade in at a fixed speed with a stagger, and a hovered tile still shows at once.
- The FAB speed-dial appears faster while the fan reveal is a touch calmer; dock slot icons bounce as soon as the finger swipes onto a slot (and on a tab change) instead of waiting for the selection; a hovered fan tile or menu item shows at once if its staggered reveal has not reached it yet, and the plus-icon morph ends in a ring (a circle with a button-coloured hole) about two fifths of the button across.
- The plus follows the finger 1:1 with a small physical hill near the dock rim and turns into a dot icon as the fan opens.
- The FAB speed-dial items enter and leave one by one with M3 springs instead of as one block.
- Fan tiles have separate outer and inner corner radii so narrow slices end in a clean arc, and hovering brightens the icon badge disc instead of the glyph.
- The dock swipe preview shows on the transaction form again, and the plus no longer rises when the finger moves up the FAB menu.
- The open FAB is a true circle instead of a rounded square.
- Switching the active dock slot makes the icons bounce in size on an M3 spring and settle back to normal instead of keeping the selected icon enlarged, and an active fan tile lights its rim and icon in a brighter shade of its type colour.
- The plus keeps one spring-driven size across hover, the entry form, the lift and the fan instead of shrinking when the fan opens.
- The dock's tap, hold, slot, fan and speed-dial decisions move into one pure `DockGestureMachine` (ADR-0050); the composer layer only resolves geometry and applies its effects.
- A horizontal tab swipe that stays inside the dock row no longer opens the quick-add fan: the finger has to leave the row upward, and dropping it back into the row closes the fan and selects the slot under it.
- Releasing a fan slice plays `Confirm`, the inner dead zone keeps the tap default and releasing outside the ring cancels with `Fall`; opening the fan plays the rising cascade.
- Pulling the finger back down out of the fan resumes the slot swipe with the highlight following the finger instead of doing nothing.
- The plus stays enlarged and focused while the fan is open, the dock highlights no other section, and dropping the fan back onto the plus keeps the sideways tab swipe alive.
- The FAB no longer runs a second tap detector beside the dock gesture, so a plain long-press peeks the speed-dial and closes on release without the parent handler fighting it.
- `+` exposes one TalkBack custom action per configured fan sector.

## [0.9.1] - 2026-12-11

### Added

- A shared icon set with nine groups, assignable to categories, accounts and labels when creating and editing them.
- A filter row on Transactions with time, type, category and account sheets, and sort choices open as bottom sheets on every list.
- CSV export and import for labels, app settings and plaintext preferences.
- The quick-add fan size is adjustable in Settings, Navigation, Quick-add fan.

### Changed

- Tags are renamed to labels across the interface, the code and the database (schema v7), and the CSV column follows.
- Transfers are edited in the shared entry form; the separate transfer screen and the quick-add sheet are gone.
- The plus button joins the dock's unified gesture: tap opens a new entry, hold arms the dock drag and the swipe-up hint, a horizontal drag switches tabs, and an upward swipe opens the fan; releasing back at the plus closes it.
- The demo profile covers a full year and its opening balances are dated a year back, so the net-worth charts no longer spike.
- The dock keeps the section highlighted on its child screens, and Overview blocks share one card style.
- The delete-all-data confirmation moved to the bottom of Backup and restore as three large tonal rows.

### Fixed

- Overview blocks can be reordered again: the editor sheet no longer steals the drag, the list has a bounded height, and the order persists on every move.
- Horizontal dock swipes and the FAB hold-and-slide work again; the plus no longer swallows the dock gesture.
- The quick-add fan sits fully above the dock instead of half behind the pill, is drawn as frosted slices in the dock's material, and only its icons and outer rim carry the type colour.
- A hold that slides from a dock slot onto the plus arms the same swipe-up hint, so the fan opens from either entry point; pulling the finger back down closes it and returns to the slot slide or the plus.
- The fan size setting now changes the ring; the radius was not passed to the overlay before.
- The delete-all-data section is always visible at the bottom of Backup and restore.
- One sort button now opens a single sheet with sorting and every filter; the separate filter row is gone.
- Screen transitions and dock label changes are shorter and no longer bounce.

## [0.9.0] - 2026-12-11

### Added

- German translation: every string and plural is localized, and the language picker lists German next to English and Ukrainian.
- Full-fidelity CSV datasets: accounts, categories, transactions, budgets, goals and goal contributions each export and import from the Backup and restore screen, with idempotent upserts by id, atomic writes and an import report listing skipped rows (ADR-0047, supersedes ADR-0027).
- Overview blocks for investments, budgets, goals, assets and liabilities, subscriptions and a compact insights summary; they ship hidden so the default dashboard keeps its five-block hierarchy.
- Quick-add fan: hold the plus button and swipe up to open a half-ring of transaction types, then release on a sector to open that form directly. Two to five sectors (Transfer, Expense, Income, Refund by default) are ordered by drag in Settings, Navigation, Quick-add fan.
- Assignable category icons from a curated set, stored in the new nullable `categories.icon` column (schema v6); the transaction list and category rows render the chosen glyph.
- Customizable Overview: a pencil action opens a sheet where the blocks are reordered by drag, shown or hidden with a switch and reset to the shipped order; the layout lives in plaintext preferences.
- Screen transitions with predictive back on Android 13+: top-level destinations fade through, hierarchy pushes fade while sliding, and reduced motion keeps only short fades.
- A shared sort control on transactions, accounts, categories, goals, budgets and recurring rules, remembered per screen.
- Delete all data in Settings, Security and Privacy: a danger zone that requires three explicit switches and wipes the database, its metadata and the in-memory key before returning to setup.
- The demo profile now has a second currency (a USD travel card), a cross-currency transfer and three active subscriptions.

### Changed

- The quick-add fan is one opaque, tinted half-ring on a modal scrim that stops at the dock; labels and icons are drawn in the same layer as the sectors and the ring is positioned from the measured plus centre.
- The entry route accepts `SPLIT` and `REFUND`, so the fan can open either form directly.
- The Backup and restore screen groups the CSV actions into one dataset list with export and import per row.
- The remaining Ukrainian strings for appearance, navigation and the new Phase 9 keys are filled in, so both translations are complete.
- The demo profile's history spans four months with budgets, two goals, an apartment valuation history and recurring subscriptions.

### Fixed

- Holding the plus button opens the quick-add sheet again: the gesture no longer arms the long press with a coroutine timeout inside the pointer scope.
- A cancelled gesture, a system back or a window change can no longer leave the fan or its hint stuck open.

## [0.8.3] - 2026-12-08

### Added

- Account type is chosen in the same draggable bottom sheet as categories, both when creating and when editing an account.
- The account screen has a balance hero card, a day-grouped history with daily totals and a single action capsule.

### Changed

- The blur strength and opacity sliders open as soon as Frosted blur is on.
- The account history matches the Transactions screen and opens the same entry and transfer editors; assets show their valuation history in the same rows.
- Transfer and Refund swapped places in the entry-type bar, so Transfer sits fourth.
- The three-dot form action is a plain icon button until it is opened, then a tonal capsule.
- The calculator opens above an amount dialog without closing it or dimming the screen.
- Changing a setting on Appearance or Navigation brings the dock back if a scroll had hidden it.

### Fixed

- Appearance no longer shows the Frosted blur switch twice.
- The account history no longer leaves an extra gap between days.
- Opening a transaction for editing no longer opens the calculator by itself.
- Opening and adjustment rows no longer repeat their label twice.

## [0.8.2] - 2026-12-08

### Added

- Blur options in Appearance: the Frosted blur row now has a chevron that expands Strength and Opacity sliders, applied to the dock, top bars, calculator and speed-dial.
- The dock's add button turns into a confirmation check as soon as an entry form has an amount and a category, and saves it in one tap.
- The transaction form's top-bar actions collapse into one three-dot capsule and fold back after five seconds.

### Changed

- The calculator is frosted again like the dock: it now renders inside the app window instead of its own plain window.
- The deletion snackbar sits a little higher with a clear gap above the dock and follows the dock down and back up as it hides on scroll.
- Transfer is back in the entry-type bar next to Expense, Income, Split and Refund, including while editing.

### Fixed

- Flinging the calculator up into the expanded layout and back no longer twitches: the release velocity now pushes in the drag direction and the key size cannot overshoot.

## [0.8.1] - 2026-12-08

### Added

- Undo after deleting a transaction, a transfer, an account, a category, a tag, a goal or a recurring rule: the snackbar sits above the dock and stays until it disappears or you tap Undo.
- Every category in the transaction list shows its colour as a tinted icon tile, so the list matches the analytics.
- The category breakdown legend and share bars carry each category's colour next to the donut.

### Changed

- The snackbar timer bar is thinner and subtler.
- Language names follow the app language: an English build shows English and Ukrainian, a Ukrainian build shows Англійська and Українська.
- The Insights settings screen is titled Insights, and its Ukrainian name is Інсайти.

### Fixed

- The calculator has a real frosted background blur on Android 12 and later instead of a flat tonal panel.

## [0.8.0] - 2026-12-03

### Added

- A dedicated Insights screen with four sections: alerts, advice, motivation and forecasts, reachable from the dock or the FAB menu.
- Motivation for completed and in-progress goals, budget and savings streaks, current-month budget headroom and net-worth growth.
- Forecasts for goal completion pace, month-end budget projection and recurring payments due in the next seven days.
- A Never re-lock timeout that keeps the session in memory until a manual lock or a process restart.
- A three-zone navigation editor with Dock, FAB menu and Hidden, drag reordering and cross-zone moves; Settings cannot be hidden.
- A tag creator on the Tags screen and tag autosuggest in the entry form.
- A circular (donut) breakdown in analytics.
- A quick-entry chooser on a long-press of the centre add button.
- Four more seed colours and a Dynamic swatch that leads the colour row on supported devices.
- A language bottom sheet and a richer About screen with license, source and developer links.
- Compact, Cozy and Comfy density options that scale paddings across the app.
- A colour for every category, shown as a square and reused in the analytics donut and the transaction category picker.
- A searchable parent picker and a square colour palette in the category editor.
- Undo when you remove a budget.

### Changed

- A seed colour now tints the whole palette, including backgrounds and neutral surfaces.
- Alerts and advice moved off the Overview; the Overview is now a pure capital dashboard.
- Categories show nested children with an indent instead of a dash prefix.
- The navigation editor reorders screens by dragging between Dock, FAB and Hidden, and the Dock always keeps three entries.
- The account, rate, recurring, asset, goal, tag, category and budget dialogs use the tonal fields and pickers.
- The Transactions search is a capsule that opens from the Overview search.
- The snackbar sits above the dock at the dialog width and shows a timer bar on its bottom edge.
- The demo profile spans four months, includes a completed goal and a property valuation history.
- Insights settings gain motivation and forecast switches.

### Fixed

- Dragging a screen into Hidden works and no longer jumps.
- The calculator opens above add and edit dialogs and no longer dims the screen.
- Long-pressing the FAB and releasing without a choice closes the menu.

## [0.7.3] - 2026-12-02

### Added

- An "Allow screenshots" switch in Security, off by default, so the app stays private unless you opt out.

### Fixed

- The dock tabs switch screens again; the Overview tab no longer stopped responding after you left it.

## [0.7.2] - 2026-12-02

### Added

- Swipe left or right across the entry form to switch between expense, income, split, refund and transfer.
- A date stepper with previous and next arrows beside the date.
- The currency badge is tinted by type: red for spending, green for income, violet for transfer and amber for a refund.

### Changed

- The calculator keeps the add button centred, opens by morphing out of the dock and follows the finger 1:1 while resizing.
- The calculator panel is frosted like the dock, without dimming the screen, and the value is written as soon as you confirm.
- The calculator keys use the app font, a bolder weight and a backspace icon.
- The entry form uses one tonal style for every field, with a thinner label, a multiline description and tags under the add-tag field.
- Split is a separate operation type, and notes are merged into the description.
- The bottom save button is gone; saving stays in the top bar.
- The overflow button opens and closes with a medium haptic, and switching tabs uses a soft one.
- Tapping an open dock tab no longer replays its screen animation.

### Fixed

- Dragging the calculator no longer stutters or slows down near the compact size.
- Erasing in the calculator no longer cross-fades the whole expression.
- The dock can be dragged both ways between a tab and the overflow button, and the highlight disappears when the finger leaves the pill.
- Passing over the add button no longer opens the overflow menu.
- The overflow menu closes on a route change, the calculator opening or the dock hiding.

## [0.7.1] - 2026-12-02

### Changed

- The calculator now rises from the dock as a smooth bottom sheet, with the add button turning into its drag handle.
- The floating dock keeps the add button centred while the active label and the overflow button share the width.
- Tab icons are larger and shrink while pressed, the active tab label is larger, and the overflow button uses a three-line menu icon.

### Fixed

- Haptic feedback now works on devices that do not support composition primitives.
- A tab label switches to the light colour as its highlight leaves, so it no longer fades out as dark text over the frosted pill.
- Holding the overflow button now selects the item under the finger instead of the one above it.
- The overflow menu opens on a simple long-press, and the finger can move from a tab to a menu item and back without lifting.
- The dock no longer hides on a swipe when the screen has nothing to scroll.

## [0.7.0] - 2026-12-01

### Added

- A new Material 3 Expressive design with six color palettes, a pure black theme, frosted blur and four font choices.
- A floating bottom dock with a centred add button, configurable screens and an overflow menu that opens by tap or hold-and-slide.
- A redesigned capital dashboard with an interactive net-worth trend, works/idle/lost tiles and a role and risk breakdown.
- A faster entry form with a large amount card, bottom-sheet pickers and a spring-driven calculator.
- A redesigned welcome wizard and unlock screen with step progress, haptic feedback and a rejection shake.
- Transactions grouped by day with a daily total and clear type icons.
- Accounts grouped by type, with a large balance header and quick actions on the account screen.
- Budgets, goals, reports and recurring payments now share the same segmented layout and animated progress bars.
- Screen readers announce masked amounts and chart summaries, and the dock works without drag gestures.

### Changed

- The dock shows a full label only for the active screen and wraps long words.
- The calculator settles with springs and shakes on invalid input.
- Large amounts shrink to fit instead of being cut off at large font sizes.

### Fixed

- The dock no longer leaves a background plate when it hides, and the overflow menu stays on screen.
- The floating add button now matches the dock height.

## [0.6.2] - 2026-11-26

### Added

- A calculator for every amount field: digits, + − × ÷, parentheses, percent, equals, clear, backspace and a movable cursor.
- Drag the calculator handle to switch between the compact and large key layouts, with a quick flick and a matching close animation.
- A Refund type in the transaction form with a picker for the original expense, the amount and the destination account.

### Changed

- The center + opens the expense form directly, and the type selector switches between expense, income, split, refund and transfer.
- A transfer is entered and saved in the same form instead of a separate screen.
- Search on the transactions screen moved to a top-bar button.
- Amount fields open the calculator instead of the system keyboard.

### Fixed

- The transaction form now has a save action in the top bar, so saving no longer requires scrolling to the bottom.

## [0.6.1] - 2026-11-26

### Added

- Edit any transaction from the list and save it in place with full revalidation.
- Create a refund from an expense; the refund returns the money and reduces the original spending.
- Open category reports from the More menu: a ranking by expense or income and a per-month drill-down.
- See a subscriptions overview with the active count and monthly expense and income totals.
- Settings is grouped into General, Finance and About.

### Changed

- The More menu now includes category reports.

## [0.6.0] - 2026-11-26

### Added

- Assign each asset a capital role (income, neutral or drain) and a risk tier (low, medium or high); the overview adds a capital-by-role breakdown, a capital-by-risk breakdown and the medium-and-high share.
- Get local alerts for a negative cash-flow streak, a falling net worth, an over-budget month, risky allocation and idle cash.
- Read short advice about a rising category, an unbudgeted top category and a change in the savings rate.
- Adjust every insight threshold and switch each signal off in the Insights settings.
- Search transactions across the whole history by description, payee or notes.
- Type a small expression such as 20,10-12= in the amount field and get the result before saving.
- Fetch rates from a fallback provider, so UAH and other currencies missing from ECB data work.
- Choose the number of decimal places for rates.
- Turn sync on or off for each currency; a disabled pair stays manual-only.
- See a one-time note about where rates come from and what data is sent.
- Fetch a single pair's rate from the add-rate form with a button next to the currency.
- Schedule rate refresh on launch, weekly, monthly or a custom number of days.

### Changed

- The demo profile is marked in Settings only; the permanent banner left the main screens.
- Schema v5 adds the capital role, risk and reference cash flow to accounts, and a refund link to entries.

## [0.5.0] - 2026-11-24

### Added

- Start with a demo profile from the first-run screen: example accounts, entries,
  budgets, a goal, a property and a loan are created without a passphrase, so the
  app is browsable immediately.
- Convert the demo into a real profile by setting a master passphrase, or delete
  its data from Settings; the demo is marked with a banner and kept across
  restarts.
- The onboarding wizard now covers the master passphrase, base currency, the
  first account and the default categories.
- Change the master passphrase in Settings: the database is re-encrypted with the
  new key and the app locks so the new passphrase is proven.
- Choose when the app re-locks: immediately, 30 seconds, 1, 5 or 15 minutes.
- Turn biometric unlock on or off; disabling it clears the wrapped key.
- Hide every amount on screen from Settings or with the eye button on the
  overview.
- Choose the app language in Settings: follow the system, English or Ukrainian.
- Manage exchange rates on a dedicated screen: see the pairs in use, add or
  override a dated rate, review history and delete a point.
- Update rates explicitly from frankfurter.app with one tap; the app makes no
  network call on its own.
- Change the base currency from Settings with a preview; open budget limits are
  converted using stored rates and closed history stays unchanged.
- Pick any ISO 4217 currency in the currency selectors, with the six common ones
  first and a search field.
- Choose the three screens on the bottom bar; the center add button and More stay
  fixed, and the choice survives a restart.
- Map CSV columns interactively when a file uses different headers, then import
  it as usual.
- Manage tags on a dedicated screen: rename a tag everywhere or delete it
  without touching the transactions.

### Changed

- The re-lock timeout is configurable instead of fixed at one minute.

### Fixed

- Asset accounts no longer appear in the account pickers for transactions, transfers and recurring rules, so they cannot be selected where they are not supported.

## [0.4.0] - 2026-11-12

### Added

- Analytics screen with income and expenses over time, cash flow, spending by
  category with subcategory roll-up and the net-worth trend, all in the base
  currency.
- A shared period selector (month, year, custom range) used by analytics and
  budgets; the budget screen now navigates across months.
- Export transactions and categories to CSV, with header detection, a preview and
  an import report that lists skipped rows with a reason.
- Import transactions from CSV atomically: splits expand one row per line,
  transfers export as a linked pair, and duplicate imports are skipped.
- Export one encrypted `.talex` backup file holding the database and its KDF
  sidecar, and restore it by entering the backup passphrase.

### Changed

- Budget editing is limited to the current month; past months stay read-only so
  history is not rewritten.

## [0.3.0] - 2026-11-12

### Added

- Set a monthly limit for an expense category and see spent, remaining, the
  percentage and an over-budget flag; changing a limit does not rewrite past
  months and a missing exchange rate is shown as incomplete.
- Create savings goals with a target amount, an optional date and a contribution
  log; negative contributions are withdrawals.
- Add valuation-based asset accounts (property, vehicle, other asset) with manual
  dated valuations; the balance is the latest valuation.
- See net worth, and see assets joined to works while liabilities reduce net worth
  only.
- Mark an expense category as unnecessary so its spending counts as lost money
  next to subscriptions.
- Account detail shows valuation history for asset accounts.

### Changed

- The capital trend now shows net worth, including assets and liabilities, instead
  of cash only.
- The lost metric now combines subscriptions and spending in unnecessary
  categories.
- The works metric includes valuation-based assets.

### Fixed

- Switching an account between entry-based and valuation-based types is rejected,
  so entries and valuations cannot be orphaned.

## [0.2.0] - 2026-11-11

### Added

- Edit, archive and delete accounts, and open an account detail screen with its
  transactions.
- Seed, create, rename and archive income and expense categories with one level
  of subcategories.
- Record income and expenses with an account, category, date, description, payee,
  notes and tags.
- Record transfers between accounts, including cross-currency transfers with an
  editable rate and a local rate table.
- Split an income or expense across several categories of one top-level category.
- Create recurring rules; due entries are generated on unlock, dated on the
  schedule, and pausing does not backfill.
- See works, idle and lost money, monthly income and expenses, a savings rate, a
  30-day cash trend and top spending categories.
- Sort and filter transactions; a category that is in use links to its filtered
  transaction list.
- Adjust an account balance; the difference is stored as an adjustment entry.
- The center add button offers expense, income and transfer.

### Changed

- Descriptions are optional.
- A split total is computed from its lines instead of being typed.
- Accounts can be deleted with confirmation; linked transfer sides are removed.
- Databases from 0.1.0 are migrated automatically.

### Fixed

- The Transactions tab opens the list instead of the last transaction form.
- Validation errors show the correct message instead of "Something went wrong".
- The archived-accounts toggle only appears when there is an archived account.

## [0.1.0] - 2026-11-10

### Added

- Android app skeleton with Material 3, dynamic color and a bottom bar with a
  center quick-add and a trailing menu.
- First-run wizard for the master passphrase and base currency, plus passphrase
  and biometric unlock.
- Encrypted local database with Room over SQLCipher; the key is derived from the
  master passphrase with Argon2id.
- Account list and account creation with an opening balance, stored as a system
  entry.
- Automatic re-lock after one minute in the background and on every cold start.
- Screenshots and the recents preview are blocked, and the app requests no
  network permission.
- English base and Ukrainian translation for the first-run and account screens.
- Documentation foundation: product plan, architecture, database, security,
  ledger, roadmap, decision log and ADRs 0001-0020.

### Fixed

- Biometric unlock saves the wrapped database key on the first passphrase
  unlock, so the biometric button appears on later launches.
