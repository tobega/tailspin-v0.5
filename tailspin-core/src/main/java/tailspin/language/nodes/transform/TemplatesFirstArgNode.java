package tailspin.language.nodes.transform;

import static tailspin.language.TailspinLanguage.INTERNAL_CODE_SOURCE;
import static tailspin.language.nodes.transform.TemplatesRootNode.CV_ARG;
import static tailspin.language.runtime.Templates.ARGS_SLOT;

import com.oracle.truffle.api.dsl.Cached;
import com.oracle.truffle.api.dsl.Executed;
import com.oracle.truffle.api.dsl.Fallback;
import com.oracle.truffle.api.dsl.Specialization;
import com.oracle.truffle.api.frame.VirtualFrame;
import tailspin.language.nodes.ValueNode;
import tailspin.language.nodes.iterate.GetNextRangeValueNode;
import tailspin.language.nodes.iterate.GetNextStreamValueNode;
import tailspin.language.nodes.transform.TemplatesRootNode.ReadArgumentNode;
import tailspin.language.runtime.stream.ListStream;
import tailspin.language.runtime.stream.RangeStream;

public abstract class TemplatesFirstArgNode extends ValueNode {
  @SuppressWarnings("FieldMayBeFinal")
  @Child @Executed
  ValueNode readArgument = new ReadArgumentNode(CV_ARG, INTERNAL_CODE_SOURCE);

  public TemplatesFirstArgNode() {
    super(INTERNAL_CODE_SOURCE);
  }

  abstract Object executePrepare(VirtualFrame frame, Object calledValues);

  @Specialization(guards = "values != null")
  Object doListStream(VirtualFrame frame, ListStream values,
      @Cached(neverDefault = true) GetNextStreamValueNode getNextStreamValueNode) {
    frame.setObjectStatic(ARGS_SLOT, values);
    return getNextStreamValueNode.executeStreamArg(frame, values);
  }

  @Specialization(guards = "range != null")
  Object doRangeStream(VirtualFrame frame, RangeStream range,
      @Cached(neverDefault = true, inline = true) GetNextRangeValueNode getNextRangeValueNode) {
    ListStream stream = new ListStream();
    stream.append(range);
    frame.setObjectStatic(ARGS_SLOT, stream);
    return getNextRangeValueNode.execute(frame, this, range);
  }

  @Fallback
  Object doSimple(VirtualFrame frame, Object value) {
    ListStream stream = new ListStream();
    frame.setObjectStatic(ARGS_SLOT, stream);
    return value;
  }

  public static TemplatesFirstArgNode create() {
    return TemplatesFirstArgNodeGen.create();
  }
}
