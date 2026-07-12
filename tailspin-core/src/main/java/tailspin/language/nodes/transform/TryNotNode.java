package tailspin.language.nodes.transform;

import com.oracle.truffle.api.CompilerDirectives;
import com.oracle.truffle.api.frame.VirtualFrame;
import com.oracle.truffle.api.source.SourceSection;
import tailspin.language.PreconditionFailed;
import tailspin.language.TypeError;
import tailspin.language.nodes.TransformNode;

public class TryNotNode extends TransformNode {
  @SuppressWarnings("FieldMayBeFinal")
  @Child
  private TransformNode transformNode;

  public TryNotNode(TransformNode transformNode, SourceSection sourceSection) {
    super(sourceSection);
    this.transformNode = transformNode;
  }

  @Override
  public void executeTransform(VirtualFrame frame) {
    try {
      transformNode.executeTransform(frame);
    } catch (PreconditionFailed pf) {
      CompilerDirectives.transferToInterpreterAndInvalidate();
      throw new TypeError(pf.getMessage(), pf.getLocation());
    }
  }

  public static TryNotNode create(TransformNode transformNode, SourceSection sourceSection) {
    return new TryNotNode(transformNode, sourceSection);
  }

  public int getResultSlot() {
    return transformNode.getResultSlot();
  }

  public void setResultSlot(int resultSlot) {
    transformNode.setResultSlot(resultSlot);
  }
}
