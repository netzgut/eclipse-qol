# Eclipse QoL

Small improvements to the Eclipse Java editor.
Work in progress: nothing is released yet, and the features below are planned for 0.1.0.

## Requirements

*   Eclipse 2026-09 (4.41) or later, running on Java 25
*   _Enable code minings_ switched on under _Java > Editor > Code Minings_.
    It is on by default. When it is off, Eclipse shows none of the hints below.

## Features

*   **Closing brace hints:** a long block's closing `}` names the block it closes, such as `parse(String, int)` or `if (x == null)`.
*   **Run | Debug | Coverage above tests:** one click runs a JUnit test method or class.
    The line shows the last result, and marks it stale once the test changes.
*   **Type hints in call chains:** a stream or builder chain over several lines shows the type at the end of each line.
*   **Type hints after `var`:** the inferred type, where the line does not already show it.
*   **Go to test:** switches between a class and its test, and offers to create a missing test.

## Building

You need Java 25 and Maven 3.9 or later.

```sh
mvn clean verify
```

The update site ends up in `net.netzgut.eclipse.qol.repository/target/repository`.

## License

Apache License, Version 2.0. See `LICENSE`.
