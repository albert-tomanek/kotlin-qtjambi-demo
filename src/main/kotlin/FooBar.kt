// javap -classpath /home/albert/.m2/repository/io/qtjambi/qtjambi/6.8.2/qtjambi-6.8.2.jar io.qt.widgets.QApplication

package hello;

import io.qt.widgets.*;
import io.qt.core.*;    // QMetaObject

import io.qt.*;    // QtPropertyReader, QtPropertyWriter, QtPropertyNotify

import java.io.*;

import kotlin.reflect.KProperty
import kotlin.properties.*

/* We want to replicate GObject-style property binding, but for this to work,
 * properties need to have a notify signal. Unfortunately QObject doesn't have a central one and we don't want
 * to have to make them manually for each property we declare in Kotlin. The closest analogy that the QObject base class
 * supports is posting a QDynamicPropertyChangeEvent, however instead of using it for its intended purpose with
 * dynamic properties, we post the event with the name of a static property. Then, since you can't connect callbacks to events
 * like you would to signals, we have to connect a signal to it using a global helper class.
 */

// GObject-style bind_property

typealias TransformFn = (Any?) -> (Any?)

fun bindProp(
    src: QObject,
    srcName: String,
    srcNotify: QMetaObject.AbstractSignal? = null,  // Properties on QObjects created in Kotlin do not have or need an explicit notify signal; on these, the QDynamicPropertyChangeEvent will be listened to, which is called by the Kotlin implementation when they are updated.

    dst: QObject,
    dstName: String,
    
    _forwardTransformFn: TransformFn? = null
): QMetaObject.Connection
{
    val forwardTransformFn: TransformFn = _forwardTransformFn ?: { it }

    val onNotify = QMetaObject.Slot0 {
        dst.setProperty(
            dstName,
            forwardTransformFn(
                src.property(srcName)
            )
        )
    }

    // Connect to notify the signal

    var connection: QMetaObject.Connection? = null;

    (srcNotify as? QMetaObject.AbstractPrivateSignal0)?.let { srcNotifyActual ->
        connection = srcNotifyActual.connect(onNotify);
    };
    (srcNotify as? QMetaObject.AbstractPrivateSignal1<*>)?.let { srcNotifyActual ->
        connection = srcNotifyActual.connect(onNotify);
    };
    (srcNotify as? QMetaObject.AbstractPrivateSignal2<*, *>)?.let { srcNotifyActual ->
        connection = srcNotifyActual.connect(onNotify);
    };

    if (srcNotify == null) {
        connection = dynamicPropertyChangeListener.onNotify(src, srcName, onNotify);
    }

    return connection!!;     // Disconnecting this conneciton will cancel the binding.
}

//

class DynamicPropertyChangeListener : QObject()
{
    val propertyChanged = Signal2<QObject, String>();

    override fun eventFilter(recipient: QObject?, event: QEvent?): Boolean
    {
        if (recipient == null || event == null) return false;

        (event as? QDynamicPropertyChangeEvent)?.let { propChangeEvent ->
            propertyChanged.emit(recipient, propChangeEvent.propertyName().toString());

            return false;
            // TODO: Return true if propertyName is in the list of static properties, hence filtering out the event and returning QDynamicPropertyChangeEvent to its intended usage
        };

        return false;
    }

    public fun onNotify(
        targetObject: QObject,
        targetPropName: String,
        callback: QMetaObject.Slot0
    ): QMetaObject.Connection
    {
        return propertyChanged.connect(QMetaObject.Slot2 { currentObject, currentPropName ->
            if (
                currentObject == targetObject &&
                currentPropName == targetPropName
            )
                callback();
        });
    }
}

val dynamicPropertyChangeListener = DynamicPropertyChangeListener();    // Only a single global instance is needed for all objects

fun <T> QObject.prop(
    initVal: T,
): ReadWriteProperty<Any?, T>
{
    this.installEventFilter(dynamicPropertyChangeListener);   // Looks like installing it several times, once upon each prop initialisation, won't lead to multiple identical filters: https://github.com/qt/qtbase/blob/d4d515acecde7f00dcc23632f4963c663fe6b37b/src/corelib/kernel/qobject.cpp#L2419

    return Delegates.observable<T>(initVal) { prop, _, _ ->
        QCoreApplication.postEvent(
            this,
            QDynamicPropertyChangeEvent(QByteArray(prop.name))
        );
    }
}

//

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

        bindProp(le, "text", le.textChanged, this, "text");
        bindProp(this, "text", null, btn, "text");
	}
}

class Counter(parent: QWidget? = null) : QFrame(parent) {
    final var count: Int by prop(0);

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
