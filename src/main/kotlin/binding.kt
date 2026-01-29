package qtjambi.binding;

import qtjambi.helpers.*;

import io.qt.core.*;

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
    val forwardTransformFn: TransformFn = _forwardTransformFn ?: { it }		// This should be incorporated into each single step of the expression class below

    val onNotify = QMetaObject.Slot0 {
        dst.setProperty(
            dstName,
            forwardTransformFn(
                src.property(srcName)
            )
        )
    }

	return connectNotify(src, srcName, srcNotify, onNotify);
}

internal fun connectNotify(
	src: QObject,
	srcName: String,
	srcNotify: QMetaObject.AbstractSignal?,
	onNotify: QMetaObject.Slot0
): QMetaObject.Connection
{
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

/*

val e = QjExpr(this).prop("entry").prop("text");
e.bind(label, "text");

e.bind(QjExpr(this).prop("page").prop("title"))

*/

data class PropLink(
    val propertyName: String,
    val notifySignal: QMetaObject.AbstractSignal? = null
)

class DeepPropertyBinding(
    private val target: QObject,
    private val targetProp: String,
    private val root: QObject,
    private val chain: List<PropLink>,
    private val forwardTransformFn: TransformFn = { it }
): QObject(target)  // This keeps this binding object alive for as long as the binding target is. If we didn't do this, we'd _have_ to keep a reference to the binding created through deepBind, because otherwise the GC would discard the binding the moment it became unreferancable (instantly).
{
    private val objects = MutableList<QObject?>(chain.size) { null }
    private val connections = MutableList<QMetaObject.Connection?>(chain.size) { null }

    init {
        rebuildFrom(0)
        updateTarget()
    }

    fun disconnectBinding() {
        for (c in connections) {
            if (c != null) QObject.disconnect(c)
        }
    }

    private fun rebuildFrom(depth: Int) {
        for (i in depth until connections.size) {
            connections[i]?.let { QObject.disconnect(it) }
            connections[i] = null
            objects[i] = null
        }

        var current: QObject? =
            if (depth == 0) root else objects[depth - 1]

        for (i in depth until chain.size) {
            val link = chain[i]

            if (current == null) break
            objects[i] = current

            connections[i] = connectNotify(
                current,
                link.propertyName,
                link.notifySignal
            ) {
                rebuildFrom(i)
                updateTarget()
            }

            // advance only if this is not the last link
            if (i < chain.lastIndex) {
                current = current.property(link.propertyName) as? QObject
            }
        }
    }

    private fun updateTarget() {
        if (chain.isEmpty()) return

        val lastObj =
            if (chain.size == 1) root
            else objects[chain.size - 2]

        val value =
            lastObj?.property(chain.last().propertyName)

        target.setProperty(targetProp, 
            forwardTransformFn(value)
        )
    }
}

fun deepBind(
    target: QObject,
    targetProp: String,
    root: QObject,
    vararg chain: PropLink,
    transform: TransformFn = { it }
): DeepPropertyBinding {
    return DeepPropertyBinding(
        target,
        targetProp,
        root,
        chain.toList(),
        transform
    )
}
