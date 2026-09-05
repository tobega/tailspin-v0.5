package tailspin.language.nodes.array;

import com.oracle.truffle.api.dsl.GenerateInline;
import com.oracle.truffle.api.dsl.Specialization;
import com.oracle.truffle.api.interop.UnsupportedMessageException;
import com.oracle.truffle.api.nodes.Node;
import tailspin.language.TypeError;
import tailspin.language.runtime.BigNumber;

@GenerateInline
public abstract class ToNativeIndex extends Node {
    public abstract int executeToNative(Node node, long base, long index);
    public abstract int executeToNative(Node node, Object base, Object index);

    @Specialization
    int fromLong(Node node, long base, long index) {
        return (int) (index - base);
    }

    @Specialization
    int fromBigNumber(Node node, BigNumber base, BigNumber index) {
        try {
            return index.subtract(base).asInt();
        } catch (UnsupportedMessageException e) {
            throw new TypeError("Index out of range", node);
        }
    }
}
