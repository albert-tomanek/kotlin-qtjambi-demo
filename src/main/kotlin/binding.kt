package qtjambi.binding;

import qtjambi.helpers.*;

import io.qt.core.*;

import kotlin.reflect.KProperty
import java.io.*;

// GObject-style bind_property

typealias TransformFn = (Any?) -> (Any?)

internal fun connectNotify(
	src: QObject,
	srcName: String,
	srcNotify: String?,
	onNotify: QMetaObject.Slot0
): QMetaObject.Connection
{
    var connection: QMetaObject.Connection? = null;

    if (srcNotify != null)
    {
        val srcNotifySignal = QList.asObjectArray(
                src.metaObject().methods()
            )
            .filter { it.name().toString() == srcNotify }
            .first()
            .toSignal(src);

        (srcNotifySignal as? QMetaObject.AbstractPrivateSignal0)?.let { srcNotifyActual ->
            connection = srcNotifyActual.connect(onNotify);
        };
        (srcNotifySignal as? QMetaObject.AbstractPrivateSignal1<*>)?.let { srcNotifyActual ->
            connection = srcNotifyActual.connect(onNotify);
        };
        (srcNotifySignal as? QMetaObject.AbstractPrivateSignal2<*, *>)?.let { srcNotifyActual ->
            connection = srcNotifyActual.connect(onNotify);
        };
    }
    else
    {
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
    val notifySignal: String?,
)

public class Expr(var root: QObject)
{
    private var jumps = mutableListOf<PropLink>();
    private var forwardTransformFn: TransformFn = { it };

    private fun copy(): Expr
    {
        return Expr(this.root).also {
            it.jumps = jumps.toMutableList();  // Can append to copy but mustn't edit items
            it.forwardTransformFn = forwardTransformFn;
        };
    }

    fun kotlinProp(propertyName: String): Expr
    {
        return this.copy().apply {
            jumps.add(PropLink(propertyName, null));
        };
    }

    fun qtProp(propertyName: String, notifySignal: String): Expr
    {
        return this.copy().apply {
            jumps.add(PropLink(propertyName, notifySignal));
        };
    }

    fun transform(func: TransformFn): Expr
    {
        return this.copy().apply {
            forwardTransformFn = func;
        };
    }

    fun bind(target: QObject, targetProp: String): DeepPropertyBinding
    {
        return DeepPropertyBinding(
            target,
            targetProp,
            this.root,
            this.jumps,
            this.forwardTransformFn
        );
    }
}

class DeepPropertyBinding(
    private val target: QObject,
    private val targetProp: String,
    private val root: QObject,
    private val chain: MutableList<PropLink>,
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