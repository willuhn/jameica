/**********************************************************************
 *
 * Copyright (c) 2004 Olaf Willuhn
 * All rights reserved.
 * 
 * This software is copyrighted work licensed under the terms of the
 * Jameica License.  Please consult the file "LICENSE" for details. 
 *
 **********************************************************************/

package de.willuhn.jameica.store;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

import jakarta.xml.bind.annotation.XmlAttribute;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlElementWrapper;
import jakarta.xml.bind.annotation.XmlRootElement;


/**
 * Generischer Container, in dem Beans abgelegt und mittels BeanStore
 * gespeichert werden koennen.
 * @param <T> der konkrete Typ der Beans.
 */
@XmlRootElement
public class BeanContainer<T> implements Serializable
{
  // Niemals aendern, damit das auch serialisierbar bleibt, wenn Properties geaendert werden.
  static final long serialVersionUID = -3158681266553988208L;

  private List<T> beans = new ArrayList<T>();
  
  @XmlAttribute(name="type",required=true)
  Class<T> type;
  
  @XmlAttribute(name="encrypted",required=true)
  boolean encrypted = false;
  
  /**
   * ct.
   * Fuer die Bean-Spec, damit JAXB die Klasse instanziieren kann.
   */
  @SuppressWarnings("unused")
  private BeanContainer()
  {
  }
  
  /**
   * ct.
   * @param type der konkrete Typ der Beans.
   * @param encrypted true, wenn der Beanstore verschluesselt speichern soll.
   */
  BeanContainer(Class<T> type, boolean encrypted)
  {
    this.type      = type;
    this.encrypted = encrypted;
  }
  
  /**
   * Liefert die Beans.
   * @return die Liste der Beans.
   */
  @XmlElementWrapper(name="beans")
  @XmlElement(name="bean")
  public List<T> getBeans()
  {
    return this.beans;
  }
  
  /**
   * @see java.lang.Object#toString()
   */
  public String toString()
  {
    return "[bean-container: " + this.type.getSimpleName() + ", encrypted: " + this.encrypted + "]";
  }
}


