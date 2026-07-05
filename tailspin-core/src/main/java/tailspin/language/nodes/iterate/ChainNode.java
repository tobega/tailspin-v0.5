package tailspin.language.nodes.iterate;

import static tailspin.language.TailspinLanguage.INTERNAL_CODE_SOURCE;

import com.oracle.truffle.api.dsl.Specialization;
import com.oracle.truffle.api.frame.VirtualFrame;
import com.oracle.truffle.api.nodes.ExplodeLoop;
import com.oracle.truffle.api.source.SourceSection;
import java.util.List;
import tailspin.language.PreconditionFailed;
import tailspin.language.RejectSinkReached;
import tailspin.language.nodes.TransformNode;

public abstract class ChainNode extends TransformNode {
  @Children
  private final TransformNode[] stages;
  private final int chainSlot1;
  private final int chainSlot2;

  ChainNode(int chainSlot1, int chainSlot2, List<TransformNode> stageList,
      SourceSection sourceSection) {
    super(sourceSection);
    this.chainSlot1 = chainSlot1;
    this.chainSlot2 = chainSlot2;
    this.stages = stageList.toArray(new TransformNode[0]);
    super.setResultSlot(this.stages[this.stages.length - 1].getResultSlot());
  }

  @Override
  public void setResultSlot(int resultSlot) {
    super.setResultSlot(resultSlot);
    stages[stages.length - 1].setResultSlot(resultSlot);
  }

  public static ChainNode create(int chainSlot1, int chainSlot2, List<TransformNode> stages) {
    return ChainNodeGen.create(chainSlot1, chainSlot2, stages, INTERNAL_CODE_SOURCE);
  }

  @Specialization
  @ExplodeLoop
  public void doChain(VirtualFrame frame) {
    frame.setObjectStatic(chainSlot1, null);
    frame.setObjectStatic(chainSlot2, null);
    try {
      for (int i = 0; i < stages.length; i++) {
        stages[i].executeTransform(frame);
      }
    } catch (RejectSinkReached rsr) {
      throw new PreconditionFailed(rsr.getMessage(), rsr.getLocation());
    }
  }
}
