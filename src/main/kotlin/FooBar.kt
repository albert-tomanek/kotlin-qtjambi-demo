// javap -classpath /home/albert/.m2/repository/io/qtjambi/qtjambi/6.8.2/qtjambi-6.8.2.jar io.qt.widgets.QApplication

package hello;

import io.qt.widgets.*;
import io.qt.core.*;    // QMetaObject

import qtjambi.helpers.*;
import qtjambi.helpers.prop;
import qtjambi.binding.*;

import java.io.*;

class MainWindow(parent: QWidget? = null) : QMainWindow(parent)
{
    val root = QWidget(this);
	val btn = QPushButton("Click Me!", root);
	val le  = QLineEdit(root);

    final var text: String by prop("");

	init {
		setWindowTitle("My App");
        setCentralWidget(root);

        root.setLayout(QVBoxLayout().apply {
            setSpacing(4)

            addWidget(btn)
            addWidget(le)
            addWidget(Counter())
        });

		btn.pressed.connect(QMetaObject.Slot0 {
			QMessageBox.information(null, "QtJambi", "Hello World! " + this.property("text"));
		});

        // bindProp(le, "text", le.textChanged, this, "text");
        // bindProp(this, "text", null, btn, "text");

        deepBind(
            btn, "text",
            le,
            PropLink("text", le.textChanged)
        );
	}
}

class Counter(parent: QWidget? = null) : QFrame(parent) {
    final var count: Int by prop(0);

    init {
        // val loader = QUiLoader();
        // // val file = QFile(":com/myapplication/widgets/mainwindow.ui");
        // val file = QFile("/home/albert/Projects/qt-jambi/java-mvn/src/main/ui/counter.ui");
        // file.open(QIODevice.OpenModeFlag.ReadOnly);
        // val widget = loader.load(device);
        // file.close();
    }
}


fun main(args: Array<String>) {
	QApplication.initialize(args);

	val w = MainWindow(null);
	w.show();

	QApplication.exec();
	QApplication.shutdown();
    System.exit(0);
}
