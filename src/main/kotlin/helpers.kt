package qtjambi.helpers;

import io.qt.core.*;    // QMetaObject
import io.qt.widgets.tools.QUiLoader;
import io.qt.widgets.*;

import kotlin.reflect.KProperty
import kotlin.properties.*

import java.io.*;


/* We want to replicate GObject-style property binding, but for this to work,
 * properties need to have a notify signal. Unfortunately QObject doesn't have a central one and we don't want
 * to have to make them manually for each property we declare in Kotlin. The closest analogy that the QObject base class
 * supports is posting a QDynamicPropertyChangeEvent, however instead of using it for its intended purpose with
 * dynamic properties, we post the event with the name of a static property. Then, since you can't connect callbacks to events
 * like you would to signals, we have to connect a signal to it using a global helper class.
 */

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

/* Loading UI */

fun <T> QObject.findChild(objName: String): T
{
    return findChild(objName) as T;
}

open class UITemplate(jarPath: String, parent: QWidget? = null, customWidgetFactory: CustomWidgetFactory? = null) : QWidget(parent) {
    init {
        val uiRoot = loadUi(jarPath, this, customWidgetFactory);

        setLayout(
            QVBoxLayout().apply {
                setContentsMargins(0, 0, 0, 0);
                addWidget(uiRoot);
            }
        )
    }
}

typealias CustomWidgetFactory = (className: String, parent: QWidget?) -> (QWidget?)

private class FnUiLoader(parent: QWidget? = null) : QUiLoader(parent)
{
    var customWidgetFactory: CustomWidgetFactory? = null;

    override fun createWidget(className: String, parent: QWidget?, name: String): QWidget?
    {
        var ret: QWidget? = null;

        if (customWidgetFactory != null)
        {
            ret = customWidgetFactory!!(className, parent);
            ret?.setObjectName(name);
        }
        
        return ret ?: super.createWidget(className, parent, name);
    }
}

fun loadUi(jarPath: String, owner: QWidget? = null, customWidgetFactory: CustomWidgetFactory? = null): QWidget
{
    val inputStream = DynamicPropertyChangeListener::class.java.getResourceAsStream(jarPath);
    require(inputStream != null) { "UI resource not found" }

    // read bytes
    val bytes = inputStream.readBytes()
    inputStream.close()

    // wrap in QBuffer
    val buffer = QBuffer()
    buffer.open(QIODeviceBase.OpenModeFlag.ReadWrite)
    buffer.write(bytes)
    buffer.seek(0)  // rewind

    val loader = FnUiLoader().also {
        it.customWidgetFactory = customWidgetFactory
    };
    val uiRoot = loader.load(buffer, owner);
    require(uiRoot != null) { "Error inflating UI" }

    buffer.close();

    return uiRoot;
}

