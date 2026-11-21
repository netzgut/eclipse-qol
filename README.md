<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/images/netzgut-logo-dark.png">
  <img alt="netzgut" src="docs/images/netzgut-logo-light.png" height="48">
</picture>

# Eclipse QoL

Small improvements to the Eclipse Java editor: closing brace hints, Run and Debug above tests, type hints, and a key to switch between a class and its test.
Every feature can be switched off on its own, under _Java > Editor > Quality of Life_.

## Requirements

*   Eclipse 2026-09 (4.41) or later, running on Java 25
*   _Enable code minings_ switched on under _Java > Editor > Code Minings_.
    It is on by default. When it is off, Eclipse shows none of the hints below.

## Installation

1.  _Help > Install New Software..._
2.  _Add..._ the update site `https://netzgut.github.io/eclipse-qol/`
3.  Select _Eclipse QoL_ and finish the wizard.
    Releases are PGP-signed: on the first install, Eclipse asks whether to trust the signing key.
    Its fingerprint is `2965 0907 B006 5376 4FDE  2A24 43F3 9FDF 926D C24B`.

Updating, removing and installing a local build are described in [Installation](docs/installation.md).

## Features

### Closing brace hints

The `}` of a long block names the block it closes.

![Closing brace hints after a for loop, a method and a class](docs/images/brace-hints.png)

Details: [Closing brace hints](docs/features/closing-brace-hints.md).

### Run | Debug | Coverage above tests

A JUnit test method or class runs with one click.
After a run, the line shows the result, and the failure message of a failed test.

![Run and Debug above JUnit tests, with results](docs/images/test-lenses.png)

Details and known limits: [Run | Debug | Coverage above tests](docs/features/test-lines.md).

### Type hints in call chains and after `var`

A call chain over several lines shows the type at the end of each line.
A `var` shows its inferred type after the name.

![Type hints after var and at the end of each line of a stream chain](docs/images/type-hints.png)

Details: [Type hints](docs/features/type-hints.md).

### Go to test

<kbd>Ctrl</kbd>+<kbd>Alt</kbd>+<kbd>T</kbd>, or <kbd>Cmd</kbd>+<kbd>Option</kbd>+<kbd>T</kbd> on macOS, switches between a class and its test.
Without a test, it offers to create one.

Details: [Go to test](docs/features/go-to-test.md).

## Documentation

The [documentation](docs/README.md) has a page per feature, the [installation](docs/installation.md) in detail, and every [setting](docs/settings.md).

## Building

You need Java 25 and Maven 3.9 or later.

```sh
mvn clean verify
```

The update site ends up in `net.netzgut.eclipse.qol.repository/target/repository`.
`just screenshots` retakes the pictures above.

## AI Disclosure

This project was built with the help of Claude.
Developing Eclipse plugins is still new to me, and the documentation is... let's say "not that good".
That's why AI can bridge the gap to get the project up and running and help with implementing the details.
It's a tool, and should be used as such, not as a replacement for the full process.

## License

Apache License, Version 2.0. See `LICENSE`.
