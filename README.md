### This is a Demo app showing how to use Qt from Kotlin

Turns out that Qt + Kotlin make for a power duo.
Kotlin removes the nuisance of having to write C++, plus its syntactic sugar was developed for an APi style very much like the one used by Qt (see the [main kotlin file](src/main/kotlin/FooBar.kt) for an example).


For folks with more GTK experience, the Kotlin + Qt developer experience is akin to GTK + Vala.
To this end, I've written functionality in `helpers.kt` that replicates two very useful features from Gtk with `QObject`s: _property binding_ and _UI templates_. Both are used in the demo.

## Running the demo

Install Java, install maven.

```mvn compile; mvn exec:java```

Make sure you have the Qt `.so`s installed, you might have to direct maven/java to them.

## Building as a flatpak

(still slightly broken)

```
mvn clean package -Pflatpak
flatpak-builder build-dir org.neocities.albertt.QtjambiHello.yml --force-clean --install --user
```
