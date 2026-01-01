package info.maigo.lab.hello;

import io.qt.widgets.*;

class FooBar {
    fun sayHello() {
        QApplication.initialize(emptyArray<String>());
        QMessageBox.information(null, "QtJambi", "Hello World!");
        QApplication.shutdown();
    }
}
