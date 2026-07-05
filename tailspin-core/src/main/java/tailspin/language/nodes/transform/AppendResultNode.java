package tailspin.language.nodes.transform;

import static com.oracle.truffle.api.CompilerDirectives.castExact;

import com.oracle.truffle.api.dsl.Cached;
import com.oracle.truffle.api.dsl.Fallback;
import com.oracle.truffle.api.dsl.GenerateInline;
import com.oracle.truffle.api.dsl.Specialization;
import com.oracle.truffle.api.frame.VirtualFrame;
import com.oracle.truffle.api.interop.InteropLibrary;
import com.oracle.truffle.api.interop.StopIterationException;
import com.oracle.truffle.api.interop.UnsupportedMessageException;
import com.oracle.truffle.api.library.CachedLibrary;
import com.oracle.truffle.api.nodes.Node;
import com.oracle.truffle.api.profiles.CountingConditionProfile;
import com.oracle.truffle.api.strings.TruffleString;
import tailspin.language.nodes.array.FlattenResultNode;
import tailspin.language.nodes.iterate.EndOfStreamException;
import tailspin.language.runtime.TailspinObject;
import tailspin.language.runtime.stream.ListStream;
import tailspin.language.runtime.stream.RangeStream;

public abstract class AppendResultNode extends Node {
  final CountingConditionProfile resultNull = CountingConditionProfile.create();
  final CountingConditionProfile previousStream = CountingConditionProfile.create();
  final CountingConditionProfile previousNullAndResultStream = CountingConditionProfile.create();
  final CountingConditionProfile previousNotNull = CountingConditionProfile.create();

  @SuppressWarnings("unchecked")
  public abstract void execute(VirtualFrame frame, int resultSlot, Object result);

  @Specialization
  void doAppendResult(VirtualFrame frame, int resultSlot, Object result,
      @Cached(inline = true) AppendListStreamNode appendListStreamNode) {
    if (resultNull.profile(result == null)) {
      return;
    }
    Object previous = frame.getObjectStatic(resultSlot);
    if (previousStream.profile(previous instanceof ListStream)) {
      ListStream stream = castExact(previous, ListStream.class);
      appendListStreamNode.execute(frame, this, stream, result);
    } else if(previousNullAndResultStream.profile(previous == null && (result instanceof ListStream || result instanceof RangeStream))) {
      frame.setObjectStatic(resultSlot, result);
    } else {
      ListStream stream = new ListStream();
      if (previousNotNull.profile(previous != null)) {
        stream.append(previous);
      }
      appendListStreamNode.execute(frame, this, stream, result);
      if (stream.size() == 1) {
        frame.setObjectStatic(resultSlot, stream.next());
      } else {
        frame.setObjectStatic(resultSlot, stream );
      }
    }
  }

  public static AppendResultNode create() {
    return AppendResultNodeGen.create();
  }

  @GenerateInline
  public static abstract class AppendListStreamNode extends Node {
    public abstract void execute(VirtualFrame frame, Node node, ListStream previous, Object result);

    @Specialization(guards = "!previous.flat")
    static void doRegular(VirtualFrame frame, Node node, ListStream previous, Object result,
        @Cached MergeResultNode mergeResultNode) {
      mergeResultNode.execute(frame, node, previous, result);
    }

    @Specialization(guards = "previous.flat")
    void doFlat(VirtualFrame frame, Node node, ListStream previous, Object result,
        @Cached(neverDefault = true, inline = false) FlattenResultNode flattenResultNode) {
      flattenResultNode.executeFlatten(frame, previous, result);
    }
  }

  /* The way we use this class, previous is always a ListStream */
  @GenerateInline
  public static abstract class MergeResultNode extends Node {
    public abstract void execute(VirtualFrame frame, Node node, ListStream previous, Object result);

    @Specialization(guards = "result == null")
    static void doResultNull(VirtualFrame frame, Node node, ListStream previous, @SuppressWarnings("unused") Object result) {
      // do nothing
    }

    @Specialization
    @SuppressWarnings("unchecked")
    static void doMerge(VirtualFrame frame, Node node, ListStream previous, ListStream result) {
      previous.merge(result);
    }

    @Specialization(guards = "isAppendable(value)")
    @SuppressWarnings("unchecked")
    static void doAppendSimple(VirtualFrame frame, Node node, ListStream previous, Object value) {
      previous.append(value);
    }

    static boolean isAppendable(Object candidate) {
      return candidate instanceof Long
          || candidate instanceof TailspinObject
          || candidate instanceof RangeStream
          || candidate instanceof String
          || candidate instanceof TruffleString;
    }

    @Specialization(guards = "interop.isIterator(iterator)", limit = "3")
    @SuppressWarnings("unused")
    static void doIterator(VirtualFrame frame, Node node, ListStream previous, Object iterator,
        @CachedLibrary("iterator") InteropLibrary interop) {
      try {
        while (interop.hasIteratorNextElement(iterator)) {
          previous.append(interop.getIteratorNextElement(iterator));
        }
      } catch (UnsupportedMessageException e) {
        throw new AssertionError(e);
      } catch (StopIterationException e) {
        throw new EndOfStreamException();
      }
    }

    @Fallback
    @SuppressWarnings("unchecked")
    static void doAppendUnknown(VirtualFrame frame, Node node, ListStream previous, Object result) {
      previous.append(result);
    }
  }
}
