// javap -classpath /home/albert/.m2/repository/io/qtjambi/qtjambi/6.8.2/qtjambi-6.8.2.jar io.qt.widgets.QApplication

package hello;

import io.qt.widgets.*;
import io.qt.core.*;    // QMetaObject

import io.qt.*;    // QtPropertyReader, QtPropertyWriter, QtPropertyNotify

import java.io.*;

import kotlin.reflect.KProperty
import kotlin.properties.*

// GObject-style bind_property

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

//

interface Notifyable
{
    val notify: QObject.Signal1<String>;

    // fun notify_connect(propName: String, callback: QMetaObject.Slot0)
    // {
    //     notify.connect(QMetaObject.Slot1 { (notifPropName) -> 
    //         if (notifPropName == propName) {
    //             callback();
    //         }
    //     });
    // }
}

fun <T> NotifProperty(
    initVal: T,
    ownerObj: Notifyable
): ReadWriteProperty<Any?, T>
{
    return Delegates.observable<T>(initVal) { prop, _, _ ->
        ownerObj.notify.emit(prop.name);
    }
}

//

class MainWindow(parent: QWidget? = null) : QMainWindow(parent), Notifyable
{
    override val notify = Signal1<String>();

    val root = QWidget(this);
	val btn = QPushButton("Click Me!", root);
	val le  = QLineEdit(root);

    final var text: String by NotifProperty("", this);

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
            // mText = "Hello"
            // textProperty.setValue("Howdy")
			QMessageBox.information(null, "QtJambi", "Hello World! " + this.property("foo"));
		});

        bindProp(le, "text", le.textChanged, this, "text");
        bindProp(this, "text", notify, btn, "text");
	}
}

class Counter(parent: QWidget? = null) : QFrame(parent), Notifyable {
    override val notify = Signal1<String>();

    final var count: Int by NotifProperty(0, this);

    // init {
    //     val loader = QUiLoader();
    //     // val file = QFile(":com/myapplication/widgets/mainwindow.ui");
    //     val file = QFile("/home/albert/Projects/qt-jambi/java-mvn/src/main/resources/layout/counter.ui");
    //     file.open(QIODevice.OpenModeFlag.ReadOnly);
    //     val widget = loader.load(device);
    //     file.close();
    // }
}


fun main(args: Array<String>) {
	QApplication.initialize(args);

	val w = MainWindow(null);
	w.show();

	QApplication.exec();
	QApplication.shutdown();
}
