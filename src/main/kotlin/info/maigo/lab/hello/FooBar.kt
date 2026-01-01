// javap -classpath /home/albert/.m2/repository/io/qtjambi/qtjambi/6.8.2/qtjambi-6.8.2.jar io.qt.widgets.QApplication

package info.maigo.lab.hello;

import io.qt.widgets.*;
import io.qt.core.*;    // QMetaObject

typealias TransformFn = (Any?) -> (Any?)

fun bindProp(
    src: QObject,
    srcName: String,
    srcNotify: QMetaObject.AbstractSignal,

    dst: QObject,
    dstName: String,
    
    _forwardTransformFn: TransformFn? = null
) {
    val forwardTransformFn: TransformFn = _forwardTransformFn ?: { it }

    val onNotify = QMetaObject.Slot0 {
        dst.setProperty(
            dstName,
            forwardTransformFn(
                src.property(srcName)
            )
        )
    }

    (srcNotify as? QMetaObject.AbstractPrivateSignal0)?.let { srcNotifyActual ->
        srcNotifyActual.connect(onNotify);
    };
    (srcNotify as? QMetaObject.AbstractPrivateSignal1<*>)?.let { srcNotifyActual ->
        srcNotifyActual.connect(onNotify);
    };
    (srcNotify as? QMetaObject.AbstractPrivateSignal2<*, *>)?.let { srcNotifyActual ->
        srcNotifyActual.connect(onNotify);
    };
}

class MainWindow(parent: QWidget?) : QMainWindow(parent) {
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
        });

		btn.pressed.connect(QMetaObject.Slot0 {
			QMessageBox.information(null, "QtJambi", "Hello World!");
		});

        bindProp(le, "text", le.textChanged, btn, "text");
	}
}

fun main(args: Array<String>) {
	QApplication.initialize(args);

	val w = MainWindow(null);
	w.show();

	QApplication.exec();
	QApplication.shutdown();
}
