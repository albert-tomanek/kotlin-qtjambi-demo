package info.maigo.lab.hello;

import io.qt.widgets.*;

class ExampleApp {
    fun sayHello() {
        QMessageBox.information(null, "QtJambi", "Hello World!");
        QApplication.shutdown();
    }
}

fun main(args: Array<String>) {
    QApplication.initialize(args);

    var a = ExampleApp();
    a.sayHello();
}