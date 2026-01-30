// Many, many Qt frameworks you can use: https://repo.maven.apache.org/maven2/io/qtjambi/
// https://kotlinlang.org/docs/scope-functions.html#function-selection

package hello;

import io.qt.widgets.*;
import io.qt.widgets.tools.QUiLoader;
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

open class UITemplate(uiPath: String, parent: QWidget? = null) : QWidget(parent) {
    init {
        val loader = QUiLoader();
        val file = QFile(uiPath);
        file.open(QIODeviceBase.OpenModeFlag.ReadOnly);
        val uiRoot = loader.load(file, this);
        file.close();

        setLayout(
            QVBoxLayout().apply {
                setContentsMargins(0, 0, 0, 0);
                addWidget(uiRoot);
            }
        )
    }

    fun <T> uiChild(objName: String): T
    {
        return findChild(objName) as T;
    }
}

class Counter(parent: QWidget? = null) : UITemplate("/home/albert/Projects/qt-jambi/java-mvn/src/main/ui/counter.ui", parent) {
    final var count: Int by prop(0);

    var label   = uiChild<QLabel>("label");
    var incr    = uiChild<QPushButton>("incr");
    var decr    = uiChild<QPushButton>("decr");
    var reset   = uiChild<QPushButton>("reset");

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
