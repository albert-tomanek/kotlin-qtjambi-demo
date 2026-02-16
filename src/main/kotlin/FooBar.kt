// Many, many Qt frameworks you can use: https://repo.maven.apache.org/maven2/io/qtjambi/
// https://kotlinlang.org/docs/scope-functions.html#function-selection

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

        Expr(le)
            .qtProp("text", "textChanged")
            .bind(btn, "text");
	}
}

class Counter(parent: QWidget? = null) : UITemplate("/ui/counter.ui", parent) {
    final var count: Int by prop(0);    // This is the syntax for defining an official QObject property in Kotlin. if you don't use `by prop()`, you won't be able to listen to property updates.

    var label   = findChild<QLabel>("label");
    var incr    = findChild<QPushButton>("incr");
    var decr    = findChild<QPushButton>("decr");
    var reset   = findChild<QPushButton>("reset");

    init {
        Expr(this)
            .kotlinProp("count")
            .bind(label, "text");

        incr.clicked.connect( QMetaObject.Slot0 { count += 1; });
        decr.clicked.connect( QMetaObject.Slot0 { count -= 1; });
        reset.clicked.connect( QMetaObject.Slot0 { count = 0; });

        Expr(this)
            .kotlinProp("count")
            .transform { (it as Int) > 0 }
            .bind(decr, "enabled");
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
