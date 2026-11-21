# Go to test

One key switches between a class and its test.

## Starting it

- <kbd>Ctrl</kbd>+<kbd>Alt</kbd>+<kbd>T</kbd>, or <kbd>Cmd</kbd>+<kbd>Option</kbd>+<kbd>T</kbd> on macOS.
- _Navigate > Go to Test_.
- _Go to Test_ in the Java editor's context menu.

The key can be changed under _Window > Preferences > General > Keys_.

## From a class to its test

- `Foo` opens `FooTest`, `FooTests` or `FooIT`.
- The test must be in the same package as the class.
- The search covers the class's project and every open project that depends on it.
  That covers `src/test/java` in Maven and Gradle, and a Tycho test fragment.
- With the caret in method `parse`, the test opens at the first test method whose name contains `parse`, such as `parsesEmptyInput`.
  Without such a method, the test opens at its class.
- With several tests, such as `FooTest` and `FooIT`, a list asks which one to open.

## From a test to its class

- `FooTest`, `FooTests` and `FooIT` open `Foo`.
- With the caret in a test method, the class opens at the longest method name that the test method's name contains.
  From `parsesEmptyInput`, that is `parse`.
- Code inside an anonymous or local class counts as code of the test method around it.

## When there is no test

Go to test asks whether to create the test.

_Yes_ opens JDT's _New JUnit Test Case_ wizard.
The wizard comes prefilled with the class under test.
When the project has a source folder marked as containing tests, the wizard picks it.

_Go to test_ asks only when JUnit 5 or later is on the classpath.
It looks at the class's project and at every project that depends on it.

## Settings

_Go to test_ has no settings on the preference page.
