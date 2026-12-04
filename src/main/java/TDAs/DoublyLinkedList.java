package TDAs;

import java.util.Iterator;

/* Implementation of a doubly linked list with public elements. */
public class DoublyLinkedList<E> implements Iterable<E> {

  //------------ nested Node class ------------
  public static class Node<E> {
    protected E element;              // reference to the element stored at this node
    protected Node<E> prev;           // reference to the previous node in the list
    protected Node<E> next;           // reference to the subsequent node in the list

    public Node(E e, Node<E> p, Node<E> n) {
      element = e;
      prev = p;
      next = n;
    }

    public E getElement() { return element; }
    public Node<E> getPrev() { return prev; }
    public Node<E> getNext() { return next; }
    public void setPrev(Node<E> p) { prev = p; }
    public void setNext(Node<E> n) { next = n; }

    /* Devuelve SOLO el elemento de este nodo, nunca prev/next.
       No recorre la lista para evitar recursión infinita / StackOverflow.
       Los nodos header/trailer (element == null) se muestran como "null". */
    @Override
    public String toString() {
      return String.valueOf(element);
    }
  } //------------ end of nested Node class ------------

  // instance variables of the DoublyLinkedList
  public Node<E> header;           // header sentinel
  public Node<E> trailer;          // trailer sentinel
  public int size = 0;             // number of elements in the list

  /* Constructs a new empty list. */
  public DoublyLinkedList() {
    header = new Node<>(null, null, null);      // create header
    trailer = new Node<>(null, header, null);    // trailer is preceded by header
    header.setNext(trailer);                    // header is followed by trailer
  }

  public Node<E> getHeader() { return header; }
  public Node<E> getTrailer() { return trailer; }

  /* Returns the number of elements in the linked list. */
  public int size() { return size; }

  /* Tests whether the linked list is empty. */
  public boolean isEmpty() { return size == 0; }

  /* Returns (but does not remove) the first element of the list. */
  public E first() {
    if (isEmpty()) return null;
    return header.getNext().getElement();
  }

  /* Returns (but does not remove) the last element of the list. */
  public E last() {
    if (isEmpty()) return null;
    return trailer.getPrev().getElement();
  }

  // public update methods
  /* Adds element e to the front of the list. */
  public void addFirst(E e) {
    addBetween(e, header, header.getNext());
  }

  /* Adds element e to the end of the list. */
  public void addLast(E e) {
    addBetween(e, trailer.getPrev(), trailer);
  }

  /* Removes and returns the first element of the list. */
  public E removeFirst() {
    if (isEmpty()) return null;
    return remove(header.getNext());
  }

  /* Removes and returns the last element of the list. */
  public E removeLast() {
    if (isEmpty()) return null;
    return remove(trailer.getPrev());
  }

  /* Adds element e to the linked list in between the given nodes. */
  public void addBetween(E e, Node<E> predecessor, Node<E> successor) {
    Node<E> newest = new Node<>(e, predecessor, successor);
    predecessor.setNext(newest);
    successor.setPrev(newest);
    size++;
  }

  /* Removes the given node from the list and returns its element. */
  public E remove(Node<E> node) {
    Node<E> predecessor = node.getPrev();
    Node<E> successor = node.getNext();
    predecessor.setNext(successor);
    successor.setPrev(predecessor);
    size--;
    return node.getElement();
  }

  /* Busca la primera aparicion del elemento indicado, usando equals().
     Devuelve el elemento si lo encuentra, o null si no esta en la lista. */
  public E find(E e) {
    Node<E> current = header.getNext();
    while (current != trailer) {
      E element = current.getElement();
      if (element != null && element.equals(e))
        return element;
      current = current.getNext();
    }
    return null;
  }

  /* Permite recorrer la lista con un for-each (front to back). */
  @Override
  public Iterator<E> iterator() {
    return new DoublyLinkedListIterator();
  }

  //------------ nested iterator class ------------
  public class DoublyLinkedListIterator implements Iterator<E> {
    public Node<E> cursor = header.getNext();

    @Override
    public boolean hasNext() {
      return cursor != trailer;
    }

    @Override
    public E next() {
      if (!hasNext()) return null;
      E element = cursor.getElement();
      cursor = cursor.getNext();
      return element;
    }
  } //------------ end of nested iterator class ------------
}