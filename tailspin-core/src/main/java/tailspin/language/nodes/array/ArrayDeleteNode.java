package tailspin.language.nodes.array;

import com.oracle.truffle.api.CompilerDirectives;
import com.oracle.truffle.api.dsl.*;
import com.oracle.truffle.api.frame.VirtualFrame;
import com.oracle.truffle.api.nodes.Node;
import com.oracle.truffle.api.source.SourceSection;
import tailspin.language.TypeError;
import tailspin.language.nodes.ValueNode;
import tailspin.language.runtime.TailspinArray;
import tailspin.language.runtime.stream.ListStream;

import static tailspin.language.runtime.Templates.LENS_CONTEXT_SLOT;

@NodeChild(value = "array", type = ValueNode.class)
public abstract class ArrayDeleteNode extends ValueNode {

  @SuppressWarnings("FieldMayBeFinal")
  @Child
  ValueNode lensNode;

  public ArrayDeleteNode(SourceSection sourceSection, ValueNode lensNode) {
    super(sourceSection);
    this.lensNode = lensNode;
  }

  public abstract Object executeDirect(VirtualFrame frame, Object target);

  public static ArrayDeleteNode create(SourceSection sourceSection, ValueNode index, ValueNode array) {
    return ArrayDeleteNodeGen.create(sourceSection, index, array);
  }

  @Specialization
  protected Object doSimple(VirtualFrame frame, TailspinArray array,
      @Cached(inline = true) DoArrayDeleteNode deleteNode) {
    TailspinArray result = array.getThawed();
    frame.setObjectStatic(LENS_CONTEXT_SLOT, result);
    deleteNode.executeDirect(this, result, lensNode.executeGeneric(frame));
    frame.clearObjectStatic(LENS_CONTEXT_SLOT);
    return result;
  }

  @Specialization
  @SuppressWarnings("unchecked")
  protected Object doMany(VirtualFrame frame, ListStream arrayStream) {
    Object[] arrays = arrayStream.getArray();
    int size = arrayStream.size();
    for (int i = 0; i < size; i++) {
      arrays[i] = executeDirect(frame, arrays[i]);
    }
    return arrayStream;
  }

  @Specialization
  @SuppressWarnings("unused")
  protected Object doIllegal(VirtualFrame frame, Object receiver) {
    CompilerDirectives.transferToInterpreterAndInvalidate();
    throw new TypeError(String.format("Cannot delete %s by %s", receiver.getClass(), lensNode.executeGeneric(frame).getClass()),
        this);
  }

  @GenerateInline
  static abstract class DoArrayDeleteNode extends Node {
    public abstract void executeDirect(Node node, TailspinArray target, Object index);

    @Specialization
    static void doLong(Node node, TailspinArray target, long index,
                @Cached ToNativeIndex toNativeIndex) {
      target.deleteNative(toNativeIndex.executeToNative(node, 1L, index));
    }

    @Fallback
    static void doIllegal(Node node, TailspinArray target, Object index) {
      throw new TypeError("Cannot delete " + target + " members by " + index, node);
    }
  }
}
