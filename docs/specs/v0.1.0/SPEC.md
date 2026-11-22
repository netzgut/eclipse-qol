---
status: active
created: 2026-11-21
---

# eclipse-qol v0.1.0

eclipse-qol is an Eclipse plugin with small improvements to the Java editor.
v1 has five features, each one switched on or off on its own.
All of them read the shared JDT AST and parse nothing themselves.

The project follows `tapestry-tools`: Tycho pomless, Java 25, target platform 2026-09.
The bundle is `net.netzgut.eclipse.qol`, with `.tests`, `.feature` and `.repository` beside it.
It runs on Eclipse 2026-09 (4.41) or later, on Java 25.

## Goals

- Show where a long block started, at its closing brace.
- Run or debug a single test from the editor, without the context menu.
- Show the types in long call chains and behind `var`.
- Switch between a class and its test with one key.

## Non-goals

- Anything Eclipse already provides.
- Active scope highlighting of indent guides.
  That is a later version.
- Editors other than the JDT Java editor.

## Features

### 1. Closing brace hints

A closing `}` of a long block gets a grey label after it, naming the block.

| Block                          | Label                                              |
| ------------------------------ | -------------------------------------------------- |
| class, interface, enum, record | `class Foo`                                        |
| method, constructor            | `bar(String, int)`                                 |
| lambda                         | `-> in forEach(...)` with the enclosing call name  |
| anonymous class                | `new Runnable()`                                   |
| `if` without `else`            | `if (x == null)`                                   |
| `if` chain ending in `else`    | `if (x == null) ... else`                          |
| `for`, `while`, `do`           | `for (Item item : items)`                          |
| `switch`, arrow `case` block   | `switch (kind)`, `case FOO`                        |
| `try` chain                    | `try ... catch (IOException e)`, `try ... finally` |
| `synchronized`, initializer    | `synchronized (lock)`, `static {}`                 |

- A method label carries the name and the simple parameter types, never the return type.
  The types are erased: `parse(List, int[], String...)`.
- The label is separated from the `}` by a space.
- A hint appears when the block spans at least N physical lines.
  N is a setting, default 20.
  The count runs from the opening line to the closing line, blank lines and comments included.
- Each block kind can be switched off.
- A label longer than a set length is cut and ends in `...`.
  The default is 40 characters.
  The tooltip of a cut label shows it whole.
- The hint appears only when the `}` is followed by nothing but `)`, `;`, `,`, whitespace or a comment.
  A `}` followed by code, such as `} else {` or `}).map(x -> {`, gets no hint.
- An `if` chain and a `try` chain get one hint, at their last `}`.
  It names the head of the chain, and the length counts from the head.
  An `if` chain without a final `else` adds its last condition: `if (x == null) ... if (y > 0)`.
- When several blocks end on one line, the line's last `}` gets the hint.
- A click on the hint moves the caret to the opening line.

### 2. Run and Debug above tests

A line `Run | Debug` appears above each test method and above each test class.

```text
✗ Run | Debug   11 passed, 1 failed
public class ParserTest {

    ✓ Run | Debug
    @Test
    void parsesEmptyInput() {

    ✗ Run | Debug   failed: expected <3> but was <2>
    @Test
    void countsLines() {
```

- Test methods are those carrying `@Test`, `@ParameterizedTest`, `@RepeatedTest`, `@TestFactory` or `@TestTemplate` of JUnit 5 and later.
  JUnit 4 is not supported.
- A composed annotation counts as its test annotation, as in JUnit, at any depth.
  An example is `@IntegrationTest` carrying `@Test`.
- A test class is a class with at least one test method. A `@Nested` class gets its own line.
- An abstract class gets no line, because it cannot be launched.
- `Run` and `Debug` launch through JDT's own JUnit launch shortcut.
  The launch configuration is the same one the context menu would create.
- When EclEmma is installed, a third action `Coverage` launches in its coverage mode.
  Without EclEmma the action is absent, and the plugin has no hard dependency on it.

Results:

- After a run, a method's line starts with its last result: `✓` passed, `✗` failed, `○` skipped.
- A failed method shows the first line of its failure message, cut at the label length.
- A method with several invocations, such as a parameterized test, shows the worst result.
  Its line adds the counts, as a class line does.
- A class line shows the worst result of its methods and the counts by outcome.
- When a method's source changes after its run, its symbol turns into `◌` (stale).
  The comparison ignores whitespace.
  Changes outside the method do not count.
- A new run replaces the results of the tests it ran.
- Results are kept per project, so two projects with the same test class keep them apart.
- Results are kept for the running Eclipse session only.

### 3. Type hints in call chains

A call chain spread over several lines gets the result type at the end of each line.

```java
List<String> names = people.stream()      // Stream<Person>
        .filter(Person::isActive)         // Stream<Person>
        .map(Person::name)                // Stream<String>
        .toList();
```

