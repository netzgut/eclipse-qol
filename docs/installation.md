# Installation

Eclipse QoL installs from its update site through _Install New Software_.

## Requirements

*   Eclipse 2026-09 (4.41) or later, with the Java development tools (JDT).
*   Eclipse itself must run on Java 25.
    A Java 25 configured only as a project JRE is not enough.
*   _Enable code minings_ switched on under _Java > Editor > Code Minings_.
    It is on by default.
    When it is off, Eclipse shows none of the hints and no Run line.

To see which Java runs Eclipse, open _Help > About Eclipse IDE > Installation Details > Configuration_.
The `java.version` line names it.
To run Eclipse on another Java, set `-vm` in `eclipse.ini`.

## Install from the update site

1.  Open _Help > Install New Software..._
2.  Click _Add..._ and enter the update site `https://netzgut.github.io/eclipse-qol/`.
3.  Select _Eclipse QoL_ and finish the wizard.
4.  Restart Eclipse when it asks.

Releases are PGP-signed.
On the first install, Eclipse asks whether to trust the signing key.
Trust it only if its fingerprint is `2965 0907 B006 5376 4FDE  2A24 43F3 9FDF 926D C24B`.

## Check the installation

Open _Window > Preferences > Java > Editor > Quality of Life_.
On macOS, the menu is _Eclipse > Settings..._
The page lists every feature's settings.

When the page is missing, the plugin did not start.
The usual cause is an Eclipse running on Java 21 or older.
See [Requirements](#requirements).

## Update

_Help > Check for Updates_ finds new releases.
The update site stays registered after the first install.

## Uninstall

1.  Open _Help > About Eclipse IDE > Installation Details_.
2.  Select _Eclipse QoL_ on the _Installed Software_ tab.
3.  Click _Uninstall..._ and restart Eclipse.

## Install a local build

A local build installs the same way, from a file instead of the web.

1.  Build with Java 25 and Maven 3.9 or later: `mvn clean verify -DskipTests`.
2.  Open _Help > Install New Software..._ and click _Add..._
3.  Click _Archive..._ and choose `net.netzgut.eclipse.qol.repository/target/net.netzgut.eclipse.qol.repository-<version>.zip`.
4.  Select _Eclipse QoL_ and finish the wizard.

A local build is not signed.
Eclipse warns about unsigned content, and you have to accept it.

The version of a build comes from the time of the last commit.
Two builds of one commit have the same version, and Eclipse does not install the second one.
Commit the change first, or uninstall the old build.
A build with uncommitted changes takes the build time, so it always counts as newer.
