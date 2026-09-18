package tailspin.language.nodes.array;

import com.oracle.truffle.api.CompilerDirectives;
import com.oracle.truffle.api.dsl.Cached;
import com.oracle.truffle.api.dsl.GenerateInline;
import com.oracle.truffle.api.dsl.Specialization;
import com.oracle.truffle.api.frame.VirtualFrame;
import com.oracle.truffle.api.nodes.Node;
import tailspin.language.TypeError;
import tailspin.language.nodes.iterate.GetNextRangeValueNode;
import tailspin.language.runtime.BigNumber;
import tailspin.language.runtime.Reference;
import tailspin.language.runtime.TailspinArray;
import tailspin.language.runtime.stream.ListStream;
import tailspin.language.runtime.stream.RangeStream;

@GenerateInline(false)
public abstract class DoArrayWriteNode extends Node {

  public abstract void executeDirect(VirtualFrame frame, TailspinArray target, Object index, Object value);

  @Specialization
  protected void doLong(VirtualFrame frame, TailspinArray array, long index, Object value) {
    array.setNative((int) index - 1, value);
  }

  @Specialization
  protected void doBigNumber(VirtualFrame frame, TailspinArray array, BigNumber index, Object value) {
    array.setNative(index.intValueExact() - 1, value);
  }

  @Specialization(guards = "indexes.getArraySize() == valueStream.size()")
  protected void doArray(VirtualFrame frame, TailspinArray array, TailspinArray indexes, ListStream valueStream) {
    Object[] values = valueStream.getArray();
    for (int i = 0; i < indexes.getArraySize(); i++) {
      executeDirect(frame, array, indexes.getNative(i, false), values[i]);
    }
  }

  @Specialization
  protected void doRange(VirtualFrame frame, TailspinArray array, RangeStream range, ListStream valueStream,
                           @Cached(neverDefault = true, inline = true) GetNextRangeValueNode getNextRangeValueNode) {
    while (true) {
      Object index = getNextRangeValueNode.execute(frame, this, range);
      if (index == null) {break;}
      executeDirect(frame, array, index, valueStream.next());
     }
  }

  @Specialization
  @SuppressWarnings("unused")
  protected void doIllegal(VirtualFrame frame, TailspinArray receiver, Object lens, Object value) {
    CompilerDirectives.transferToInterpreterAndInvalidate();
    throw new TypeError(String.format("Cannot access %s by %s to set %s", receiver.getClass(), lens.getClass(), value.getClass()),
        this);
  }
}