- A chain gets hints when it spans at least N lines.
  N is a setting, default 3.
- A chain gets no hints when all its lines have the same type.
- The last line of the chain gets no hint when the chain is assigned to a declared type.
- A line that also closes a long block shows the brace hint first, then the type.
- A click on a type hint opens the type.

Type labels, for this feature and the next:

- Types are shown by simple name with their type arguments.
- A label longer than 40 characters collapses its innermost type arguments to `…`.
- The full qualified type appears on hover, if the code mining API offers hover.

### 4. Type hints after `var`

A local variable declared with `var` gets its inferred type after the name.

```java
var people = loadPeople();    // shown as: var people: List<Person> = loadPeople();
```

- This covers local variables, `for` loop variables and resources in `try`.
- A variable gets no hint when its type is visible on the line.
  That is the case after a constructor call, a cast, or a literal.
  A setting turns this off, so every `var` gets a hint.
  It is on by default.
- An anonymous or intersection type is shown as JDT's label for it.

### 5. Go to test

One command switches between a class and its test.

- From `Foo`, it opens `FooTest`. From `FooTest`, it opens `Foo`.
- The suffixes `Test`, `Tests` and `IT` are tried in that order.
- The test is searched in the same package, first in the project itself.
  Then it is searched in every workspace project that has this project on its classpath.
  That covers `src/test/java` in Maven and Gradle and a Tycho test fragment.
- When there are several matches, a selection dialog lists them.
- With the caret in method `parse`, the test opens at the first method whose name contains `parse`.
  The match ignores case. A `@Nested` class named after the method counts too.
  Without a match, the test opens at its class.
- The way back works the same: from `parsesEmptyInput` to the longest method name it contains.
- When no test exists, the command offers to open JDT's "New JUnit Test Case" wizard.
  The wizard opens prefilled with the class under test and a test source folder.
  It is offered only when JUnit 5 or later is on the classpath of the project or of a project depending on it.
  Without JUnit, the command says that no test was found.
- The command is in the editor's context menu, under "Navigate" and on `Ctrl+Alt+T`.

## Settings

All settings sit on one preference page, Java > Editor > Quality of Life.
They are global. There are no project-specific settings.

| Setting                                              | Default |
| ---------------------------------------------------- | ------- |
| Closing brace hints on                               | on      |
| Minimum block length in lines                        | 20      |
| Block kinds with hints                               | all     |
| Maximum label length                                 | 40      |
| Run and Debug above tests on                         | on      |
| Show last test result                                | on      |
| Chain type hints on                                  | on      |
| Minimum chain length in lines                        | 3       |
| `var` type hints on                                  | on      |
| Hide `var` hint when the type is visible on the line | on      |

## Performance

- Hints are computed in the background from the AST that JDT already holds.
- No feature triggers a reconcile or a parse of its own.
- A file of 5,000 lines shows its hints without a noticeable delay in typing.

## Acceptance criteria

- Every feature works in a Maven project and in a Gradle project.
- Every feature can be switched off, and then shows nothing and computes nothing.
- The hints coexist with JDT's own code minings, such as parameter names and references.
- Folding a region hides the hints inside it.
- The logic that decides what a hint says has unit tests that need no UI.

## Postfix completion

Postfix completion is out of scope, because JDT ships it.
It does not work in the user's Eclipse, probably for a local reason.
The three usual causes were checked and did not fix it.

A postfix feature of our own stays a fallback idea, not a plan.
It becomes one only if JDT's postfix completion cannot be made to work in Eclipse itself.
v1 ships no extra postfix templates either.

## Code mining infrastructure

Features 1 to 4 are code minings, registered on the platform extension point
`org.eclipse.ui.workbench.texteditor.codeMiningProviders`.
A spike against Eclipse 4.41 confirmed this works in JDT's Java editor:

- The editor calls a provider registered there, with an `enabledWhen` on the Java content type.
- The provider gets the shared AST through `SharedASTProviderCore`, without parsing.
- All three mining kinds render: a header line, a label at the line end, and an inline label.
- JDT's switch "Enable code minings" gates every provider, ours included.
  It sits under Java > Editor > Code Minings and is on by default.
  When it is off, the editor never calls our provider.
  Switching it on makes the open editors call the provider at once.
- A superseded request throws `CancellationException` from the AST wait.
  The editor requests again, so the provider ends that request with an empty result.

The preference page states that JDT's switch must be on, and links to JDT's page.

## Release

eclipse-qol is released like `tapestry-tools`.

- The repository is `netzgut/eclipse-qol` on GitHub, under the Apache License 2.0.
- CI builds and runs the headless tests on GitHub Actions.
- The p2 update site is signed and published on `gh-pages`.

## Decisions

- "Go to test" is on `Ctrl+Alt+T`.
- Run and Debug support JUnit 5 and later only.
