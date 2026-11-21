# Type hints

Shows types that the code leaves out: in call chains and after `var`.

![Type hints after var and at the end of each line of a stream chain](../images/type-hints.png)

## Call chains

A call chain over several lines shows the type at the end of each line.

```java
List<String> names = people.stream()      // Stream<Person>
        .filter(Person::isActive)         // Stream<Person>
        .map(Person::name)                // Stream<String>
        .toList();
```

- A chain gets hints from 3 lines on.
- A chain whose lines all have the same type gets no hints.
- The last line gets no hint when the chain is assigned to a declared type.
  The declaration already shows that type.
- A line that also closes a long block shows the brace hint first, then the type.

## After `var`

A variable declared with `var` shows its inferred type after the name.

```java
var people = loadPeople();    // shown as: var people: List<Person> = loadPeople();
```

- This covers local variables, `for` loop variables and resources in `try`.
- A variable gets no hint when the line already shows its type.
  That is the case after a constructor call, a cast or a literal, such as `var importer = new OrderImporter();`.
- An anonymous or intersection type is shown with JDT's label for it.

## Labels

- Types are shown by simple name, with their type arguments.
- A label longer than 40 characters shortens its innermost type arguments to `…`.
- Hovering over a hint shows the fully qualified type.
- A click on a hint opens the type.

## Settings

Under _Java > Editor > Quality of Life_, group _Type hints_:

- _Show types in call chains over several lines_ switches the chain hints off.
- _Minimum chain length in lines_ sets the threshold. The default is 3.
- _Show inferred types after 'var'_ switches the `var` hints off.
- _Hide when the type is visible on the line_ is on by default.
  Switched off, every `var` gets a hint.
- _Maximum label length_, below the groups, sets where a label is shortened. The default is 40.
