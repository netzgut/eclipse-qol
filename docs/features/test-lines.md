# Run | Debug | Coverage above tests

A line above each JUnit 5+ test method and test class runs it with one click.
After a run, the line shows the result.

![Run and Debug above JUnit tests, with results](../images/test-lenses.png)

## Which tests get a line

- Test methods carry `@Test`, `@ParameterizedTest`, `@RepeatedTest`, `@TestFactory` or `@TestTemplate`.
- An annotation of your own counts when it carries one of these, as in JUnit.
  An example is `@IntegrationTest` carrying `@Test`.
- A test class is a class with at least one test method.
- A `@Nested` class gets its own line.
- An abstract class gets no line, because it cannot be launched.

## The actions

- _Run_ runs the test, as _Run As > JUnit Test_ in the context menu does.
- _Debug_ runs it in the debugger.
- _Coverage_ runs it with coverage.
  It appears only when [EclEmma](https://www.eclemma.org/) is installed.

Each action reuses the launch configuration the context menu would use, or creates one.

## Results

Every finished JUnit run updates the lines, also a run started from the context menu.

| Symbol | Meaning                                        |
| ------ | ---------------------------------------------- |
| `✓`    | passed                                         |
| `✗`    | failed                                         |
| `○`    | skipped                                        |
| `◌`    | stale: the method's code changed after its run |

- A failed method shows the first line of its failure message.
- A parameterized or repeated test shows its worst result and the counts, such as `5 passed, 2 failed`.
- A class line shows the worst result of its tests and the counts.
- A change of whitespace only does not make a result stale.
  Changes outside the method do not count either.
- A new run replaces the results of the tests it ran.
- Each project keeps its own results.
  Two projects with the same test class, such as `com.example.AppTest`, do not share them.
- Results are kept until Eclipse closes.

## Settings

Under _Java > Editor > Quality of Life_, group _Tests_:

- _Show 'Run | Debug' above JUnit tests_ switches the feature off as a whole.
- _Show the last result on that line_ keeps the actions and hides the results.

## Known limits

- No JUnit 4 support, also when they run on JUnit's Vintage engine.
- A class line counts the tests of all its inner classes.
  A run of the class runs only the `@Nested` ones.
- Test classes declared as `record` or `enum` get no line.
