// javap -classpath /home/albert/.m2/repository/io/qtjambi/qtjambi/6.8.2/qtjambi-6.8.2.jar io.qt.widgets.QApplication

package info.maigo.lab.hello;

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

fun <T> PropNotify(
    initVal: T,
    ownerObj: Notifyable
): ReadWriteProperty<Any?, T>
{
    return Delegates.observable(initVal) { prop, old, new ->
        ownerObj.notify.emit(prop.name);
    }
}

class MainWindow(parent: QWidget?) : QMainWindow(parent), Notifyable {
    override val notify = Signal1<String>();

    val root = QWidget(this);
	val btn = QPushButton("Click Me!", root);
	val le  = QLineEdit(root);

    final var text: String by PropNotify("", this);

	init {
		setWindowTitle("My App");
        setCentralWidget(root);

        root.setLayout(QVBoxLayout().apply {
            setSpacing(4)

            addWidget(btn)
            addWidget(le)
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

fun printQObjectProperties(obj: QObject, indent: String = "    ") {
    val meta = obj.metaObject()

    println("$indent${meta.className()} (objectName='${obj.objectName()}')")

    // Print all properties
    for (i in 0 until meta.propertyCount()) {
        val prop: QMetaProperty = meta.property(i)
        try {
            val value = prop.read(obj)
            println("$indent  ${prop.name()} = $value")
        } catch (e: Exception) {
            println("$indent  ${prop.name()} = <cannot read>")
        }
    }

    // Print signals
    for (i in 0 until meta.methodCount()) {
        val method: QMetaMethod = meta.method(i)
        if (method.methodType() == QMetaMethod.MethodType.Signal) {
            println("$indent  [Signal] ${method.methodSignature()}")
        }
    }

    // Recurse into children
    for (child in obj.children()) {
        if (child is QObject) {
            printQObjectProperties(child, indent + "  ")
        }
    }
}


fun main(args: Array<String>) {
	QApplication.initialize(args);

	val w = MainWindow(null);
    printQObjectProperties(w)
	w.show();

	QApplication.exec();
	QApplication.shutdown();
}
