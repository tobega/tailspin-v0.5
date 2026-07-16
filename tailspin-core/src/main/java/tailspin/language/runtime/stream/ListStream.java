package tailspin.language.runtime.stream;

import com.oracle.truffle.api.interop.InteropLibrary;
import com.oracle.truffle.api.interop.StopIterationException;
import com.oracle.truffle.api.interop.TruffleObject;
import com.oracle.truffle.api.library.ExportLibrary;
import com.oracle.truffle.api.library.ExportMessage;
import java.util.Arrays;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.stream.Collectors;

@ExportLibrary(InteropLibrary.class)
public final class ListStream implements TruffleObject {
  private static final Object[] EMPTY = new Object[0];
  private Object[] elements;
  private int end;
  private int index = 0;
  public final boolean flat;

  private ListStream(boolean flat, Object[] items) {
    this.flat = flat;
    this.elements = items;
    this.end = items.length;
  }

  public ListStream() {
    this(EMPTY);
  }

  public ListStream(Object[] items) {
    this(false, items);
  }

  static public ListStream flat() {
    return new ListStream(true, EMPTY);
  }

  public int size() {
    return end - index;
  }

  public boolean hasNext() { return index < end; }

  public Object next() {
    if (!hasNext()) {
      throw new NoSuchElementException();
    }
    return elements[index++];
  }

  public void backUp() {
    index--;
  }

  public void append(Object item) {
    append(item, elements);
  }

  public void merge(ListStream other) {
    appendAll(other, elements);
  }

  public void prepend(Object item) {
    if (item == null) {
      return;
    }
    if (item instanceof ListStream stream) {
      prependAll(stream, elements);
    } else {
      prepend(item, elements);
    }
  }

  public Object[] getArray() {
    return elements;
  }

  private void append(Object item, Object[] elements) {
    if (elements.length == end) elements = grow();
    elements[end++] = item;
  }

  private void prepend(Object item, Object[] elements) {
     if (index > 0) {
       index--;
       elements[index] = item;
     } else {
       elements = makePrependSpace(elements, 1);
       index--;
       elements[index] = item;
     }
   }
 
  private Object[] makePrependSpace(Object[] elements, int extraNeeded) {
    if (elements.length < size() + extraNeeded) elements = grow();
    int newIndex = elements.length - size();
    System.arraycopy(elements, index, elements, newIndex, size());
    end = elements.length;
    index = newIndex;
    return elements;
  }

   private void prependAll(ListStream values, Object[] elements) {
     if (index >= values.size()) {
       index -= values.size();
       System.arraycopy(values.elements, values.index, elements, index, values.size());
     } else {
       elements = makePrependSpace(elements, values.size());
       index -= values.size();
       System.arraycopy(values.elements, values.index, elements, index, values.size());
     }
  }

  private Object[] grow() {
    if (elements == EMPTY) {
      return elements = new Object[10];
    } else {
      return elements = grow(elements.length + 1);
    }
  }

  private void appendAll(ListStream other, Object[] elements) {
    int newSize = this.size() + other.size();
    if (newSize > elements.length) elements = grow(newSize);
    if (index > 0) {
      System.arraycopy(elements, index, elements, 0, this.size());
      end = size();
      index = 0;
    }
    System.arraycopy(other.elements, other.index, elements, this.end, other.size());
    this.end = newSize;
  }

  private Object[] grow(int newSize) {
    return elements = Arrays.copyOf(elements, newSize + (newSize >> 1));
  }
  // --- EXTERNAL INTEROP PATH ---
  // This only runs when a foreign language touches the object
  @ExportMessage
  boolean isIterator() { return true; }

  @ExportMessage
  boolean hasIteratorNextElement() {
    return hasNext();
  }

  @ExportMessage
  Object getIteratorNextElement() throws StopIterationException {
    if (hasIteratorNextElement()) {
      return next();
    }
    throw StopIterationException.create();
  }

  @ExportMessage
   Object toDisplayString(boolean allowSideEffects) {
    return Arrays.stream(Arrays.copyOf(elements, end)).map(Objects::toString).collect(Collectors.joining(", "));
  }
}
