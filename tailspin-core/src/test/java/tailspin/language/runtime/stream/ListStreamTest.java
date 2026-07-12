package tailspin.language.runtime.stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.Test;

public class ListStreamTest {
  @Test
  void testNext() {
     ListStream stream =  new ListStream(new Object[] {1, 2, 3});
     assertEquals(1, stream.next());
     assertEquals(2, stream.size());
     assertEquals(2, stream.next());
     assertEquals(1, stream.size());
     assertEquals(3, stream.next());
     assertEquals(0, stream.size());
     assertFalse(stream.hasNext());
  }

  @Test
  void mergeEmpty() {
    ListStream left =  new ListStream(new Object[] {1, 2, 3});
    ListStream right = new ListStream();
    left.merge(right);
    assertEquals(3, left.size());
  }

  @Test
  void mergeFull() {
    ListStream left =  new ListStream(new Object[] {1, 2, 3});
    ListStream right = new ListStream(new Object[] {4, 5, 6});
    left.merge(right);
    assertEquals(6, left.size());
    assertEquals(1, left.next());
    assertEquals(2, left.next());
    assertEquals(3, left.next());
    assertEquals(4, left.next());
    assertEquals(5, left.next());
    assertEquals(6, left.next());
  }

  @Test
  void mergeFullPartial() {
    ListStream left =  new ListStream(new Object[] {1, 2, 3});
    ListStream right = new ListStream(new Object[] {4, 5, 6});
    right.next();
    left.merge(right);
    assertEquals(5, left.size());
    assertEquals(1, left.next());
    assertEquals(2, left.next());
    assertEquals(3, left.next());
    assertEquals(5, left.next());
    assertEquals(6, left.next());
  }

  @Test
  void mergePartialFull() {
    ListStream left =  new ListStream(new Object[] {1, 2, 3});
    ListStream right = new ListStream(new Object[] {4, 5, 6});
    left.next();
    left.merge(right);
    assertEquals(5, left.size());
    assertEquals(2, left.next());
    assertEquals(3, left.next());
    assertEquals(4, left.next());
    assertEquals(5, left.next());
    assertEquals(6, left.next());
  }

  @Test
  void mergePartialPartial() {
    ListStream left =  new ListStream(new Object[] {1, 2, 3});
    ListStream right = new ListStream(new Object[] {4, 5, 6});
    left.next();
    right.next();
    left.merge(right);
    assertEquals(4, left.size());
    assertEquals(2, left.next());
    assertEquals(3, left.next());
    assertEquals(5, left.next());
    assertEquals(6, left.next());
  }

  @Test
  void prependObjectFull() {
    ListStream stream =  new ListStream(new Object[] {4, 5, 6});
    stream.prepend(1);
    assertEquals(4, stream.size());
    assertEquals(1, stream.next());
    assertEquals(4, stream.next());
    assertEquals(5, stream.next());
    assertEquals(6, stream.next());
  }

  @Test
  void prependObjectPartial() {
    ListStream stream =  new ListStream(new Object[] {4, 5, 6});
    stream.next();
    stream.prepend(1);
    assertEquals(3, stream.size());
    assertEquals(1, stream.next());
    assertEquals(5, stream.next());
    assertEquals(6, stream.next());
  }

  @Test
  void prependListFull() {
    ListStream stream =  new ListStream(new Object[] {4, 5, 6});
    ListStream before =  new ListStream(new Object[] {1, 2});
    stream.prepend(before);
    assertEquals(5, stream.size());
    assertEquals(1, stream.next());
    assertEquals(2, stream.next());
    assertEquals(4, stream.next());
    assertEquals(5, stream.next());
    assertEquals(6, stream.next());
  }

  @Test
  void prependListPartial() {
    ListStream stream =  new ListStream(new Object[] {4, 5, 6});
    stream.next();
    ListStream before =  new ListStream(new Object[] {1, 2});
    stream.prepend(before);
    assertEquals(4, stream.size());
    assertEquals(1, stream.next());
    assertEquals(2, stream.next());
    assertEquals(5, stream.next());
    assertEquals(6, stream.next());
  }
}
