// javap -classpath /home/albert/.m2/repository/io/qtjambi/qtjambi/6.8.2/qtjambi-6.8.2.jar io.qt.widgets.QApplication

package info.maigo.lab.hello;

import io.qt.widgets.*;
import io.qt.core.*;    // QMetaObject

class MainWindow(parent: QWidget?) : QMainWindow(parent) {
    val btn = QPushButton("Click Me!", this);

    init {
        setWindowTitle("My App");

        btn.pressed.connect(QMetaObject.Slot0 {
            QMessageBox.information(null, "QtJambi", "Hello World!");
        });
    }
}

fun main(args: Array<String>) {
    QApplication.initialize(args);

    val w = MainWindow(null);
    w.show();

    QApplication.exec();
    QApplication.shutdown();
}