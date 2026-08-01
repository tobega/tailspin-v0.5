package tailspin.language.nodes.state;

import static tailspin.language.TailspinLanguage.INTERNAL_CODE_SOURCE;

import com.oracle.truffle.api.frame.VirtualFrame;
import tailspin.language.nodes.StatementNode;
import tailspin.language.nodes.ValueNode;

public class DeleteStateNode extends ValueNode {
  @SuppressWarnings("FieldMayBeFinal")
  @Child
  ValueNode read;

  @SuppressWarnings("FieldMayBeFinal")
  @Child
  StatementNode delete;

  DeleteStateNode(ValueNode read, StatementNode delete) {
    super(INTERNAL_CODE_SOURCE);
    this.read = read;
    this.delete = delete;
  }

  @Override
  public Object executeGeneric(VirtualFrame frame) {
    Object result = read.executeGeneric(frame);
    delete.executeVoid(frame);
    return result;
  }

  public static DeleteStateNode create(ValueNode read, StatementNode delete) {
    return new DeleteStateNode(read, delete);
  }
}
