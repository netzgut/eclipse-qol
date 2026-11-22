# Eclipse QoL

An Eclipse plugin with small improvements to the JDT Java editor.
See `README.md` for the user-facing feature list, and `docs/specs/` for the work in progress.

## Scope

It improves the Java editor only, and only where Eclipse has no equivalent.
A feature Eclipse already ships, such as sticky scroll or postfix completion, is out of scope.

Hints are code minings, from one provider on `org.eclipse.ui.workbench.texteditor.codeMiningProviders`.
JDT's "Enable code minings" switch (Java > Editor > Code Minings) gates every provider, ours included.
When it is off, the editor never asks us.

Two code mining facts that are easy to get wrong:

- jface tracks the mouse only over minings with a click action.
  A tooltip without a `Click` never shows.
- The editor's progress monitor throws `CancellationException` from `isCanceled()`.
  Passed into JDT's AST creation, JDT logs it as an error, so the provider waits for the AST without it.

## Layout

- `net.netzgut.eclipse.qol`: the plugin, extensions in `plugin.xml`
  - `internal/core`: what a hint says and where it goes, from the AST to plain records.
    No SWT and no workbench, so it is tested directly.
  - `internal/ui`: the code mining provider, the minings, handlers, preference page
- `net.netzgut.eclipse.qol.tests`: JUnit tests, a fragment of the plugin (same packages, access to package-private code)
- `net.netzgut.eclipse.qol.feature`: the installable feature
- `net.netzgut.eclipse.qol.repository`: the p2 update site (`category.xml`)
- `target-platform/qol.target`: the pinned Eclipse release, plus JSpecify from Maven Central
- `docs`: the user documentation, `README.md` as its index, a page per feature under `features/`, `installation.md` and `settings.md`.
- `docs/images`: the screenshots for the README and the feature pages, and the netzgut logo. `netzgut-logo.svg` is the source; the two PNGs are its light and dark variants for the README, and the landing page `site/index.html` inlines the SVG with its colours in CSS. A new logo updates all three and the landing page.
  `just screenshots` retakes the screenshots from the sample code in `ReadmeScreenshotsTest`, which runs only with `QOL_SCREENSHOTS=true`.

## Build and test

Tycho, pomless (`.mvn/extensions.xml`): bundles, the feature and the repository have no `pom.xml` except the repository's, which carries the signing.
Java 25 and Maven 3.9+.

```sh
mvn clean verify                                     # or: just build
mvn verify -Dtest=StringsTest                        # one class
```

Tests run in a headless workbench; CI uses `xvfb-run`.
The update site ends up in `net.netzgut.eclipse.qol.repository/target/repository`.

For agents: run builds in a copy of the tree (rsync without `target`, `bin` and `.polyglot.*`, with `.git`) rather than in place.
Maven in a folder an Eclipse workspace has open leaves Eclipse with stale state.
The copy needs `.git`, because the version qualifier comes from the last commit.

## Nullness

Every class is `@NullMarked` (JSpecify), and JDT's null analysis checks it, in Eclipse and in the build.
The settings are in each bundle's `.settings/org.eclipse.jdt.core.prefs`.

- `nullUncheckedConversion` is `ignore`.
  The Eclipse API carries no nullness annotations, and that warning would fire on almost every call.
- Values that Eclipse API can return as null are checked where they are received, such as `getAdapter`, `findType`, `resolveBinding` and `getActivePage`.
- Nullness problems are warnings and never fail the build.
  That needs `showWarnings` on the Tycho compiler, see `pom.xml`.
- The plugin imports `org.jspecify.annotations` with `resolution:=optional`, so it runs without the bundle.
- A method overriding Eclipse API carries `@SuppressWarnings("null") // Eclipse API is unannotated` and stays a thin bridge into a private method.
  Otherwise ecj warns "Illegal redefinition of parameter ..., inherited method does not constrain this parameter".
  That problem shares `nullSpecViolation` with real violations, so no setting removes it alone, and ecj ignores `@NullUnmarked`.

## Code style

- No ternary operators; use if/else.
- No method calls nested as method arguments; extract them into local variables with descriptive names, even if it costs a few lines.
  Prefer plain loops over stream chains when a condition needs a name.
- Documentation comments are Markdown Javadoc (`///`, JEP 467) with backticks and `[Type#member]` links, not `/** */`.
- String helpers live in `core/Strings`; reuse them instead of adding local variants.
- Match the surrounding code's naming and comment density.

## Tests

- Each test method has `// ARRANGE`, `// ACT` and `// ASSERT` sections.
  They may be combined (`// ACT & ASSERT`) or left out when a step doesn't exist.
  Put the result of the call under test in a named variable in ACT.
- Use `@ParameterizedTest` with `@CsvSource(delimiter = '|', textBlock = """ ... """)` and a `#` header row for table-like cases.
- Strings spanning several lines are text blocks.

## Commits and releases

- Conventional commit prefixes (`feat:`, `fix:`, `ci:`, `chore:`, ...).
- Only commit when asked; never push without asking.
- The `.project` files are tracked on purpose, so importing needs no extra steps.
  Don't commit the m2e nature or filters Eclipse adds to them.
- Releases are made locally with `just release <version>`, as in `tapestry-tools`.
  Afterwards `just set-version <next>-SNAPSHOT`.
- Requirements, install steps and the signing key fingerprint appear in `README.md`, `docs/installation.md` and `net.netzgut.eclipse.qol.repository/site/index.html`; keep them in sync.
- A change to a feature's behaviour or settings updates its page under `docs/features/` and `docs/settings.md`.
